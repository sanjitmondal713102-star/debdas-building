package com.example.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copies a selected photo URI from the zero-permission Android Photo Picker into
 * private internal storage so worker photos remain available offline permanently.
 */
object PhotoStorageHelper {
    private const val PHOTOS_DIR = "worker_photos"

    suspend fun copyPhotoToInternalStorage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, PHOTOS_DIR)
                if (!dir.exists()) dir.mkdirs()
                val destFile = File(dir, "worker_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                destFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    fun deletePhotoFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.absolutePath.contains(PHOTOS_DIR)) {
                file.delete()
            }
        }
    }
}
