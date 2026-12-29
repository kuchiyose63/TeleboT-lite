package com.mastiwul.telebot.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mastiwul.telebot.data.AppLogStore
import com.mastiwul.telebot.data.BotStore
import com.mastiwul.telebot.data.TelegramBotApi
import com.mastiwul.telebot.data.WhitelistChat
import kotlinx.coroutines.launch

private val TgBg = Color(0xFF0E1621)
private val TgSurface = Color(0xFF17212B)
private val TgAccent = Color(0xFF2AABEE)
private val TgSub = Color(0xFF7F91A4)
private val TgRed = Color(0xFFF87171)

@Composable
fun ChatWhitelistScreen() {
    val context = LocalContext.current
    val store = remember { BotStore(context) }
    val scope = rememberCoroutineScope()

    var chats by remember { mutableStateOf(store.loadWhitelist()) }
    var filterBotOnly by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var sendTarget by remember { mutableStateOf<WhitelistChat?>(null) }

    val displayed = if (filterBotOnly) chats.filter { it.isBot } else chats

    fun saveList(newList: List<WhitelistChat>) {
        chats = newList
        store.saveWhitelist(newList)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Chat Whitelist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${chats.size} chat dipilih", style = MaterialTheme.typography.labelSmall, color = TgSub)
            }
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = TgAccent)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Chat ID")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !filterBotOnly, onClick = { filterBotOnly = false }, label = { Text("Semua") })
            FilterChip(selected = filterBotOnly, onClick = { filterBotOnly = true }, label = { Text("Bot Saja") })
        }

        if (displayed.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
                Text(
                    "Belum ada Chat ID di Whitelist. Tambahkan ID grup log, akun pribadi, atau bot untuk kirim pesan cepat.",
                    modifier = Modifier.padding(16.dp),
                    color = TgSub,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(displayed, key = { it.chatId }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TgSurface, RoundedCornerShape(12.dp))
                            .clickable { sendTarget = item }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.label, fontWeight = FontWeight.Bold)
                            Text(
                                "ID: ${item.chatId}" + if (item.isBot) " • Bot" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = TgSub
                            )
                        }
                        IconButton(onClick = { sendTarget = item }) {
                            Icon(Icons.Default.Send, contentDescription = "Kirim", tint = TgAccent)
                        }
                        IconButton(onClick = { saveList(chats.filterNot { it.chatId == item.chatId }) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = TgRed)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var chatId by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        var isBot by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Whitelist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = chatId, onValueChange = { chatId = it }, label = { Text("Chat ID (mis. -100123...)") }, singleLine = true)
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (mis. Grup Log Bot)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isBot, onCheckedChange = { isBot = it })
                        Text("Tandai sebagai Bot")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = chatId.trim()
                    if (id.isNotEmpty()) {
                        val item = WhitelistChat(id, label.trim().ifEmpty { "Chat $id" }, isBot)
                        saveList(chats.filterNot { it.chatId == id } + item)
                        AppLogStore.add("IN", "Whitelist +1", "${item.label} ($id)")
                        showAddDialog = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Batal") } }
        )
    }

    sendTarget?.let { target ->
        val activeBot = store.loadBots().firstOrNull()
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { sendTarget = null },
            title = { Text("Kirim ke ${target.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (activeBot != null) "Via @${activeBot.username}" else "Belum ada bot di tab Bot!",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeBot != null) TgAccent else TgRed
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Pesan") },
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = activeBot != null && text.isNotBlank(),
                    onClick = {
                        val bot = activeBot ?: return@Button
                        scope.launch {
                            val res = TelegramBotApi.sendMessage(bot.token, target.chatId, text)
                            AppLogStore.add(
                                if (res.ok) "OUT" else "ERR",
                                "sendMessage → ${target.chatId}",
                                if (res.ok) "OK (${res.latencyMs} ms)" else res.description
                            )
                            Toast.makeText(
                                context,
                                if (res.ok) "Terkirim (${res.latencyMs} ms)" else "Gagal: ${res.description}",
                                Toast.LENGTH_SHORT
                            ).show()
                            sendTarget = null
                        }
                    }
                ) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { sendTarget = null }) { Text("Batal") } }
        )
    }
}
