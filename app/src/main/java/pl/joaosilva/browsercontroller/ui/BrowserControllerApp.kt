package pl.joaosilva.browsercontroller.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.joaosilva.browsercontroller.accessibility.BrowserAccessibilityService
import pl.joaosilva.browsercontroller.accessibility.MonitorSettings
import pl.joaosilva.browsercontroller.accessibility.MuseMonitorState
import pl.joaosilva.browsercontroller.monitor.MonitorNotifier
import pl.joaosilva.browsercontroller.web.BrowserController
import pl.joaosilva.browsercontroller.web.demoScript
import pl.joaosilva.browsercontroller.web.runScript

@Composable
fun BrowserControllerApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val log = remember { mutableStateListOf<String>() }
    fun addLog(message: String) {
        log.add(0, message)
        if (log.size > 60) log.removeAt(log.lastIndex)
    }

    var url by remember { mutableStateOf("https://muse.ai") }
    var clickText by remember { mutableStateOf("More information") }
    var clickSelector by remember { mutableStateOf("a") }
    var autoScroll by remember { mutableStateOf(false) }
    var controller by remember { mutableStateOf<BrowserController?>(null) }
    var scriptJob by remember { mutableStateOf<Job?>(null) }

    // --- Muse tab monitor state ---
    var settings by remember { mutableStateOf(MonitorSettings.load(context)) }
    var monitorState by remember { mutableStateOf(MuseMonitorState()) }
    var webMonitor by remember { mutableStateOf(false) }

    fun saveSettings(updated: MonitorSettings) {
        settings = updated
        MonitorSettings.save(context, updated)
    }

    LaunchedEffect(autoScroll, controller) {
        if (autoScroll) {
            addLog("Auto-scroll ON (every 2s)")
            while (true) {
                controller?.scrollDown(500)
                delay(2000)
            }
        }
    }

    // Poll the accessibility service state once a second for the monitor card.
    LaunchedEffect(Unit) {
        while (true) {
            monitorState = BrowserAccessibilityService.monitorState
            delay(1000)
        }
    }

    // WebView fallback monitor: poll muse.ai text, detect changes, then quiet = finished.
    LaunchedEffect(webMonitor, controller) {
        if (!webMonitor) return@LaunchedEffect
        val c = controller ?: return@LaunchedEffect
        c.load("https://muse.ai")
        addLog("WebView monitor ON: watching muse.ai in-app")
        var lastText = ""
        var quietCycles = 0
        var sawChange = false
        while (true) {
            delay(2000)
            var current = ""
            c.visibleText { current = it }
            delay(300)
            if (current.isEmpty() || current == lastText) {
                if (sawChange) {
                    quietCycles++
                    if (quietCycles >= 2) {
                        sawChange = false
                        quietCycles = 0
                        val excerpt = current.lines().lastOrNull { it.isNotBlank() } ?: ""
                        addLog("WebView monitor: Muse reply finished — $excerpt")
                        if (settings.notifyOnFinished) {
                            MonitorNotifier.notifyReplyFinished(context, excerpt)
                        }
                        if (settings.autoScrollOnFinished) c.scrollToBottom()
                    }
                }
            } else {
                val appeared = current.lines().filter { it.isNotBlank() && it !in lastText }
                lastText = current
                sawChange = true
                quietCycles = 0
                addLog("WebView monitor: new text — ${appeared.takeLast(2).joinToString(" ")}")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Browser Controller")

        // ---------- Muse tab monitor (Chrome) ----------
        Text("Muse tab monitor — Chrome / muse.ai")
        Text(
            "Accessibility service: " +
                if (BrowserAccessibilityService.isRunning) "ON" else "OFF (enable it below)"
        )
        Text("Status: ${monitorState.status}")
        monitorState.url?.let { Text("Tab URL: $it") }
        if (monitorState.lastChangeAt > 0) {
            Text("Last text change: ${formatTime(monitorState.lastChangeAt)}")
        }
        if (monitorState.lastFinishedAt > 0) {
            Text("Last reply finished: ${formatTime(monitorState.lastFinishedAt)}")
        }
        if (monitorState.lastNewText.isNotBlank()) {
            Text("Latest new text: ${monitorState.lastNewText}")
        }
        monitorState.events.take(3).forEach { Text("• $it") }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Monitor Chrome muse.ai tab", modifier = Modifier.weight(1f))
            Switch(
                checked = settings.monitorEnabled,
                onCheckedChange = { saveSettings(settings.copy(monitorEnabled = it)) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Notify when Muse finishes", modifier = Modifier.weight(1f))
            Switch(
                checked = settings.notifyOnFinished,
                onCheckedChange = { saveSettings(settings.copy(notifyOnFinished = it)) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Auto-scroll when Muse finishes", modifier = Modifier.weight(1f))
            Switch(
                checked = settings.autoScrollOnFinished,
                onCheckedChange = { saveSettings(settings.copy(autoScrollOnFinished = it)) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Monitor muse.ai in this app (WebView)", modifier = Modifier.weight(1f))
            Switch(checked = webMonitor, onCheckedChange = { webMonitor = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }) { Text("Accessibility settings") }
            OutlinedButton(onClick = {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://muse.ai"))
                        .setPackage("com.android.chrome")
                )
            }) { Text("Open muse.ai in Chrome") }
        }
        Text(
            "Note: Android lets the monitor read Chrome only while Chrome is in " +
                "the foreground. The WebView monitor above keeps working inside this app."
        )

        HorizontalDivider()

        // ---------- WebView control ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("URL") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { controller?.load(url) }) { Text("Load") }
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth().height(300.dp),
            factory = { ctx ->
                WebView(ctx).apply {
                    webViewClient = WebViewClient()
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    controller = BrowserController(this) { addLog(it) }
                    loadUrl(url)
                }
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { controller?.scrollDown() }) { Text("Scroll down") }
            Button(onClick = { controller?.scrollUp() }) { Text("Scroll up") }
            OutlinedButton(onClick = { controller?.scrollToBottom() }) { Text("Bottom") }
            OutlinedButton(onClick = { controller?.pageInfo() }) { Text("Info") }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = clickText,
                onValueChange = { clickText = it },
                label = { Text("Click text") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { controller?.clickByText(clickText) }) { Text("Click") }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = clickSelector,
                onValueChange = { clickSelector = it },
                label = { Text("CSS selector") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { controller?.clickBySelector(clickSelector) }) { Text("Click") }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Auto-scroll", modifier = Modifier.weight(1f))
            Switch(checked = autoScroll, onCheckedChange = { autoScroll = it })
            Button(onClick = {
                val c = controller ?: return@Button
                scriptJob?.cancel()
                scriptJob = scope.launch { runScript(c, demoScript) { addLog(it) } }
            }) { Text("Run demo script") }
            OutlinedButton(onClick = { scriptJob?.cancel(); addLog("Script stopped") }) { Text("Stop") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val service = BrowserAccessibilityService.instance
                if (service == null) addLog("Accessibility service is OFF - enable it in Settings")
                else addLog("External scroll down -> ${service.scrollDown()}")
            }) { Text("Scroll other browser") }
        }

        Text("Log")
        LazyColumn(modifier = Modifier.fillMaxWidth().height(220.dp)) {
            items(log) { line -> Text(line) }
        }
    }
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(millis))
