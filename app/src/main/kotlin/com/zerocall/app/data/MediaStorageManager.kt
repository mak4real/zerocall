package com.zerocall.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MediaStorageManager(private val context: Context) {

  private val mediaRoot: File
    get() = File(context.filesDir, "media").apply { mkdirs() }

  suspend fun importPhoto(uri: Uri): String? =
    copyUriToInternal(uri = uri, folder = "photos", fallbackExt = "jpg")

  suspend fun importAudio(uri: Uri, folder: String): Pair<String, String>? =
    withContext(Dispatchers.IO) {
      val displayName = queryDisplayName(uri) ?: "Custom Audio"
      val ext =
        displayName.substringAfterLast('.', "").takeIf { it.isNotBlank() }
          ?: extensionFromUri(uri)
          ?: "mp3"
      val path = copyUriToInternal(uri = uri, folder = folder, fallbackExt = ext)
      if (path != null) path to displayName else null
    }

  fun createVoiceRecordingFile(): File {
    val dir = File(mediaRoot, "voices").apply { mkdirs() }
    return File(dir, "voice_${UUID.randomUUID()}.m4a")
  }

  fun deleteMediaFile(path: String?) {
    if (path.isNullOrBlank()) return
    val cleanPath = path.removePrefix("file://")
    val file = File(cleanPath)
    if (file.exists() && file.absolutePath.startsWith(mediaRoot.absolutePath)) {
      file.delete()
    }
  }

  fun queryDisplayName(uri: Uri): String? {
    if (uri.scheme == "file") return File(uri.path ?: return null).name
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
          } else {
            null
          }
        }
      }
      .getOrNull()
  }

  private suspend fun copyUriToInternal(uri: Uri, folder: String, fallbackExt: String): String? =
    withContext(Dispatchers.IO) {
      runCatching {
          val dir = File(mediaRoot, folder).apply { mkdirs() }
          val ext = extensionFromUri(uri) ?: fallbackExt
          val outFile = File(dir, "${UUID.randomUUID()}.$ext")
          context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
          } ?: return@withContext null
          outFile.absolutePath
        }
        .getOrNull()
    }

  private fun extensionFromUri(uri: Uri): String? {
    val mime = context.contentResolver.getType(uri) ?: return null
    return MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
  }
}
