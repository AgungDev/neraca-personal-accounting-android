package com.ganz.neraca.domain.repository

import com.ganz.neraca.domain.model.AppVersionHistory
import com.ganz.neraca.domain.model.InstalledAppVersion

interface AppVersionRepository {
    suspend fun getAppVersionHistory(): Result<AppVersionHistory>
    fun getInstalledAppVersion(): InstalledAppVersion
}
