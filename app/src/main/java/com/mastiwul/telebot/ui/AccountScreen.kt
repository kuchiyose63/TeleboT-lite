package com.mastiwul.telebot.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.mastiwul.telebot.data.AppLogStore
import com.mastiwul.telebot.data.BotStore
import com.mastiwul.telebot.data.SavedBot
import com.mastiwul.telebot.data.TdlibBridge
import com.mastiwul.telebot.data.TelegramBotApi
import com.mastiwul.telebot.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

private val botFatherCommands = listOf(
    "/newbot" to "Buat bot baru",
    "/mybots" to "Kelola daftar bot",
    "/setname" to "Ubah nama bot",
    "/setdescription" to "Ubah deskripsi",
    "/setabouttext" to "Ubah bio/about",
    "/setuserpic" to "Ganti foto bot",
    "/setcommands" to "Atur command menu",
    "/token" to "Lihat token bot",
    "/revoke" to "Reset token bot",
    "/deletebot" to "Hapus bot"
)

@Composable
fun AccountScreen() {
    val context = LocalContext.current
    val store = remember { BotStore(context) }
    val scope = rememberCoroutineScope()

    val tdlibReady = remember { TdlibBridge.isNativeLibraryBundled() }
    var apiId by remember { mutableStateOf(store.getApiId()) }
    var apiHash by remember { mutableStateOf(store.getApiHash()) }
    var newPin by remember { mutableStateOf("") }
    var pasteText by remember { mutableStateOf("") }
    var detectedToken by remember { mutableStateOf<String?>(null) }

    // Dropdown / expandable state
    var showCreds by remember { mutableStateOf(false) }
    var showPinBox by remember { mutableStateOf(false) }
    var showCommands by remember { mutableStateOf(true) }

    fun sendToBotFather(cmd: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("BotFather Command", cmd))
        AppLogStore.add("OUT", "BotFather", "Salin $cmd & buka @BotFather")
        Toast.makeText(context, "$cmd disalin — tinggal tempel di @BotFather", Toast.LENGTH_SHORT).show()
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/BotFather")))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Status TDLib
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgSurface,
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (tdlibReady) Icons.Default.Verified else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (tdlibReady) TgGreen else TgYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (tdlibReady) "TDLib Native Aktif (arm64-v8a)" else "Mode Ringan (Bot API Saja)",
                            fontWeight = FontWeight.Bold,
                            color = TgText,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        if (tdlibReady)
                            "libtdjni.so terdeteksi. Siap dipakai kirim command langsung ke @BotFather."
                        else
                            "Command @BotFather di bawah akan otomatis menyalin perintah & membuka @BotFather.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TgSub
                    )
                }
            }
        }

        // 2. Menu Command @BotFather (Collapsible, default terbuka)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgSurface,
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCommands = !showCommands },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Menu Command @BotFather", fontWeight = FontWeight.Bold, color = TgAccent)
                            Text("Tap untuk salin & buka @BotFather", style = MaterialTheme.typography.labelSmall, color = TgSub)
                        }
                        Icon(
                            if (showCommands) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = TgSub
                        )
                    }

                    AnimatedVisibility(visible = showCommands) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            botFatherCommands.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { (cmd, desc) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = TgSurfaceAlt,
                                            border = BorderStroke(1.dp, TgBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { sendToBotFather(cmd) }
                                        ) {
                                            Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                                Text(cmd, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TgAccent)
                                                Text(desc, fontSize = 10.sp, color = TgSub, maxLines = 1)
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }

                            HorizontalDivider(color = TgBorder, modifier = Modifier.padding(vertical = 4.dp))
                            OutlinedTextField(
                                value = pasteText,
                                onValueChange = {
                                    pasteText = it
                                    detectedToken = TdlibBridge.extractBotToken(it)
                                },
                                label = { Text("Tempel balasan @BotFather (auto token)") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            detectedToken?.let { tok ->
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val res = TelegramBotApi.getMe(tok)
                                            if (res.ok) {
                                                val obj = JSONObject(res.rawJson).getJSONObject("result")
                                                val bot = SavedBot(
                                                    id = UUID.randomUUID().toString(),
                                                    name = obj.optString("first_name", "Bot"),
                                                    username = obj.optString("username", "unknown"),
                                                    token = tok,
                                                    lastLatencyMs = res.latencyMs
                                                )
                                                store.saveBots(store.loadBots() + bot)
                                                AppLogStore.add("IN", "Auto-Token", "Berhasil simpan @${bot.username}")
                                                Toast.makeText(context, "Berhasil simpan @${bot.username}!", Toast.LENGTH_SHORT).show()
                                                pasteText = ""
                                                detectedToken = null
                                            } else {
                                                Toast.makeText(context, "Token tidak valid: ${res.description}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = TgGreen)
                                ) { Text("Token Terdeteksi! Simpan ke Tab Bot", color = Color.Black, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }
        }

        // 3. Kredensial TDLib (Dropdown / Collapsible, default tertutup)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgSurface,
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCreds = !showCreds },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Kredensial TDLib (my.telegram.org)", fontWeight = FontWeight.Bold, color = TgText, fontSize = 14.sp)
                            Text(
                                if (apiId.isNotBlank() && apiHash.isNotBlank()) "Tersimpan (terenkripsi)" else "Belum diisi • ketuk untuk buka",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (apiId.isNotBlank() && apiHash.isNotBlank()) TgGreen else TgSub
                            )
                        }
                        Icon(
                            if (showCreds) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = TgSub
                        )
                    }

                    AnimatedVisibility(visible = showCreds) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = apiId,
                                onValueChange = { apiId = it },
                                label = { Text("api_id") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = apiHash,
                                onValueChange = { apiHash = it },
                                label = { Text("api_hash (dienkripsi AES-256-GCM)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    store.setApiId(apiId)
                                    store.setApiHash(apiHash)
                                    AppLogStore.add("IN", "TDLib Config", "api_id & api_hash disimpan terenkripsi")
                                    Toast.makeText(context, "Kredensial disimpan", Toast.LENGTH_SHORT).show()
                                    showCreds = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Simpan Kredensial") }
                        }
                    }
                }
            }
        }

        // 4. Keamanan PIN (Dropdown / Collapsible, default tertutup)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgSurface,
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPinBox = !showPinBox },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Keamanan Token (PIN SHA-256)", fontWeight = FontWeight.Bold, color = TgText, fontSize = 14.sp)
                            Text("Ketuk untuk ubah PIN", style = MaterialTheme.typography.labelSmall, color = TgSub)
                        }
                        Icon(
                            if (showPinBox) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = TgSub
                        )
                    }

                    AnimatedVisibility(visible = showPinBox) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text("PIN Baru (4-6 angka)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (newPin.length >= 4) {
                                        store.setPin(newPin)
                                        newPin = ""
                                        Toast.makeText(context, "PIN berhasil diubah", Toast.LENGTH_SHORT).show()
                                        showPinBox = false
                                    } else {
                                        Toast.makeText(context, "Minimal 4 angka", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Simpan PIN Baru") }
                        }
                    }
                }
            }
        }
    }
}
