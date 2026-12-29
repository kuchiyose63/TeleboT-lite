package com.mastiwul.telebot.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedBot(
    val id: String,
    val name: String,
    val username: String,
    val token: String,
    val webhookUrl: String = "",
    val lastLatencyMs: Long = 0L
)

data class WhitelistChat(
    val chatId: String,
    val label: String,
    val isBot: Boolean = false
)

class BotStore(context: Context) {
    private val prefs = context.getSharedPreferences("telebot_store", Context.MODE_PRIVATE)

    fun loadBots(): List<SavedBot> {
        val raw = prefs.getString("bots_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SavedBot(
                id = o.optString("id"),
                name = o.optString("name"),
                username = o.optString("username"),
                token = o.optString("token"),
                webhookUrl = o.optString("webhookUrl", ""),
                lastLatencyMs = o.optLong("lastLatencyMs", 0L)
            )
        }
    }

    fun saveBots(list: List<SavedBot>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("username", b.username)
                put("token", b.token)
                put("webhookUrl", b.webhookUrl)
                put("lastLatencyMs", b.lastLatencyMs)
            })
        }
        prefs.edit().putString("bots_json", arr.toString()).apply()
    }

    fun loadWhitelist(): List<WhitelistChat> {
        val raw = prefs.getString("whitelist_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            WhitelistChat(
                chatId = o.optString("chatId"),
                label = o.optString("label"),
                isBot = o.optBoolean("isBot", false)
            )
        }
    }

    fun saveWhitelist(list: List<WhitelistChat>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("chatId", c.chatId)
                put("label", c.label)
                put("isBot", c.isBot)
            })
        }
        prefs.edit().putString("whitelist_json", arr.toString()).apply()
    }

    fun getPin(): String = prefs.getString("app_pin", "1234") ?: "1234"
    fun setPin(pin: String) = prefs.edit().putString("app_pin", pin).apply()

    fun getApiId(): String = prefs.getString("tg_api_id", "") ?: ""
    fun setApiId(v: String) = prefs.edit().putString("tg_api_id", v.trim()).apply()

    fun getApiHash(): String = prefs.getString("tg_api_hash", "") ?: ""
    fun setApiHash(v: String) = prefs.edit().putString("tg_api_hash", v.trim()).apply()

    fun getPhone(): String = prefs.getString("tg_phone", "") ?: ""
    fun setPhone(v: String) = prefs.edit().putString("tg_phone", v.trim()).apply()

    fun isTdlibLoggedIn(): Boolean = prefs.getBoolean("tdlib_logged_in", false)
    fun setTdlibLoggedIn(v: Boolean) = prefs.edit().putBoolean("tdlib_logged_in", v).apply()
}
