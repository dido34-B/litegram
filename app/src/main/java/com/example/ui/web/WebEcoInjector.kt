package com.example.ui.web

import android.webkit.WebView

object WebEcoInjector {
    private const val STYLE_ID = "litegram-eco-style"

    fun applyEcoStyles(
        webView: WebView,
        disableAnimations: Boolean,
        amoledBlack: Boolean
    ) {
        val css = buildString {
            if (disableAnimations) {
                append(
                    """
                    *, *::before, *::after {
                        animation-duration: 0.001s !important;
                        animation-iteration-count: 1 !important;
                        transition-duration: 0.001s !important;
                        scroll-behavior: auto !important;
                        backdrop-filter: none !important;
                        -webkit-backdrop-filter: none !important;
                    }
                    """.trimIndent()
                )
            }
            if (amoledBlack) {
                append(
                    """
                    html, body, #root, #column-left, #column-center, #column-right,
                    .chats-container, .chat-list, .LeftColumn, .MiddleColumn,
                    .sidebar-header, .chat-background, .Transition, .MessageList,
                    .composer-wrapper, .chat-input-container, .bg-surface {
                        background-color: #000000 !important;
                        background-image: none !important;
                    }
                    :root, .night, .theme-dark {
                        --surface-color: #000000 !important;
                        --color-background: #000000 !important;
                        --color-background-secondary: #0a0d12 !important;
                        --color-chat-hover: #11161d !important;
                        --color-borders: #1c242e !important;
                    }
                    """.trimIndent()
                )
            }
        }

        val escapedCss = css
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", " ")

        val js = """
            (function() {
                var existing = document.getElementById('$STYLE_ID');
                if ('$escapedCss'.length === 0) {
                    if (existing) existing.remove();
                    return;
                }
                if (!existing) {
                    existing = document.createElement('style');
                    existing.id = '$STYLE_ID';
                    (document.head || document.documentElement).appendChild(existing);
                }
                existing.textContent = '$escapedCss';
            })();
        """.trimIndent()

        webView.evaluateJavascript(js, null)
    }
}
