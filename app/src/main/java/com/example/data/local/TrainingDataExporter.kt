package com.example.data.local

import android.content.Context
import android.content.Intent
import com.example.data.model.ChatMessage
import com.example.data.model.LearnedRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Exports liked & corrected conversations into ChatML .jsonl format ready for
 * Google Colab LoRA fine-tuning (e.g., Qwen 2.5 1.5B Unsloth/PEFT), plus JSON backup of LearnedRules.
 */
object TrainingDataExporter {

    private const val TRAINING_DIR = "training_exports"
    const val JSONL_FILE_NAME = "rani_training_dataset.jsonl"
    const val RULES_FILE_NAME = "rani_learned_rules.json"

    fun getExportDir(context: Context): File {
        val dir = File(context.filesDir, TRAINING_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getJsonlFile(context: Context): File = File(getExportDir(context), JSONL_FILE_NAME)

    fun getRulesJsonFile(context: Context): File = File(getExportDir(context), RULES_FILE_NAME)

    /**
     * Appends one liked or user-corrected conversation turn directly to training_data.jsonl.
     */
    suspend fun appendTrainingExample(
        context: Context,
        systemPrompt: String,
        userPrompt: String,
        assistantReply: String,
        qualityTag: String
    ) = withContext(Dispatchers.IO) {
        if (userPrompt.isBlank() || assistantReply.isBlank()) return@withContext
        val line = buildChatMlJsonLine(systemPrompt, userPrompt, assistantReply, qualityTag)
        val file = getJsonlFile(context)
        file.appendText("$line\n", Charsets.UTF_8)
    }

    /**
     * Rebuilds the complete .jsonl file from Room SQLite liked/corrected messages + active rules.
     */
    suspend fun rebuildJsonlFromDatabase(
        context: Context,
        messages: List<ChatMessage>,
        rules: List<LearnedRule>,
        defaultSystemPrompt: String
    ): Pair<File, Int> = withContext(Dispatchers.IO) {
        val outFile = getJsonlFile(context)
        val sb = StringBuilder()
        var count = 0

        for (i in messages.indices) {
            val msg = messages[i]
            if (msg.sender == "RANI" &&
                (msg.feedbackState == ChatMessage.FEEDBACK_LIKED || msg.feedbackState == ChatMessage.FEEDBACK_CORRECTED)
            ) {
                val userPrompt = msg.promptContext
                    ?: messages.take(i).lastOrNull { it.sender == "USER" && it.sessionId == msg.sessionId }?.text.orEmpty()
                val assistantTarget = if (msg.feedbackState == ChatMessage.FEEDBACK_CORRECTED && !msg.correctionNote.isNullOrBlank()) {
                    msg.correctionNote
                } else {
                    msg.text
                }
                if (userPrompt.isNotBlank() && assistantTarget.isNotBlank()) {
                    sb.appendLine(
                        buildChatMlJsonLine(
                            systemPrompt = defaultSystemPrompt,
                            userPrompt = userPrompt,
                            assistantReply = assistantTarget,
                            qualityTag = msg.feedbackState
                        )
                    )
                    count++
                }
            }
        }

        // Also include explicit learned rule examples
        for (rule in rules) {
            if (rule.preferredReply.isNotBlank()) {
                sb.appendLine(
                    buildChatMlJsonLine(
                        systemPrompt = defaultSystemPrompt,
                        userPrompt = rule.triggerContext.ifBlank { "अपना व्यवहार नियम बताओ" },
                        assistantReply = rule.preferredReply,
                        qualityTag = "RULE_EXAMPLE"
                    )
                )
                count++
            }
        }

        outFile.writeText(sb.toString(), Charsets.UTF_8)
        saveRulesJsonBackup(context, rules)
        outFile to count
    }

    suspend fun saveRulesJsonBackup(context: Context, rules: List<LearnedRule>): File = withContext(Dispatchers.IO) {
        val array = JSONArray()
        rules.forEach { rule ->
            array.put(
                JSONObject().apply {
                    put("id", rule.id)
                    put("trigger", rule.triggerContext)
                    put("rule", rule.ruleInstruction)
                    put("preferredReply", rule.preferredReply)
                    put("active", rule.isActive)
                    put("createdAt", rule.createdAt)
                }
            )
        }
        val file = getRulesJsonFile(context)
        file.writeText(array.toString(2), Charsets.UTF_8)
        file
    }

    fun buildChatMlJsonLine(
        systemPrompt: String,
        userPrompt: String,
        assistantReply: String,
        qualityTag: String
    ): String {
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt.take(800)))
            put(JSONObject().put("role", "user").put("content", userPrompt))
            put(JSONObject().put("role", "assistant").put("content", assistantReply))
        }
        return JSONObject()
            .put("messages", messages)
            .put("tag", qualityTag)
            .toString()
    }

    fun buildShareTextIntent(title: String, content: String): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        return Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
