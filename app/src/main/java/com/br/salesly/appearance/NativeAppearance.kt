package com.br.salesly.appearance

import org.json.JSONObject

/** Mirrors ThemeContext/storage.ts; the web preference wins over the device theme. */
internal object NativeAppearance {
    fun parse(message: String): String? = runCatching {
        val body = JSONObject(message)
        if (body.opt("version") != 1) return null
        body.optString("theme").takeIf { it == "dark" || it == "light" }
    }.getOrNull()

    val observerScript = """
        (() => {
          if (location.origin !== 'https://salesly.com.br' || window.top !== window) return;
          if (window.__saleslyAppearanceObserver) { window.__saleslyAppearanceObserver(); return; }
          let previous;
          const publish = () => {
            let theme;
            try { theme = localStorage.getItem('salesly:theme') === 'dark' ? 'dark' : 'light'; }
            catch { return; }
            if (theme === previous) return;
            const body = JSON.stringify({ version: 1, theme });
            if (window.saleslyAppearance?.postMessage) window.saleslyAppearance.postMessage(body);
            else if (window.webkit?.messageHandlers?.saleslyAppearance) window.webkit.messageHandlers.saleslyAppearance.postMessage(body);
            else return;
            previous = theme;
          };
          window.__saleslyAppearanceObserver = publish;
          const observe = () => {
            if (document.documentElement) new MutationObserver(publish).observe(document.documentElement, { attributes: true, attributeFilter: ['class'] });
            publish();
          };
          if (document.documentElement) observe();
          else document.addEventListener('DOMContentLoaded', observe, { once: true });
          window.addEventListener('storage', event => { if (event.key === 'salesly:theme' || event.key === null) publish(); });
          window.addEventListener('pageshow', publish);
          publish();
        })();
    """.trimIndent()
}
