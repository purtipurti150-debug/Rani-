package com.example

import com.example.data.model.ChatMessage
import com.example.data.model.ResponseLanguage
import com.example.data.model.UserMemory
import com.example.data.model.UserSettings
import com.example.ui.ai.LocalCodingBrainCatalog
import com.example.ui.ai.OfflineCodeEngine
import com.example.ui.ai.OfflineRaniEngine
import com.example.ui.ai.OfflineThinkingBrain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  private val defaultHindiSettings = UserSettings(
    offlineMode = true,
    language = ResponseLanguage.HINDI
  )

  @Test
  fun hindiMath_evaluatesCorrectlyWithThoughtTrace() {
    val result = OfflineRaniEngine.generateReply(
      prompt = "25 जोड़ 15",
      history = emptyList(),
      settings = defaultHindiSettings,
      memories = emptyList()
    )
    assertTrue("Expected 40 in reply: ${result.cleanText}", result.cleanText.contains("40"))
    assertFalse("Expected thoughtSummary", result.thoughtSummary.isNullOrBlank())
  }

  @Test
  fun thinkingBrain_handlesComparisonAndProducesThoughtSummary() {
    val res = OfflineThinkingBrain.thinkAndReason(
      prompt = "Python और Kotlin में क्या अंतर है?",
      lower = "python और kotlin में क्या अंतर है?",
      history = emptyList(),
      settings = defaultHindiSettings,
      memories = emptyList(),
      userName = "मोनू"
    )
    assertTrue(res.thoughtSummary.isNotBlank())
    assertTrue(res.responseText.contains("मोनू") || res.responseText.isNotBlank())
  }

  @Test
  fun thinkingBrain_tracksFollowUpContextFromHistory() {
    val history = listOf(
      ChatMessage(sender = "USER", text = "दिमाग़ तेज़ कैसे करें?"),
      ChatMessage(sender = "RANI", text = "अच्छी नींद और ध्यान ज़रूरी है।")
    )
    val res = OfflineThinkingBrain.thinkAndReason(
      prompt = "और विस्तार से बताओ",
      lower = "और विस्तार से बताओ",
      history = history,
      settings = defaultHindiSettings,
      memories = listOf(UserMemory(key = "नाम", value = "मोनू")),
      userName = "मोनू"
    )
    assertNotNull(res.thoughtSummary)
    assertTrue(res.thoughtSummary.isNotBlank())
    assertTrue(res.responseText.isNotBlank())
  }

  @Test
  fun memoryExtraction_savesHindiNameOffline() {
    val reply = OfflineRaniEngine.generateReply(
      prompt = "मेरा नाम मोनू है",
      history = emptyList(),
      settings = defaultHindiSettings,
      memories = emptyList()
    )
    assertEquals("REMEMBER", reply.actionType)
    assertTrue(reply.actionData?.contains("मोनू") == true)
  }

  @Test
  fun codingBrainCatalog_includesOneToOnePointFiveBillionModels() {
    val brains = LocalCodingBrainCatalog.builtInBrains
    assertTrue(brains.any { it.parameterCount.contains("1.5B") && it.fileName.endsWith(".litertlm") })
    assertTrue(brains.any { it.parameterCount.contains("0.6B") && it.fileName.endsWith(".litertlm") })
    assertTrue(brains.all { it.downloadUrl.startsWith("https://") })
  }

  @Test
  fun offlineCodeEngine_generatesDebugAndMvvmSnippetsInHindi() {
    val mvvm = OfflineCodeEngine.generateCode("Kotlin MVVM ViewModel", "Kotlin", defaultHindiSettings)
    assertTrue(mvvm.contains("class FeatureViewModel"))

    val dbg = OfflineCodeEngine.generateCode("fix bug error", "Python", defaultHindiSettings)
    assertTrue(dbg.contains("```python"))
  }
}
