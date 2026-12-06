package com.zerocall.app.ui.call

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.zerocall.app.model.AppCallTheme
import com.zerocall.app.model.CallerPreset
import java.io.File
import kotlin.math.roundToInt

enum class ActiveCallPhase {
  RINGING,
  ACTIVE,
  ENDED
}

@Composable
fun CallScreenHost(
  preset: CallerPreset,
  theme: AppCallTheme,
  phase: ActiveCallPhase,
  elapsedSeconds: Int,
  isMuted: Boolean,
  isSpeakerOn: Boolean,
  isOnHold: Boolean,
  showKeypad: Boolean,
  dialedDigits: String,
  onAnswer: () -> Unit,
  onDecline: () -> Unit,
  onEndCall: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onToggleHold: () -> Unit,
  onToggleKeypad: () -> Unit,
  onDtmfDigit: (Char) -> Unit
) {
  when (theme) {
    AppCallTheme.IOS ->
      IosCallScreen(
        preset = preset,
        phase = phase,
        elapsedSeconds = elapsedSeconds,
        isMuted = isMuted,
        isSpeakerOn = isSpeakerOn,
        isOnHold = isOnHold,
        showKeypad = showKeypad,
        dialedDigits = dialedDigits,
        onAnswer = onAnswer,
        onDecline = onDecline,
        onEndCall = onEndCall,
        onToggleMute = onToggleMute,
        onToggleSpeaker = onToggleSpeaker,
        onToggleHold = onToggleHold,
        onToggleKeypad = onToggleKeypad,
        onDtmfDigit = onDtmfDigit
      )
    AppCallTheme.ANDROID ->
      AndroidCallScreen(
        preset = preset,
        phase = phase,
        elapsedSeconds = elapsedSeconds,
        isMuted = isMuted,
        isSpeakerOn = isSpeakerOn,
        isOnHold = isOnHold,
        showKeypad = showKeypad,
        dialedDigits = dialedDigits,
        onAnswer = onAnswer,
        onDecline = onDecline,
        onEndCall = onEndCall,
        onToggleMute = onToggleMute,
        onToggleSpeaker = onToggleSpeaker,
        onToggleHold = onToggleHold,
        onToggleKeypad = onToggleKeypad,
        onDtmfDigit = onDtmfDigit
      )
  }
}

@Composable
fun CallerAvatar(
  preset: CallerPreset,
  size: Dp,
  modifier: Modifier = Modifier
) {
  val file = preset.photoPath?.let { File(it) }?.takeIf { it.exists() }
  if (file != null) {
    val painter =
      rememberAsyncImagePainter(
        model = ImageRequest.Builder(LocalContext.current).data(file).crossfade(true).build()
      )
    Image(
      painter = painter,
      contentDescription = preset.name,
      contentScale = ContentScale.Crop,
      modifier = modifier.size(size).clip(CircleShape)
    )
  } else {
    val baseColor = Color(preset.avatarColorHex)
    val initials =
      preset.name
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

    Box(
      contentAlignment = Alignment.Center,
      modifier =
        modifier
          .size(size)
          .clip(CircleShape)
          .background(
            Brush.linearGradient(
              colors = listOf(baseColor.copy(alpha = 0.95f), baseColor.copy(alpha = 0.55f))
            )
          )
    ) {
      Text(
        text = initials,
        color = Color.White,
        fontSize = (size.value * 0.36f).sp,
        fontWeight = FontWeight.SemiBold
      )
    }
  }
}

fun formatCallDuration(totalSeconds: Int): String {
  val mins = totalSeconds / 60
  val secs = totalSeconds % 60
  return "%02d:%02d".format(mins, secs)
}

/* ==========================================================================
   iOS CALL SCREEN THEME
   ========================================================================== */

