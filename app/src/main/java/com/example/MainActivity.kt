package com.example

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.LitePreferences
import com.example.data.prefs.LiteSettings
import com.example.ui.components.EcoBottomSheet
import com.example.ui.components.RamStats
import com.example.ui.theme.LiteGramTheme
import com.example.ui.theme.LocalLiteColors
import com.example.ui.web.WebEcoInjector
import com.example.ui.web.createHardenedTelegramWebView
import com.example.ui.web.formatBytesShort
import com.example.ui.web.storeEcoSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = (application as LiteGramApp).preferences

        setContent {
            val settings by prefs.settings.collectAsStateWithLifecycle()
            LiteGramTheme(
                themeMode = settings.themeMode,
                amoledBlack = settings.amoledBlack
            ) {
                LiteGramWebScreen(
                    prefs = prefs,
                    settings = settings
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }
}

@Composable
private fun LiteGramWebScreen(
    prefs: LitePreferences,
    settings: LiteSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var progress by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var showEcoSheet by remember { mutableStateOf(false) }
    var ramStats by remember { mutableStateOf(RamStats()) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@rememberLauncherForActivityResult

        if (result.resultCode != Activity.RESULT_OK || result.data == null) {
            callback.onReceiveValue(null)
            return@rememberLauncherForActivityResult
        }
        val data: Intent = result.data!!
        val clip = data.clipData
        val uris = if (clip != null && clip.itemCount > 0) {
            Array(clip.itemCount) { i -> clip.getItemAt(i).uri }
        } else {
            data.data?.let { arrayOf(it) }
        }
        callback.onReceiveValue(uris)
    }

    fun refreshRamStats() {
        scope.launch(Dispatchers.IO) {
            val rt = Runtime.getRuntime()
            val used = (rt.totalMemory() - rt.freeMemory()) / (1024f * 1024f)
            val max = rt.maxMemory() / (1024f * 1024f)
            val cacheBytes = dirSize(context.cacheDir)
            withContext(Dispatchers.Main) {
                ramStats = RamStats(usedHeapMb = used, maxHeapMb = max, cacheBytes = cacheBytes)
            }
        }
    }

    // Apply live WebSettings + Eco CSS whenever user toggles an Eco option
    LaunchedEffect(
        webViewRef,
        settings.disableAnimations,
        settings.amoledBlack,
        settings.blockImages,
        settings.textZoomPercent
    ) {
        val wv = webViewRef ?: return@LaunchedEffect
        wv.storeEcoSettings(settings)
        wv.settings.blockNetworkImage = settings.blockImages
        wv.settings.textZoom = settings.textZoomPercent
        WebEcoInjector.applyEcoStyles(
            webView = wv,
            disableAnimations = settings.disableAnimations,
            amoledBlack = settings.amoledBlack
        )
    }

    // Load engine URL when user switches Web K <-> Web A
    LaunchedEffect(webViewRef, settings.webEngine) {
        val wv = webViewRef ?: return@LaunchedEffect
        val targetUrl = settings.webEngine.url
        if (wv.url == null || !wv.url!!.startsWith(targetUrl)) {
            loadError = null
            wv.loadUrl(targetUrl)
        }
    }

    LaunchedEffect(showEcoSheet) {
        if (showEcoSheet) refreshRamStats()
    }

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().flush()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (!settings.fullScreenMode) {
                CompactTopBar(
                    engineLabel = settings.webEngine.label,
                    disableAnim = settings.disableAnimations,
                    onReload = {
                        loadError = null
                        webViewRef?.reload()
                    },
                    onOpenEco = { showEcoSheet = true }
                )
            }

            if (progress in 1..99 && loadError == null) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    factory = { ctx ->
                        createHardenedTelegramWebView(
                            context = ctx,
                            settings = settings,
                            onProgressChanged = { progress = it },
                            onErrorChanged = { loadError = it },
                            onFileChooser = { callback, intent ->
                                pendingFileCallback?.onReceiveValue(null)
                                pendingFileCallback = callback
                                runCatching {
                                    filePickerLauncher.launch(intent)
                                    true
                                }.getOrElse {
                                    pendingFileCallback = null
                                    callback.onReceiveValue(null)
                                    false
                                }
                            }
                        ).also { wv ->
                            wv.storeEcoSettings(settings)
                            wv.loadUrl(settings.webEngine.url)
                            webViewRef = wv
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("telegram_webview")
                )

                // Graceful error / offline overlay
                loadError?.let { errorText ->
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.offline_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$errorText\n${stringResource(R.string.offline_desc)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = {
                                    loadError = null
                                    webViewRef?.loadUrl(settings.webEngine.url)
                                },
                                modifier = Modifier.testTag("retry_webview_button")
                            ) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                }

                // Discrete floating Eco gear button when top bar is hidden
                if (settings.fullScreenMode) {
                    Surface(
                        onClick = { showEcoSheet = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 76.dp)
                            .size(48.dp)
                            .testTag("floating_eco_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_eco_menu),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEcoSheet) {
        EcoBottomSheet(
            settings = settings,
            stats = ramStats,
            onDismiss = { showEcoSheet = false },
            onEngineChange = prefs::setWebEngine,
            onDisableAnimationsChange = prefs::setDisableAnimations,
            onBlockImagesChange = prefs::setBlockImages,
            onAmoledBlackChange = prefs::setAmoledBlack,
            onFullScreenChange = prefs::setFullScreenMode,
            onTextZoomChange = prefs::setTextZoomPercent,
            onThemeModeChange = prefs::setThemeMode,
            onClearCache = {
                scope.launch {
                    val freed = withContext(Dispatchers.IO) {
                        val before = dirSize(context.cacheDir)
                        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                        before - dirSize(context.cacheDir)
                    }
                    webViewRef?.clearCache(true)
                    refreshRamStats()
                    snackbarHostState.showSnackbar("Очищено ${formatBytesShort(freed.coerceAtLeast(0L))}")
                }
            },
            onReload = {
                loadError = null
                webViewRef?.reload()
            },
            onResetSession = {
                webViewRef?.clearCache(true)
                webViewRef?.clearHistory()
                WebStorage.getInstance().deleteAllData()
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                loadError = null
                webViewRef?.loadUrl(settings.webEngine.url)
                scope.launch {
                    snackbarHostState.showSnackbar("Сесію скинуто")
                }
            }
        )
    }
}

@Composable
private fun CompactTopBar(
    engineLabel: String,
    disableAnim: Boolean,
    onReload: () -> Unit,
    onOpenEco: () -> Unit
) {
    val liteColors = LocalLiteColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LiteGram",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(
                        color = if (disableAnim) liteColors.ecoGoodContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (disableAnim) "$engineLabel · Еко" else engineLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (disableAnim) liteColors.ecoGood
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = onReload,
                modifier = Modifier.testTag("topbar_reload_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_reload),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onOpenEco,
                modifier = Modifier.testTag("topbar_eco_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_eco_menu),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun dirSize(dir: File): Long {
    if (!dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    return dir.listFiles()?.sumOf { dirSize(it) } ?: 0L
}
