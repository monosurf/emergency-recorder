package com.notfallrecorder

import android.os.Bundle
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import com.notfallrecorder.databinding.ActivityPlayerBinding
import java.io.File

/**
 * Spielt einen Clip ab (Bild + Ton). Wird ein zweiter Pfad übergeben, laufen
 * beide Clips gleichzeitig im geteilten Bildschirm (für den Beide-Kameras-Modus).
 */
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
        val path2 = intent.getStringExtra(EXTRA_PATH2)?.takeIf { File(it).exists() }

        if (path2 == null) {
            // Einzelwiedergabe mit Bedienleiste
            val controller = MediaController(this)
            controller.setAnchorView(b.video)
            b.video.setMediaController(controller)
            playLooping(b.video, path, loop = false)
        } else {
            // Doppelwiedergabe: beide Clips gleichzeitig, geteilter Bildschirm, in Schleife
            b.video2.visibility = VideoView.VISIBLE
            playLooping(b.video, path, loop = true)
            playLooping(b.video2, path2, loop = true)
        }
    }

    private fun playLooping(view: VideoView, path: String, loop: Boolean) {
        view.setVideoPath(path)
        view.setOnPreparedListener { mp ->
            mp.isLooping = loop
            view.start()
        }
        view.setOnErrorListener { _, _, _ ->
            Toast.makeText(this, "Wiedergabe-Fehler.", Toast.LENGTH_SHORT).show()
            true
        }
    }

    companion object {
        const val EXTRA_PATH = "path"
        const val EXTRA_PATH2 = "path2"
    }
}
