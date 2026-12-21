package pl.joaosilva.browsercontroller.accessibility

import android.content.Context
import android.view.accessibility.AccessibilityNodeInfo
import java.security.MessageDigest

/** User settings for the Muse tab monitor, stored in SharedPreferences. */
data class MonitorSettings(
    val monitorEnabled: Boolean = true,
    val notifyOnFinished: Boolean = true,
    val autoScrollOnFinished: Boolean = false
) {
    companion object {
        private const val PREFS = "muse_monitor"

        fun load(context: Context): MonitorSettings {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return MonitorSettings(
                monitorEnabled = prefs.getBoolean("enabled", true),
                notifyOnFinished = prefs.getBoolean("notify", true),
                autoScrollOnFinished = prefs.getBoolean("autoscroll", false)
            )
        }

        fun save(context: Context, settings: MonitorSettings) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", settings.monitorEnabled)
                .putBoolean("notify", settings.notifyOnFinished)
                .putBoolean("autoscroll", settings.autoScrollOnFinished)
                .apply()
        }
    }
}

/** Live state of the Muse tab monitor, read by the UI. */
data class MuseMonitorState(
    val status: String = "Off",
    val url: String? = null,
    val lastChangeAt: Long = 0L,
    val lastFinishedAt: Long = 0L,
    val lastNewText: String = "",
    val events: List<String> = emptyList()
)

/**
 * Detects the Chrome tab showing muse.ai and snapshots its visible text.
 *
 * Android only exposes the ACTIVE window to accessibility services, so this
 * works while Chrome is in the foreground. When Chrome leaves the foreground
 * the monitor reports that instead of guessing.
 */
object MuseTabMonitor {

    val chromePackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary"
    )

    private val urlBarIds = listOf(
        "com.android.chrome:id/url_bar",
        "com.chrome.beta:id/url_bar",
        "com.chrome.dev:id/url_bar",
        "com.chrome.canary:id/url_bar"
    )

    data class Snapshot(
        val url: String?,
        val lines: List<String>,
        val hash: String
    )

    fun isChrome(packageName: String?): Boolean = packageName in chromePackages

    fun isMuseUrl(url: String?): Boolean =
        url?.contains("muse.ai", ignoreCase = true) == true

    fun snapshot(root: AccessibilityNodeInfo): Snapshot {
        val lines = extractLines(root)
        return Snapshot(
            url = extractUrl(root),
            lines = lines,
            hash = sha256(lines.joinToString("\n"))
        )
    }

    /** True when the snapshot looks like the muse.ai tab (URL bar or page text). */
    fun looksLikeMuseTab(snapshot: Snapshot): Boolean =
        isMuseUrl(snapshot.url) ||
            snapshot.lines.any { it.contains("muse.ai", ignoreCase = true) }

    /** Lines present in [new] that were not in [old] — the freshly appeared text. */
    fun newLines(old: List<String>, new: List<String>): List<String> {
        val oldSet = old.toHashSet()
        return new.filter { it !in oldSet }
    }

    private fun extractUrl(root: AccessibilityNodeInfo): String? {
        for (id in urlBarIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            val text = nodes.firstOrNull()?.text?.toString()?.trim()
            if (!text.isNullOrEmpty()) return text
        }
        return null
    }

    private fun extractLines(root: AccessibilityNodeInfo, maxNodes: Int = 500): List<String> {
        val lines = mutableListOf<String>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        var visited = 0
        while (stack.isNotEmpty() && visited < maxNodes) {
            val node = stack.removeLast()
            visited++
            val text = node.text?.toString()?.trim()
            if (!text.isNullOrEmpty() && lines.lastOrNull() != text) lines.add(text)
            val description = node.contentDescription?.toString()?.trim()
            if (!description.isNullOrEmpty() && lines.lastOrNull() != description) {
                lines.add(description)
            }
            for (i in node.childCount - 1 downTo 0) {
                node.getChild(i)?.let { stack.add(it) }
            }
        }
        return lines
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
