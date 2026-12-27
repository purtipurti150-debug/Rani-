package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.LearnedRule
import kotlinx.coroutines.flow.Flow

@Dao
interface LearnedRuleDao {
    @Query("SELECT * FROM learned_rules ORDER BY createdAt DESC")
    fun getAllRules(): Flow<List<LearnedRule>>

    @Query("SELECT * FROM learned_rules WHERE isActive = 1 ORDER BY createdAt DESC")
    suspend fun getActiveRulesList(): List<LearnedRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: LearnedRule): Long

    @Query("UPDATE learned_rules SET isActive = :isActive WHERE id = :ruleId")
    suspend fun setRuleActive(ruleId: Long, isActive: Boolean)

    @Delete
    suspend fun deleteRule(rule: LearnedRule)

    @Query("DELETE FROM learned_rules")
    suspend fun clearAllRules()
}
