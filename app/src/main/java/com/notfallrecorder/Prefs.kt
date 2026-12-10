package com.notfallrecorder

import android.content.Context

/** Einfache lokale Konfiguration (Bot-Token, Chat-ID, Segmentlänge). */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    var botToken: String
        get() = sp.getString("bot_token", "") ?: ""
        set(v) { sp.edit().putString("bot_token", v).apply() }

    var chatId: String
        get() = sp.getString("chat_id", "") ?: ""
        set(v) { sp.edit().putString("chat_id", v).apply() }

    /** Länge eines Aufnahme-Segments in Sekunden (5–120). */
    var segmentSeconds: Int
        get() = sp.getInt("segment_seconds", 15)
        set(v) { sp.edit().putInt("segment_seconds", v).apply() }
}
