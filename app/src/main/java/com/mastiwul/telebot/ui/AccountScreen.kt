package com.mastiwul.telebot.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (tdlibReady) Icons.Default.Verified else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (tdlibReady) TgGreen else TgYellow
                        )
                        Text(
                            if (tdlibReady) "TDLib Native Aktif (arm64-v8a)" else "Mode Ringan (Bot API Saja)",
                            fontWeight = FontWeight.Bold,
                            color = TgText
                        )
                    }
                    Text(
                        if (tdlibReady)
                            "libtdjni.so sudah terdeteksi. Siap dihubungkan ke login OTP asli."
                        else
                            "libtdjni.so belum tersedia di repo. Semua fitur Bot Manager, Webhook, Inspector, & Whitelist tetap berjalan penuh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TgSub
                    )
                }
            }
        }

        // 2. Pintasan @BotFather & Auto-Tangkap Token
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgSurface,
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pintasan @BotFather", fontWeight = FontWeight.Bold, color = TgAccent)
                        TextButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/BotFather")))
                        }) { Text("Buka App", fontSize = 12.sp) }
                    }
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = {
                            pasteText = it
                            detectedToken = TdlibBridge.extractBotToken(it)
                        },
                        label = { Text("Tempel pesan balasan @BotFather") },
                        maxLines = 4,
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

        // 3. Kredensial TDLib (Disimpan terenkripsi untuk nanti saat TDLib sudah siap)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgSurface,
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kredensial TDLib (my.telegram.org)", fontWeight = FontWeight.Bold, color = TgAccent)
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
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Simpan Kredensial") }
                }
            }
        }

        // 4. Keamanan PIN
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgSurface,
                border = BorderStroke(1.dp, TgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Keamanan Token (PIN SHA-256)", fontWeight = FontWeight.Bold, color = TgAccent)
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
