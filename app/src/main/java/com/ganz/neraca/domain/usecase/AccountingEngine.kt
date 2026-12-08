package com.ganz.neraca.domain.usecase

import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountSubType
import com.ganz.neraca.domain.model.AccountType
import com.ganz.neraca.domain.model.AccountWithBalance
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.BalanceSheetReport
import com.ganz.neraca.domain.model.CashFlowCategory
import com.ganz.neraca.domain.model.CashFlowItem
import com.ganz.neraca.domain.model.CashFlowStatementReport
import com.ganz.neraca.domain.model.DashboardSummary
import com.ganz.neraca.domain.model.EquityChangeReport
import com.ganz.neraca.domain.model.FinancialReportBundle
import com.ganz.neraca.domain.model.FixedAssetDepreciation
import com.ganz.neraca.domain.model.IncomeStatementReport
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.JournalLine
import com.ganz.neraca.domain.model.JournalStatus
import com.ganz.neraca.domain.model.JournalType
import com.ganz.neraca.domain.model.LedgerRow
import com.ganz.neraca.domain.model.MonthlyFlowPoint
import com.ganz.neraca.domain.model.NormalBalance
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.model.ReportLineItem
import com.ganz.neraca.domain.model.Transaction
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import kotlin.math.abs

class AccountingEngine @Inject constructor() {

    fun computeBalance(type: AccountType, totalDebit: Long, totalCredit: Long): Long {
        return when (type.normalBalance) {
            NormalBalance.DEBIT -> totalDebit - totalCredit
            NormalBalance.CREDIT -> totalCredit - totalDebit
        }
    }

    fun validateJournalLines(lines: List<JournalLine>): Result<Unit> {
        if (lines.size < 2) {
            return Result.failure(IllegalArgumentException("Jurnal minimal harus memiliki 2 baris (debit dan kredit)."))
        }
        for ((index, line) in lines.withIndex()) {
            if (line.accountId.isBlank()) {
                return Result.failure(IllegalArgumentException("Baris ke-${index + 1} belum memilih akun."))
            }
            if (line.debit < 0L || line.credit < 0L) {
                return Result.failure(IllegalArgumentException("Nominal debit/kredit tidak boleh bernilai negatif."))
            }
            if (line.debit > 0L && line.credit > 0L) {
                return Result.failure(IllegalArgumentException("Baris ke-${index + 1} tidak boleh mengisi debit dan kredit sekaligus."))
            }
            if (line.debit == 0L && line.credit == 0L) {
                return Result.failure(IllegalArgumentException("Baris ke-${index + 1} harus memiliki nilai debit atau kredit lebih dari 0."))
            }
        }
        val totalDebit = lines.sumOf { it.debit }
        val totalCredit = lines.sumOf { it.credit }
        if (totalDebit <= 0L) {
            return Result.failure(IllegalArgumentException("Total nominal jurnal harus lebih dari 0."))
        }
        if (totalDebit != totalCredit) {
            return Result.failure(IllegalArgumentException("Jurnal tidak seimbang: Total Debit ($totalDebit) != Total Kredit ($totalCredit)."))
        }
        return Result.success(Unit)
    }

    fun validateJournalForPosting(entry: JournalEntry, period: AccountingPeriod?): Result<Unit> {
        if (entry.status != JournalStatus.DRAFT) {
            return Result.failure(IllegalStateException("Hanya jurnal berstatus Draft yang dapat diposting."))
        }
        if (period == null) {
            return Result.failure(IllegalStateException("Periode akuntansi tidak ditemukan."))
        }
        if (period.status == PeriodStatus.CLOSED) {
            return Result.failure(IllegalStateException("Periode ${period.name} sudah ditutup. Buka kembali periode terlebih dahulu untuk memposting jurnal."))
        }
        if (entry.description.isBlank()) {
            return Result.failure(IllegalArgumentException("Keterangan jurnal wajib diisi."))
        }
        return validateJournalLines(entry.lines)
    }

