package com.ganz.neraca.data.repository

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.ganz.neraca.domain.model.AppVersionHistory
import com.ganz.neraca.domain.model.InstalledAppVersion
import com.ganz.neraca.domain.repository.AppVersionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppVersionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : AppVersionRepository {

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override suspend fun getAppVersionHistory(): Result<AppVersionHistory> = withContext(Dispatchers.IO) {
        runCatching {
            context.assets.open("app_versions.json").use { inputStream ->
                val jsonString = inputStream.bufferedReader().use { it.readText() }
                jsonParser.decodeFromString<AppVersionHistory>(jsonString)
            }
        }.mapCatching { history ->
            val sortedVersions = history.versions.sortedByDescending { it.versionCode }
            history.copy(versions = sortedVersions)
        }
    }

    override fun getInstalledAppVersion(): InstalledAppVersion {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
            InstalledAppVersion(
                versionName = packageInfo.versionName ?: "1.2.0",
                versionCode = code
            )
        } catch (_: Exception) {
            InstalledAppVersion(versionName = "1.2.0", versionCode = 5L)
        }
    }
}
