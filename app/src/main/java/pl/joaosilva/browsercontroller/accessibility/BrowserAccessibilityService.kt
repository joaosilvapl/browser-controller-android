package pl.joaosilva.browsercontroller.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import pl.joaosilva.browsercontroller.monitor.MonitorNotifier

/**
 * Controls OTHER browsers (Chrome, Firefox...) via Accessibility, and
 * monitors the Chrome tab showing muse.ai.
 *
 * The user must enable this service manually:
 * Settings > Accessibility > Installed apps > Browser Controller.
 *
 * Muse monitoring: while Chrome is in the foreground and the active tab is
 * muse.ai, visible-text snapshots are diffed. When the text changes and then
 * stays quiet for [QUIET_MILLIS], Muse is treated as having finished a reply:
 * the event is logged, a notification is posted (if enabled), and the page is
 * scrolled down (if enabled). Nothing is sent to Muse by this service.
 */
class BrowserAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastSnapshot: MuseTabMonitor.Snapshot? = null
    private var pendingExcerpt: String = ""

    private val quietRunnable = Runnable { onReplyFinished() }

    override fun onServiceConnected() {
        instance = this
        updateState { it.copy(status = "Waiting for Chrome") }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val settings = MonitorSettings.load(this)
        if (!settings.monitorEnabled) {
            updateState { it.copy(status = "Off") }
            return
        }
        val packageName = event?.packageName?.toString()
        if (!MuseTabMonitor.isChrome(packageName)) {
            if (monitorState.status.startsWith("Watching")) {
                updateState { it.copy(status = "Chrome not in foreground") }
                handler.removeCallbacks(quietRunnable)
            }
            return
        }
        val root = rootInActiveWindow ?: return
        val snapshot = MuseTabMonitor.snapshot(root)
        if (!MuseTabMonitor.looksLikeMuseTab(snapshot)) {
            lastSnapshot = null
            updateState {
                it.copy(status = "Chrome open — muse.ai tab not active", url = snapshot.url)
            }
            return
        }
        if (snapshot.hash == lastSnapshot?.hash) return

        val appeared = MuseTabMonitor.newLines(lastSnapshot?.lines ?: emptyList(), snapshot.lines)
        lastSnapshot = snapshot
        if (appeared.isNotEmpty()) {
            pendingExcerpt = appeared.takeLast(3).joinToString(" ")
        }
        updateState {
            it.copy(
                status = "Watching muse.ai",
                url = snapshot.url,
                lastChangeAt = System.currentTimeMillis(),
                lastNewText = pendingExcerpt
            )
        }
        handler.removeCallbacks(quietRunnable)
        handler.postDelayed(quietRunnable, QUIET_MILLIS)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(quietRunnable)
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun onReplyFinished() {
        val settings = MonitorSettings.load(this)
        val excerpt = pendingExcerpt
        updateState {
            it.copy(
                lastFinishedAt = System.currentTimeMillis(),
                events = (listOf("Reply finished: $excerpt") + it.events).take(20)
            )
        }
        if (settings.notifyOnFinished) {
            MonitorNotifier.notifyReplyFinished(this, excerpt)
        }
        if (settings.autoScrollOnFinished) {
            scrollDown()
            handler.postDelayed({ scrollDown() }, 450)
        }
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
        private const val QUIET_MILLIS = 3000L

        @Volatile
        var instance: BrowserAccessibilityService? = null
            private set

        @Volatile
        var monitorState: MuseMonitorState = MuseMonitorState()
            private set

        val isRunning: Boolean get() = instance != null

        @Synchronized
        fun updateState(transform: (MuseMonitorState) -> MuseMonitorState) {
            monitorState = transform(monitorState)
        }
    }
}
