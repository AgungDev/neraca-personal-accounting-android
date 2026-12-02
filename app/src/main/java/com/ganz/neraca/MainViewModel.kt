package com.ganz.neraca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.core.database.DatabaseInitializer
import com.ganz.neraca.domain.model.ThemeMode
import com.ganz.neraca.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class MainAppUiState(
    val isReady: Boolean = false,
    val showDailySplash: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val databaseInitializer: DatabaseInitializer,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val isReadyFlow = MutableStateFlow(false)
    private val showSplashFlow = MutableStateFlow(false)

    val uiState: StateFlow<MainAppUiState> = combine(
        isReadyFlow,
        showSplashFlow,
        settingsRepository.observeSettings()
    ) { ready, showSplash, settings ->
        MainAppUiState(
            isReady = ready,
            showDailySplash = showSplash,
            themeMode = settings.themeMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainAppUiState()
    )

    init {
        viewModelScope.launch {
            databaseInitializer.ensureInitialized()
            val settings = settingsRepository.getSettings()
            val todayIso = DateUtils.formatIso(LocalDate.now())
            showSplashFlow.value = settings.lastSplashDate != todayIso
            isReadyFlow.value = true
        }
    }

    fun onSplashFinished() {
        if (!showSplashFlow.value) return
        showSplashFlow.value = false
        viewModelScope.launch {
            val todayIso = DateUtils.formatIso(LocalDate.now())
            settingsRepository.markSplashShownToday(todayIso)
        }
    }
}
