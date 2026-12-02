package com.ganz.neraca.feature.account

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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ganz.neraca.core.designsystem.AmountText
import com.ganz.neraca.core.designsystem.ConfirmActionDialog
import com.ganz.neraca.core.designsystem.ErrorBanner
import com.ganz.neraca.core.designsystem.LoadingView
import com.ganz.neraca.core.designsystem.NeracaCard
import com.ganz.neraca.core.designsystem.SectionHeader
import com.ganz.neraca.core.designsystem.StatusBadge
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountSubType
import com.ganz.neraca.domain.model.AccountType
import com.ganz.neraca.domain.model.AccountWithBalance
import com.ganz.neraca.domain.model.NormalBalance


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    contentPadding: PaddingValues,
    onNavigateLedger: (String) -> Unit,
    viewModel: AccountViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleteCandidate by remember { mutableStateOf<Account?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
                LoadingView("Memuat daftar akun...")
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "Kas, Aset & Akun",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Chart of Accounts (COA) & saldo kas terhitung otomatis dari jurnal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("Kas & Aset", "Chart of Accounts").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = state.selectedTab == idx,
                                onClick = { viewModel.selectTab(idx) },
                                shape = SegmentedButtonDefaults.itemShape(idx, 2),
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (state.selectedTab == 0) {
                    val assets = state.accountsWithBalances.filter { it.account.type == AccountType.ASSET }
                    val liquidCash = assets.filter { it.account.subType.isLiquidAsset }.sumOf { it.balance }
                    val totalAsset = assets.sumOf { it.balance }

                    item {
                        NeracaCard(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Kas & Aset Likuid",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    AmountText(
                                        amount = liquidCash,
                                        currencyCode = state.currencyCode,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Total Aset",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    AmountText(
                                        amount = totalAsset,
                                        currencyCode = state.currencyCode,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    item {
                        NeracaCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Saldo akun dihitung murni dari jurnal yang diposting. Ketuk akun untuk melihat Buku Besar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item { SectionHeader("Daftar Kas & Aset Pribadi") }

                    items(assets, key = { it.account.id }) { item ->
                        CashAssetCard(
                            item = item,
                            currencyCode = state.currencyCode,
                            onOpenLedger = { onNavigateLedger(item.account.id) },
                            onEdit = { viewModel.openEditAccountForm(item.account) }
                        )
                    }
                } else {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = state.typeFilter == null,
                                    onClick = { viewModel.selectTypeFilter(null) },
                                    label = { Text("Semua") }
                                )
                            }
                            items(AccountType.entries) { type ->
                                FilterChip(
                                    selected = state.typeFilter == type,
                                    onClick = {
                                        viewModel.selectTypeFilter(if (state.typeFilter == type) null else type)
                                    },
                                    label = { Text("${type.codePrefix} • ${type.label}") }
                                )
                            }
                        }
                    }

                    val filtered = state.accountsWithBalances.filter {
                        state.typeFilter == null || it.account.type == state.typeFilter
                    }

                    items(filtered, key = { it.account.id }) { item ->
                        CoaAccountRow(
                            item = item,
                            currencyCode = state.currencyCode,
                            onOpenLedger = { onNavigateLedger(item.account.id) },
                            onEdit = { viewModel.openEditAccountForm(item.account) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = viewModel::openNewAccountForm,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                ),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Tambah Akun")
        }
    }

    if (state.isFormOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeForm,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            AccountFormSheet(
                form = state.form,
                errorMessage = state.errorMessage,
                onCodeChange = viewModel::updateFormCode,
                onNameChange = viewModel::updateFormName,
                onDescriptionChange = viewModel::updateFormDescription,
                onTypeChange = viewModel::updateFormType,
                onSubTypeChange = viewModel::updateFormSubType,
                onSave = viewModel::saveAccount,
                onDelete = {
                    val editingId = state.form.editingId
                    val acc = state.accountsWithBalances.firstOrNull { it.account.id == editingId }?.account
                    if (acc != null) deleteCandidate = acc
                }
            )
        }
    }

    if (deleteCandidate != null) {
        ConfirmActionDialog(
            title = "Hapus Akun?",
            message = "Akun ${deleteCandidate!!.code} - ${deleteCandidate!!.name} akan dihapus jika belum memiliki jurnal terposting.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onConfirm = {
                val acc = deleteCandidate!!
                deleteCandidate = null
                viewModel.deleteAccount(acc)
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@Composable
private fun CashAssetCard(
    item: AccountWithBalance,
    currencyCode: String,
    onOpenLedger: () -> Unit,
    onEdit: () -> Unit
) {
    val icon = when (item.account.subType) {
        AccountSubType.CASH -> Icons.Outlined.Wallet
        AccountSubType.BANK -> Icons.Outlined.AccountBalance
        AccountSubType.SAVINGS -> Icons.Outlined.Savings
        else -> Icons.Outlined.AccountBalanceWallet
    }
    NeracaCard(onClick = onOpenLedger, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.account.code} • ${item.account.name}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.account.subType.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    amount = item.balance,
                    currencyCode = currencyCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Row {
                    IconButton(onClick = onOpenLedger, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = "Buku Besar",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Ubah Akun",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoaAccountRow(
    item: AccountWithBalance,
    currencyCode: String,
    onOpenLedger: () -> Unit,
    onEdit: () -> Unit
) {
    val acc = item.account
    NeracaCard(onClick = onOpenLedger, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = acc.code,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = acc.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(
                        text = acc.type.label,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (acc.type.normalBalance == NormalBalance.DEBIT) "Normal: Debit" else "Normal: Kredit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    amount = item.balance,
                    currencyCode = currencyCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Ubah",
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountFormSheet(
    form: AccountFormState,
    errorMessage: String?,
    onCodeChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onTypeChange: (AccountType) -> Unit,
    onSubTypeChange: (AccountSubType) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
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
            text = if (form.editingId == null) "Tambah Akun COA" else "Ubah Akun",
            style = MaterialTheme.typography.titleLarge
        )

        if (errorMessage != null) ErrorBanner(errorMessage)

        var typeExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = typeExpanded,
            onExpandedChange = { if (form.editingId == null) typeExpanded = it }
        ) {
            OutlinedTextField(
                value = "${form.type.codePrefix} - ${form.type.label}",
                onValueChange = {},
                readOnly = true,
                enabled = form.editingId == null,
                label = { Text("Klasifikasi Akun") },
                trailingIcon = { if (form.editingId == null) ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )
            ExposedDropdownMenu(
                expanded = typeExpanded,
                onDismissRequest = { typeExpanded = false }
            ) {
                AccountType.entries.forEach { t ->
                    DropdownMenuItem(
                        text = { Text("${t.codePrefix} - ${t.label} (Normal: ${t.normalBalance.name})") },
                        onClick = {
                            onTypeChange(t)
                            typeExpanded = false
                        }
                    )
                }
            }
        }

        val allowedSubTypes = when (form.type) {
            AccountType.ASSET -> listOf(
                AccountSubType.CASH, AccountSubType.BANK, AccountSubType.EWALLET,
                AccountSubType.SAVINGS, AccountSubType.RECEIVABLE, AccountSubType.OTHER_ASSET
            )
            AccountType.LIABILITY -> listOf(AccountSubType.CURRENT_LIABILITY, AccountSubType.LONG_TERM_LIABILITY)
            AccountType.EQUITY -> listOf(AccountSubType.EQUITY)
            AccountType.REVENUE -> listOf(AccountSubType.REVENUE)
            AccountType.EXPENSE -> listOf(AccountSubType.EXPENSE)
        }
        var subExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = subExpanded,
            onExpandedChange = { subExpanded = it }
        ) {
            OutlinedTextField(
                value = form.subType.label,
                onValueChange = {},
                readOnly = true,
                label = { Text("Sub-Jenis Akun") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(subExpanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )
            ExposedDropdownMenu(
                expanded = subExpanded,
                onDismissRequest = { subExpanded = false }
            ) {
                allowedSubTypes.forEach { st ->
                    DropdownMenuItem(
                        text = { Text(st.label) },
                        onClick = {
                            onSubTypeChange(st)
                            subExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = form.code,
            onValueChange = onCodeChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Kode Akun (Awalan ${form.type.codePrefix})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        OutlinedTextField(
            value = form.name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nama Akun") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        OutlinedTextField(
            value = form.description,
            onValueChange = onDescriptionChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Deskripsi (Opsional)") },
            maxLines = 2,
            shape = MaterialTheme.shapes.medium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (form.editingId != null && !form.isSystem) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Text("Hapus")
                }
            }
            Button(onClick = onSave, modifier = Modifier.weight(1f)) {
                Text("Simpan Akun")
            }
        }
    }
}
