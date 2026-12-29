package com.mastiwul.telebot.data

object TdlibBridge {
    private val tokenRegex = Regex("""\b\d{8,11}:[A-Za-z0-9_-]{35}\b""")

    /** Deteksi apakah libtdjni.so sudah dibundel di jniLibs/arm64-v8a/ */
    fun isNativeLibraryBundled(): Boolean {
        return try {
            System.loadLibrary("tdjni")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    /** Ekstrak otomatis Bot Token dari teks balasan @BotFather */
    fun extractBotToken(text: String): String? {
        return tokenRegex.find(text)?.value
    }
}
