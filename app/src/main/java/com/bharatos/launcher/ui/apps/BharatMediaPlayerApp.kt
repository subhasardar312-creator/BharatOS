package com.bharatos.launcher.ui.apps

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.ui.components.liquidGlass
import kotlinx.coroutines.delay

data class BharatMediaEntry(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: Uri,
    val isVideo: Boolean
)

/** Singleton background audio engine so BharatOS music keeps playing smoothly even after minimizing Media Player! */
object BharatBackgroundAudioEngine {
    private var player: MediaPlayer? = null
    var currentTrack by mutableStateOf<BharatMediaEntry?>(null)
    var isPlaying by mutableStateOf(false)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(1L)

    fun playTrack(context: Context, track: BharatMediaEntry) {
        try {
            player?.stop()
            player?.release()
            val mp = MediaPlayer().apply {
                setDataSource(context, track.uri)
                prepare()
                start()
                setOnCompletionListener { BharatBackgroundAudioEngine.isPlaying = false }
            }
            com.bharatos.launcher.system.BharatAudioEffectsEngine.attachToSession(context, mp.audioSessionId)
            player = mp
            currentTrack = track
            durationMs = mp.duration.toLong().coerceAtLeast(1L)
            isPlaying = true
        } catch (_: Throwable) {
            isPlaying = false
        }
    }

    fun togglePlayPause() {
        val mp = player ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                mp.start()
                isPlaying = true
            }
        } catch (_: Throwable) {}
    }

    fun seekTo(ms: Long) {
        try {
            player?.seekTo(ms.toInt())
            positionMs = ms
        } catch (_: Throwable) {}
    }

    fun syncProgress() {
        val mp = player ?: return
        try {
            if (mp.isPlaying) {
                positionMs = mp.currentPosition.toLong()
                durationMs = mp.duration.toLong().coerceAtLeast(1L)
            }
        } catch (_: Throwable) {}
    }

    fun stop() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Throwable) {}
        player = null
        currentTrack = null
        isPlaying = false
    }
}

private fun scanLocalMedia(context: Context, videos: Boolean): List<BharatMediaEntry> {
    val out = mutableListOf<BharatMediaEntry>()
    try {
        val collection = if (videos) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val proj = if (videos) {
            arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DURATION)
        } else {
            arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DURATION)
        }
        context.contentResolver.query(collection, proj, null, null, null)?.use { c ->
            var count = 0
            while (c.moveToNext() && count < 80) {
                val id = c.getLong(0)
                val title = c.getString(1) ?: "Media #$id"
                val artist = if (videos) "Video" else (c.getString(2) ?: "Unknown Artist")
                val dur = if (videos) c.getLong(2) else c.getLong(3)
                val uri = ContentUris.withAppendedId(collection, id)
                out.add(BharatMediaEntry(id, title, artist, dur, uri, videos))
                count++
            }
        }
    } catch (_: Throwable) {}
    return out
}

private fun fmtDur(ms: Long): String {
    val s = (ms / 1000L).coerceAtLeast(0L)
    return String.format("%d:%02d", s / 60, s % 60)
}

/**
 * Built-In Bharat Audio & Video Media Player with Background Audio Playback Support!
 */
