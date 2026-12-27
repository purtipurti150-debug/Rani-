package com.example.ui.ai

import com.example.data.model.RagKnowledgeChunk
import java.util.Locale

/**
 * Fast, lightweight, on-device keyword/TF scoring retriever for local & OTA RAG chunks.
 * Runs in < 2ms on Vivo Y19e (5 GB RAM) with zero network or heavy embedding model overhead.
 */
object LocalRagRetriever {

    private val stopWords = setOf(
        "क्या", "है", "हैं", "कैसे", "क्यों", "को", "का", "की", "के", "में", "से", "पर", "और", "या", "एक",
        "यह", "वह", "मुझे", "मेरा", "मेरी", "मेरे", "तुम", "आप", "बताओ", "करें", "करना", "था", "थी", "थे",
        "the", "is", "are", "was", "were", "a", "an", "in", "on", "of", "for", "to", "and", "or", "me", "my"
    )

    fun retrieveTopChunks(
        query: String,
        chunks: List<RagKnowledgeChunk>,
        maxResults: Int = 3
    ): List<RagKnowledgeChunk> {
        if (chunks.isEmpty() || query.isBlank()) return emptyList()

        val tokens = tokenize(query)
        if (tokens.isEmpty()) return emptyList()

        return chunks
            .map { chunk ->
                val titleTokens = tokenize(chunk.title)
                val keywordTokens = tokenize(chunk.keywords)
                val contentLower = chunk.content.lowercase(Locale.ROOT)
                var score = 0.0

                for (t in tokens) {
                    if (titleTokens.contains(t)) score += 3.0
                    if (keywordTokens.contains(t)) score += 2.5
                    if (contentLower.contains(t)) score += 1.0
                }
                chunk to score
            }
            .filter { it.second > 0.0 }
            .sortedByDescending { it.second }
            .take(maxResults)
            .map { it.first }
    }

    private fun tokenize(text: String): Set<String> {
        return text
            .lowercase(Locale.ROOT)
            .replace(Regex("""[?!.,।|"'()\[\]{}:;/\\-]"""), " ")
            .split(Regex("""\s+"""))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in stopWords }
            .toSet()
    }
}
