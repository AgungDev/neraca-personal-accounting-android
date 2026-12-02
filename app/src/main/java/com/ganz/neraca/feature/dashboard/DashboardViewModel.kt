package com.ganz.neraca.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganz.neraca.domain.model.AppSettings
import com.ganz.neraca.domain.model.DashboardSummary
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.AccountingPeriodRepository
import com.ganz.neraca.domain.repository.JournalRepository
import com.ganz.neraca.domain.repository.SettingsRepository
import com.ganz.neraca.domain.repository.TransactionRepository
import com.ganz.neraca.domain.usecase.AccountingEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val summary: DashboardSummary = DashboardSummary()
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    accountRepository: AccountRepository,
    journalRepository: JournalRepository,
    transactionRepository: TransactionRepository,
    periodRepository: AccountingPeriodRepository,
    settingsRepository: SettingsRepository,
    private val accountingEngine: AccountingEngine
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        accountRepository.observeAccounts(),
        journalRepository.observeJournalEntries(),
        transactionRepository.observeTransactions(),
        periodRepository.observePeriods(),
        settingsRepository.observeSettings()
    ) { accounts, entries, transactions, periods, settings ->
        val activePeriod = periods.firstOrNull { it.id == settings.activePeriodId }
            ?: periods.firstOrNull()
        val summary = accountingEngine.buildDashboardSummary(
            accounts = accounts,
            entries = entries,
            transactions = transactions,
            activePeriod = activePeriod
        )
        DashboardUiState(
            isLoading = false,
            settings = settings,
            summary = summary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )
}
