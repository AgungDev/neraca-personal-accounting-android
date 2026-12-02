package com.ganz.neraca.feature.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ganz.neraca.core.common.CurrencyFormatter
import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.core.designsystem.AmountText
import com.ganz.neraca.core.designsystem.ConfirmActionDialog
import com.ganz.neraca.core.designsystem.EmptyStateView
import com.ganz.neraca.core.designsystem.ErrorBanner
import com.ganz.neraca.core.designsystem.LoadingView
import com.ganz.neraca.core.designsystem.NeracaCard
import com.ganz.neraca.core.designsystem.NeracaTheme
import com.ganz.neraca.core.designsystem.StatusBadge
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.JournalStatus
import com.ganz.neraca.domain.model.JournalType
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.feature.transaction.AccountDropdownField
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    contentPadding: PaddingValues,
    viewModel: JournalViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var reverseTarget by remember { mutableStateOf<JournalEntry?>(null) }
    var deleteTargetId by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
                LoadingView("Memuat jurnal akuntansi...")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding() + 12.dp,
                    bottom = contentPadding.calculateBottomPadding() + 88.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Jurnal Akuntansi", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Double-entry: Total Debit selalu sama dengan Total Kredit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.openClosingDialog(true) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.LockClock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Penutup", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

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
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.typeFilter == null,
                                onClick = { viewModel.selectTypeFilter(null) },
                                label = { Text("Semua") }
                            )
                        }
                        items(JournalType.entries) { type ->
                            FilterChip(
                                selected = state.typeFilter == type,
                                onClick = {
                                    viewModel.selectTypeFilter(if (state.typeFilter == type) null else type)
                                },
                                label = { Text(type.label) }
                            )
                        }
                    }
                }

                if (state.entries.isEmpty()) {
                    item {
                        NeracaCard(modifier = Modifier.fillMaxWidth()) {
                            EmptyStateView(
                                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                                title = "Belum ada entri jurnal",
                                subtitle = "Transaksi yang dicatat akan otomatis membuat jurnal, atau buat jurnal umum/penyesuaian manual.",
                                actionLabel = "Buat Jurnal Manual",
                                onAction = { viewModel.openNewJournalForm() }
                            )
                        }
                    }
                } else {
                    items(state.entries, key = { it.id }) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            currencyCode = state.currencyCode,
                            onClick = { viewModel.selectEntry(entry) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { viewModel.openNewJournalForm() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                ),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Buat Jurnal")
        }
    }

    // Detail Sheet
    val selected = state.selectedEntry
    if (selected != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectEntry(null) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            JournalDetailSheet(
                entry = selected,
                currencyCode = state.currencyCode,
                onPost = { viewModel.postDraftJournal(selected) },
                onEdit = { viewModel.openEditJournalForm(selected) },
                onDelete = { deleteTargetId = selected.id },
                onReverse = { reverseTarget = selected }
            )
        }
    }

    // Manual Journal Form Sheet
    if (state.isFormOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeForm,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            JournalFormSheet(
                form = state.form,
                accounts = state.accounts,
                periods = state.periods,
                currencyCode = state.currencyCode,
                errorMessage = state.errorMessage,
                onTypeChange = viewModel::updateFormType,
                onDateChange = viewModel::updateFormDate,
                onDescriptionChange = viewModel::updateFormDescription,
                onPeriodChange = viewModel::updateFormPeriod,
                onAddLine = viewModel::addLine,
                onRemoveLine = viewModel::removeLine,
                onLineAccountChange = viewModel::updateLineAccount,
                onLineDebitChange = viewModel::updateLineDebit,
                onLineCreditChange = viewModel::updateLineCredit,
                onSaveDraft = { viewModel.saveJournal(postImmediately = false) },
                onSaveAndPost = { viewModel.saveJournal(postImmediately = true) }
            )
        }
    }

    // Closing Journal Dialog
    if (state.isClosingDialogOpen) {
        ClosingJournalDialog(
            periods = state.periods,
            initialPeriodId = state.activePeriodId,
            onDismiss = { viewModel.openClosingDialog(false) },
            onConfirm = { periodId, closeAfter ->
                viewModel.generateClosingJournal(periodId, closeAfter)
            }
        )
    }

    if (reverseTarget != null) {
        ConfirmActionDialog(
            title = "Buat Jurnal Pembalik?",
            message = "Sistem akan membuat jurnal pembalik otomatis untuk ${reverseTarget!!.journalNumber} dengan membalik posisi Debit dan Kredit agar jejak audit tetap terjaga.",
            confirmLabel = "Buat Pembalik",
            onConfirm = {
                val target = reverseTarget!!
                reverseTarget = null
                viewModel.reversePostedJournal(target)
            },
            onDismiss = { reverseTarget = null }
        )
    }

    if (deleteTargetId != null) {
        ConfirmActionDialog(
            title = "Hapus Draft Jurnal?",
            message = "Draft jurnal ini akan dihapus permanen.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onConfirm = {
                val id = deleteTargetId!!
                deleteTargetId = null
                viewModel.deleteDraftJournal(id)
            },
            onDismiss = { deleteTargetId = null }
        )
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    currencyCode: String,
    onClick: () -> Unit
) {
    val semantic = NeracaTheme.semantic
    val (badgeBg, badgeText) = when (entry.status) {
        JournalStatus.POSTED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        JournalStatus.DRAFT -> semantic.warningContainer to semantic.warning
        JournalStatus.REVERSED -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }

    NeracaCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = entry.journalNumber,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${DateUtils.formatShort(entry.date)} • ${entry.type.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(text = entry.status.label, containerColor = badgeBg, contentColor = badgeText)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = entry.description,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))

        entry.lines.forEach { line ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${line.accountCode} ${line.accountName}".trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (line.credit > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (line.credit > 0) 14.dp else 0.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (line.debit > 0) {
                    AmountText(
                        amount = line.debit,
                        currencyCode = currencyCode,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                } else {
                    AmountText(
                        amount = line.credit,
                        currencyCode = currencyCode,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalDetailSheet(
    entry: JournalEntry,
    currencyCode: String,
    onPost: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReverse: () -> Unit
) {
    val semantic = NeracaTheme.semantic
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(entry.journalNumber, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            StatusBadge(
                text = entry.status.label,
                containerColor = if (entry.status == JournalStatus.POSTED) MaterialTheme.colorScheme.primaryContainer else semantic.warningContainer,
                contentColor = if (entry.status == JournalStatus.POSTED) MaterialTheme.colorScheme.onPrimaryContainer else semantic.warning
            )
        }
        Text(
            text = "${entry.type.label} • ${DateUtils.formatShort(entry.date)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = entry.description, style = MaterialTheme.typography.titleMedium)

        NeracaCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentPadding = PaddingValues(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Akun", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.4f))
                Text("Debit", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                Text("Kredit", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))
            entry.lines.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${line.accountCode} ${line.accountName}".trim(),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1.4f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (line.debit > 0) CurrencyFormatter.formatPlainNumber(line.debit) else "-",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (line.credit > 0) CurrencyFormatter.formatPlainNumber(line.credit) else "-",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.4f))
                Text(
                    CurrencyFormatter.formatPlainNumber(entry.totalDebit),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    CurrencyFormatter.formatPlainNumber(entry.totalCredit),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (entry.status == JournalStatus.DRAFT) {
            Button(onClick = onPost, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Posting Jurnal")
            }
            if (entry.transactionId == null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ubah")
                    }
                    OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus")
                    }
                }
            }
        } else if (entry.status == JournalStatus.POSTED) {
            OutlinedButton(onClick = onReverse, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buat Jurnal Pembalik (Koreksi)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalFormSheet(
    form: JournalFormState,
    accounts: List<Account>,
    periods: List<AccountingPeriod>,
    currencyCode: String,
    errorMessage: String?,
    onTypeChange: (JournalType) -> Unit,
    onDateChange: (java.time.LocalDate) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPeriodChange: (String) -> Unit,
    onAddLine: () -> Unit,
    onRemoveLine: (String) -> Unit,
    onLineAccountChange: (String, String) -> Unit,
    onLineDebitChange: (String, String) -> Unit,
    onLineCreditChange: (String, String) -> Unit,
    onSaveDraft: () -> Unit,
    onSaveAndPost: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val semantic = NeracaTheme.semantic
    val selectableTypes = listOf(JournalType.GENERAL, JournalType.ADJUSTING)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (form.editingId == null) "Buat Jurnal Manual" else "Ubah Draft Jurnal",
            style = MaterialTheme.typography.titleLarge
        )

        if (errorMessage != null) ErrorBanner(errorMessage)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            selectableTypes.forEachIndexed { idx, type ->
                SegmentedButton(
                    selected = form.type == type,
                    onClick = { onTypeChange(type) },
                    shape = SegmentedButtonDefaults.itemShape(idx, selectableTypes.size),
                    label = { Text(type.label) }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(DateUtils.formatShort(form.date))
            }
            if (periods.isNotEmpty()) {
                val selectedPeriod = periods.firstOrNull { it.id == form.periodId } ?: periods.first()
                var periodExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = periodExpanded,
                    onExpandedChange = { periodExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedPeriod.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Periode") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(periodExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                    ExposedDropdownMenu(
                        expanded = periodExpanded,
                        onDismissRequest = { periodExpanded = false }
                    ) {
                        periods.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.name} (${p.status.label})") },
                                onClick = {
                                    onPeriodChange(p.id)
                                    periodExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = form.description,
            onValueChange = onDescriptionChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Keterangan Jurnal") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Baris Debit & Kredit", style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = onAddLine) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tambah Baris")
            }
        }

        form.lines.forEachIndexed { idx, line ->
            NeracaCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Baris #${idx + 1}", style = MaterialTheme.typography.labelMedium)
                    if (form.lines.size > 2) {
                        IconButton(onClick = { onRemoveLine(line.id) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Hapus baris", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                AccountDropdownField(
                    label = "Pilih Akun",
                    accounts = accounts,
                    selectedAccountId = line.accountId,
                    onSelect = { onLineAccountChange(line.id, it) }
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = line.debitText,
                        onValueChange = { onLineDebitChange(line.id, it) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Debit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                    OutlinedTextField(
                        value = line.creditText,
                        onValueChange = { onLineCreditChange(line.id, it) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Kredit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                }
            }
        }

        // Balance Indicator
        val diff = abs(form.totalDebit - form.totalCredit)
        NeracaCard(
            containerColor = if (form.isBalanced) semantic.incomeContainer else semantic.expenseContainer,
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Total Debit", style = MaterialTheme.typography.labelSmall)
                    AmountText(form.totalDebit, currencyCode, style = MaterialTheme.typography.titleSmall)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Status", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = if (form.isBalanced) "Seimbang" else "Selisih ${CurrencyFormatter.format(diff, currencyCode)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (form.isBalanced) semantic.income else semantic.expense
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Total Kredit", style = MaterialTheme.typography.labelSmall)
                    AmountText(form.totalCredit, currencyCode, style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onSaveDraft, modifier = Modifier.weight(1f)) {
                Text("Simpan Draft")
            }
            Button(
                onClick = onSaveAndPost,
                modifier = Modifier.weight(1f),
                enabled = form.isBalanced && form.description.isNotBlank()
            ) {
                Text("Posting")
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = form.date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onDateChange(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate())
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClosingJournalDialog(
    periods: List<AccountingPeriod>,
    initialPeriodId: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit
) {
    val openPeriods = periods.filter { it.status == PeriodStatus.OPEN }
    var selectedId by remember(openPeriods) {
        mutableStateOf(
            openPeriods.firstOrNull { it.id == initialPeriodId }?.id
                ?: openPeriods.firstOrNull()?.id.orEmpty()
        )
    }
    var closePeriodAfter by remember { mutableStateOf(true) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Jurnal Penutup Akhir Periode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Menutup saldo akun Pendapatan & Beban periode terpilih ke akun Laba Ditahan (302).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (openPeriods.isEmpty()) {
                    Text(
                        text = "Semua periode akuntansi sudah ditutup.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    val selected = openPeriods.firstOrNull { it.id == selectedId } ?: openPeriods.first()
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = selected.name,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Pilih Periode Terbuka") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            openPeriods.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        selectedId = p.id
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = closePeriodAfter, onCheckedChange = { closePeriodAfter = it })
                        Text("Tutup periode setelah jurnal penutup diposting", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedId, closePeriodAfter) },
                enabled = openPeriods.isNotEmpty() && selectedId.isNotBlank()
            ) {
                Text("Buat Jurnal Penutup")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
