package com.mastiwul.telebot.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mastiwul.telebot.data.AppLogStore
import com.mastiwul.telebot.data.BotStore
import com.mastiwul.telebot.data.SavedBot
import com.mastiwul.telebot.data.TdlibBridge
import com.mastiwul.telebot.data.TelegramBotApi
import com.mastiwul.telebot.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

@Composable
fun LoginGateScreen(onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    val store = remember { BotStore(context) }
    val scope = rememberCoroutineScope()
    val tdlibReady = remember { TdlibBridge.isNativeLibraryBundled() }

    // 0 = Nomor HP (TDLib), 1 = Bot Token (Langsung)
    var loginMode by remember { mutableIntStateOf(1) }

    // State Login Nomor HP
    var phone by remember { mutableStateOf(store.getPhone()) }
    var otpCode by remember { mutableStateOf("") }
    var twoFaPass by remember { mutableStateOf("") }
    var step by remember { mutableIntStateOf(0) } // 0=HP, 1=OTP, 2=2FA

    // State Login Bot Token
    var botToken by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }

    // Trigger animasi stagger saat layar pertama dibuka
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(80)
        visible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Stagger 1: Icon & Judul
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 0.8f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(TgAccentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Send,
                            contentDescription = null,
                            tint = TgAccent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "TeleBot Lite",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TgText
                    )
                    Text(
                        "Masuk untuk membuka panel bot",
                        style = MaterialTheme.typography.bodySmall,
                        color = TgSub
                    )
                }
            }

            // Stagger 2: Pilihan Mode + Kartu Form
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(450, delayMillis = 140)) +
                    slideInVertically(tween(450, delayMillis = 140)) { it / 4 }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = loginMode == 1,
                            onClick = { loginMode = 1 },
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Bot Token") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = loginMode == 0,
                            onClick = { loginMode = 0 },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Nomor HP") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TgSurface,
                        border = BorderStroke(1.dp, TgBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = loginMode,
                            transitionSpec = {
                                (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { if (targetState == 1) -it / 6 else it / 6 })
                                    .togetherWith(fadeOut(tween(160)))
                            },
                            label = "login_mode_morph"
                        ) { mode ->
                            if (mode == 1) {
                                // MODE: LOGIN DENGAN BOT TOKEN
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Login dengan Bot Token", fontWeight = FontWeight.Bold, color = TgAccent)
                                    Text(
                                        "Tempel token dari @BotFather. Diverifikasi langsung via Telegram Bot API tanpa butuh libtdjni.so.",
                                        fontSize = 11.sp,
                                        color = TgSub
                                    )
                                    OutlinedTextField(
                                        value = botToken,
                                        onValueChange = { botToken = it },
                                        label = { Text("Bot Token (123456:ABC...)") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (isVerifying) {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = TgAccent,
                                            trackColor = TgSurfaceAlt
                                        )
                                    }
                                    Button(
                                        enabled = !isVerifying,
                                        onClick = {
                                            val tok = TdlibBridge.extractBotToken(botToken) ?: botToken.trim()
                                            if (!tok.contains(":")) {
                                                Toast.makeText(context, "Format Bot Token tidak valid", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            scope.launch {
                                                isVerifying = true
                                                val res = TelegramBotApi.getMe(tok)
                                                isVerifying = false
                                                if (res.ok) {
                                                    val obj = JSONObject(res.rawJson).getJSONObject("result")
                                                    val newBot = SavedBot(
                                                        id = UUID.randomUUID().toString(),
                                                        name = obj.optString("first_name", "Bot"),
                                                        username = obj.optString("username", "unknown"),
                                                        token = tok,
                                                        lastLatencyMs = res.latencyMs
                                                    )
                                                    val existing = store.loadBots().filterNot { it.token == tok }
                                                    store.saveBots(existing + newBot)
                                                    store.setTdlibLoggedIn(true)
                                                    AppLogStore.add("IN", "Login Token", "Masuk sebagai @${newBot.username}")
                                                    Toast.makeText(context, "Terhubung ke @${newBot.username}", Toast.LENGTH_SHORT).show()
                                                    onLoginSuccess()
                                                } else {
                                                    Toast.makeText(context, "Token ditolak: ${res.description}", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = TgGreen)
                                    ) {
                                        Text(
                                            if (isVerifying) "Memverifikasi..." else "Verifikasi & Masuk",
                                            color = Color.Black,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                // MODE: LOGIN NOMOR HP (TDLib)
                                AnimatedContent(
                                    targetState = step,
                                    transitionSpec = {
                                        (fadeIn(tween(260)) + slideInHorizontally(tween(260)) { it / 5 })
                                            .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 5 })
                                    },
                                    label = "login_step_morph"
                                ) { currentStep ->
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        when (currentStep) {
                                            0 -> {
                                                Text("Login Nomor Telegram", fontWeight = FontWeight.Bold, color = TgAccent)
                                                if (!tdlibReady) {
                                                    Text(
                                                        "Mode sementara: libtdjni.so belum dibundel, jadi OTP disimulasikan lokal.",
                                                        fontSize = 11.sp,
                                                        color = TgYellow
                                                    )
                                                }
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
                                                            AppLogStore.add("OUT", "Login Gate", "Minta OTP untuk $phone")
                                                            step = 1
                                                        } else {
                                                            Toast.makeText(context, "Gunakan format +628...", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = ButtonDefaults.buttonColors(containerColor = TgAccent)
                                                ) { Text("Kirim Kode OTP") }
                                            }

                                            1 -> {
                                                Text("Verifikasi Kode OTP", fontWeight = FontWeight.Bold, color = TgAccent)
                                                Text("Masukkan kode OTP untuk $phone", style = MaterialTheme.typography.bodySmall, color = TgSub)
                                                OutlinedTextField(
                                                    value = otpCode,
                                                    onValueChange = { otpCode = it.filter { c -> c.isDigit() }.take(6) },
                                                    label = { Text("Kode OTP (5 digit)") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(
                                                        onClick = { step = 0 },
                                                        border = BorderStroke(1.dp, TgBorder),
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text("Ubah No", color = TgText) }
                                                    Button(
                                                        onClick = {
                                                            if (otpCode.length >= 4) step = 2
                                                            else Toast.makeText(context, "Minimal 4 angka", Toast.LENGTH_SHORT).show()
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                        colors = ButtonDefaults.buttonColors(containerColor = TgAccent)
                                                    ) { Text("Lanjut") }
                                                }
                                            }

                                            2 -> {
                                                Text("Password 2FA (Opsional)", fontWeight = FontWeight.Bold, color = TgAccent)
                                                OutlinedTextField(
                                                    value = twoFaPass,
                                                    onValueChange = { twoFaPass = it },
                                                    label = { Text("Kosongkan jika tidak pakai 2FA") },
                                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TgSub) },
                                                    visualTransformation = PasswordVisualTransformation(),
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(
                                                        onClick = { step = 1 },
                                                        border = BorderStroke(1.dp, TgBorder),
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text("Kembali", color = TgText) }
                                                    Button(
                                                        onClick = {
                                                            store.setTdlibLoggedIn(true)
                                                            AppLogStore.add("IN", "Login Gate", "Masuk sebagai $phone")
                                                            onLoginSuccess()
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                        colors = ButtonDefaults.buttonColors(containerColor = TgGreen)
                                                    ) { Text("Masuk", color = Color.Black, fontWeight = FontWeight.Bold) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Stagger 3: Info keamanan
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(450, delayMillis = 280))
            ) {
                Text(
                    "Token & api_hash dilindungi enkripsi AES-256-GCM (AndroidKeyStore)",
                    fontSize = 11.sp,
                    color = TgSub,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
