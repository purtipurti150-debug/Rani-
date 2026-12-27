package com.example.automation

import android.content.Context
import com.example.data.model.InstalledApp

class AppLauncherHelper(private val context: Context) {

    private val appLauncher = AppLauncher(context)

    suspend fun getInstalledLaunchableApps(): List<InstalledApp> {
        return appLauncher.getInstalledApps()
    }

    fun launchAppByPackage(packageName: String): Boolean {
        return appLauncher.launchApp(packageName)
    }

    suspend fun findAndLaunchApp(query: String): Pair<Boolean, String> {
        return when (val result = appLauncher.handleVoiceLaunchCommand(query)) {
            is VoiceLaunchResult.Success -> Pair(true, result.message)
            is VoiceLaunchResult.AppNotFound -> Pair(false, result.message)
            is VoiceLaunchResult.NotAVoiceLaunchCommand -> {
                // If it wasn't prefixed with "open", try fuzzy matching the raw query directly
                val apps = appLauncher.getInstalledApps()
                val matched = appLauncher.fuzzyMatchApp(query, apps)
                if (matched != null && appLauncher.launchApp(matched.packageName)) {
                    Pair(true, "${matched.appName} खोल दिया गया है! ❤️")
                } else {
                    Pair(false, "'$query' नाम का ऐप फ़ोन में नहीं मिला।")
                }
            }
        }
    }
}
