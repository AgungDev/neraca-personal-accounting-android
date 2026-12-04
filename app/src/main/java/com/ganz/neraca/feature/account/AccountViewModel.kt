package com.ganz.neraca.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountSubType
import com.ganz.neraca.domain.model.AccountType
import com.ganz.neraca.domain.model.AccountWithBalance
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class AccountFormState(
    val editingId: String? = null,
    val code: String = "",
    val name: String = "",
    val type: AccountType = AccountType.ASSET,
    val subType: AccountSubType = AccountSubType.CASH,
    val description: String = "",
    val isSystem: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long? = null
)

data class AccountUiState(
    val isLoading: Boolean = true,
    val currencyCode: String = "IDR",
    val accountsWithBalances: List<AccountWithBalance> = emptyList(),
    val selectedTab: Int = 0, // 0 = Kas & Aset, 1 = Chart of Accounts (COA)
    val typeFilter: AccountType? = null,
    val isFormOpen: Boolean = false,
    val form: AccountFormState = AccountFormState(),
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private data class LocalAccountState(
        val selectedTab: Int = 0,
        val typeFilter: AccountType? = null,
        val isFormOpen: Boolean = false,
        val form: AccountFormState = AccountFormState(),
        val errorMessage: String? = null,
        val infoMessage: String? = null
    )

    private val localState = MutableStateFlow(LocalAccountState())

    val uiState: StateFlow<AccountUiState> = combine(
        accountRepository.observeAccountsWithBalances(),
        settingsRepository.observeSettings(),
        localState
    ) { balances, settings, local ->
        AccountUiState(
            isLoading = false,
            currencyCode = settings.currencyCode,
            accountsWithBalances = balances,
            selectedTab = local.selectedTab,
            typeFilter = local.typeFilter,
            isFormOpen = local.isFormOpen,
            form = local.form,
            errorMessage = local.errorMessage,
            infoMessage = local.infoMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccountUiState()
    )

    fun selectTab(tab: Int) {
        localState.update { it.copy(selectedTab = tab) }
    }

    fun selectTypeFilter(type: AccountType?) {
        localState.update { it.copy(typeFilter = type) }
    }

    fun openNewAccountForm() {
        val nextCode = suggestNextCode(AccountType.ASSET, uiState.value.accountsWithBalances.map { it.account })
        localState.update {
            it.copy(
                isFormOpen = true,
                errorMessage = null,
                form = AccountFormState(
                    code = nextCode,
                    type = AccountType.ASSET,
                    subType = AccountSubType.CASH
                )
            )
        }
    }

    fun openEditAccountForm(account: Account) {
        localState.update {
            it.copy(
                isFormOpen = true,
                errorMessage = null,
                form = AccountFormState(
                    editingId = account.id,
                    code = account.code,
                    name = account.name,
                    type = account.type,
                    subType = account.subType,
                    description = account.description,
                    isSystem = account.isSystem,
                    isActive = account.isActive,
                    createdAt = account.createdAt
                )
            )
        }
    }

    fun closeForm() {
        localState.update { it.copy(isFormOpen = false, errorMessage = null) }
    }

    fun updateFormCode(code: String) {
        localState.update { it.copy(form = it.form.copy(code = code.filter { ch -> ch.isDigit() })) }
    }

    fun updateFormName(name: String) {
        localState.update { it.copy(form = it.form.copy(name = name)) }
    }

    fun updateFormDescription(desc: String) {
        localState.update { it.copy(form = it.form.copy(description = desc)) }
    }

    fun updateFormType(type: AccountType) {
        val defaultSub = defaultSubTypeFor(type)
        val suggested = if (localState.value.form.editingId == null) {
            suggestNextCode(type, uiState.value.accountsWithBalances.map { it.account })
        } else {
            localState.value.form.code
        }
        localState.update {
            it.copy(form = it.form.copy(type = type, subType = defaultSub, code = suggested))
        }
    }

    fun updateFormSubType(subType: AccountSubType) {
        localState.update { it.copy(form = it.form.copy(subType = subType)) }
    }

    fun saveAccount() {
        val form = localState.value.form
        val code = form.code.trim()
        val name = form.name.trim()
        if (code.isBlank() || !code.startsWith(form.type.codePrefix)) {
            localState.update {
                it.copy(errorMessage = "Kode akun ${form.type.label} harus diawali angka ${form.type.codePrefix} (contoh: ${form.type.codePrefix}07).")
            }
            return
        }
        if (name.isBlank()) {
            localState.update { it.copy(errorMessage = "Nama akun wajib diisi.") }
            return
        }

        viewModelScope.launch {
            val existingByCode = accountRepository.getAccountByCode(code)
            if (existingByCode != null && existingByCode.id != form.editingId) {
                localState.update { it.copy(errorMessage = "Kode akun $code sudah digunakan oleh ${existingByCode.name}.") }
                return@launch
            }
            val account = Account(
                id = form.editingId ?: UUID.randomUUID().toString(),
                code = code,
                name = name,
                type = form.type,
                subType = form.subType,
                description = form.description.trim(),
                isActive = form.isActive,
                isSystem = form.isSystem,
                createdAt = form.createdAt ?: System.currentTimeMillis()
            )
            accountRepository.saveAccount(account)
            localState.update {
                it.copy(
                    isFormOpen = false,
                    errorMessage = null,
                    infoMessage = "Akun ${account.code} - ${account.name} berhasil disimpan."
                )
            }
        }
    }

    fun deleteAccount(account: Account) {
        if (account.isSystem) {
            localState.update { it.copy(errorMessage = "Akun sistem bawaan tidak dapat dihapus.") }
            return
        }
        viewModelScope.launch {
            if (accountRepository.hasPostedLines(account.id)) {
                localState.update {
                    it.copy(errorMessage = "Akun ${account.name} sudah memiliki jurnal yang diposting dan tidak dapat dihapus.")
                }
                return@launch
            }
            accountRepository.deleteAccount(account.id)
            localState.update {
                it.copy(
                    isFormOpen = false,
                    infoMessage = "Akun ${account.name} berhasil dihapus."
                )
            }
        }
    }

    fun clearMessages() {
        localState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    private fun defaultSubTypeFor(type: AccountType): AccountSubType = when (type) {
        AccountType.ASSET -> AccountSubType.CASH
        AccountType.LIABILITY -> AccountSubType.CURRENT_LIABILITY
        AccountType.EQUITY -> AccountSubType.EQUITY
        AccountType.REVENUE -> AccountSubType.REVENUE
        AccountType.EXPENSE -> AccountSubType.EXPENSE
    }

    private fun suggestNextCode(type: AccountType, existing: List<Account>): String {
        val maxNum = existing
            .filter { it.type == type }
            .mapNotNull { it.code.toIntOrNull() }
            .maxOrNull() ?: (type.codePrefix.toInt() * 100)
        return (maxNum + 1).toString()
    }
}
