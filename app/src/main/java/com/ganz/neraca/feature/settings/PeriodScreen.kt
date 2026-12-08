package com.ganz.neraca.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.core.designsystem.ConfirmActionDialog
import com.ganz.neraca.core.designsystem.ErrorBanner
import com.ganz.neraca.core.designsystem.NeracaCard
import com.ganz.neraca.core.designsystem.NeracaTheme
import com.ganz.neraca.core.designsystem.SectionHeader
import com.ganz.neraca.core.designsystem.StatusBadge
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.PeriodStatus
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreatePeriodDialog by remember { mutableStateOf(false) }
    var periodToggleTarget by remember { mutableStateOf<AccountingPeriod?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Periode Akuntansi") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 28.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.errorMessage != null) {
                item { ErrorBanner(state.errorMessage!!, onDismiss = viewModel::clearMessages) }
            }

            if (state.infoMessage != null) {
                item {
                    NeracaCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentPadding = PaddingValues(12.dp),
                        onClick = viewModel::clearMessages
                    ) {
                        Text(
                            text = state.infoMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Daftar Periode",
                    actionLabel = "+ Periode",
                    onAction = { showCreatePeriodDialog = true }
                )
            }

            items(state.periods, key = { it.id }) { period ->
                val isActive = period.id == state.settings.activePeriodId
                val semantic = NeracaTheme.semantic
                NeracaCard(
                    onClick = { viewModel.selectActivePeriod(period.id) },
                    borderColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(period.name, style = MaterialTheme.typography.titleSmall)
                                if (isActive) {
                                    StatusBadge(
                                        text = "Aktif",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${DateUtils.formatShort(period.startDate)} – ${DateUtils.formatShort(period.endDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(
                                text = period.status.label,
                                containerColor = if (period.status == PeriodStatus.OPEN) semantic.incomeContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (period.status == PeriodStatus.OPEN) semantic.income else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { periodToggleTarget = period }) {
                                Icon(
                                    imageVector = if (period.status == PeriodStatus.OPEN) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                    contentDescription = if (period.status == PeriodStatus.OPEN) "Tutup Periode" else "Buka Kembali"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePeriodDialog) {
        CreatePeriodDialog(
            onDismiss = { showCreatePeriodDialog = false },
            onConfirm = { ym ->
                showCreatePeriodDialog = false
                viewModel.createMonthlyPeriod(ym)
            }
        )
    }

    if (periodToggleTarget != null) {
        val target = periodToggleTarget!!
        val isClosing = target.status == PeriodStatus.OPEN
        ConfirmActionDialog(
            title = if (isClosing) "Tutup Periode ${target.name}?" else "Buka Kembali ${target.name}?",
            message = if (isClosing) {
                "Periode yang ditutup tidak menerima transaksi atau posting jurnal baru sebelum dibuka kembali."
            } else {
                "Periode akan dibuka kembali agar transaksi dan jurnal penyesuaian dapat dicatat."
            },
            confirmLabel = if (isClosing) "Tutup Periode" else "Buka Periode",
            onConfirm = {
                periodToggleTarget = null
                viewModel.togglePeriodStatus(target)
            },
            onDismiss = { periodToggleTarget = null }
        )
    }
}

@Composable
private fun CreatePeriodDialog(
    onDismiss: () -> Unit,
    onConfirm: (YearMonth) -> Unit
) {
    var selectedYm by remember { mutableStateOf(YearMonth.now()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Periode Bulanan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pilih bulan dan tahun untuk periode akuntansi baru:", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { selectedYm = selectedYm.minusMonths(1) }) { Text("←") }
                    Text(DateUtils.formatMonthYear(selectedYm), style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { selectedYm = selectedYm.plusMonths(1) }) { Text("→") }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedYm) }) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Buat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
