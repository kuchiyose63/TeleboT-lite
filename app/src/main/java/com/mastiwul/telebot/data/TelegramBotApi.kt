package com.mastiwul.telebot.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ApiResult(
    val ok: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
    val rawJson: String,
    val description: String = ""
)

object TelegramBotApi {
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private suspend fun call(token: String, method: String, body: JSONObject? = null): ApiResult =
        withContext(Dispatchers.IO) {
            val url = "https://api.telegram.org/bot${token.trim()}/$method"
            val reqBuilder = Request.Builder().url(url)
            if (body != null) {
                reqBuilder.post(body.toString().toRequestBody(jsonType))
            } else {
                reqBuilder.get()
            }
            val start = System.currentTimeMillis()
            try {
                client.newCall(reqBuilder.build()).execute().use { res ->
                    val latency = System.currentTimeMillis() - start
                    val text = res.body?.string().orEmpty()
                    val json = runCatching { JSONObject(text) }.getOrNull()
                    val ok = json?.optBoolean("ok", false) == true
                    val desc = json?.optString("description", "").orEmpty()

                    val logType = when {
                        !ok -> "ERR"
                        method.contains("Webhook", ignoreCase = true) -> "WEBHOOK"
                        method.startsWith("get") -> "IN"
                        else -> "OUT"
                    }
                    AppLogStore.add(
                        logType,
                        method,
                        if (ok) "HTTP ${res.code} • ${latency} ms"
                        else "HTTP ${res.code} • ${desc.ifBlank { "Gagal" }} (${latency} ms)"
                    )

                    ApiResult(
                        ok = ok,
                        statusCode = res.code,
                        latencyMs = latency,
                        rawJson = text,
                        description = desc
                    )
                }
            } catch (e: Exception) {
                val latency = System.currentTimeMillis() - start
                val msg = e.message ?: "Gagal terhubung"
                AppLogStore.add("ERR", method, "$msg (${latency} ms)")
                ApiResult(
                    ok = false,
                    statusCode = -1,
                    latencyMs = latency,
                    rawJson = "",
                    description = msg
                )
            }
        }

    suspend fun getMe(token: String) = call(token, "getMe")
    suspend fun getWebhookInfo(token: String) = call(token, "getWebhookInfo")
    suspend fun deleteWebhook(token: String, dropPending: Boolean = false) =
        call(token, "deleteWebhook", JSONObject().put("drop_pending_updates", dropPending))

    suspend fun setWebhook(token: String, url: String) =
        call(token, "setWebhook", JSONObject().put("url", url.trim()))

    suspend fun getUpdates(token: String, limit: Int = 15) =
        call(token, "getUpdates", JSONObject().put("limit", limit))

    suspend fun getMyCommands(token: String) = call(token, "getMyCommands")

    suspend fun setMyName(token: String, name: String) =
        call(token, "setMyName", JSONObject().put("name", name.trim()))

    suspend fun setMyDescription(token: String, description: String) =
        call(token, "setMyDescription", JSONObject().put("description", description.trim()))

    suspend fun setMyCommands(token: String, commands: List<Pair<String, String>>): ApiResult {
        val arr = JSONArray()
        commands.forEach { (cmd, desc) ->
            arr.put(JSONObject().apply {
                put("command", cmd.removePrefix("/").trim())
                put("description", desc.trim())
            })
        }
        return call(token, "setMyCommands", JSONObject().put("commands", arr))
    }

    suspend fun sendMessage(token: String, chatId: String, text: String) =
        call(
            token,
            "sendMessage",
            JSONObject()
                .put("chat_id", chatId.trim())
                .put("text", text)
        )
}
