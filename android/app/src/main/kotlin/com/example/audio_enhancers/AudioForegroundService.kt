package com.example.audio_enhancers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import android.util.Log

class AudioForegroundService : Service() {
  private var controller: AudioController? = null
  private var btController: BluetoothController? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    btController = BluetoothController(this)
    controller = AudioController()
    Log.d("AudioForegroundService", "onCreate: controller created")
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val notification = NotificationCompat.Builder(this, "ai_hearing_channel")
      .setContentTitle("AI Hearing Assistant")
      .setContentText("Streaming audio to headset")
      .setSmallIcon(android.R.drawable.ic_btn_speak_now)
      .build()

    startForeground(1, notification)

    Log.d("AudioForegroundService", "onStartCommand: starting controller and routing")

    // Route audio to Bluetooth if available
    btController?.routeForCommunication()

    // Start audio pipeline
    controller?.start()
    Log.d("AudioForegroundService", "onStartCommand: controller.start() called")

    return START_STICKY
  }

  override fun onDestroy() {
    super.onDestroy()
    controller?.stop()
    btController?.stopRouting()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val chan = NotificationChannel("ai_hearing_channel", "AI Hearing", NotificationManager.IMPORTANCE_LOW)
      val manager = getSystemService(NotificationManager::class.java)
      manager.createNotificationChannel(chan)
    }
  }
}
