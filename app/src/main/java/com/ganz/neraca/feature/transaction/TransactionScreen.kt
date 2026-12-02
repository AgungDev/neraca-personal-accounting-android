package com.ganz.neraca.feature.transaction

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ganz.neraca.domain.model.Transaction
import com.ganz.neraca.domain.model.TransactionStatus
import com.ganz.neraca.domain.model.TransactionType
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionScreen(
    contentPadding: PaddingValues,
    openAddImmediately: Boolean = false,
    onConsumeAddTrigger: () -> Unit = {},
    onNavigateJournals: () -> Unit,
    viewModel: TransactionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openAddImmediately) {
        if (openAddImmediately) {
            viewModel.openNewForm()
            onConsumeAddTrigger()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
                LoadingView("Memuat daftar transaksi...")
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
                    Column {
                        Text(
                            text = "Transaksi",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Catat pemasukan, pengeluaran, transfer, dan penyesuaian.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.errorMessage != null) {
                    item {
                        ErrorBanner(
                            message = state.errorMessage!!,
                            onDismiss = viewModel::clearMessages
                        )
                    }
                }

                if (state.infoMessage != null) {
                    item {
                        NeracaCard(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            contentPadding = PaddingValues(12.dp),
                            onClick = viewModel::clearMessages
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = state.infoMessage!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Cari keterangan atau kategori...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.typeFilter == null,
                                onClick = { viewModel.onTypeFilterChange(null) },
                                label = { Text("Semua") }
                            )
                        }
                        items(TransactionType.entries) { type ->
                            FilterChip(
                                selected = state.typeFilter == type,
                                onClick = {
                                    viewModel.onTypeFilterChange(if (state.typeFilter == type) null else type)
                                },
                                label = { Text(type.label) }
                            )
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Semua Status", TransactionStatus.POSTED to "Diposting", TransactionStatus.DRAFT to "Draft").forEach { (status, label) ->
                            FilterChip(
                                selected = state.statusFilter == status,
                                onClick = { viewModel.onStatusFilterChange(status) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (state.transactions.isEmpty()) {
                    item {
                        NeracaCard(modifier = Modifier.fillMaxWidth()) {
                            EmptyStateView(
                                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                                title = "Belum ada transaksi",
                                subtitle = "Tambahkan transaksi pertama Anda untuk menghasilkan jurnal akuntansi otomatis.",
                                actionLabel = "Tambah Transaksi",
                                onAction = viewModel::openNewForm
                            )
                        }
                    }
                } else {
                    items(state.transactions, key = { it.id }) { tx ->
                        TransactionRowCard(
                            tx = tx,
                            currencyCode = state.currencyCode,
                            onClick = { viewModel.selectTransaction(tx) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = viewModel::openNewForm,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                ),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Tambah Transaksi")
        }
    }

    // Transaction Detail BottomSheet
    val selected = state.selectedTransaction
    if (selected != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectTransaction(null) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            TransactionDetailSheet(
                tx = selected,
                currencyCode = state.currencyCode,
                onPost = { viewModel.postDraft(selected.id) },
                onEdit = { viewModel.openEditForm(selected) },
                onDelete = { deleteConfirmId = selected.id },
                onOpenJournal = {
                    viewModel.selectTransaction(null)
                    onNavigateJournals()
                }
            )
        }
    }

    // Transaction Form BottomSheet
    if (state.isFormOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeForm,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            TransactionFormSheet(
                form = state.form,
                accounts = state.accounts,
                categories = state.categories,
                periods = state.periods,
                currencyCode = state.currencyCode,
                errorMessage = state.errorMessage,
                onTypeChange = viewModel::updateFormType,
                onDateChange = viewModel::updateFormDate,
                onAmountChange = viewModel::updateFormAmount,
                onDescriptionChange = viewModel::updateFormDescription,
                onNotesChange = viewModel::updateFormNotes,
                onCategorySelect = { catId ->
                    state.categories.firstOrNull { it.id == catId }?.let(viewModel::updateFormCategory)
                },
                onDebitAccountChange = viewModel::updateFormDebitAccount,
                onCreditAccountChange = viewModel::updateFormCreditAccount,
                onPeriodChange = viewModel::updateFormPeriod,
                onSaveDraft = { viewModel.saveTransaction(postImmediately = false) },
                onSaveAndPost = { viewModel.saveTransaction(postImmediately = true) }
            )
        }
    }

    if (deleteConfirmId != null) {
        ConfirmActionDialog(
            title = "Hapus Draft Transaksi?",
            message = "Draft transaksi beserta jurnal draft terkait akan dihapus permanen.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onConfirm = {
                val id = deleteConfirmId!!
                deleteConfirmId = null
                viewModel.deleteDraft(id)
            },
            onDismiss = { deleteConfirmId = null }
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: Transaction,
    currencyCode: String,
    onClick: () -> Unit
) {
    val semantic = NeracaTheme.semantic
    val (icon, tint, bg) = when (tx.type) {
        TransactionType.INCOME -> Triple(Icons.Outlined.ArrowDownward, semantic.income, semantic.incomeContainer)
        TransactionType.EXPENSE -> Triple(Icons.Outlined.ArrowUpward, semantic.expense, semantic.expenseContainer)
        TransactionType.TRANSFER -> Triple(Icons.Outlined.SwapHoriz, semantic.transfer, semantic.transferContainer)
        TransactionType.ADJUSTMENT -> Triple(Icons.Outlined.Tune, semantic.warning, semantic.warningContainer)
    }

    NeracaCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.description,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${DateUtils.formatShort(tx.date)} • ${tx.categoryName ?: tx.type.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "D: ${tx.debitAccountName ?: "-"} → K: ${tx.creditAccountName ?: "-"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    amount = tx.amount,
                    currencyCode = currencyCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = when (tx.type) {
                        TransactionType.INCOME -> semantic.income
                        TransactionType.EXPENSE -> semantic.expense
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(Modifier.height(4.dp))
                StatusBadge(
                    text = tx.status.label,
                    containerColor = if (tx.status == TransactionStatus.POSTED) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        semantic.warningContainer
                    },
                    contentColor = if (tx.status == TransactionStatus.POSTED) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        semantic.warning
                    }
                )
            }
        }
    }
}

@Composable
private fun TransactionDetailSheet(
    tx: Transaction,
    currencyCode: String,
    onPost: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenJournal: () -> Unit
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
            StatusBadge(
                text = tx.type.label,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
            StatusBadge(
                text = tx.status.label,
                containerColor = if (tx.status == TransactionStatus.POSTED) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    semantic.warningContainer
                },
                contentColor = if (tx.status == TransactionStatus.POSTED) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    semantic.warning
                }
            )
        }

        Text(text = tx.description, style = MaterialTheme.typography.headlineSmall)
        AmountText(
            amount = tx.amount,
            currencyCode = currencyCode,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary
        )

        HorizontalDivider()

        DetailLine("Tanggal", DateUtils.formatShort(tx.date))
        DetailLine("Kategori", tx.categoryName ?: "-")
        DetailLine("Akun Debit", tx.debitAccountName ?: "-")
        DetailLine("Akun Kredit", tx.creditAccountName ?: "-")
        if (tx.notes.isNotBlank()) {
            DetailLine("Catatan", tx.notes)
        }

        Spacer(Modifier.height(6.dp))

        if (tx.status == TransactionStatus.DRAFT) {
            Button(onClick = onPost, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Posting ke Jurnal")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ubah")
                }
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus")
                }
            }
        } else {
            NeracaCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Transaksi yang sudah diposting tidak dapat diubah atau dihapus. Gunakan Jurnal Pembalik di menu Jurnal untuk koreksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(onClick = onOpenJournal, modifier = Modifier.fillMaxWidth()) {
                Text("Lihat di Jurnal Akuntansi")
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionFormSheet(
    form: TransactionFormState,
    accounts: List<Account>,
    categories: List<com.ganz.neraca.domain.model.Category>,
    periods: List<AccountingPeriod>,
    currencyCode: String,
    errorMessage: String?,
    onTypeChange: (TransactionType) -> Unit,
    onDateChange: (java.time.LocalDate) -> Unit,
    onAmountChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onDebitAccountChange: (String) -> Unit,
    onCreditAccountChange: (String) -> Unit,
    onPeriodChange: (String) -> Unit,
    onSaveDraft: () -> Unit,
    onSaveAndPost: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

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
            text = if (form.editingId == null) "Catat Transaksi Baru" else "Ubah Draft Transaksi",
            style = MaterialTheme.typography.titleLarge
        )

        if (errorMessage != null) {
            ErrorBanner(message = errorMessage)
        }

        // Type Selector
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            TransactionType.entries.forEachIndexed { idx, type ->
                SegmentedButton(
                    selected = form.type == type,
                    onClick = { onTypeChange(type) },
                    shape = SegmentedButtonDefaults.itemShape(idx, TransactionType.entries.size),
                    label = {
                        Text(
                            text = when (type) {
                                TransactionType.INCOME -> "Masuk"
                                TransactionType.EXPENSE -> "Keluar"
                                TransactionType.TRANSFER -> "Transfer"
                                TransactionType.ADJUSTMENT -> "Sesuai"
                            },
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }

        OutlinedTextField(
            value = form.amountText,
            onValueChange = onAmountChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nominal (${CurrencyFormatter.symbolFor(currencyCode)})") },
            placeholder = { Text("Contoh: 150000") },
            supportingText = {
                val parsed = form.amountText.toLongOrNull() ?: 0L
                if (parsed > 0) Text(CurrencyFormatter.format(parsed, currencyCode))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        OutlinedTextField(
            value = form.description,
            onValueChange = onDescriptionChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Keterangan") },
            placeholder = { Text("Contoh: Gaji bulanan / Belanja harian") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        // Date & Period Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(DateUtils.formatShort(form.date), maxLines = 1)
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

        // Category Selector
        val filteredCats = categories.filter { it.transactionType == form.type }
        if (filteredCats.isNotEmpty()) {
            Text("Kategori", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredCats, key = { it.id }) { cat ->
                    FilterChip(
                        selected = form.categoryId == cat.id,
                        onClick = { onCategorySelect(cat.id) },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        AccountDropdownField(
            label = "Akun Debit (Bertambah/Masuk untuk Aset & Beban)",
            accounts = accounts,
            selectedAccountId = form.debitAccountId,
            onSelect = onDebitAccountChange
        )

        AccountDropdownField(
            label = "Akun Kredit (Sumber/Bertambah untuk Pendapatan & Ekuitas)",
            accounts = accounts,
            selectedAccountId = form.creditAccountId,
            onSelect = onCreditAccountChange
        )

        OutlinedTextField(
            value = form.notes,
            onValueChange = onNotesChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Catatan (Opsional)") },
            maxLines = 3,
            shape = MaterialTheme.shapes.medium
        )

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onSaveDraft, modifier = Modifier.weight(1f)) {
                Text("Simpan Draft")
            }
            Button(onClick = onSaveAndPost, modifier = Modifier.weight(1f)) {
                Text("Simpan & Posting")
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = form.date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                            onDateChange(picked)
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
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
fun AccountDropdownField(
    label: String,
    accounts: List<Account>,
    selectedAccountId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = accounts.firstOrNull { it.id == selectedAccountId }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected?.let { "${it.code} • ${it.name}" } ?: "Pilih Akun",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            accounts.forEach { acc ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text("${acc.code} • ${acc.name}", style = MaterialTheme.typography.bodyMedium)
                            Text(acc.type.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    onClick = {
                        onSelect(acc.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
