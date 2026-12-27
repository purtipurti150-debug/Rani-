package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.RagKnowledgeChunk
import kotlinx.coroutines.flow.Flow

@Dao
interface RagDao {
    @Query("SELECT * FROM rag_knowledge_chunks ORDER BY updatedAt DESC")
    fun getAllChunks(): Flow<List<RagKnowledgeChunk>>

    @Query("SELECT * FROM rag_knowledge_chunks ORDER BY updatedAt DESC")
    suspend fun getAllChunksList(): List<RagKnowledgeChunk>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunks(chunks: List<RagKnowledgeChunk>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunk(chunk: RagKnowledgeChunk): Long

    @Query("DELETE FROM rag_knowledge_chunks WHERE source = :source")
    suspend fun deleteBySource(source: String)

    @Delete
    suspend fun deleteChunk(chunk: RagKnowledgeChunk)

    @Query("DELETE FROM rag_knowledge_chunks")
    suspend fun clearAll()
}
