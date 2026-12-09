package nz.eloque.foss_wallet.ui.screens.webview

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.viewinterop.AndroidView
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.readRawBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.charset
import kotlinx.coroutines.runBlocking
import nz.eloque.foss_wallet.ui.ImportEventsEffect
import nz.eloque.foss_wallet.ui.screens.wallet.WalletViewModel
import nz.eloque.foss_wallet.utils.PkpassMimeTypes
import java.io.ByteArrayInputStream
import java.io.Closeable

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebviewView(
    walletViewModel: WalletViewModel,
    url: String,
    onImported: () -> Unit,
    onOpenPass: (passId: String) -> Unit,
) {
    ImportEventsEffect(walletViewModel, onOpenPass, onImported = onImported)

    val client = remember(walletViewModel) { CustomWebViewClient(walletViewModel) }
    DisposableEffect(client) { onDispose { client.close() } }

    AndroidView(factory = {
        val webview = WebView(it)
        webview.apply {
            layoutParams =
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            webViewClient = client
        }

        webview.settings.userAgentString =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 18_7_2 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Mobile/15E148 Safari/604.1"
        webview.settings.javaScriptEnabled = true
        webview.loadUrl(url)
        webview
    })
}

class CustomWebViewClient(
    val walletViewModel: WalletViewModel,
) : WebViewClient(),
    Closeable {
    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?,
    ): WebResourceResponse? = interceptRequest(view, request)

    private val client = HttpClient(OkHttp)

    private val cookies = CookieManager.getInstance()

    override fun close() = client.close()

    private fun interceptRequest(
        webView: WebView?,
        request: WebResourceRequest?,
    ): WebResourceResponse? {
        // The WebView does not expose request bodies, so only a GET can be replayed. It loads everything else itself.
        if (request == null || request.method != "GET") return null
        return try {
            val url = request.url.toString()
            runBlocking {
                val response =
                    client.get(url) {
                        for (header in request.requestHeaders) {
                            if (header.key.startsWith("sec-ch-ua") || HttpHeaders.isUnsafe(header.key)) continue
                            // OkHttp only decompresses the body when it asked for compression itself
                            if (header.key.equals(HttpHeaders.AcceptEncoding, ignoreCase = true)) continue
                            header(header.key, header.value)
                        }
                        // The WebView adds its cookies only to requests it sends itself
                        cookies.getCookie(url)?.let { header(HttpHeaders.Cookie, it) }
                    }
                response.headers.getAll(HttpHeaders.SetCookie)?.forEach { cookies.setCookie(url, it) }
                val contentType = response.headers[HttpHeaders.ContentType]?.split(";")?.first()
                val body = response.readRawBytes()

                if (PkpassMimeTypes.contains(contentType)) {
                    handlePkPassResponse(body)
                } else {
                    val status = response.status
                    WebResourceResponse(
                        contentType,
                        response.charset()?.name() ?: "UTF-8",
                        status.value,
                        status.description.ifBlank { HttpStatusCode.fromValue(status.value).description },
                        response.headers
                            .entries()
                            .filter { (name, _) -> DROPPED_HEADERS.none { it.equals(name, ignoreCase = true) } }
                            .associate { (name, values) -> name to values.joinToString(", ") },
                        ByteArrayInputStream(body),
                    )
                }
            }
        } catch (_: Exception) {
            super.shouldInterceptRequest(webView, request)
        }
    }

    private fun handlePkPassResponse(body: ByteArray): WebResourceResponse {
        walletViewModel.import(body)
        return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream("".toByteArray()))
    }

    companion object {
        /** Response headers the WebView must not see again: they are passed separately or describe the raw transfer. */
        private val DROPPED_HEADERS =
            listOf(
                HttpHeaders.ContentType,
                HttpHeaders.ContentLength,
                HttpHeaders.ContentEncoding,
                HttpHeaders.TransferEncoding,
                HttpHeaders.SetCookie,
            )
    }
}
