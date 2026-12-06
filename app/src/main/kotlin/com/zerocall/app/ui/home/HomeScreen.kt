package com.zerocall.app.ui.home

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zerocall.app.ZeroCallApp
import com.zerocall.app.call.CallSessionCoordinator
import com.zerocall.app.call.CallSessionStatus
import com.zerocall.app.model.AppSettings
import com.zerocall.app.model.CallerPreset
import com.zerocall.app.service.CallTimerService
import com.zerocall.app.ui.call.CallerAvatar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  onEditPreset: (String?) -> Unit,
  onOpenSettings: () -> Unit
) {
  val context = LocalContext.current
  val app = context.applicationContext as ZeroCallApp
  val scope = rememberCoroutineScope()

  val presets by app.presetRepository.presets.collectAsState()
  val settings by app.settingsRepository.settings.collectAsState(initial = AppSettings())
  val sessionStatus by CallSessionCoordinator.status.collectAsState()

  val selectedPreset =
    presets.firstOrNull { it.id == settings.selectedPresetId } ?: presets.firstOrNull()

  var selectedDelay by remember(settings.defaultDelaySeconds) {
    mutableIntStateOf(settings.defaultDelaySeconds)
  }
  var stealthMode by remember(settings.stealthModeDefault) {
    mutableStateOf(settings.stealthModeDefault)
  }
  var showCustomDelayDialog by remember { mutableStateOf(false) }

  var hasNotificationPermission by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    )
  }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
    }

  val canFullScreen =
    remember(sessionStatus) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.canUseFullScreenIntent() ?: true
      } else {
        true
      }
    }

  LaunchedEffect(Unit) { app.presetRepository.loadIfNeeded() }

  // Stealth Blackout Screen during active countdown
  val countdown = sessionStatus as? CallSessionStatus.CountingDown
  if (countdown != null && countdown.stealthMode) {
    StealthCountdownOverlay(
      remainingSeconds = countdown.remainingSeconds,
      onCancel = { CallTimerService.cancel(context) },
      onReveal = {
        CallSessionCoordinator.update(countdown.copy(stealthMode = false))
      }
    )
    return
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "ZeroCall",
              fontWeight = FontWeight.Bold,
              fontSize = 22.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
              shape = RoundedCornerShape(50)
            ) {
              Text(
                text = settings.globalTheme.displayName,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
          }
        },
        actions = {
          IconButton(onClick = onOpenSettings) {
            Icon(imageVector = Icons.Filled.Settings, contentDescription = "Settings")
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
      // Permission reminders when needed
      if (!hasNotificationPermission || !canFullScreen) {
        item {
          PermissionAlertCard(
            needsNotifications = !hasNotificationPermission,
            needsFullScreenIntent = !canFullScreen,
            onRequestNotifications = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            onOpenFullScreenSettings = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val intent =
                  Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                    data = Uri.parse("package:${context.packageName}")
                  }
                context.startActivity(intent)
              }
            }
          )
        }
      }

      // Active Countdown Card
      if (countdown != null) {
        item {
          ActiveCountdownCard(
            countdown = countdown,
            callerName =
              presets.firstOrNull { it.id == countdown.presetId }?.name ?: "Caller",
            onRingNow = {
              CallTimerService.cancel(context)
              CallTimerService.start(
                context = context,
                presetId = countdown.presetId,
                delaySeconds = 0,
                stealthMode = false
              )
            },
            onCancel = { CallTimerService.cancel(context) },
            onEnterStealth = {
              CallSessionCoordinator.update(countdown.copy(stealthMode = true))
            }
          )
        }
      }

      // Selected Caller Hero Card
      if (selectedPreset != null) {
        item {
          SelectedCallerCard(
            preset = selectedPreset,
            resolvedThemeLabel = selectedPreset.resolveTheme(settings.globalTheme).displayName,
            onEdit = { onEditPreset(selectedPreset.id) }
          )
        }
      }

      // Delay Selector + Stealth + Trigger CTA
      item {
        TriggerControlCard(
          selectedDelay = selectedDelay,
          stealthMode = stealthMode,
          isCountingDown = countdown != null,
          followRingerVolume = settings.followSystemRingerVolume,
          onSelectDelay = { seconds ->
            selectedDelay = seconds
            scope.launch { app.settingsRepository.setDefaultDelaySeconds(seconds) }
          },
          onOpenCustomDelay = { showCustomDelayDialog = true },
          onToggleStealth = { enabled -> stealthMode = enabled },
          onTrigger = {
            val target = selectedPreset ?: return@TriggerControlCard
            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            CallTimerService.start(
              context = context,
              presetId = target.id,
              delaySeconds = selectedDelay,
              stealthMode = stealthMode && selectedDelay > 0
            )
          }
        )
      }

      // Caller Presets Header
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        ) {
          Text(
            text = "Caller Presets",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
          )
          TextButton(onClick = { onEditPreset(null) }) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("New Caller")
          }
        }
      }

      // Caller Preset Items
      items(presets, key = { it.id }) { preset ->
        val isSelected = preset.id == selectedPreset?.id
        CallerPresetRow(
          preset = preset,
          selected = isSelected,
          onSelect = {
            scope.launch { app.settingsRepository.setSelectedPresetId(preset.id) }
          },
          onEdit = { onEditPreset(preset.id) },
          onQuickRing = {
            scope.launch { app.settingsRepository.setSelectedPresetId(preset.id) }
            CallTimerService.start(
              context = context,
              presetId = preset.id,
              delaySeconds = 0,
              stealthMode = false
            )
          }
        )
      }

      item { Spacer(modifier = Modifier.height(24.dp)) }
    }
  }

  if (showCustomDelayDialog) {
    CustomDelayDialog(
      initialSeconds = selectedDelay,
      onDismiss = { showCustomDelayDialog = false },
      onConfirm = { seconds ->
        selectedDelay = seconds
        scope.launch { app.settingsRepository.setDefaultDelaySeconds(seconds) }
        showCustomDelayDialog = false
      }
    )
  }
}

