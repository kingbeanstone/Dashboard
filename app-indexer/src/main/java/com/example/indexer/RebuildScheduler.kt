package com.example.indexer

import android.util.Log
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit

/**
 * Drives the periodic refresh of [IndexCache] on a dedicated worker so that
 * the served snapshot stays current as the corpus evolves.
 */
object RebuildScheduler {

    private const val TAG = "RebuildScheduler"

    private var executor: ScheduledExecutorService? = null

    @Synchronized
    fun start() {
        if (executor != null) return

        val factory = ThreadFactory { runnable ->
            Thread(runnable, "IndexRebuild").apply {
                priority = Thread.NORM_PRIORITY
            }
        }
        val ex = Executors.newSingleThreadScheduledExecutor(factory)
        ex.scheduleAtFixedRate({
            try {
                IndexCache.rebuild()
            } catch (t: Throwable) {
                Log.w(TAG, "refresh cycle did not complete", t)
            }
        }, INITIAL_DELAY_SECONDS, PERIOD_SECONDS, TimeUnit.SECONDS)

        executor = ex
        Log.i(TAG, "scheduler online")
    }

    private const val INITIAL_DELAY_SECONDS = 2L
    private const val PERIOD_SECONDS = 9L
}
