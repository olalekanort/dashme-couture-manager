package com.example.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object MediaStorageManager {
    suspend fun copyImageToAppStorage(context: Context, sourceUri: Uri, folder: String = "media"): String? {
        return withContext(Dispatchers.IO) {
            runCatching {
                val targetDir = File(context.filesDir, folder).apply { if (!exists()) mkdirs() }
                val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
                val destFile = File(targetDir, fileName)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                destFile.absolutePath
            }.getOrNull()
        }
    }

    fun deleteLocalFileIfManaged(context: Context, path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(context.filesDir.canonicalPath)) {
                file.delete()
            }
        }
    }
}
