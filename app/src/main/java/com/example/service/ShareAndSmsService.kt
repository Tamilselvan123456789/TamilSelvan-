package com.example.service

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

object ShareAndSmsService {

    const val MIME_PDF = "application/pdf"
    const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun shareFile(context: Context, file: File, mimeType: String, title: String, preferWhatsApp: Boolean = false) {
        val authority = "${context.packageName}.fileprovider"
        val uri: Uri = FileProvider.getUriForFile(context, authority, file)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (preferWhatsApp) {
                setPackage("com.whatsapp")
            }
        }

        try {
            if (preferWhatsApp) {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else {
                val chooser = Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        } catch (_: ActivityNotFoundException) {
            if (preferWhatsApp) {
                // Gracefully fall back to standard Android share sheet if WhatsApp isn't installed
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(fallback, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } else {
                Toast.makeText(context, "No compatible app found to share this file.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Play Policy compliant SMS reminder launcher using zero-permission ACTION_SENDTO (smsto:).
     * Opens the default SMS app with recipients and message pre-populated so carrier charges
     * and sending remain transparently controlled by the administrator.
     */
    fun openSmsComposer(context: Context, phoneNumbers: List<String>, message: String): Boolean {
        if (phoneNumbers.isEmpty()) return false
        val cleaned = phoneNumbers
            .map { it.filter { ch -> ch.isDigit() || ch == '+' } }
            .filter { it.isNotBlank() }
        if (cleaned.isEmpty()) return false

        val recipients = cleaned.joinToString(";")
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$recipients")
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No SMS app available on this device.", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun shareTextMessage(context: Context, message: String, title: String, preferWhatsApp: Boolean = false) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            if (preferWhatsApp) setPackage("com.whatsapp")
        }
        try {
            if (preferWhatsApp) {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else {
                context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        } catch (_: ActivityNotFoundException) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    /**
     * Zero-permission phone dialer launcher using ACTION_DIAL (tel:).
     * Opens the device dialer with the member's number ready to call.
     */
    fun openDialer(context: Context, phoneNumber: String): Boolean {
        val cleaned = phoneNumber.filter { it.isDigit() || it == '+' }
        if (cleaned.isBlank()) return false
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$cleaned")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No phone dialer app available.", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun buildPaymentReceiptMessage(
        isTamil: Boolean,
        companyName: String,
        receiptId: String,
        memberName: String,
        memberId: String,
        groupName: String,
        monthNumber: Int,
        monthKey: String,
        dateDisplay: String,
        amountFormatted: String,
        remainingBalanceFormatted: String?,
        notes: String
    ): String {
        val company = companyName.ifBlank { "DEGO CHIT" }
        return if (isTamil) {
            buildString {
                appendLine("✅ *$company - கட்டண ரசீது*")
                appendLine("ரசீது எண்: $receiptId")
                appendLine("உறுப்பினர்: $memberName ($memberId)")
                appendLine("சீட்டு குழு: $groupName")
                appendLine("மாதம்: $monthNumber ($monthKey)")
                appendLine("தேதி: $dateDisplay")
                appendLine("செலுத்திய தொகை: *$amountFormatted*")
                if (!remainingBalanceFormatted.isNullOrBlank()) {
                    appendLine("மீத நிலுவை: $remainingBalanceFormatted")
                }
                if (notes.isNotBlank()) {
                    appendLine("குறிப்பு: $notes")
                }
                append("நன்றி! 🙏")
            }
        } else {
            buildString {
                appendLine("✅ *$company - Payment Receipt*")
                appendLine("Receipt ID: $receiptId")
                appendLine("Member: $memberName ($memberId)")
                appendLine("Chit Group: $groupName")
                appendLine("Month: $monthNumber ($monthKey)")
                appendLine("Date: $dateDisplay")
                appendLine("Amount Paid: *$amountFormatted*")
                if (!remainingBalanceFormatted.isNullOrBlank()) {
                    appendLine("Remaining Balance: $remainingBalanceFormatted")
                }
                if (notes.isNotBlank()) {
                    appendLine("Notes: $notes")
                }
                append("Thank you for your payment! 🙏")
            }
        }
    }
}
