package com.example.automation

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.InstalledApp
import com.example.ui.screens.drawableToBitmap
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniNeonViolet
import com.example.ui.theme.RaniTextMuted
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

sealed class VoiceLaunchResult {
    data class Success(val app: InstalledApp, val message: String) : VoiceLaunchResult()
    data class AppNotFound(val queriedName: String, val message: String) : VoiceLaunchResult()
    data class NotAVoiceLaunchCommand(val reason: String) : VoiceLaunchResult()
}

/**
 * Handles discovery and launching of installed applications on the Android device via PackageManager,
 * with advanced fuzzy matching for voice-activated commands like "Open [App Name]".
 */
class AppLauncher(private val context: Context) {

    /**
     * Retrieves all launchable installed applications using the Android PackageManager.
     */
    suspend fun getInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val packageManager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = packageManager.queryIntentActivities(intent, 0)
        resolveInfos.mapNotNull { resolveInfo ->
            val pkg = resolveInfo.activityInfo.packageName
            val label = resolveInfo.loadLabel(packageManager)?.toString() ?: pkg
            val icon = try {
                resolveInfo.loadIcon(packageManager)
            } catch (_: Exception) {
                null
            }
            if (pkg != context.packageName) {
                InstalledApp(appName = label, packageName = pkg, icon = icon)
            } else null
        }.sortedBy { it.appName.lowercase() }
    }

    /**
     * Launches the target application by package name using an explicit launch Intent.
     */
    fun launchApp(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Extracts the target application name from a spoken command (e.g. "Open Chrome", "WhatsApp kholo").
     */
    fun extractAppNameFromVoice(command: String): String? {
        val lower = command.lowercase().trim()

        val isLaunchRequest = lower.startsWith("open ") ||
            lower.startsWith("launch ") ||
            lower.startsWith("start ") ||
            lower.endsWith(" kholo") ||
            lower.endsWith(" khol do") ||
            lower.endsWith(" chalao") ||
            lower.endsWith(" खोलो") ||
            lower.endsWith(" चलाओ") ||
            lower.contains(" open karo") ||
            lower.contains(" launch karo")

        if (!isLaunchRequest) return null

        var target = lower
            .replace("रानी,", "")
            .replace("रानी", "")
            .replace("rani,", "")
            .replace("rani", "")
            .replace("please", "")
            .replace("खोलो", "")
            .replace("चलाओ", "")
            .replace("ऐप", "")
            .replace("open karo", "")
            .replace("launch karo", "")
            .replace("open", "")
            .replace("launch", "")
            .replace("start", "")
            .replace("kholo", "")
            .replace("khol do", "")
            .replace("chalao", "")
            .replace("the", "")
            .replace("my", "")
            .replace("app", "")
            .replace("application", "")
            .trim()

        return if (target.isNotBlank()) target else null
    }

    /**
     * Uses fuzzy matching with Levenshtein similarity, token containment, and common synonyms
     * to find the best matching installed app.
     */
    fun fuzzyMatchApp(target: String, installedApps: List<InstalledApp>): InstalledApp? {
        val cleanedTarget = target.lowercase().trim()
        if (cleanedTarget.isEmpty()) return null

        // 1. Exact match
        installedApps.find { it.appName.equals(cleanedTarget, ignoreCase = true) }?.let { return it }

        // 2. Prefix match
        installedApps.find { it.appName.lowercase().startsWith(cleanedTarget) }?.let { return it }

        // 3. Synonym mapping
        val synonymTarget = when (cleanedTarget) {
            "watsapp", "whatsap", "whats app", "wa" -> "whatsapp"
            "youtub", "yt", "you tube" -> "youtube"
            "chrom", "browser", "internet" -> "chrome"
            "calc", "hisab", "calculator" -> "calculator"
            "insta", "ig" -> "instagram"
            "setting", "settings", "phone settings" -> "settings"
            "cam", "camera", "photo" -> "camera"
            "mail", "email", "gmail" -> "gmail"
            "map", "maps", "navigation" -> "maps"
            "spotify", "spotifi" -> "spotify"
            else -> cleanedTarget
        }

        installedApps.find { it.appName.lowercase().contains(synonymTarget) }?.let { return it }

        // 4. Token containment (e.g. "calc" in "Google Calculator")
        installedApps.find { app ->
            val tokens = app.appName.lowercase().split(" ", "-", "_", ".")
            tokens.any { token -> token == synonymTarget || token.startsWith(synonymTarget) }
        }?.let { return it }

        // 5. Contains substring match
        installedApps.find { it.appName.lowercase().contains(cleanedTarget) }?.let { return it }
        installedApps.find { it.packageName.lowercase().contains(cleanedTarget) }?.let { return it }

        // 6. Levenshtein edit distance fuzzy score
        var bestMatch: InstalledApp? = null
        var highestScore = 0.0

        for (app in installedApps) {
            val appLower = app.appName.lowercase()
            val score = calculateSimilarity(cleanedTarget, appLower)
            if (score > highestScore && score >= 0.60) {
                highestScore = score
                bestMatch = app
            }
        }

        return bestMatch
    }

    /**
     * Executes voice-activated launching by parsing the voice command, fuzzy matching, and launching via Intent.
     */
    suspend fun handleVoiceLaunchCommand(voiceCommand: String): VoiceLaunchResult = withContext(Dispatchers.IO) {
        val appName = extractAppNameFromVoice(voiceCommand)
            ?: return@withContext VoiceLaunchResult.NotAVoiceLaunchCommand("Not an app launch command")

        val installedApps = getInstalledApps()
        val matchedApp = fuzzyMatchApp(appName, installedApps)

        if (matchedApp != null) {
            val success = launchApp(matchedApp.packageName)
            if (success) {
                VoiceLaunchResult.Success(matchedApp, "${matchedApp.appName} खोल दिया गया है! ❤️")
            } else {
                VoiceLaunchResult.AppNotFound(matchedApp.appName, "${matchedApp.appName} खोलने में समस्या आई।")
            }
        } else {
            // Check well-known fallback packages directly
            val fallbackPkg = when (appName) {
                "youtube", "यूट्यूब" -> "com.google.android.youtube"
                "whatsapp", "व्हाट्सएप" -> "com.whatsapp"
                "chrome", "क्रोम" -> "com.android.chrome"
                "instagram", "इंस्टाग्राम" -> "com.instagram.android"
                "calculator", "कैलकुलेटर" -> "com.google.android.calculator"
                "settings", "सेटिंग्स" -> "com.android.settings"
                "camera", "कैमरा" -> "com.google.android.GoogleCamera"
                "maps", "मैप्स" -> "com.google.android.apps.maps"
                "gmail", "जीमेल" -> "com.google.android.gm"
                "spotify", "स्पॉटिफाई" -> "com.spotify.music"
                else -> null
            }

            if (fallbackPkg != null && launchApp(fallbackPkg)) {
                VoiceLaunchResult.Success(
                    InstalledApp(appName.replaceFirstChar { it.uppercase() }, fallbackPkg),
                    "ऐप खोल दिया गया है! ❤️"
                )
            } else {
                VoiceLaunchResult.AppNotFound(appName, "'$appName' नाम का ऐप आपके फ़ोन में नहीं मिला।")
            }
        }
    }

    private fun calculateSimilarity(s1: String, s2: String): Double {
        val maxLen = max(s1.length, s2.length)
        if (maxLen == 0) return 1.0
        val dist = levenshteinDistance(s1, s2)
        return (maxLen - dist).toDouble() / maxLen.toDouble()
    }

    private fun levenshteinDistance(lhs: CharSequence, rhs: CharSequence): Int {
        val len0 = lhs.length + 1
        val len1 = rhs.length + 1

        var cost = IntArray(len0) { it }
        var newcost = IntArray(len0) { 0 }

        for (i in 1 until len1) {
            newcost[0] = i
            for (j in 1 until len0) {
                val match = if (lhs[j - 1] == rhs[i - 1]) 0 else 1
                val costReplace = cost[j - 1] + match
                val costInsert = cost[j] + 1
                val costDelete = newcost[j - 1] + 1
                newcost[j] = min(min(costInsert, costDelete), costReplace)
            }
            val swap = cost
            cost = newcost
            newcost = swap
        }
        return cost[len0 - 1]
    }
}

