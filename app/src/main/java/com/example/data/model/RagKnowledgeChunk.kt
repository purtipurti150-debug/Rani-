package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rag_knowledge_chunks")
data class RagKnowledgeChunk(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val keywords: String = "",
    val source: String = "LOCAL", // LOCAL, OTA, DRIVE
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)
