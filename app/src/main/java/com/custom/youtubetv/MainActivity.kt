package com.custom.youtubetv

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.webkit.*

class MainActivity : Activity() {
    private lateinit var webView: WebView

    private val adHosts = listOf(
        "doubleclick.net", "googleadservices.com", "googlesyndication.com",
        "googleads.g.doubleclick.net", "https://googlesyndication.com"
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            userAgentString = "Mozilla/5.0 (SMART-TV; Linux; Tizen 6.0) AppleWebKit/537.36 (KHTML, like Gecko) SamsungBrowser/4.0 Chrome/76.0.3809.146 TV Safari/537.36"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val url = request?.url?.toString() ?: ""
                if (adHosts.any { url.contains(it) }) {
                    return WebResourceResponse("text/plain", "utf-8", null)
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectAdBlocker()
            }
        }

        webView.loadUrl("https://youtube.com")
    }

    private fun injectAdBlocker() {
        val js = """
            (function() {
                if (window.adBlockerInstalled) return;
                window.adBlockerInstalled = true;

                const style = document.createElement('style');
                style.innerHTML = `
                    ytd-ad-slot-renderer, .ytp-ad-module, .ad-showing .ytp-ad-player-overlay,
                    ytlr-guide-entry-renderer[aria-label*="Shorts"], [data-item-type="shorts"] {
                        display: none !important;
                    }
                `;
                document.head.appendChild(style);

                setInterval(() => {
                    const adShowing = document.querySelector('.ad-showing');
                    const video = document.querySelector('video');
                    if (adShowing && video) {
                        video.muted = true;
                        if (isFinite(video.duration) && video.duration > 0) {
                            video.currentTime = video.duration - 0.1;
                        }
                        const skipBtn = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');
                        if (skipBtn) skipBtn.click();
                    }

                    const confirmBtn = document.querySelector('yt-confirm-dialog-renderer #confirm-button, ytlr-confirm-dialog-renderer [role="button"]');
                    if (confirmBtn && confirmBtn.offsetParent !== null) {
                        confirmBtn.click();
                    }
                }, 250);
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
