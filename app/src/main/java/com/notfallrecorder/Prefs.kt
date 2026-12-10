package com.notfallrecorder

import android.content.Context

/** Einfache lokale Konfiguration. */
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

    /** "back" oder "front". */
    var cameraFacing: String
        get() = sp.getString("camera_facing", "back") ?: "back"
        set(v) { sp.edit().putString("camera_facing", v).apply() }

    /** Clips ohne Benachrichtigungston/Vibration an Telegram senden. */
    var silentSend: Boolean
        get() = sp.getBoolean("silent_send", true)
        set(v) { sp.edit().putBoolean("silent_send", v).apply() }

    // --- App-Passwort (schützt die Einstellungen / das Telegram-Ziel) ---

    private var passwordSalt: String
        get() = sp.getString("pw_salt", "") ?: ""
        set(v) { sp.edit().putString("pw_salt", v).apply() }

    private var passwordHash: String
        get() = sp.getString("pw_hash", "") ?: ""
        set(v) { sp.edit().putString("pw_hash", v).apply() }

    val hasPassword: Boolean
        get() = passwordHash.isNotEmpty()

    fun setPassword(plain: String) {
        if (plain.isEmpty()) {
            passwordSalt = ""
            passwordHash = ""
            return
        }
        val salt = PasswordUtil.newSalt()
        passwordSalt = salt
        passwordHash = PasswordUtil.hash(plain, salt)
    }

    fun checkPassword(plain: String): Boolean =
        hasPassword && PasswordUtil.hash(plain, passwordSalt) == passwordHash
}
