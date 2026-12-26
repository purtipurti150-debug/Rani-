package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a long-term memory or learned user preference stored in Room database.
 */
@Entity(tableName = "user_memories")
data class UserMemory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val key: String,       // e.g. "User Name", "Favorite Music", "Coding Interest"
    val value: String,     // e.g. "Jaan", "Arijit Singh", "Android Kotlin and Termux"
    val category: String = "PREFERENCE", // "PERSONAL", "PREFERENCE", "HABIT", "NOTE"
    val timestamp: Long = System.currentTimeMillis()
)
