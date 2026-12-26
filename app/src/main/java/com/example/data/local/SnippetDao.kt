package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CodeSnippet
import kotlinx.coroutines.flow.Flow

@Dao
interface SnippetDao {
    @Query("SELECT * FROM code_snippets ORDER BY timestamp DESC")
    fun getAllSnippets(): Flow<List<CodeSnippet>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: CodeSnippet): Long

    @Delete
    suspend fun deleteSnippet(snippet: CodeSnippet)

    @Query("DELETE FROM code_snippets")
    suspend fun clearSnippets()
}
