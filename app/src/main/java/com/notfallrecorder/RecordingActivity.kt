package com.notfallrecorder

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.notfallrecorder.databinding.ActivityRecordingBinding

/**
 * Dunkler Aufnahmebildschirm. Zurück in die App-Oberfläche geht nur per geheimem
 * Tipp-Muster (falls gesetzt) – „STOPP" beendet die Aufnahme jederzeit ohne Muster.
 * Ein kleiner „REC"-Indikator bleibt bewusst sichtbar (offener Recorder).
 */
class RecordingActivity : AppCompatActivity() {

    private lateinit var b: ActivityRecordingBinding
    private val handler = Handler(Looper.getMainLooper())
    private var start = 0L
    private var pattern: List<Int> = emptyList()
    private val tapBuffer = mutableListOf<Int>()

    private val tick = object : Runnable {
        override fun run() {
            val s = (System.currentTimeMillis() - start) / 1000
            b.timer.text = String.format("● REC  %02d:%02d", s / 60, s % 60)
            handler.postDelayed(this, 1000)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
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
        b.bright.setOnClickListener { toggleBrightness() }

        val prefs = Prefs(this)
        if (prefs.hasTapPattern) {
            pattern = prefs.tapPattern.split(",").mapNotNull { it.trim().toIntOrNull() }
            b.toApp.visibility = View.GONE
            b.root.setOnTouchListener { v, ev ->
                if (ev.action == MotionEvent.ACTION_DOWN) onTap(ev.x, ev.y, v.width, v.height)
                true
            }
        } else {
            b.toApp.visibility = View.VISIBLE
            b.toApp.setOnClickListener { openApp() }
        }
    }

    private fun onTap(x: Float, y: Float, w: Int, h: Int) {
        if (pattern.isEmpty()) return
        tapBuffer.add(TapZones.of(x, y, w, h))
        while (tapBuffer.size > pattern.size) tapBuffer.removeAt(0)
        if (tapBuffer.size == pattern.size && tapBuffer == pattern) {
            tapBuffer.clear()
            openApp()
        }
    }

    /** Öffnet die App-Oberfläche; die Aufnahme (Service) läuft unabhängig weiter. */
    private fun openApp() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun setBrightness(value: Float) {
        val lp = window.attributes
        lp.screenBrightness = value
        window.attributes = lp
    }

    private fun toggleBrightness() {
        val cur = window.attributes.screenBrightness
        setBrightness(if (cur < 0.3f) VISIBLE else DIM)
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
