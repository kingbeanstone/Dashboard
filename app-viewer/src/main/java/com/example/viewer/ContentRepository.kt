package com.example.viewer

import android.content.Context

/**
 * Supplies dashboard content to the UI. Backed by the provider app.
 */
class ContentRepository(private val context: Context) {

    /** Returns the dashboard rows for the default section. */
    fun loadDashboard(): List<String> {
        val payload = ProviderClient.loadDashboard(context, "overview")
        return payload.split("\n")
    }
}
