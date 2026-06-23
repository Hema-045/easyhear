package com.example.audio_enhancers

import android.util.Log

import android.content.Intent
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {

    private val CHANNEL =
        "ai_hearing_channel"

    override fun configureFlutterEngine(
        flutterEngine: FlutterEngine
    ) {

        val TAG = "MainActivity"

        super.configureFlutterEngine(
            flutterEngine
        )

        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            CHANNEL
        ).setMethodCallHandler { call, result ->

            when (call.method) {

                "start" -> {

                    val intent = Intent(
                        this,
                        AudioForegroundService::class.java
                    )

                    startForegroundService(intent)

                    result.success(null)
                }

                "stop" -> {

                    val intent = Intent(
                        this,
                        AudioForegroundService::class.java
                    )

                    stopService(intent)

                    result.success(null)
                }

                "setGain" -> {

                    val gain =
                        call.argument<Double>("gain")
                            ?: 1.0

                    AudioController.gain =
                        gain.toFloat()

                    result.success(null)
                }

                "setNoiseReduction" -> {

                    val enabled =
                        call.argument<Boolean>("enabled")
                            ?: false

                    AudioController.noiseReduction =
                        enabled
                    Log.d(TAG, "setNoiseReduction: $enabled")

                    result.success(null)
                }

                "setNoiseReductionIntensity" -> {
                    val v = call.argument<Double>("intensity") ?: 0.5
                    AudioController.suppressionIntensity = v
                    Log.d(TAG, "setNoiseReductionIntensity: $v")
                    result.success(null)
                }

                "setNoiseReductionMode" -> {
                    val m = call.argument<Int>("mode") ?: 1
                    AudioController.suppressionMode = m
                    Log.d(TAG, "setNoiseReductionMode: $m")
                    result.success(null)
                }

                "getProcessingLatency" -> {
                    Log.d(TAG, "getProcessingLatency -> ${AudioController.processingLatencyMs}")
                    result.success(AudioController.processingLatencyMs)
                }

                "getBluetoothStatus" -> {
                    val bt = BluetoothController(this)
                    val connected = bt.isHeadsetConnected()
                    val device = bt.getCurrentDevice()
                    Log.d(TAG, "getBluetoothStatus: connected=$connected device=$device")
                    result.success(mapOf("connected" to connected, "device" to device))
                }

                

                else -> {
                    result.notImplemented()
                }
            }
        }
    }
}