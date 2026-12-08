package com.ganz.neraca.domain.model

import java.time.LocalDate
import java.time.YearMonth

data class Account(
    val id: String,
    val code: String,
    val name: String,
    val type: AccountType,
    val subType: AccountSubType,
    val description: String = "",
    val isActive: Boolean = true,
    val isSystem: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class AccountWithBalance(
    val account: Account,
    val totalDebit: Long,
    val totalCredit: Long,
    val balance: Long
)

data class FixedAssetDepreciation(
    val id: String = java.util.UUID.randomUUID().toString(),
    val assetAccountId: String,
    val depreciationExpenseAccountId: String,
    val accumulatedDepreciationAccountId: String,
    val acquisitionCost: Long,
    val salvageValue: Long,
    val usefulLifeYears: Int,
    val startDate: LocalDate
)

data class Category(
    val id: String,
    val name: String,
    val transactionType: TransactionType,
    val defaultAccountId: String?,
    val iconName: String = "category",
    val isActive: Boolean = true
)

data class AccountingPeriod(
    val id: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val status: PeriodStatus,
    val closedAt: Long? = null
)

data class Transaction(
    val id: String,
    val date: LocalDate,
    val type: TransactionType,
    val amount: Long,
    val description: String,
    val categoryId: String?,
    val categoryName: String? = null,
    val debitAccountId: String,
    val debitAccountName: String? = null,
    val creditAccountId: String,
    val creditAccountName: String? = null,
    val periodId: String,
    val status: TransactionStatus,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class JournalLine(
    val id: String,
    val journalEntryId: String,
    val accountId: String,
    val accountCode: String = "",
    val accountName: String = "",
    val accountType: AccountType? = null,
    val description: String = "",
    val debit: Long,
    val credit: Long,
    val lineOrder: Int = 0
)

data class JournalEntry(
    val id: String,
    val journalNumber: String,
    val date: LocalDate,
    val description: String,
    val type: JournalType,
    val status: JournalStatus,
    val transactionId: String? = null,
    val periodId: String,
    val reversedFromJournalId: String? = null,
    val lines: List<JournalLine>,
    val createdAt: Long = System.currentTimeMillis(),
    val postedAt: Long? = null
) {
    val totalDebit: Long get() = lines.sumOf { it.debit }
    val totalCredit: Long get() = lines.sumOf { it.credit }
    val isBalanced: Boolean get() = totalDebit > 0L && totalDebit == totalCredit
}

data class AppSettings(
    val userName: String = "Pengguna NERACA",
    val currencyCode: String = "IDR",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val activePeriodId: String? = null,
    val lastSplashDate: String? = null
)

data class LedgerRow(
    val journalEntryId: String,
    val journalNumber: String,
    val date: LocalDate,
    val description: String,
    val journalType: JournalType,
    val debit: Long,
    val credit: Long,
    val runningBalance: Long
)

data class MonthlyFlowPoint(
    val month: YearMonth,
    val label: String,
    val income: Long,
    val expense: Long
)

data class DashboardSummary(
    val totalAssets: Long = 0L,
    val totalLiabilities: Long = 0L,
    val totalEquity: Long = 0L,
    val periodIncome: Long = 0L,
    val periodExpense: Long = 0L,
    val netIncomePeriod: Long = 0L,
    val liquidCashTotal: Long = 0L,
    val cashAccounts: List<AccountWithBalance> = emptyList(),
    val recentTransactions: List<Transaction> = emptyList(),
    val monthlyFlow: List<MonthlyFlowPoint> = emptyList(),
    val activePeriod: AccountingPeriod? = null
)
