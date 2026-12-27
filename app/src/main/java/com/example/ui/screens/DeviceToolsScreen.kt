package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.automation.DeviceAutomationHelper
import com.example.automation.RaniAccessibilityService
import com.example.automation.ScreenAction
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
import com.example.ui.theme.RaniWarning
import com.example.ui.viewmodel.RaniViewModel
import kotlinx.coroutines.launch

data class DeviceToolItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val color: Color,
    val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceToolsScreen(
    viewModel: RaniViewModel,
    onBack: () -> Unit
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val helper = remember { DeviceAutomationHelper(context) }

    val serviceConnected by viewModel.isAccessibilityConnected.collectAsState()
    var settingsFlagActive by remember { mutableStateOf(RaniAccessibilityService.isAccessibilityEnabled(context)) }
    val isAutomationActive = serviceConnected || settingsFlagActive

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                settingsFlagActive = RaniAccessibilityService.isAccessibilityEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var targetAppName by remember { mutableStateOf("WhatsApp") }
    var textToWrite by remember { mutableStateOf("") }
    var autoSend by remember { mutableStateOf(false) }
    var tapTargetText by remember { mutableStateOf("") }
    var executionFeedback by remember { mutableStateOf<String?>(null) }

    val appPresetChips = listOf("WhatsApp", "YouTube", "Chrome", "Messages", "Notes", "मौजूदा स्क्रीन")

    val tools = remember {
        listOf(
            DeviceToolItem("वाई-फ़ाई सेटिंग्स", "वायरलेस नेटवर्क प्रबंधित करें", Icons.Default.Wifi, RaniElectricCyan) {
                helper.openWifiSettings()
            },
            DeviceToolItem("ब्लूटूथ", "ऑडियो व अन्य डिवाइस जोड़ें", Icons.Default.Bluetooth, RaniNeonViolet) {
                helper.openBluetoothSettings()
            },
            DeviceToolItem("डिस्प्ले व ब्राइटनेस", "डार्क मोड और स्क्रीन समय", Icons.Default.Brightness6, RaniWarning) {
                helper.openDisplaySettings()
            },
            DeviceToolItem("बैटरी सेवर", "पावर मोड और बैटरी स्वास्थ्य", Icons.Default.BatteryChargingFull, RaniSuccess) {
                helper.openBatterySettings()
            },
            DeviceToolItem("आवाज़ और वाइब्रेशन", "वॉल्यूम, रिंगटोन और अलार्म", Icons.AutoMirrored.Filled.VolumeUp, RaniNeonPink) {
                helper.openSoundSettings()
            },
            DeviceToolItem("अलार्म और घड़ी", "सुबह का अलार्म व टाइमर लगाएं", Icons.Default.Alarm, RaniHotPink) {
                helper.openAlarmClock()
            },
            DeviceToolItem("इंस्टॉल किए गए ऐप्स", "अनुमतियाँ और स्टोरेज देखें", Icons.Default.Apps, RaniElectricCyan) {
                helper.openAppSettings()
            },
            DeviceToolItem("मुख्य फ़ोन सेटिंग्स", "पूरे एंड्रॉयड फ़ोन की सेटिंग्स", Icons.Default.Settings, RaniTextSecondary) {
                helper.openSystemSettings()
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "स्क्रीन टच व फ़ोन टूल्स ⚡",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("device_tools_back")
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // 1. Accessibility Status Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RaniDeepSurface)
                    .border(
                        1.dp,
                        if (isAutomationActive) RaniSuccess.copy(alpha = 0.65f) else RaniElectricCyan.copy(alpha = 0.55f),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background((if (isAutomationActive) RaniSuccess else RaniElectricCyan).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Accessibility,
                                    contentDescription = null,
                                    tint = if (isAutomationActive) RaniSuccess else RaniElectricCyan,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "रानी स्क्रीन ऑटोमेशन",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniTextPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background((if (isAutomationActive) RaniSuccess else RaniWarning).copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isAutomationActive) "सक्रिय ✅" else "बंद ⚠️",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAutomationActive) RaniSuccess else RaniWarning
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isAutomationActive) {
                            "रानी अब आपके कहने पर स्क्रीन टच कर सकती है, स्क्रॉल कर सकती है और किसी भी ऐप में मैसेज लिख सकती है।"
                        } else {
                            "किसी भी ऐप में जाकर मैसेज लिखने और स्क्रीन टच चलाने के लिए एक्सेसिबिलिटी सेटिंग्स में 'रानी AI' को चालू करें।"
                        },
                        fontSize = 11.sp,
                        color = RaniTextSecondary,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isAutomationActive) RaniCardSurface else RaniElectricCyan)
                            .border(
                                1.dp,
                                if (isAutomationActive) RaniCardBorder else RaniElectricCyan,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { helper.openAccessibilitySettings() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("open_accessibility_settings_btn"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAutomationActive) "एक्सेसिबिलिटी सेटिंग्स देखें" else "एक्सेसिबिलिटी चालू करें",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isAutomationActive) RaniElectricCyan else RaniDarkBackground
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.Launch,
                            contentDescription = null,
                            tint = if (isAutomationActive) RaniElectricCyan else RaniDarkBackground,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Open App & Type Message Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RaniCardSurface)
                    .border(1.dp, RaniNeonViolet.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EditNote, contentDescription = null, tint = RaniNeonViolet, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "किसी ऐप में जाकर मैसेज / टेक्स्ट लिखें ✍️",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "बोलकर उदाहरण: \"WhatsApp खोलकर नमस्ते भाई लिखो\" या नीचे लिखें:",
                    fontSize = 11.sp,
                    color = RaniTextSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Target app preset chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    appPresetChips.forEach { chipApp ->
                        val selected = targetAppName.equals(chipApp, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selected) RaniNeonViolet else RaniDeepSurface)
                                .border(1.dp, if (selected) RaniNeonViolet else RaniCardBorder, RoundedCornerShape(18.dp))
                                .clickable { targetAppName = chipApp }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chipApp,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) RaniDarkBackground else RaniTextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = textToWrite,
                    onValueChange = { textToWrite = it },
                    placeholder = { Text("ऐप की स्क्रीन पर लिखने वाला मैसेज लिखें...", fontSize = 13.sp, color = RaniTextMuted) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("automation_message_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RaniDeepSurface,
                        unfocusedContainerColor = RaniDeepSurface,
                        focusedBorderColor = RaniNeonViolet,
                        unfocusedBorderColor = RaniCardBorder,
                        focusedTextColor = RaniTextPrimary,
                        unfocusedTextColor = RaniTextPrimary
                    ),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "लिखने के बाद Send/Search दबाएं",
                        fontSize = 12.sp,
                        color = RaniTextSecondary
                    )
                    Switch(
                        checked = autoSend,
                        onCheckedChange = { autoSend = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RaniDarkBackground,
                            checkedTrackColor = RaniElectricCyan
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (textToWrite.isBlank()) {
                            Toast.makeText(context, "कृपया लिखने वाला मैसेज दर्ज करें", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val chosenApp = if (targetAppName == "मौजूदा स्क्रीन") null else targetAppName
                        coroutineScope.launch {
                            val res = viewModel.runScreenAction(
                                ScreenAction.OpenAppAndType(
                                    appName = chosenApp,
                                    textToType = textToWrite.trim(),
                                    autoSend = autoSend
                                )
                            )
                            executionFeedback = res.message
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("run_app_write_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RaniNeonViolet)
                ) {
                    Text(
                        text = if (targetAppName == "मौजूदा स्क्रीन") "स्क्रीन पर लिखें ✍️" else "$targetAppName में जाकर लिखें ✍️",
                        color = RaniDarkBackground,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Screen Touch & Scroll Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RaniCardSurface)
                    .border(1.dp, RaniElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TouchApp, contentDescription = null, tint = RaniElectricCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "स्क्रीन टच व स्क्रॉल कंट्रोल 👆",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickTouchButton("सेंटर टच 👆", Modifier.weight(1f)) {
                        coroutineScope.launch {
                            executionFeedback = viewModel.runScreenAction(ScreenAction.TapCenter).message
                        }
                    }
                    QuickTouchButton("ऊपर स्क्रॉल ⬆️", Modifier.weight(1f)) {
                        coroutineScope.launch {
                            executionFeedback = viewModel.runScreenAction(ScreenAction.Swipe("UP")).message
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickTouchButton("नीचे स्क्रॉल ⬇️", Modifier.weight(1f)) {
                        coroutineScope.launch {
                            executionFeedback = viewModel.runScreenAction(ScreenAction.Swipe("DOWN")).message
                        }
                    }
                    QuickTouchButton("बैक बटन ↩️", Modifier.weight(1f)) {
                        coroutineScope.launch {
                            executionFeedback = viewModel.runScreenAction(ScreenAction.GlobalNav("BACK")).message
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = tapTargetText,
                        onValueChange = { tapTargetText = it },
                        placeholder = { Text("बटन का नाम (जैसे Send, Search)", fontSize = 12.sp, color = RaniTextMuted) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RaniDeepSurface,
                            unfocusedContainerColor = RaniDeepSurface,
                            focusedBorderColor = RaniElectricCyan,
                            unfocusedBorderColor = RaniCardBorder,
                            focusedTextColor = RaniTextPrimary,
                            unfocusedTextColor = RaniTextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (tapTargetText.isBlank()) {
                                Toast.makeText(context, "पहले बटन/टेक्स्ट का नाम लिखें", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            coroutineScope.launch {
                                executionFeedback = viewModel.runScreenAction(
                                    ScreenAction.ClickByText(appName = null, targetText = tapTargetText.trim())
                                ).message
                            }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RaniElectricCyan)
                    ) {
                        Text("टच करें", color = RaniDarkBackground, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            executionFeedback?.let { fb ->
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaniDeepSurface)
                        .border(1.dp, RaniElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = fb,
                        fontSize = 12.sp,
                        color = RaniTextPrimary,
                        lineHeight = 17.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "फ़ोन शॉर्टकट्स",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = RaniTextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            tools.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaniCardSurface)
                        .border(1.dp, RaniCardBorder, RoundedCornerShape(12.dp))
                        .clickable(onClick = item.action)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(item.color.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = item.icon, contentDescription = item.title, tint = item.color, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RaniTextPrimary)
                        Text(text = item.description, fontSize = 11.sp, color = RaniTextSecondary)
                    }
                    Icon(imageVector = Icons.AutoMirrored.Filled.Launch, contentDescription = "खोलें", tint = RaniTextSecondary, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = RaniSuccess, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "रानी आपकी गोपनीयता का सम्मान करती है। स्क्रीन ऑटोमेशन केवल आपके कहने पर ही चलता है।",
                    fontSize = 11.sp,
                    color = RaniTextSecondary
                )
            }
        }
    }
}

@Composable
private fun QuickTouchButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(RaniDeepSurface)
            .border(1.dp, RaniCardBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = RaniElectricCyan
        )
    }
}