    fun validateTransaction(transaction: Transaction, period: AccountingPeriod?): Result<Unit> {
        if (transaction.amount <= 0L) {
            return Result.failure(IllegalArgumentException("Nominal transaksi harus lebih dari 0."))
        }
        if (transaction.description.isBlank()) {
            return Result.failure(IllegalArgumentException("Keterangan transaksi wajib diisi."))
        }
        if (transaction.debitAccountId.isBlank() || transaction.creditAccountId.isBlank()) {
            return Result.failure(IllegalArgumentException("Akun debit dan akun kredit wajib dipilih."))
        }
        if (transaction.debitAccountId == transaction.creditAccountId) {
            return Result.failure(IllegalArgumentException("Akun debit dan akun kredit tidak boleh sama."))
        }
        if (period == null) {
            return Result.failure(IllegalStateException("Periode akuntansi tidak valid."))
        }
        if (period.status == PeriodStatus.CLOSED) {
            return Result.failure(IllegalStateException("Periode ${period.name} sudah ditutup dan tidak dapat menerima transaksi baru."))
        }
        return Result.success(Unit)
    }

    fun buildJournalLinesForTransaction(
        transaction: Transaction,
        journalEntryId: String
    ): List<JournalLine> {
        return listOf(
            JournalLine(
                id = UUID.randomUUID().toString(),
                journalEntryId = journalEntryId,
                accountId = transaction.debitAccountId,
                description = transaction.description,
                debit = transaction.amount,
                credit = 0L,
                lineOrder = 0
            ),
            JournalLine(
                id = UUID.randomUUID().toString(),
                journalEntryId = journalEntryId,
                accountId = transaction.creditAccountId,
                description = transaction.description,
                debit = 0L,
                credit = transaction.amount,
                lineOrder = 1
            )
        )
    }

    fun buildReversingJournal(
        original: JournalEntry,
        reversalDate: LocalDate,
        journalNumber: String,
        periodId: String
    ): Result<JournalEntry> {
        if (original.status != JournalStatus.POSTED) {
            return Result.failure(IllegalStateException("Hanya jurnal berstatus Diposting yang dapat dibuatkan jurnal pembalik."))
        }
        val newId = UUID.randomUUID().toString()
        val reversedLines = original.lines.mapIndexed { idx, line ->
            JournalLine(
                id = UUID.randomUUID().toString(),
                journalEntryId = newId,
                accountId = line.accountId,
                accountCode = line.accountCode,
                accountName = line.accountName,
                accountType = line.accountType,
                description = "Pembalik: ${line.description.ifBlank { original.description }}",
                debit = line.credit,
                credit = line.debit,
                lineOrder = idx
            )
        }
        val reversingEntry = JournalEntry(
            id = newId,
            journalNumber = journalNumber,
            date = reversalDate,
            description = "Koreksi / Pembalik ${original.journalNumber}: ${original.description}",
            type = JournalType.REVERSING,
            status = JournalStatus.POSTED,
            transactionId = null,
            periodId = periodId,
            reversedFromJournalId = original.id,
            lines = reversedLines,
            createdAt = System.currentTimeMillis(),
            postedAt = System.currentTimeMillis()
        )
        return Result.success(reversingEntry)
    }

    fun calculateAnnualDepreciation(asset: FixedAssetDepreciation): Result<Long> {
        if (asset.usefulLifeYears <= 0) {
            return Result.failure(IllegalArgumentException("Umur manfaat aset harus lebih dari 0 tahun."))
        }
        if (asset.acquisitionCost <= asset.salvageValue) {
            return Result.failure(IllegalArgumentException("Harga perolehan harus lebih besar dari nilai residu."))
        }
        val depreciableBase = asset.acquisitionCost - asset.salvageValue
        val annualDepreciation = depreciableBase / asset.usefulLifeYears
        return Result.success(annualDepreciation)
    }

