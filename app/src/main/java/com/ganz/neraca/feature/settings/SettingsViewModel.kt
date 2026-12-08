package com.ganz.neraca.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.AppSettings
import com.ganz.neraca.domain.model.AppVersionHistory
import com.ganz.neraca.domain.model.InstalledAppVersion
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.model.ThemeMode
import com.ganz.neraca.domain.repository.AccountingPeriodRepository
import com.ganz.neraca.domain.repository.AppVersionRepository
import com.ganz.neraca.domain.repository.BackupRepository
import com.ganz.neraca.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val periods: List<AccountingPeriod> = emptyList(),
    val versionHistory: AppVersionHistory = AppVersionHistory(),
    val installedVersion: InstalledAppVersion = InstalledAppVersion("1.2.0", 5L),
    val infoMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val periodRepository: AccountingPeriodRepository,
    private val backupRepository: BackupRepository,
    private val appVersionRepository: AppVersionRepository
) : ViewModel() {

    private val messages = MutableStateFlow<Pair<String?, String?>>(null to null)
    private val versionHistory = MutableStateFlow(AppVersionHistory())

    init {
        loadVersionHistory()
    }

    private fun loadVersionHistory() {
        viewModelScope.launch {
            appVersionRepository.getAppVersionHistory()
                .onSuccess { history ->
                    versionHistory.value = history
                }
                .onFailure {
                    val installed = appVersionRepository.getInstalledAppVersion()
                    versionHistory.value = AppVersionHistory(
                        appName = "NERACA",
                        latestVersion = installed.versionName,
                        versions = emptyList()
                    )
                }
        }
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        periodRepository.observePeriods(),
        versionHistory,
        messages
    ) { settings, periods, history, msg ->
        SettingsUiState(
            settings = settings,
            periods = periods,
            versionHistory = history,
            installedVersion = appVersionRepository.getInstalledAppVersion(),
            infoMessage = msg.first,
            errorMessage = msg.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(installedVersion = appVersionRepository.getInstalledAppVersion())
    )

    fun updateUserName(name: String) {
        viewModelScope.launch {
            settingsRepository.updateUserName(name)
            messages.value = "Nama pengguna diperbarui." to null
        }
    }

    fun updateCurrency(code: String) {
        viewModelScope.launch {
            settingsRepository.updateCurrency(code)
            messages.value = "Mata uang diubah ke $code." to null
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateThemeMode(mode)
        }
    }

    fun selectActivePeriod(periodId: String) {
        viewModelScope.launch {
            settingsRepository.updateActivePeriod(periodId)
            messages.value = "Periode aktif diperbarui." to null
        }
    }

    fun createMonthlyPeriod(yearMonth: YearMonth) {
        viewModelScope.launch {
            val id = "period-${yearMonth.year}-${yearMonth.monthValue.toString().padStart(2, '0')}"
            val existing = periodRepository.getPeriodById(id)
            val period = if (existing != null) {
                messages.value = null to "Periode ${existing.name} sudah ada."
                return@launch
            } else {
                AccountingPeriod(
                    id = id.ifBlank { UUID.randomUUID().toString() },
                    name = DateUtils.formatMonthYear(yearMonth),
                    startDate = yearMonth.atDay(1),
                    endDate = yearMonth.atEndOfMonth(),
                    status = PeriodStatus.OPEN
                )
            }
            periodRepository.savePeriod(period)
            settingsRepository.updateActivePeriod(period.id)
            messages.value = "Periode ${period.name} dibuat dan diaktifkan." to null
        }
    }

    fun togglePeriodStatus(period: AccountingPeriod) {
        viewModelScope.launch {
            val newStatus = if (period.status == PeriodStatus.OPEN) PeriodStatus.CLOSED else PeriodStatus.OPEN
            val closedAt = if (newStatus == PeriodStatus.CLOSED) System.currentTimeMillis() else null
            periodRepository.updatePeriodStatus(period.id, newStatus, closedAt)
            messages.value = "Periode ${period.name} kini ${newStatus.label}." to null
        }
    }

    suspend fun generateBackupJson(): String = backupRepository.exportToJson()

    fun restoreFromJson(json: String) {
        viewModelScope.launch {
            runCatching {
                backupRepository.restoreFromJson(json)
            }.onSuccess {
                messages.value = "Data berhasil dipulihkan dari file cadangan." to null
            }.onFailure { err ->
                messages.value = null to (err.message ?: "Gagal memulihkan data cadangan.")
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            runCatching {
                backupRepository.resetToDefaults()
            }.onSuccess {
                messages.value = "Seluruh data telah direset ke pengaturan awal." to null
            }.onFailure { err ->
                messages.value = null to (err.message ?: "Gagal mereset data.")
            }
        }
    }

    fun showInfo(msg: String) {
        messages.update { msg to null }
    }

    fun showError(msg: String) {
        messages.update { null to msg }
    }

    fun clearMessages() {
        messages.value = null to null
    }
}
