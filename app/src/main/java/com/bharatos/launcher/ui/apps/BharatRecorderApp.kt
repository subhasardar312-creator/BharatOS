package com.bharatos.launcher.ui.apps

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.ui.components.liquidGlass
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * Built-In Noise-Canceling Bharat Voice Recorder:
 * - Real MediaRecorder with VOICE_COMMUNICATION Hardware Noise Suppression toggle
 * - Live Animated Audio Waveform Visualizer
 * - Instant Built-In MediaPlayer Playback & Delete
 */
@Composable
fun BharatRecorderApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val recDir = remember { File(context.filesDir, "bharat_recordings").apply { mkdirs() } }

    var hasMicPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var noiseCancelOn by remember { mutableStateOf(true) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var waveBars by remember { mutableStateOf(List(28) { 0.12f }) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var playingPath by remember { mutableStateOf<String?>(null) }

    var recorderRef by remember { mutableStateOf<MediaRecorder?>(null) }
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    val recordings = remember(refreshTick) {
        (recDir.listFiles()?.toList() ?: emptyList()).sortedByDescending { it.lastModified() }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPerm = granted
        if (!granted) Toast.makeText(context, if (bn) "মাইক্রোফোন পারমিশন প্রয়োজন" else "Microphone permission required", Toast.LENGTH_SHORT).show()
    }

    fun stopRecording() {
        try {
            recorderRef?.stop()
            recorderRef?.release()
        } catch (_: Throwable) {}
        recorderRef = null
        isRecording = false
        elapsedSec = 0
        refreshTick++
    }

    fun startRecording() {
        if (!hasMicPerm) {
            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        try {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(recDir, "BharatVoice_$stamp.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            mr.setAudioSource(
                if (noiseCancelOn) MediaRecorder.AudioSource.VOICE_COMMUNICATION
                else MediaRecorder.AudioSource.MIC
            )
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(128000)
            mr.setAudioSamplingRate(44100)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorderRef = mr
            isRecording = true
            elapsedSec = 0
        } catch (e: Throwable) {
            Toast.makeText(context, "Recorder error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isRecording) {
        var subTick = 0
        while (isRecording) {
            val amp = try { (recorderRef?.maxAmplitude ?: 0) / 16000f } catch (_: Throwable) { 0.2f }
            val norm = amp.coerceIn(0.10f, 1.0f)
            waveBars = waveBars.drop(1) + norm
            subTick++
            if (subTick % 5 == 0) elapsedSec++
            delay(200L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { recorderRef?.release() } catch (_: Throwable) {}
            try { playerRef?.release() } catch (_: Throwable) {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5080B12))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = { if (isRecording) stopRecording(); onDismiss() }, modifier = Modifier.liquidGlass(config, CircleShape)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
                }
                Column {
                    Text(if (bn) "ভয়েস রেকর্ডার" else "Bharat Voice Recorder", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(if (bn) "নয়েজ-ক্যান্সেলিং HD অডিও স্টুডিও" else "Noise-Canceling HD Audio Studio", color = Color(0xFFEF4444), fontSize = 10.sp)
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (noiseCancelOn) Color(0xFF138808) else Color.White.copy(alpha = 0.12f))
                    .clickable { if (!isRecording) noiseCancelOn = !noiseCancelOn }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(if (noiseCancelOn) "ANC ON" else "ANC OFF", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Live Waveform Recorder Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(config, RoundedCornerShape(28.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                color = if (isRecording) Color(0xFFEF4444) else Color.White,
                fontSize = 44.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            )

            Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                val barW = size.width / (waveBars.size * 1.6f)
                val gap = size.width / waveBars.size
                waveBars.forEachIndexed { idx, v ->
                    val h = (size.height * v).coerceAtLeast(8f)
                    val x = idx * gap + (gap - barW) / 2f
                    val y = (size.height - h) / 2f
                    drawRoundRect(
                        color = if (isRecording) Color(0xFFEF4444) else Color(0xFFFF9933).copy(alpha = 0.6f),
                        topLeft = Offset(x, y),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) Color(0xFFEF4444) else Color(0xFFFF9933))
                    .border(3.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    .clickable { if (isRecording) stopRecording() else startRecording() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = "Record",
                    tint = if (isRecording) Color.White else Color.Black,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Text(if (bn) "সেভ করা রেকর্ডিং (${recordings.size})" else "Saved Recordings (${recordings.size})", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Bold)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(recordings, key = { it.absolutePath }) { f ->
                val isPlaying = playingPath == f.absolutePath
                Row(
                    modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = {
                                if (isPlaying) {
                                    try { playerRef?.stop(); playerRef?.release() } catch (_: Throwable) {}
                                    playerRef = null
                                    playingPath = null
                                } else {
                                    try {
                                        playerRef?.release()
                                        playerRef = MediaPlayer().apply {
                                            setDataSource(f.absolutePath)
                                            prepare()
                                            start()
                                            setOnCompletionListener { playingPath = null }
                                        }
                                        playingPath = f.absolutePath
                                    } catch (_: Throwable) {}
                                }
                            },
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(if (isPlaying) Color(0xFFEF4444) else Color(0xFF38BDF8))
                        ) {
                            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White)
                        }
                        Column {
                            Text(f.nameWithoutExtension, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("${f.length() / 1024} KB • AAC HD", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                        }
                    }
                    IconButton(onClick = {
                        if (isPlaying) {
                            try { playerRef?.stop(); playerRef?.release() } catch (_: Throwable) {}
                            playingPath = null
                        }
                        f.delete()
                        refreshTick++
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
