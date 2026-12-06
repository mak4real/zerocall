package com.zerocall.app.call

import android.content.Context
import android.os.PowerManager

class ProximityLockManager(context: Context) {
  private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
  private var wakeLock: PowerManager.WakeLock? = null

  fun setEnabled(enabled: Boolean) {
    if (enabled) acquire() else release()
  }

  private fun acquire() {
    if (wakeLock?.isHeld == true) return
    if (!powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return
    runCatching {
      wakeLock =
        powerManager
          .newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "ZeroCall:ProximityLock")
          .apply {
            setReferenceCounted(false)
            acquire(60 * 60 * 1000L)
          }
    }
  }

  fun release() {
    runCatching {
      wakeLock?.let { if (it.isHeld) it.release() }
    }
    wakeLock = null
  }
}
