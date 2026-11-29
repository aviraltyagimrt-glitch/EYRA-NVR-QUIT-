package com.example.ingestion

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class NormalizedMessage(
    val id: String,
    val source: String,
    val packageName: String,
    val sender: String,
    val message: String,
    val timestampIso: String,
    val timestampMillis: Long,
    val isGroup: Boolean,
    val hiddenPreview: Boolean,
    val notificationKey: String
)

object MessageNormalizer {

    fun normalize(
        identifiedApp: IdentifiedApp,
        payload: ExtractedNotificationPayload
    ): NormalizedMessage {
        val cleanSender = payload.sender
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(120)
            .ifBlank { identifiedApp.displayName }

        val joinedBody = payload.extractedMessages
            .joinToString(separator = "\n") { it.trim() }
            .replace(Regex("[ \\t]+"), " ")
            .trim()
            .take(4000)

        val finalContent = when {
            joinedBody.isNotBlank() -> joinedBody
            payload.hiddenPreview -> "[Notification preview hidden by sender or lock screen settings]"
            else -> "[Notification received without message body]"
        }

        val timestampMillis = if (payload.postTimeMillis > 0L) payload.postTimeMillis else System.currentTimeMillis()
        return NormalizedMessage(
            id = UUID.randomUUID().toString(),
            source = identifiedApp.source,
            packageName = identifiedApp.packageName,
            sender = cleanSender,
            message = finalContent,
            timestampIso = formatIso8601Utc(timestampMillis),
            timestampMillis = timestampMillis,
            isGroup = payload.isGroup,
            hiddenPreview = payload.hiddenPreview,
            notificationKey = payload.notificationKey
        )
    }

    fun formatIso8601Utc(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(millis))
    }
}
