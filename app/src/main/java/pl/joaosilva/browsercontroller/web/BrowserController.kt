package pl.joaosilva.browsercontroller.web

import android.webkit.WebView

/**
 * Controls the in-app WebView by injecting small JavaScript snippets.
 * Every action reports back through [onLog] so the UI can show what happened.
 */
class BrowserController(
    private val webView: WebView,
    private val onLog: (String) -> Unit
) {
    fun load(url: String) {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        onLog("Load: $normalized")
        webView.loadUrl(normalized)
    }

    fun scrollDown(pixels: Int = 600) = runJs(
        "window.scrollBy({top: $pixels, behavior: 'smooth'}); 'scrolled down $pixels px, y=' + window.scrollY",
        "Scroll down"
    )

    fun scrollUp(pixels: Int = 600) = runJs(
        "window.scrollBy({top: -$pixels, behavior: 'smooth'}); 'scrolled up $pixels px, y=' + window.scrollY",
        "Scroll up"
    )

    fun scrollToTop() = runJs(
        "window.scrollTo({top: 0, behavior: 'smooth'}); 'top'",
        "Scroll to top"
    )

    fun scrollToBottom() = runJs(
        "window.scrollTo({top: document.body.scrollHeight, behavior: 'smooth'}); 'bottom, h=' + document.body.scrollHeight",
        "Scroll to bottom"
    )

    /** Clicks the first visible link/button whose text contains [text] (case-insensitive). */
    fun clickByText(text: String) {
        val safe = text.replace("\\", "\\\\").replace("'", "\\'")
        runJs(
            """
            (function(){
              var needle = '$safe'.toLowerCase();
              var els = document.querySelectorAll('a, button, input[type=submit], input[type=button], [role=button]');
              for (var i = 0; i < els.length; i++) {
                var label = (els[i].innerText || els[i].value || '').trim().toLowerCase();
                if (label.indexOf(needle) !== -1) { els[i].scrollIntoView({block:'center'}); els[i].click(); return 'clicked: ' + label; }
              }
              return 'not found: $safe';
            })()
            """.trimIndent(),
            "Click text \"$text\""
        )
    }

    /** Clicks the first element matching a CSS selector, e.g. "#accept" or ".cookie button". */
    fun clickBySelector(selector: String) {
        val safe = selector.replace("\\", "\\\\").replace("'", "\\'")
        runJs(
            """
            (function(){
              var el = document.querySelector('$safe');
              if (!el) return 'not found: $safe';
              el.scrollIntoView({block:'center'}); el.click();
              return 'clicked selector: $safe';
            })()
            """.trimIndent(),
            "Click selector \"$selector\""
        )
    }

    /** Synthetic tap at viewport coordinates (CSS pixels). */
    fun clickAt(x: Int, y: Int) = runJs(
        """
        (function(){
          var el = document.elementFromPoint($x, $y);
          if (!el) return 'no element at $x,$y';
          el.click();
          return 'clicked at $x,$y: ' + (el.tagName || '');
        })()
        """.trimIndent(),
        "Tap ($x, $y)"
    )

    fun pageInfo() = runJs(
        "'title=' + document.title + ' | url=' + location.href + ' | y=' + window.scrollY + '/' + document.body.scrollHeight",
        "Page info"
    )


    /** Returns the page's visible text (document.body.innerText), unquoted. */
    fun visibleText(onResult: (String) -> Unit) {
        webView.evaluateJavascript(
            "(function(){ return document.body ? document.body.innerText : ''; })()"
        ) { result ->
            val raw = result?.trim() ?: ""
            val unquoted = if (raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) {
                raw.substring(1, raw.length - 1)
                    .replace("\\n", "\n")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
            } else raw
            onResult(unquoted)
        }
    }

    private fun runJs(script: String, label: String) {
        webView.evaluateJavascript(script) { result ->
            onLog("$label -> ${result?.trim('"') ?: "no result"}")
        }
    }
}
