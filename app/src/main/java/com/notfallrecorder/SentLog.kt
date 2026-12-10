package com.notfallrecorder

import android.content.Context

/** Merkt sich pro Datei, wann sie erfolgreich per Telegram versendet wurde. */
object SentLog {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("sent", Context.MODE_PRIVATE)

    fun markSent(ctx: Context, name: String) {
        sp(ctx).edit().putLong(name, System.currentTimeMillis()).apply()
    }

    private fun sentAt(ctx: Context, name: String): Long = sp(ctx).getLong(name, 0L)

    /** True, wenn versendet und seither weniger als windowMs vergangen sind. */
    fun isHidden(ctx: Context, name: String, windowMs: Long): Boolean {
        val t = sentAt(ctx, name)
        return t > 0 && System.currentTimeMillis() - t < windowMs
    }
}
