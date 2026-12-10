package com.notfallrecorder

import android.content.Context
import java.io.File

/**
 * Persistenter Speicherort für Aufnahmen: app-eigener externer Ordner
 * (keine Zusatzberechtigung nötig, bleibt bis zur Deinstallation erhalten).
 * Pfad typischerweise: /Android/data/com.notfallrecorder/files/recordings
 *
 * Erfolgreich per Telegram versendete Clips werden HIDE_WINDOW_MS lang aus der
 * sichtbaren Liste ausgeblendet (Datei bleibt erhalten).
 */
object RecordingStore {

    const val HIDE_WINDOW_MS = 3L * 60 * 60 * 1000 // 3 Stunden

    fun dir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val d = File(base, "recordings")
        if (!d.exists()) d.mkdirs()
        return d
    }

    /** facing: "back" / "front" – landet im Dateinamen zur Unterscheidung. */
    fun newFile(context: Context, index: Int, facing: String): File =
        File(dir(context), "clip_${System.currentTimeMillis()}_${index}_$facing.mp4")

    private fun allFiles(context: Context): List<File> =
        dir(context).listFiles { f -> f.isFile && f.name.endsWith(".mp4") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    /** Sichtbare Clips (neueste zuerst): versendete werden 3 h ausgeblendet. */
    fun list(context: Context): List<File> =
        allFiles(context).filter { !SentLog.isHidden(context, it.name, HIDE_WINDOW_MS) }

    /** Löscht ALLE Dateien (auch aktuell ausgeblendete). */
    fun deleteAll(context: Context): Int =
        allFiles(context).count { it.delete() }

    /** "back"/"front" aus dem Dateinamen, sonst null. */
    fun facingOf(file: File): String? = when {
        file.name.endsWith("_back.mp4") -> "back"
        file.name.endsWith("_front.mp4") -> "front"
        else -> null
    }
}