    fun buildDepreciationJournal(
        asset: FixedAssetDepreciation,
        period: AccountingPeriod,
        postedEntries: List<JournalEntry>,
        journalNumber: String
    ): Result<JournalEntry> {
        val annualResult = calculateAnnualDepreciation(asset)
        if (annualResult.isFailure) return Result.failure(annualResult.exceptionOrNull()!!)

        val annualDepreciation = annualResult.getOrThrow()
        val monthlyDepreciation = annualDepreciation / 12L
        if (monthlyDepreciation <= 0L) {
            return Result.failure(IllegalArgumentException("Nilai penyusutan bulanan terlalu kecil (0)."))
        }

        val depreciableBase = asset.acquisitionCost - asset.salvageValue

        val priorAccumulated = postedEntries
            .filter { it.status == JournalStatus.POSTED || it.status == JournalStatus.REVERSED }
            .flatMap { it.lines }
            .filter { it.accountId == asset.accumulatedDepreciationAccountId }
            .sumOf { it.credit - it.debit }

        if (priorAccumulated >= depreciableBase) {
            return Result.failure(IllegalStateException("Aset sudah disusutkan penuh hingga nilai residu."))
        }

        val effectiveDepreciation = minOf(monthlyDepreciation, depreciableBase - priorAccumulated)

        val duplicateCheck = postedEntries.any { entry ->
            entry.type == JournalType.ADJUSTING &&
                entry.periodId == period.id &&
                entry.lines.any { it.accountId == asset.accumulatedDepreciationAccountId }
        }
        if (duplicateCheck) {
            return Result.failure(IllegalStateException("Jurnal penyusutan untuk aset ini pada periode ${period.name} sudah diposting."))
        }

        val newId = UUID.randomUUID().toString()
        val lines = listOf(
            JournalLine(
                id = UUID.randomUUID().toString(),
                journalEntryId = newId,
                accountId = asset.depreciationExpenseAccountId,
                description = "Beban Penyusutan Periode ${period.name}",
                debit = effectiveDepreciation,
                credit = 0L,
                lineOrder = 0
            ),
            JournalLine(
                id = UUID.randomUUID().toString(),
                journalEntryId = newId,
                accountId = asset.accumulatedDepreciationAccountId,
                description = "Akumulasi Penyusutan Periode ${period.name}",
                debit = 0L,
                credit = effectiveDepreciation,
                lineOrder = 1
            )
        )

        val entry = JournalEntry(
            id = newId,
            journalNumber = journalNumber,
            date = period.endDate,
            description = "Jurnal Penyesuaian Penyusutan Aset Periode ${period.name}",
            type = JournalType.ADJUSTING,
            status = JournalStatus.POSTED,
            transactionId = null,
            periodId = period.id,
            lines = lines,
            createdAt = System.currentTimeMillis(),
            postedAt = System.currentTimeMillis()
        )
        return validateJournalLines(entry.lines).map { entry }
    }

