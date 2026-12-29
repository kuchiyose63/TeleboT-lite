package com.mastiwul.telebot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mastiwul.telebot.ui.BotManagerScreen

private val TgBg = Color(0xFF0E1621)
private val TgSurface = Color(0xFF17212B)
private val TgAccent = Color(0xFF2AABEE)
private val TgText = Color(0xFFF5F5F5)
private val TgSub = Color(0xFF7F91A4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = TgAccent,
                    background = TgBg,
                    surface = TgSurface,
                    onBackground = TgText,
                    onSurface = TgText
                )
            ) {
                TeleBotApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeleBotApp() {
    var selectedTab by remember { mutableIntStateOf(1) } // default ke tab Bot
    val tabs = listOf(
        "Chat" to Icons.Default.Chat,
        "Bot" to Icons.Default.SmartToy,
        "Log" to Icons.Default.Terminal,
        "Akun" to Icons.Default.Person
    )

    Scaffold(
        containerColor = TgBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TeleBot Lite", fontWeight = FontWeight.Bold, color = TgText)
                        Text(
                            "v${BuildConfig.VERSION_NAME} (b${BuildConfig.VERSION_CODE}) • Mas Tiwul",
                            style = MaterialTheme.typography.labelSmall,
                            color = TgSub
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TgSurface)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = TgSurface) {
                tabs.forEachIndexed { index, (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TgAccent,
                            selectedTextColor = TgAccent,
                            unselectedIconColor = TgSub,
                            unselectedTextColor = TgSub,
                            indicatorColor = TgAccent.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> Box(Modifier.padding(16.dp)) {
                    PlaceholderCard(
                        "Chat & Whitelist",
                        "Siap diisi filter Whitelist, Bot Saja, & integrasi @BotFather di Tahap 3."
                    )
                }
                1 -> BotManagerScreen()
                2 -> Box(Modifier.padding(16.dp)) {
                    PlaceholderCard(
                        "Live Log Console",
                        "Siap menampilkan log masuk/keluar, webhook, dan error secara real-time di Tahap 3."
                    )
                }
                3 -> Box(Modifier.padding(16.dp)) {
                    PlaceholderCard(
                        "Akun & Keamanan",
                        "Siap diisi PIN lock token, EncryptedSharedPreferences, dan opsi login TDLib."
                    )
                }
            }
        }
    }
}

@Composable
fun PlaceholderCard(title: String, desc: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TgSurface, RoundedCornerShape(16.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TgAccent)
        Spacer(Modifier.height(8.dp))
        Text(desc, style = MaterialTheme.typography.bodyMedium, color = TgSub)
    }
}
