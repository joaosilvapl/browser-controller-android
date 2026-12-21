package pl.joaosilva.browsercontroller.ui

import android.content.Intent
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
import androidx.compose.material3.Button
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.joaosilva.browsercontroller.accessibility.BrowserAccessibilityService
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

    var url by remember { mutableStateOf("https://example.com") }
    var clickText by remember { mutableStateOf("More information") }
    var clickSelector by remember { mutableStateOf("a") }
    var autoScroll by remember { mutableStateOf(false) }
    var controller by remember { mutableStateOf<BrowserController?>(null) }
    var scriptJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(autoScroll, controller) {
        if (autoScroll) {
            addLog("Auto-scroll ON (every 2s)")
            while (true) {
                controller?.scrollDown(500)
                delay(2000)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Browser Controller")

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
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }) { Text("Accessibility settings") }
            OutlinedButton(onClick = {
                val service = BrowserAccessibilityService.instance
                if (service == null) addLog("Accessibility service is OFF - enable it in Settings")
                else addLog("External scroll down -> ${service.scrollDown()}")
            }) { Text("Scroll other browser") }
        }

        Text("Log")
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            items(log) { line -> Text(line) }
        }
    }
}
