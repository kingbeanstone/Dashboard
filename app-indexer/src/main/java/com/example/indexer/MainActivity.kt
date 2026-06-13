package com.example.indexer

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

/**
 * Minimal status screen. The indexer does its work in the background service
 * and the refresh worker; this activity only confirms the app is installed.
 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<TextView>(R.id.status).text =
            "Indexer service running.\nPackage: com.example.indexer"
    }
}
