package com.bukas.app.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object WhatsAppShareHelper {
    fun copyText(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Pesan disalin!", Toast.LENGTH_SHORT).show()
    }

    fun sendTextToWhatsApp(context: Context, normalizedPhone: String, message: String) {
        val encoded = Uri.encode(message)
        val cleanPhone = normalizedPhone.filter { it.isDigit() }
        if (cleanPhone.isNotEmpty()) {
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone?text=$encoded"))
            waIntent.setPackage("com.whatsapp")
            if (tryStart(context, waIntent)) return

            val waBiz = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone?text=$encoded"))
            waBiz.setPackage("com.whatsapp.w4b")
            if (tryStart(context, waBiz)) return

            val generic = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone?text=$encoded"))
            if (tryStart(context, generic)) return
        }

        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }
        if (tryStart(context, share)) return

        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            },
            "Bagikan pesan BuKas"
        )
        tryStart(context, chooser)
    }

    fun shareImageWithCaption(context: Context, imageUri: Uri, caption: String) {
        val directWa = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage("com.whatsapp")
        }
        if (tryStart(context, directWa)) return

        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        tryStart(context, Intent.createChooser(share, "Bagikan Kartu BuKas"))
    }

    private fun tryStart(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