    fun buildClosingJournal(
        period: AccountingPeriod,
        accounts: List<Account>,
        postedEntries: List<JournalEntry>,
        retainedEarningsAccount: Account,
        journalNumber: String
    ): Result<JournalEntry> {
        if (period.status == PeriodStatus.CLOSED) {
            return Result.failure(IllegalStateException("Periode ${period.name} sudah ditutup."))
        }
        val existingClosing = postedEntries.any {
            it.periodId == period.id && it.type == JournalType.CLOSING && it.status == JournalStatus.POSTED
        }
        if (existingClosing) {
            return Result.failure(IllegalStateException("Jurnal penutup untuk periode ${period.name} sudah ada."))
        }
        val effectiveEntries = postedEntries.filter {
            (it.status == JournalStatus.POSTED || it.status == JournalStatus.REVERSED) &&
                it.type != JournalType.CLOSING &&
                !it.date.isBefore(period.startDate) &&
                !it.date.isAfter(period.endDate)
        }
        val accountMap = accounts.associateBy { it.id }
        val lineTotals = mutableMapOf<String, Pair<Long, Long>>()
        for (entry in effectiveEntries) {
            for (line in entry.lines) {
                val prev = lineTotals[line.accountId] ?: (0L to 0L)
                lineTotals[line.accountId] = (prev.first + line.debit) to (prev.second + line.credit)
            }
        }

        val newId = UUID.randomUUID().toString()
        val closingLines = mutableListOf<JournalLine>()
        var order = 0
        var totalRevenue = 0L
        var totalExpense = 0L

        for (account in accounts.sortedBy { it.code }) {
            if (account.type != AccountType.REVENUE && account.type != AccountType.EXPENSE) continue
            val (d, c) = lineTotals[account.id] ?: continue
            val bal = computeBalance(account.type, d, c)
            if (bal == 0L) continue

            if (account.type == AccountType.REVENUE) {
                totalRevenue += bal
                closingLines += JournalLine(
                    id = UUID.randomUUID().toString(),
                    journalEntryId = newId,
                    accountId = account.id,
                    accountCode = account.code,
                    accountName = account.name,
                    accountType = account.type,
                    description = "Penutupan ${account.name}",
                    debit = if (bal > 0) bal else 0L,
                    credit = if (bal < 0) abs(bal) else 0L,
                    lineOrder = order++
                )
            } else {
                totalExpense += bal
                closingLines += JournalLine(
                    id = UUID.randomUUID().toString(),
                    journalEntryId = newId,
                    accountId = account.id,
                    accountCode = account.code,
                    accountName = account.name,
                    accountType = account.type,
                    description = "Penutupan ${account.name}",
                    debit = if (bal < 0) abs(bal) else 0L,
                    credit = if (bal > 0) bal else 0L,
                    lineOrder = order++
                )
            }
        }

        if (closingLines.isEmpty()) {
            return Result.failure(IllegalStateException("Tidak ada saldo pendapatan atau beban pada periode ${period.name} untuk ditutup."))
        }

        val netIncome = totalRevenue - totalExpense
        if (netIncome != 0L) {
            closingLines += JournalLine(
                id = UUID.randomUUID().toString(),
                journalEntryId = newId,
                accountId = retainedEarningsAccount.id,
                accountCode = retainedEarningsAccount.code,
                accountName = retainedEarningsAccount.name,
                accountType = retainedEarningsAccount.type,
                description = if (netIncome > 0) "Laba bersih periode ${period.name}" else "Rugi bersih periode ${period.name}",
                debit = if (netIncome < 0) abs(netIncome) else 0L,
                credit = if (netIncome > 0) netIncome else 0L,
                lineOrder = order
            )
        }

        val entry = JournalEntry(
            id = newId,
            journalNumber = journalNumber,
            date = period.endDate,
            description = "Jurnal Penutup Periode ${period.name}",
            type = JournalType.CLOSING,
            status = JournalStatus.POSTED,
            transactionId = null,
            periodId = period.id,
            lines = closingLines,
            createdAt = System.currentTimeMillis(),
            postedAt = System.currentTimeMillis()
        )
        return validateJournalLines(entry.lines).map { entry }
    }

    fun buildLedgerRows(
        account: Account,
        entries: List<JournalEntry>,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null
    ): List<LedgerRow> {
        val postedEntries = entries
            .filter { it.status == JournalStatus.POSTED || it.status == JournalStatus.REVERSED }
            .sortedWith(compareBy<JournalEntry> { it.date }.thenBy { it.createdAt }.thenBy { it.journalNumber })

        val rows = mutableListOf<LedgerRow>()
        var runningBalance = 0L

        if (startDate != null) {
            val priorEntries = postedEntries.filter { it.date.isBefore(startDate) }
            var openingDebit = 0L
            var openingCredit = 0L
            for (entry in priorEntries) {
                for (line in entry.lines) {
                    if (line.accountId == account.id) {
                        openingDebit += line.debit
                        openingCredit += line.credit
                    }
                }
            }
            runningBalance = computeBalance(account.type, openingDebit, openingCredit)

            rows += LedgerRow(
                journalEntryId = "opening-${account.id}",
                journalNumber = "SALDO-AWAL",
                date = startDate,
                description = "Saldo Awal Periode",
                journalType = JournalType.OPENING,
                debit = if (account.type.normalBalance == NormalBalance.DEBIT && runningBalance > 0) runningBalance else 0L,
                credit = if (account.type.normalBalance == NormalBalance.CREDIT && runningBalance > 0) runningBalance else 0L,
                runningBalance = runningBalance
            )
        }

        val periodEntries = postedEntries.filter { entry ->
            (startDate == null || !entry.date.isBefore(startDate)) &&
                (endDate == null || !entry.date.isAfter(endDate))
        }

        for (entry in periodEntries) {
            for (line in entry.lines) {
                if (line.accountId == account.id) {
                    runningBalance += computeBalance(account.type, line.debit, line.credit)
                    rows += LedgerRow(
                        journalEntryId = entry.id,
                        journalNumber = entry.journalNumber,
                        date = entry.date,
                        description = line.description.ifBlank { entry.description },
                        journalType = entry.type,
                        debit = line.debit,
                        credit = line.credit,
                        runningBalance = runningBalance
                    )
                }
            }
        }
        return rows
    }

