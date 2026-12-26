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
            SmartDevice("light_living", "Living Room Light", DeviceType.LIGHT, true, 80),
            SmartDevice("light_bed", "Bedroom Light", DeviceType.LIGHT, false, 50),
            SmartDevice("ac_thermostat", "AC Thermostat", DeviceType.THERMOSTAT, true, 23),
            SmartDevice("fan_living", "Smart Ceiling Fan", DeviceType.FAN, true, 3),
            SmartDevice("lock_front", "Front Door Lock", DeviceType.LOCK, true, 1),
            SmartDevice("plug_kitchen", "Kitchen Smart Plug", DeviceType.PLUG, false, 0)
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
            return "${dev.name} is now ${if (dev.isOn) "ON" else "OFF"}! 🏠"
        }
        return "Device not found."
    }

    fun setDeviceLevel(id: String, level: Int): String {
        val current = _devices.value.toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            val dev = current[index]
            dev.level = level
            dev.isOn = true
            _devices.value = current
            return "${dev.name} set to $level! 🏠"
        }
        return "Device not found."
    }

    /**
     * Parses spoken or typed smart home commands (e.g., "Turn on living room light", "Set AC to 22 degrees")
     */
    fun handleSmartHomeCommand(command: String): Pair<Boolean, String> {
        val lower = command.lowercase().trim()

        // 1. Temperature / Thermostat
        if (lower.contains("temp") || lower.contains("thermostat") || lower.contains("ac") || lower.contains("degrees") || lower.contains("degree")) {
            val digits = lower.filter { it.isDigit() }
            if (digits.isNotEmpty()) {
                val temp = digits.toInt()
                val acIndex = _devices.value.indexOfFirst { it.type == DeviceType.THERMOSTAT }
                if (acIndex != -1) {
                    val ac = _devices.value[acIndex]
                    ac.level = temp
                    ac.isOn = true
                    _devices.value = _devices.value.toList()
                    return Pair(true, "AC Thermostat set to $temp°C! ❄️")
                }
            }
        }

        // 2. Lights On/Off
        val isTurnOn = lower.contains("on") || lower.contains("chalao") || lower.contains("jlao") || lower.contains("open")
        val isTurnOff = lower.contains("off") || lower.contains("band") || lower.contains("close")

        if (lower.contains("light") || lower.contains("banti") || lower.contains("batti") || lower.contains("bulb")) {
            val target = if (lower.contains("bed")) "light_bed" else "light_living"
            val current = _devices.value.toMutableList()
            val index = current.indexOfFirst { it.id == target }
            if (index != -1) {
                current[index].isOn = isTurnOn && !isTurnOff
                _devices.value = current
                val devName = current[index].name
                val status = if (current[index].isOn) "ON" else "OFF"
                return Pair(true, "$devName is now $status! 💡")
            }
        }

        // 3. General device matching
        for (dev in _devices.value) {
            val nameKeyword = dev.name.lowercase()
            if (lower.contains(nameKeyword) || lower.contains(dev.id)) {
                val current = _devices.value.toMutableList()
                val index = current.indexOfFirst { it.id == dev.id }
                if (index != -1) {
                    if (isTurnOn) current[index].isOn = true
                    if (isTurnOff) current[index].isOn = false
                    _devices.value = current
                    return Pair(true, "${dev.name} is now ${if (current[index].isOn) "ON" else "OFF"}! 🏠")
                }
            }
        }

        return Pair(false, "Smart home device samajh nahi aaya.")
    }
}
