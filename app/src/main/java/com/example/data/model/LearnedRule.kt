package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "learned_rules")
data class LearnedRule(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val triggerContext: String,
    val ruleInstruction: String,
    val preferredReply: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
