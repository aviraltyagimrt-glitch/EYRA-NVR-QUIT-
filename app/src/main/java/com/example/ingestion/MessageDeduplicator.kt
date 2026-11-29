package com.example.ingestion

import com.example.data.local.CapturedNotificationDao
import java.security.MessageDigest

class MessageDeduplicator(private val dao: CapturedNotificationDao) {

    fun computeHash(source: String, sender: String, message: String): String {
        val canonical = "${source.lowercase()}|${sender.lowercase().trim()}|${message.lowercase().trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun isDuplicate(
        source: String,
        sender: String,
        message: String,
        timestampMillis: Long,
        windowMillis: Long = DEFAULT_WINDOW_MILLIS
    ): Boolean {
        val hash = computeHash(source, sender, message)
        val since = (timestampMillis - windowMillis).coerceAtLeast(0L)
        return dao.countRecentWithHash(hash, since) > 0
    }

    companion object {
        const val DEFAULT_WINDOW_MILLIS = 5 * 60 * 1000L
    }
}
