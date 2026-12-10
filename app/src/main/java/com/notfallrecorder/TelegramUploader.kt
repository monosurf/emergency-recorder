package com.notfallrecorder

import android.content.Context
import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Lädt fertige Clips per Telegram-Bot-API hoch (sendVideo).
 * Die lokale Datei bleibt erhalten (In-App-Wiedergabe), wird also nicht gelöscht.
 * Versand erfolgt optional "silent" (ohne Benachrichtigungston beim Empfänger).
 */
class TelegramUploader(private val context: Context) {

    private val exec = Executors.newSingleThreadExecutor()
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.MINUTES)
        .readTimeout(2, TimeUnit.MINUTES)
        .build()

    fun enqueue(file: File) {
        exec.execute { uploadWithRetry(file) }
    }

    private fun uploadWithRetry(file: File) {
        val prefs = Prefs(context)
        val token = prefs.botToken
        val chatId = prefs.chatId
        if (token.isBlank() || chatId.isBlank()) {
            Log.i(TAG, "Kein Telegram-Ziel konfiguriert – Clip bleibt lokal.")
            return
        }
        if (!file.exists() || file.length() == 0L) return

        var attempt = 0
        while (attempt < MAX_ATTEMPTS) {
            attempt++
            try {
                val body = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("chat_id", chatId)
                    .addFormDataPart("supports_streaming", "true")
                    .addFormDataPart("disable_notification", prefs.silentSend.toString())
                    .addFormDataPart(
                        "video", file.name,
                        file.asRequestBody("video/mp4".toMediaType())
                    )
                    .build()
                val req = Request.Builder()
                    .url("https://api.telegram.org/bot$token/sendVideo")
                    .post(body)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        SentLog.markSent(context, file.name)
                        Log.i(TAG, "Hochgeladen: ${file.name}")
                        return
                    }
                    Log.w(TAG, "HTTP ${resp.code}: ${resp.body?.string()}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Upload-Fehler (Versuch $attempt)", e)
            }
            try { Thread.sleep(2000L * attempt) } catch (_: InterruptedException) { return }
        }
        Log.w(TAG, "Upload endgültig fehlgeschlagen – Clip bleibt lokal: ${file.name}")
    }

    companion object {
        private const val TAG = "TelegramUploader"
        private const val MAX_ATTEMPTS = 3
    }
}
