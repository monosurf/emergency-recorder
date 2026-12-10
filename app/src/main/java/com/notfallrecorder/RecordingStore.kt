package com.notfallrecorder

import android.content.Context
import java.io.File

/**
 * Persistenter Speicherort für Aufnahmen: app-eigener externer Ordner
 * (keine Zusatzberechtigung nötig, bleibt bis zur Deinstallation erhalten).
 * Pfad typischerweise: /Android/data/com.notfallrecorder/files/recordings
 */
object RecordingStore {

    fun dir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val d = File(base, "recordings")
        if (!d.exists()) d.mkdirs()
        return d
    }

    /** facing: "back" / "front" – landet im Dateinamen zur Unterscheidung. */
    fun newFile(context: Context, index: Int, facing: String): File =
        File(dir(context), "clip_${System.currentTimeMillis()}_${index}_$facing.mp4")

    /** Neueste zuerst. */
    fun list(context: Context): List<File> =
        dir(context).listFiles { f -> f.isFile && f.name.endsWith(".mp4") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    fun deleteAll(context: Context): Int =
        list(context).count { it.delete() }

    /** "back"/"front" aus dem Dateinamen, sonst null. */
    fun facingOf(file: File): String? = when {
        file.name.endsWith("_back.mp4") -> "back"
        file.name.endsWith("_front.mp4") -> "front"
        else -> null
    }
}
