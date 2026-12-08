package com.ganz.neraca.domain.repository

import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountWithBalance
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.AppSettings
import com.ganz.neraca.domain.model.Category
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.ThemeMode
import com.ganz.neraca.domain.model.Transaction
import kotlinx.coroutines.flow.Flow

interface AccountRepository {
    fun observeAccounts(): Flow<List<Account>>
    fun observeAccountsWithBalances(): Flow<List<AccountWithBalance>>
    suspend fun getAllAccounts(): List<Account>
    suspend fun getAccountById(id: String): Account?
    suspend fun getAccountByCode(code: String): Account?
    suspend fun hasPostedLines(accountId: String): Boolean
    suspend fun saveAccount(account: Account)
    suspend fun deleteAccount(accountId: String)
}

interface CategoryRepository {
    fun observeCategories(): Flow<List<Category>>
    suspend fun getCategoryById(id: String): Category?
    suspend fun saveCategory(category: Category)
}

interface AccountingPeriodRepository {
    fun observePeriods(): Flow<List<AccountingPeriod>>
    suspend fun getAllPeriods(): List<AccountingPeriod>
    suspend fun getPeriodById(id: String): AccountingPeriod?
    suspend fun getOpenPeriods(): List<AccountingPeriod>
    suspend fun savePeriod(period: AccountingPeriod)
    suspend fun updatePeriodStatus(periodId: String, status: com.ganz.neraca.domain.model.PeriodStatus, closedAt: Long?)
}

interface TransactionRepository {
    fun observeTransactions(): Flow<List<Transaction>>
    suspend fun getTransactionById(id: String): Transaction?
    suspend fun saveDraftTransaction(transaction: Transaction, journalEntry: JournalEntry)
    suspend fun saveAndPostTransaction(transaction: Transaction, journalEntry: JournalEntry)
    suspend fun postExistingTransaction(transactionId: String, journalEntryId: String, postedAt: Long)
    suspend fun deleteDraftTransaction(transactionId: String)
}

interface JournalRepository {
    fun observeJournalEntries(): Flow<List<JournalEntry>>
    suspend fun getJournalEntryById(id: String): JournalEntry?
    suspend fun getJournalByTransactionId(transactionId: String): JournalEntry?
    suspend fun getPostedJournalEntries(): List<JournalEntry>
    suspend fun saveDraftJournal(entry: JournalEntry)
    suspend fun postJournal(entry: JournalEntry, postedAt: Long)
    suspend fun reverseJournal(originalJournalId: String, reversingEntry: JournalEntry, postedAt: Long)
    suspend fun deleteDraftJournal(journalId: String)
    suspend fun nextJournalNumber(yearMonthPrefix: String): String
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun updateUserName(name: String)
    suspend fun updateCurrency(currencyCode: String)
    suspend fun updateThemeMode(themeMode: ThemeMode)
    suspend fun updateActivePeriod(periodId: String?)
    suspend fun markSplashShownToday(isoDate: String)
}

interface BackupRepository {
    suspend fun exportToJson(): String
    suspend fun restoreFromJson(jsonContent: String)
    suspend fun resetToDefaults()
}
