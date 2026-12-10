package com.notfallrecorder

import android.util.Base64

/**
 * Teilbare Telegram-Konfiguration (Bot-Token + Chat-ID) als kurzer Code.
 * So kann eine Gruppe denselben eigenen Kanal nutzen, ohne dass ein Geheimnis
 * in der App fest eingebaut ist.
 */
object ConfigShare {

    fun encode(token: String, chatId: String): String =
        Base64.encodeToString("v1|$token|$chatId".toByteArray(), Base64.NO_WRAP)

    fun decode(code: String): Pair<String, String>? = try {
        val dec = String(Base64.decode(code.trim(), Base64.NO_WRAP))
        val parts = dec.split("|")
        if (parts.size == 3 && parts[0] == "v1") Pair(parts[1], parts[2]) else null
    } catch (e: Exception) {
        null
    }
}
