package com.ganz.neraca.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.ganz.neraca.data.local.entity.AccountEntity
import com.ganz.neraca.data.local.entity.AccountingPeriodEntity
import com.ganz.neraca.data.local.entity.AppSettingsEntity
import com.ganz.neraca.data.local.entity.CategoryEntity
import com.ganz.neraca.data.local.entity.JournalEntryEntity
import com.ganz.neraca.data.local.entity.JournalLineEntity
import com.ganz.neraca.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

data class JournalEntryWithLines(
    @Embedded val entry: JournalEntryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "journalEntryId"
    )
    val lines: List<JournalLineEntity>
)

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY code ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY code ASC")
    suspend fun getAll(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): AccountEntity?

    @Query(
        """
        SELECT COUNT(*) FROM journal_lines jl
        INNER JOIN journal_entries je ON jl.journalEntryId = je.id
        WHERE jl.accountId = :accountId AND je.status IN ('POSTED', 'REVERSED')
        """
    )
    suspend fun countPostedLines(accountId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(accounts: List<AccountEntity>)

    @Query("DELETE FROM accounts WHERE id = :accountId")
    suspend fun deleteById(accountId: String)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY transactionType ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY transactionType ASC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface AccountingPeriodDao {
    @Query("SELECT * FROM accounting_periods ORDER BY startDate DESC")
    fun observeAll(): Flow<List<AccountingPeriodEntity>>

    @Query("SELECT * FROM accounting_periods ORDER BY startDate DESC")
    suspend fun getAll(): List<AccountingPeriodEntity>

    @Query("SELECT * FROM accounting_periods WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountingPeriodEntity?

    @Query("SELECT * FROM accounting_periods WHERE status = 'OPEN' ORDER BY startDate DESC")
    suspend fun getOpenPeriods(): List<AccountingPeriodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(period: AccountingPeriodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(periods: List<AccountingPeriodEntity>)

    @Query("UPDATE accounting_periods SET status = :status, closedAt = :closedAt WHERE id = :periodId")
    suspend fun updateStatus(periodId: String, status: String, closedAt: Long?)

    @Query("DELETE FROM accounting_periods")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY date DESC, createdAt DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(transactions: List<TransactionEntity>)

    @Query("UPDATE transactions SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface JournalDao {
    @Transaction
    @Query("SELECT * FROM journal_entries ORDER BY date DESC, createdAt DESC")
    fun observeAllWithLines(): Flow<List<JournalEntryWithLines>>

    @Transaction
    @Query("SELECT * FROM journal_entries ORDER BY date DESC, createdAt DESC")
    suspend fun getAllWithLines(): List<JournalEntryWithLines>

    @Transaction
    @Query("SELECT * FROM journal_entries WHERE status IN ('POSTED', 'REVERSED') ORDER BY date ASC, createdAt ASC")
    suspend fun getPostedWithLines(): List<JournalEntryWithLines>

    @Transaction
    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    suspend fun getByIdWithLines(id: String): JournalEntryWithLines?

    @Transaction
    @Query("SELECT * FROM journal_entries WHERE transactionId = :transactionId LIMIT 1")
    suspend fun getByTransactionIdWithLines(transactionId: String): JournalEntryWithLines?

    @Query("SELECT * FROM journal_entries ORDER BY createdAt ASC")
    suspend fun getAllEntries(): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_lines ORDER BY lineOrder ASC")
    suspend fun getAllLines(): List<JournalLineEntity>

    @Query("SELECT COUNT(*) FROM journal_entries WHERE journalNumber LIKE :prefix || '%'")
    suspend fun countByNumberPrefix(prefix: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLines(lines: List<JournalLineEntity>)

    @Query("DELETE FROM journal_lines WHERE journalEntryId = :journalEntryId")
    suspend fun deleteLinesByEntryId(journalEntryId: String)

    @Query("UPDATE journal_entries SET status = :status, postedAt = :postedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, postedAt: Long?)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteEntryById(id: String)

    @Query("DELETE FROM journal_lines")
    suspend fun deleteAllLines()

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAllEntries()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 'default' LIMIT 1")
    fun observe(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 'default' LIMIT 1")
    suspend fun get(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAll()
}
