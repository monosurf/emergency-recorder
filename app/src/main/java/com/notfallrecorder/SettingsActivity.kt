package com.notfallrecorder

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.notfallrecorder.databinding.ActivitySettingsBinding

/**
 * Einstellungen inkl. Telegram-Ziel. Ist ein App-Passwort gesetzt, wird der
 * Inhalt erst nach korrekter Eingabe sichtbar. Das Starten einer Aufnahme
 * braucht KEIN Passwort – nur das Einsehen/Ändern des Ziels.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var b: ActivitySettingsBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(b.root)
        prefs = Prefs(this)

        if (prefs.hasPassword) {
            b.content.visibility = View.GONE
            promptPassword()
        } else {
            unlock()
        }
    }

    private fun promptPassword() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("Passwort")
            .setMessage("Die Einstellungen sind geschützt.")
            .setView(input)
            .setCancelable(false)
            .setPositiveButton("Entsperren") { _, _ ->
                if (prefs.checkPassword(input.text.toString())) {
                    unlock()
                } else {
                    Toast.makeText(this, "Falsches Passwort.", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .setNegativeButton("Abbrechen") { _, _ -> finish() }
            .show()
    }

    private fun unlock() {
        b.content.visibility = View.VISIBLE

        b.botToken.setText(prefs.botToken)
        b.chatId.setText(prefs.chatId)
        b.segment.setText(prefs.segmentSeconds.toString())
        b.cbSilent.isChecked = prefs.silentSend
        when (prefs.cameraFacing) {
            "front" -> b.rbFront.isChecked = true
            "both" -> b.rbBoth.isChecked = true
            else -> b.rbBack.isChecked = true
        }
        b.passwordState.text =
            if (prefs.hasPassword) "Passwort ist gesetzt." else "Kein Passwort gesetzt."

        b.save.setOnClickListener {
            prefs.botToken = b.botToken.text.toString().trim()
            prefs.chatId = b.chatId.text.toString().trim()
            prefs.segmentSeconds =
                b.segment.text.toString().toIntOrNull()?.coerceIn(5, 120) ?: 15
            prefs.cameraFacing = when {
                b.rbFront.isChecked -> "front"
                b.rbBoth.isChecked -> "both"
                else -> "back"
            }
            prefs.silentSend = b.cbSilent.isChecked
            b.segment.setText(prefs.segmentSeconds.toString())
            Toast.makeText(this, "Gespeichert.", Toast.LENGTH_SHORT).show()
        }

        b.setPassword.setOnClickListener {
            val pw = b.newPassword.text.toString()
            prefs.setPassword(pw)
            b.newPassword.setText("")
            b.passwordState.text =
                if (prefs.hasPassword) "Passwort gesetzt." else "Passwort entfernt."
            Toast.makeText(this, b.passwordState.text, Toast.LENGTH_SHORT).show()
        }

        b.setPattern.setOnClickListener {
            startActivity(Intent(this, PatternSetupActivity::class.java))
        }

        b.appDefault.setOnClickListener { setAppearance("default") }
        b.appShield.setOnClickListener { setAppearance("shield") }
        b.appAlert.setOnClickListener { setAppearance("alert") }

        b.shareConfig.setOnClickListener { shareConfig() }
        b.importConfig.setOnClickListener { importConfig() }
    }

    private fun shareConfig() {
        val t = b.botToken.text.toString().trim()
        val c = b.chatId.text.toString().trim()
        if (t.isEmpty() || c.isEmpty()) {
            Toast.makeText(this, "Erst Bot-Token und Chat-ID eintragen.", Toast.LENGTH_SHORT).show()
            return
        }
        val code = ConfigShare.encode(t, c)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, code)
        }
        startActivity(Intent.createChooser(send, "Gemeinsame Konfiguration teilen"))
    }

    private fun importConfig() {
        val input = EditText(this).apply { hint = "Code hier einfügen" }
        AlertDialog.Builder(this)
            .setTitle("Konfiguration importieren")
            .setMessage("Füge den geteilten Code ein:")
            .setView(input)
            .setPositiveButton("Übernehmen") { _, _ ->
                val r = ConfigShare.decode(input.text.toString())
                if (r == null) {
                    Toast.makeText(this, "Ungültiger Code.", Toast.LENGTH_SHORT).show()
                } else {
                    b.botToken.setText(r.first)
                    b.chatId.setText(r.second)
                    Toast.makeText(this, "Uebernommen - bitte noch Speichern druecken.", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun setAppearance(which: String) {
        prefs.appearance = which
        AppearanceManager.apply(this, which)
        Toast.makeText(
            this, "Icon/Name geändert. Der Startbildschirm aktualisiert sich evtl. erst nach kurzer Zeit.",
            Toast.LENGTH_LONG
        ).show()
    }
}
