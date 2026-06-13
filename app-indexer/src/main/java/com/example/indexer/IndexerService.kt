package com.example.indexer

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

/**
 * Exposes [IIndexerService] to other apps. Each call resolves a single entry
 * against [IndexCache].
 */
class IndexerService : Service() {

    private val binder = object : IIndexerService.Stub() {
        override fun resolveEntry(key: String?): String {
            val k = key ?: "section-0"
            Log.i(TAG, "resolveEntry($k)")
            return IndexCache.resolve(k)
        }
    }

    override fun onBind(intent: Intent?): IBinder {
        Log.i(TAG, "onBind")
        return binder
    }

    companion object {
        private const val TAG = "IndexerService"
    }
}