    fun computeAccountBalances(
        accounts: List<Account>,
        entries: List<JournalEntry>,
        upToDate: LocalDate? = null,
        excludeClosing: Boolean = false
    ): List<AccountWithBalance> {
        val validEntries = entries.filter { entry ->
            (entry.status == JournalStatus.POSTED || entry.status == JournalStatus.REVERSED) &&
                (upToDate == null || !entry.date.isAfter(upToDate)) &&
                (!excludeClosing || entry.type != JournalType.CLOSING)
        }
        val totals = mutableMapOf<String, Pair<Long, Long>>()
        for (entry in validEntries) {
            for (line in entry.lines) {
                val current = totals[line.accountId] ?: (0L to 0L)
                totals[line.accountId] = (current.first + line.debit) to (current.second + line.credit)
            }
        }
        return accounts.sortedBy { it.code }.map { account ->
            val (d, c) = totals[account.id] ?: (0L to 0L)
            AccountWithBalance(
                account = account,
                totalDebit = d,
                totalCredit = c,
                balance = computeBalance(account.type, d, c)
            )
        }
    }

    fun buildDashboardSummary(
        accounts: List<Account>,
        entries: List<JournalEntry>,
        transactions: List<Transaction>,
        activePeriod: AccountingPeriod?,
        referenceDate: LocalDate = LocalDate.now()
    ): DashboardSummary {
        val allBalances = computeAccountBalances(accounts, entries)
        val totalAssets = allBalances.filter { it.account.type == AccountType.ASSET }.sumOf { it.balance }
        val totalLiabilities = allBalances.filter { it.account.type == AccountType.LIABILITY }.sumOf { it.balance }
        val baseEquity = allBalances.filter { it.account.type == AccountType.EQUITY }.sumOf { it.balance }
        val unclosedRevenue = allBalances.filter { it.account.type == AccountType.REVENUE }.sumOf { it.balance }
        val unclosedExpense = allBalances.filter { it.account.type == AccountType.EXPENSE }.sumOf { it.balance }
        val totalEquity = baseEquity + (unclosedRevenue - unclosedExpense)

        val cashAccounts = allBalances.filter {
            it.account.type == AccountType.ASSET && it.account.subType.isLiquidAsset && it.account.isActive
        }
        val liquidCashTotal = cashAccounts.sumOf { it.balance }

        val periodStart = activePeriod?.startDate ?: referenceDate.withDayOfMonth(1)
        val periodEnd = activePeriod?.endDate ?: referenceDate.withDayOfMonth(referenceDate.lengthOfMonth())
        val periodIncomeStatement = buildIncomeStatement(
            accounts = accounts,
            entries = entries,
            startDate = periodStart,
            endDate = periodEnd,
            periodName = activePeriod?.name ?: DateUtils.formatMonthYear(YearMonth.from(referenceDate))
        )

        val accountMap = accounts.associateBy { it.id }
        val currentMonth = YearMonth.from(referenceDate)
        val months = (5 downTo 0).map { currentMonth.minusMonths(it.toLong()) }
        val postedNonClosing = entries.filter {
            (it.status == JournalStatus.POSTED || it.status == JournalStatus.REVERSED) &&
                it.type != JournalType.CLOSING
        }

        val monthlyFlow = months.map { ym ->
            val start = ym.atDay(1)
            val end = ym.atEndOfMonth()
            var income = 0L
            var expense = 0L
            for (entry in postedNonClosing) {
                if (!entry.date.isBefore(start) && !entry.date.isAfter(end)) {
                    for (line in entry.lines) {
                        val type = line.accountType ?: accountMap[line.accountId]?.type
                        if (type == AccountType.REVENUE) {
                            income += (line.credit - line.debit)
                        } else if (type == AccountType.EXPENSE) {
                            expense += (line.debit - line.credit)
                        }
                    }
                }
            }
            MonthlyFlowPoint(
                month = ym,
                label = DateUtils.formatShortMonth(ym),
                income = maxOf(0L, income),
                expense = maxOf(0L, expense)
            )
        }

        return DashboardSummary(
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            totalEquity = totalEquity,
            periodIncome = periodIncomeStatement.totalRevenue,
            periodExpense = periodIncomeStatement.totalExpense,
            netIncomePeriod = periodIncomeStatement.netIncome,
            liquidCashTotal = liquidCashTotal,
            cashAccounts = cashAccounts,
            recentTransactions = transactions.take(5),
            monthlyFlow = monthlyFlow,
            activePeriod = activePeriod
        )
    }

