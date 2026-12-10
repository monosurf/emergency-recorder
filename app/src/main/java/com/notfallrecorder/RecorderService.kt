package com.notfallrecorder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService

/**
 * Foreground-Service, der Kamera + Mikrofon in kurzen Segmenten aufnimmt und
 * jedes fertige Segment lokal speichert sowie (falls konfiguriert) per Telegram hochlädt.
 *
 * Kameramodus (Prefs.cameraFacing): "back", "front" oder "both".
 * "both" = abwechselnde Clips (Rück, Front, Rück, ...), da CameraX nicht zwei
 * Videospuren gleichzeitig aufnehmen kann. Echte Gleichzeitigkeit bräuchte eine
 * Camera2-Implementierung und Hardware-Unterstützung.
 *
 * Hinweis: Android erzwingt bei diesem Service-Typ eine sichtbare Benachrichtigung,
 * und ab Android 12 zeigt das System einen grünen Kamera-/Mikrofon-Indikator.
 */
class RecorderService : LifecycleService() {

    private var provider: ProcessCameraProvider? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private var running = false
    private var segmentIndex = 0
    private var bothNextBack = true
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private val uploader by lazy { TelegramUploader(this) }

    private fun currentFacing(): String = Prefs(this).cameraFacing

    private fun activeFacingTag(): String = when (currentFacing()) {
        "front" -> "front"
        "both" -> if (bothNextBack) "back" else "front"
        else -> "back"
    }

    private fun currentSelector(): CameraSelector =
        if (activeFacingTag() == "front")
            CameraSelector.DEFAULT_FRONT_CAMERA
        else
            CameraSelector.DEFAULT_BACK_CAMERA

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                stopEverything()
                return START_NOT_STICKY
            }
            else -> startForegroundAndRecord()
        }
        return START_STICKY
    }

    private fun startForegroundAndRecord() {
        if (running) return
        running = true
        startAsForeground()
        acquireWakeLock()
        startCamera()
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID, "Notfall-Aufnahme", NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, RecorderService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Notfall-Aufnahme läuft")
            .setContentText("Kamera und Mikrofon werden aufgezeichnet.")
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setOngoing(true)
            .addAction(0, "Stopp", stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID, notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "notfall:rec").apply {
            acquire(60 * 60 * 1000L) // max. 1 Stunde Schutzlaufzeit
        }
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                provider = future.get()
                bindAndRecord()
            } catch (e: Exception) {
                Log.e(TAG, "Kamera-Init fehlgeschlagen", e)
                stopEverything()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    /** Baut VideoCapture für die aktuell gewählte Kamera neu, bindet und nimmt ein Segment auf. */
    private fun bindAndRecord() {
        if (!running) return
        val p = provider ?: return
        try {
            val recorder = Recorder.Builder()
                .setQualitySelector(
                    QualitySelector.fromOrderedList(
                        listOf(Quality.HD, Quality.SD, Quality.LOWEST)
                    )
                )
                .build()
            videoCapture = VideoCapture.withOutput(recorder)
            p.unbindAll()
            p.bindToLifecycle(this, currentSelector(), videoCapture!!)
        } catch (e: Exception) {
            Log.e(TAG, "Kamera-Bind fehlgeschlagen (${activeFacingTag()})", e)
            // Im Beide-Modus die nicht verfügbare Kamera überspringen und weitermachen.
            if (currentFacing() == "both" && running) {
                bothNextBack = !bothNextBack
                handler.postDelayed({ bindAndRecord() }, SWITCH_DELAY_MS)
            } else {
                stopEverything()
            }
            return
        }
        recordOneSegment()
    }

    private fun recordOneSegment() {
        if (!running) return
        val vc = videoCapture ?: return
        val segSeconds = Prefs(this).segmentSeconds
        val file = RecordingStore.newFile(this, segmentIndex++, activeFacingTag())
        val options = FileOutputOptions.Builder(file).build()

        var pending = vc.output.prepareRecording(this, options)
        if (hasAudioPermission()) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(this)) { event ->
            when (event) {
                is VideoRecordEvent.Start ->
                    handler.postDelayed({ rollSegment() }, segSeconds * 1000L)

                is VideoRecordEvent.Finalize -> {
                    uploader.enqueue(file)
                    if (running) {
                        if (currentFacing() == "both") {
                            bothNextBack = !bothNextBack
                            // kurze Pause, damit die alte Kamera freigegeben wird
                            handler.postDelayed({ bindAndRecord() }, SWITCH_DELAY_MS)
                        } else {
                            recordOneSegment()
                        }
                    }
                }
            }
        }
    }

    private fun rollSegment() {
        activeRecording?.stop()
        activeRecording = null
    }

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun stopEverything() {
        running = false
        handler.removeCallbacksAndMessages(null)
        activeRecording?.stop()
        activeRecording = null
        try {
            provider?.unbindAll()
        } catch (_: Exception) {
        }
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (running) stopEverything()
    }

    companion object {
        const val ACTION_START = "com.notfallrecorder.START"
        const val ACTION_STOP = "com.notfallrecorder.STOP"
        private const val CHANNEL_ID = "recorder"
        private const val NOTIF_ID = 1
        private const val TAG = "RecorderService"
        private const val SWITCH_DELAY_MS = 400L
    }
}
