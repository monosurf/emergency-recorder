package com.notfallrecorder

import android.content.Context
import java.io.File

/**
 * Persistenter Speicherort für Aufnahmen: app-eigener externer Ordner
 * (keine Zusatzberechtigung nötig, bleibt bis zur Deinstallation erhalten).
 */
object RecordingStore {

    fun dir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val d = File(base, "recordings")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun newFile(context: Context, index: Int): File =
        File(dir(context), "clip_${System.currentTimeMillis()}_$index.mp4")

    /** Neueste zuerst. */
    fun list(context: Context): List<File> =
        dir(context).listFiles { f -> f.isFile && f.name.endsWith(".mp4") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
}
