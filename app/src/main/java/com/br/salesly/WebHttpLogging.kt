package com.br.salesly

import android.util.Log
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

/** Relays API requests made inside the WebView to the same Logcat tag as native requests. */
internal object WebHttpLogging {
    fun install(webView: WebView) {
        if (!BuildConfig.DEBUG ||
            !WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) ||
            !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return

        val origin = setOf("https://salesly.com.br")
        WebViewCompat.addWebMessageListener(webView, "saleslyHttpLog", origin) {
                _, message, sourceOrigin, isMainFrame, _ ->
            if (!isMainFrame || sourceOrigin.toString() != "https://salesly.com.br") return@addWebMessageListener
            val event = runCatching { JSONObject(message.data ?: "") }.getOrNull() ?: return@addWebMessageListener
            val method = event.optString("method").takeIf { it.matches(Regex("[A-Z]{3,7}")) } ?: return@addWebMessageListener
            val path = event.optString("path").takeIf { it.startsWith("/") && it.length <= 300 } ?: return@addWebMessageListener
            val duration = event.optLong("duration").coerceIn(0, 120_000)
            val summary = "WebView <-- $method $path " +
                (if (event.has("status")) "HTTP ${event.optInt("status")}" else event.optString("error", "NetworkError")) +
                " ($duration ms)"
            if (event.optInt("status") in 200..299) Log.d("SaleslyHttp", summary)
            else Log.e("SaleslyHttp", summary)
        }
        WebViewCompat.addDocumentStartJavaScript(webView, SCRIPT, origin)
    }

    private val SCRIPT = """
        (function() {
          if (window.__saleslyHttpLogging) return;
          window.__saleslyHttpLogging = true;
          function apiPath(url) {
            try {
              var value = new URL(url, location.href);
              if (value.hostname === 'saleslybackend-production.up.railway.app') return value.pathname;
              if (value.origin === location.origin && value.pathname.startsWith('/api/')) return value.pathname;
            } catch (_) {}
            return null;
          }
          function report(method, path, status, started) {
            if (!path) return;
            var event = { method: method, path: path, duration: Math.round(performance.now() - started) };
            if (status) event.status = status;
            else event.error = 'NetworkError';
            try { saleslyHttpLog.postMessage(JSON.stringify(event)); } catch (_) {}
          }
          var nativeOpen = XMLHttpRequest.prototype.open;
          var nativeSend = XMLHttpRequest.prototype.send;
          XMLHttpRequest.prototype.open = function(method, url) {
            this.__saleslyHttp = { method: String(method).toUpperCase(), path: apiPath(url) };
            return nativeOpen.apply(this, arguments);
          };
          XMLHttpRequest.prototype.send = function() {
            var request = this.__saleslyHttp;
            if (request && request.path) {
              var started = performance.now();
              this.addEventListener('loadend', function() {
                report(request.method, request.path, this.status, started);
              }, { once: true });
            }
            return nativeSend.apply(this, arguments);
          };
          if (window.fetch) {
            var nativeFetch = window.fetch;
            window.fetch = function(input, init) {
              var path = apiPath(typeof input === 'string' || input instanceof URL ? input : input.url);
              var method = String((init && init.method) || (input && input.method) || 'GET').toUpperCase();
              var started = performance.now();
              return nativeFetch.apply(this, arguments).then(function(response) {
                report(method, path, response.status, started);
                return response;
              }, function(error) {
                report(method, path, 0, started);
                throw error;
              });
            };
          }
        })();
    """.trimIndent()
}
