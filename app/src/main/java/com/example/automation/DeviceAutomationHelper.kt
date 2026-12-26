package com.example.automation

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings

class DeviceAutomationHelper(private val context: Context) {

    fun openWifiSettings(): Boolean {
        return launchSystemIntent(Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    fun openBluetoothSettings(): Boolean {
        return launchSystemIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    fun openDisplaySettings(): Boolean {
        return launchSystemIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun openBatterySettings(): Boolean {
        return launchSystemIntent(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
    }

    fun openSoundSettings(): Boolean {
        return launchSystemIntent(Intent(Settings.ACTION_SOUND_SETTINGS))
    }

    fun openAccessibilitySettings(): Boolean {
        return launchSystemIntent(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openAppSettings(): Boolean {
        return launchSystemIntent(Intent(Settings.ACTION_APPLICATION_SETTINGS))
    }

    fun openSystemSettings(): Boolean {
        return launchSystemIntent(Intent(Settings.ACTION_SETTINGS))
    }

    fun openAlarmClock(): Boolean {
        return launchSystemIntent(Intent(AlarmClock.ACTION_SHOW_ALARMS))
    }

    private fun launchSystemIntent(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
