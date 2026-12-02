package com.ganz.neraca.data.repository

import androidx.room.withTransaction
import com.ganz.neraca.data.local.dao.AccountDao
import com.ganz.neraca.data.local.dao.AccountingPeriodDao
import com.ganz.neraca.data.local.dao.AppSettingsDao
import com.ganz.neraca.data.local.dao.CategoryDao
import com.ganz.neraca.data.local.dao.JournalDao
import com.ganz.neraca.data.local.dao.TransactionDao
import com.ganz.neraca.data.local.database.NeracaDatabase
import com.ganz.neraca.data.local.database.NeracaSeedData
import com.ganz.neraca.data.local.datastore.SettingsDataStore
import com.ganz.neraca.data.local.entity.AccountEntity
import com.ganz.neraca.data.local.entity.AccountingPeriodEntity
import com.ganz.neraca.data.local.entity.AppSettingsEntity
import com.ganz.neraca.data.local.entity.CategoryEntity
import com.ganz.neraca.data.local.entity.JournalEntryEntity
import com.ganz.neraca.data.local.entity.JournalLineEntity
import com.ganz.neraca.data.local.entity.TransactionEntity
import com.ganz.neraca.data.local.mapper.toDomain
import com.ganz.neraca.domain.repository.BackupRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class NeracaBackupSnapshot(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val accountingPeriods: List<AccountingPeriodEntity>,
    val transactions: List<TransactionEntity>,
    val journalEntries: List<JournalEntryEntity>,
    val journalLines: List<JournalLineEntity>,
    val appSettings: AppSettingsEntity? = null
)

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val database: NeracaDatabase,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val periodDao: AccountingPeriodDao,
    private val transactionDao: TransactionDao,
    private val journalDao: JournalDao,
    private val appSettingsDao: AppSettingsDao,
    private val settingsDataStore: SettingsDataStore
) : BackupRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    override suspend fun exportToJson(): String {
        val currentSettings = settingsDataStore.getSettings()
        val settingsEntity = AppSettingsEntity(
            id = "default",
            userName = currentSettings.userName,
            currencyCode = currentSettings.currencyCode,
            themeMode = currentSettings.themeMode.name,
            activePeriodId = currentSettings.activePeriodId,
            lastSplashDate = currentSettings.lastSplashDate
        )
        val snapshot = NeracaBackupSnapshot(
            accounts = accountDao.getAll(),
            categories = categoryDao.getAll(),
            accountingPeriods = periodDao.getAll(),
            transactions = transactionDao.getAll(),
            journalEntries = journalDao.getAllEntries(),
            journalLines = journalDao.getAllLines(),
            appSettings = settingsEntity
        )
        return json.encodeToString(snapshot)
    }

    override suspend fun restoreFromJson(jsonContent: String) {
        val snapshot = json.decodeFromString<NeracaBackupSnapshot>(jsonContent)
        require(snapshot.accounts.isNotEmpty()) { "File cadangan tidak memiliki daftar akun yang valid." }
        require(snapshot.accountingPeriods.isNotEmpty()) { "File cadangan tidak memiliki periode akuntansi yang valid." }

        database.withTransaction {
            journalDao.deleteAllLines()
            journalDao.deleteAllEntries()
            transactionDao.deleteAll()
            categoryDao.deleteAll()
            periodDao.deleteAll()
            accountDao.deleteAll()
            appSettingsDao.deleteAll()

            accountDao.upsertAll(snapshot.accounts)
            periodDao.upsertAll(snapshot.accountingPeriods)
            categoryDao.upsertAll(snapshot.categories)
            transactionDao.upsertAll(snapshot.transactions)
            journalDao.upsertEntries(snapshot.journalEntries)
            journalDao.upsertLines(snapshot.journalLines)
            snapshot.appSettings?.let { appSettingsDao.upsert(it) }
        }

        snapshot.appSettings?.let {
            settingsDataStore.applyAll(it.toDomain())
        } ?: run {
            settingsDataStore.updateActivePeriodId(snapshot.accountingPeriods.first().id)
        }
    }

    override suspend fun resetToDefaults() {
        val defaultPeriod = NeracaSeedData.defaultPeriod()
        val defaultSettings = NeracaSeedData.defaultSettings(defaultPeriod.id)
        database.withTransaction {
            journalDao.deleteAllLines()
            journalDao.deleteAllEntries()
            transactionDao.deleteAll()
            categoryDao.deleteAll()
            periodDao.deleteAll()
            accountDao.deleteAll()
            appSettingsDao.deleteAll()

            accountDao.upsertAll(NeracaSeedData.defaultAccounts())
            categoryDao.upsertAll(NeracaSeedData.defaultCategories())
            periodDao.upsert(defaultPeriod)
            appSettingsDao.upsert(defaultSettings)
        }
        val currentSplash = settingsDataStore.getSettings().lastSplashDate
        settingsDataStore.applyAll(
            defaultSettings.toDomain().copy(lastSplashDate = currentSplash)
        )
    }
}