@Composable
private fun SelectedCallerCard(
  preset: CallerPreset,
  resolvedThemeLabel: String,
  onEdit: () -> Unit
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(16.dp)
    ) {
      CallerAvatar(preset = preset, size = 64.dp)
      Spacer(modifier = Modifier.width(16.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = preset.name,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = preset.subtitle.ifBlank { "Mobile" },
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.MusicNote,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = preset.ringtoneName,
              color = MaterialTheme.colorScheme.primary,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          if (!preset.voiceClipPath.isNullOrBlank()) {
            Icon(
              imageVector = Icons.Filled.GraphicEq,
              contentDescription = "Voice clip attached",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(14.dp)
            )
          }
        }
        Text(
          text = resolvedThemeLabel,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 11.sp
        )
      }
      IconButton(onClick = onEdit) {
        Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit caller")
      }
    }
  }
}

@Composable
private fun TriggerControlCard(
  selectedDelay: Int,
  stealthMode: Boolean,
  isCountingDown: Boolean,
  followRingerVolume: Boolean,
  onSelectDelay: (Int) -> Unit,
  onOpenCustomDelay: () -> Unit,
  onToggleStealth: (Boolean) -> Unit,
  onTrigger: () -> Unit
) {
  val presetDelays = listOf(0 to "Now", 5 to "5s", 15 to "15s", 30 to "30s", 60 to "1m")

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.Timer,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Ring Delay",
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presetDelays) { (sec, label) ->
          FilterChip(
            selected = selectedDelay == sec,
            onClick = { onSelectDelay(sec) },
            label = { Text(label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
              )
          )
        }
        item {
          val isCustom = presetDelays.none { it.first == selectedDelay }
          FilterChip(
            selected = isCustom,
            onClick = onOpenCustomDelay,
            label = { Text(if (isCustom) "${selectedDelay}s" else "Custom") },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
              )
          )
        }
      }

      AnimatedVisibility(visible = selectedDelay > 0) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Filled.VisibilityOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(text = "Stealth dim screen", fontSize = 14.sp, fontWeight = FontWeight.Medium)
              Text(
                text = "Blacks out app during countdown",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          Switch(checked = stealthMode, onCheckedChange = onToggleStealth)
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Button(
        onClick = onTrigger,
        enabled = !isCountingDown,
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = Color(0xFF7C3AED),
            contentColor = Color.White
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp)
      ) {
        Icon(imageVector = Icons.Filled.Call, contentDescription = null)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text =
            when {
              isCountingDown -> "Countdown Running..."
              selectedDelay == 0 -> "Ring Now"
              else -> "Start ${selectedDelay}s Escape Timer"
            },
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold
        )
      }

      if (followRingerVolume) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Following your system ringer volume & mode",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 12.sp
        )
      }
    }
  }
}