    fun buildIncomeStatement(
        accounts: List<Account>,
        entries: List<JournalEntry>,
        startDate: LocalDate,
        endDate: LocalDate,
        periodName: String
    ): IncomeStatementReport {
        val periodEntries = entries.filter { entry ->
            (entry.status == JournalStatus.POSTED || entry.status == JournalStatus.REVERSED) &&
                entry.type != JournalType.CLOSING &&
                !entry.date.isBefore(startDate) &&
                !entry.date.isAfter(endDate)
        }
        val totals = mutableMapOf<String, Pair<Long, Long>>()
        for (entry in periodEntries) {
            for (line in entry.lines) {
                val prev = totals[line.accountId] ?: (0L to 0L)
                totals[line.accountId] = (prev.first + line.debit) to (prev.second + line.credit)
            }
        }

        val revenueItems = accounts
            .filter { it.type == AccountType.REVENUE }
            .sortedBy { it.code }
            .mapNotNull { account ->
                val (d, c) = totals[account.id] ?: return@mapNotNull null
                val bal = computeBalance(account.type, d, c)
                if (bal == 0L) null else ReportLineItem(account.id, account.code, account.name, bal)
            }

        val expenseItems = accounts
            .filter { it.type == AccountType.EXPENSE }
            .sortedBy { it.code }
            .mapNotNull { account ->
                val (d, c) = totals[account.id] ?: return@mapNotNull null
                val bal = computeBalance(account.type, d, c)
                if (bal == 0L) null else ReportLineItem(account.id, account.code, account.name, bal)
            }

        val totalRevenue = revenueItems.sumOf { it.amount }
        val totalExpense = expenseItems.sumOf { it.amount }
        return IncomeStatementReport(
            startDate = startDate,
            endDate = endDate,
            periodName = periodName,
            revenueItems = revenueItems,
            expenseItems = expenseItems,
            totalRevenue = totalRevenue,
            totalExpense = totalExpense,
            netIncome = totalRevenue - totalExpense
        )
    }

    fun buildBalanceSheet(
        accounts: List<Account>,
        entries: List<JournalEntry>,
        asOfDate: LocalDate,
        periodName: String
    ): BalanceSheetReport {
        val balances = computeAccountBalances(accounts, entries, upToDate = asOfDate)
        val assetItems = balances
            .filter { it.account.type == AccountType.ASSET && it.balance != 0L }
            .map { ReportLineItem(it.account.id, it.account.code, it.account.name, it.balance) }
        val liabilityItems = balances
            .filter { it.account.type == AccountType.LIABILITY && it.balance != 0L }
            .map { ReportLineItem(it.account.id, it.account.code, it.account.name, it.balance) }
        val equityItems = balances
            .filter { it.account.type == AccountType.EQUITY && it.balance != 0L }
            .map { ReportLineItem(it.account.id, it.account.code, it.account.name, it.balance) }

        val unclosedRevenue = balances.filter { it.account.type == AccountType.REVENUE }.sumOf { it.balance }
        val unclosedExpense = balances.filter { it.account.type == AccountType.EXPENSE }.sumOf { it.balance }
        val currentPeriodEarnings = unclosedRevenue - unclosedExpense

        val totalAssets = assetItems.sumOf { it.amount }
        val totalLiabilities = liabilityItems.sumOf { it.amount }
        val totalEquityWithEarnings = equityItems.sumOf { it.amount } + currentPeriodEarnings

        return BalanceSheetReport(
            asOfDate = asOfDate,
            periodName = periodName,
            assetItems = assetItems,
            liabilityItems = liabilityItems,
            equityItems = equityItems,
            currentPeriodEarnings = currentPeriodEarnings,
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            totalEquityWithEarnings = totalEquityWithEarnings
        )
    }

