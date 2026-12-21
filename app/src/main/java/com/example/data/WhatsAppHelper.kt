package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

object WhatsAppHelper {

    fun buildReminderMessage(member: Member, profile: GymProfile): String {
        val gym = profile.gymName.ifBlank { "KO-GYM~" }
        val status = member.status()
        val days = member.daysRemaining()
        val expiryStr = Formatters.date(member.expiryDateMillis)
        val plan = member.planName.ifBlank { "Membership" }
        val footer = buildString {
            if (profile.websiteUrl.isNotBlank()) append("\nWeb: ${profile.websiteUrl.trim()}")
            if (profile.instagramHandle.isNotBlank()) append("\nIG: ${profile.instagramHandle.trim()}")
        }
        return when (status) {
            MemberStatus.EXPIRED ->
                "Hi ${member.fullName}, your $plan at $gym expired on $expiryStr. Renew today to keep your training streak going!$footer"
            MemberStatus.EXPIRING_SOON ->
                "Hi ${member.fullName}, friendly reminder that your $plan at $gym expires in $days day(s) on $expiryStr. Reply or visit the front desk to renew smoothly!$footer"
            MemberStatus.ACTIVE ->
                "Hi ${member.fullName}, thanks for training with $gym! Your $plan is active through $expiryStr. See you at the gym!$footer"
        }
    }

    fun openWhatsAppReminder(context: Context, member: Member, profile: GymProfile) {
        val message = buildReminderMessage(member, profile)
        val digits = member.phone.filter { it.isDigit() }
        val encodedMsg = try {
            URLEncoder.encode(message, "UTF-8")
        } catch (_: Exception) {
            Uri.encode(message)
        }
        val uriString = if (digits.isNotEmpty()) {
            "https://wa.me/$digits?text=$encodedMsg"
        } else {
            "https://wa.me/?text=$encodedMsg"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(Intent.createChooser(fallback, "Send reminder via"))
            } catch (_: Exception) {
                Toast.makeText(context, "Could not open WhatsApp or share app.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.trim()
        if (clean.isEmpty()) {
            Toast.makeText(context, "No phone number saved for this member.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No dialer app available.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openExternalUrl(context: Context, rawUrl: String, isInstagram: Boolean = false) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        val normalized = when {
            trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            isInstagram -> "https://instagram.com/${trimmed.removePrefix("@")}"
            else -> "https://$trimmed"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open link.", Toast.LENGTH_SHORT).show()
        }
    }
}
