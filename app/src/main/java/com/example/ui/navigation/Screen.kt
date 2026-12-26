package com.example.ui.navigation

sealed class Screen(val route: String, val title: String) {
    data object Home : Screen("home", "RANI AI")
    data object Chat : Screen("chat", "Conversation")
    data object AppLauncher : Screen("app_launcher", "Apps Launcher")
    data object YouTubeMusic : Screen("youtube_music", "YouTube Music")
    data object CodingAssistant : Screen("coding_assistant", "Coding Assistant")
    data object DeviceTools : Screen("device_tools", "Device Automation")
    data object Settings : Screen("settings", "Settings & Brain")
    data object History : Screen("history", "Memory & Snippets")
    data object SmartHome : Screen("smart_home", "Smart Home IoT")
}

