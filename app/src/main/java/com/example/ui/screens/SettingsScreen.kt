package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiRoutingMode
import com.example.data.model.PersonaStyle
import com.example.data.model.ResponseLanguage
import com.example.data.model.ResponseLengthMode
import com.example.ui.components.OtaRagSettingsCard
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: RaniViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    val handleBack = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onBack()
    }
    BackHandler { handleBack() }

    val userSettings by viewModel.userSettings.collectAsState()
    val availableModels by viewModel.availableModels.collectAsState()
    val isFetchingModels by viewModel.isFetchingModels.collectAsState()
    val isOtaSyncing by viewModel.isOtaSyncing.collectAsState()
    val otaStatusText by viewModel.otaStatusText.collectAsState()
    val ragChunks by viewModel.ragChunks.collectAsState()

    var apiKeyInput by remember(userSettings.customApiKey) { mutableStateOf(userSettings.customApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionTestResult by remember { mutableStateOf<String?>(null) }
    var connectionSuccess by remember { mutableStateOf(false) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "सेटिंग्स, AI इंजन और OTA",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "वापस", tint = RaniTextPrimary)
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
            // 1. 3-Way Routing Mode & Context RAM Control
            SectionHeader(icon = Icons.Default.Psychology, title = "हाइब्रिड AI इंजन और 5 GB RAM सुरक्षा", color = RaniSuccess)
            CardContainer {
                AiRoutingMode.entries.forEach { mode ->
                    val selected = userSettings.aiRoutingMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) RaniSuccess.copy(alpha = 0.16f) else RaniDarkBackground)
                            .border(1.dp, if (selected) RaniSuccess else RaniCardBorder, RoundedCornerShape(10.dp))
                            .clickable { viewModel.setAiRoutingMode(mode) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("routing_mode_${mode.name}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.titleHindi,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) RaniSuccess else RaniTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = RaniSuccess, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("जवाब की लंबाई:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResponseLengthMode.entries.forEach { lengthMode ->
                        val selected = userSettings.responseLengthMode == lengthMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) RaniElectricCyan else RaniDarkBackground)
                                .border(1.dp, if (selected) RaniElectricCyan else RaniCardBorder, RoundedCornerShape(10.dp))
                                .clickable { viewModel.setResponseLengthMode(lengthMode) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lengthMode.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) RaniDarkBackground else RaniTextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "लोकल मॉडल मैक्स कॉन्टेक्स्ट: ${userSettings.maxContextTokens} टोकन (5 GB RAM सुरक्षित)",
                    fontSize = 12.sp,
                    color = RaniTextPrimary
                )
                Slider(
                    value = userSettings.maxContextTokens.toFloat(),
                    onValueChange = { viewModel.setMaxContextTokens((it / 256).toInt() * 256) },
                    valueRange = 512f..2048f,
                    steps = 5,
                    colors = SliderDefaults.colors(thumbColor = RaniSuccess, activeTrackColor = RaniSuccess)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Gemini API Key & Model Selector (ALWAYS visible so user can test even in Offline/Local mode!)
            SectionHeader(icon = Icons.Default.Key, title = "गूगल जेमिनी API कुंजी व मॉडल", color = RaniElectricCyan)
            CardContainer {
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it
                        viewModel.updateApiKey(it)
                    },
                    placeholder = { Text("AIzaSy... (स्पेस व इनविज़िबल कैरेक्टर अपने आप हटेंगे)", color = RaniTextMuted, fontSize = 11.sp) },
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "दिखाएं या छुपाएं",
                                tint = RaniTextSecondary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("api_key_input"),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaniElectricCyan)
                            .clickable(enabled = !isTestingConnection) {
                                scope.launch {
                                    isTestingConnection = true
                                    connectionTestResult = null
                                    val keyToTest = apiKeyInput.ifBlank { userSettings.customApiKey }
                                    val res = viewModel.testApiKeyConnection(keyToTest, userSettings.modelName)
                                    isTestingConnection = false
                                    res.onSuccess {
                                        connectionSuccess = true
                                        connectionTestResult = it
                                    }.onFailure {
                                        connectionSuccess = false
                                        connectionTestResult = it.localizedMessage ?: "कनेक्शन असफल"
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("test_api_key_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = RaniDarkBackground, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("जाँच जारी...", color = RaniDarkBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text("कनेक्शन जाँचें", color = RaniDarkBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaniNeonViolet.copy(alpha = 0.2f))
                            .border(1.dp, RaniNeonViolet, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isFetchingModels) {
                                scope.launch {
                                    val keyToUse = apiKeyInput.ifBlank { userSettings.customApiKey }
                                    val res = viewModel.fetchLiveModels(keyToUse)
                                    res.onSuccess { list ->
                                        connectionSuccess = true
                                        connectionTestResult = "${list.size} सक्रिय Gemini मॉडल लोड हो गए!"
                                    }.onFailure { err ->
                                        connectionSuccess = false
                                        connectionTestResult = err.localizedMessage ?: "लाइव मॉडल लोड नहीं हो पाए"
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("fetch_live_models_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Refresh, contentDescription = "लाइव मॉडल", tint = RaniNeonViolet, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("लाइव लाएं", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RaniNeonViolet)
                        }
                    }
                }

                connectionTestResult?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = msg,
                        fontSize = 11.sp,
                        color = if (connectionSuccess) RaniSuccess else RaniHotPink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (connectionSuccess) RaniSuccess.copy(alpha = 0.14f) else RaniHotPink.copy(alpha = 0.14f))
                            .padding(8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("जेमिनी मॉडल चुनें (gemini-2.5-flash, gemini-4-hydrogen, आदि):", fontSize = 11.sp, color = RaniTextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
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
                                m == "gemini-2.5-flash" -> " (स्थिर अनुशंसित)"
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

            Spacer(modifier = Modifier.height(18.dp))

            // 3. OTA Prompt / RAG / Model Manifest Updater
            SectionHeader(icon = Icons.Default.CloudDownload, title = "OTA ऑटो-अपडेट व लोकल RAG ज्ञानकोष", color = RaniElectricCyan)
            OtaRagSettingsCard(
                otaUrl = userSettings.otaManifestUrl,
                otaVersion = userSettings.otaVersion,
                wifiOnly = userSettings.wifiOnlyDownload,
                isSyncing = isOtaSyncing,
                otaStatusText = otaStatusText,
                customSystemPrompt = userSettings.customSystemPrompt,
                ragChunks = ragChunks,
                onOtaUrlAndWifiChange = { url, wifi -> viewModel.updateOtaConfig(url, wifi) },
                onSyncClick = { url -> viewModel.syncOtaManifest(url) },
                onSaveCustomPrompt = { p ->
                    viewModel.updateCustomSystemPrompt(p)
                    Toast.makeText(context, "कस्टम सिस्टम प्रॉम्प्ट सेव हो गया!", Toast.LENGTH_SHORT).show()
                },
                onAddLocalRag = { t, c, k ->
                    viewModel.addLocalRagChunk(t, c, k)
                    Toast.makeText(context, "RAG जानकारी जुड़ गई!", Toast.LENGTH_SHORT).show()
                },
                onDeleteRag = { viewModel.deleteRagChunk(it) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Voice Tuning (Sweet, Thin hi-IN Voice defaults: Pitch 1.18, Rate 0.95)
            SectionHeader(icon = Icons.AutoMirrored.Filled.VolumeUp, title = "मधुर व पतली हिंदी आवाज़", color = RaniNeonPink)
            CardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("जवाब अपने आप बोलकर सुनाएं", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RaniTextPrimary)
                        Text("डिफ़ॉल्ट: Pitch 1.18x • Speed 0.95x (भावपूर्ण हिंदी)", fontSize = 11.sp, color = RaniTextSecondary)
                    }
                    Switch(
                        checked = userSettings.autoSpeakReplies,
                        onCheckedChange = { viewModel.setAutoSpeak(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = RaniDarkBackground, checkedTrackColor = RaniNeonPink)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("आवाज़ की पतलापन / मधुरता (Pitch): ${String.format(Locale.US, "%.2f", userSettings.speechPitch)}x", fontSize = 12.sp, color = RaniTextPrimary)
                Slider(
                    value = userSettings.speechPitch,
                    onValueChange = { viewModel.updateVoice(userSettings.speechRate, it) },
                    valueRange = 0.85f..1.45f,
                    colors = SliderDefaults.colors(thumbColor = RaniNeonPink, activeTrackColor = RaniNeonPink)
                )
                Text("बोलने की गति (Speed): ${String.format(Locale.US, "%.2f", userSettings.speechRate)}x", fontSize = 12.sp, color = RaniTextPrimary)
                Slider(
                    value = userSettings.speechRate,
                    onValueChange = { viewModel.updateVoice(it, userSettings.speechPitch) },
                    valueRange = 0.75f..1.35f,
                    colors = SliderDefaults.colors(thumbColor = RaniElectricCyan, activeTrackColor = RaniElectricCyan)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RaniDeepSurface)
                        .border(1.dp, RaniNeonPink.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .clickable { viewModel.speakMessage("नमस्ते! मैं रानी हूँ। क्या मेरी मधुर आवाज़ अब बिल्कुल अच्छी लग रही है?") }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("आवाज़ टेस्ट करें", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniNeonPink)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Persona & Language
            SectionHeader(icon = Icons.Default.RecordVoiceOver, title = "व्यक्तित्व और भाषा", color = RaniNeonViolet)
            CardContainer {
                PersonaStyle.entries.forEach { persona ->
                    val selected = userSettings.persona == persona
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) RaniNeonViolet.copy(alpha = 0.16f) else RaniDarkBackground)
                            .border(1.dp, if (selected) RaniNeonViolet else RaniCardBorder, RoundedCornerShape(10.dp))
                            .clickable { viewModel.updatePersona(persona) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(persona.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (selected) RaniNeonPink else RaniTextPrimary)
                            Text(persona.description, fontSize = 11.sp, color = RaniTextSecondary)
                        }
                        if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = RaniNeonViolet, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ResponseLanguage.entries.forEach { lang ->
                        val selected = userSettings.language == lang
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) RaniNeonPink else RaniDarkBackground)
                                .border(1.dp, if (selected) RaniNeonPink else RaniCardBorder, RoundedCornerShape(10.dp))
                                .clickable { viewModel.updateLanguage(lang) }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lang.title.substringBefore(" "), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (selected) RaniDarkBackground else RaniTextPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Privacy
            SectionHeader(icon = Icons.Default.Security, title = "गोपनीयता और लोकल स्टोरेज", color = RaniHotPink)
            CardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("बातचीत याद रखें (मेमोरी)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RaniTextPrimary)
                        Text("लोकल डेटाबेस में सुरक्षित रखें", fontSize = 11.sp, color = RaniTextSecondary)
                    }
                    Switch(
                        checked = userSettings.memoryEnabled,
                        onCheckedChange = { viewModel.setMemoryEnabled(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = RaniDarkBackground, checkedTrackColor = RaniHotPink)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RaniHotPink.copy(alpha = 0.16f))
                        .border(1.dp, RaniHotPink, RoundedCornerShape(10.dp))
                        .clickable {
                            viewModel.clearChatHistory()
                            Toast.makeText(context, "वर्तमान चैट साफ़ हो गई!", Toast.LENGTH_SHORT).show()
                        }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = RaniHotPink, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("वर्तमान चैट साफ़ करें", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniHotPink)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    color: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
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
