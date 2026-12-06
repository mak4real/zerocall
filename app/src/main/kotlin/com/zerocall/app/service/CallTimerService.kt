package com.zerocall.app.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.zerocall.app.MainActivity
import com.zerocall.app.R
import com.zerocall.app.ZeroCallApp
import com.zerocall.app.call.CallActivity
import com.zerocall.app.call.CallSessionCoordinator
import com.zerocall.app.call.CallSessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CallTimerService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var countdownJob: Job? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_CANCEL -> {
        cancelTimer()
        return START_NOT_STICKY
      }
      ACTION_START_TIMER -> {
        val presetId = intent.getStringExtra(EXTRA_PRESET_ID) ?: return START_NOT_STICKY
        val delaySeconds = intent.getIntExtra(EXTRA_DELAY_SECONDS, 0).coerceAtLeast(0)
        val stealth = intent.getBooleanExtra(EXTRA_STEALTH_MODE, false)
        startCountdown(presetId = presetId, delaySeconds = delaySeconds, stealthMode = stealth)
      }
    }
    return START_NOT_STICKY
  }

  private fun startCountdown(presetId: String, delaySeconds: Int, stealthMode: Boolean) {
    countdownJob?.cancel()
    serviceScope.launch {
      val app = application as ZeroCallApp
      val settings = app.settingsRepository.settings.first()
      startForegroundDiscreet(settings.discreetNotificationTitle, settings.discreetNotificationBody)

      if (delaySeconds <= 0) {
        triggerIncomingCall(presetId)
        stopSelfSafe()
        return@launch
      }

      countdownJob =
        serviceScope.launch {
          for (remaining in delaySeconds downTo 1) {
            CallSessionCoordinator.update(
              CallSessionStatus.CountingDown(
                presetId = presetId,
                totalSeconds = delaySeconds,
                remainingSeconds = remaining,
                stealthMode = stealthMode
              )
            )
            delay(1000L)
          }
          triggerIncomingCall(presetId)
          stopSelfSafe()
        }
    }
  }

  private fun startForegroundDiscreet(title: String, body: String) {
    val openIntent =
      PendingIntent.getActivity(
        this,
        101,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
    val cancelIntent =
      PendingIntent.getService(
        this,
        102,
        Intent(this, CallTimerService::class.java).setAction(ACTION_CANCEL),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

    val notification =
      NotificationCompat.Builder(this, ZeroCallApp.CHANNEL_COUNTDOWN)
        .setSmallIcon(R.drawable.ic_stat_call_sync)
        .setContentTitle(title)
        .setContentText(body)
        .setOngoing(true)
        .setSilent(true)
        .setVisibility(NotificationCompat.VISIBILITY_SECRET)
        .setContentIntent(openIntent)
        .addAction(0, "Stop", cancelIntent)
        .build()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        NOTIFICATION_COUNTDOWN_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
      )
    } else {
      startForeground(NOTIFICATION_COUNTDOWN_ID, notification)
    }
  }

  private fun triggerIncomingCall(presetId: String) {
    CallSessionCoordinator.update(CallSessionStatus.Ringing(presetId))

    val callIntent =
      Intent(this, CallActivity::class.java).apply {
        putExtra(CallActivity.EXTRA_PRESET_ID, presetId)
        addFlags(
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
      }

    val fullScreenPendingIntent =
      PendingIntent.getActivity(
        this,
        201,
        callIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

    val app = application as ZeroCallApp
    val preset = app.presetRepository.getPresetById(presetId)
    val callerName = preset?.name ?: "Incoming Call"
    val callerSubtitle = preset?.subtitle ?: "Mobile"

    val callNotification =
      NotificationCompat.Builder(this, ZeroCallApp.CHANNEL_INCOMING_CALL)
        .setSmallIcon(R.drawable.ic_stat_call_sync)
        .setContentTitle(callerName)
        .setContentText("Incoming call • $callerSubtitle")
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setOngoing(true)
        .setFullScreenIntent(fullScreenPendingIntent, true)
        .setContentIntent(fullScreenPendingIntent)
        .build()

    val manager = getSystemService(NotificationManager::class.java)
    manager?.notify(NOTIFICATION_INCOMING_ID, callNotification)

    // Also start directly when in foreground or permitted
    runCatching { startActivity(callIntent) }
  }

  private fun cancelTimer() {
    countdownJob?.cancel()
    CallSessionCoordinator.resetToIdle()
    stopSelfSafe()
  }

  private fun stopSelfSafe() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }
    stopSelf()
  }

  override fun onDestroy() {
    countdownJob?.cancel()
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    const val ACTION_START_TIMER = "com.zerocall.app.action.START_TIMER"
    const val ACTION_CANCEL = "com.zerocall.app.action.CANCEL_TIMER"
    const val EXTRA_PRESET_ID = "extra_preset_id"
    const val EXTRA_DELAY_SECONDS = "extra_delay_seconds"
    const val EXTRA_STEALTH_MODE = "extra_stealth_mode"

    const val NOTIFICATION_COUNTDOWN_ID = 4101
    const val NOTIFICATION_INCOMING_ID = 4102

    fun start(context: Context, presetId: String, delaySeconds: Int, stealthMode: Boolean) {
      val intent =
        Intent(context, CallTimerService::class.java).apply {
          action = ACTION_START_TIMER
          putExtra(EXTRA_PRESET_ID, presetId)
          putExtra(EXTRA_DELAY_SECONDS, delaySeconds)
          putExtra(EXTRA_STEALTH_MODE, stealthMode)
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun cancel(context: Context) {
      val intent = Intent(context, CallTimerService::class.java).setAction(ACTION_CANCEL)
      context.startService(intent)
    }

    fun clearIncomingNotification(context: Context) {
      val manager = context.getSystemService(NotificationManager::class.java)
      manager?.cancel(NOTIFICATION_INCOMING_ID)
    }
  }
}
