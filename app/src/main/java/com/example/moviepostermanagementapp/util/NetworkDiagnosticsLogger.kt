package com.example.moviepostermanagementapp.util

import android.util.Log

object NetworkDiagnosticsLogger {
    private const val TAG = "NetworkDiagnostics"

    fun log(message: String) {
        Log.d(TAG, message)
    }

    fun logError(message: String, throwable: Throwable? = null) {
        Log.e(TAG, message, throwable)
    }
}

