// Shows how a web page behaves inside an Android WebView left at its default settings, where
// WebSettings.setSupportMultipleWindows is false. The screen keeps two things in view for a screenshot:
// every address the WebView goes to, and every line the page writes to the console.

package com.prabhat.aiconnectprobe

import android.os.Bundle
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

// The origin the probe page is given, so its scripts run as a page of the web does.
private const val PROBE_ORIGIN = "https://probe.example/"

// How many of the last lines stay on screen.
private const val SHOWN_LINES = 8

// A page that does what AI Connect's sign in does on the visitor's click: it opens an empty named popup,
// then says what the browser handed back and whether the page is still there a second later.
private val PROBE_PAGE = """
    <!doctype html>
    <meta name="viewport" content="width=device-width">
    <button id="open" style="font-size:16px;padding:12px">
      window.open('', 'aiconnect-sign-in', 'popup,width=520,height=720')
    </button>
    <pre id="out" style="white-space:pre-wrap"></pre>
    <script>
      const out = document.getElementById('out');
      const say = (line) => { out.textContent += line + '\n'; console.log(line); };
      say(navigator.userAgent);
      document.getElementById('open').onclick = () => {
        const opened = window.open('', 'aiconnect-sign-in', 'popup,width=520,height=720');
        const what = opened === null ? 'null' : opened === window ? "the page's own window" : 'another window';
        say('window.open returned ' + what);
        setTimeout(() => say('1 s later the page is still on ' + location.href), 1000);
      };
    </script>
""".trimIndent()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Lets chrome://inspect on the computer open the page's DevTools.
        WebView.setWebContentsDebuggingEnabled(true)
        // `adb shell am start -n com.prabhat.aiconnectprobe/.MainActivity --es url <address>` opens that page.
        val firstUrl = intent.getStringExtra("url")
        setContent {
            MaterialTheme {
                ProbeScreen(firstUrl)
            }
        }
    }
}

@Composable
private fun ProbeScreen(firstUrl: String?) {
    val lines = remember { mutableStateListOf<String>() }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val loadProbe = { webView?.loadDataWithBaseURL(PROBE_ORIGIN, PROBE_PAGE, "text/html", "utf-8", null) }

    BackHandler(enabled = webView?.canGoBack() == true) { webView?.goBack() }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Button(onClick = { loadProbe() }, modifier = Modifier.padding(horizontal = 8.dp)) { Text("Probe page") }
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { context ->
                WebView(context).apply {
                    // The two settings a page with scripts and storage needs. Every other setting keeps
                    // WebView's default, so supportMultipleWindows stays false.
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                            lines += "WebView is on $url"
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                            lines += "console: ${message.message()}"
                            return true
                        }
                    }
                    webView = this
                    if (firstUrl != null) loadUrl(firstUrl) else loadProbe()
                }
            },
        )
        Column(Modifier.padding(8.dp)) {
            lines.takeLast(SHOWN_LINES).forEach { line ->
                Text(line, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
        }
    }
}
