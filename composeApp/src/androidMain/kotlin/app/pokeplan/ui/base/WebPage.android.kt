package app.pokeplan.ui.base

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal actual fun WebPage(state: BrowserState, modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.setGeolocationEnabled(false)
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val address = request.url.toString()
                        if (request.url.scheme == "https") return false
                        if (request.url.scheme == "http") view.loadUrl(RecipeClient.fetchAddress(address))
                        return true
                    }

                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                        if (url.startsWith("https://")) state.arrived(url)
                    }

                    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                        if (url.startsWith("https://")) state.arrived(url)
                    }
                }
                val view = this
                state.goBack = { view.canGoBack().also { if (it) view.goBack() } }
            }
        },
        update = { view ->
            state.requested?.let { address ->
                state.requested = null
                view.loadUrl(address)
            }
        },
        onRelease = { view ->
            state.goBack = { false }
            view.stopLoading()
            view.clearCache(true)
            view.clearHistory()
            CookieManager.getInstance().removeAllCookies(null)
            WebStorage.getInstance().deleteAllData()
            view.destroy()
        },
    )
}
