package com.example.ui.apps

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserApp(viewModel: JiskiiViewModel) {
    val context = LocalContext.current
    val shell = LocalJiskiiColors.current
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    var urlInput by remember { mutableStateOf("https://duckduckgo.com") }
    var currentTitle by remember { mutableStateOf("New Tab") }
    var progress by remember { mutableIntStateOf(100) }
    var desktopMode by remember { mutableStateOf(false) }
    var showConsole by remember { mutableStateOf(false) }
    val consoleLogs = remember { mutableStateListOf<String>() }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = false
            settings.allowFileAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    if (url != null) urlInput = url
                    currentTitle = view?.title ?: "Page"
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress = newProgress
                }

                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    if (consoleMessage != null) {
                        consoleLogs.add("[${consoleMessage.messageLevel()}] ${consoleMessage.message()}")
                        if (consoleLogs.size > 80) consoleLogs.removeAt(0)
                    }
                    return true
                }
            }
            loadUrl("https://duckduckgo.com")
        }
    }

    DisposableEffect(Unit) {
        onDispose { webView.destroy() }
    }

    fun navigateTo(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val dest = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=${trimmed.replace(" ", "+")}"
        }
        urlInput = dest
        webView.loadUrl(dest)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // Navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { if (webView.canGoBack()) webView.goBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { if (webView.canGoForward()) webView.goForward() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.cd_forward), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webView.reload() }) {
                Icon(Icons.Rounded.Refresh, stringResource(R.string.cd_reload), modifier = Modifier.size(18.dp))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                BasicTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    cursorBrush = SolidColor(shell.accent),
                    textStyle = TextStyle(
                        fontFamily = MonoFontFamily,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigateTo(urlInput) }),
                    modifier = Modifier.fillMaxWidth().testTag("browser_url_input"),
                )
            }
            IconButton(
                onClick = {
                    viewModel.addBookmark(currentTitle.take(24), urlInput)
                    viewModel.showToast("Bookmarked")
                },
            ) {
                Icon(Icons.Rounded.BookmarkAdd, "Bookmark page", tint = shell.accent, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    desktopMode = !desktopMode
                    webView.settings.userAgentString = if (desktopMode) {
                        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36"
                    } else null
                    webView.settings.useWideViewPort = desktopMode
                    webView.settings.loadWithOverviewMode = desktopMode
                    webView.reload()
                },
            ) {
                Icon(
                    if (desktopMode) Icons.Rounded.Computer else Icons.Rounded.Smartphone,
                    "Toggle desktop user agent",
                    tint = if (desktopMode) shell.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = { showConsole = !showConsole }) {
                Icon(
                    Icons.Rounded.BugReport,
                    "Toggle DevTools console",
                    tint = if (showConsole) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Bookmarks bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            bookmarks.forEach { bm ->
                Text(
                    text = bm.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .clickable { navigateTo(bm.url) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = shell.accent,
            )
        }

        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )

        if (showConsole) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(Color(0xFF050A12))
                    .padding(8.dp),
            ) {
                Text(
                    text = "DevTools Console (${consoleLogs.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF10B981),
                )
                Spacer(Modifier.height(4.dp))
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (consoleLogs.isEmpty()) {
                        item {
                            Text("No console logs captured yet.", fontFamily = MonoFontFamily, fontSize = 10.sp, color = Color(0xFF64748B))
                        }
                    } else {
                        items(consoleLogs) { msg ->
                            Text(msg, fontFamily = MonoFontFamily, fontSize = 10.sp, color = Color(0xFFCBD5E1))
                        }
                    }
                }
            }
        }
    }
}
