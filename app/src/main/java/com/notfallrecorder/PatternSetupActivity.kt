package com.notfallrecorder

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.MotionEvent
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.notfallrecorder.databinding.ActivityPatternSetupBinding

/** Erfasst ein geheimes Tipp-Muster (Zonenfolge) für den App-Zugang. */
class PatternSetupActivity : AppCompatActivity() {

    private lateinit var b: ActivityPatternSetupBinding
    private val seq = mutableListOf<Int>()

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityPatternSetupBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.root.setOnTouchListener { v, ev ->
            if (ev.action == MotionEvent.ACTION_DOWN) {
                seq.add(TapZones.of(ev.x, ev.y, v.width, v.height))
                b.count.text = "Erfasste Tipps: ${seq.size}"
            }
            true
        }

        b.reset.setOnClickListener {
            seq.clear()
            b.count.text = "Erfasste Tipps: 0"
        }

        b.save.setOnClickListener {
            if (seq.size < 3) {
                Toast.makeText(this, "Mindestens 3 Tipps nötig.", Toast.LENGTH_SHORT).show()
            } else {
                Prefs(this).tapPattern = seq.joinToString(",")
                Toast.makeText(this, "Muster gespeichert (${seq.size} Tipps).", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        b.remove.setOnClickListener {
            Prefs(this).tapPattern = ""
            Toast.makeText(this, "Muster entfernt.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
