package com.example.viewer

import android.app.Application

class ViewerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Warm up the provider binding so the first dashboard refresh is fast.
        ProviderClient.ensureBound(this)
    }
}
