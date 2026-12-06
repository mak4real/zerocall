package com.zerocall.app

import com.zerocall.app.model.AppCallTheme
import com.zerocall.app.model.CallerPreset
import com.zerocall.app.model.PresetThemeOverride
import com.zerocall.app.ui.call.formatCallDuration
import org.junit.Assert.assertEquals
import org.junit.Test

class CallModelsTest {

  @Test
  fun resolveThemeFollowsGlobalWhenUnset() {
    val preset = CallerPreset(name = "Mom", themeOverride = PresetThemeOverride.FOLLOW_GLOBAL)
    assertEquals(AppCallTheme.IOS, preset.resolveTheme(AppCallTheme.IOS))
    assertEquals(AppCallTheme.ANDROID, preset.resolveTheme(AppCallTheme.ANDROID))
  }

  @Test
  fun resolveThemeRespectsExplicitOverride() {
    val iosPreset = CallerPreset(name = "Boss", themeOverride = PresetThemeOverride.IOS)
    val androidPreset = CallerPreset(name = "Sam", themeOverride = PresetThemeOverride.ANDROID)

    assertEquals(AppCallTheme.IOS, iosPreset.resolveTheme(AppCallTheme.ANDROID))
    assertEquals(AppCallTheme.ANDROID, androidPreset.resolveTheme(AppCallTheme.IOS))
  }

  @Test
  fun formatCallDurationFormatsMinutesAndSeconds() {
    assertEquals("00:00", formatCallDuration(0))
    assertEquals("00:09", formatCallDuration(9))
    assertEquals("01:05", formatCallDuration(65))
    assertEquals("12:34", formatCallDuration(754))
  }
}
