package com.example.provider

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.example.indexer.IIndexerService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Maintains the binding to the indexer app and forwards resolve requests to it.
 * Reconnects automatically if the indexer process goes away.
 */
object UpstreamClient {

    private const val TAG = "UpstreamClient"
    private const val INDEXER_PKG = "com.example.indexer"
    private const val INDEXER_CLS = "com.example.indexer.IndexerService"

    @Volatile
    private var remote: IIndexerService? = null

    @Volatile
    private var connectLatch = CountDownLatch(1)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = IIndexerService.Stub.asInterface(service)
            connectLatch.countDown()
            Log.i(TAG, "upstream connected")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remote = null
            connectLatch = CountDownLatch(1)
            Log.i(TAG, "upstream disconnected")
        }
    }

    fun ensureBound(context: Context) {
        if (remote != null) return
        val intent = Intent().setClassName(INDEXER_PKG, INDEXER_CLS)
        val ok = context.applicationContext
            .bindService(intent, connection, Context.BIND_AUTO_CREATE)
        Log.i(TAG, "bindService -> $ok")
    }

    /** Resolves a single entry through the indexer. Synchronous. */
    fun resolve(context: Context, key: String): String {
        ensureBound(context)
        var r = remote
        if (r == null) {
            connectLatch.await(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            r = remote
        }
        return r?.resolveEntry(key) ?: "unavailable:$key"
    }

    private const val CONNECT_TIMEOUT_SECONDS = 5L
}
