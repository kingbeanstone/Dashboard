package com.example.indexer

import android.util.Log
import java.util.concurrent.atomic.AtomicLong

/**
 * In-memory snapshot of resolved content entries.
 *
 * Reads ([resolve]) and the periodic refresh ([rebuild]) share a single
 * snapshot guard so that a reader never observes a half-rebuilt snapshot.
 */
object IndexCache {

    private const val TAG = "IndexCache"

    /** Guards every access to [snapshot]. */
    private val snapshotLock = Any()

    @Volatile
    private var snapshot: Map<String, String> = buildInitialSnapshot()

    private val version = AtomicLong(0)

    private fun buildInitialSnapshot(): Map<String, String> {
        val seed = HashMap<String, String>(SECTION_COUNT)
        for (i in 0 until SECTION_COUNT) {
            seed["section-$i"] = "entry-$i@v0"
        }
        return seed
    }

    /**
     * Returns the resolved entry for [key] from the current snapshot.
     * The critical section itself is tiny; the cost a caller actually pays
     * depends on whoever currently owns [snapshotLock].
     */
    fun resolve(key: String): String {
        synchronized(snapshotLock) {
            return snapshot[key] ?: "entry-default@v${version.get()}"
        }
    }

    /**
     * Recomputes the served snapshot from the raw corpus and swaps it in.
     * Invoked by the refresh worker.
     */
    fun rebuild() {
        val v = version.incrementAndGet()
        Log.i(TAG, "rebuild started (v$v)")
        synchronized(snapshotLock) {
            snapshot = recompute(v)
        }
        Log.i(TAG, "rebuild finished (v$v)")
    }

    /**
     * Rebuilds the entry table from the corpus: each pass perturbs the
     * working set and re-sorts it, folding the result into a rolling digest.
     * The working set is sized so a full recompute settles in a few seconds.
     */
    private fun recompute(v: Long): Map<String, String> {
        val n = WORKING_SET
        val work = IntArray(n)
        var state = v * 2654435761L + 1013904223L
        for (i in 0 until n) {
            state = state * 6364136223846793005L + 1442695040888963407L
            work[i] = (state ushr 33).toInt()
        }

        val deadline = System.nanoTime() + RECOMPUTE_BUDGET_NANOS
        var rolling = v
        do {
            var x = rolling
            for (i in 0 until n) {
                x = x * 1103515245L + 12345L
                work[i] = work[i] xor x.toInt()
            }
            work.sort()
            var digest = 1125899906842597L
            var i = 0
            while (i < n) {
                digest = 31 * digest + work[i]
                i += STRIDE
            }
            rolling = rolling xor digest
        } while (System.nanoTime() < deadline)

        val out = HashMap<String, String>(SECTION_COUNT)
        for (i in 0 until SECTION_COUNT) {
            out["section-$i"] = "entry-$i@v$v#${(rolling ushr (i % 32)).toInt()}"
        }
        return out
    }

    private const val SECTION_COUNT = 64
    private const val WORKING_SET = 1_500_000
    private const val STRIDE = 4096
    private const val RECOMPUTE_BUDGET_NANOS = 7_000_000_000L
}
