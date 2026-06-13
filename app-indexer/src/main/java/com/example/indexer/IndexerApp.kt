package com.example.indexer

import android.app.Application

class IndexerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Keep the served snapshot fresh from process start, independent of
        // whether any client is currently bound.
        RebuildScheduler.start()
    }
}
