package com.ganz.neraca.data.repository

import androidx.room.withTransaction
import com.ganz.neraca.data.local.dao.AccountDao
import com.ganz.neraca.data.local.dao.AccountingPeriodDao
import com.ganz.neraca.data.local.dao.AppSettingsDao
import com.ganz.neraca.data.local.dao.CategoryDao
import com.ganz.neraca.data.local.dao.JournalDao
import com.ganz.neraca.data.local.dao.TransactionDao
import com.ganz.neraca.data.local.database.NeracaDatabase
import com.ganz.neraca.data.local.datastore.SettingsDataStore
import com.ganz.neraca.data.local.entity.AppSettingsEntity
import com.ganz.neraca.data.local.mapper.toDomain
import com.ganz.neraca.data.local.mapper.toEntity
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountWithBalance
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.AppSettings
import com.ganz.neraca.domain.model.Category
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.JournalStatus
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.model.ThemeMode
import com.ganz.neraca.domain.model.Transaction
import com.ganz.neraca.domain.model.TransactionStatus
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.AccountingPeriodRepository
import com.ganz.neraca.domain.repository.CategoryRepository
import com.ganz.neraca.domain.repository.JournalRepository
import com.ganz.neraca.domain.repository.SettingsRepository
import com.ganz.neraca.domain.repository.TransactionRepository
import com.ganz.neraca.domain.usecase.AccountingEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountRepositoryImpl @Inject constructor(
    private val accountDao: AccountDao,
    private val journalDao: JournalDao,
    private val accountingEngine: AccountingEngine
) : AccountRepository {

    override fun observeAccounts(): Flow<List<Account>> =
        accountDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeAccountsWithBalances(): Flow<List<AccountWithBalance>> =
        combine(
            accountDao.observeAll(),
            journalDao.observeAllWithLines()
        ) { accountEntities, journalEntities ->
            val accountMap = accountEntities.associateBy { it.id }
            val accounts = accountEntities.map { it.toDomain() }
            val entries = journalEntities.map { it.toDomain(accountMap) }
            accountingEngine.computeAccountBalances(accounts, entries)
        }

    override suspend fun getAllAccounts(): List<Account> =
        accountDao.getAll().map { it.toDomain() }

    override suspend fun getAccountById(id: String): Account? =
        accountDao.getById(id)?.toDomain()

    override suspend fun getAccountByCode(code: String): Account? =
        accountDao.getByCode(code)?.toDomain()

    override suspend fun hasPostedLines(accountId: String): Boolean =
        accountDao.countPostedLines(accountId) > 0

    override suspend fun saveAccount(account: Account) {
        accountDao.upsert(account.toEntity())
    }

    override suspend fun deleteAccount(accountId: String) {
        accountDao.deleteById(accountId)
    }
}

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val categoryDao: CategoryDao
) : CategoryRepository {
    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getCategoryById(id: String): Category? =
        categoryDao.getById(id)?.toDomain()

    override suspend fun saveCategory(category: Category) {
        categoryDao.upsert(category.toEntity())
    }
}

@Singleton
class AccountingPeriodRepositoryImpl @Inject constructor(
    private val periodDao: AccountingPeriodDao
) : AccountingPeriodRepository {
    override fun observePeriods(): Flow<List<AccountingPeriod>> =
        periodDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllPeriods(): List<AccountingPeriod> =
        periodDao.getAll().map { it.toDomain() }

    override suspend fun getPeriodById(id: String): AccountingPeriod? =
        periodDao.getById(id)?.toDomain()

    override suspend fun getOpenPeriods(): List<AccountingPeriod> =
        periodDao.getOpenPeriods().map { it.toDomain() }

    override suspend fun savePeriod(period: AccountingPeriod) {
        periodDao.upsert(period.toEntity())
    }

    override suspend fun updatePeriodStatus(periodId: String, status: PeriodStatus, closedAt: Long?) {
        periodDao.updateStatus(periodId, status.name, closedAt)
    }
}

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val database: NeracaDatabase,
    private val transactionDao: TransactionDao,
    private val journalDao: JournalDao,
    private val categoryDao: CategoryDao,
    private val accountDao: AccountDao
) : TransactionRepository {

    override fun observeTransactions(): Flow<List<Transaction>> =
        combine(
            transactionDao.observeAll(),
            categoryDao.observeAll(),
            accountDao.observeAll()
        ) { txEntities, catEntities, accEntities ->
            val catMap = catEntities.associateBy { it.id }
            val accMap = accEntities.associateBy { it.id }
            txEntities.map { it.toDomain(catMap, accMap) }
        }

    override suspend fun getTransactionById(id: String): Transaction? {
        val entity = transactionDao.getById(id) ?: return null
        val catMap = categoryDao.getAll().associateBy { it.id }
        val accMap = accountDao.getAll().associateBy { it.id }
        return entity.toDomain(catMap, accMap)
    }

    override suspend fun saveDraftTransaction(transaction: Transaction, journalEntry: JournalEntry) {
        database.withTransaction {
            transactionDao.upsert(transaction.toEntity())
            journalDao.upsertEntry(journalEntry.toEntity())
            journalDao.deleteLinesByEntryId(journalEntry.id)
            journalDao.upsertLines(journalEntry.lines.map { it.toEntity() })
        }
    }

    override suspend fun saveAndPostTransaction(transaction: Transaction, journalEntry: JournalEntry) {
        database.withTransaction {
            transactionDao.upsert(transaction.toEntity())
            journalDao.upsertEntry(journalEntry.toEntity())
            journalDao.deleteLinesByEntryId(journalEntry.id)
            journalDao.upsertLines(journalEntry.lines.map { it.toEntity() })
        }
    }

    override suspend fun postExistingTransaction(transactionId: String, journalEntryId: String, postedAt: Long) {
        database.withTransaction {
            transactionDao.updateStatus(transactionId, TransactionStatus.POSTED.name, postedAt)
            journalDao.updateStatus(journalEntryId, JournalStatus.POSTED.name, postedAt)
        }
    }

    override suspend fun deleteDraftTransaction(transactionId: String) {
        database.withTransaction {
            val journal = journalDao.getByTransactionIdWithLines(transactionId)
            if (journal != null) {
                journalDao.deleteLinesByEntryId(journal.entry.id)
                journalDao.deleteEntryById(journal.entry.id)
            }
            transactionDao.deleteById(transactionId)
        }
    }
}

