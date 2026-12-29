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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import com.mastiwul.telebot.data.AppLogStore
import com.mastiwul.telebot.data.BotStore
import com.mastiwul.telebot.data.SavedBot
import com.mastiwul.telebot.data.TelegramBotApi
import com.mastiwul.telebot.data.WhitelistChat
import com.mastiwul.telebot.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class ParsedUpdate(
    val updateId: Long,
    val chatId: String,
    val chatTitle: String,
    val fromId: String,
    val threadId: String,
    val text: String
)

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
    var subTab by remember { mutableIntStateOf(0) }
    var statusOutput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val activeBot = bots.find { it.id == selectedBotId }
    val webhookCount = bots.count { it.webhookUrl.isNotBlank() }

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
                    Text(
                        "Bot Manager Pro",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TgText
                    )
                    Text(
                        "Token terenkripsi AES-256-GCM",
                        style = MaterialTheme.typography.labelSmall,
                        color = TgSub
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { if (isUnlocked) isUnlocked = false else showPinDialog = true },
                        border = BorderStroke(1.dp, if (isUnlocked) TgGreen else TgBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            if (isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isUnlocked) TgGreen else TgSub
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isUnlocked) "Kunci" else "PIN", color = TgText, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = TgAccent),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bot", fontSize = 12.sp)
                    }
                }
            }
        }

        // Ringkasan 3 metrik
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile("Total Bot", "${bots.size}", TgAccent, Modifier.weight(1f))
                MetricTile("Webhook", "$webhookCount", TgYellow, Modifier.weight(1f))
                MetricTile("Polling", "${bots.size - webhookCount}", TgGreen, Modifier.weight(1f))
            }
        }

        // Pilih bot aktif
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
                            label = { Text("@${bot.username}", fontSize = 12.sp) }
                        )
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TgSurface,
                    border = BorderStroke(1.dp, TgBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Belum ada bot", fontWeight = FontWeight.Bold, color = TgAccent)
                        Text(
                            "Tekan tombol + Bot lalu tempel Bot Token dari @BotFather. Verifikasi otomatis via getMe.",
                            color = TgSub,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Kartu kontrol bot aktif
        if (activeBot != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TgSurface,
                    border = BorderStroke(1.dp, TgBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(activeBot.name, fontWeight = FontWeight.Bold, color = TgText)
                                val modeText = if (activeBot.webhookUrl.isNotBlank()) "Webhook" else "Polling"
                                val pingText = if (activeBot.lastLatencyMs > 0) "${activeBot.lastLatencyMs} ms" else "belum di-ping"
                                Text(
                                    "@${activeBot.username} • $modeText • $pingText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeBot.webhookUrl.isNotBlank()) TgYellow else TgSub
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TgSurfaceAlt, RoundedCornerShape(8.dp))
                                .clickable {
                                    if (isUnlocked) copyToClipboard(context, "Bot Token", activeBot.token)
                                    else Toast.makeText(context, "Buka kunci PIN dulu (default: 1234)", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                maskedToken,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = TgSub,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                if (isUnlocked) Icons.Default.ContentCopy else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = TgSub,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        val subTabs = listOf("Profil", "Webhook", "Cmd", "Inspector")
                        TabRow(
                            selectedTabIndex = subTab,
                            containerColor = Color.Transparent,
                            contentColor = TgAccent,
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[subTab]),
                                    height = 2.dp,
                                    color = TgAccent
                                )
                            },
                            divider = { HorizontalDivider(color = TgBorder) }
                        ) {
                            subTabs.forEachIndexed { idx, title ->
                                Tab(
                                    selected = subTab == idx,
                                    onClick = { subTab = idx },
                                    selectedContentColor = TgAccent,
                                    unselectedContentColor = TgSub,
                                    text = {
                                        Text(
                                            title,
                                            fontSize = 12.sp,
                                            fontWeight = if (subTab == idx) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        when (subTab) {
                            0 -> ProfileSubTab(activeBot.token, { isLoading = it }) { statusOutput = it }
                            1 -> WebhookSubTab(
                                bot = activeBot,
                                onLoading = { isLoading = it },
                                onWebhookUpdated = { newUrl ->
                                    saveAndRefresh(bots.map {
                                        if (it.id == activeBot.id) it.copy(webhookUrl = newUrl) else it
                                    })
                                },
                                onResult = { statusOutput = it }
                            )
                            2 -> CommandAndTestSubTab(
                                token = activeBot.token,
                                store = store,
                                onLoading = { isLoading = it },
                                onResult = { statusOutput = it }
                            )
                            3 -> InspectorSubTab(
                                token = activeBot.token,
                                store = store,
                                context = context,
                                onLoading = { isLoading = it },
                                onResult = { statusOutput = it }
                            )
                        }

                        if (isLoading) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = TgAccent,
                                trackColor = TgSurfaceAlt
                            )
                        }
                    }
                }
            }
        }

        // Respon API
        if (statusOutput.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A1018),
                    border = BorderStroke(1.dp, TgBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                            statusOutput.take(2000),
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
            containerColor = TgSurface,
            title = { Text("Masukkan PIN Token", color = TgText) },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("PIN (default: 1234)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (store.verifyPin(pinInput)) {
                        isUnlocked = true
                        showPinDialog = false
                    } else {
                        Toast.makeText(context, "PIN salah", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Buka") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Batal", color = TgSub) } }
        )
    }

    if (showAddDialog) {
        var tokenInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = TgSurface,
            title = { Text("Tambah Bot Baru", color = TgText) },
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
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Batal", color = TgSub) } }
        )
    }
}