@Composable
fun BharatMediaPlayerApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var tab by remember { mutableIntStateOf(0) } // 0=Music (BG Play), 1=Videos
    var activeVideo by remember { mutableStateOf<BharatMediaEntry?>(null) }
    var audioList by remember { mutableStateOf(scanLocalMedia(context, false)) }
    var videoList by remember { mutableStateOf(scanLocalMedia(context, true)) }

    val mediaPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    var hasPerm by remember {
        mutableStateOf(mediaPerm.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED })
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        hasPerm = res.values.any { it }
        audioList = scanLocalMedia(context, false)
        videoList = scanLocalMedia(context, true)
    }

    LaunchedEffect(Unit) {
        while (true) {
            BharatBackgroundAudioEngine.syncProgress()
            delay(500L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5080B12))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = { activeVideo = null; onDismiss() }, modifier = Modifier.liquidGlass(config, CircleShape)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
                }
                Column {
                    Text(if (bn) "ভারত মিডিয়া প্লেয়ার" else "Bharat Media Player", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(if (bn) "ব্যাকগ্রাউন্ড প্লেব্যাক • অডিও ও HD ভিডিও" else "Background Audio Playback • HD Video", color = Color(0xFFC084FC), fontSize = 10.sp)
                }
            }
            if (BharatBackgroundAudioEngine.currentTrack != null) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x33EF4444))
                        .clickable { BharatBackgroundAudioEngine.stop() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (bn) "বন্ধ" else "Stop", color = Color(0xFFEF4444), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!hasPerm) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(18.dp))
                    .clickable { permLauncher.launch(mediaPerm) }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (bn) "ফোনের গান ও ভিডিও লোড করতে পারমিশন দিন" else "Allow media access to load local songs & videos", color = Color(0xFFFFB266), fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text(if (bn) "অনুমতি দিন" else "Allow", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Now Playing Background Deck
        BharatBackgroundAudioEngine.currentTrack?.let { cur ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0x44A855F7), Color(0x33FF9933))))
                    .liquidGlass(config, RoundedCornerShape(26.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("🎵 ${cur.title}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${cur.artist} • ${if (bn) "ব্যাকগ্রাউন্ড প্লে চালু" else "Background Play Active"}", color = Color(0xFF34D399), fontSize = 10.sp)
                    }
                    IconButton(
                        onClick = { BharatBackgroundAudioEngine.togglePlayPause() },
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFFF9933))
                    ) {
                        Icon(if (BharatBackgroundAudioEngine.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black)
                    }
                }
                Slider(
                    value = (BharatBackgroundAudioEngine.positionMs.toFloat() / BharatBackgroundAudioEngine.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                    onValueChange = { frac -> BharatBackgroundAudioEngine.seekTo((frac * BharatBackgroundAudioEngine.durationMs).toLong()) }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmtDur(BharatBackgroundAudioEngine.positionMs), color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(fmtDur(BharatBackgroundAudioEngine.durationMs), color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                var eqPresetLbl by remember {
                    mutableStateOf(
                        com.bharatos.launcher.system.BharatAudioEffectsEngine.getPresetNames()
                            .getOrElse(com.bharatos.launcher.system.BharatAudioEffectsEngine.getSelectedPresetIndex(context)) { "Normal" }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (com.bharatos.launcher.system.BharatAudioEffectsEngine.isAttached) "EQ: $eqPresetLbl (DSP Active)" else com.bharatos.launcher.system.BharatAudioEffectsEngine.statusMessage,
                        color = Color(0xFFD4AF37),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (bn) "প্রিসেট বদলান ›" else "Next EQ ›",
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            eqPresetLbl = com.bharatos.launcher.system.BharatAudioEffectsEngine.cyclePreset(context)
                        }.padding(start = 8.dp)
                    )
                }
            }
        }

        // Music / Video Switcher
        Row(
            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(if (bn) "🎵 মিউজিক (${audioList.size})" else "🎵 Music (${audioList.size})", if (bn) "🎬 ভিডিও (${videoList.size})" else "🎬 Videos (${videoList.size})").forEachIndexed { idx, lbl ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (tab == idx) Color(0xFFA855F7) else Color.Transparent)
                        .clickable { tab = idx; activeVideo = null }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (activeVideo != null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.Black)) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(activeVideo!!.uri)
                            start()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { activeVideo = null },
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.Close, null, tint = Color.White)
                }
            }
        } else {
            val shown = if (tab == 0) audioList else videoList
            if (shown.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (bn) "ডিভাইসে কোনো মিডিয়া ফাইল পাওয়া যায়নি" else "No local audio/video files found on device",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(shown, key = { "${it.isVideo}_${it.id}" }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(config, RoundedCornerShape(18.dp))
                                .clickable {
                                    if (item.isVideo) {
                                        BharatBackgroundAudioEngine.stop()
                                        activeVideo = item
                                    } else {
                                        BharatBackgroundAudioEngine.playTrack(context, item)
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x33A855F7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(if (item.isVideo) Icons.Rounded.Movie else Icons.Rounded.MusicNote, null, tint = Color(0xFFC084FC), modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${item.artist} • ${fmtDur(item.durationMs)}", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                            }
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF34D399))
                        }
                    }
                }
            }
        }
    }
}
