package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sender: String, // "USER" or "RANI"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionType: String? = null, // "OPEN_APP", "YOUTUBE", "CODE", "DEVICE"
    val actionData: String? = null,
    val thoughtSummary: String? = null
)
