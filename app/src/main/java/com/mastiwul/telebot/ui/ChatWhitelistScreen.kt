package com.mastiwul.telebot.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mastiwul.telebot.data.AppLogStore
import com.mastiwul.telebot.data.BotStore
import com.mastiwul.telebot.data.TelegramBotApi
import com.mastiwul.telebot.data.WhitelistChat
import com.mastiwul.telebot.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private data class ChatBubble(
    val sender: String,
    val text: String,
    val outgoing: Boolean
)

@Composable
fun ChatWhitelistScreen() {
    val context = LocalContext.current
    val store = remember { BotStore(context) }
    val scope = rememberCoroutineScope()

    val bots = remember { store.loadBots() }
    var selectedBotId by remember { mutableStateOf(bots.firstOrNull()?.id) }
    val activeBot = bots.find { it.id == selectedBotId }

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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Chat Whitelist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TgText)
                Text("${chats.size} chat tersimpan", style = MaterialTheme.typography.labelSmall, color = TgSub)
            }
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = TgAccent),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Chat ID", fontSize = 12.sp)
            }
        }

        if (bots.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Kirim via:", fontSize = 11.sp, color = TgSub)
                bots.forEach { b ->
                    FilterChip(
                        selected = b.id == selectedBotId,
                        onClick = { selectedBotId = b.id },
                        label = { Text("@${b.username}", fontSize = 11.sp) }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !filterBotOnly, onClick = { filterBotOnly = false }, label = { Text("Semua") })
            FilterChip(selected = filterBotOnly, onClick = { filterBotOnly = true }, label = { Text("Bot Saja") })
        }

        if (displayed.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgSurface,
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Belum ada Chat ID di Whitelist. Tambahkan manual atau pakai tombol + Whitelist di Tab Bot → Inspector.",
                    modifier = Modifier.padding(16.dp),
                    color = TgSub,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(displayed, key = { it.chatId }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TgSurface,
                        border = BorderStroke(1.dp, TgBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sendTarget = item }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.label, fontWeight = FontWeight.Bold, color = TgText)
                                Text(
                                    "ID: ${item.chatId}" + if (item.isBot) " • Bot" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TgSub
                                )
                            }
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Chat ID", item.chatId))
                                Toast.makeText(context, "Chat ID disalin", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Salin ID", tint = TgSub, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { sendTarget = item }) {
                                Icon(Icons.Default.Send, contentDescription = "Buka Chat", tint = TgAccent, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { saveList(chats.filterNot { it.chatId == item.chatId }) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = TgRed, modifier = Modifier.size(18.dp))
                            }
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
            containerColor = TgSurface,
            title = { Text("Tambah Whitelist", color = TgText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = chatId, onValueChange = { chatId = it }, label = { Text("Chat ID (mis. -100123...)") }, singleLine = true)
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (mis. Grup Log Bot)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isBot, onCheckedChange = { isBot = it })
                        Text("Tandai sebagai Bot", color = TgText)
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
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Batal", color = TgSub) } }
        )
    }

    sendTarget?.let { target ->
        var text by remember { mutableStateOf("") }
        var bubbles by remember(target.chatId) { mutableStateOf<List<ChatBubble>>(emptyList()) }
        var infoNote by remember(target.chatId) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { sendTarget = null },
            containerColor = TgSurface,
            title = {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(target.label, fontSize = 16.sp, color = TgText, modifier = Modifier.weight(1f))
                    IconButton(
                        enabled = activeBot != null,
                        onClick = {
                            val bot = activeBot ?: return@IconButton
                            scope.launch {
                                val r = TelegramBotApi.getUpdates(bot.token, 20)
                                if (r.ok) {
                                    val arr = runCatching { JSONObject(r.rawJson).optJSONArray("result") }.getOrNull() ?: JSONArray()
                                    val fetched = mutableListOf<ChatBubble>()
                                    for (i in 0 until arr.length()) {
                                        val msg = arr.optJSONObject(i)?.optJSONObject("message") ?: continue
                                        val cid = msg.optJSONObject("chat")?.optLong("id")?.toString()
                                        if (cid == target.chatId) {
                                            val sender = msg.optJSONObject("from")?.optString("first_name", "User") ?: "User"
                                            val body = msg.optString("text").ifBlank { msg.optString("caption") }
                                            if (body.isNotBlank()) fetched.add(ChatBubble(sender, body, false))
                                        }
                                    }
                                    bubbles = fetched
                                    infoNote = if (fetched.isEmpty()) "Belum ada pesan masuk terbaru untuk ID ini." else ""
                                } else {
                                    infoNote = if (r.statusCode == 409) "Webhook aktif — getUpdates tidak bisa dipanggil." else r.description
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Cek Pesan Masuk", tint = TgAccent)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (activeBot != null) "Via @${activeBot.username} • ID ${target.chatId}" else "Tambahkan bot di tab Bot dulu!",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeBot != null) TgAccent else TgRed
                    )
                    if (infoNote.isNotBlank()) {
                        Text(infoNote, fontSize = 11.sp, color = TgSub)
                    }
                    if (bubbles.isNotEmpty()) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            bubbles.forEach { b ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (b.outgoing) TgAccentSoft else Color(0xFF0A1018),
                                    border = BorderStroke(1.dp, TgBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(8.dp)) {
                                        Text(b.sender, fontSize = 10.sp, color = if (b.outgoing) TgGreen else TgAccent, fontWeight = FontWeight.Bold)
                                        Text(b.text, fontSize = 12.sp, color = TgText)
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("/start", "/status", "/help").forEach { cmd ->
                            AssistChip(onClick = { text = cmd }, label = { Text(cmd, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Pesan") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = activeBot != null && text.isNotBlank(),
                    onClick = {
                        val bot = activeBot ?: return@Button
                        val msgToSend = text
                        scope.launch {
                            val res = TelegramBotApi.sendMessage(bot.token, target.chatId, msgToSend)
                            if (res.ok) {
                                bubbles = bubbles + ChatBubble("@${bot.username}", msgToSend, true)
                                text = ""
                                Toast.makeText(context, "Terkirim (${res.latencyMs} ms)", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Gagal: ${res.description}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { sendTarget = null }) { Text("Tutup", color = TgSub) } }
        )
    }
}
