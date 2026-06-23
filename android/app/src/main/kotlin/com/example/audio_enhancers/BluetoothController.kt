package com.example.audio_enhancers

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.media.AudioManager

class BluetoothController(private val context: Context) {

    private val adapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()

    fun isHeadsetConnected(): Boolean {
        return try {
            adapter?.isEnabled == true &&
                    (adapter.bondedDevices?.isNotEmpty() == true)
        } catch (se: SecurityException) {
            false
        }
    }

    fun getPairedDevices(): List<String> {
        return try {
            adapter?.bondedDevices?.map {
                it.name ?: "Unknown Device"
            } ?: emptyList()
        } catch (se: SecurityException) {
            emptyList()
        }
    }

    fun getCurrentDevice(): String {
        return try {
            adapter?.bondedDevices?.firstOrNull()?.name
                ?: "No Device Connected"
        } catch (se: SecurityException) {
            "No Device Connected"
        }
    }

    fun routeForCommunication() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        am.mode = AudioManager.MODE_IN_COMMUNICATION

        try {
            am.startBluetoothSco()
            am.isBluetoothScoOn = true
        } catch (_: Exception) {
        }
    }

    fun stopRouting() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        try {
            am.stopBluetoothSco()
            am.isBluetoothScoOn = false
        } catch (_: Exception) {
        }

        am.mode = AudioManager.MODE_NORMAL
    }
}