package com.example.viewer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.example.provider.IProviderService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Maintains the binding to the provider app and forwards dashboard requests.
 * Reconnects automatically if the provider process goes away.
 */
object ProviderClient {

    private const val TAG = "ProviderClient"
    private const val PROVIDER_PKG = "com.example.provider"
    private const val PROVIDER_CLS = "com.example.provider.ProviderService"

    @Volatile
    private var remote: IProviderService? = null

    @Volatile
    private var connectLatch = CountDownLatch(1)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = IProviderService.Stub.asInterface(service)
            connectLatch.countDown()
            Log.i(TAG, "provider connected")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remote = null
            connectLatch = CountDownLatch(1)
            Log.i(TAG, "provider disconnected")
        }
    }

    fun ensureBound(context: Context) {
        if (remote != null) return
        val intent = Intent().setClassName(PROVIDER_PKG, PROVIDER_CLS)
        val ok = context.applicationContext
            .bindService(intent, connection, Context.BIND_AUTO_CREATE)
        Log.i(TAG, "bindService -> $ok")
    }

    /** Loads the dashboard payload for [section]. Synchronous. */
    fun loadDashboard(context: Context, section: String): String {
        ensureBound(context)
        var r = remote
        if (r == null) {
            connectLatch.await(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            r = remote
        }
        return r?.loadDashboard(section) ?: "Provider unavailable."
    }

    private const val CONNECT_TIMEOUT_SECONDS = 5L
}
