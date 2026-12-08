package com.ganz.neraca.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import com.ganz.neraca.feature.journal.JournalFormSheet
import com.ganz.neraca.feature.journal.JournalViewModel
import com.ganz.neraca.feature.transaction.TransactionFormSheet
import com.ganz.neraca.feature.transaction.TransactionViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.ganz.neraca.domain.model.CurrencyOption
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateAccounts: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
    transactionViewModel: TransactionViewModel = hiltViewModel(),
    journalViewModel: JournalViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val txState by transactionViewModel.uiState.collectAsStateWithLifecycle()
    val journalState by journalViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nameInput by remember(state.settings.userName) { mutableStateOf(state.settings.userName) }
    var showCreatePeriodDialog by remember { mutableStateOf(false) }
    var periodToggleTarget by remember { mutableStateOf<AccountingPeriod?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var showTutorialDialog by remember { mutableStateOf(false) }

    if (showTutorialDialog) {
        com.ganz.neraca.core.designsystem.InteractiveTutorialDialog(
            onDismiss = { showTutorialDialog = false },
            onStartSalaryTransaction = {
                showTutorialDialog = false
                transactionViewModel.openPrefilledSalaryForm()
            },
            onNavigateAccounts = {
                showTutorialDialog = false
                onNavigateAccounts()
            },
            onStartCaseAJournal = {
                showTutorialDialog = false
                journalViewModel.openPrefilledCaseAForm()
            },
            onStartCaseBJournal = {
                showTutorialDialog = false
                journalViewModel.openPrefilledCaseBForm()
            }
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.generateBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Tidak dapat membuka file tujuan.")
                    }
                }.onSuccess {
                    viewModel.showInfo("Cadangan data berhasil disimpan ke perangkat.")
                }.onFailure { err ->
                    viewModel.showError(err.message ?: "Gagal mengekspor cadangan.")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Tidak dapat membaca file cadangan.")
                    }
                }.onSuccess { jsonText ->
                    pendingRestoreJson = jsonText
                }.onFailure { err ->
                    viewModel.showError(err.message ?: "Gagal membaca file cadangan.")
                }
            }
        }
    }

    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.1.0"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NERACA - By Ketek Perry",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "v$versionName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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

            // Profile
            item {
                SectionHeader("Profil & Preferensi")
                Spacer(Modifier.height(8.dp))
                NeracaCard(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Nama Pengguna") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )
                        Button(
                            onClick = { viewModel.updateUserName(nameInput) },
                            enabled = nameInput.isNotBlank() && nameInput != state.settings.userName
                        ) {
                            Text("Simpan")
                        }
                    }

                    var currencyExpanded by remember { mutableStateOf(false) }
                    val selectedCurrency = CurrencyOption.entries.firstOrNull { it.code == state.settings.currencyCode }
                        ?: CurrencyOption.IDR
                    ExposedDropdownMenuBox(
                        expanded = currencyExpanded,
                        onExpandedChange = { currencyExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedCurrency.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Mata Uang") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(currencyExpanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        )
                        ExposedDropdownMenu(
                            expanded = currencyExpanded,
                            onDismissRequest = { currencyExpanded = false }
                        ) {
                            CurrencyOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        viewModel.updateCurrency(option.code)
                                        currencyExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text("Tema Aplikasi", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = state.settings.themeMode == mode,
                                onClick = { viewModel.updateThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                label = {
                                    Text(
                                        text = when (mode) {
                                            ThemeMode.SYSTEM -> "Sistem"
                                            ThemeMode.LIGHT -> "Terang"
                                            ThemeMode.DARK -> "Gelap"
                                        },
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Help & Tutorial
            item {
                SectionHeader("Bantuan & Panduan")
                Spacer(Modifier.height(8.dp))
                NeracaCard(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
                    onClick = { showTutorialDialog = true },
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            Column {
                                Text(
                                    text = "Panduan Interaktif Pengguna Baru",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Pelajari cara posting gaji, akun & jurnal kredit motor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(onClick = { showTutorialDialog = true }) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Accounting Periods
            item {
                SectionHeader(
                    title = "Periode Akuntansi",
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

            // Backup & Restore
            item {
                SectionHeader("Pencadangan & Data Lokal")
                Spacer(Modifier.height(8.dp))
                NeracaCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Seluruh data akuntansi disimpan secara lokal di perangkat ini tanpa koneksi internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val fileName = "neraca_backup_${DateUtils.formatIso(java.time.LocalDate.now())}.json"
                            exportLauncher.launch(fileName)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ekspor Cadangan Lokal (JSON)")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pulihkan dari File Cadangan")
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Semua Data", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Footer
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

    if (pendingRestoreJson != null) {
        ConfirmActionDialog(
            title = "Pulihkan Data Cadangan?",
            message = "Seluruh data transaksi, akun, dan jurnal saat ini akan digantikan oleh data dari file cadangan.",
            confirmLabel = "Pulihkan",
            isDestructive = true,
            onConfirm = {
                val json = pendingRestoreJson!!
                pendingRestoreJson = null
                viewModel.restoreFromJson(json)
            },
            onDismiss = { pendingRestoreJson = null }
        )
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "Reset Seluruh Data?",
            message = "Semua transaksi, jurnal, dan akun tambahan akan dihapus permanen dan dikembalikan ke pengaturan awal.",
            confirmLabel = "Reset Data",
            isDestructive = true,
            onConfirm = {
                showResetConfirm = false
                viewModel.resetAllData()
            },
            onDismiss = { showResetConfirm = false }
        )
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

    if (journalState.isFormOpen) {
        ModalBottomSheet(
            onDismissRequest = journalViewModel::closeForm,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            JournalFormSheet(
                form = journalState.form,
                accounts = journalState.accounts,
                periods = journalState.periods,
                currencyCode = journalState.currencyCode,
                errorMessage = journalState.errorMessage,
                onTypeChange = journalViewModel::updateFormType,
                onDateChange = journalViewModel::updateFormDate,
                onDescriptionChange = journalViewModel::updateFormDescription,
                onPeriodChange = journalViewModel::updateFormPeriod,
                onAddLine = journalViewModel::addLine,
                onRemoveLine = journalViewModel::removeLine,
                onLineAccountChange = journalViewModel::updateLineAccount,
                onLineDebitChange = journalViewModel::updateLineDebit,
                onLineCreditChange = journalViewModel::updateLineCredit,
                onSaveDraft = { journalViewModel.saveJournal(postImmediately = false) },
                onSaveAndPost = { journalViewModel.saveJournal(postImmediately = true) }
            )
        }
    }
}

@Composable
private fun NeracaCard(
    verticalArrangement: Arrangement.Vertical,
    content: @Composable () -> Unit
) {
    NeracaCard {
        Column(verticalArrangement = verticalArrangement) {
            content()
        }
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
