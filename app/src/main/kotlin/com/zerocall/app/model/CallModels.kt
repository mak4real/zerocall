package com.zerocall.app.model

import kotlinx.serialization.Serializable
import java.util.UUID

enum class AppCallTheme(val displayName: String) {
  IOS("iOS Call Screen"),
  ANDROID("Android / Pixel")
}

enum class PresetThemeOverride(val displayName: String) {
  FOLLOW_GLOBAL("Follow Global Setting"),
  IOS("iOS Style"),
  ANDROID("Android Style")
}

enum class VibrationStyle(val displayName: String) {
  STANDARD("Standard Ring"),
  HEARTBEAT("Heartbeat"),
  RAPID("Urgent Rapid"),
  NONE("No Vibration")
}

@Serializable
data class CallerPreset(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val subtitle: String = "Mobile",
  val photoPath: String? = null,
  val avatarColorHex: Long = 0xFF7C3AED,
  val ringtoneUri: String? = null,
  val ringtoneName: String = "System Default",
  val voiceClipPath: String? = null,
  val voiceClipName: String? = null,
  val loopVoiceClip: Boolean = false,
  val vibrationStyle: VibrationStyle = VibrationStyle.STANDARD,
  val themeOverride: PresetThemeOverride = PresetThemeOverride.FOLLOW_GLOBAL
) {
  fun resolveTheme(globalTheme: AppCallTheme): AppCallTheme =
    when (themeOverride) {
      PresetThemeOverride.FOLLOW_GLOBAL -> globalTheme
      PresetThemeOverride.IOS -> AppCallTheme.IOS
      PresetThemeOverride.ANDROID -> AppCallTheme.ANDROID
    }
}

@Serializable
data class AppSettings(
  val globalTheme: AppCallTheme = AppCallTheme.IOS,
  val defaultDelaySeconds: Int = 5,
  val followSystemRingerVolume: Boolean = true,
  val customRingVolumePercent: Int = 80,
  val autoStopRingingSeconds: Int = 45,
  val discreetNotificationTitle: String = "Background sync",
  val discreetNotificationBody: String = "Scheduled task active",
  val stealthModeDefault: Boolean = false,
  val selectedPresetId: String = "preset_mom"
)
