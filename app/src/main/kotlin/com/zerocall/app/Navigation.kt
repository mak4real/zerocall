package com.zerocall.app

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.zerocall.app.ui.editor.PresetEditorScreen
import com.zerocall.app.ui.home.HomeScreen
import com.zerocall.app.ui.settings.SettingsScreen

@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(HomeRoute)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<HomeRoute> {
          HomeScreen(
            onEditPreset = { presetId -> backStack.add(PresetEditorRoute(presetId)) },
            onOpenSettings = { backStack.add(SettingsRoute) }
          )
        }
        entry<PresetEditorRoute> { route ->
          PresetEditorScreen(
            presetId = route.presetId,
            onBack = { backStack.removeLastOrNull() }
          )
        }
        entry<SettingsRoute> {
          SettingsScreen(onBack = { backStack.removeLastOrNull() })
        }
      }
  )
}
