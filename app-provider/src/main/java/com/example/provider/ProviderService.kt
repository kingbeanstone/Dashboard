package com.example.provider

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

/**
 * Exposes [IProviderService] to the viewer app. Builds a dashboard payload by
 * aggregating a handful of entries resolved through the upstream indexer.
 */
class ProviderService : Service() {

    private val binder = object : IProviderService.Stub() {
        override fun loadDashboard(section: String?): String {
            val s = section ?: "overview"
            Log.i(TAG, "loadDashboard($s)")
            val base = (s.hashCode() and 0x7fffffff) % 8
            val rows = ArrayList<String>(ROW_COUNT)
            for (i in 0 until ROW_COUNT) {
                val key = "section-${(base + i) % 64}"
                val value = UpstreamClient.resolve(applicationContext, key)
                rows.add("$key -> $value")
            }
            return rows.joinToString("\n")
        }
    }

    override fun onBind(intent: Intent?): IBinder {
        Log.i(TAG, "onBind")
        return binder
    }

    companion object {
        private const val TAG = "ProviderService"
        private const val ROW_COUNT = 5
    }
}
