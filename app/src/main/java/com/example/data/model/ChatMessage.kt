package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: String = DEFAULT_SESSION_ID,
    val sender: String, // "USER" or "RANI"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionType: String? = null, // "OPEN_APP", "YOUTUBE", "CODE", "DEVICE", "OFFLINE_MUSIC"
    val actionData: String? = null,
    val thoughtSummary: String? = null,
    val imageUri: String? = null,
    val promptContext: String? = null,
    val feedbackState: String = FEEDBACK_NONE, // NONE, LIKED, DISLIKED, CORRECTED
    val correctionNote: String? = null,
    val engineLabel: String? = null
) {
    companion object {
        const val DEFAULT_SESSION_ID = "default_session"
        const val FEEDBACK_NONE = "NONE"
        const val FEEDBACK_LIKED = "LIKED"
        const val FEEDBACK_DISLIKED = "DISLIKED"
        const val FEEDBACK_CORRECTED = "CORRECTED"
    }
}
