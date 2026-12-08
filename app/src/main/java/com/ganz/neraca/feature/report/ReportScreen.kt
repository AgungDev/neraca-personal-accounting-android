package com.ganz.neraca.feature.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.core.designsystem.AmountText
import com.ganz.neraca.core.designsystem.EmptyStateView
import com.ganz.neraca.core.designsystem.LoadingView
import com.ganz.neraca.core.designsystem.NeracaCard
import com.ganz.neraca.core.designsystem.NeracaTheme
import com.ganz.neraca.core.designsystem.StatusBadge
import com.ganz.neraca.domain.model.BalanceSheetReport
import com.ganz.neraca.domain.model.CashFlowStatementReport
import com.ganz.neraca.domain.model.EquityChangeReport
import com.ganz.neraca.domain.model.IncomeStatementReport
import com.ganz.neraca.domain.model.ReportLineItem
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    contentPadding: PaddingValues,
    viewModel: ReportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Box(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            LoadingView("Menyusun laporan keuangan...")
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Laporan Keuangan", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Disusun otomatis dari jurnal akuntansi yang telah diposting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Period Info (Bound to Settings)
        if (state.selectedPeriod != null) {
            item {
                val selected = state.selectedPeriod!!
                NeracaCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Periode Laporan Aktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                            Text(
                                text = "${selected.name} (${DateUtils.formatShort(selected.startDate)} - ${DateUtils.formatShort(selected.endDate)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        StatusBadge(
                            text = "Terikat Settings",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        // Report Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReportTab.entries) { tab ->
                    FilterChip(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }

        val bundle = state.bundle
        if (bundle == null) {
            item {
                NeracaCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyStateView(
                        icon = Icons.Outlined.Assessment,
                        title = "Belum ada periode laporan",
                        subtitle = "Buat periode akuntansi di Pengaturan untuk melihat laporan keuangan."
                    )
                }
            }
        } else {
            when (state.selectedTab) {
                ReportTab.BALANCE_SHEET -> item { BalanceSheetView(bundle.balanceSheet, state.currencyCode) }
                ReportTab.INCOME_STATEMENT -> item { IncomeStatementView(bundle.incomeStatement, state.currencyCode) }
                ReportTab.CASH_FLOW -> item { CashFlowView(bundle.cashFlow, state.currencyCode) }
                ReportTab.EQUITY_CHANGE -> item { EquityChangeView(bundle.equityChange, state.currencyCode) }
                ReportTab.SUMMARY -> item {
                    SummaryAnalysisView(
                        balanceSheet = bundle.balanceSheet,
                        incomeStatement = bundle.incomeStatement,
                        currencyCode = state.currencyCode
                    )
                }
            }
        }
    }
}

@Composable
private fun BalanceSheetView(report: BalanceSheetReport, currencyCode: String) {
    val semantic = NeracaTheme.semantic
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeracaCard(
            containerColor = if (report.isBalanced) MaterialTheme.colorScheme.primaryContainer else semantic.expenseContainer
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Laporan Posisi Keuangan", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Per ${DateUtils.formatShort(report.asOfDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(
                    text = if (report.isBalanced) "Seimbang" else "Tidak Seimbang",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = if (report.isBalanced) semantic.income else semantic.expense
                )
            }
        }

        ReportSectionCard(
            title = "ASET",
            items = report.assetItems,
            totalLabel = "Total Aset",
            totalAmount = report.totalAssets,
            currencyCode = currencyCode,
            accentColor = MaterialTheme.colorScheme.primary
        )

        ReportSectionCard(
            title = "LIABILITAS",
            items = report.liabilityItems,
            totalLabel = "Total Liabilitas",
            totalAmount = report.totalLiabilities,
            currencyCode = currencyCode,
            accentColor = semantic.expense
        )

        NeracaCard {
            Text("EKUITAS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            if (report.equityItems.isEmpty() && report.currentPeriodEarnings == 0L) {
                Text("Belum ada saldo ekuitas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                report.equityItems.forEach { item ->
                    ReportLineRow("${item.accountCode} ${item.accountName}", item.amount, currencyCode)
                }
                if (report.currentPeriodEarnings != 0L) {
                    ReportLineRow("Laba/Rugi Berjalan (Belum Ditutup)", report.currentPeriodEarnings, currencyCode)
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            ReportTotalRow("Total Ekuitas", report.totalEquityWithEarnings, currencyCode)
            Spacer(Modifier.height(4.dp))
            ReportTotalRow("Total Liabilitas + Ekuitas", report.totalLiabilities + report.totalEquityWithEarnings, currencyCode)
        }
    }
}

