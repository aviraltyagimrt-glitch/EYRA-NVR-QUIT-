package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "captured_notifications",
    indices = [
        Index(value = ["contentHash"]),
        Index(value = ["syncedToCloud"])
    ]
)
data class CapturedNotificationEntity(
    @PrimaryKey val id: String,
    val source: String,
    val packageName: String,
    val sender: String,
    val messageContent: String,
    val receivedAtIso: String,
    val receivedAtMillis: Long,
    val isGroup: Boolean,
    val hiddenPreview: Boolean,
    val contentHash: String,
    val notificationKey: String,
    val syncedToCloud: Boolean = false
)
