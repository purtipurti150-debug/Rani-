package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.CodeSnippet
import com.example.data.model.LearnedRule
import com.example.data.model.RagKnowledgeChunk
import com.example.data.model.UserMemory

@Database(
    entities = [
        ChatSession::class,
        ChatMessage::class,
        CodeSnippet::class,
        UserMemory::class,
        LearnedRule::class,
        RagKnowledgeChunk::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun chatDao(): ChatDao
    abstract fun snippetDao(): SnippetDao
    abstract fun memoryDao(): MemoryDao
    abstract fun learnedRuleDao(): LearnedRuleDao
    abstract fun ragDao(): RagDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rani_ai_database"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
