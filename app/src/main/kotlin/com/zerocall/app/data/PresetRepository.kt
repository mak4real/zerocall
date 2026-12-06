package com.zerocall.app.data

import android.content.Context
import com.zerocall.app.model.CallerPreset
import com.zerocall.app.model.PresetThemeOverride
import com.zerocall.app.model.VibrationStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class PresetRepository(
  private val context: Context,
  private val mediaStorage: MediaStorageManager
) {
  private val json = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
    encodeDefaults = true
  }
  private val mutex = Mutex()
  private val storageFile: File
    get() = File(context.filesDir, "caller_presets.json")

  private val _presets = MutableStateFlow<List<CallerPreset>>(emptyList())
  val presets: StateFlow<List<CallerPreset>> = _presets.asStateFlow()

  suspend fun loadIfNeeded() {
    if (_presets.value.isNotEmpty()) return
    mutex.withLock {
      if (_presets.value.isNotEmpty()) return@withLock
      val loaded = readFromDisk()
      if (loaded.isEmpty()) {
        val defaults = defaultPresets()
        writeToDisk(defaults)
        _presets.value = defaults
      } else {
        _presets.value = loaded
      }
    }
  }

  fun getPresetById(id: String?): CallerPreset? =
    _presets.value.firstOrNull { it.id == id } ?: _presets.value.firstOrNull()

  suspend fun savePreset(preset: CallerPreset) {
    mutex.withLock {
      val current = _presets.value.toMutableList()
      val existingIndex = current.indexOfFirst { it.id == preset.id }
      if (existingIndex >= 0) {
        val old = current[existingIndex]
        if (old.photoPath != preset.photoPath) mediaStorage.deleteMediaFile(old.photoPath)
        if (old.ringtoneUri != preset.ringtoneUri && old.ringtoneUri?.startsWith("file://") == true) {
          mediaStorage.deleteMediaFile(old.ringtoneUri)
        }
        if (old.voiceClipPath != preset.voiceClipPath) mediaStorage.deleteMediaFile(old.voiceClipPath)
        current[existingIndex] = preset
      } else {
        current.add(0, preset)
      }
      writeToDisk(current)
      _presets.value = current
    }
  }

  suspend fun deletePreset(id: String) {
    mutex.withLock {
      val current = _presets.value.toMutableList()
      val target = current.firstOrNull { it.id == id } ?: return@withLock
      if (current.size <= 1) return@withLock
      mediaStorage.deleteMediaFile(target.photoPath)
      if (target.ringtoneUri?.startsWith("file://") == true) {
        mediaStorage.deleteMediaFile(target.ringtoneUri)
      }
      mediaStorage.deleteMediaFile(target.voiceClipPath)
      current.removeAll { it.id == id }
      writeToDisk(current)
      _presets.value = current
    }
  }

  private suspend fun readFromDisk(): List<CallerPreset> =
    withContext(Dispatchers.IO) {
      val file = storageFile
      if (!file.exists()) return@withContext emptyList()
      runCatching { json.decodeFromString<List<CallerPreset>>(file.readText()) }.getOrDefault(emptyList())
    }

  private suspend fun writeToDisk(list: List<CallerPreset>) =
    withContext(Dispatchers.IO) {
      val tmp = File(context.filesDir, "caller_presets.json.tmp")
      tmp.writeText(json.encodeToString(list))
      tmp.renameTo(storageFile)
    }

  companion object {
    fun defaultPresets(): List<CallerPreset> =
      listOf(
        CallerPreset(
          id = "preset_mom",
          name = "Mom",
          subtitle = "Mobile",
          avatarColorHex = 0xFF7C3AED,
          ringtoneName = "System Default",
          vibrationStyle = VibrationStyle.STANDARD,
          themeOverride = PresetThemeOverride.FOLLOW_GLOBAL
        ),
        CallerPreset(
          id = "preset_work",
          name = "Alex (Work)",
          subtitle = "Work",
          avatarColorHex = 0xFF2563EB,
          ringtoneName = "System Default",
          vibrationStyle = VibrationStyle.STANDARD,
          themeOverride = PresetThemeOverride.FOLLOW_GLOBAL
        ),
        CallerPreset(
          id = "preset_roommate",
          name = "Sam",
          subtitle = "iPhone",
          avatarColorHex = 0xFF059669,
          ringtoneName = "System Default",
          vibrationStyle = VibrationStyle.HEARTBEAT,
          themeOverride = PresetThemeOverride.FOLLOW_GLOBAL
        ),
        CallerPreset(
          id = "preset_delivery",
          name = "Courier Delivery",
          subtitle = "+1 (555) 014-8920",
          avatarColorHex = 0xFFD97706,
          ringtoneName = "System Default",
          vibrationStyle = VibrationStyle.RAPID,
          themeOverride = PresetThemeOverride.FOLLOW_GLOBAL
        )
      )
  }
}
