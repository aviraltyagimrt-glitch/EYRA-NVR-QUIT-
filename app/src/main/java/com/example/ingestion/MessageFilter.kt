package com.example.ingestion

import android.app.Notification
import com.example.data.local.LocalPrefsState

object MessageFilter {

    private val NOISE_PATTERNS = listOf(
        "whatsapp web is currently active",
        "backing up messages",
        "restoring media",
        "checking for messages",
        "missed voice call",
        "ongoing call",
        "incoming voice call",
        "typing...",
        "recording audio..."
    )

    fun shouldAccept(
        identifiedApp: IdentifiedApp?,
        payload: ExtractedNotificationPayload,
        prefs: LocalPrefsState
    ): Boolean {
        if (identifiedApp == null) return false
        if (prefs.monitoringPaused) return false
        if (identifiedApp.source !in prefs.enabledSources && identifiedApp.source != "other") {
            return false
        }
        if (payload.isOngoingOrSummaryOnly) return false
        if (payload.category == Notification.CATEGORY_CALL ||
            payload.category == Notification.CATEGORY_PROGRESS ||
            payload.category == Notification.CATEGORY_SERVICE ||
            payload.category == Notification.CATEGORY_TRANSPORT
        ) {
            return false
        }

        val bodyLower = payload.extractedMessages.joinToString(" ").lowercase().trim()
        if (bodyLower.isBlank() && !payload.hiddenPreview) return false
        if (NOISE_PATTERNS.any { bodyLower.contains(it) }) return false

        return true
    }
}
