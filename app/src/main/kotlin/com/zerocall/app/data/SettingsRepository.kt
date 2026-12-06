package com.zerocall.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zerocall.app.model.AppCallTheme
import com.zerocall.app.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "zerocall_settings")

class SettingsRepository(private val context: Context) {

  private object Keys {
    val GLOBAL_THEME = stringPreferencesKey("global_theme")
    val DEFAULT_DELAY = intPreferencesKey("default_delay_seconds")
    val FOLLOW_RINGER = booleanPreferencesKey("follow_system_ringer_volume")
    val CUSTOM_VOLUME = intPreferencesKey("custom_ring_volume_percent")
    val AUTO_STOP = intPreferencesKey("auto_stop_ringing_seconds")
    val DISCREET_TITLE = stringPreferencesKey("discreet_notification_title")
    val DISCREET_BODY = stringPreferencesKey("discreet_notification_body")
    val STEALTH_DEFAULT = booleanPreferencesKey("stealth_mode_default")
    val SELECTED_PRESET = stringPreferencesKey("selected_preset_id")
  }

  val settings: Flow<AppSettings> =
    context.settingsDataStore.data.map { prefs ->
      val themeName = prefs[Keys.GLOBAL_THEME] ?: AppCallTheme.IOS.name
      val theme = runCatching { AppCallTheme.valueOf(themeName) }.getOrDefault(AppCallTheme.IOS)
      AppSettings(
        globalTheme = theme,
        defaultDelaySeconds = prefs[Keys.DEFAULT_DELAY] ?: 5,
        followSystemRingerVolume = prefs[Keys.FOLLOW_RINGER] ?: true,
        customRingVolumePercent = prefs[Keys.CUSTOM_VOLUME] ?: 80,
        autoStopRingingSeconds = prefs[Keys.AUTO_STOP] ?: 45,
        discreetNotificationTitle = prefs[Keys.DISCREET_TITLE] ?: "Background sync",
        discreetNotificationBody = prefs[Keys.DISCREET_BODY] ?: "Scheduled task active",
        stealthModeDefault = prefs[Keys.STEALTH_DEFAULT] ?: false,
        selectedPresetId = prefs[Keys.SELECTED_PRESET] ?: "preset_mom"
      )
    }

  suspend fun setGlobalTheme(theme: AppCallTheme) {
    context.settingsDataStore.edit { it[Keys.GLOBAL_THEME] = theme.name }
  }

  suspend fun setDefaultDelaySeconds(seconds: Int) {
    context.settingsDataStore.edit { it[Keys.DEFAULT_DELAY] = seconds.coerceAtLeast(0) }
  }

  suspend fun setFollowSystemRingerVolume(follow: Boolean) {
    context.settingsDataStore.edit { it[Keys.FOLLOW_RINGER] = follow }
  }

  suspend fun setCustomRingVolumePercent(percent: Int) {
    context.settingsDataStore.edit { it[Keys.CUSTOM_VOLUME] = percent.coerceIn(10, 100) }
  }

  suspend fun setAutoStopRingingSeconds(seconds: Int) {
    context.settingsDataStore.edit { it[Keys.AUTO_STOP] = seconds.coerceIn(15, 120) }
  }

  suspend fun setDiscreetNotification(title: String, body: String) {
    context.settingsDataStore.edit {
      it[Keys.DISCREET_TITLE] = title.ifBlank { "Background sync" }
      it[Keys.DISCREET_BODY] = body.ifBlank { "Scheduled task active" }
    }
  }

  suspend fun setStealthModeDefault(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.STEALTH_DEFAULT] = enabled }
  }

  suspend fun setSelectedPresetId(id: String) {
    context.settingsDataStore.edit { it[Keys.SELECTED_PRESET] = id }
  }
}
