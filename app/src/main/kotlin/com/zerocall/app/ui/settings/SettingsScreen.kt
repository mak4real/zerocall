package com.zerocall.app.ui.settings

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zerocall.app.ZeroCallApp
import com.zerocall.app.model.AppCallTheme
import com.zerocall.app.model.AppSettings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
  val context = LocalContext.current
  val app = context.applicationContext as ZeroCallApp
  val scope = rememberCoroutineScope()
  val settings by app.settingsRepository.settings.collectAsState(initial = AppSettings())

  var notifTitle by remember(settings.discreetNotificationTitle) {
    mutableStateOf(settings.discreetNotificationTitle)
  }
  var notifBody by remember(settings.discreetNotificationBody) {
    mutableStateOf(settings.discreetNotificationBody)
  }

  val notificationsAllowed =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

  val fullScreenAllowed =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() ?: true
    } else true

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = { Text("Settings") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
          )
      )
    }
  ) { innerPadding ->
    LazyColumn(
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.fillMaxSize().padding(innerPadding)
    ) {
      // Theme Switcher
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
          ) {
            Text("Default Call Screen Theme", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              ThemeChoiceCard(
                title = "iOS Style",
                subtitle = "Blurred poster & classic 6-grid",
                selected = settings.globalTheme == AppCallTheme.IOS,
                onClick = { scope.launch { app.settingsRepository.setGlobalTheme(AppCallTheme.IOS) } },
                modifier = Modifier.weight(1f)
              )
              ThemeChoiceCard(
                title = "Android / Pixel",
                subtitle = "Material You & swipe to answer",
                selected = settings.globalTheme == AppCallTheme.ANDROID,
                onClick = {
                  scope.launch { app.settingsRepository.setGlobalTheme(AppCallTheme.ANDROID) }
                },
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }

      // Ringer Volume Behavior
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
          ) {
            Text("Audio & Ringing", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Follow System Ringer Volume", fontWeight = FontWeight.Medium)
                Text(
                  text =
                    if (settings.followSystemRingerVolume)
                      "Matches your phone's ringer volume & silent/vibrate mode."
                    else
                      "Rings via media audio even if phone ringer is muted.",
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontSize = 12.sp
                )
              }
              Switch(
                checked = settings.followSystemRingerVolume,
                onCheckedChange = {
                  scope.launch { app.settingsRepository.setFollowSystemRingerVolume(it) }
                }
              )
            }

            if (!settings.followSystemRingerVolume) {
              Column {
                Text(
                  text = "Custom Ring Volume: ${settings.customRingVolumePercent}%",
                  fontSize = 13.sp
                )
                Slider(
                  value = settings.customRingVolumePercent.toFloat(),
                  onValueChange = {
                    scope.launch { app.settingsRepository.setCustomRingVolumePercent(it.roundToInt()) }
                  },
                  valueRange = 10f..100f
                )
              }
            }

            Column {
              Text(
                text = "Stop ringing if unanswered: ${settings.autoStopRingingSeconds}s",
                fontSize = 13.sp
              )
              Slider(
                value = settings.autoStopRingingSeconds.toFloat(),
                onValueChange = {
                  scope.launch { app.settingsRepository.setAutoStopRingingSeconds(it.roundToInt()) }
                },
                valueRange = 15f..90f
              )
            }
          }
        }
      }

      // Discreet Notification
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
          ) {
            Text("Discreet Countdown Notification", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(
              text = "Shown quietly in the shade while a delayed call timer is running.",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 12.sp
            )
            OutlinedTextField(
              value = notifTitle,
              onValueChange = {
                notifTitle = it
                scope.launch { app.settingsRepository.setDiscreetNotification(it, notifBody) }
              },
              label = { Text("Notification Title") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
              value = notifBody,
              onValueChange = {
                notifBody = it
                scope.launch { app.settingsRepository.setDiscreetNotification(notifTitle, it) }
              },
              label = { Text("Notification Subtitle") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      }

      // Device Permissions & Lock Screen
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
          ) {
            Text("Lock-Screen & Device Setup", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(
              text =
                "Notifications: ${if (notificationsAllowed) "Granted" else "Needed"} • " +
                  "Full-Screen Calls: ${if (fullScreenAllowed) "Granted" else "Needed"}",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 13.sp
            )
            Text(
              text =
                "Tip for Xiaomi/Redmi & some Android phones: in App Info > Other permissions, enable 'Show on Lock screen' and 'Display pop-up windows while running in the background' so delayed calls wake your locked screen.",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = {
                  val intent =
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                      data = Uri.parse("package:${context.packageName}")
                    }
                  context.startActivity(intent)
                }
              ) {
                Text("Open App Info")
              }
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                OutlinedButton(
                  onClick = {
                    val intent =
                      Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                        data = Uri.parse("package:${context.packageName}")
                      }
                    context.startActivity(intent)
                  }
                ) {
                  Text("Full-Screen Intent")
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(24.dp)) }
    }
  }
}

@Composable
private fun ThemeChoiceCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    onClick = onClick,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
      ),
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
      ),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
      Spacer(modifier = Modifier.height(4.dp))
      Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
  }
}
