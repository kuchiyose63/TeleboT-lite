package com.mastiwul.telebot.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LogEntry(
    val time: String,
    val type: String, // "OUT", "IN", "WEBHOOK", "ERR"
    val title: String,
    val detail: String
)

object AppLogStore {
    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs
    private val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun add(type: String, title: String, detail: String) {
        val entry = LogEntry(sdf.format(Date()), type, title, detail.take(400))
        _logs.value = (listOf(entry) + _logs.value).take(200)
    }

    fun clear() {
        _logs.value = emptyList()
    }
}
