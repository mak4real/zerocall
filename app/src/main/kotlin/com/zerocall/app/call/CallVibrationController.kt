package com.zerocall.app.call

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.zerocall.app.model.VibrationStyle

class CallVibrationController(context: Context) {

  private val vibrator: Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      manager?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

  fun start(style: VibrationStyle, allowed: Boolean) {
    stop()
    if (!allowed || style == VibrationStyle.NONE) return
    val vib = vibrator ?: return
    if (!vib.hasVibrator()) return

    val timings =
      when (style) {
        VibrationStyle.STANDARD -> longArrayOf(0, 800, 900)
        VibrationStyle.HEARTBEAT -> longArrayOf(0, 180, 140, 260, 1000)
        VibrationStyle.RAPID -> longArrayOf(0, 350, 250, 350, 250, 350, 600)
        VibrationStyle.NONE -> return
      }

    val effect = VibrationEffect.createWaveform(timings, 0)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val attrs = VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_RINGTONE).build()
      vib.vibrate(effect, attrs)
    } else {
      @Suppress("DEPRECATION")
      vib.vibrate(effect)
    }
  }

  fun stop() {
    runCatching { vibrator?.cancel() }
  }
}
