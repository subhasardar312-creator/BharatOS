package com.bharatos.launcher.core.hardware

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ScreenRecordStatus {
    IDLE,
    AWAITING_CONSENT,
    RECORDING,
    SAVED,
    CANCELLED,
    ERROR
}

data class ScreenRecordState(
    val status: ScreenRecordStatus = ScreenRecordStatus.IDLE,
    val lastSavedUri: Uri? = null,
    val errorMessage: String? = null
)

/**
 * Shared state bus for MediaProjection Screen Recording (Architecture v2.0 Part 12).
 * Never records silently without explicit system MediaProjection user consent.
 */
object BharatScreenRecordingBus {
    private val _state = MutableStateFlow(ScreenRecordState())
    val state: StateFlow<ScreenRecordState> = _state.asStateFlow()

    fun markAwaitingConsent() {
        _state.value = ScreenRecordState(status = ScreenRecordStatus.AWAITING_CONSENT)
    }

    fun markCancelled() {
        _state.value = ScreenRecordState(status = ScreenRecordStatus.CANCELLED, errorMessage = "Screen recording permission cancelled")
    }

    fun markRecording() {
        _state.value = ScreenRecordState(status = ScreenRecordStatus.RECORDING)
    }

    fun markSaved(uri: Uri?) {
        _state.value = ScreenRecordState(status = ScreenRecordStatus.SAVED, lastSavedUri = uri)
    }

    fun markError(reason: String) {
        _state.value = ScreenRecordState(status = ScreenRecordStatus.ERROR, errorMessage = reason)
    }

    fun createConsentIntent(context: Context): Intent? {
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager ?: return null
        markAwaitingConsent()
        return mpm.createScreenCaptureIntent()
    }

    fun startWithConsent(context: Context, resultCode: Int, data: Intent): Boolean {
        if (resultCode != Activity.RESULT_OK) {
            markCancelled()
            return false
        }
        val svcIntent = Intent(context, BharatScreenRecorderService::class.java).apply {
            action = BharatScreenRecorderService.ACTION_START
            putExtra(BharatScreenRecorderService.EXTRA_RESULT_CODE, resultCode)
            putExtra(BharatScreenRecorderService.EXTRA_RESULT_DATA, data)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(svcIntent)
        } else {
            context.startService(svcIntent)
        }
        return true
    }

    fun stopRecording(context: Context) {
        val stopIntent = Intent(context, BharatScreenRecorderService::class.java).apply {
            action = BharatScreenRecorderService.ACTION_STOP
        }
        context.startService(stopIntent)
    }
}

class BharatScreenRecorderService : Service() {

    companion object {
        const val ACTION_START = "com.bharatos.launcher.action.START_SCREEN_RECORD"
        const val ACTION_STOP = "com.bharatos.launcher.action.STOP_SCREEN_RECORD"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        private const val CHANNEL_ID = "bharatos_screen_record"
        private const val NOTIF_ID = 3091
    }

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var recorder: MediaRecorder? = null
    private var outputPfd: ParcelFileDescriptor? = null
    private var activeUri: Uri? = null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopAndRelease(saved = activeUri != null)
            stopSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAndRelease(saved = true)
                stopSelf()
            }
            ACTION_START -> {
                startForegroundWithChannel()
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                if (resultCode != Activity.RESULT_OK || data == null) {
                    BharatScreenRecordingBus.markCancelled()
                    stopSelf()
                    return START_NOT_STICKY
                }
                beginCapture(resultCode, data)
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val chan = NotificationChannel(CHANNEL_ID, "BharatOS Screen Recording", NotificationManager.IMPORTANCE_LOW)
            nm?.createNotificationChannel(chan)
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            Intent(this, BharatScreenRecorderService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle("BharatOS Screen Recording")
            .setContentText("Recording active — Tap Stop to save video")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun beginCapture(resultCode: Int, data: Intent) {
        try {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                ?: throw IllegalStateException("MediaProjection service unavailable")
            val mp = mpm.getMediaProjection(resultCode, data)
                ?: throw IllegalStateException("MediaProjection denied")
            projection = mp
            mp.registerCallback(projectionCallback, null)

            val dm = resources.displayMetrics
            val width = (dm.widthPixels / 2 * 2).coerceIn(480, 1080)
            val height = (dm.heightPixels / 2 * 2).coerceIn(800, 2400)
            val density = dm.densityDpi

            val name = "BharatOS_Rec_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/BharatOS")
                }
            }
            val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            activeUri = uri

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder = mr
            mr.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            if (uri != null) {
                val pfd = contentResolver.openFileDescriptor(uri, "w")
                    ?: throw IllegalStateException("Cannot open MediaStore output descriptor")
                outputPfd = pfd
                mr.setOutputFile(pfd.fileDescriptor)
            } else {
                val fallback = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: filesDir, name)
                mr.setOutputFile(fallback.absolutePath)
                activeUri = Uri.fromFile(fallback)
            }
            mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            mr.setVideoEncodingBitRate(4_500_000)
            mr.setVideoFrameRate(30)
            mr.setVideoSize(width, height)
            mr.prepare()

            virtualDisplay = mp.createVirtualDisplay(
                "BharatOS_ScreenCast",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mr.surface,
                null,
                null
            )
            mr.start()
            BharatScreenRecordingBus.markRecording()
        } catch (t: Throwable) {
            BharatScreenRecordingBus.markError(t.message ?: "Screen recording failed")
            stopAndRelease(saved = false)
            stopSelf()
        }
    }

    private fun stopAndRelease(saved: Boolean) {
        runCatching { recorder?.stop() }
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null

        runCatching { virtualDisplay?.release() }
        virtualDisplay = null

        runCatching { outputPfd?.close() }
        outputPfd = null

        runCatching { projection?.unregisterCallback(projectionCallback) }
        runCatching { projection?.stop() }
        projection = null

        if (saved && activeUri != null) {
            BharatScreenRecordingBus.markSaved(activeUri)
        } else if (BharatScreenRecordingBus.state.value.status == ScreenRecordStatus.RECORDING) {
            BharatScreenRecordingBus.markCancelled()
        }
    }

    override fun onDestroy() {
        stopAndRelease(saved = false)
        super.onDestroy()
    }
}
