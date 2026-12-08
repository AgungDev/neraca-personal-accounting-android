package com.ganz.neraca.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.core.designsystem.AmountText
import com.ganz.neraca.core.designsystem.BalanceScaleLogo
import com.ganz.neraca.core.designsystem.EmptyStateView
import com.ganz.neraca.core.designsystem.LoadingView
import com.ganz.neraca.core.designsystem.NeracaCard
import com.ganz.neraca.core.designsystem.NeracaTheme
import com.ganz.neraca.core.designsystem.SectionHeader
import com.ganz.neraca.core.designsystem.StatusBadge
import com.ganz.neraca.domain.model.AccountSubType
import com.ganz.neraca.domain.model.MonthlyFlowPoint
import com.ganz.neraca.domain.model.Transaction
import com.ganz.neraca.domain.model.TransactionStatus
import com.ganz.neraca.domain.model.TransactionType
import com.ganz.neraca.feature.transaction.TransactionFormSheet
import com.ganz.neraca.feature.transaction.TransactionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    contentPadding: PaddingValues,
    onNavigateTransactions: () -> Unit = {},
    onNavigateAccounts: () -> Unit = {},
    onNavigateJournals: () -> Unit = {},
    onNavigateLedger: (String) -> Unit = {},
    onNavigateSettings: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
    transactionViewModel: TransactionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val txState by transactionViewModel.uiState.collectAsStateWithLifecycle()
    val onAddTransaction = { transactionViewModel.openNewForm() }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
                LoadingView("Menyiapkan ringkasan keuangan...")
            }
        } else {
            val currency = state.settings.currencyCode
            val summary = state.summary
            val semantic = NeracaTheme.semantic

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding() + 12.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Minimalist Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                BalanceScaleLogo(
                                    modifier = Modifier.size(26.dp),
                                    primaryColor = MaterialTheme.colorScheme.primary,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    strokeWidthDp = 2.dp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Halo, ${state.settings.userName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = summary.activePeriod?.let { "Periode ${it.name}" } ?: "NERACA Akuntansi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onNavigateSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Pengaturan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Hero Net Worth / Ekuitas & Balance Equation Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Kekayaan Bersih (Ekuitas)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                StatusBadge(
                                    text = "Kas: ${com.ganz.neraca.core.common.CurrencyFormatter.formatCompact(summary.liquidCashTotal, currency)}",
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            AmountText(
                                amount = summary.totalEquity,
                                currencyCode = currency,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Total Aset",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    AmountText(
                                        amount = summary.totalAssets,
                                        currencyCode = currency,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(34.dp)
                                        .background(Color.White.copy(alpha = 0.2f))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Total Kewajiban",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    AmountText(
                                        amount = summary.totalLiabilities,
                                        currencyCode = currency,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Period Income vs Expense Cards
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeracaCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(semantic.incomeContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDownward,
                                        contentDescription = null,
                                        tint = semantic.income,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Pemasukan",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            AmountText(
                                amount = summary.periodIncome,
                                currencyCode = currency,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = semantic.income
                            )
                            Text(
                                text = "Periode berjalan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        NeracaCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(semantic.expenseContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowUpward,
                                        contentDescription = null,
                                        tint = semantic.expense,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Pengeluaran",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            AmountText(
                                amount = summary.periodExpense,
                                currencyCode = currency,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = semantic.expense
                            )
                            Text(
                                text = "Surplus: ${com.ganz.neraca.core.common.CurrencyFormatter.formatCompact(summary.netIncomePeriod, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Quick Actions Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onAddTransaction,
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Catat Transaksi")
                        }
                        FilledTonalButton(
                            onClick = {
                                summary.cashAccounts.firstOrNull()?.let { onNavigateLedger(it.account.id) }
                            },
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Buku Besar")
                        }
                    }
                }

                // Cash & Liquid Assets Carousel
                if (summary.cashAccounts.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Kas & Aset Likuid")
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(summary.cashAccounts, key = { it.account.id }) { item ->
                                NeracaCard(
                                    modifier = Modifier.width(168.dp),
                                    onClick = { onNavigateLedger(item.account.id) },
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = when (item.account.subType) {
                                                AccountSubType.BANK -> Icons.Outlined.AccountBalance
                                                else -> Icons.Outlined.AccountBalanceWallet
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = item.account.code,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = item.account.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    AmountText(
                                        amount = item.balance,
                                        currencyCode = currency,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }

                // Income vs Expense 6-month Bar Chart
                item {
                    SectionHeader(title = "Arus Pemasukan & Pengeluaran")
                    Spacer(Modifier.height(8.dp))
                    NeracaCard(modifier = Modifier.fillMaxWidth()) {
                        IncomeExpenseChart(
                            points = summary.monthlyFlow,
                            incomeColor = semantic.income,
                            expenseColor = semantic.expense,
                            currencyCode = currency
                        )
                    }
                }

                // Recent Transactions
                item {
                    SectionHeader(
                        title = "Transaksi Terbaru",
                        actionLabel = if (summary.recentTransactions.isNotEmpty()) "Lihat Semua" else null,
                        onAction = onNavigateTransactions
                    )
                    Spacer(Modifier.height(8.dp))
                    if (summary.recentTransactions.isEmpty()) {
                        NeracaCard(modifier = Modifier.fillMaxWidth()) {
                            EmptyStateView(
                                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                                title = "Belum ada transaksi",
                                subtitle = "Mulai catat pemasukan, pengeluaran, atau saldo awal kas Anda.",
                                actionLabel = "Catat Sekarang",
                                onAction = onAddTransaction
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            summary.recentTransactions.forEach { tx ->
                                RecentTransactionRow(
                                    transaction = tx,
                                    currencyCode = currency,
                                    onClick = onNavigateTransactions
                                )
                            }
                        }
                    }
                }
            }
        }

        if (txState.isFormOpen) {
            ModalBottomSheet(
                onDismissRequest = transactionViewModel::closeForm,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                TransactionFormSheet(
                    form = txState.form,
                    accounts = txState.accounts,
                    categories = txState.categories,
                    periods = txState.periods,
                    currencyCode = txState.currencyCode,
                    errorMessage = txState.errorMessage,
                    onTypeChange = transactionViewModel::updateFormType,
                    onDateChange = transactionViewModel::updateFormDate,
                    onAmountChange = transactionViewModel::updateFormAmount,
                    onDescriptionChange = transactionViewModel::updateFormDescription,
                    onNotesChange = transactionViewModel::updateFormNotes,
                    onCategorySelect = { catId ->
                        txState.categories.firstOrNull { it.id == catId }?.let { transactionViewModel.updateFormCategory(it) }
                    },
                    onDebitAccountChange = transactionViewModel::updateFormDebitAccount,
                    onCreditAccountChange = transactionViewModel::updateFormCreditAccount,
                    onPeriodChange = transactionViewModel::updateFormPeriod,
                    onSaveDraft = { transactionViewModel.saveTransaction(postImmediately = false) },
                    onSaveAndPost = { transactionViewModel.saveTransaction(postImmediately = true) }
                )
            }
        }
    }
}

@Composable
private fun IncomeExpenseChart(
    points: List<MonthlyFlowPoint>,
    incomeColor: Color,
    expenseColor: Color,
    currencyCode: String
) {
    val maxVal = points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
    val hasAnyData = points.any { it.income > 0L || it.expense > 0L }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "6 Bulan Terakhir",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(color = incomeColor, label = "Pemasukan")
                LegendDot(color = expenseColor, label = "Pengeluaran")
            }
        }

        Spacer(Modifier.height(14.dp))

        if (!hasAnyData) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Grafik akan muncul setelah jurnal pemasukan/pengeluaran diposting",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val gridColor = MaterialTheme.colorScheme.outlineVariant
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.24f).coerceIn(8.dp.toPx(), 18.dp.toPx())
                val gap = 4.dp.toPx()
                val chartHeight = size.height - 6.dp.toPx()

                // Baseline & mid grid
                listOf(0.5f, 1f).forEach { ratio ->
                    val y = chartHeight * ratio
                    drawLine(
                        color = gridColor.copy(alpha = 0.7f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                points.forEachIndexed { index, point ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val incH = (point.income.toFloat() / maxVal.toFloat()) * chartHeight
                    val expH = (point.expense.toFloat() / maxVal.toFloat()) * chartHeight

                    if (point.income > 0L) {
                        val h = incH.coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = incomeColor,
                            topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                    if (point.expense > 0L) {
                        val h = expH.coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = expenseColor,
                            topLeft = Offset(centerX + gap / 2f, chartHeight - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                points.forEach { point ->
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val latest = points.lastOrNull()
            if (latest != null && (latest.income > 0L || latest.expense > 0L)) {
                Text(
                    text = "Bulan ini: +${com.ganz.neraca.core.common.CurrencyFormatter.formatCompact(latest.income, currencyCode)} / -${com.ganz.neraca.core.common.CurrencyFormatter.formatCompact(latest.expense, currencyCode)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecentTransactionRow(
    transaction: Transaction,
    currencyCode: String,
    onClick: () -> Unit
) {
    val semantic = NeracaTheme.semantic
    val (icon, tint, bg) = when (transaction.type) {
        TransactionType.INCOME -> Triple(Icons.Outlined.ArrowDownward, semantic.income, semantic.incomeContainer)
        TransactionType.EXPENSE -> Triple(Icons.Outlined.ArrowUpward, semantic.expense, semantic.expenseContainer)
        TransactionType.TRANSFER -> Triple(Icons.Outlined.SwapHoriz, semantic.transfer, semantic.transferContainer)
        TransactionType.ADJUSTMENT -> Triple(Icons.Outlined.Tune, semantic.warning, semantic.warningContainer)
    }

    NeracaCard(onClick = onClick, contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.description,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${DateUtils.formatShort(transaction.date)} • ${transaction.categoryName ?: transaction.type.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    amount = transaction.amount,
                    currencyCode = currencyCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = when (transaction.type) {
                        TransactionType.INCOME -> semantic.income
                        TransactionType.EXPENSE -> semantic.expense
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                if (transaction.status == TransactionStatus.DRAFT) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Draft",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.warning
                    )
                }
            }
        }
    }
}