@Composable
private fun IosCallScreen(
  preset: CallerPreset,
  phase: ActiveCallPhase,
  elapsedSeconds: Int,
  isMuted: Boolean,
  isSpeakerOn: Boolean,
  isOnHold: Boolean,
  showKeypad: Boolean,
  dialedDigits: String,
  onAnswer: () -> Unit,
  onDecline: () -> Unit,
  onEndCall: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onToggleHold: () -> Unit,
  onToggleKeypad: () -> Unit,
  onDtmfDigit: (Char) -> Unit
) {
  val photoFile = preset.photoPath?.let { File(it) }?.takeIf { it.exists() }

  Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0C0E14))) {
    // Contact Poster / Blurred Backdrop
    if (photoFile != null) {
      val bgPainter =
        rememberAsyncImagePainter(
          model = ImageRequest.Builder(LocalContext.current).data(photoFile).build()
        )
      Image(
        painter = bgPainter,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxSize().let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) it.blur(48.dp) else it
          }
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color(0x99000000),
                    Color(0x660B0D14),
                    Color(0xCC06070B)
                  )
              )
            )
      )
    } else {
      val accent = Color(preset.avatarColorHex)
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    accent.copy(alpha = 0.28f),
                    Color(0xFF141824),
                    Color(0xFF090B10)
                  )
              )
            )
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp)
    ) {
      Spacer(modifier = Modifier.height(28.dp))

      when (phase) {
        ActiveCallPhase.RINGING -> {
          Text(
            text = preset.subtitle.ifBlank { "mobile" },
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = preset.name,
            color = Color.White,
            fontSize = 36.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(28.dp))
          CallerAvatar(
            preset = preset,
            size = 112.dp,
            modifier = Modifier.border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
          )

          Spacer(modifier = Modifier.weight(1f))

          // Remind Me / Message row
          Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
          ) {
            IosSmallTextAction(icon = Icons.Filled.Alarm, label = "Remind Me", onClick = onDecline)
            IosSmallTextAction(icon = Icons.AutoMirrored.Filled.Message, label = "Message", onClick = onDecline)
          }

          Spacer(modifier = Modifier.height(36.dp))

          // Decline / Accept circles
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp)
          ) {
            IosRoundCallButton(
              icon = Icons.Filled.CallEnd,
              label = "Decline",
              containerColor = Color(0xFFFF3B30),
              onClick = onDecline
            )
            IosRoundCallButton(
              icon = Icons.Filled.Call,
              label = "Accept",
              containerColor = Color(0xFF34C759),
              onClick = onAnswer
            )
          }
          Spacer(modifier = Modifier.height(28.dp))
        }

        ActiveCallPhase.ACTIVE, ActiveCallPhase.ENDED -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
          ) {
            CallerAvatar(preset = preset, size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = preset.name,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text =
                  when {
                    phase == ActiveCallPhase.ENDED -> "call ended"
                    isOnHold -> "HOLD"
                    else -> formatCallDuration(elapsedSeconds)
                  },
                color =
                  if (phase == ActiveCallPhase.ENDED) Color(0xFFFF6961)
                  else Color.White.copy(alpha = 0.78f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
              )
            }
          }

          Spacer(modifier = Modifier.weight(1f))

          AnimatedContent(targetState = showKeypad, label = "iosKeypadToggle") { keypadVisible ->
            if (keypadVisible) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = dialedDigits.ifEmpty { " " },
                  color = Color.White,
                  fontSize = 28.sp,
                  fontWeight = FontWeight.Light,
                  maxLines = 1,
                  overflow = TextOverflow.StartEllipsis
                )
                Spacer(modifier = Modifier.height(16.dp))
                DtmfKeypadGrid(
                  buttonColor = Color.White.copy(alpha = 0.16f),
                  onDigit = onDtmfDigit
                )
              }
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                Row(
                  horizontalArrangement = Arrangement.SpaceEvenly,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  IosGridControlButton(
                    icon = Icons.Filled.MicOff,
                    label = "mute",
                    active = isMuted,
                    onClick = onToggleMute
                  )
                  IosGridControlButton(
                    icon = Icons.Filled.Dialpad,
                    label = "keypad",
                    active = false,
                    onClick = onToggleKeypad
                  )
                  IosGridControlButton(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    label = "speaker",
                    active = isSpeakerOn,
                    onClick = onToggleSpeaker
                  )
                }
                Row(
                  horizontalArrangement = Arrangement.SpaceEvenly,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  IosGridControlButton(
                    icon = Icons.Filled.Add,
                    label = "add call",
                    active = false,
                    onClick = {}
                  )
                  IosGridControlButton(
                    icon = Icons.Filled.Videocam,
                    label = "FaceTime",
                    active = false,
                    onClick = {}
                  )
                  IosGridControlButton(
                    icon = Icons.Filled.Contacts,
                    label = "contacts",
                    active = isOnHold,
                    onClick = onToggleHold
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.weight(1f))

          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
            IosRoundCallButton(
              icon = Icons.Filled.CallEnd,
              label = "",
              containerColor = Color(0xFFFF3B30),
              onClick = onEndCall
            )
            if (showKeypad) {
              Text(
                text = "Hide",
                color = Color.White,
                fontSize = 17.sp,
                modifier =
                  Modifier.align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = null,
                      onClick = onToggleKeypad
                    )
              )
            }
          }
          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }
  }
}

@Composable
private fun IosSmallTextAction(icon: ImageVector, label: String, onClick: () -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.clickable(onClick = onClick).padding(8.dp)
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
    Spacer(modifier = Modifier.height(6.dp))
    Text(text = label, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
  }
}

