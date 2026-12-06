package com.zerocall.app.call

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface CallSessionStatus {
  data object Idle : CallSessionStatus

  data class CountingDown(
    val presetId: String,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val stealthMode: Boolean
  ) : CallSessionStatus

  data class Ringing(val presetId: String) : CallSessionStatus

  data class Active(val presetId: String) : CallSessionStatus

  data class Ended(val presetId: String) : CallSessionStatus
}

object CallSessionCoordinator {
  private val _status = MutableStateFlow<CallSessionStatus>(CallSessionStatus.Idle)
  val status: StateFlow<CallSessionStatus> = _status.asStateFlow()

  fun update(newStatus: CallSessionStatus) {
    _status.value = newStatus
  }

  fun resetToIdle() {
    _status.value = CallSessionStatus.Idle
  }
}