@Composable
private fun IncomeStatementView(report: IncomeStatementReport, currencyCode: String) {
    val semantic = NeracaTheme.semantic
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeracaCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Text("Laporan Laba Rugi • ${report.periodName}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (report.netIncome >= 0) "Surplus / Laba Bersih" else "Defisit / Rugi Bersih",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AmountText(
                amount = report.netIncome,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (report.netIncome >= 0) semantic.income else semantic.expense
            )
        }

        ReportSectionCard(
            title = "PENDAPATAN",
            items = report.revenueItems,
            totalLabel = "Total Pendapatan",
            totalAmount = report.totalRevenue,
            currencyCode = currencyCode,
            accentColor = semantic.income
        )

        ReportSectionCard(
            title = "BEBAN",
            items = report.expenseItems,
            totalLabel = "Total Beban",
            totalAmount = report.totalExpense,
            currencyCode = currencyCode,
            accentColor = semantic.expense
        )
    }
}

@Composable
private fun CashFlowView(report: CashFlowStatementReport, currencyCode: String) {
    val semantic = NeracaTheme.semantic
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeracaCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Text("Laporan Arus Kas • ${report.periodName}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Saldo Kas Awal", style = MaterialTheme.typography.labelSmall)
                    AmountText(report.openingCashBalance, currencyCode, style = MaterialTheme.typography.titleSmall)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Saldo Kas Akhir", style = MaterialTheme.typography.labelSmall)
                    AmountText(
                        report.closingCashBalance,
                        currencyCode,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // A. OPERATING ACTIVITIES
        NeracaCard {
            Text("A. AKTIVITAS OPERASIONAL", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            if (report.operatingInflows.isEmpty() && report.operatingOutflows.isEmpty()) {
                Text("Tidak ada transaksi operasional kas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                report.operatingInflows.forEach { item ->
                    ReportLineRow("Inflow: ${item.label}", item.amount, currencyCode, valueColor = semantic.income)
                }
                report.operatingOutflows.forEach { item ->
                    ReportLineRow("Outflow: ${item.label}", -item.amount, currencyCode, valueColor = semantic.expense)
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            ReportTotalRow("Kas Bersih Operasional", report.netOperatingCash, currencyCode)
        }

        // B. INVESTING ACTIVITIES
        NeracaCard {
            Text("B. AKTIVITAS INVESTASI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            if (report.investingInflows.isEmpty() && report.investingOutflows.isEmpty()) {
                Text("Tidak ada transaksi investasi kas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                report.investingInflows.forEach { item ->
                    ReportLineRow("Inflow: ${item.label}", item.amount, currencyCode, valueColor = semantic.income)
                }
                report.investingOutflows.forEach { item ->
                    ReportLineRow("Outflow: ${item.label}", -item.amount, currencyCode, valueColor = semantic.expense)
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            ReportTotalRow("Kas Bersih Investasi", report.netInvestingCash, currencyCode)
        }

        // C. FINANCING ACTIVITIES
        NeracaCard {
            Text("C. AKTIVITAS PENDANAAN", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            if (report.financingInflows.isEmpty() && report.financingOutflows.isEmpty()) {
                Text("Tidak ada transaksi pendanaan kas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                report.financingInflows.forEach { item ->
                    ReportLineRow("Inflow: ${item.label}", item.amount, currencyCode, valueColor = semantic.income)
                }
                report.financingOutflows.forEach { item ->
                    ReportLineRow("Outflow: ${item.label}", -item.amount, currencyCode, valueColor = semantic.expense)
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            ReportTotalRow("Kas Bersih Pendanaan", report.netFinancingCash, currencyCode)
        }

        // SUMMARY RECONCILIATION
        NeracaCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Text("REKONSILIASI ARUS KAS BERSIH", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            ReportTotalRow("Kenaikan / Penurunan Kas Bersih", report.netCashFlow, currencyCode)
            Spacer(Modifier.height(4.dp))
            ReportTotalRow("Saldo Kas Akhir Periode", report.closingCashBalance, currencyCode)
        }
    }
}

@Composable
private fun EquityChangeView(report: EquityChangeReport, currencyCode: String) {
    val semantic = NeracaTheme.semantic
    NeracaCard {
        Text("Laporan Perubahan Ekuitas", style = MaterialTheme.typography.titleMedium)
        Text(report.periodName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        ReportLineRow("Ekuitas Awal Periode", report.beginningEquity, currencyCode)
        ReportLineRow("Penambahan Modal", report.capitalAdditions, currencyCode)
        ReportLineRow(
            label = if (report.netIncome >= 0) "Laba Bersih Periode" else "Rugi Bersih Periode",
            amount = report.netIncome,
            currencyCode = currencyCode,
            valueColor = if (report.netIncome >= 0) semantic.income else semantic.expense
        )
        ReportLineRow("Pengurangan / Prive", -report.drawingsOrReductions, currencyCode)
        Spacer(Modifier.height(10.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))
        ReportTotalRow("Ekuitas Akhir Periode", report.endingEquity, currencyCode)
    }
}

@Composable
private fun SummaryAnalysisView(
    balanceSheet: BalanceSheetReport,
    incomeStatement: IncomeStatementReport,
    currencyCode: String
) {
    val semantic = NeracaTheme.semantic
    val savingsRate = if (incomeStatement.totalRevenue > 0L) {
        ((incomeStatement.netIncome.toFloat() / incomeStatement.totalRevenue.toFloat()) * 100f)
    } else 0f
    val debtRatio = if (balanceSheet.totalAssets > 0L) {
        ((balanceSheet.totalLiabilities.toFloat() / balanceSheet.totalAssets.toFloat()) * 100f)
    } else 0f

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeracaCard {
            Text("Ringkasan Kesehatan Keuangan", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            ReportLineRow("Total Pemasukan", incomeStatement.totalRevenue, currencyCode, semantic.income)
            ReportLineRow("Total Pengeluaran", incomeStatement.totalExpense, currencyCode, semantic.expense)
            ReportLineRow("Surplus / Defisit", incomeStatement.netIncome, currencyCode)
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Rasio Tabungan (Savings Rate)", style = MaterialTheme.typography.bodySmall)
                Text("${String.format(Locale.US, "%.1f", savingsRate)}%", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Rasio Utang terhadap Aset", style = MaterialTheme.typography.bodySmall)
                Text("${String.format(Locale.US, "%.1f", debtRatio)}%", style = MaterialTheme.typography.titleSmall)
            }
        }

        if (incomeStatement.expenseItems.isNotEmpty()) {
            NeracaCard {
                Text("Komposisi Pengeluaran", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                val total = incomeStatement.totalExpense.coerceAtLeast(1L)
                incomeStatement.expenseItems.sortedByDescending { it.amount }.forEach { item ->
                    val ratio = (item.amount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    Column(modifier = Modifier.padding(vertical = 5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.accountName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(8.dp))
                            AmountText(item.amount, currencyCode, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = semantic.expense,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportSectionCard(
    title: String,
    items: List<ReportLineItem>,
    totalLabel: String,
    totalAmount: Long,
    currencyCode: String,
    accentColor: Color
) {
    NeracaCard {
        Text(title, style = MaterialTheme.typography.labelLarge, color = accentColor)
        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) {
            Text(
                text = "Belum ada data pada kategori ini",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            items.forEach { item ->
                ReportLineRow("${item.accountCode} ${item.accountName}", item.amount, currencyCode)
            }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        ReportTotalRow(totalLabel, totalAmount, currencyCode)
    }
}

@Composable
private fun ReportLineRow(
    label: String,
    amount: Long,
    currencyCode: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(10.dp))
        AmountText(
            amount = amount,
            currencyCode = currencyCode,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = valueColor
        )
    }
}

@Composable
private fun ReportTotalRow(label: String, amount: Long, currencyCode: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        AmountText(
            amount = amount,
            currencyCode = currencyCode,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
