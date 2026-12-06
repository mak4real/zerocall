package com.zerocall.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.zerocall.app.data.MediaStorageManager
import com.zerocall.app.data.PresetRepository
import com.zerocall.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ZeroCallApp : Application() {

  lateinit var mediaStorageManager: MediaStorageManager
    private set
  lateinit var presetRepository: PresetRepository
    private set
  lateinit var settingsRepository: SettingsRepository
    private set

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  override fun onCreate() {
    super.onCreate()
    mediaStorageManager = MediaStorageManager(this)
    presetRepository = PresetRepository(this, mediaStorageManager)
    settingsRepository = SettingsRepository(this)
    createNotificationChannels()
    appScope.launch { presetRepository.loadIfNeeded() }
  }

  private fun createNotificationChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java) ?: return

      val countdownChannel =
        NotificationChannel(
            CHANNEL_COUNTDOWN,
            "Scheduled Sync",
            NotificationManager.IMPORTANCE_LOW
          )
          .apply {
            description = "Discreet background countdown indicator"
            setShowBadge(false)
            setSound(null, null)
          }

      val incomingCallChannel =
        NotificationChannel(
            CHANNEL_INCOMING_CALL,
            "Incoming Call Alerts",
            NotificationManager.IMPORTANCE_HIGH
          )
          .apply {
            description = "Displays full-screen incoming call interface"
            setSound(null, null) // CallAudioController manages ringtone & ringer volume cleanly
            enableVibration(false) // CallVibrationController manages custom patterns
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
          }

      manager.createNotificationChannel(countdownChannel)
      manager.createNotificationChannel(incomingCallChannel)
    }
  }

  companion object {
    const val CHANNEL_COUNTDOWN = "zerocall_countdown"
    const val CHANNEL_INCOMING_CALL = "zerocall_incoming_call"
  }
}
