package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.automation.AppLauncherHelper
import com.example.automation.ScreenAction
import com.example.automation.ScreenAutomationManager
import com.example.ui.ai.LocalCodingBrainCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("रानी AI", appName)
  }

  @Test
  fun `screen automation parses open app and type message command`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = ScreenAutomationManager(context, AppLauncherHelper(context))

    val action = manager.parseCommand("WhatsApp खोलकर नमस्ते भाई लिखो")
    assertTrue(action is ScreenAction.OpenAppAndType)
    val typed = action as ScreenAction.OpenAppAndType
    assertEquals("WhatsApp", typed.appName)
    assertEquals("नमस्ते भाई", typed.textToType)
  }

  @Test
  fun `screen automation parses touch scroll and click commands`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = ScreenAutomationManager(context, AppLauncherHelper(context))

    val tapCenter = manager.parseCommand("स्क्रीन के बीच में टच करो")
    assertTrue(tapCenter is ScreenAction.TapCenter)

    val swipeDown = manager.parseCommand("नीचे स्क्रॉल करो")
    assertEquals(ScreenAction.Swipe("DOWN"), swipeDown)

    val clickSend = manager.parseCommand("Send पर टच करो")
    assertEquals(ScreenAction.ClickByText(appName = null, targetText = "Send"), clickSend)
  }

  @Test
  fun `local coding brain storage initializes cleanly without bundled weights`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dir = LocalCodingBrainCatalog.storageDir(context)
    assertTrue(dir.exists())
    val primary = LocalCodingBrainCatalog.builtInBrains.first()
    assertFalse(LocalCodingBrainCatalog.isDownloaded(context, primary))
    assertEquals(LocalCodingBrainCatalog.builtInBrains.size, LocalCodingBrainCatalog.getAllBrains(context).size)
  }
}