@Composable
private fun ActiveCountdownCard(
  countdown: CallSessionStatus.CountingDown,
  callerName: String,
  onRingNow: () -> Unit,
  onCancel: () -> Unit,
  onEnterStealth: () -> Unit
) {
  val progress =
    if (countdown.totalSeconds > 0) {
      countdown.remainingSeconds.toFloat() / countdown.totalSeconds.toFloat()
    } else 0f

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(16.dp)
    ) {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp)) {
        CircularProgressIndicator(
          progress = { progress },
          color = MaterialTheme.colorScheme.primary,
          strokeWidth = 4.dp,
          modifier = Modifier.fillMaxSize()
        )
        Text(
          text = "${countdown.remainingSeconds}s",
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = "$callerName calling soon", fontWeight = FontWeight.SemiBold)
        Text(
          text = "You can lock or pocket your phone",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 12.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
          OutlinedButton(onClick = onRingNow, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            Text("Ring Now", fontSize = 12.sp)
          }
          IconButton(onClick = onEnterStealth, modifier = Modifier.size(36.dp)) {
            Icon(imageVector = Icons.Filled.VisibilityOff, contentDescription = "Stealth dim", modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
            Icon(imageVector = Icons.Filled.Close, contentDescription = "Cancel", tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
  }
}

@Composable
private fun StealthCountdownOverlay(
  remainingSeconds: Int,
  onCancel: () -> Unit,
  onReveal: () -> Unit
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black)
        .systemBarsPadding()
        .clickable(onClick = onReveal)
        .padding(24.dp)
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.align(Alignment.Center)
    ) {
      Text(
        text = "${remainingSeconds}s",
        color = Color.White.copy(alpha = 0.14f),
        fontSize = 18.sp
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Tap screen to show controls",
        color = Color.White.copy(alpha = 0.1f),
        fontSize = 12.sp
      )
    }

    TextButton(
      onClick = onCancel,
      modifier = Modifier.align(Alignment.BottomCenter)
    ) {
      Text("Cancel", color = Color.White.copy(alpha = 0.22f))
    }
  }
}

@Composable
private fun CallerPresetRow(
  preset: CallerPreset,
  selected: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onQuickRing: () -> Unit
) {
  Card(
    onClick = onSelect,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
          else MaterialTheme.colorScheme.surface
      ),
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
      ),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
      CallerAvatar(preset = preset, size = 48.dp)
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = preset.name,
          fontWeight = FontWeight.SemiBold,
          fontSize = 16.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${preset.subtitle} • ${preset.ringtoneName}",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      IconButton(onClick = onEdit) {
        Icon(
          imageVector = Icons.Filled.Edit,
          contentDescription = "Edit ${preset.name}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(38.dp)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(listOf(Color(0xFF22C55E), Color(0xFF16A34A)))
            )
            .clickable(onClick = onQuickRing)
      ) {
        Icon(
          imageVector = Icons.Filled.Call,
          contentDescription = "Ring ${preset.name} now",
          tint = Color.White,
          modifier = Modifier.size(18.dp)
        )
      }
    }
  }
}

@Composable
private fun PermissionAlertCard(
  needsNotifications: Boolean,
  needsFullScreenIntent: Boolean,
  onRequestNotifications: () -> Unit,
  onOpenFullScreenSettings: () -> Unit
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = Color(0xFF2A1D3D)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Enable Lock-Screen Call Alerts", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
      }
      if (needsNotifications) {
        Text(
          text = "Allow notifications so delayed timers can wake your screen.",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 12.sp
        )
        OutlinedButton(onClick = onRequestNotifications) { Text("Allow Notifications") }
      }
      if (needsFullScreenIntent) {
        Text(
          text = "Allow Full-Screen Intent so calls appear over your lock screen.",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 12.sp
        )
        OutlinedButton(onClick = onOpenFullScreenSettings) { Text("Allow Full-Screen Calls") }
      }
    }
  }
}

@Composable
private fun CustomDelayDialog(
  initialSeconds: Int,
  onDismiss: () -> Unit,
  onConfirm: (Int) -> Unit
) {
  var text by remember { mutableStateOf(initialSeconds.coerceAtLeast(1).toString()) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Custom Delay (seconds)") },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { input -> text = input.filter { it.isDigit() }.take(3) },
        label = { Text("Seconds (1–600)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
      )
    },
    confirmButton = {
      TextButton(
        onClick = {
          val parsed = text.toIntOrNull()?.coerceIn(1, 600) ?: 10
          onConfirm(parsed)
        }
      ) {
        Text("Set")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
