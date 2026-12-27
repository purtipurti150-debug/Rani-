package com.example

import com.example.data.ai.GeminiModelCatalog
import com.example.data.local.PreferencesManager
import com.example.data.local.TrainingDataExporter
import com.example.data.model.RagKnowledgeChunk
import com.example.data.model.ResponseLanguage
import com.example.data.model.UserSettings
import com.example.ui.ai.GeminiClient
import com.example.ui.ai.LocalCodingBrainCatalog
import com.example.ui.ai.LocalModelFormat
import com.example.ui.ai.LocalRagRetriever
import com.example.ui.ai.LocalToolRouter
import com.example.ui.ai.OfflineRaniEngine
import com.example.ui.ai.OtaUpdateManager
import com.example.voice.TextToSpeechHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleUnitTest {

    private val defaultHindiSettings = UserSettings(
        offlineMode = true,
        language = ResponseLanguage.HINDI
    )

    @Test
    fun apiKeySanitizer_removesWhitespaceQuotesAndZeroWidthChars() {
        val messy = "  \"AIzaSy\u200B1234\n\t5678\"  "
        assertEquals("AIzaSy12345678", PreferencesManager.sanitizeApiKey(messy))
    }

    @Test
    fun geminiModelCatalog_keepsActiveModelsValid() {
        assertEquals("gemini-2.5-flash", GeminiModelCatalog.migrateIfDeprecated("gemini-2.5-flash"))
        assertEquals("gemini-2.5-pro", GeminiModelCatalog.migrateIfDeprecated("gemini-2.5-pro"))
        assertEquals("gemini-4-hydrogen", GeminiModelCatalog.migrateIfDeprecated("gemini-4-hydrogen"))
        assertEquals("gemini-helium", GeminiModelCatalog.migrateIfDeprecated("gemini-helium"))
        assertEquals("gemini-2.5-flash", GeminiModelCatalog.migrateIfDeprecated("gemini-1.0-pro"))
        assertEquals("gemini-2.5-flash", GeminiModelCatalog.migrateIfDeprecated("models/gemini-2.5-flash"))
    }

    @Test
    fun geminiErrorParser_returnsReadableHindiMessage() {
        val json400 = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key."}}"""
        val parsed = GeminiClient.parseErrorBody(400, json400)
        assertTrue("Expected key guidance: $parsed", parsed.contains("API key not valid") || parsed.contains("API"))

        val parsed429 = GeminiClient.parseErrorBody(429, """{"error":{"message":"Quota exceeded"}}""")
        assertTrue("Expected quota message: $parsed429", parsed429.contains("429") || parsed429.contains("Quota") || parsed429.contains("लिमिट"))
    }

    @Test
    fun localToolRouter_handlesMathAndMemory_returnsNullForChat() {
        val math = LocalToolRouter.tryHandleDeterministicTool("25 जोड़ 15")
        assertNotNull(math)
        assertTrue(math!!.cleanText.contains("40"))

        val mem = LocalToolRouter.tryHandleDeterministicTool("मेरा नाम मोनू है")
        assertNotNull(mem)
        assertEquals("REMEMBER", mem!!.actionType)
        assertTrue(mem.actionData?.contains("मोनू") == true)

        // General conversational questions must NOT be answered with fake if-else templates!
        assertNull(LocalToolRouter.tryHandleDeterministicTool("आज मेरा मन थोड़ा उदास है, मुझसे बात करो"))
        assertNull(LocalToolRouter.tryHandleDeterministicTool("Python और Kotlin में क्या अंतर है?"))
    }

    @Test
    fun offlineRaniEngine_doesNotFakeChatWithoutLoadedModel() {
        val reply = OfflineRaniEngine.generateReply(
            prompt = "जीवन का उद्देश्य क्या है?",
            history = emptyList(),
            settings = defaultHindiSettings,
            memories = emptyList()
        )
        assertTrue(reply.needsModelSetup)
    }

    @Test
    fun codingBrainCatalog_includesGgufAndLitertlmModels() {
        val brains = LocalCodingBrainCatalog.builtInBrains
        assertTrue(brains.any { it.format == LocalModelFormat.GGUF && it.fileName.endsWith(".gguf") })
        assertTrue(brains.any { it.parameterCount.contains("1.5B") && it.fileName.endsWith(".litertlm") })
        assertTrue(brains.any { it.parameterCount.contains("0.6B") && it.fileName.endsWith(".litertlm") })
        assertTrue(brains.all { it.downloadUrl.startsWith("https://") })
    }

    @Test
    fun localRagRetriever_ranksRelevantChunksFirst() {
        val chunks = listOf(
            RagKnowledgeChunk(title = "मौसम", content = "आज जयपुर में धूप है।", keywords = "weather jaipur"),
            RagKnowledgeChunk(title = "मेरी दुकान", content = "मोनू की दुकान मेन मार्केट में सुबह 9 बजे खुलती है।", keywords = "shop dukan monu timing")
        )
        val hits = LocalRagRetriever.retrieveTopChunks("मेरी दुकान कब खुलती है?", chunks, maxResults = 1)
        assertEquals(1, hits.size)
        assertEquals("मेरी दुकान", hits.first().title)
    }

    @Test
    fun trainingDataExporter_buildsValidChatMlJsonlLine() {
        val line = TrainingDataExporter.buildChatMlJsonLine(
            systemPrompt = "तुम रानी हो।",
            userPrompt = "नमस्ते",
            assistantReply = "नमस्ते जी! कैसे हैं?",
            qualityTag = "CORRECTED"
        )
        assertTrue(line.contains("\"messages\""))
        assertTrue(line.contains("\"role\":\"system\""))
        assertTrue(line.contains("\"role\":\"user\""))
        assertTrue(line.contains("\"role\":\"assistant\""))
        assertTrue(line.contains("\"tag\":\"CORRECTED\""))
        assertFalse(line.contains("\n"))
    }

    @Test
    fun otaUpdateManager_normalizesGithubAndDriveLinksAndParsesManifest() {
        val gh = OtaUpdateManager.normalizeDownloadUrl("https://github.com/user/repo/blob/main/manifest.json")
        assertEquals("https://raw.githubusercontent.com/user/repo/main/manifest.json", gh)

        val drive = OtaUpdateManager.normalizeDownloadUrl("https://drive.google.com/file/d/1AbC_dEf-99/view?usp=sharing")
        assertEquals("https://drive.google.com/uc?export=download&id=1AbC_dEf-99", drive)

        val manifestJson = """
            {
              "version": 3,
              "system_prompt": "हमेशा छोटे और प्यार से जवाब दो।",
              "rag_chunks": [
                {"title": "टिप्स", "content": "5GB RAM के लिए context 2048 रखें।", "keywords": "ram context"}
              ],
              "model": {
                "name": "Qwen2.5-1.5B-Q4",
                "url": "https://example.com/model.gguf",
                "size_mb": 1090
              }
            }
        """.trimIndent()
        val parsed = OtaUpdateManager.parseManifestJson(manifestJson)
        assertTrue(parsed.isSuccess)
        val m = parsed.getOrThrow()
        assertEquals(3, m.version)
        assertEquals(1, m.ragChunks.size)
        assertEquals("Qwen2.5-1.5B-Q4", m.modelName)
    }

    @Test
    fun ttsSanitizer_stripsMarkdownCodeAndUrlsForNaturalSpeech() {
        val raw = "नमस्ते **दोस्त**! यह रहा कोड:\n```kotlin\nval x = 1\n```\nऔर लिंक https://example.com देखें।"
        val cleaned = TextToSpeechHelper.sanitizeForNaturalSpeech(raw)
        assertFalse("Should strip markdown stars: $cleaned", cleaned.contains("**"))
        assertFalse("Should strip fenced code: $cleaned", cleaned.contains("val x = 1"))
        assertFalse("Should strip URL: $cleaned", cleaned.contains("https://"))
        assertTrue("Should keep spoken Hindi text: $cleaned", cleaned.contains("नमस्ते"))
    }
}
