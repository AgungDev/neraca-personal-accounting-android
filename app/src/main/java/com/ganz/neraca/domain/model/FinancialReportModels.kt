package com.ganz.neraca.domain.model

import java.time.LocalDate

data class ReportLineItem(
    val accountId: String,
    val accountCode: String,
    val accountName: String,
    val amount: Long
)

data class BalanceSheetReport(
    val asOfDate: LocalDate,
    val periodName: String,
    val assetItems: List<ReportLineItem>,
    val liabilityItems: List<ReportLineItem>,
    val equityItems: List<ReportLineItem>,
    val currentPeriodEarnings: Long,
    val totalAssets: Long,
    val totalLiabilities: Long,
    val totalEquityWithEarnings: Long
) {
    val isBalanced: Boolean get() = totalAssets == (totalLiabilities + totalEquityWithEarnings)
}

data class IncomeStatementReport(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val periodName: String,
    val revenueItems: List<ReportLineItem>,
    val expenseItems: List<ReportLineItem>,
    val totalRevenue: Long,
    val totalExpense: Long,
    val netIncome: Long
)

data class CashFlowItem(
    val label: String,
    val amount: Long,
    val category: CashFlowCategory = CashFlowCategory.OPERATING
)

enum class CashFlowCategory {
    OPERATING,
    INVESTING,
    FINANCING
}

data class CashFlowStatementReport(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val periodName: String,
    val openingCashBalance: Long,
    val operatingInflows: List<CashFlowItem>,
    val operatingOutflows: List<CashFlowItem>,
    val netOperatingCash: Long,
    val investingInflows: List<CashFlowItem>,
    val investingOutflows: List<CashFlowItem>,
    val netInvestingCash: Long,
    val financingInflows: List<CashFlowItem>,
    val financingOutflows: List<CashFlowItem>,
    val netFinancingCash: Long,
    val inflows: List<CashFlowItem>,
    val outflows: List<CashFlowItem>,
    val totalInflow: Long,
    val totalOutflow: Long,
    val netCashFlow: Long,
    val closingCashBalance: Long
)

data class EquityChangeReport(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val periodName: String,
    val beginningEquity: Long,
    val capitalAdditions: Long,
    val netIncome: Long,
    val drawingsOrReductions: Long,
    val endingEquity: Long
)

data class FinancialReportBundle(
    val balanceSheet: BalanceSheetReport,
    val incomeStatement: IncomeStatementReport,
    val cashFlow: CashFlowStatementReport,
    val equityChange: EquityChangeReport
)
