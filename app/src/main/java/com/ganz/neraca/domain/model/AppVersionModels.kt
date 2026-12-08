package com.ganz.neraca.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppVersionHistory(
    @SerialName("app_name") val appName: String = "NERACA",
    @SerialName("latest_version") val latestVersion: String = "",
    val versions: List<VersionReleaseNote> = emptyList()
)

@Serializable
data class VersionReleaseNote(
    @SerialName("version_name") val versionName: String = "",
    @SerialName("version_code") val versionCode: Long = 0L,
    @SerialName("release_date") val releaseDate: String = "",
    val title: String = "",
    val description: String = "",
    val changes: List<String> = emptyList()
)

data class InstalledAppVersion(
    val versionName: String,
    val versionCode: Long
)