    fun buildCashFlowStatement(
        accounts: List<Account>,
        entries: List<JournalEntry>,
        startDate: LocalDate,
        endDate: LocalDate,
        periodName: String
    ): CashFlowStatementReport {
        val cashAccountIds = accounts
            .filter { it.type == AccountType.ASSET && it.subType.isLiquidAsset }
            .map { it.id }
            .toSet()

        val validEntries = entries.filter {
            (it.status == JournalStatus.POSTED || it.status == JournalStatus.REVERSED) &&
                it.type != JournalType.CLOSING
        }

        val openingCashBalance = validEntries
            .filter { it.date.isBefore(startDate) }
            .flatMap { it.lines }
            .filter { it.accountId in cashAccountIds }
            .sumOf { it.debit - it.credit }

        val accountMap = accounts.associateBy { it.id }
        val operatingInflowMap = linkedMapOf<String, Long>()
        val operatingOutflowMap = linkedMapOf<String, Long>()
        val investingInflowMap = linkedMapOf<String, Long>()
        val investingOutflowMap = linkedMapOf<String, Long>()
        val financingInflowMap = linkedMapOf<String, Long>()
        val financingOutflowMap = linkedMapOf<String, Long>()

        val periodEntries = validEntries.filter {
            !it.date.isBefore(startDate) && !it.date.isAfter(endDate)
        }

        for (entry in periodEntries) {
            val cashLines = entry.lines.filter { it.accountId in cashAccountIds }
            if (cashLines.isEmpty()) continue
            val netCashDelta = cashLines.sumOf { it.debit - it.credit }
            if (netCashDelta == 0L) continue // Internal transfer has 0 net cash delta

            val nonCashLines = entry.lines.filter { it.accountId !in cashAccountIds }
            if (nonCashLines.isEmpty()) continue

            val primaryNonCashLine = nonCashLines.firstOrNull()
            val counterAccount = primaryNonCashLine?.let { accountMap[it.accountId] }
            val label = counterAccount?.name ?: primaryNonCashLine?.accountName ?: entry.description

            val category = classifyCashFlowCategory(counterAccount)

            if (netCashDelta > 0L) {
                when (category) {
                    CashFlowCategory.OPERATING -> operatingInflowMap[label] = (operatingInflowMap[label] ?: 0L) + netCashDelta
                    CashFlowCategory.INVESTING -> investingInflowMap[label] = (investingInflowMap[label] ?: 0L) + netCashDelta
                    CashFlowCategory.FINANCING -> financingInflowMap[label] = (financingInflowMap[label] ?: 0L) + netCashDelta
                }
            } else if (netCashDelta < 0L) {
                val amount = abs(netCashDelta)
                when (category) {
                    CashFlowCategory.OPERATING -> operatingOutflowMap[label] = (operatingOutflowMap[label] ?: 0L) + amount
                    CashFlowCategory.INVESTING -> investingOutflowMap[label] = (investingOutflowMap[label] ?: 0L) + amount
                    CashFlowCategory.FINANCING -> financingOutflowMap[label] = (financingOutflowMap[label] ?: 0L) + amount
                }
            }
        }

        val opInflows = operatingInflowMap.map { CashFlowItem(it.key, it.value, CashFlowCategory.OPERATING) }.sortedByDescending { it.amount }
        val opOutflows = operatingOutflowMap.map { CashFlowItem(it.key, it.value, CashFlowCategory.OPERATING) }.sortedByDescending { it.amount }
        val netOp = opInflows.sumOf { it.amount } - opOutflows.sumOf { it.amount }

        val invInflows = investingInflowMap.map { CashFlowItem(it.key, it.value, CashFlowCategory.INVESTING) }.sortedByDescending { it.amount }
        val invOutflows = investingOutflowMap.map { CashFlowItem(it.key, it.value, CashFlowCategory.INVESTING) }.sortedByDescending { it.amount }
        val netInv = invInflows.sumOf { it.amount } - invOutflows.sumOf { it.amount }

        val finInflows = financingInflowMap.map { CashFlowItem(it.key, it.value, CashFlowCategory.FINANCING) }.sortedByDescending { it.amount }
        val finOutflows = financingOutflowMap.map { CashFlowItem(it.key, it.value, CashFlowCategory.FINANCING) }.sortedByDescending { it.amount }
        val netFin = finInflows.sumOf { it.amount } - finOutflows.sumOf { it.amount }

        val allInflows = opInflows + invInflows + finInflows
        val allOutflows = opOutflows + invOutflows + finOutflows
        val totalInflow = allInflows.sumOf { it.amount }
        val totalOutflow = allOutflows.sumOf { it.amount }
        val netCashFlow = totalInflow - totalOutflow

        return CashFlowStatementReport(
            startDate = startDate,
            endDate = endDate,
            periodName = periodName,
            openingCashBalance = openingCashBalance,
            operatingInflows = opInflows,
            operatingOutflows = opOutflows,
            netOperatingCash = netOp,
            investingInflows = invInflows,
            investingOutflows = invOutflows,
            netInvestingCash = netInv,
            financingInflows = finInflows,
            financingOutflows = finOutflows,
            netFinancingCash = netFin,
            inflows = allInflows,
            outflows = allOutflows,
            totalInflow = totalInflow,
            totalOutflow = totalOutflow,
            netCashFlow = netCashFlow,
            closingCashBalance = openingCashBalance + netCashFlow
        )
    }

