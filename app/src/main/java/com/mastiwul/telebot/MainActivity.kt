package com.mastiwul.telebot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.mastiwul.telebot.ui.AccountScreen
import com.mastiwul.telebot.ui.BotManagerScreen
import com.mastiwul.telebot.ui.ChatWhitelistScreen
import com.mastiwul.telebot.ui.LogConsoleScreen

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
    var selectedTab by remember { mutableIntStateOf(1) }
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
                0 -> ChatWhitelistScreen()
                1 -> BotManagerScreen()
                2 -> LogConsoleScreen()
                3 -> AccountScreen()
            }
        }
    }
}
