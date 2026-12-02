package com.ganz.neraca

import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.domain.model.AppSettings
import com.ganz.neraca.domain.model.ThemeMode
import com.ganz.neraca.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailySplashRuleTest {

    private class FakeSettingsRepository(initial: AppSettings) : SettingsRepository {
        private val state = MutableStateFlow(initial)
        override fun observeSettings(): Flow<AppSettings> = state
        override suspend fun getSettings(): AppSettings = state.value
        override suspend fun updateUserName(name: String) { state.value = state.value.copy(userName = name) }
        override suspend fun updateCurrency(currencyCode: String) { state.value = state.value.copy(currencyCode = currencyCode) }
        override suspend fun updateThemeMode(themeMode: ThemeMode) { state.value = state.value.copy(themeMode = themeMode) }
        override suspend fun updateActivePeriod(periodId: String?) { state.value = state.value.copy(activePeriodId = periodId) }
        override suspend fun markSplashShownToday(isoDate: String) { state.value = state.value.copy(lastSplashDate = isoDate) }
    }

    @Test
    fun `splash shows once per day and skips subsequent launches on same day`() = runTest {
        val today = DateUtils.formatIso(LocalDate.now())
        val yesterday = DateUtils.formatIso(LocalDate.now().minusDays(1))

        val repo = FakeSettingsRepository(AppSettings(lastSplashDate = yesterday))

        // First launch today -> should show splash
        val firstCheck = repo.getSettings().lastSplashDate != today
        assertTrue(firstCheck)

        // Mark shown
        repo.markSplashShownToday(today)
        assertEquals(today, repo.getSettings().lastSplashDate)

        // Second launch same day -> should NOT show splash
        val secondCheck = repo.getSettings().lastSplashDate != today
        assertFalse(secondCheck)
    }
}
