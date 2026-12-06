package com.zerocall.app.ui.editor

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.zerocall.app.ZeroCallApp
import com.zerocall.app.call.CallAudioController
import com.zerocall.app.model.CallerPreset
import com.zerocall.app.model.PresetThemeOverride
import com.zerocall.app.model.VibrationStyle
import com.zerocall.app.ui.call.CallerAvatar
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PresetEditorScreen(
  presetId: String?,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val app = context.applicationContext as ZeroCallApp
  val scope = rememberCoroutineScope()
  val presets by app.presetRepository.presets.collectAsState()
  val existing = remember(presetId, presets) { presetId?.let { id -> presets.firstOrNull { it.id == id } } }

  val audioController = remember { CallAudioController(context) }
  DisposableEffect(Unit) {
    onDispose { audioController.releaseAll() }
  }

  var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
  var subtitle by remember(existing?.id) { mutableStateOf(existing?.subtitle ?: "Mobile") }
  var photoPath by remember(existing?.id) { mutableStateOf(existing?.photoPath) }
  var avatarColorHex by remember(existing?.id) {
    mutableLongStateOf(existing?.avatarColorHex ?: 0xFF7C3AED)
  }
  var ringtoneUri by remember(existing?.id) { mutableStateOf(existing?.ringtoneUri) }
  var ringtoneName by remember(existing?.id) {
    mutableStateOf(existing?.ringtoneName ?: "System Default")
  }
  var voiceClipPath by remember(existing?.id) { mutableStateOf(existing?.voiceClipPath) }
  var voiceClipName by remember(existing?.id) { mutableStateOf(existing?.voiceClipName) }
  var loopVoiceClip by remember(existing?.id) { mutableStateOf(existing?.loopVoiceClip ?: false) }
  var vibrationStyle by remember(existing?.id) {
    mutableStateOf(existing?.vibrationStyle ?: VibrationStyle.STANDARD)
  }
  var themeOverride by remember(existing?.id) {
    mutableStateOf(existing?.themeOverride ?: PresetThemeOverride.FOLLOW_GLOBAL)
  }

  var isPreviewingRingtone by remember { mutableStateOf(false) }
  var isPreviewingVoice by remember { mutableStateOf(false) }
  var isRecordingVoice by remember { mutableStateOf(false) }
  var pendingRecordingFile by remember { mutableStateOf<File?>(null) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  val avatarPalette =
    listOf(0xFF7C3AED, 0xFF2563EB, 0xFF059669, 0xFFD97706, 0xFFE11D48, 0xFF0EA5E9)

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val copied = app.mediaStorageManager.importPhoto(uri)
          if (copied != null) photoPath = copied
        }
      }
    }

  val systemRingtoneLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val uri =
          result.data?.let {
            IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
          }
        if (uri != null) {
          ringtoneUri = uri.toString()
          val title =
            runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()
          ringtoneName = title?.takeIf { it.isNotBlank() } ?: "System Ringtone"
        }
      }
    }

  val audioRingtoneLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val imported = app.mediaStorageManager.importAudio(uri, "ringtones")
          if (imported != null) {
            ringtoneUri = imported.first
            ringtoneName = imported.second
          }
        }
      }
    }

  val voiceClipLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val imported = app.mediaStorageManager.importAudio(uri, "voices")
          if (imported != null) {
            voiceClipPath = imported.first
            voiceClipName = imported.second
          }
        }
      }
    }

  fun startOrStopRecording() {
    if (isRecordingVoice) {
      audioController.stopVoiceRecording()
      isRecordingVoice = false
      pendingRecordingFile?.let { file ->
        if (file.exists() && file.length() > 0) {
          voiceClipPath = file.absolutePath
          voiceClipName = "Recorded Voice Clip"
        }
      }
      pendingRecordingFile = null
    } else {
      val file = app.mediaStorageManager.createVoiceRecordingFile()
      if (audioController.startVoiceRecording(file)) {
        pendingRecordingFile = file
        isRecordingVoice = true
      }
    }
  }

  val recordPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) startOrStopRecording()
    }

  val previewPreset =
    CallerPreset(
      id = existing?.id ?: "preview",
      name = name.ifBlank { "Caller" },
      subtitle = subtitle,
      photoPath = photoPath,
      avatarColorHex = avatarColorHex,
      ringtoneUri = ringtoneUri,
      ringtoneName = ringtoneName,
      voiceClipPath = voiceClipPath,
      voiceClipName = voiceClipName,
      loopVoiceClip = loopVoiceClip,
      vibrationStyle = vibrationStyle,
      themeOverride = themeOverride
    )

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = { Text(if (existing == null) "New Caller" else "Edit Caller") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (existing != null && presets.size > 1) {
            IconButton(onClick = { showDeleteConfirm = true }) {
              Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Delete caller",
                tint = MaterialTheme.colorScheme.error
              )
            }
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
      // Photo & Avatar Picker
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(20.dp)
          ) {
            CallerAvatar(preset = previewPreset, size = 100.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
              ) {
                Icon(
                  imageVector = Icons.Filled.PhotoCamera,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (photoPath == null) "Set Photo" else "Change Photo")
              }
              if (photoPath != null) {
                TextButton(onClick = { photoPath = null }) {
                  Text("Remove", color = MaterialTheme.colorScheme.error)
                }
              }
            }
            if (photoPath == null) {
              Spacer(modifier = Modifier.height(12.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                avatarPalette.forEach { hex ->
                  val selected = hex == avatarColorHex
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                      Modifier.size(30.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                          width = if (selected) 2.5.dp else 0.dp,
                          color = if (selected) Color.White else Color.Transparent,
                          shape = CircleShape
                        )
                        .clickable { avatarColorHex = hex }
                  ) {
                    if (selected) {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Caller Name & Subtitle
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
            Text("Caller Identity", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text("Caller Name") },
              placeholder = { Text("e.g., Mom, Alex (Work), Sarah") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
              value = subtitle,
              onValueChange = { subtitle = it },
              label = { Text("Label or Phone Number") },
              placeholder = { Text("e.g., Mobile, iPhone, +1 (555) 014-8920") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("Mobile", "iPhone", "Work", "Home", "WhatsApp Audio").forEach { quick ->
                FilterChip(
                  selected = subtitle == quick,
                  onClick = { subtitle = quick },
                  label = { Text(quick, fontSize = 12.sp) }
                )
              }
            }
          }
        }
      }

      // Ringtone Picker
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
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  imageVector = Icons.Filled.MusicNote,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text("Ringtone", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                  Text(
                    text = ringtoneName,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                  )
                }
              }
              IconButton(
                onClick = {
                  if (isPreviewingRingtone) {
                    audioController.stopPreview()
                    isPreviewingRingtone = false
                  } else {
                    isPreviewingVoice = false
                    isPreviewingRingtone = true
                    audioController.startPreview(ringtoneUri) { isPreviewingRingtone = false }
                  }
                }
              ) {
                Icon(
                  imageVector =
                    if (isPreviewingRingtone) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                  contentDescription = "Preview ringtone",
                  tint = MaterialTheme.colorScheme.primary
                )
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = {
                  val pickerIntent =
                    Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                      putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                      putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                      putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                      putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Ringtone")
                      val current =
                        ringtoneUri?.takeIf { it.startsWith("content://") }?.let { Uri.parse(it) }
                          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                      putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current)
                    }
                  systemRingtoneLauncher.launch(pickerIntent)
                }
              ) {
                Text("System Ringtones")
              }
              OutlinedButton(onClick = { audioRingtoneLauncher.launch(arrayOf("audio/*")) }) {
                Icon(
                  imageVector = Icons.Filled.AudioFile,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Custom Audio")
              }
              if (ringtoneUri != null) {
                TextButton(
                  onClick = {
                    ringtoneUri = null
                    ringtoneName = "System Default"
                  }
                ) {
                  Text("Reset Default")
                }
              }
            }
          }
        }
      }

      // Active Call Voice Audio (Optional)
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
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  imageVector = Icons.Filled.GraphicEq,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text("In-Call Voice Audio (Optional)", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                  Text(
                    text = voiceClipName ?: "None — silent active call",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                  )
                }
              }
              if (!voiceClipPath.isNullOrBlank()) {
                IconButton(
                  onClick = {
                    if (isPreviewingVoice) {
                      audioController.stopPreview()
                      isPreviewingVoice = false
                    } else {
                      isPreviewingRingtone = false
                      isPreviewingVoice = true
                      audioController.startPreview(voiceClipPath) { isPreviewingVoice = false }
                    }
                  }
                ) {
                  Icon(
                    imageVector =
                      if (isPreviewingVoice) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = "Preview voice clip"
                  )
                }
              }
            }

            Text(
              text = "Plays softly through the earpiece when you answer (or loudspeaker when Speaker is tapped).",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 12.sp
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = {
                  val granted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                      PackageManager.PERMISSION_GRANTED
                  if (granted) startOrStopRecording()
                  else recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                border =
                  if (isRecordingVoice) BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                  else null
              ) {
                Icon(
                  imageVector = if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                  contentDescription = null,
                  tint =
                    if (isRecordingVoice) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isRecordingVoice) "Stop Recording" else "Record Clip")
              }

              OutlinedButton(onClick = { voiceClipLauncher.launch(arrayOf("audio/*")) }) {
                Text("Pick Audio File")
              }

              if (!voiceClipPath.isNullOrBlank()) {
                TextButton(
                  onClick = {
                    voiceClipPath = null
                    voiceClipName = null
                  }
                ) {
                  Text("Clear", color = MaterialTheme.colorScheme.error)
                }
              }
            }

            if (!voiceClipPath.isNullOrBlank()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
              ) {
                Text("Loop voice audio during call", fontSize = 14.sp)
                Switch(checked = loopVoiceClip, onCheckedChange = { loopVoiceClip = it })
              }
            }
          }
        }
      }

      // Vibration & Theme Override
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
            Text("Vibration Pattern", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              VibrationStyle.entries.forEach { style ->
                FilterChip(
                  selected = vibrationStyle == style,
                  onClick = { vibrationStyle = style },
                  label = { Text(style.displayName) }
                )
              }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Call Screen Theme", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              PresetThemeOverride.entries.forEach { option ->
                FilterChip(
                  selected = themeOverride == option,
                  onClick = { themeOverride = option },
                  label = { Text(option.displayName) }
                )
              }
            }
          }
        }
      }

      // Save Button
      item {
        Button(
          onClick = {
            if (isRecordingVoice) startOrStopRecording()
            val cleanName = name.trim().ifEmpty { "Unknown Caller" }
            val saved =
              CallerPreset(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = cleanName,
                subtitle = subtitle.trim().ifEmpty { "Mobile" },
                photoPath = photoPath,
                avatarColorHex = avatarColorHex,
                ringtoneUri = ringtoneUri,
                ringtoneName = ringtoneName,
                voiceClipPath = voiceClipPath,
                voiceClipName = voiceClipName,
                loopVoiceClip = loopVoiceClip,
                vibrationStyle = vibrationStyle,
                themeOverride = themeOverride
              )
            scope.launch {
              app.presetRepository.savePreset(saved)
              app.settingsRepository.setSelectedPresetId(saved.id)
              onBack()
            }
          },
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color(0xFF7C3AED),
              contentColor = Color.White
            ),
          modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
          Text("Save Caller", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }

  if (showDeleteConfirm && existing != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete ${existing.name}?") },
      text = { Text("This removes the caller preset and its saved photo/audio copies.") },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteConfirm = false
            scope.launch {
              app.presetRepository.deletePreset(existing.id)
              onBack()
            }
          }
        ) {
          Text("Delete", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      }
    )
  }
}
