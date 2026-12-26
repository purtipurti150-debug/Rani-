package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Power
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.automation.DeviceType
import com.example.automation.SmartDevice
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniHotPink
import com.example.ui.theme.RaniNeonViolet
import com.example.ui.theme.RaniSuccess
import com.example.ui.theme.RaniTextMuted
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary
import com.example.ui.viewmodel.RaniViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartHomeDevicesScreen(
    viewModel: RaniViewModel,
    onBack: () -> Unit
) {
    val smartHomeBridge = viewModel.smartHomeBridge
    val devices by smartHomeBridge.devices.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Power,
                            contentDescription = null,
                            tint = RaniElectricCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Smart Home IoT",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniTextPrimary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("smarthome_back_button")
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
        ) {
            // Voice command tip banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RaniDeepSurface)
                    .border(1.dp, RaniElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(RaniElectricCyan.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = RaniElectricCyan, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Voice IoT Control",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniElectricCyan
                        )
                        Text(
                            text = "Say: 'Turn on living room light' or 'Set AC to 22 degrees'",
                            fontSize = 11.sp,
                            color = RaniTextSecondary
                        )
                    }
                }
            }

            // Devices Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(1),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(devices, key = { it.id }) { device ->
                    SmartDeviceCard(
                        device = device,
                        onToggle = { smartHomeBridge.toggleDevice(device.id) },
                        onLevelChange = { newLevel -> smartHomeBridge.setDeviceLevel(device.id, newLevel) }
                    )
                }
            }
        }
    }
}

@Composable
fun SmartDeviceCard(
    device: SmartDevice,
    onToggle: () -> Unit,
    onLevelChange: (Int) -> Unit
) {
    val icon = when (device.type) {
        DeviceType.LIGHT -> Icons.Default.Lightbulb
        DeviceType.THERMOSTAT -> Icons.Default.AcUnit
        DeviceType.FAN -> Icons.Default.ElectricBolt
        DeviceType.LOCK -> Icons.Default.Lock
        DeviceType.PLUG -> Icons.Default.Power
    }

    val accentColor = if (device.isOn) RaniElectricCyan else RaniTextMuted

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, if (device.isOn) RaniElectricCyan.copy(alpha = 0.5f) else RaniCardBorder, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = RaniCardSurface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = device.name,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = device.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniTextPrimary
                        )
                        Text(
                            text = if (device.isOn) {
                                if (device.type == DeviceType.THERMOSTAT) "Active (${device.level}°C)"
                                else if (device.type == DeviceType.LIGHT) "ON (${device.level}%)"
                                else "Status: ON"
                            } else "Status: OFF",
                            fontSize = 12.sp,
                            color = if (device.isOn) RaniSuccess else RaniTextMuted
                        )
                    }
                }

                Switch(
                    checked = device.isOn,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = RaniDarkBackground,
                        checkedTrackColor = RaniElectricCyan,
                        uncheckedThumbColor = RaniTextMuted,
                        uncheckedTrackColor = RaniDeepSurface
                    ),
                    modifier = Modifier.testTag("switch_${device.id}")
                )
            }

            // If thermostat or dimmable light, show slider
            if (device.isOn && (device.type == DeviceType.THERMOSTAT || device.type == DeviceType.LIGHT)) {
                Spacer(modifier = Modifier.height(12.dp))
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (device.type == DeviceType.THERMOSTAT) "Target Temperature" else "Brightness Level",
                            fontSize = 11.sp,
                            color = RaniTextSecondary
                        )
                        Text(
                            text = if (device.type == DeviceType.THERMOSTAT) "${device.level}°C" else "${device.level}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniElectricCyan
                        )
                    }
                    Slider(
                        value = device.level.toFloat(),
                        onValueChange = { onLevelChange(it.toInt()) },
                        valueRange = if (device.type == DeviceType.THERMOSTAT) 16f..30f else 0f..100f,
                        steps = if (device.type == DeviceType.THERMOSTAT) 14 else 10,
                        colors = SliderDefaults.colors(
                            thumbColor = RaniElectricCyan,
                            activeTrackColor = RaniElectricCyan,
                            inactiveTrackColor = RaniDeepSurface
                        )
                    )
                }
            }
        }
    }
}
