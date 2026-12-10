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
import com.notfallrecorder.databinding.ActivityRecordingsBinding
import java.io.File

/** Liste aller lokal gespeicherten Clips; abspielen, einzeln oder alle löschen. */
class RecordingsActivity : AppCompatActivity() {

    private lateinit var b: ActivityRecordingsBinding
    private var files: List<File> = emptyList()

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
            confirmDeleteOne(f)
            true
        }

        b.deleteAll.setOnClickListener { confirmDeleteAll() }

        b.dualPlay.setOnClickListener { playBothCameras() }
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
