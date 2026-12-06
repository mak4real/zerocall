package com.zerocall.app.call

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zerocall.app.ZeroCallApp
import com.zerocall.app.model.AppCallTheme
import com.zerocall.app.model.AppSettings
import com.zerocall.app.model.CallerPreset
import com.zerocall.app.service.CallTimerService
import com.zerocall.app.ui.call.ActiveCallPhase
import com.zerocall.app.ui.call.CallScreenHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CallActivity : ComponentActivity() {

  private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private lateinit var audioController: CallAudioController
  private lateinit var vibrationController: CallVibrationController
  private lateinit var proximityLockManager: ProximityLockManager

  private var presetState by mutableStateOf<CallerPreset?>(null)
  private var resolvedTheme by mutableStateOf(AppCallTheme.IOS)
  private var phase by mutableStateOf(ActiveCallPhase.RINGING)
  private var elapsedSeconds by mutableIntStateOf(0)
  private var isMuted by mutableStateOf(false)
  private var isSpeakerOn by mutableStateOf(false)
  private var isOnHold by mutableStateOf(false)
  private var showKeypad by mutableStateOf(false)
  private var dialedDigits by mutableStateOf("")
  private var autoStopSeconds = 45

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    configureLockScreenFlags()
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    )

    CallTimerService.clearIncomingNotification(this)

    audioController = CallAudioController(this)
    vibrationController = CallVibrationController(this)
    proximityLockManager = ProximityLockManager(this)

    val presetId = intent.getStringExtra(EXTRA_PRESET_ID)

    activityScope.launch {
      val app = application as ZeroCallApp
      app.presetRepository.loadIfNeeded()
      val settings: AppSettings = app.settingsRepository.settings.first()
      val preset = app.presetRepository.getPresetById(presetId) ?: return@launch

      presetState = preset
      resolvedTheme = preset.resolveTheme(settings.globalTheme)
      autoStopSeconds = settings.autoStopRingingSeconds

      CallSessionCoordinator.update(CallSessionStatus.Ringing(preset.id))

      audioController.startRingtone(
        ringtoneUriString = preset.ringtoneUri,
        followSystemRinger = settings.followSystemRingerVolume,
        customVolumePercent = settings.customRingVolumePercent
      )
      vibrationController.start(
        style = preset.vibrationStyle,
        allowed = audioController.shouldVibrate(settings.followSystemRingerVolume)
      )
    }

    setContent {
      val preset = presetState
      if (preset != null) {
        LaunchedEffect(phase) {
          when (phase) {
            ActiveCallPhase.RINGING -> {
              delay(autoStopSeconds * 1000L)
              if (phase == ActiveCallPhase.RINGING) {
                endAndFinish(preset.id)
              }
            }
            ActiveCallPhase.ACTIVE -> {
              while (phase == ActiveCallPhase.ACTIVE) {
                delay(1000L)
                elapsedSeconds += 1
              }
            }
            ActiveCallPhase.ENDED -> {
              delay(1100L)
              finishAndReset()
            }
          }
        }

        CallScreenHost(
          preset = preset,
          theme = resolvedTheme,
          phase = phase,
          elapsedSeconds = elapsedSeconds,
          isMuted = isMuted,
          isSpeakerOn = isSpeakerOn,
          isOnHold = isOnHold,
          showKeypad = showKeypad,
          dialedDigits = dialedDigits,
          onAnswer = { answerCall(preset) },
          onDecline = { endAndFinish(preset.id) },
          onEndCall = { endAndFinish(preset.id) },
          onToggleMute = { isMuted = !isMuted },
          onToggleSpeaker = {
            isSpeakerOn = !isSpeakerOn
            audioController.setSpeakerphone(isSpeakerOn)
            proximityLockManager.setEnabled(phase == ActiveCallPhase.ACTIVE && !isSpeakerOn)
          },
          onToggleHold = { isOnHold = !isOnHold },
          onToggleKeypad = { showKeypad = !showKeypad },
          onDtmfDigit = { digit ->
            dialedDigits += digit
            audioController.playDtmfDigit(digit)
          }
        )
      }
    }
  }

  private fun configureLockScreenFlags() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
          WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
      )
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  private fun answerCall(preset: CallerPreset) {
    if (phase != ActiveCallPhase.RINGING) return
    audioController.stopRingtone()
    vibrationController.stop()
    CallTimerService.clearIncomingNotification(this)

    // Keep screen on lock screen or request dismiss if user prefers
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val km = getSystemService(KeyguardManager::class.java)
      if (km?.isKeyguardLocked == true) {
        // Keep active call visible over lock screen without forcing PIN entry
        setShowWhenLocked(true)
      }
    }

    phase = ActiveCallPhase.ACTIVE
    elapsedSeconds = 0
    CallSessionCoordinator.update(CallSessionStatus.Active(preset.id))
    audioController.startActiveVoiceClip(
      voiceClipPath = preset.voiceClipPath,
      loop = preset.loopVoiceClip,
      speakerOn = isSpeakerOn
    )
    proximityLockManager.setEnabled(!isSpeakerOn)
  }

  private fun endAndFinish(presetId: String) {
    if (phase == ActiveCallPhase.ENDED) return
    audioController.stopRingtone()
    audioController.stopActiveVoiceClip()
    vibrationController.stop()
    proximityLockManager.release()
    CallTimerService.clearIncomingNotification(this)
    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    phase = ActiveCallPhase.ENDED
    CallSessionCoordinator.update(CallSessionStatus.Ended(presetId))
  }

  private fun finishAndReset() {
    CallSessionCoordinator.resetToIdle()
    finish()
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    // Pressing Volume Down/Up while ringing silences ringtone & vibration like a real phone
    if (
      phase == ActiveCallPhase.RINGING &&
        (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP)
    ) {
      audioController.stopRingtone()
      vibrationController.stop()
      return true
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onDestroy() {
    audioController.releaseAll()
    vibrationController.stop()
    proximityLockManager.release()
    CallTimerService.clearIncomingNotification(this)
    if (isFinishing) {
      CallSessionCoordinator.resetToIdle()
    }
    activityScope.cancel()
    super.onDestroy()
  }

  companion object {
    const val EXTRA_PRESET_ID = "extra_preset_id"
  }
}