@Composable
private fun IosRoundCallButton(
  icon: ImageVector,
  label: String,
  containerColor: Color,
  onClick: () -> Unit
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = containerColor,
      modifier = Modifier.size(76.dp)
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(34.dp))
      }
    }
    if (label.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      Text(text = label, color = Color.White, fontSize = 14.sp)
    }
  }
}

@Composable
private fun IosGridControlButton(
  icon: ImageVector,
  label: String,
  active: Boolean,
  onClick: () -> Unit
) {
  val bg = if (active) Color.White else Color.White.copy(alpha = 0.16f)
  val fg = if (active) Color(0xFF111318) else Color.White
  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(84.dp)) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = bg,
      modifier = Modifier.size(72.dp)
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(30.dp))
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = label, color = Color.White, fontSize = 13.sp)
  }
}

/* ==========================================================================
   ANDROID / PIXEL CALL SCREEN THEME
   ========================================================================== */

@Composable
private fun AndroidCallScreen(
  preset: CallerPreset,
  phase: ActiveCallPhase,
  elapsedSeconds: Int,
  isMuted: Boolean,
  isSpeakerOn: Boolean,
  isOnHold: Boolean,
  showKeypad: Boolean,
  dialedDigits: String,
  onAnswer: () -> Unit,
  onDecline: () -> Unit,
  onEndCall: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onToggleHold: () -> Unit,
  onToggleKeypad: () -> Unit,
  onDtmfDigit: (Char) -> Unit
) {
  val infinite = rememberInfiniteTransition(label = "androidPulse")
  val pulseScale by
    infinite.animateFloat(
      initialValue = 1f,
      targetValue = 1.18f,
      animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Reverse),
      label = "pulseScale"
    )
  val bounceOffset by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = -14f,
      animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
      label = "bounce"
    )

  var dragOffsetY by remember { mutableFloatStateOf(0f) }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFF1A202C), Color(0xFF11141B), Color(0xFF0C0E12))
          )
        )
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
      Spacer(modifier = Modifier.height(18.dp))

      when (phase) {
        ActiveCallPhase.RINGING -> {
          Surface(
            color = Color(0xFF232A38),
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = "Incoming call",
              color = Color(0xFFA8C7FA),
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
          }

          Spacer(modifier = Modifier.height(26.dp))

          Box(contentAlignment = Alignment.Center) {
            Box(
              modifier =
                Modifier.size(144.dp)
                  .scale(pulseScale)
                  .clip(CircleShape)
                  .background(Color(0xFF7CACF8).copy(alpha = 0.14f))
            )
            CallerAvatar(preset = preset, size = 128.dp)
          }

          Spacer(modifier = Modifier.height(24.dp))

          Text(
            text = preset.name,
            color = Color(0xFFE3E3E3),
            fontSize = 32.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = preset.subtitle.ifBlank { "Mobile" },
            color = Color(0xFFC4C7C5),
            fontSize = 16.sp
          )

          Spacer(modifier = Modifier.weight(1f))

          // Pixel vertical swipe pill + easy Decline/Answer pills
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Swipe up to answer",
              color = Color(0xFFC4C7C5),
              fontSize = 13.sp,
              modifier = Modifier.alpha(0.85f)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.offset { IntOffset(0, (bounceOffset + dragOffsetY).roundToInt()) }
                  .pointerInput(Unit) {
                    detectVerticalDragGestures(
                      onDragEnd = {
                        when {
                          dragOffsetY < -90f -> onAnswer()
                          dragOffsetY > 90f -> onDecline()
                        }
                        dragOffsetY = 0f
                      },
                      onDragCancel = { dragOffsetY = 0f },
                      onVerticalDrag = { _, dragAmount ->
                        dragOffsetY = (dragOffsetY + dragAmount).coerceIn(-160f, 160f)
                      }
                    )
                  }
            ) {
              Surface(
                onClick = onAnswer,
                shape = CircleShape,
                color = Color(0xFF1E8E3E),
                modifier = Modifier.size(72.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = "Answer",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            ) {
              Surface(
                onClick = onDecline,
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF3C2526)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.CallEnd,
                    contentDescription = "Decline",
                    tint = Color(0xFFF2B8B5),
                    modifier = Modifier.size(20.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(text = "Decline", color = Color(0xFFF2B8B5), fontWeight = FontWeight.Medium)
                }
              }
              Surface(
                onClick = onAnswer,
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF1D3B2A)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Answer",
                    tint = Color(0xFFA8DAB5),
                    modifier = Modifier.size(20.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = "Answer", color = Color(0xFFA8DAB5), fontWeight = FontWeight.Medium)
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(16.dp))
        }

        ActiveCallPhase.ACTIVE, ActiveCallPhase.ENDED -> {
          CallerAvatar(preset = preset, size = 84.dp)
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = preset.name,
            color = Color(0xFFE3E3E3),
            fontSize = 28.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text =
              when {
                phase == ActiveCallPhase.ENDED -> "Call ended"
                isOnHold -> "On hold • ${formatCallDuration(elapsedSeconds)}"
                else -> "HD • ${formatCallDuration(elapsedSeconds)}"
              },
            color =
              if (phase == ActiveCallPhase.ENDED) Color(0xFFF2B8B5) else Color(0xFFA8C7FA),
            fontSize = 15.sp
          )

          Spacer(modifier = Modifier.weight(1f))

          AnimatedContent(targetState = showKeypad, label = "androidKeypad") { keypadVisible ->
            if (keypadVisible) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = dialedDigits.ifEmpty { " " },
                  color = Color(0xFFE3E3E3),
                  fontSize = 26.sp,
                  maxLines = 1
                )
                Spacer(modifier = Modifier.height(12.dp))
                DtmfKeypadGrid(
                  buttonColor = Color(0xFF232834),
                  onDigit = onDtmfDigit
                )
              }
            } else {
              Surface(
                color = Color(0xFF1A1F29),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  verticalArrangement = Arrangement.spacedBy(18.dp),
                  modifier = Modifier.padding(vertical = 22.dp, horizontal = 14.dp)
                ) {
                  Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    AndroidPillControl(
                      icon = Icons.Filled.Dialpad,
                      label = "Keypad",
                      active = showKeypad,
                      onClick = onToggleKeypad
                    )
                    AndroidPillControl(
                      icon = Icons.Filled.MicOff,
                      label = "Mute",
                      active = isMuted,
                      onClick = onToggleMute
                    )
                    AndroidPillControl(
                      icon = Icons.AutoMirrored.Filled.VolumeUp,
                      label = "Speaker",
                      active = isSpeakerOn,
                      onClick = onToggleSpeaker
                    )
                  }
                  Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    AndroidPillControl(
                      icon = Icons.Filled.Pause,
                      label = "Hold",
                      active = isOnHold,
                      onClick = onToggleHold
                    )
                    AndroidPillControl(
                      icon = Icons.Filled.Add,
                      label = "Add call",
                      active = false,
                      onClick = {}
                    )
                    AndroidPillControl(
                      icon = Icons.Filled.Contacts,
                      label = "Contacts",
                      active = false,
                      onClick = {}
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.weight(1f))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
          ) {
            Surface(
              onClick = onEndCall,
              shape = RoundedCornerShape(34.dp),
              color = Color(0xFFD93025),
              modifier = Modifier.width(108.dp).height(64.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.CallEnd,
                  contentDescription = "End call",
                  tint = Color.White,
                  modifier = Modifier.size(30.dp)
                )
              }
            }
            if (showKeypad) {
              Spacer(modifier = Modifier.width(16.dp))
              Surface(
                onClick = onToggleKeypad,
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF282E3A)
              ) {
                Text(
                  text = "Hide",
                  color = Color(0xFFE3E3E3),
                  modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }
}

