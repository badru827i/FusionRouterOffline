package com.badru827i.fusionrouter

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private val ioExecutor = Executors.newSingleThreadExecutor()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = false
            settings.allowFileAccessFromFileURLs = false
            settings.allowUniversalAccessFromFileURLs = false
            settings.setSupportMultipleWindows(false)
            settings.javaScriptCanOpenWindowsAutomatically = false
            addJavascriptInterface(LocalRouterBridge(), "FusionNative")
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return true
                    return uri.scheme != "file" ||
                        uri.path?.startsWith("/android_asset/") != true
                }
            }
            loadUrl("file:///android_asset/index.html")
        }
        setContentView(webView)
    }

    private inner class LocalRouterBridge {
        @JavascriptInterface
        fun checkHealth(host: String, port: Int, requestId: String) {
            if (host !in setOf("localhost", "127.0.0.1", "::1") ||
                port !in 1..65535 ||
                requestId.length > 64 ||
                !requestId.matches(Regex("[A-Za-z0-9_-]+"))
            ) {
                sendResult(requestId, JSONObject()
                    .put("ok", false)
                    .put("message", "Only localhost, 127.0.0.1 or ::1 is allowed.")
                    .toString())
                return
            }

            ioExecutor.execute {
                val result = try {
                    val address = if (host == "::1") "[::1]" else host
                    val connection = URL("http://$address:$port/health")
                        .openConnection() as HttpURLConnection
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 2500
                    connection.readTimeout = 2500
                    connection.instanceFollowRedirects = false
                    connection.useCaches = false
                    try {
                        val code = connection.responseCode
                        JSONObject()
                            .put("ok", code in 200..299)
                            .put("status", code)
                            .put("message", if (code in 200..299) {
                                "Local service responded successfully."
                            } else {
                                "Local service returned HTTP $code."
                            })
                            .toString()
                    } finally {
                        connection.disconnect()
                    }
                } catch (error: Exception) {
                    JSONObject()
                        .put("ok", false)
                        .put("message", error.message ?: "Local service is unavailable.")
                        .toString()
                }
                sendResult(requestId, result)
            }
        }
    }

    private fun sendResult(requestId: String, json: String) {
        runOnUiThread {
            if (::webView.isInitialized && !isFinishing) {
                webView.evaluateJavascript(
                    "window.onNativeHealthResult?.(" +
                        JSONObject.quote(requestId) + "," +
                        JSONObject.quote(json) + ");",
                    null
                )
            }
        }
    }

    @Deprecated("Deprecated in Android API; retained for older device back navigation")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        ioExecutor.shutdownNow()
        if (::webView.isInitialized) {
            webView.apply {
                removeJavascriptInterface("FusionNative")
                stopLoading()
                loadUrl("about:blank")
                removeAllViews()
                destroy()
            }
        }
        super.onDestroy()
    }
}
