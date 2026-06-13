package com.example.provider

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

/**
 * Minimal status screen. The provider serves data through its bound service;
 * this activity only confirms the app is installed.
 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<TextView>(R.id.status).text =
            "Provider service running.\nPackage: com.example.provider"
    }
}
