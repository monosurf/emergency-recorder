package com.notfallrecorder

import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import android.text.format.Formatter
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.notfallrecorder.databinding.ActivityRecordingsBinding
import java.io.File

/** Liste aller lokal gespeicherten Clips; abspielen, teilen, löschen, Telegram-Backup. */
class RecordingsActivity : AppCompatActivity() {

    private lateinit var b: ActivityRecordingsBinding
    private var files: List<File> = emptyList()
    private val uploader by lazy { TelegramUploader(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRecordingsBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.list.setOnItemClickListener { _, _, pos, _ ->
            val f = files.getOrNull(pos) ?: return@setOnItemClickListener
            startActivity(
                Intent(this, PlayerActivity::class.java)
                    .putExtra(PlayerActivity.EXTRA_PATH, f.absolutePath)
            )
        }

        b.list.setOnItemLongClickListener { _, _, pos, _ ->
            val f = files.getOrNull(pos) ?: return@setOnItemLongClickListener true
            showItemMenu(f)
            true
        }

        b.deleteAll.setOnClickListener { confirmDeleteAll() }
        b.dualPlay.setOnClickListener { playBothCameras() }
        b.backupAll.setOnClickListener { backupAll() }
    }

    private fun showItemMenu(f: File) {
        AlertDialog.Builder(this)
            .setItems(arrayOf("Teilen", "Löschen")) { _, which ->
                when (which) {
                    0 -> shareOne(f)
                    1 -> confirmDeleteOne(f)
                }
            }
            .show()
    }

    private fun shareOne(f: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "Video teilen"))
        } catch (e: Exception) {
            Toast.makeText(this, "Teilen fehlgeschlagen.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun backupAll() {
        val prefs = Prefs(this)
        if (prefs.botToken.isBlank() || prefs.chatId.isBlank()) {
            Toast.makeText(
                this, "Erst Telegram in den Einstellungen eintragen.", Toast.LENGTH_LONG
            ).show()
            return
        }
        if (files.isEmpty()) {
            Toast.makeText(this, "Keine Aufnahmen.", Toast.LENGTH_SHORT).show()
            return
        }
        files.forEach { uploader.enqueue(it) }
        Toast.makeText(this, "${files.size} Clip(s) werden an Telegram gesendet.", Toast.LENGTH_SHORT).show()
    }

    private fun playBothCameras() {
        val back = files.firstOrNull { RecordingStore.facingOf(it) == "back" }
        val front = files.firstOrNull { RecordingStore.facingOf(it) == "front" }
        if (back == null || front == null) {
            Toast.makeText(
                this,
                "Dafür braucht es je einen Rück- und einen Front-Clip (Kameramodus \"Beide\").",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        startActivity(
            Intent(this, PlayerActivity::class.java)
                .putExtra(PlayerActivity.EXTRA_PATH, back.absolutePath)
                .putExtra(PlayerActivity.EXTRA_PATH2, front.absolutePath)
        )
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        files = RecordingStore.list(this)
        if (files.isEmpty()) {
            b.empty.visibility = View.VISIBLE
            b.list.visibility = View.GONE
            b.deleteAll.isEnabled = false
            return
        }
        b.empty.visibility = View.GONE
        b.list.visibility = View.VISIBLE
        b.deleteAll.isEnabled = true

        val labels = files.map { f ->
            val whenStr = DateFormat.format("dd.MM. HH:mm:ss", f.lastModified())
            val size = Formatter.formatShortFileSize(this, f.length())
            val cam = when (RecordingStore.facingOf(f)) {
                "front" -> "Front"
                "back" -> "Rück"
                else -> "Kamera"
            }
            "$whenStr   $cam   ($size)"
        }
        b.list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
    }

    private fun confirmDeleteOne(f: File) {
        AlertDialog.Builder(this)
            .setTitle("Aufnahme löschen?")
            .setMessage(f.name)
            .setPositiveButton("Löschen") { _, _ ->
                f.delete()
                refresh()
                Toast.makeText(this, "Gelöscht.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun confirmDeleteAll() {
        AlertDialog.Builder(this)
            .setTitle("Alle Aufnahmen löschen?")
            .setMessage("${files.size} Clip(s) werden unwiderruflich gelöscht.")
            .setPositiveButton("Alle löschen") { _, _ ->
                val n = RecordingStore.deleteAll(this)
                refresh()
                Toast.makeText(this, "$n gelöscht.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }
}
