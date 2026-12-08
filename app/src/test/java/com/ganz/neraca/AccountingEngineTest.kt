package com.ganz.neraca

import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountSubType
import com.ganz.neraca.domain.model.AccountType
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.FixedAssetDepreciation
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.JournalLine
import com.ganz.neraca.domain.model.JournalStatus
import com.ganz.neraca.domain.model.JournalType
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.usecase.AccountingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AccountingEngineTest {

    private val engine = AccountingEngine()

    private val cash = Account("acc-101", "101", "Kas Tunai", AccountType.ASSET, AccountSubType.CASH)
    private val bank = Account("acc-102", "102", "Bank", AccountType.ASSET, AccountSubType.BANK)
    private val vehicle = Account("acc-106", "106", "Kendaraan Motor", AccountType.ASSET, AccountSubType.OTHER_ASSET)
    private val accumDep = Account("acc-107", "107", "Akumulasi Penyusutan", AccountType.ASSET, AccountSubType.OTHER_ASSET)
    private val shortDebt = Account("acc-201", "201", "Utang Lancar", AccountType.LIABILITY, AccountSubType.CURRENT_LIABILITY)
    private val motorDebt = Account("acc-203", "203", "Utang Kredit Motor", AccountType.LIABILITY, AccountSubType.LONG_TERM_LIABILITY)
    private val capital = Account("acc-301", "301", "Modal Awal", AccountType.EQUITY, AccountSubType.EQUITY)
    private val retained = Account("acc-302", "302", "Laba Ditahan", AccountType.EQUITY, AccountSubType.EQUITY)
    private val salary = Account("acc-401", "401", "Gaji", AccountType.REVENUE, AccountSubType.REVENUE)
    private val food = Account("acc-501", "501", "Makan & Minum", AccountType.EXPENSE, AccountSubType.EXPENSE)
    private val depExp = Account("acc-507", "507", "Beban Penyusutan", AccountType.EXPENSE, AccountSubType.EXPENSE)
    private val interestExp = Account("acc-509", "509", "Beban Bunga Kredit", AccountType.EXPENSE, AccountSubType.EXPENSE)

    private val allAccounts = listOf(cash, bank, vehicle, accumDep, shortDebt, motorDebt, capital, retained, salary, food, depExp, interestExp)

    private val period = AccountingPeriod(
        id = "p-202612",
        name = "Desember 2026",
        startDate = LocalDate.of(2026, 12, 1),
        endDate = LocalDate.of(2026, 12, 31),
        status = PeriodStatus.OPEN
    )

    // 1. Salary Transaction
    @Test
    fun test1_salaryTransaction() {
        val entry = postedEntry("j-sal", LocalDate.of(2026, 12, 1), "Gaji Bulanan", bank.id, salary.id, 12_000_000L)
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(entry), period)

        assertTrue(entry.isBalanced)
        assertEquals(12_000_000L, bundle.incomeStatement.netIncome)
        assertEquals(12_000_000L, bundle.balanceSheet.totalAssets)
        assertEquals(12_000_000L, bundle.balanceSheet.totalEquityWithEarnings)
        assertTrue(bundle.balanceSheet.isBalanced)
    }

    // 2. Expense Transaction
    @Test
    fun test2_expenseTransaction() {
        val capitalEntry = postedEntry("j-cap", LocalDate.of(2026, 12, 1), "Modal Initial", cash.id, capital.id, 1_000_000L)
        val expenseEntry = postedEntry("j-exp", LocalDate.of(2026, 12, 2), "Makan Siang", food.id, cash.id, 150_000L)
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(capitalEntry, expenseEntry), period)

        assertEquals(-150_000L, bundle.incomeStatement.netIncome)
        assertEquals(850_000L, bundle.balanceSheet.totalAssets)
        assertEquals(850_000L, bundle.balanceSheet.totalEquityWithEarnings)
        assertTrue(bundle.balanceSheet.isBalanced)
    }

    // 3. Inter-account Transfer
    @Test
    fun test3_interAccountTransfer() {
        val cap = postedEntry("j-cap", LocalDate.of(2026, 12, 1), "Modal Initial", cash.id, capital.id, 5_000_000L)
        val transfer = postedEntry("j-trf", LocalDate.of(2026, 12, 2), "Transfer Cash ke Bank", bank.id, cash.id, 2_000_000L)
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(cap, transfer), period)

        assertEquals(0L, bundle.incomeStatement.netIncome)
        assertEquals(5_000_000L, bundle.cashFlow.closingCashBalance)
        assertEquals(5_000_000L, bundle.cashFlow.totalInflow) // Only 5M capital inflow, transfer excluded
        assertEquals(0L, bundle.cashFlow.totalOutflow)
    }

    // 4. Loan Received
    @Test
    fun test4_loanReceived() {
        val entry = postedEntry("j-loan", LocalDate.of(2026, 12, 3), "Terima Pinjaman", cash.id, shortDebt.id, 3_000_000L)
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(entry), period)

        assertEquals(3_000_000L, bundle.balanceSheet.totalAssets)
        assertEquals(3_000_000L, bundle.balanceSheet.totalLiabilities)
        assertEquals(0L, bundle.balanceSheet.totalEquityWithEarnings)
        assertTrue(bundle.balanceSheet.isBalanced)
        assertEquals(1, bundle.cashFlow.financingInflows.size)
        assertEquals(3_000_000L, bundle.cashFlow.netFinancingCash)
    }

    // 5. Loan Principal Repayment
    @Test
    fun test5_loanPrincipalRepayment() {
        val loan = postedEntry("j-loan", LocalDate.of(2026, 12, 1), "Pinjaman", cash.id, shortDebt.id, 2_000_000L)
        val repay = postedEntry("j-repay", LocalDate.of(2026, 12, 10), "Bayar Pokok Pinjaman", shortDebt.id, cash.id, 500_000L)
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(loan, repay), period)

        assertEquals(1_500_000L, bundle.balanceSheet.totalAssets)
        assertEquals(1_500_000L, bundle.balanceSheet.totalLiabilities)
        assertEquals(0L, bundle.incomeStatement.netIncome)
        assertEquals(500_000L, bundle.cashFlow.financingOutflows.first().amount)
        assertEquals(1_500_000L, bundle.cashFlow.netFinancingCash)
    }

    // 6. Interest Payment
    @Test
    fun test6_interestPayment() {
        val cap = postedEntry("j-cap", LocalDate.of(2026, 12, 1), "Modal", bank.id, capital.id, 10_000_000L)
        val interest = postedEntry("j-int", LocalDate.of(2026, 12, 15), "Bayar Bunga", interestExp.id, bank.id, 350_000L)
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(cap, interest), period)

        assertEquals(-350_000L, bundle.incomeStatement.netIncome)
        assertEquals(350_000L, bundle.cashFlow.operatingOutflows.first().amount)
    }

    // 7. Fixed Asset Acquisition
    @Test
    fun test7_fixedAssetAcquisition() {
        val entry = JournalEntry(
            id = "j-motor",
            journalNumber = "JRN-MOTOR",
            date = LocalDate.of(2026, 12, 5),
            description = "Pembelian Kredit Motor & DP",
            type = JournalType.GENERAL,
            status = JournalStatus.POSTED,
            periodId = period.id,
            lines = listOf(
                JournalLine("l1", "j-motor", vehicle.id, debit = 30_000_000L, credit = 0L, lineOrder = 0),
                JournalLine("l2", "j-motor", bank.id, debit = 0L, credit = 1_500_000L, lineOrder = 1),
                JournalLine("l3", "j-motor", motorDebt.id, debit = 0L, credit = 28_500_000L, lineOrder = 2)
            )
        )
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(entry), period)

        assertTrue(entry.isBalanced)
        assertEquals(30_000_000L, entry.totalDebit)
        assertEquals(30_000_000L, entry.totalCredit)
        assertEquals(28_500_000L, bundle.balanceSheet.totalAssets) // 30M Motor - 1.5M Bank DP
        assertEquals(28_500_000L, bundle.balanceSheet.totalLiabilities) // 28.5M Motor Debt
        assertTrue(bundle.balanceSheet.isBalanced)
    }

    // 8. Asset Depreciation
    @Test
    fun test8_assetDepreciation() {
        val assetDep = FixedAssetDepreciation(
            assetAccountId = vehicle.id,
            depreciationExpenseAccountId = depExp.id,
            accumulatedDepreciationAccountId = accumDep.id,
            acquisitionCost = 30_000_000L,
            salvageValue = 6_000_000L,
            usefulLifeYears = 5,
            startDate = LocalDate.of(2026, 12, 1)
        )
        val annual = engine.calculateAnnualDepreciation(assetDep).getOrThrow()
        assertEquals(4_800_000L, annual) // (30M - 6M) / 5 = 4.8M / year = 400k / month

        val depEntry = engine.buildDepreciationJournal(assetDep, period, emptyList(), "JRN-DEP-1").getOrThrow()
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(depEntry), period)

        assertEquals(-400_000L, bundle.incomeStatement.netIncome)
        assertEquals(-400_000L, bundle.balanceSheet.totalAssets) // Contra asset credited = -400k balance
        assertEquals(-400_000L, bundle.balanceSheet.totalEquityWithEarnings)
        assertTrue(bundle.balanceSheet.isBalanced)
    }

    // 9. Owner Contribution
    @Test
    fun test9_ownerContribution() {
        val entry = postedEntry("j-cap", LocalDate.of(2026, 12, 1), "Setoran Modal", cash.id, capital.id, 10_000_000L)
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(entry), period)

        assertEquals(10_000_000L, bundle.equityChange.beginningEquity + bundle.equityChange.capitalAdditions)
        assertEquals(10_000_000L, bundle.cashFlow.financingInflows.first().amount)
    }

    // 10. Personal Withdrawal / Prive
    @Test
    fun test10_personalWithdrawal() {
        val cap = postedEntry("j-cap", LocalDate.of(2026, 12, 1), "Modal", cash.id, capital.id, 5_000_000L)
        val prive = postedEntry("j-prive", LocalDate.of(2026, 12, 20), "Prive Pemilik", capital.id, cash.id, 1_000_000L)
        val bundle = engine.buildFinancialReportBundle(allAccounts, listOf(cap, prive), period)

        assertEquals(1_000_000L, bundle.equityChange.drawingsOrReductions)
        assertEquals(4_000_000L, bundle.equityChange.endingEquity)
        assertEquals(1_000_000L, bundle.cashFlow.financingOutflows.first().amount)
    }

    // 11. Opening Balance Calculation
    @Test
    fun test11_openingBalanceCalculation() {
        val priorEntry = postedEntry("j-prior", LocalDate.of(2026, 11, 25), "Gaji Nov", bank.id, salary.id, 5_000_000L)
        val decEntry = postedEntry("j-dec", LocalDate.of(2026, 12, 5), "Makan Dec", food.id, bank.id, 200_000L)

        val rows = engine.buildLedgerRows(bank, listOf(priorEntry, decEntry), startDate = period.startDate, endDate = period.endDate)
        assertEquals(2, rows.size)
        assertEquals("SALDO-AWAL", rows[0].journalNumber)
        assertEquals(5_000_000L, rows[0].runningBalance)
        assertEquals(4_800_000L, rows[1].runningBalance)
    }

    // 12. Ledger Calculation with Running Balance
    @Test
    fun test12_ledgerCalculationWithRunningBalance() {
        val e1 = postedEntry("j1", LocalDate.of(2026, 12, 1), "Pinjaman", cash.id, shortDebt.id, 1_000_000L)
        val e2 = postedEntry("j2", LocalDate.of(2026, 12, 10), "Cicilan", shortDebt.id, cash.id, 300_000L)

        // Liability account (Credit normal balance)
        val debtRows = engine.buildLedgerRows(shortDebt, listOf(e1, e2))
        assertEquals(1_000_000L, debtRows[0].runningBalance)
        assertEquals(700_000L, debtRows[1].runningBalance)

        // Asset account (Debit normal balance)
        val cashRows = engine.buildLedgerRows(cash, listOf(e1, e2))
        assertEquals(1_000_000L, cashRows[0].runningBalance)
        assertEquals(700_000L, cashRows[1].runningBalance)
    }

    // 13. Adjusting Journal Validation
    @Test
    fun test13_adjustingJournalValidation() {
        val validAdjusting = JournalEntry(
            id = "j-adj",
            journalNumber = "JRN-ADJ",
            date = LocalDate.of(2026, 12, 31),
            description = "Penyesuaian Sewa",
            type = JournalType.ADJUSTING,
            status = JournalStatus.DRAFT,
            periodId = period.id,
            lines = listOf(
                JournalLine("l1", "j-adj", food.id, debit = 100_000L, credit = 0L),
                JournalLine("l2", "j-adj", bank.id, debit = 0L, credit = 100_000L)
            )
        )
        val validation = engine.validateJournalForPosting(validAdjusting, period)
        assertTrue(validation.isSuccess)

        val invalidAdjusting = validAdjusting.copy(
            lines = listOf(
                JournalLine("l1", "j-adj", food.id, debit = 100_000L, credit = 0L),
                JournalLine("l2", "j-adj", bank.id, debit = 0L, credit = 50_000L)
            )
        )
        val invalidVal = engine.validateJournalForPosting(invalidAdjusting, period)
        assertTrue(invalidVal.isFailure)
    }

    // 14. Closing Journal & Duplicate Closing Prevention
    @Test
    fun test14_closingJournalAndDuplicateClosingPrevention() {
        val entries = listOf(
            postedEntry("j1", LocalDate.of(2026, 12, 1), "Modal", cash.id, capital.id, 10_000_000L),
            postedEntry("j2", LocalDate.of(2026, 12, 5), "Gaji", bank.id, salary.id, 12_000_000L),
            postedEntry("j3", LocalDate.of(2026, 12, 10), "Makan", food.id, cash.id, 2_000_000L)
        )

        val closingResult = engine.buildClosingJournal(period, allAccounts, entries, retained, "JRN-CLOSE-1")
        assertTrue(closingResult.isSuccess)
        val closingEntry = closingResult.getOrThrow()

        // Verify duplicate closing attempt fails
        val duplicateAttempt = engine.buildClosingJournal(period, allAccounts, entries + closingEntry, retained, "JRN-CLOSE-2")
        assertTrue(duplicateAttempt.isFailure)
        assertEquals("Jurnal penutup untuk periode Desember 2026 sudah ada.", duplicateAttempt.exceptionOrNull()?.message)
    }

    // 15. Cash Flow Classification
    @Test
    fun test15_cashFlowClassification() {
        val entries = listOf(
            postedEntry("j1", LocalDate.of(2026, 12, 1), "Setoran Modal", bank.id, capital.id, 10_000_000L), // Financing
            postedEntry("j2", LocalDate.of(2026, 12, 5), "Pendapatan Gaji", bank.id, salary.id, 12_000_000L), // Operating
            postedEntry("j3", LocalDate.of(2026, 12, 10), "Pembelian Alat", vehicle.id, bank.id, 5_000_000L), // Investing
            postedEntry("j4", LocalDate.of(2026, 12, 15), "Pinjaman Bank", bank.id, motorDebt.id, 8_000_000L) // Financing
        )

        val cf = engine.buildCashFlowStatement(allAccounts, entries, period.startDate, period.endDate, period.name)

        assertEquals(12_000_000L, cf.netOperatingCash)
        assertEquals(-5_000_000L, cf.netInvestingCash)
        assertEquals(18_000_000L, cf.netFinancingCash)
        assertEquals(25_000_000L, cf.netCashFlow)
        assertEquals(25_000_000L, cf.closingCashBalance)
    }

    // 16. Accounting Invariants
    @Test
    fun test16_accountingInvariants() {
        val entries = listOf(
            postedEntry("j1", LocalDate.of(2026, 12, 1), "Modal Initial", cash.id, capital.id, 20_000_000L),
            postedEntry("j2", LocalDate.of(2026, 12, 5), "Gaji", bank.id, salary.id, 15_000_000L),
            postedEntry("j3", LocalDate.of(2026, 12, 10), "Transfer ke Bank", bank.id, cash.id, 5_000_000L),
            postedEntry("j4", LocalDate.of(2026, 12, 12), "Beli Motor Kredit", vehicle.id, bank.id, 2_000_000L), // 2M DP
            postedEntry("j5", LocalDate.of(2026, 12, 15), "Pinjaman Motor", bank.id, motorDebt.id, 10_000_000L)
        )

        // Invariant 1: Total Debit == Total Credit for all entries
        for (entry in entries) {
            assertEquals("Debit != Credit in entry ${entry.journalNumber}", entry.totalDebit, entry.totalCredit)
        }

        // Invariant 2: Assets == Liabilities + Equity in Balance Sheet
        val bs = engine.buildBalanceSheet(allAccounts, entries, period.endDate, period.name)
        assertTrue("Balance sheet not balanced: Assets(${bs.totalAssets}) != Liabilities(${bs.totalLiabilities}) + Equity(${bs.totalEquityWithEarnings})", bs.isBalanced)

        // Invariant 3: Net Cash Change == Net Cash Flow in Cash Flow Statement
        val cf = engine.buildCashFlowStatement(allAccounts, entries, period.startDate, period.endDate, period.name)
        assertEquals(cf.netCashFlow, cf.closingCashBalance - cf.openingCashBalance)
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
        periodId = period.id,
        lines = listOf(
            JournalLine("${id}-d", id, debitAcc, debit = amount, credit = 0L, lineOrder = 0),
            JournalLine("${id}-c", id, creditAcc, debit = 0L, credit = amount, lineOrder = 1)
        )
    )
}
