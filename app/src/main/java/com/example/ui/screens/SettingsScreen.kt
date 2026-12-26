package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.activity.compose.BackHandler
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PersonaStyle
import com.example.data.model.ResponseLanguage
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniHotPink
import com.example.ui.theme.RaniNeonPink
import com.example.ui.theme.RaniNeonViolet
import com.example.ui.theme.RaniSuccess
import com.example.ui.theme.RaniTextMuted
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary
import com.example.ui.viewmodel.RaniViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: RaniViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    val handleBack = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onBack()
    }

    BackHandler {
        handleBack()
    }

    val userSettings by viewModel.userSettings.collectAsState()

    var apiKeyInput by remember(userSettings.customApiKey) { mutableStateOf(userSettings.customApiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionTestResult by remember { mutableStateOf<String?>(null) }
    var connectionSuccess by remember { mutableStateOf(false) }

    var modelDropdownExpanded by remember { mutableStateOf(false) }
    val availableModels by viewModel.availableModels.collectAsState()
    val isFetchingModels by viewModel.isFetchingModels.collectAsState()

    val claudeTermuxMasterPrompt = """
        I am building an Android Kotlin Jetpack Compose app named "RANI AI".
        Please generate the complete, self-contained Kotlin files for building on Android directly via Termux using Gradle.
        Target SDK: 36, minSdk: 24, Compose BOM 2024.09.00.
        Include all imports, no placeholders. Ensure compatibility with standard Android Gradle CLI.
    """.trimIndent()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings & AI Brain 🧠",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Section 1: 100% Offline AI Brain
            SectionHeader(icon = Icons.Default.Key, title = "RANI OFFLINE BRAIN (ZERO INTERNET)", color = RaniSuccess)

            CardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "100% Offline Mode (No Internet)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (userSettings.offlineMode) RaniSuccess else RaniTextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (userSettings.offlineMode) {
                                "Active: Chat, Voice, Memory, Smart Home, Math, Music & Coding sab bina internet ke chal raha hai."
                            } else {
                                "Cloud Gemini mode active (internet required)."
                            },
                            fontSize = 11.sp,
                            color = RaniTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = userSettings.offlineMode,
                        onCheckedChange = { viewModel.setOfflineMode(it) },
                        modifier = Modifier.testTag("offline_mode_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RaniDarkBackground,
                            checkedTrackColor = RaniSuccess
                        )
                    )
                }

                if (!userSettings.offlineMode) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Google Gemini API Key (Optional Cloud Mode)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RaniTextPrimary
                    )
                    Text(
                        text = "Enter your custom Google AI Studio key below when using online mode.",
                        fontSize = 11.sp,
                        color = RaniTextMuted
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it
                        viewModel.updateApiKey(it)
                    },
                    placeholder = { Text("AIzaSy... (leave empty for default)", color = RaniTextMuted, fontSize = 12.sp) },
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = RaniTextSecondary
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_key_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RaniDarkBackground,
                        unfocusedContainerColor = RaniDarkBackground,
                        focusedBorderColor = RaniElectricCyan,
                        unfocusedBorderColor = RaniCardBorder,
                        focusedTextColor = RaniTextPrimary,
                        unfocusedTextColor = RaniTextPrimary
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Test Connection Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaniElectricCyan)
                            .clickable(enabled = !isTestingConnection) {
                                scope.launch {
                                    isTestingConnection = true
                                    connectionTestResult = null
                                    val keyToTest = if (apiKeyInput.isNotBlank()) apiKeyInput else viewModel.userSettings.value.customApiKey
                                    val result = viewModel.testApiKeyConnection(keyToTest, userSettings.modelName)
                                    isTestingConnection = false
                                    result.onSuccess {
                                        connectionSuccess = true
                                        connectionTestResult = "Connected! Gemini responded: $it"
                                    }.onFailure {
                                        connectionSuccess = false
                                        connectionTestResult = it.localizedMessage ?: "Connection failed"
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("test_api_key_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = RaniDarkBackground, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Testing...", color = RaniDarkBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text("Test Connection ⚡", color = RaniDarkBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Save Confirmation
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = RaniSuccess, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Auto-saved", fontSize = 11.sp, color = RaniTextSecondary)
                    }
                }

                connectionTestResult?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (connectionSuccess) RaniSuccess.copy(alpha = 0.15f) else RaniHotPink.copy(alpha = 0.15f))
                            .border(1.dp, if (connectionSuccess) RaniSuccess else RaniHotPink, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = msg,
                            color = if (connectionSuccess) RaniSuccess else RaniHotPink,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Model Selection Dropdown + Live Model Fetch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Gemini Model Identifier", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RaniTextPrimary)
                        Text(
                            text = "Gemini 4, Helium, 3.x & 2.5 active models",
                            fontSize = 10.sp,
                            color = RaniTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaniNeonViolet.copy(alpha = 0.2f))
                            .border(1.dp, RaniNeonViolet, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isFetchingModels) {
                                scope.launch {
                                    connectionTestResult = null
                                    val keyToUse = if (apiKeyInput.isNotBlank()) apiKeyInput else viewModel.userSettings.value.customApiKey
                                    val result = viewModel.fetchLiveModels(keyToUse)
                                    result.onSuccess { models ->
                                        connectionSuccess = true
                                        connectionTestResult = "Loaded ${models.size} active Gemini models from Google API!"
                                    }.onFailure { err ->
                                        connectionSuccess = false
                                        connectionTestResult = err.localizedMessage ?: "Unable to fetch live models"
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("fetch_live_models_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isFetchingModels) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = RaniNeonViolet, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Fetching...", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RaniNeonViolet)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "Fetch Live Models", tint = RaniNeonViolet, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Fetch Live", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RaniNeonViolet)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                ExposedDropdownMenuBox(
                    expanded = modelDropdownExpanded,
                    onExpandedChange = { modelDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = userSettings.modelName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("model_selector_dropdown"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RaniDarkBackground,
                            unfocusedContainerColor = RaniDarkBackground,
                            focusedBorderColor = RaniElectricCyan,
                            unfocusedBorderColor = RaniCardBorder,
                            focusedTextColor = RaniTextPrimary,
                            unfocusedTextColor = RaniTextPrimary
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = modelDropdownExpanded,
                        onDismissRequest = { modelDropdownExpanded = false }
                    ) {
                        availableModels.forEach { m ->
                            val badge = when {
                                m == "gemini-3.8-flash" -> " (Recommended)"
                                m.startsWith("gemini-4") || m.contains("helium") -> " (Gen 4)"
                                else -> ""
                            }
                            DropdownMenuItem(
                                text = { Text("$m$badge") },
                                onClick = {
                                    viewModel.updateModel(m)
                                    modelDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 2: Persona & Companion Style
            SectionHeader(icon = Icons.Default.Psychology, title = "RANI COMPANION PERSONALITY", color = RaniNeonViolet)

            CardContainer {
                PersonaStyle.entries.forEach { persona ->
                    val isSelected = userSettings.persona == persona
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) RaniNeonViolet.copy(alpha = 0.15f) else RaniDarkBackground)
                            .border(1.dp, if (isSelected) RaniNeonViolet else RaniCardBorder, RoundedCornerShape(10.dp))
                            .clickable { viewModel.updatePersona(persona) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = persona.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) RaniNeonPink else RaniTextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = persona.description,
                                fontSize = 11.sp,
                                color = RaniTextSecondary
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = RaniNeonViolet, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 3: Language Settings
            SectionHeader(icon = Icons.Default.RecordVoiceOver, title = "RESPONSE LANGUAGE", color = RaniNeonPink)

            CardContainer {
                ResponseLanguage.entries.forEach { lang ->
                    val isSelected = userSettings.language == lang
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) RaniNeonPink.copy(alpha = 0.15f) else RaniDarkBackground)
                            .border(1.dp, if (isSelected) RaniNeonPink else RaniCardBorder, RoundedCornerShape(10.dp))
                            .clickable { viewModel.updateLanguage(lang) }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lang.title,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) RaniNeonPink else RaniTextPrimary
                        )
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = RaniNeonPink, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 4: Voice & Speech Tuning
            SectionHeader(icon = Icons.AutoMirrored.Filled.VolumeUp, title = "TEXT-TO-SPEECH VOICE TUNING", color = RaniElectricCyan)

            CardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Auto-Speak Responses", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RaniTextPrimary)
                        Text("Speak RANI's answers out loud", fontSize = 11.sp, color = RaniTextSecondary)
                    }
                    Switch(
                        checked = userSettings.autoSpeakReplies,
                        onCheckedChange = { viewModel.setAutoSpeak(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RaniDarkBackground,
                            checkedTrackColor = RaniElectricCyan
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Pitch Slider
                Text(
                    text = "Voice Pitch: ${String.format("%.2f", userSettings.speechPitch)}x (Female Tone)",
                    fontSize = 12.sp,
                    color = RaniTextPrimary
                )
                Slider(
                    value = userSettings.speechPitch,
                    onValueChange = { viewModel.updateVoice(userSettings.speechRate, it) },
                    valueRange = 0.8f..1.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = RaniElectricCyan,
                        activeTrackColor = RaniElectricCyan
                    )
                )

                // Speed Slider
                Text(
                    text = "Speech Rate: ${String.format("%.2f", userSettings.speechRate)}x",
                    fontSize = 12.sp,
                    color = RaniTextPrimary
                )
                Slider(
                    value = userSettings.speechRate,
                    onValueChange = { viewModel.updateVoice(it, userSettings.speechPitch) },
                    valueRange = 0.7f..1.4f,
                    colors = SliderDefaults.colors(
                        thumbColor = RaniNeonViolet,
                        activeTrackColor = RaniNeonViolet
                    )
                )

                // Test Voice Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(RaniDeepSurface)
                        .border(1.dp, RaniElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable {
                            viewModel.speakMessage("Main yahin hoon! ❤️ Aapki voice settings bilkul perfect hain.")
                        }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Test RANI Voice 🔊", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniElectricCyan)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 5: Claude / Termux Code Generation Prompt
            SectionHeader(icon = Icons.Default.Terminal, title = "PROMPT FOR CLAUDE & TERMUX WORKFLOW", color = RaniNeonViolet)

            CardContainer {
                Text(
                    text = "Claude Prompt Generator 📝",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaniTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Claude se RANI AI ke features aur Termux compatible code likhwane ke liye ye prompt copy karein:",
                    fontSize = 11.sp,
                    color = RaniTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(RaniDarkBackground)
                        .padding(10.dp)
                ) {
                    Text(
                        text = claudeTermuxMasterPrompt,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = RaniNeonViolet
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(RaniNeonViolet)
                        .clickable {
                            clipboardManager.setText(AnnotatedString(claudeTermuxMasterPrompt))
                            Toast.makeText(context, "Prompt copied for Claude! 📋", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = RaniDarkBackground, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Claude Prompt", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RaniDarkBackground)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 6: Privacy & Storage
            SectionHeader(icon = Icons.Default.Security, title = "PRIVACY & LOCAL STORAGE", color = RaniHotPink)

            CardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Conversation Memory", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RaniTextPrimary)
                        Text("Remember recent context locally", fontSize = 11.sp, color = RaniTextSecondary)
                    }
                    Switch(
                        checked = userSettings.memoryEnabled,
                        onCheckedChange = { viewModel.setMemoryEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RaniDarkBackground,
                            checkedTrackColor = RaniHotPink
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(RaniHotPink.copy(alpha = 0.15f))
                        .border(1.dp, RaniHotPink, RoundedCornerShape(10.dp))
                        .clickable {
                            viewModel.clearChatHistory()
                            Toast.makeText(context, "All chat memory wiped clean! 🧹", Toast.LENGTH_SHORT).show()
                        }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = RaniHotPink, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear All Chat Memory", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniHotPink)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun CardContainer(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(RaniCardSurface)
            .border(1.dp, RaniCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Column(content = content)
    }
}
