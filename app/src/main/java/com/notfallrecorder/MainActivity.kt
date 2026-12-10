package com.notfallrecorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contracts.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.notfallrecorder.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var prefs: Prefs

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        // POST_NOTIFICATIONS ist optional; Kamera + Mikro sind Pflicht.
        val camOk = result[Manifest.permission.CAMERA] ?: hasPerm(Manifest.permission.CAMERA)
        val micOk = result[Manifest.permission.RECORD_AUDIO] ?: hasPerm(Manifest.permission.RECORD_AUDIO)
        if (camOk && micOk) {
            startRecording()
        } else {
            b.status.text = "Kamera- und Mikrofon-Berechtigung nötig – Aufnahme nicht möglich."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        prefs = Prefs(this)

        b.botToken.setText(prefs.botToken)
        b.chatId.setText(prefs.chatId)
        b.segment.setText(prefs.segmentSeconds.toString())

        b.save.setOnClickListener {
            prefs.botToken = b.botToken.text.toString().trim()
            prefs.chatId = b.chatId.text.toString().trim()
            prefs.segmentSeconds =
                b.segment.text.toString().toIntOrNull()?.coerceIn(5, 120) ?: 15
            b.segment.setText(prefs.segmentSeconds.toString())
            b.status.text = "Gespeichert."
        }

        b.start.setOnClickListener { ensurePermissionsAndStart() }
    }

    private fun hasPerm(p: String): Boolean =
        ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun requiredPermissions(): Array<String> {
        val p = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            p.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return p.toTypedArray()
    }

    private fun ensurePermissionsAndStart() {
        val missing = requiredPermissions().any { !hasPerm(it) }
        if (missing) permLauncher.launch(requiredPermissions()) else startRecording()
    }

    private fun startRecording() {
        startActivity(Intent(this, RecordingActivity::class.java))
    }
}
