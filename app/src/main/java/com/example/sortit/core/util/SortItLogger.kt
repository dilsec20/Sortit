package com.example.sortit.core.util

import android.util.Log
import com.example.sortit.BuildConfig
import kotlinx.coroutines.CoroutineExceptionHandler

/**
 * Centralized Logcat logger and coroutine exception helper for debugging and crash analysis (CSE226 Unit VI).
 */
object SortItLogger {
    private const val ROOT_TAG = "SortIt"

    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d("$ROOT_TAG/$tag", message)
        }
    }

    fun i(tag: String, message: String) {
        Log.i("$ROOT_TAG/$tag", message)
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.w("$ROOT_TAG/$tag", message, throwable)
        } else {
            Log.w("$ROOT_TAG/$tag", message)
        }
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e("$ROOT_TAG/$tag", message, throwable)
        } else {
            Log.e("$ROOT_TAG/$tag", message)
        }
    }

    fun exceptionHandler(tag: String, onError: (Throwable) -> Unit = {}): CoroutineExceptionHandler =
        CoroutineExceptionHandler { _, throwable ->
            e(tag, "Uncaught coroutine error: ${throwable.message}", throwable)
            onError(throwable)
        }
}