    private fun classifyCashFlowCategory(counterAccount: Account?): CashFlowCategory {
        if (counterAccount == null) return CashFlowCategory.OPERATING
        return when (counterAccount.type) {
            AccountType.REVENUE, AccountType.EXPENSE -> CashFlowCategory.OPERATING
            AccountType.ASSET -> {
                if (counterAccount.subType.isLiquidAsset) CashFlowCategory.OPERATING
                else CashFlowCategory.INVESTING
            }
            AccountType.LIABILITY -> CashFlowCategory.FINANCING
            AccountType.EQUITY -> CashFlowCategory.FINANCING
        }
    }

    fun buildEquityChangeStatement(
        accounts: List<Account>,
        entries: List<JournalEntry>,
        startDate: LocalDate,
        endDate: LocalDate,
        periodName: String
    ): EquityChangeReport {
        val accountMap = accounts.associateBy { it.id }
        val equityIds = accounts.filter { it.type == AccountType.EQUITY }.map { it.id }.toSet()

        val validEntries = entries.filter {
            it.status == JournalStatus.POSTED || it.status == JournalStatus.REVERSED
        }

        // Beginning equity before startDate includes historical equity + unclosed prior revenue/expense
        var beginningEquity = 0L
        for (entry in validEntries.filter { it.date.isBefore(startDate) }) {
            for (line in entry.lines) {
                val type = line.accountType ?: accountMap[line.accountId]?.type
                when (type) {
                    AccountType.EQUITY, AccountType.REVENUE -> beginningEquity += (line.credit - line.debit)
                    AccountType.EXPENSE -> beginningEquity -= (line.debit - line.credit)
                    else -> {}
                }
            }
        }

        var capitalAdditions = 0L
        var drawingsOrReductions = 0L
        for (entry in validEntries.filter {
            it.type != JournalType.CLOSING && !it.date.isBefore(startDate) && !it.date.isAfter(endDate)
        }) {
            for (line in entry.lines) {
                if (line.accountId in equityIds) {
                    capitalAdditions += line.credit
                    drawingsOrReductions += line.debit
                }
            }
        }

        val incomeStatement = buildIncomeStatement(accounts, entries, startDate, endDate, periodName)
        val endingEquity = beginningEquity + capitalAdditions + incomeStatement.netIncome - drawingsOrReductions

        return EquityChangeReport(
            startDate = startDate,
            endDate = endDate,
            periodName = periodName,
            beginningEquity = beginningEquity,
            capitalAdditions = capitalAdditions,
            netIncome = incomeStatement.netIncome,
            drawingsOrReductions = drawingsOrReductions,
            endingEquity = endingEquity
        )
    }

    fun buildFinancialReportBundle(
        accounts: List<Account>,
        entries: List<JournalEntry>,
        period: AccountingPeriod
    ): FinancialReportBundle {
        return FinancialReportBundle(
            balanceSheet = buildBalanceSheet(accounts, entries, period.endDate, period.name),
            incomeStatement = buildIncomeStatement(accounts, entries, period.startDate, period.endDate, period.name),
            cashFlow = buildCashFlowStatement(accounts, entries, period.startDate, period.endDate, period.name),
            equityChange = buildEquityChangeStatement(accounts, entries, period.startDate, period.endDate, period.name)
        )
    }
}