@Composable
private fun MetricTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = TgSurface,
        border = BorderStroke(1.dp, TgBorder)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = color)
            Text(label, fontSize = 11.sp, color = TgSub)
        }
    }
}

@Composable
private fun ProfileSubTab(token: String, onLoading: (Boolean) -> Unit, onResult: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var newName by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Nama Bot (setMyName)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                onLoading(true)
                val r = TelegramBotApi.setMyName(token, newName)
                onLoading(false)
                onResult(if (r.ok) "Nama bot diperbarui!" else "Gagal: ${r.description}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Update Nama") }

        OutlinedTextField(value = newDesc, onValueChange = { newDesc = it }, label = { Text("Deskripsi (setMyDescription)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                onLoading(true)
                val r = TelegramBotApi.setMyDescription(token, newDesc)
                onLoading(false)
                onResult(if (r.ok) "Deskripsi diperbarui!" else "Gagal: ${r.description}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Update Deskripsi") }
    }
}

@Composable
private fun WebhookSubTab(
    bot: SavedBot,
    onLoading: (Boolean) -> Unit,
    onWebhookUpdated: (String) -> Unit,
    onResult: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var webhookUrl by remember(bot.id, bot.webhookUrl) { mutableStateOf(bot.webhookUrl) }
    var infoSummary by remember(bot.id) { mutableStateOf("") }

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
                    onLoading(true)
                    val r = TelegramBotApi.setWebhook(bot.token, webhookUrl)
                    onLoading(false)
                    if (r.ok) onWebhookUpdated(webhookUrl.trim())
                    onResult("setWebhook (${r.latencyMs} ms):\n${r.rawJson}")
                }
            }, modifier = Modifier.weight(1f)) { Text("Set Webhook") }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        onLoading(true)
                        val r = TelegramBotApi.deleteWebhook(bot.token)
                        onLoading(false)
                        if (r.ok) {
                            webhookUrl = ""
                            onWebhookUpdated("")
                        }
                        onResult("deleteWebhook (${r.latencyMs} ms):\n${r.rawJson}")
                    }
                },
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.weight(1f)
            ) { Text("Delete", color = TgRed) }
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    onLoading(true)
                    val r = TelegramBotApi.getWebhookInfo(bot.token)
                    onLoading(false)
                    if (r.ok) {
                        val obj = runCatching { JSONObject(r.rawJson).optJSONObject("result") }.getOrNull()
                        val activeUrl = obj?.optString("url", "").orEmpty()
                        val pending = obj?.optInt("pending_update_count", 0) ?: 0
                        val lastErr = obj?.optString("last_error_message", "").orEmpty()
                        webhookUrl = activeUrl
                        onWebhookUpdated(activeUrl)
                        infoSummary = buildString {
                            append("URL: ${activeUrl.ifBlank { "(tidak aktif / mode polling)" }}")
                            append("\nPending updates: $pending")
                            if (lastErr.isNotBlank()) append("\nLast error: $lastErr")
                        }
                    }
                    onResult("getWebhookInfo (${r.latencyMs} ms):\n${r.rawJson}")
                }
            },
            border = BorderStroke(1.dp, TgBorder),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Cek getWebhookInfo", color = TgText) }

        if (infoSummary.isNotBlank()) {
            Text(
                infoSummary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = TgGreen,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A1018), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            )
        }
    }
}

