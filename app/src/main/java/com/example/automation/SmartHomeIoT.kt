package com.example.automation

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DeviceType {
    LIGHT,
    THERMOSTAT,
    FAN,
    LOCK,
    PLUG
}

data class SmartDevice(
    val id: String,
    val name: String,
    val type: DeviceType,
    var isOn: Boolean,
    var level: Int = 0 // 0-100% brightness or temperature in °C (e.g., 22)
)

/**
 * IoT Smart Home Bridge that allows RANI AI to control home automation devices
 * such as smart lights, thermostats, AC temperature, fans, and locks via voice commands.
 */
class SmartHomeBridge(private val context: Context) {

    private val _devices = MutableStateFlow(
        listOf(
            SmartDevice("light_living", "लिविंग रूम लाइट", DeviceType.LIGHT, true, 80),
            SmartDevice("light_bed", "बेडरूम लाइट", DeviceType.LIGHT, false, 50),
            SmartDevice("ac_thermostat", "AC थर्मोस्टेट", DeviceType.THERMOSTAT, true, 23),
            SmartDevice("fan_living", "स्मार्ट सीलिंग फैन", DeviceType.FAN, true, 3),
            SmartDevice("lock_front", "मुख्य दरवाज़ा लॉक", DeviceType.LOCK, true, 1),
            SmartDevice("plug_kitchen", "किचन स्मार्ट प्लग", DeviceType.PLUG, false, 0)
        )
    )
    val devices: StateFlow<List<SmartDevice>> = _devices.asStateFlow()

    fun toggleDevice(id: String): String {
        val current = _devices.value.toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            val dev = current[index]
            dev.isOn = !dev.isOn
            _devices.value = current
            return "${dev.name} अब ${if (dev.isOn) "चालू (ON)" else "बंद (OFF)"} है! 🏠"
        }
        return "डिवाइस नहीं मिला।"
    }

    fun setDeviceLevel(id: String, level: Int): String {
        val current = _devices.value.toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            val dev = current[index]
            dev.level = level
            dev.isOn = true
            _devices.value = current
            return "${dev.name} को $level पर सेट कर दिया गया है! 🏠"
        }
        return "डिवाइस नहीं मिला।"
    }

    /**
     * Parses spoken or typed smart home commands in Hindi/Hinglish/English
     */
    fun handleSmartHomeCommand(command: String): Pair<Boolean, String> {
        val lower = command.lowercase().trim()

        // 1. Temperature / Thermostat
        if (lower.contains("temp") || lower.contains("thermostat") || lower.contains("ac") ||
            lower.contains("degrees") || lower.contains("degree") || lower.contains("एसी") || lower.contains("तापमान")
        ) {
            val digits = lower.filter { it.isDigit() }
            if (digits.isNotEmpty()) {
                val temp = digits.toInt().coerceIn(16, 30)
                val acIndex = _devices.value.indexOfFirst { it.type == DeviceType.THERMOSTAT }
                if (acIndex != -1) {
                    val ac = _devices.value[acIndex]
                    ac.level = temp
                    ac.isOn = true
                    _devices.value = _devices.value.toList()
                    return Pair(true, "AC थर्मोस्टेट को $temp°C पर सेट कर दिया है! ❄️")
                }
            }
        }

        // 2. Lights On/Off
        val isTurnOn = lower.contains("on") || lower.contains("chalao") || lower.contains("jlao") ||
            lower.contains("open") || lower.contains("चालू") || lower.contains("जलाओ") || lower.contains("खोलो")
        val isTurnOff = lower.contains("off") || lower.contains("band") || lower.contains("close") ||
            lower.contains("बंद") || lower.contains("बुझा")

        if (lower.contains("light") || lower.contains("banti") || lower.contains("batti") ||
            lower.contains("bulb") || lower.contains("लाइट") || lower.contains("बत्ती") || lower.contains("बल्ब")
        ) {
            val target = if (lower.contains("bed") || lower.contains("बेड")) "light_bed" else "light_living"
            val current = _devices.value.toMutableList()
            val index = current.indexOfFirst { it.id == target }
            if (index != -1) {
                current[index].isOn = isTurnOn && !isTurnOff
                _devices.value = current
                val devName = current[index].name
                val status = if (current[index].isOn) "चालू (ON)" else "बंद (OFF)"
                return Pair(true, "$devName अब $status है! 💡")
            }
        }

        // 3. Fan / Lock / Plug general matching
        if (lower.contains("fan") || lower.contains("पंखा") || lower.contains("पंख")) {
            val current = _devices.value.toMutableList()
            val index = current.indexOfFirst { it.type == DeviceType.FAN }
            if (index != -1) {
                if (isTurnOn) current[index].isOn = true
                if (isTurnOff) current[index].isOn = false
                _devices.value = current
                return Pair(true, "${current[index].name} अब ${if (current[index].isOn) "चालू (ON)" else "बंद (OFF)"} है! 🌀")
            }
        }

        // 4. General device matching
        for (dev in _devices.value) {
            val nameKeyword = dev.name.lowercase()
            if (lower.contains(nameKeyword) || lower.contains(dev.id)) {
                val current = _devices.value.toMutableList()
                val index = current.indexOfFirst { it.id == dev.id }
                if (index != -1) {
                    if (isTurnOn) current[index].isOn = true
                    if (isTurnOff) current[index].isOn = false
                    _devices.value = current
                    return Pair(true, "${dev.name} अब ${if (current[index].isOn) "चालू (ON)" else "बंद (OFF)"} है! 🏠")
                }
            }
        }

        return Pair(false, "स्मार्ट होम डिवाइस समझ नहीं आया।")
    }
}
