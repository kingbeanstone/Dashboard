package com.example.viewer

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dashboard screen. Pressing "Refresh" pulls the latest content from the
 * provider and renders it.
 */
class MainActivity : Activity() {

    private lateinit var repository: ContentRepository
    private lateinit var statusView: TextView
    private lateinit var contentView: TextView

    private val clock = SimpleDateFormat("HH:mm:ss", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = ContentRepository(this)
        statusView = findViewById(R.id.status)
        contentView = findViewById(R.id.content)
        findViewById<Button>(R.id.refresh).setOnClickListener { refreshDashboard() }

        ProviderClient.ensureBound(this)
        refreshDashboard()
    }

    private fun refreshDashboard() {
        Log.i(TAG, "refresh requested")
        statusView.text = "Updating…"
        // Pull the latest content and render it before returning to the loop.
        val rows = repository.loadDashboard()
        contentView.text = rows.joinToString("\n")
        statusView.text = "Updated ${clock.format(Date())}"
        Log.i(TAG, "refresh done (${rows.size} rows)")
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
