package com.notfallrecorder

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.notfallrecorder.databinding.ActivityRecordingBinding

/**
 * Dunkler Aufnahmebildschirm: Helligkeit auf Minimum (spart Akku, schützt davor,
 * dass der Bildschirminhalt sichtbar ist), hält aber den Bildschirm wach, damit
 * die Aufnahme weiterläuft. Ein kleiner "REC"-Indikator bleibt bewusst sichtbar –
 * dies ist ein offener Recorder, keine getarnte App.
 *
 * Tippen schaltet die Helligkeit kurz hoch, um den Stopp-Knopf zu finden.
 */
class RecordingActivity : AppCompatActivity() {

    private lateinit var b: ActivityRecordingBinding
    private val handler = Handler(Looper.getMainLooper())
    private var start = 0L

    private val tick = object : Runnable {
        override fun run() {
            val s = (System.currentTimeMillis() - start) / 1000
            b.timer.text = String.format("● REC  %02d:%02d", s / 60, s % 60)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRecordingBinding.inflate(layoutInflater)
        setContentView(b.root)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setBrightness(DIM)

        start = System.currentTimeMillis()
        handler.post(tick)

        ContextCompat.startForegroundService(
            this,
            Intent(this, RecorderService::class.java).setAction(RecorderService.ACTION_START)
        )

        b.stop.setOnClickListener { stopAndExit() }

        b.root.setOnClickListener {
            val cur = window.attributes.screenBrightness
            setBrightness(if (cur < 0.3f) VISIBLE else DIM)
        }
    }

    private fun setBrightness(value: Float) {
        val lp = window.attributes
        lp.screenBrightness = value
        window.attributes = lp
    }

    private fun stopAndExit() {
        ContextCompat.startForegroundService(
            this,
            Intent(this, RecorderService::class.java).setAction(RecorderService.ACTION_STOP)
        )
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(tick)
    }

    companion object {
        private const val DIM = 0.01f
        private const val VISIBLE = 0.6f
    }
}
