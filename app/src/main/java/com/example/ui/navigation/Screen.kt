package com.example.ui.navigation

sealed class Screen(val route: String, val title: String) {
    data object Home : Screen("home", "रानी AI")
    data object Chat : Screen("chat", "बातचीत")
    data object AppLauncher : Screen("app_launcher", "ऐप्स लॉन्चर")
    data object YouTubeMusic : Screen("youtube_music", "ऑफ़लाइन संगीत")
    data object CodingAssistant : Screen("coding_assistant", "कोडिंग असिस्टेंट")
    data object DeviceTools : Screen("device_tools", "फ़ोन टूल्स")
    data object Settings : Screen("settings", "सेटिंग्स व ब्रेन")
    data object History : Screen("history", "मेमोरी व इतिहास")
    data object SmartHome : Screen("smart_home", "स्मार्ट होम IoT")
}
