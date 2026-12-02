package com.ganz.neraca

import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountSubType
import com.ganz.neraca.domain.model.AccountType
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.JournalLine
import com.ganz.neraca.domain.model.JournalStatus
import com.ganz.neraca.domain.model.JournalType
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.usecase.AccountingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AccountingEngineTest {

    private val engine = AccountingEngine()

    private val cash = Account("acc-101", "101", "Kas Tunai", AccountType.ASSET, AccountSubType.CASH)
    private val bank = Account("acc-102", "102", "Bank", AccountType.ASSET, AccountSubType.BANK)
    private val debt = Account("acc-201", "201", "Utang Lancar", AccountType.LIABILITY, AccountSubType.CURRENT_LIABILITY)
    private val capital = Account("acc-301", "301", "Modal Awal", AccountType.EQUITY, AccountSubType.EQUITY)
    private val retained = Account("acc-302", "302", "Laba Ditahan", AccountType.EQUITY, AccountSubType.EQUITY)
    private val salary = Account("acc-401", "401", "Gaji", AccountType.REVENUE, AccountSubType.REVENUE)
    private val food = Account("acc-501", "501", "Makan & Minum", AccountType.EXPENSE, AccountSubType.EXPENSE)
    private val allAccounts = listOf(cash, bank, debt, capital, retained, salary, food)

    private val openPeriod = AccountingPeriod(
        id = "p-1",
        name = "Desember 2026",
        startDate = LocalDate.of(2026, 12, 1),
        endDate = LocalDate.of(2026, 12, 31),
        status = PeriodStatus.OPEN
    )

    private val closedPeriod = openPeriod.copy(status = PeriodStatus.CLOSED)

    @Test
    fun `validateJournalForPosting rejects unbalanced journal`() {
        val entry = JournalEntry(
            id = "j-1",
            journalNumber = "JRN-202612-0001",
            date = LocalDate.of(2026, 12, 2),
            description = "Tes tidak seimbang",
            type = JournalType.GENERAL,
            status = JournalStatus.DRAFT,
            periodId = openPeriod.id,
            lines = listOf(
                JournalLine("l1", "j-1", cash.id, debit = 100_000L, credit = 0L),
                JournalLine("l2", "j-1", salary.id, debit = 0L, credit = 90_000L)
            )
        )
        val result = engine.validateJournalForPosting(entry, openPeriod)
        assertTrue(result.isFailure)
    }

    @Test
    fun `validateJournalForPosting rejects closed period`() {
        val entry = JournalEntry(
            id = "j-1",
            journalNumber = "JRN-202612-0001",
            date = LocalDate.of(2026, 12, 2),
            description = "Gaji",
            type = JournalType.GENERAL,
            status = JournalStatus.DRAFT,
            periodId = closedPeriod.id,
            lines = listOf(
                JournalLine("l1", "j-1", cash.id, debit = 100_000L, credit = 0L),
                JournalLine("l2", "j-1", salary.id, debit = 0L, credit = 100_000L)
            )
        )
        val result = engine.validateJournalForPosting(entry, closedPeriod)
        assertTrue(result.isFailure)
    }

    @Test
    fun `account balances use only posted journals and follow normal balance`() {
        val postedCapital = postedEntry(
            id = "j-1",
            date = LocalDate.of(2026, 12, 1),
            desc = "Modal awal",
            debitAcc = cash.id,
            creditAcc = capital.id,
            amount = 5_000_000L
        )
        val postedExpense = postedEntry(
            id = "j-2",
            date = LocalDate.of(2026, 12, 2),
            desc = "Makan siang",
            debitAcc = food.id,
            creditAcc = cash.id,
            amount = 50_000L
        )
        val draftShouldBeIgnored = postedExpense.copy(id = "j-draft", status = JournalStatus.DRAFT)

        val balances = engine.computeAccountBalances(
            allAccounts,
            listOf(postedCapital, postedExpense, draftShouldBeIgnored)
        ).associateBy { it.account.id }

        assertEquals(4_950_000L, balances[cash.id]?.balance)
        assertEquals(5_000_000L, balances[capital.id]?.balance)
        assertEquals(50_000L, balances[food.id]?.balance)
    }

    @Test
    fun `reversing journal neutralizes original entry and preserves audit trail`() {
        val original = postedEntry(
            id = "j-1",
            date = LocalDate.of(2026, 12, 2),
            desc = "Salah catat makan",
            debitAcc = food.id,
            creditAcc = cash.id,
            amount = 100_000L
        )
        val rev = engine.buildReversingJournal(
            original = original,
            reversalDate = LocalDate.of(2026, 12, 3),
            journalNumber = "JRN-202612-0002",
            periodId = openPeriod.id
        ).getOrThrow()

        val markedOriginal = original.copy(status = JournalStatus.REVERSED)
        val balances = engine.computeAccountBalances(allAccounts, listOf(markedOriginal, rev))
            .associateBy { it.account.id }

        assertEquals(0L, balances[cash.id]?.balance)
        assertEquals(0L, balances[food.id]?.balance)
        assertEquals(rev.totalDebit, rev.totalCredit)
    }

    @Test
    fun `closing journal closes revenue and expense into retained earnings and balance sheet remains balanced`() {
        val entries = listOf(
            postedEntry("j-1", LocalDate.of(2026, 12, 1), "Modal awal", cash.id, capital.id, 1_000_000L),
            postedEntry("j-2", LocalDate.of(2026, 12, 5), "Gaji", bank.id, salary.id, 4_000_000L),
            postedEntry("j-3", LocalDate.of(2026, 12, 10), "Transfer ke Kas", cash.id, bank.id, 500_000L),
            postedEntry("j-4", LocalDate.of(2026, 12, 12), "Makan", food.id, cash.id, 300_000L),
            postedEntry("j-5", LocalDate.of(2026, 12, 15), "Pinjaman", cash.id, debt.id, 200_000L)
        )

        // Before closing: Balance Sheet must balance
        val preCloseBundle = engine.buildFinancialReportBundle(allAccounts, entries, openPeriod)
        assertTrue(preCloseBundle.balanceSheet.isBalanced)
        assertEquals(4_900_000L, preCloseBundle.balanceSheet.totalAssets)
        assertEquals(200_000L, preCloseBundle.balanceSheet.totalLiabilities)
        assertEquals(4_700_000L, preCloseBundle.balanceSheet.totalEquityWithEarnings)
        assertEquals(3_700_000L, preCloseBundle.incomeStatement.netIncome)

        // Internal cash-to-bank transfer must not inflate cash inflows/outflows
        assertEquals(5_200_000L, preCloseBundle.cashFlow.totalInflow) // 1M modal + 4M gaji + 200k pinjaman
        assertEquals(300_000L, preCloseBundle.cashFlow.totalOutflow) // 300k makan
        assertEquals(4_900_000L, preCloseBundle.cashFlow.closingCashBalance)

        // Now post closing journal
        val closingEntry = engine.buildClosingJournal(
            period = openPeriod,
            accounts = allAccounts,
            postedEntries = entries,
            retainedEarningsAccount = retained,
            journalNumber = "JRN-202612-0099"
        ).getOrThrow()

        assertTrue(closingEntry.isBalanced)
        val postCloseEntries = entries + closingEntry
        val postCloseBundle = engine.buildFinancialReportBundle(allAccounts, postCloseEntries, openPeriod)

        assertTrue(postCloseBundle.balanceSheet.isBalanced)
        assertEquals(0L, postCloseBundle.balanceSheet.currentPeriodEarnings)
        assertEquals(4_700_000L, postCloseBundle.balanceSheet.totalEquityWithEarnings)
        // Income statement still excludes closing entries so period revenue/expense remain visible
        assertEquals(3_700_000L, postCloseBundle.incomeStatement.netIncome)

        // Verify ledger running balance on Cash
        val cashLedger = engine.buildLedgerRows(cash, postCloseEntries)
        assertEquals(4, cashLedger.size)
        assertEquals(1_400_000L, cashLedger.last().runningBalance)
    }

    private fun postedEntry(
        id: String,
        date: LocalDate,
        desc: String,
        debitAcc: String,
        creditAcc: String,
        amount: Long
    ): JournalEntry = JournalEntry(
        id = id,
        journalNumber = "JRN-$id",
        date = date,
        description = desc,
        type = JournalType.GENERAL,
        status = JournalStatus.POSTED,
        periodId = openPeriod.id,
        lines = listOf(
            JournalLine("${id}-d", id, debitAcc, debit = amount, credit = 0L, lineOrder = 0),
            JournalLine("${id}-c", id, creditAcc, debit = 0L, credit = amount, lineOrder = 1)
        )
    )
}
