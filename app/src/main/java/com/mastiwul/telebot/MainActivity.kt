package com.mastiwul.telebot

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mastiwul.telebot.ui.AccountScreen
import com.mastiwul.telebot.ui.BotManagerScreen
import com.mastiwul.telebot.ui.ChatWhitelistScreen
import com.mastiwul.telebot.ui.LogConsoleScreen
import com.mastiwul.telebot.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF17212B.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF17212B.toInt())
        )
        setContent {
            TeleBotTheme {
                TeleBotApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeleBotApp() {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(1) } // default ke tab Bot
    var lastBackPress by remember { mutableLongStateOf(0L) }

    // Back handler: pindah ke tab Bot dulu, tekan 2x untuk keluar
    BackHandler {
        if (selectedTab != 1) {
            selectedTab = 1
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPress < 2000L) {
                (context as? Activity)?.finish()
            } else {
                lastBackPress = now
                Toast.makeText(context, "Tekan sekali lagi untuk keluar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val tabs = listOf(
        "Chat" to Icons.Default.Chat,
        "Bot" to Icons.Default.SmartToy,
        "Log" to Icons.Default.Terminal,
        "Akun" to Icons.Default.Person
    )

    Scaffold(
        containerColor = TgBg,
        topBar = {
            Column(Modifier.background(TgSurface)) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(TgGreen)
                            )
                            Column {
                                Text(
                                    "TeleBot Lite",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = TgText
                                )
                                Text(
                                    "v${BuildConfig.VERSION_NAME} (b${BuildConfig.VERSION_CODE}) • Mas Tiwul",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TgSub
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = TgSurface)
                )
                HorizontalDivider(color = TgBorder, thickness = 1.dp)
            }
        },
        bottomBar = {
            Column(Modifier.background(TgSurface)) {
                HorizontalDivider(color = TgBorder, thickness = 1.dp)
                NavigationBar(
                    containerColor = TgSurface,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEachIndexed { index, (label, icon) ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icon, contentDescription = label) },
                            label = {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TgAccent,
                                selectedTextColor = TgAccent,
                                unselectedIconColor = TgSub,
                                unselectedTextColor = TgSub,
                                indicatorColor = TgAccentSoft
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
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
