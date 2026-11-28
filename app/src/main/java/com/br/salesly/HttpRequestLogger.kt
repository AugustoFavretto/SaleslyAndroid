package com.br.salesly

import android.os.SystemClock
import android.util.Log

/** Logcat summary of HTTP traffic without headers, query values, or bodies. */
internal object HttpRequestLogger {
    private const val TAG = "SaleslyHttp"

    fun start(method: String, path: String): Long {
        if (BuildConfig.DEBUG) Log.d(TAG, "--> $method ${path.substringBefore('?')}")
        return SystemClock.elapsedRealtime()
    }

    fun response(method: String, path: String, status: Int, startedAt: Long) {
        if (!BuildConfig.DEBUG) return
        val summary = "<-- $method ${path.substringBefore('?')} HTTP $status (${SystemClock.elapsedRealtime() - startedAt} ms)"
        if (status in 200..299) Log.d(TAG, summary) else Log.e(TAG, summary)
    }

    fun failure(method: String, path: String, startedAt: Long, error: Exception) {
        if (!BuildConfig.DEBUG) return
        Log.e(TAG, "<-- $method ${path.substringBefore('?')} ${error.javaClass.simpleName} " +
            "(${SystemClock.elapsedRealtime() - startedAt} ms)")
    }
}
