package com.example.ui.apps

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.JiskiiCredits

class JiskiiJsBridge(
    private val onToast: (String) -> Unit,
) {
    @JavascriptInterface
    fun toast(message: String) {
        onToast(message.take(120))
    }

    @JavascriptInterface
    fun getOsVersion(): String = "${JiskiiCredits.PROJECT_NAME} ${JiskiiCredits.VERSION}"
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlRunnerApp(
    htmlContent: String,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val webView = remember(htmlContent) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.parseColor("#0B1120"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            addJavascriptInterface(JiskiiJsBridge(onToast), "jiskii")
            loadDataWithBaseURL("https://jiskii.local/", htmlContent, "text/html", "UTF-8", null)
        }
    }

    DisposableEffect(webView) {
        onDispose { webView.destroy() }
    }

    AndroidView(
        factory = { webView },
        modifier = Modifier.fillMaxSize().background(Color(0xFF0B1120)),
    )
}
