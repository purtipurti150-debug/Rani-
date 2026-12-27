package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * User-enabled AccessibilityService allowing RANI AI to touch/tap the screen,
 * scroll/swipe, click visible buttons by text, and write/type dictated messages
 * inside the active or launched app strictly upon user command.
 */
class RaniAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: RaniAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun isAccessibilityEnabled(context: Context): Boolean {
            if (instance != null) return true
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabledServices.contains(context.packageName) &&
                enabledServices.contains(RaniAccessibilityService::class.java.simpleName)
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Event-driven updates are passive; actions are dispatched explicitly when requested by the user.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        _isConnected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        _isConnected.value = false
        super.onDestroy()
    }

    /**
     * Dispatches a single tap gesture at the given screen coordinates (in pixels).
     */
    suspend fun tapAt(x: Float, y: Float): Boolean {
        val metrics = resources.displayMetrics
        val safeX = x.coerceIn(1f, (metrics.widthPixels - 1).coerceAtLeast(1).toFloat())
        val safeY = y.coerceIn(1f, (metrics.heightPixels - 1).coerceAtLeast(1).toFloat())
        val path = Path().apply { moveTo(safeX, safeY) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 65L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGestureAwait(gesture)
    }

    suspend fun tapScreenCenter(): Boolean {
        val metrics = resources.displayMetrics
        return tapAt(metrics.widthPixels / 2f, metrics.heightPixels / 2f)
    }

    suspend fun swipeDirection(direction: String): Boolean {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat()
        val h = metrics.heightPixels.toFloat()
        val cx = w / 2f
        val cy = h / 2f

        val (startX, startY, endX, endY) = when (direction.uppercase()) {
            "DOWN", "SCROLL_DOWN" -> listOf(cx, h * 0.72f, cx, h * 0.28f)
            "UP", "SCROLL_UP" -> listOf(cx, h * 0.28f, cx, h * 0.72f)
            "LEFT" -> listOf(w * 0.80f, cy, w * 0.20f, cy)
            "RIGHT" -> listOf(w * 0.20f, cy, w * 0.80f, cy)
            else -> listOf(cx, h * 0.70f, cx, h * 0.30f)
        }
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 320L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGestureAwait(gesture)
    }

    /**
     * Searches the current screen tree for any UI element matching [targetText]
     * (either visible text or contentDescription) and clicks it or taps its bounds.
     */
    suspend fun clickElementByText(targetText: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val needle = targetText.trim()
        if (needle.isEmpty()) return false

        val matched = findFirstMatchingNode(root) { node ->
            val txt = node.text?.toString() ?: ""
            val desc = node.contentDescription?.toString() ?: ""
            val hint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                node.hintText?.toString() ?: ""
            } else ""
            txt.contains(needle, ignoreCase = true) ||
                desc.contains(needle, ignoreCase = true) ||
                hint.contains(needle, ignoreCase = true)
        } ?: return false

        val clickableParent = findClickableAncestor(matched)
        if (clickableParent != null && clickableParent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }

        val rect = Rect()
        matched.getBoundsInScreen(rect)
        return if (!rect.isEmpty) {
            tapAt(rect.exactCenterX(), rect.exactCenterY())
        } else {
            false
        }
    }

    /**
     * Writes [text] into the currently focused or first available editable text field
     * in the active window (e.g., WhatsApp chat box, Chrome URL/search, Notes, Messages).
     * Optionally clicks a visible Send/Search button if [autoSend] is true.
     */
    suspend fun typeTextOnScreen(text: String, autoSend: Boolean = false): Pair<Boolean, String> {
        // Always copy text to clipboard first as a reliable backup
        try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("RaniText", text))
        } catch (_: Exception) {}

        var editable = findBestEditableNode()

        // If no editable field is visible yet, try clicking common Search/Message/Compose prompts
        if (editable == null) {
            val triggerHints = listOf("Message", "Type a message", "Search", "Ask", "संदेश", "लिखें", "खोजें", "Compose", "Note")
            val root = rootInActiveWindow
            if (root != null) {
                val promptNode = findFirstMatchingNode(root) { node ->
                    val combined = listOfNotNull(
                        node.text?.toString(),
                        node.contentDescription?.toString(),
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) node.hintText?.toString() else null
                    ).joinToString(" ")
                    triggerHints.any { combined.contains(it, ignoreCase = true) }
                }
                if (promptNode != null) {
                    val clickable = findClickableAncestor(promptNode)
                    if (clickable != null) {
                        clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    } else {
                        val rect = Rect()
                        promptNode.getBoundsInScreen(rect)
                        if (!rect.isEmpty) tapAt(rect.exactCenterX(), rect.exactCenterY())
                    }
                    delay(450)
                    editable = findBestEditableNode()
                }
            }
        }

        if (editable == null) {
            return Pair(
                false,
                "स्क्रीन पर कोई लिखने वाला बॉक्स (Text Box) नहीं मिला, लेकिन मैंने '$text' को क्लिपबोर्ड पर कॉपी कर दिया है — आप कहीं भी पेस्ट कर सकते हैं। 📋"
            )
        }

        editable.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val existing = editable.text?.toString() ?: ""
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        var setOk = editable.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)

        if (!setOk) {
            // Fallback: tap inside box bounds & paste
            val rect = Rect()
            editable.getBoundsInScreen(rect)
            if (!rect.isEmpty) {
                tapAt(rect.exactCenterX(), rect.exactCenterY())
                delay(220)
            }
            if (existing.isEmpty()) {
                setOk = editable.performAction(AccessibilityNodeInfo.ACTION_PASTE)
            }
        }

        if (!setOk) {
            return Pair(
                false,
                "इस ऐप के टेक्स्ट बॉक्स में डायरेक्ट टाइपिंग ब्लॉक है, लेकिन मैंने '$text' क्लिपबोर्ड में कॉपी कर दिया है। 📋"
            )
        }

        if (autoSend) {
            delay(320)
            val sent = clickElementByText("Send") ||
                clickElementByText("भेजें") ||
                clickElementByText("Search") ||
                clickElementByText("खोजें") ||
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    editable.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
                } else false

            return if (sent) {
                Pair(true, "✅ स्क्रीन पर '$text' लिखकर भेज दिया गया है!")
            } else {
                Pair(true, "✅ स्क्रीन पर '$text' लिख दिया गया है! (भेजने के लिए Send बटन दबाएँ)")
            }
        }

        return Pair(true, "✅ स्क्रीन पर सफलतापूर्वक लिख दिया गया है: \"$text\"")
    }

    fun goBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun goHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    private fun findBestEditableNode(): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (focused != null && (focused.isEditable || focused.className?.toString()?.contains("EditText", ignoreCase = true) == true)) {
            return focused
        }
        return findFirstMatchingNode(root) { node ->
            node.isVisibleToUser && (
                node.isEditable ||
                    node.className?.toString()?.contains("EditText", ignoreCase = true) == true
                )
        }
    }

    private fun findClickableAncestor(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var current = node
        var depth = 0
        while (current != null && depth < 6) {
            if (current.isClickable) return current
            current = current.parent
            depth++
        }
        return null
    }

    private fun findFirstMatchingNode(
        root: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 400) {
            val current = queue.removeFirst()
            visited++
            if (predicate(current)) return current
            for (i in 0 until current.childCount) {
                current.getChild(i)?.let { queue.addLast(it) }
            }
        }
        return null
    }

    private suspend fun dispatchGestureAwait(gesture: GestureDescription): Boolean =
        suspendCancellableCoroutine { cont ->
            val ok = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(false)
                    }
                },
                null
            )
            if (!ok && cont.isActive) {
                cont.resume(false)
            }
        }
}
