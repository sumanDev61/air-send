package com.samant.airsend.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object VCardShare {

    fun buildSampleVCard(fullName: String = "John Doe", email: String = "john@example.com", phone: String = "+123456789"): String {
        return """
            BEGIN:VCARD
            VERSION:3.0
            FN:$fullName
            EMAIL:$email
            TEL:$phone
            END:VCARD
        """.trimIndent()
    }

    fun createVCardFile(context: Context, vcard: String, fileName: String = "contact.vcf"): File {
        val file = File(context.cacheDir, fileName)
        FileOutputStream(file).use { it.write(vcard.toByteArray(Charsets.UTF_8)) }
        return file
    }

    fun buildShareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/x-vcard"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}


