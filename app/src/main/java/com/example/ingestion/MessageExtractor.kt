package com.example.ingestion

import android.app.Notification
import android.os.Build
import android.os.Bundle
import android.service.notification.StatusBarNotification

data class ExtractedNotificationPayload(
    val packageName: String,
    val notificationKey: String,
    val postTimeMillis: Long,
    val sender: String,
    val groupName: String?,
    val isGroup: Boolean,
    val extractedMessages: List<String>,
    val hiddenPreview: Boolean,
    val isOngoingOrSummaryOnly: Boolean,
    val category: String?
)

object MessageExtractor {

    private val HIDDEN_PREVIEW_MARKERS = listOf(
        "new message",
        "new messages",
        "messages from",
        "content hidden",
        "checking for new messages",
        "tap to view"
    )

    fun extract(sbn: StatusBarNotification): ExtractedNotificationPayload? {
        val notification = sbn.notification ?: return null
        val extras = notification.extras ?: return null

        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isOngoing = sbn.isOngoing || (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val convTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()

        val messagingStyleLines = extractMessagingStyleLines(extras)
        val bodyCandidates = buildList {
            if (messagingStyleLines.isNotEmpty()) {
                addAll(messagingStyleLines)
            } else {
                val primaryBody = if (bigText.length > text.length) bigText else text
                if (primaryBody.isNotBlank()) add(primaryBody)
            }
        }

        // Handle group chat header formatting e.g. "Project Team: Rahul" or convTitle
        val isGroup = !convTitle.isNullOrBlank() || title.contains(":")
        val sender = when {
            !convTitle.isNullOrBlank() && title.isNotBlank() && title != convTitle -> "$title ($convTitle)"
            title.isNotBlank() -> title
            subText.isNotBlank() -> subText
            else -> "Unknown"
        }

        val combinedText = bodyCandidates.joinToString("\n").trim()
        val lowerCombined = combinedText.lowercase()
        val hiddenPreview = combinedText.isBlank() ||
            HIDDEN_PREVIEW_MARKERS.any { marker ->
                lowerCombined.matches(Regex("^\\d*\\s*$marker.*")) || lowerCombined == marker
            }

        val isSummaryOnly = isGroupSummary && bodyCandidates.isEmpty()

        return ExtractedNotificationPayload(
            packageName = sbn.packageName.orEmpty(),
            notificationKey = sbn.key.orEmpty(),
            postTimeMillis = sbn.postTime,
            sender = sender,
            groupName = convTitle,
            isGroup = isGroup,
            extractedMessages = bodyCandidates,
            hiddenPreview = hiddenPreview,
            isOngoingOrSummaryOnly = isOngoing || isSummaryOnly,
            category = notification.category
        )
    }

    @Suppress("DEPRECATION")
    private fun extractMessagingStyleLines(extras: Bundle): List<String> {
        val rawMessages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
        } else {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.filterIsInstance<Bundle>()?.toTypedArray()
        } ?: return emptyList()

        return rawMessages.mapNotNull { bundle ->
            val msgText = bundle.getCharSequence("text")?.toString()?.trim()
            val msgSender = bundle.getCharSequence("sender")?.toString()?.trim()
            when {
                msgText.isNullOrBlank() -> null
                !msgSender.isNullOrBlank() -> "$msgSender: $msgText"
                else -> msgText
            }
        }.distinct()
    }
}
