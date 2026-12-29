package com.mastiwul.telebot.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mastiwul.telebot.data.BotStore
import com.mastiwul.telebot.data.SavedBot
import com.mastiwul.telebot.data.TelegramBotApi
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

private val TgBg = Color(0xFF0E1621)
private val TgSurface = Color(0xFF17212B)
private val TgAccent = Color(0xFF2AABEE)
private val TgGreen = Color(0xFF4ADE80)
private val TgRed = Color(0xFFF87171)
private val TgSub = Color(0xFF7F91A4)

@Composable
fun BotManagerScreen() {
    val context = LocalContext.current
    val store = remember { BotStore(context) }
    val scope = rememberCoroutineScope()

    var bots by remember { mutableStateOf(store.loadBots()) }
    var selectedBotId by remember { mutableStateOf(bots.firstOrNull()?.id) }
    var isUnlocked by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var subTab by remember { mutableIntStateOf(0) } // 0=Profil, 1=Webhook, 2=Commands/Uji, 3=Inspector
    var statusOutput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val activeBot = bots.find { it.id == selectedBotId }

    fun saveAndRefresh(newList: List<SavedBot>) {
        bots = newList
        store.saveBots(newList)
        if (selectedBotId == null || newList.none { it.id == selectedBotId }) {
            selectedBotId = newList.firstOrNull()?.id
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header aksi cepat
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Bot Manager Pro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${bots.size} bot tersimpan", style = MaterialTheme.typography.labelSmall, color = TgSub)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        if (isUnlocked) isUnlocked = false else showPinDialog = true
                    }) {
                        Icon(
                            if (isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isUnlocked) "Kunci" else "PIN")
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = TgAccent)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bot")
                    }
                }
            }
        }

        // Daftar chip pilih bot
        if (bots.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bots.forEach { bot ->
                        FilterChip(
                            selected = bot.id == selectedBotId,
                            onClick = { selectedBotId = bot.id; statusOutput = "" },
                            label = { Text("@${bot.username}") }
                        )
                    }
                }
            }
        } else {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Belum ada bot", fontWeight = FontWeight.Bold, color = TgAccent)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tekan tombol + Bot lalu tempel Bot Token dari @BotFather. Aplikasi akan memverifikasi otomatis via getMe.",
                            color = TgSub,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Panel Kelola Bot (4 Sub-tab)
        if (activeBot != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(activeBot.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "@${activeBot.username} • ${if (activeBot.lastLatencyMs > 0) "${activeBot.lastLatencyMs} ms" else "belum di-ping"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TgSub
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    scope.launch {
                                        isLoading = true
                                        val res = TelegramBotApi.getMe(activeBot.token)
                                        isLoading = false
                                        statusOutput = if (res.ok) "Ping OK (${res.latencyMs} ms)\n${res.rawJson}" else "Error: ${res.description}"
                                        if (res.ok) {
                                            saveAndRefresh(bots.map {
                                                if (it.id == activeBot.id) it.copy(lastLatencyMs = res.latencyMs) else it
                                            })
                                        }
                                    }
                                }) {
                                    Icon(Icons.Default.NetworkCheck, contentDescription = "Ping", tint = TgGreen)
                                }
                                IconButton(onClick = {
                                    saveAndRefresh(bots.filterNot { it.id == activeBot.id })
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = TgRed)
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        val maskedToken = if (isUnlocked) activeBot.token else "${activeBot.token.take(8)}••••••••••••"
                        Text(
                            "Token: $maskedToken",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TgSub,
                            modifier = Modifier.clickable {
                                if (isUnlocked) copyToClipboard(context, "Bot Token", activeBot.token)
                                else Toast.makeText(context, "Buka kunci PIN dulu (default: 1234)", Toast.LENGTH_SHORT).show()
                            }
                        )

                        Spacer(Modifier.height(10.dp))
                        val subTabs = listOf("Profil", "Webhook", "Commands & Uji", "Inspector")
                        ScrollableTabRow(
                            selectedTabIndex = subTab,
                            containerColor = TgSurface,
                            edgePadding = 0.dp
                        ) {
                            subTabs.forEachIndexed { idx, title ->
                                Tab(
                                    selected = subTab == idx,
                                    onClick = { subTab = idx },
                                    text = { Text(title, fontSize = 12.sp) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        when (subTab) {
                            0 -> ProfileSubTab(activeBot.token) { msg -> statusOutput = msg }
                            1 -> WebhookSubTab(activeBot.token) { msg -> statusOutput = msg }
                            2 -> CommandAndTestSubTab(activeBot.token) { msg -> statusOutput = msg }
                            3 -> InspectorSubTab(activeBot.token) { msg -> statusOutput = msg }
                        }

                        if (isLoading) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        // Output / Respon JSON ringkas
        if (statusOutput.isNotBlank()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1018))) {
                    Column(Modifier.padding(12.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Respon API", style = MaterialTheme.typography.labelSmall, color = TgAccent)
                            Text(
                                "Salin",
                                style = MaterialTheme.typography.labelSmall,
                                color = TgAccent,
                                modifier = Modifier.clickable { copyToClipboard(context, "API Output", statusOutput) }
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            statusOutput.take(1500),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFFD1D5DB)
                        )
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Masukkan PIN Token") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    label = { Text("PIN (default: 1234)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput == store.getPin()) {
                        isUnlocked = true
                        showPinDialog = false
                    } else {
                        Toast.makeText(context, "PIN salah", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Buka") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddDialog) {
        var tokenInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Bot Baru") },
            text = {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("Bot Token dari @BotFather") },
                    singleLine = false,
                    maxLines = 3
                )
            },
            confirmButton = {
                Button(onClick = {
                    val t = tokenInput.trim()
                    if (t.contains(":")) {
                        scope.launch {
                            isLoading = true
                            val res = TelegramBotApi.getMe(t)
                            isLoading = false
                            if (res.ok) {
                                val resultObj = JSONObject(res.rawJson).getJSONObject("result")
                                val newBot = SavedBot(
                                    id = UUID.randomUUID().toString(),
                                    name = resultObj.optString("first_name", "Bot"),
                                    username = resultObj.optString("username", "unknown"),
                                    token = t,
                                    lastLatencyMs = res.latencyMs
                                )
                                saveAndRefresh(bots + newBot)
                                selectedBotId = newBot.id
                                statusOutput = "Berhasil tambah @${newBot.username} (${res.latencyMs} ms)"
                                showAddDialog = false
                            } else {
                                Toast.makeText(context, "Token tidak valid: ${res.description}", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, "Format token tidak valid", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Verifikasi & Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun ProfileSubTab(token: String, onResult: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var newName by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Nama Bot (setMyName)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                val r = TelegramBotApi.setMyName(token, newName)
                onResult(if (r.ok) "Nama bot diperbarui!" else "Gagal: ${r.description}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Update Nama") }

        OutlinedTextField(value = newDesc, onValueChange = { newDesc = it }, label = { Text("Deskripsi (setMyDescription)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                val r = TelegramBotApi.setMyDescription(token, newDesc)
                onResult(if (r.ok) "Deskripsi diperbarui!" else "Gagal: ${r.description}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Update Deskripsi") }
    }
}

@Composable
private fun WebhookSubTab(token: String, onResult: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var webhookUrl by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = webhookUrl,
            onValueChange = { webhookUrl = it },
            label = { Text("URL Webhook (HTTPS)") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                scope.launch {
                    val r = TelegramBotApi.setWebhook(token, webhookUrl)
                    onResult("setWebhook (${r.latencyMs} ms):\n${r.rawJson}")
                }
            }, modifier = Modifier.weight(1f)) { Text("Set Webhook") }
            OutlinedButton(onClick = {
                scope.launch {
                    val r = TelegramBotApi.deleteWebhook(token)
                    onResult("deleteWebhook (${r.latencyMs} ms):\n${r.rawJson}")
                }
            }, modifier = Modifier.weight(1f)) { Text("Delete") }
        }
        OutlinedButton(onClick = {
            scope.launch {
                val r = TelegramBotApi.getWebhookInfo(token)
                onResult("getWebhookInfo (${r.latencyMs} ms):\n${r.rawJson}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Cek getWebhookInfo") }
    }
}

@Composable
private fun CommandAndTestSubTab(token: String, onResult: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var cmdInput by remember { mutableStateOf("start - Mulai bot\nstatus - Cek status") }
    var chatId by remember { mutableStateOf("") }
    var msgText by remember { mutableStateOf("Halo dari TeleBot Lite!") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = cmdInput,
            onValueChange = { cmdInput = it },
            label = { Text("Commands (format: cmd - deskripsi)") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 4
        )
        Button(onClick = {
            val pairs = cmdInput.lines().mapNotNull { line ->
                val parts = line.split("-", limit = 2)
                if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
            }
            scope.launch {
                val r = TelegramBotApi.setMyCommands(token, pairs)
                onResult("setMyCommands (${r.latencyMs} ms):\n${r.rawJson}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Simpan setMyCommands") }

        HorizontalDivider()
        OutlinedTextField(value = chatId, onValueChange = { chatId = it }, label = { Text("Chat ID Tujuan") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = msgText, onValueChange = { msgText = it }, label = { Text("Pesan Uji (sendMessage)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                val r = TelegramBotApi.sendMessage(token, chatId, msgText)
                onResult("sendMessage (${r.latencyMs} ms):\n${r.rawJson}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Kirim Uji") }
    }
}

@Composable
private fun InspectorSubTab(token: String, onResult: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Menarik update terakhir via getUpdates untuk inspeksi JSON, chat_id, dan user_id.",
            style = MaterialTheme.typography.bodySmall,
            color = TgSub
        )
        Button(onClick = {
            scope.launch {
                val r = TelegramBotApi.getUpdates(token, 10)
                onResult(if (r.ok) r.rawJson else "Error (${r.statusCode}): ${r.description}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Tarik getUpdates (10 terakhir)") }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label disalin", Toast.LENGTH_SHORT).show()
}
