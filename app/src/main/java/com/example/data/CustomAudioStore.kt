package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Copies a single user-chosen default audio clip into private app storage so it stays
 * accessible without persistent storage permissions or expiring SAF URI grants.
 */
class CustomAudioStore(private val appContext: Context) {

  private val directory: File
    get() = File(appContext.filesDir, "custom_audio")

  fun getActiveCustomFile(): File? {
    val dir = directory
    if (!dir.exists()) return null
    return dir
      .listFiles()
      ?.firstOrNull { it.isFile && it.name.startsWith(FILE_PREFIX) && it.length() > 0L }
  }

  suspend fun saveFromUri(uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val displayName = queryDisplayName(uri) ?: "custom_audio"
        val rawExt = displayName.substringAfterLast('.', "").lowercase()
        val extension = if (rawExt in ALLOWED_EXTENSIONS) rawExt else "audio"

        val dir = directory
        if (!dir.exists()) dir.mkdirs()

        val tempFile = File(dir, "incoming_tmp.$extension")
        var totalBytes = 0L
        val input =
          appContext.contentResolver.openInputStream(uri)
            ?: error("Unable to open selected audio stream.")
        input.use { stream ->
          tempFile.outputStream().use { out ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
              val read = stream.read(buffer)
              if (read <= 0) break
              totalBytes += read
              if (totalBytes > MAX_SINGLE_FILE_BYTES) {
                error("Selected audio file exceeds 20 MB limit.")
              }
              out.write(buffer, 0, read)
            }
          }
        }
        if (totalBytes == 0L) {
          tempFile.delete()
          error("Selected audio file is empty.")
        }

        dir.listFiles()?.filter { it.name.startsWith(FILE_PREFIX) }?.forEach { it.delete() }
        val finalFile = File(dir, "$FILE_PREFIX.$extension")
        if (!tempFile.renameTo(finalFile)) {
          tempFile.copyTo(finalFile, overwrite = true)
          tempFile.delete()
        }
        displayName
      }
    }

  suspend fun clearCustomFile() =
    withContext(Dispatchers.IO) {
      directory.listFiles()?.forEach { it.delete() }
    }

  private fun queryDisplayName(uri: Uri): String? {
    return runCatching {
        appContext.contentResolver
          .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
          ?.use { cursor ->
            if (cursor.moveToFirst()) {
              val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
              if (index >= 0) cursor.getString(index) else null
            } else {
              null
            }
          }
      }
      .getOrNull()
  }

  companion object {
    private const val FILE_PREFIX = "default_clip"
    private const val MAX_SINGLE_FILE_BYTES = 20L * 1024L * 1024L
    private val ALLOWED_EXTENSIONS = setOf("mp3", "wav", "ogg", "m4a", "flac", "aac", "opus")
  }
}
