package com.example.ui.apps

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BuiltInAppId
import com.example.ui.state.JiskiiViewModel

@Composable
fun AppContentHost(
    appId: String,
    viewModel: JiskiiViewModel,
    isDesktopMode: Boolean,
) {
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    when (appId) {
        BuiltInAppId.TERMINAL.id -> TerminalApp(viewModel = viewModel, isDesktopMode = isDesktopMode)
        BuiltInAppId.BROWSER.id -> BrowserApp(viewModel = viewModel)
        BuiltInAppId.FILES.id -> FileManagerApp(viewModel = viewModel, isDesktopMode = isDesktopMode)
        BuiltInAppId.MUSIC.id -> MusicApp(viewModel = viewModel)
        BuiltInAppId.CALCULATOR.id -> CalculatorApp()
        BuiltInAppId.HTML_BUILDER.id -> HtmlBuilderApp(viewModel = viewModel, isDesktopMode = isDesktopMode)
        BuiltInAppId.NETLAB.id -> NetLabApp(viewModel = viewModel)
        BuiltInAppId.SETTINGS.id -> SettingsApp(viewModel = viewModel)
        else -> {
            val customApp = allApps.firstOrNull { it.id == appId }
            if (customApp?.htmlContent != null) {
                HtmlRunnerApp(
                    htmlContent = customApp.htmlContent,
                    onToast = { viewModel.showToast(it) },
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("App unavailable: $appId")
                }
            }
        }
    }
}
