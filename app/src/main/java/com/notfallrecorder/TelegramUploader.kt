package com.notfallrecorder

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
 * Lädt fertige Clips sofort per Telegram-Bot-API hoch (sendVideo).
 * Uploads laufen seriell in einem eigenen Thread, damit die Aufnahme nicht blockiert.
 */
class TelegramUploader(private val prefs: Prefs) {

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
        val token = prefs.botToken
        val chatId = prefs.chatId
        if (token.isBlank() || chatId.isBlank()) {
            Log.w(TAG, "Kein Telegram-Token/Chat konfiguriert – behalte ${file.name}")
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
                        file.delete()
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
        Log.w(TAG, "Upload endgültig fehlgeschlagen – behalte ${file.name} für späteren Versuch")
    }

    companion object {
        private const val TAG = "TelegramUploader"
        private const val MAX_ATTEMPTS = 3
    }
}
