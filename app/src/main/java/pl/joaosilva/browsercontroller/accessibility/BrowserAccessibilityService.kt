package pl.joaosilva.browsercontroller.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Controls OTHER browsers (Chrome, Firefox...) via Accessibility.
 *
 * The user must enable this service manually:
 * Settings > Accessibility > Installed apps > Browser Controller.
 * Nothing here runs on its own: actions happen only when the app calls them.
 */
class BrowserAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Skeleton: no event handling yet. Later: track the foreground browser/package.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** Swipe up = scroll page down. Returns false if the gesture could not be dispatched. */
    fun scrollDown(): Boolean = swipe(fromYFraction = 0.75f, toYFraction = 0.35f)

    fun scrollUp(): Boolean = swipe(fromYFraction = 0.35f, toYFraction = 0.75f)

    /** Finds a visible node containing [text] and clicks it (or its clickable parent). */
    fun clickByText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val matches = root.findAccessibilityNodeInfosByText(text)
        for (node in matches) {
            var target: AccessibilityNodeInfo? = node
            while (target != null && !target.isClickable) target = target.parent
            if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        }
        return false
    }

    fun tapAt(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun visibleBounds(): Rect? {
        val root = rootInActiveWindow ?: return null
        return Rect().also { root.getBoundsInScreen(it) }
    }

    private fun swipe(fromYFraction: Float, toYFraction: Float): Boolean {
        val bounds = visibleBounds() ?: return false
        val x = bounds.centerX().toFloat()
        val path = Path().apply {
            moveTo(x, bounds.top + bounds.height() * fromYFraction)
            lineTo(x, bounds.top + bounds.height() * toYFraction)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile
        var instance: BrowserAccessibilityService? = null
            private set

        val isRunning: Boolean get() = instance != null
    }
}
