package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.automation.DeviceAutomationHelper
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniHotPink
import com.example.ui.theme.RaniNeonPink
import com.example.ui.theme.RaniNeonViolet
import com.example.ui.theme.RaniSuccess
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary
import com.example.ui.theme.RaniWarning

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
    onBack: () -> Unit
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val helper = remember { DeviceAutomationHelper(context) }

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
                        text = "फ़ोन टूल्स व ऑटोमेशन ⚡",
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(RaniDeepSurface)
                    .border(1.dp, RaniElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(RaniElectricCyan.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Accessibility, contentDescription = null, tint = RaniElectricCyan, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "स्क्रीन ऑटोमेशन और एक्सेसिबिलिटी",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "एंड्रॉयड सुरक्षा के कारण कोई भी ऐप आपकी अनुमति के बिना दूसरी स्क्रीन नहीं चला सकता। स्मार्ट ऑटोमेशन के लिए फ़ोन की एक्सेसिबिलिटी सेटिंग्स खोल सकते हैं।",
                        fontSize = 11.sp,
                        color = RaniTextPrimary,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(RaniElectricCyan)
                            .clickable { helper.openAccessibilitySettings() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "एक्सेसिबिलिटी सेटिंग्स खोलें",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniDarkBackground
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.Launch, contentDescription = null, tint = RaniDarkBackground, modifier = Modifier.size(14.dp))
                    }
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
                    text = "रानी आपकी गोपनीयता का सम्मान करती है। कोई बैकग्राउंड डेटा बाहर नहीं भेजा जाता।",
                    fontSize = 11.sp,
                    color = RaniTextSecondary
                )
            }
        }
    }
}