@Composable
private fun CommandAndTestSubTab(
    token: String,
    store: BotStore,
    onLoading: (Boolean) -> Unit,
    onResult: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val whitelist = remember { store.loadWhitelist() }
    var cmdInput by remember { mutableStateOf("start - Mulai bot\nstatus - Cek status") }
    var chatId by remember { mutableStateOf(whitelist.firstOrNull()?.chatId.orEmpty()) }
    var msgText by remember { mutableStateOf("/status") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = cmdInput,
            onValueChange = { cmdInput = it },
            label = { Text("Commands (cmd - deskripsi)") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 5
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        onLoading(true)
                        val r = TelegramBotApi.getMyCommands(token)
                        onLoading(false)
                        if (r.ok) {
                            val arr = runCatching { JSONObject(r.rawJson).optJSONArray("result") }.getOrNull() ?: JSONArray()
                            val lines = (0 until arr.length()).map { i ->
                                val o = arr.getJSONObject(i)
                                "${o.optString("command")} - ${o.optString("description")}"
                            }
                            if (lines.isNotEmpty()) cmdInput = lines.joinToString("\n")
                        }
                        onResult("getMyCommands (${r.latencyMs} ms):\n${r.rawJson}")
                    }
                },
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.weight(1f)
            ) { Text("Tarik", color = TgText) }
            Button(onClick = {
                val pairs = cmdInput.lines().mapNotNull { line ->
                    val parts = line.split("-", limit = 2)
                    if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
                }
                scope.launch {
                    onLoading(true)
                    val r = TelegramBotApi.setMyCommands(token, pairs)
                    onLoading(false)
                    onResult("setMyCommands (${r.latencyMs} ms):\n${r.rawJson}")
                }
            }, modifier = Modifier.weight(1f)) { Text("Simpan") }
        }

        HorizontalDivider(color = TgBorder)
        if (whitelist.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                whitelist.forEach { w ->
                    AssistChip(onClick = { chatId = w.chatId }, label = { Text(w.label, fontSize = 11.sp) })
                }
            }
        }
        OutlinedTextField(value = chatId, onValueChange = { chatId = it }, label = { Text("Chat ID Tujuan") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("/start", "/status", "/help", "/log").forEach { preset ->
                AssistChip(onClick = { msgText = preset }, label = { Text(preset, fontSize = 11.sp) })
            }
        }
        OutlinedTextField(value = msgText, onValueChange = { msgText = it }, label = { Text("Pesan Uji (sendMessage)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                onLoading(true)
                val r = TelegramBotApi.sendMessage(token, chatId, msgText)
                onLoading(false)
                onResult("sendMessage (${r.latencyMs} ms):\n${r.rawJson}")
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Kirim Uji") }
    }
}

@Composable
private fun InspectorSubTab(
    token: String,
    store: BotStore,
    context: Context,
    onLoading: (Boolean) -> Unit,
    onResult: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var parsedUpdates by remember { mutableStateOf<List<ParsedUpdate>>(emptyList()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Tarik update terakhir via getUpdates untuk membaca chat_id, from_id, dan tambah langsung ke Whitelist.",
            style = MaterialTheme.typography.bodySmall,
            color = TgSub
        )
        Button(onClick = {
            scope.launch {
                onLoading(true)
                val r = TelegramBotApi.getUpdates(token, 15)
                onLoading(false)
                if (r.ok) {
                    val arr = runCatching { JSONObject(r.rawJson).optJSONArray("result") }.getOrNull() ?: JSONArray()
                    parsedUpdates = parseUpdatesArray(arr).reversed()
                    onResult(r.rawJson)
                } else {
                    parsedUpdates = emptyList()
                    val extra = if (r.statusCode == 409) "\n(Hapus Webhook dulu jika ingin memakai getUpdates)" else ""
                    onResult("Error (${r.statusCode}): ${r.description}$extra")
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Tarik getUpdates (15 terakhir)") }

        parsedUpdates.forEach { u ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0A1018),
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(u.chatTitle, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TgAccent)
                        Text("#${u.updateId}", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TgSub)
                    }
                    Text(
                        "chat_id: ${u.chatId} • from_id: ${u.fromId}" + if (u.threadId.isNotBlank()) " • thread: ${u.threadId}" else "",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = TgGreen
                    )
                    if (u.text.isNotBlank()) {
                        Text(u.text.take(160), fontSize = 12.sp, color = TgText)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { copyToClipboard(context, "Chat ID", u.chatId) },
                            border = BorderStroke(1.dp, TgBorder)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = TgText)
                            Spacer(Modifier.width(4.dp))
                            Text("Salin ID", fontSize = 11.sp, color = TgText)
                        }
                        Button(onClick = {
                            val current = store.loadWhitelist()
                            val newItem = WhitelistChat(u.chatId, u.chatTitle, false)
                            store.saveWhitelist(current.filterNot { it.chatId == u.chatId } + newItem)
                            AppLogStore.add("IN", "Whitelist +1", "${newItem.label} (${newItem.chatId})")
                            Toast.makeText(context, "${u.chatTitle} masuk Whitelist", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+ Whitelist", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun parseUpdatesArray(arr: JSONArray): List<ParsedUpdate> {
    val list = mutableListOf<ParsedUpdate>()
    for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        val msg = item.optJSONObject("message")
            ?: item.optJSONObject("edited_message")
            ?: item.optJSONObject("channel_post")
            ?: item.optJSONObject("callback_query")?.optJSONObject("message")
            ?: continue
        val chat = msg.optJSONObject("chat") ?: continue
        val from = msg.optJSONObject("from")
        val chatId = chat.optLong("id").toString()
        val title = chat.optString("title").ifBlank {
            listOf(chat.optString("first_name"), chat.optString("last_name"))
                .filter { it.isNotBlank() }.joinToString(" ")
                .ifBlank { chat.optString("username").let { if (it.isNotBlank()) "@$it" else "Chat $chatId" } }
        }
        val text = msg.optString("text").ifBlank { msg.optString("caption") }
        val thread = if (msg.has("message_thread_id")) msg.optLong("message_thread_id").toString() else ""
        list.add(
            ParsedUpdate(
                updateId = item.optLong("update_id"),
                chatId = chatId,
                chatTitle = title,
                fromId = from?.optLong("id")?.toString().orEmpty().ifBlank { "-" },
                threadId = thread,
                text = text
            )
        )
    }
    return list
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label disalin", Toast.LENGTH_SHORT).show()
}
