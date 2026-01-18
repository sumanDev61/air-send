package com.samant.airsend.domain.model

import android.net.Uri

/**
 * Represents a file to be shared
 */
data class FileItem(
    val uri: Uri,
    val name: String,
    val size: Long, // Size in bytes
    val mimeType: String? = null,
    val fileType: FileType = FileType.UNKNOWN,
    val thumbnailUri: Uri? = null // Thumbnail for media files
)

enum class FileType {
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    CONTACT,
    APK,
    TEXT,
    URL,
    UNKNOWN
}

fun String.toFileType(): FileType {
    return when {
        startsWith("image/") -> FileType.IMAGE
        startsWith("video/") -> FileType.VIDEO
        startsWith("audio/") -> FileType.AUDIO
        contains("pdf") || contains("document") || contains("spreadsheet") || contains("presentation") -> FileType.DOCUMENT
        contains("vcard") || contains("contact") -> FileType.CONTACT
        endsWith(".apk") -> FileType.APK
        startsWith("text/") -> FileType.TEXT
        startsWith("http://") || startsWith("https://") -> FileType.URL
        else -> FileType.UNKNOWN
    }
}
