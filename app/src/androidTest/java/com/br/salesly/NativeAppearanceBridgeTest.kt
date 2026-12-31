package com.br.salesly

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.br.salesly.appearance.NativeAppearance
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeAppearanceBridgeTest {
    @Test fun restoresWebPreferenceAndObservesReactThemeChanges() {
        assumeTrue(WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER))
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val received = LinkedBlockingQueue<String>()
        val loaded = CountDownLatch(1)
        lateinit var view: WebView
        fun evaluate(script: String) {
            val done = CountDownLatch(1)
            instrumentation.runOnMainSync { view.evaluateJavascript(script) { done.countDown() } }
            assertTrue(done.await(10, TimeUnit.SECONDS))
        }
        instrumentation.runOnMainSync {
            view = WebView(instrumentation.targetContext)
            view.settings.javaScriptEnabled = true
            view.settings.domStorageEnabled = true
            WebViewCompat.addWebMessageListener(view, "saleslyAppearance", setOf("https://salesly.com.br")) {
                    _, message, origin, mainFrame, _ ->
                if (mainFrame && origin.toString() == "https://salesly.com.br")
                    NativeAppearance.parse(message.data.orEmpty())?.let(received::offer)
            }
            view.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) { loaded.countDown() }
            }
            view.loadDataWithBaseURL("https://salesly.com.br/app/settings/appearance",
                "<html><body>Theme bridge fixture</body></html>", "text/html", "UTF-8", null)
        }
        try {
            assertTrue(loaded.await(10, TimeUnit.SECONDS))
            evaluate("window.previousTheme = localStorage.getItem('salesly:theme'); localStorage.setItem('salesly:theme', 'dark');")
            evaluate(NativeAppearance.observerScript)
            assertEquals("dark", received.poll(10, TimeUnit.SECONDS))
            // The React effect updates class + storage in the same turn.
            evaluate("document.documentElement.classList.remove('dark'); localStorage.setItem('salesly:theme', 'light'); document.documentElement.classList.add('light');")
            assertEquals("light", received.poll(10, TimeUnit.SECONDS))
            evaluate("document.documentElement.classList.add('dark'); localStorage.setItem('salesly:theme', 'dark');")
            assertEquals("dark", received.poll(10, TimeUnit.SECONDS))
            evaluate(NativeAppearance.observerScript)
            assertNull(received.poll(250, TimeUnit.MILLISECONDS))
            // Removing a preference follows the web's default, independently of the OS.
            evaluate("localStorage.removeItem('salesly:theme'); window.dispatchEvent(new StorageEvent('storage', { key: 'salesly:theme' }));")
            assertEquals("light", received.poll(10, TimeUnit.SECONDS))
        } finally {
            evaluate("if (window.previousTheme == null) localStorage.removeItem('salesly:theme'); else localStorage.setItem('salesly:theme', window.previousTheme);")
            instrumentation.runOnMainSync { view.destroy() }
        }
    }
}
