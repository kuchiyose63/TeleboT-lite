package com.mastiwul.telebot.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mastiwul.telebot.data.AppLogStore

private val TgBg = Color(0xFF0E1621)
private val TgSurface = Color(0xFF17212B)
private val TgAccent = Color(0xFF2AABEE)
private val TgGreen = Color(0xFF4ADE80)
private val TgRed = Color(0xFFF87171)
private val TgSub = Color(0xFF7F91A4)

@Composable
fun LogConsoleScreen() {
    val logs by AppLogStore.logs.collectAsState()
    var filter by remember { mutableStateOf("ALL") }
    val filtered = if (filter == "ALL") logs else logs.filter { it.type == filter }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Live Log Console", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = { AppLogStore.clear() }) { Text("Bersihkan", color = TgRed) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL" to "Semua", "OUT" to "Keluar", "IN" to "Masuk", "ERR" to "Error").forEach { (k, label) ->
                FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(label) })
            }
        }

        if (filtered.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
                Text(
                    "Belum ada log. Aktivitas whitelist & sendMessage akan tampil di sini.",
                    modifier = Modifier.padding(16.dp),
                    color = TgSub,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered) { log ->
                    val badgeColor = when (log.type) {
                        "OUT" -> TgAccent
                        "IN" -> TgGreen
                        "ERR" -> TgRed
                        else -> TgSub
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A1018), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("[${log.type}] ${log.title}", color = badgeColor, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(log.time, color = TgSub, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                        }
                        if (log.detail.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(log.detail, color = Color(0xFFD1D5DB), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
