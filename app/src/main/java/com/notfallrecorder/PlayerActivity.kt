package com.notfallrecorder

import android.os.Bundle
import android.widget.MediaController
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.notfallrecorder.databinding.ActivityPlayerBinding
import java.io.File

/** Spielt einen lokal gespeicherten Clip ab (Bild + Ton). */
class PlayerActivity : AppCompatActivity() {

    private lateinit var b: ActivityPlayerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(b.root)

        val path = intent.getStringExtra(EXTRA_PATH)
        if (path == null || !File(path).exists()) {
            Toast.makeText(this, "Datei nicht gefunden.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val controller = MediaController(this)
        controller.setAnchorView(b.video)
        b.video.setMediaController(controller)
        b.video.setVideoPath(path)
        b.video.setOnPreparedListener { it.start() }
        b.video.setOnErrorListener { _, _, _ ->
            Toast.makeText(this, "Wiedergabe-Fehler.", Toast.LENGTH_SHORT).show()
            true
        }
    }

    companion object {
        const val EXTRA_PATH = "path"
    }
}
