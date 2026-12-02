package com.ganz.neraca.feature.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.FinancialReportBundle
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.AccountingPeriodRepository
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

enum class ReportTab(val label: String) {
    BALANCE_SHEET("Neraca"),
    INCOME_STATEMENT("Laba Rugi"),
    CASH_FLOW("Arus Kas"),
    EQUITY_CHANGE("Ekuitas"),
    SUMMARY("Ringkasan")
}

data class ReportUiState(
    val isLoading: Boolean = true,
    val currencyCode: String = "IDR",
    val periods: List<AccountingPeriod> = emptyList(),
    val selectedPeriod: AccountingPeriod? = null,
    val selectedTab: ReportTab = ReportTab.BALANCE_SHEET,
    val bundle: FinancialReportBundle? = null
)

@HiltViewModel
class ReportViewModel @Inject constructor(
    accountRepository: AccountRepository,
    journalRepository: JournalRepository,
    periodRepository: AccountingPeriodRepository,
    settingsRepository: SettingsRepository,
    private val accountingEngine: AccountingEngine
) : ViewModel() {

    private val selectedPeriodId = MutableStateFlow<String?>(null)
    private val selectedTab = MutableStateFlow(ReportTab.BALANCE_SHEET)

    private val dataFlow = combine(
        accountRepository.observeAccounts(),
        journalRepository.observeJournalEntries(),
        periodRepository.observePeriods(),
        settingsRepository.observeSettings()
    ) { accounts, entries, periods, settings ->
        ReportDataSnapshot(accounts, entries, periods, settings.activePeriodId, settings.currencyCode)
    }

    private data class ReportDataSnapshot(
        val accounts: List<com.ganz.neraca.domain.model.Account>,
        val entries: List<com.ganz.neraca.domain.model.JournalEntry>,
        val periods: List<AccountingPeriod>,
        val activePeriodId: String?,
        val currencyCode: String
    )

    val uiState: StateFlow<ReportUiState> = combine(
        dataFlow,
        selectedPeriodId,
        selectedTab
    ) { data, chosenPeriodId, tab ->
        val period = data.periods.firstOrNull { it.id == chosenPeriodId }
            ?: data.periods.firstOrNull { it.id == data.activePeriodId }
            ?: data.periods.firstOrNull()

        val bundle = period?.let {
            accountingEngine.buildFinancialReportBundle(
                accounts = data.accounts,
                entries = data.entries,
                period = it
            )
        }

        ReportUiState(
            isLoading = false,
            currencyCode = data.currencyCode,
            periods = data.periods,
            selectedPeriod = period,
            selectedTab = tab,
            bundle = bundle
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportUiState()
    )

    fun selectPeriod(periodId: String) {
        selectedPeriodId.value = periodId
    }

    fun selectTab(tab: ReportTab) {
        selectedTab.value = tab
    }
}