@Singleton
class JournalRepositoryImpl @Inject constructor(
    private val database: NeracaDatabase,
    private val journalDao: JournalDao,
    private val accountDao: AccountDao
) : JournalRepository {

    override fun observeJournalEntries(): Flow<List<JournalEntry>> =
        combine(
            journalDao.observeAllWithLines(),
            accountDao.observeAll()
        ) { entries, accounts ->
            val accMap = accounts.associateBy { it.id }
            entries.map { it.toDomain(accMap) }
        }

    override suspend fun getJournalEntryById(id: String): JournalEntry? {
        val item = journalDao.getByIdWithLines(id) ?: return null
        val accMap = accountDao.getAll().associateBy { it.id }
        return item.toDomain(accMap)
    }

    override suspend fun getJournalByTransactionId(transactionId: String): JournalEntry? {
        val item = journalDao.getByTransactionIdWithLines(transactionId) ?: return null
        val accMap = accountDao.getAll().associateBy { it.id }
        return item.toDomain(accMap)
    }

    override suspend fun getPostedJournalEntries(): List<JournalEntry> {
        val accMap = accountDao.getAll().associateBy { it.id }
        return journalDao.getPostedWithLines().map { it.toDomain(accMap) }
    }

    override suspend fun saveDraftJournal(entry: JournalEntry) {
        database.withTransaction {
            journalDao.upsertEntry(entry.toEntity())
            journalDao.deleteLinesByEntryId(entry.id)
            journalDao.upsertLines(entry.lines.map { it.toEntity() })
        }
    }

    override suspend fun postJournal(entry: JournalEntry, postedAt: Long) {
        database.withTransaction {
            val posted = entry.copy(status = JournalStatus.POSTED, postedAt = postedAt)
            journalDao.upsertEntry(posted.toEntity())
            journalDao.deleteLinesByEntryId(posted.id)
            journalDao.upsertLines(posted.lines.map { it.toEntity() })
        }
    }

    override suspend fun reverseJournal(originalJournalId: String, reversingEntry: JournalEntry, postedAt: Long) {
        database.withTransaction {
            journalDao.updateStatus(originalJournalId, JournalStatus.REVERSED.name, postedAt)
            journalDao.upsertEntry(reversingEntry.toEntity())
            journalDao.upsertLines(reversingEntry.lines.map { it.toEntity() })
        }
    }

    override suspend fun deleteDraftJournal(journalId: String) {
        database.withTransaction {
            journalDao.deleteLinesByEntryId(journalId)
            journalDao.deleteEntryById(journalId)
        }
    }

    override suspend fun nextJournalNumber(yearMonthPrefix: String): String {
        val prefix = "JRN-$yearMonthPrefix-"
        var seq = journalDao.countByNumberPrefix(prefix) + 1
        var candidate = "$prefix${seq.toString().padStart(4, '0')}"
        val existingNumbers = journalDao.getAllEntries().map { it.journalNumber }.toSet()
        while (candidate in existingNumbers) {
            seq++
            candidate = "$prefix${seq.toString().padStart(4, '0')}"
        }
        return candidate
    }
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: SettingsDataStore,
    private val appSettingsDao: AppSettingsDao
) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> = dataStore.settingsFlow

    override suspend fun getSettings(): AppSettings = dataStore.getSettings()

    override suspend fun updateUserName(name: String) {
        dataStore.updateUserName(name)
        syncRoomSettings()
    }

    override suspend fun updateCurrency(currencyCode: String) {
        dataStore.updateCurrency(currencyCode)
        syncRoomSettings()
    }

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        dataStore.updateThemeMode(themeMode)
        syncRoomSettings()
    }

    override suspend fun updateActivePeriod(periodId: String?) {
        dataStore.updateActivePeriodId(periodId)
        syncRoomSettings()
    }

    override suspend fun markSplashShownToday(isoDate: String) {
        dataStore.updateLastSplashDate(isoDate)
        syncRoomSettings()
    }

    private suspend fun syncRoomSettings() {
        val current = dataStore.getSettings()
        appSettingsDao.upsert(
            AppSettingsEntity(
                id = "default",
                userName = current.userName,
                currencyCode = current.currencyCode,
                themeMode = current.themeMode.name,
                activePeriodId = current.activePeriodId,
                lastSplashDate = current.lastSplashDate
            )
        )
    }
}
