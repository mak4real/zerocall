package com.zerocall.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute : NavKey

@Serializable data class PresetEditorRoute(val presetId: String? = null) : NavKey

@Serializable data object SettingsRoute : NavKey
