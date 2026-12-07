package com.example.core

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque

private const val TAG = "UltronAccessibility"

class UltronAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
        Log.i(TAG, "Ultron Accessibility Bridge connected.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()
        if (!pkg.isNullOrBlank()) {
            _activePackageName.value = pkg
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Ultron Accessibility Bridge interrupted.")
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
    }

    fun goBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun goHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun openRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun openNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    fun openQuickSettings(): Boolean = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)

    fun takeScreenshotAction(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    }

    fun lockScreenAction(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun swipeScroll(scrollDownContent: Boolean): Boolean {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat().coerceAtLeast(400f)
        val h = metrics.heightPixels.toFloat().coerceAtLeast(800f)
        val startY = if (scrollDownContent) h * 0.74f else h * 0.28f
        val endY = if (scrollDownContent) h * 0.26f else h * 0.74f
        val centerX = w * 0.5f

        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 320L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun tapNormalized(xRatio: Float, yRatio: Float): Boolean {
        val metrics = resources.displayMetrics
        val x = (metrics.widthPixels * xRatio.coerceIn(0.05f, 0.95f))
        val y = (metrics.heightPixels * yRatio.coerceIn(0.05f, 0.95f))
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun tapByText(targetText: String): Boolean {
        val query = targetText.trim()
        if (query.isBlank()) return false
        val root = rootInActiveWindow ?: return false

        val matched = findFirstNode(root) { node ->
            val label = node.text?.toString().orEmpty()
            val desc = node.contentDescription?.toString().orEmpty()
            label.contains(query, ignoreCase = true) || desc.contains(query, ignoreCase = true)
        } ?: return false

        // Prefer clicking clickable self or ancestor; fallback to gesture tap at center bounds
        var cursor: AccessibilityNodeInfo? = matched
        while (cursor != null) {
            if (cursor.isClickable) {
                if (cursor.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
            }
            cursor = cursor.parent
        }

        val rect = Rect()
        matched.getBoundsInScreen(rect)
        if (!rect.isEmpty) {
            val path = Path().apply { moveTo(rect.exactCenterX(), rect.exactCenterY()) }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, 65L))
                .build()
            return dispatchGesture(gesture, null, null)
        }
        return false
    }

    fun typeText(input: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val targetNode = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstNode(root) { it.isEditable }
            ?: return false

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, input)
        }
        val setOk = targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (setOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            targetNode.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        }
        return setOk
    }

    fun captureScreenContext(): String {
        val root = rootInActiveWindow ?: return "Accessibility connected (no active window root)."
        val pkg = root.packageName?.toString() ?: _activePackageName.value
        val items = mutableListOf<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && items.size < 25 && visited < 160) {
            val node = queue.removeFirst()
            visited++
            val t = node.text?.toString()?.trim().orEmpty()
            val d = node.contentDescription?.toString()?.trim().orEmpty()
            val label = t.ifBlank { d }
            if (label.isNotBlank() && label.length <= 60) {
                val tag = buildString {
                    append(label)
                    if (node.isClickable) append(" [btn]")
                    if (node.isEditable) append(" [input]")
                }
                if (tag !in items) items.add(tag)
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return "Foreground app: $pkg | Visible elements: ${items.joinToString(", ")}"
    }

    private fun findFirstNode(
        root: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 240) {
            val node = queue.removeFirst()
            visited++
            if (predicate(node)) return node
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    companion object {
        @Volatile
        var instance: UltronAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _activePackageName = MutableStateFlow("")
        val activePackageName: StateFlow<String> = _activePackageName.asStateFlow()
    }
}
