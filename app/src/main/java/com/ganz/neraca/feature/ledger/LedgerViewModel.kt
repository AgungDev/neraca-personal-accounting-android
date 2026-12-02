package com.ganz.neraca.feature.ledger

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.LedgerRow
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.JournalRepository
import com.ganz.neraca.domain.repository.SettingsRepository
import com.ganz.neraca.domain.usecase.AccountingEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class LedgerUiState(
    val isLoading: Boolean = true,
    val currencyCode: String = "IDR",
    val accounts: List<Account> = emptyList(),
    val selectedAccount: Account? = null,
    val rows: List<LedgerRow> = emptyList(),
    val totalDebit: Long = 0L,
    val totalCredit: Long = 0L,
    val endingBalance: Long = 0L
)

@HiltViewModel
class LedgerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    accountRepository: AccountRepository,
    journalRepository: JournalRepository,
    settingsRepository: SettingsRepository,
    private val accountingEngine: AccountingEngine
) : ViewModel() {

    private val initialAccountId: String? = savedStateHandle["accountId"]
    private val selectedAccountId = MutableStateFlow(initialAccountId)

    val uiState: StateFlow<LedgerUiState> = combine(
        accountRepository.observeAccounts(),
        journalRepository.observeJournalEntries(),
        settingsRepository.observeSettings(),
        selectedAccountId
    ) { accounts, entries, settings, chosenId ->
        val sortedAccounts = accounts.sortedBy { it.code }
        val activeAccount = sortedAccounts.firstOrNull { it.id == chosenId }
            ?: sortedAccounts.firstOrNull()
        val rows = if (activeAccount != null) {
            accountingEngine.buildLedgerRows(activeAccount, entries)
        } else {
            emptyList()
        }
        val totalDebit = rows.sumOf { it.debit }
        val totalCredit = rows.sumOf { it.credit }
        val endingBalance = rows.lastOrNull()?.runningBalance ?: 0L

        LedgerUiState(
            isLoading = false,
            currencyCode = settings.currencyCode,
            accounts = sortedAccounts,
            selectedAccount = activeAccount,
            rows = rows,
            totalDebit = totalDebit,
            totalCredit = totalCredit,
            endingBalance = endingBalance
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState()
    )

    fun selectAccount(accountId: String) {
        selectedAccountId.value = accountId
    }
}
