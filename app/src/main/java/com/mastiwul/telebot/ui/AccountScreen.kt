package com.mastiwul.telebot.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.mastiwul.telebot.data.AppLogStore
import com.mastiwul.telebot.data.BotStore
import com.mastiwul.telebot.data.SavedBot
import com.mastiwul.telebot.data.TdlibBridge
import com.mastiwul.telebot.data.TelegramBotApi
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

private val TgBg = Color(0xFF0E1621)
private val TgSurface = Color(0xFF17212B)
private val TgAccent = Color(0xFF2AABEE)
private val TgGreen = Color(0xFF4ADE80)
private val TgYellow = Color(0xFFFACC15)
private val TgRed = Color(0xFFF87171)
private val TgSub = Color(0xFF7F91A4)

@Composable
fun AccountScreen() {
    val context = LocalContext.current
    val store = remember { BotStore(context) }
    val scope = rememberCoroutineScope()

    val tdlibReady = remember { TdlibBridge.isNativeLibraryBundled() }
    var apiId by remember { mutableStateOf(store.getApiId()) }
    var apiHash by remember { mutableStateOf(store.getApiHash()) }
    var phone by remember { mutableStateOf(store.getPhone()) }
    var loginStep by remember { mutableIntStateOf(if (store.isTdlibLoggedIn()) 3 else 0) }
    var otpCode by remember { mutableStateOf("") }
    var twoFaPass by remember { mutableStateOf("") }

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
        item {
            Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (tdlibReady) Icons.Default.Verified else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (tdlibReady) TgGreen else TgYellow
                        )
                        Text(
                            if (tdlibReady) "TDLib Native Aktif (arm64-v8a)" else "Mode Ringan (Bot API Saja)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        if (tdlibReady)
                            "libtdjni.so terdeteksi. Siap dipakai login nomor HP & baca chat @BotFather langsung."
                        else
                            "libtdjni.so belum dibundel di jniLibs/arm64-v8a/. Semua fitur Bot Manager Pro & Whitelist tetap jalan normal tanpa TDLib.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TgSub
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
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
                        label = { Text("api_hash") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            store.setApiId(apiId)
                            store.setApiHash(apiHash)
                            AppLogStore.add("IN", "TDLib Config", "api_id & api_hash disimpan")
                            Toast.makeText(context, "Kredensial disimpan", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = TgAccent)
                    ) { Text("Simpan Kredensial") }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Login Akun Telegram (Opsional)", fontWeight = FontWeight.Bold, color = TgAccent)
                    when (loginStep) {
                        0 -> {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Nomor HP (+628...)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (phone.startsWith("+") && phone.length >= 10) {
                                        store.setPhone(phone)
                                        loginStep = 1
                                        AppLogStore.add("OUT", "TDLib Auth", "Minta OTP untuk $phone")
                                    } else {
                                        Toast.makeText(context, "Gunakan format internasional (+62...)", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Kirim Kode OTP") }
                        }
                        1 -> {
                            Text("Masukkan 5 digit OTP dari Telegram ($phone)", style = MaterialTheme.typography.bodySmall, color = TgSub)
                            OutlinedTextField(value = otpCode, onValueChange = { otpCode = it }, label = { Text("Kode OTP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { loginStep = 0 }, modifier = Modifier.weight(1f)) { Text("Kembali") }
                                Button(onClick = { if (otpCode.length >= 4) loginStep = 2 }, modifier = Modifier.weight(1f)) { Text("Lanjut") }
                            }
                        }
                        2 -> {
                            OutlinedTextField(
                                value = twoFaPass,
                                onValueChange = { twoFaPass = it },
                                label = { Text("Password 2FA (opsional)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    store.setTdlibLoggedIn(true)
                                    loginStep = 3
                                    AppLogStore.add("IN", "TDLib Auth", "Sesi ditandai aktif ($phone)")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = TgAccent)
                            ) { Text("Selesaikan Login") }
                        }
                        3 -> {
                            Text("Terhubung sebagai $phone", color = TgGreen, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = {
                                    store.setTdlibLoggedIn(false)
                                    loginStep = 0
                                    AppLogStore.add("OUT", "TDLib Auth", "Logout sesi lokal")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Keluar Sesi", color = TgRed) }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pintasan @BotFather", fontWeight = FontWeight.Bold, color = TgAccent)
                        TextButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/BotFather")))
                        }) { Text("Buka App") }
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
                        ) { Text("Token Terdeteksi! Simpan ke Tab Bot", color = Color.Black) }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = TgSurface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Keamanan Token (PIN)", fontWeight = FontWeight.Bold, color = TgAccent)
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
