package com.opremote.tv.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLogger {
    private const val MAX_ENTRIES = 200
    private val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    @Synchronized
    fun log(tag: String, message: String) {
        val ts = timeFmt.format(Date())
        val line = "[$ts] [$tag] $message"
        val updated = (_logs.value + line).takeLast(MAX_ENTRIES)
        _logs.value = updated
    }

    @Synchronized
    fun clear() {
        _logs.value = emptyList()
    }

    fun exportText(): String = _logs.value.joinToString("\n")
}
