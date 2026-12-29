package com.example.ui.web

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.example.data.prefs.LiteSettings

@SuppressLint("SetJavaScriptEnabled")
fun createHardenedTelegramWebView(
    context: Context,
    settings: LiteSettings,
    onProgressChanged: (Int) -> Unit,
    onErrorChanged: (String?) -> Unit,
    onFileChooser: (ValueCallback<Array<Uri>>, Intent) -> Boolean
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(this, true)

        with(this.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            textZoom = settings.textZoomPercent
            blockNetworkImage = settings.blockImages
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = true

            // Security hardening
            allowFileAccess = false
            allowContentAccess = true // Required for zero-permission photo/document uploads
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
        }

        isHorizontalScrollBarEnabled = false
        overScrollMode = WebView.OVER_SCROLL_NEVER

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                val host = uri.host?.lowercase() ?: ""

                // Keep Telegram Web pages inside the WebView
                if ((scheme == "https" || scheme == "http") &&
                    (host == "web.telegram.org" || host.endsWith(".telegram.org"))
                ) {
                    if (scheme == "http") {
                        view?.loadUrl(uri.buildUpon().scheme("https").build().toString())
                        return true
                    }
                    return false
                }

                // Open external links & tg:// safely outside the WebView to save RAM
                return runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                }.getOrDefault(true)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                onErrorChanged(null)
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (view != null) {
                    WebEcoInjector.applyEcoStyles(
                        webView = view,
                        disableAnimations = currentSettingsRef(view)?.disableAnimations ?: settings.disableAnimations,
                        amoledBlack = currentSettingsRef(view)?.amoledBlack ?: settings.amoledBlack
                    )
                }
                CookieManager.getInstance().flush()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Не вдалося завантажити web.telegram.org"
                    onErrorChanged(desc)
                }
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(newProgress)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                if (filePathCallback == null) return false
                val intent = runCatching {
                    fileChooserParams?.createIntent()
                }.getOrNull() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
                return onFileChooser(filePathCallback, intent)
            }
        }

        setDownloadListener(
            DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                if (url.startsWith("https://")) {
                    runCatching {
                        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                        val request = DownloadManager.Request(Uri.parse(url)).apply {
                            setMimeType(mimeType)
                            addRequestHeader("User-Agent", userAgent)
                            val cookies = CookieManager.getInstance().getCookie(url)
                            if (!cookies.isNullOrBlank()) {
                                addRequestHeader("cookie", cookies)
                            }
                            setTitle(fileName)
                            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                        }
                        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        dm.enqueue(request)
                        Toast.makeText(context, "Завантаження: $fileName", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(context, "Не вдалося почати завантаження", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

private val webSettingsTagKey = 0x7F0A9991

fun WebView.storeEcoSettings(settings: LiteSettings) {
    setTag(webSettingsTagKey, settings)
}

private fun currentSettingsRef(view: WebView): LiteSettings? {
    return view.getTag(webSettingsTagKey) as? LiteSettings
}

fun formatBytesShort(bytes: Long): String {
    if (bytes < 1024L) return "$bytes Б"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.1f КБ", kb)
    return String.format("%.2f МБ", kb / 1024.0)
}