/**
 * Screen displaying the installed launchable applications with search and launch capabilities.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLauncherBasicScreen(
    appLauncher: AppLauncher = AppLauncher(LocalContext.current),
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        apps = appLauncher.getInstalledApps()
        isLoading = false
    }

    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter {
            it.appName.contains(searchQuery.trim(), ignoreCase = true) ||
            it.packageName.contains(searchQuery.trim(), ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "इंस्टॉल किए गए ऐप्स (${apps.size})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("app_launcher_basic_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "वापस",
                            tint = RaniTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RaniDarkBackground)
            )
        },
        containerColor = RaniDarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("इंस्टॉल किए गए ऐप्स खोजें...", color = RaniTextMuted, fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "खोजें",
                        tint = RaniElectricCyan
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "साफ़ करें",
                                tint = RaniTextSecondary
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("app_launcher_basic_search"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = RaniDeepSurface,
                    unfocusedContainerColor = RaniDeepSurface,
                    focusedBorderColor = RaniElectricCyan,
                    unfocusedBorderColor = RaniCardBorder,
                    focusedTextColor = RaniTextPrimary,
                    unfocusedTextColor = RaniTextPrimary
                ),
                singleLine = true
            )

            // Voice Command Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RaniCardSurface)
                    .border(1.dp, RaniCardBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Mic, contentDescription = null, tint = RaniElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "आवाज़ से खोलें: बोलें 'WhatsApp खोलो' या 'Chrome चलाओ'",
                        fontSize = 11.sp,
                        color = RaniTextSecondary
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RaniElectricCyan)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(RaniDeepSurface)
                                .border(1.dp, RaniCardBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    val success = appLauncher.launchApp(app.packageName)
                                    if (!success) {
                                        Toast.makeText(context, "${app.appName} नहीं खुल पाया", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(12.dp)
                                .testTag("launch_item_${app.packageName}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bitmap = app.icon?.let { drawableToBitmap(it) }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = app.appName,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RaniNeonViolet.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.appName.take(1).uppercase(),
                                        color = RaniNeonViolet,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RaniTextPrimary
                                )
                                Text(
                                    text = app.packageName,
                                    fontSize = 11.sp,
                                    color = RaniTextMuted,
                                    maxLines = 1
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(RaniElectricCyan.copy(alpha = 0.15f))
                                    .clickable {
                                        val success = appLauncher.launchApp(app.packageName)
                                        if (!success) {
                                            Toast.makeText(context, "${app.appName} नहीं खुल पाया", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Launch,
                                    contentDescription = "खोलें",
                                    tint = RaniElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
