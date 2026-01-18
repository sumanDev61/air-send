package com.samant.airsend.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.samant.airsend.domain.model.FileItem
import com.samant.airsend.domain.model.FileType
import com.samant.airsend.domain.model.toFileType
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object FileUtils {
    /**
     * Get file information from URI
     */
    fun getFileInfoFromUri(context: Context, uri: Uri): FileItem? {
        return try {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)

                it.moveToFirst()

                val name = if (nameIndex >= 0) it.getString(nameIndex) else "Unknown"
                val size = if (sizeIndex >= 0) it.getLong(sizeIndex) else 0L
                val mimeType = context.contentResolver.getType(uri)

                FileItem(
                    uri = uri,
                    name = name,
                    size = size,
                    mimeType = mimeType,
                    fileType = mimeType?.toFileType() ?: FileType.UNKNOWN
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Get file extension from MIME type
     */
    fun getExtensionFromMimeType(mimeType: String?): String {
        return when (mimeType) {
            "image/jpeg", "image/jpg" -> ".jpg"
            "image/png" -> ".png"
            "image/gif" -> ".gif"
            "image/webp" -> ".webp"
            "video/mp4" -> ".mp4"
            "video/quicktime" -> ".mov"
            "application/pdf" -> ".pdf"
            "application/msword" -> ".doc"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> ".docx"
            else -> ""
        }
    }

    /**
     * Copy file from URI to app's cache directory
     */
    fun copyUriToCache(context: Context, uri: Uri, fileName: String): File? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val cacheDir = context.cacheDir
            val outputFile = File(cacheDir, fileName)

            inputStream?.use { input ->
                FileOutputStream(outputFile).use { output ->
                    input.copyTo(output)
                }
            }

            outputFile
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Format file size to human-readable string
     */
    fun formatFileSize(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0

        return when {
            gb >= 1.0 -> String.format("%.2f GB", gb)
            mb >= 1.0 -> String.format("%.2f MB", mb)
            kb >= 1.0 -> String.format("%.2f KB", kb)
            else -> "$bytes B"
        }
    }
}
