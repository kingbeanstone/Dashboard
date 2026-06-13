package com.example.provider

import android.app.Application

class ProviderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Establish the upstream binding early so the first request does not
        // pay the connection setup cost.
        UpstreamClient.ensureBound(this)
    }
}
