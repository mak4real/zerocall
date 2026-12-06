package com.zerocall.app.call

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import java.io.File

class CallAudioController(private val context: Context) {

  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private var ringtonePlayer: MediaPlayer? = null
  private var previewPlayer: MediaPlayer? = null
  private var voicePlayer: MediaPlayer? = null
  private var toneGenerator: ToneGenerator? = null
  private var recorder: MediaRecorder? = null

  fun shouldVibrate(followSystemRinger: Boolean): Boolean {
    if (!followSystemRinger) return true
    return audioManager.ringerMode != AudioManager.RINGER_MODE_SILENT
  }

  fun startRingtone(
    ringtoneUriString: String?,
    followSystemRinger: Boolean,
    customVolumePercent: Int
  ) {
    stopRingtone()

    if (followSystemRinger) {
      val mode = audioManager.ringerMode
      if (mode == AudioManager.RINGER_MODE_SILENT || mode == AudioManager.RINGER_MODE_VIBRATE) {
        return
      }
      if (audioManager.getStreamVolume(AudioManager.STREAM_RING) == 0) {
        return
      }
    }

    val uri = resolveRingtoneUri(ringtoneUriString) ?: return
    val usage =
      if (followSystemRinger) AudioAttributes.USAGE_NOTIFICATION_RINGTONE
      else AudioAttributes.USAGE_MEDIA

    runCatching {
        val player =
          MediaPlayer().apply {
            setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            )
            setDataSource(context, uri)
            isLooping = true
            if (!followSystemRinger) {
              val v = (customVolumePercent.coerceIn(10, 100)) / 100f
              setVolume(v, v)
            }
            prepare()
            start()
          }
        ringtonePlayer = player
      }
      .onFailure {
        // Fallback to system default ringtone if custom URI is unreadable
        val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) ?: return@onFailure
        runCatching {
          val player =
            MediaPlayer().apply {
              setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(usage)
                  .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                  .build()
              )
              setDataSource(context, fallback)
              isLooping = true
              prepare()
              start()
            }
          ringtonePlayer = player
        }
      }
  }

  fun stopRingtone() {
    runCatching {
      ringtonePlayer?.let {
        if (it.isPlaying) it.stop()
        it.release()
      }
    }
    ringtonePlayer = null
  }

  fun startPreview(ringtoneUriString: String?, onComplete: () -> Unit = {}) {
    stopPreview()
    val uri = resolveRingtoneUri(ringtoneUriString) ?: return
    runCatching {
        previewPlayer =
          MediaPlayer().apply {
            setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            )
            setDataSource(context, uri)
            setOnCompletionListener {
              stopPreview()
              onComplete()
            }
            prepare()
            start()
          }
      }
      .onFailure { onComplete() }
  }

  fun stopPreview() {
    runCatching {
      previewPlayer?.let {
        if (it.isPlaying) it.stop()
        it.release()
      }
    }
    previewPlayer = null
  }

  fun startActiveVoiceClip(voiceClipPath: String?, loop: Boolean, speakerOn: Boolean) {
    stopActiveVoiceClip()
    setSpeakerphone(speakerOn)
    if (voiceClipPath.isNullOrBlank()) return
    val file = File(voiceClipPath.removePrefix("file://"))
    if (!file.exists()) return

    runCatching {
      audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
      setSpeakerphone(speakerOn)
      voicePlayer =
        MediaPlayer().apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build()
          )
          setDataSource(context, Uri.fromFile(file))
          isLooping = loop
          prepare()
          start()
        }
    }
  }

  fun setSpeakerphone(enabled: Boolean) {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val targetType =
          if (enabled) AudioDeviceInfo.TYPE_BUILTIN_SPEAKER else AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
        val device =
          audioManager.availableCommunicationDevices.firstOrNull { it.type == targetType }
        if (device != null) {
          audioManager.setCommunicationDevice(device)
        } else {
          audioManager.clearCommunicationDevice()
        }
      } else {
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = enabled
      }
    }
  }

  fun stopActiveVoiceClip() {
    runCatching {
      voicePlayer?.let {
        if (it.isPlaying) it.stop()
        it.release()
      }
    }
    voicePlayer = null
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        audioManager.clearCommunicationDevice()
      } else {
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = false
      }
      audioManager.mode = AudioManager.MODE_NORMAL
    }
  }

  fun playDtmfDigit(digit: Char) {
    val tone =
      when (digit) {
        '0' -> ToneGenerator.TONE_DTMF_0
        '1' -> ToneGenerator.TONE_DTMF_1
        '2' -> ToneGenerator.TONE_DTMF_2
        '3' -> ToneGenerator.TONE_DTMF_3
        '4' -> ToneGenerator.TONE_DTMF_4
        '5' -> ToneGenerator.TONE_DTMF_5
        '6' -> ToneGenerator.TONE_DTMF_6
        '7' -> ToneGenerator.TONE_DTMF_7
        '8' -> ToneGenerator.TONE_DTMF_8
        '9' -> ToneGenerator.TONE_DTMF_9
        '*' -> ToneGenerator.TONE_DTMF_S
        '#' -> ToneGenerator.TONE_DTMF_P
        else -> return
      }
    runCatching {
      if (toneGenerator == null) {
        toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 65)
      }
      toneGenerator?.startTone(tone, 140)
    }
  }

  fun startVoiceRecording(outputFile: File): Boolean {
    stopVoiceRecording()
    return runCatching {
        val rec =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
          } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
          }
        rec.apply {
          setAudioSource(MediaRecorder.AudioSource.MIC)
          setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
          setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
          setAudioEncodingBitRate(96000)
          setAudioSamplingRate(44100)
          setOutputFile(outputFile.absolutePath)
          prepare()
          start()
        }
        recorder = rec
        true
      }
      .getOrElse {
        recorder = null
        false
      }
  }

  fun stopVoiceRecording() {
    runCatching {
      recorder?.apply {
        stop()
        release()
      }
    }
    recorder = null
  }

  fun releaseAll() {
    stopRingtone()
    stopPreview()
    stopActiveVoiceClip()
    stopVoiceRecording()
    runCatching { toneGenerator?.release() }
    toneGenerator = null
  }

  private fun resolveRingtoneUri(raw: String?): Uri? {
    if (raw.isNullOrBlank()) {
      return RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }
    return if (raw.startsWith("/")) {
      Uri.fromFile(File(raw))
    } else {
      Uri.parse(raw)
    }
  }
}
