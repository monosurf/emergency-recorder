package com.notfallrecorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.notfallrecorder.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.start.setOnClickListener { ensurePermissionsAndStart() }
        b.recordings.setOnClickListener {
            startActivity(Intent(this, RecordingsActivity::class.java))
        }
        b.settings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        b.addShortcut.setOnClickListener { addHomescreenShortcut() }
    }

    override fun onResume() {
        super.onResume()
        val dual = CameraCapability.concurrentFrontBackSupported(this)
        val mode = when (Prefs(this).cameraFacing) {
            "front" -> "Frontkamera"
            "both" -> "Beide (abwechselnd: Rück-, dann Front-Clip)"
            else -> "Rückkamera"
        }
        b.capability.text =
            "Kameramodus: $mode.\n" +
            "Echte gleichzeitige Front+Rück-Aufnahme von diesem Gerät: " +
            (if (dual) "hardwareseitig möglich" else "nicht unterstützt") +
            ".\nTon wird mit aufgenommen und ist in der Wiedergabe hörbar."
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
        val missing = requiredPermissions().filter { !hasPerm(it) }
        if (missing.isEmpty()) {
            startActivity(Intent(this, RecordingActivity::class.java))
        } else {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), REQ_PERMS)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_PERMS) return
        if (hasPerm(Manifest.permission.CAMERA) && hasPerm(Manifest.permission.RECORD_AUDIO)) {
            startActivity(Intent(this, RecordingActivity::class.java))
        } else {
            b.capability.text = "Kamera- und Mikrofon-Berechtigung nötig – Aufnahme nicht möglich."
        }
    }

    private fun addHomescreenShortcut() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            b.capability.text = "Homescreen-Verknüpfung erst ab Android 8 möglich."
            return
        }
        val sm = getSystemService(ShortcutManager::class.java)
        if (sm == null || !sm.isRequestPinShortcutSupported) {
            b.capability.text = "Dein Launcher unterstützt das Anheften von Verknüpfungen nicht."
            return
        }
        val intent = Intent(this, StartActivity::class.java).setAction(Intent.ACTION_VIEW)
        val shortcut = ShortcutInfo.Builder(this, "sofort_aufnahme")
            .setShortLabel("Aufnahme")
            .setLongLabel("Notfall-Aufnahme starten")
            .setIcon(Icon.createWithResource(this, R.drawable.ic_launcher))
            .setIntent(intent)
            .build()
        sm.requestPinShortcut(shortcut, null)
    }

    companion object {
        private const val REQ_PERMS = 101
    }
}