@Composable
private fun AndroidPillControl(
  icon: ImageVector,
  label: String,
  active: Boolean,
  onClick: () -> Unit
) {
  val container = if (active) Color(0xFFA8C7FA) else Color(0xFF282E3A)
  val content = if (active) Color(0xFF062E6F) else Color(0xFFE3E3E3)
  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(84.dp)) {
    Surface(
      onClick = onClick,
      shape = RoundedCornerShape(22.dp),
      color = container,
      modifier = Modifier.size(64.dp)
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = label, tint = content, modifier = Modifier.size(26.dp))
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = label, color = Color(0xFFC4C7C5), fontSize = 12.sp)
  }
}

/* ==========================================================================
   SHARED DTMF DIALPAD
   ========================================================================== */

@Composable
private fun DtmfKeypadGrid(buttonColor: Color, onDigit: (Char) -> Unit) {
  val rows =
    listOf(
      listOf('1' to "", '2' to "ABC", '3' to "DEF"),
      listOf('4' to "GHI", '5' to "JKL", '6' to "MNO"),
      listOf('7' to "PQRS", '8' to "TUV", '9' to "WXYZ"),
      listOf('*' to "", '0' to "+", '#' to "")
    )
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    rows.forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        row.forEach { (digit, sub) ->
          Surface(
            onClick = { onDigit(digit) },
            shape = CircleShape,
            color = buttonColor,
            modifier = Modifier.size(68.dp)
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Text(
                text = digit.toString(),
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Normal
              )
              if (sub.isNotEmpty()) {
                Text(
                  text = sub,
                  color = Color.White.copy(alpha = 0.65f),
                  fontSize = 9.sp,
                  letterSpacing = 1.sp
                )
              }
            }
          }
        }
      }
    }
  }
}
