package com.bharatos.launcher.ui.apps

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.WallpaperEngine
import com.bharatos.launcher.ui.components.liquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DevicePhotoItem(val id: Long, val uri: Uri, val displayName: String)

/**
 * BharatOS Native Photos / Gallery App:
 * - Reads real phone photos & BharatOS Camera captures from MediaStore
 * - 3-column Liquid Glass gallery grid + full-screen viewer
 * - 1-tap "Set as BharatOS Wallpaper" & Share
 */
@Composable
fun BharatGalleryApp(
    config: LauncherConfig,
    onSetAsWallpaper: (Uri) -> Unit,
    onOpenCamera: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = config.language == "bn"

    var selectedPhoto by remember { mutableStateOf<DevicePhotoItem?>(null) }
    BackHandler(enabled = true) {
        if (selectedPhoto != null) selectedPhoto = null else onDismiss()
    }

    val mediaPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, mediaPerm) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
    }
    LaunchedEffect(Unit) {
        if (!hasPerm) permLauncher.launch(mediaPerm)
    }

    var photos by remember { mutableStateOf<List<DevicePhotoItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(hasPerm) {
        if (hasPerm) {
            loading = true
            photos = withContext(Dispatchers.IO) { queryDevicePhotos(context) }
            loading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0D14), Color(0xFF05070B))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFFFF9933), Color(0xFFEC4899)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    Column {
                        Text(if (bn) "BharatOS গ্যালারি" else "BharatOS Photos", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(if (bn) "${photos.size}টি ছবি" else "${photos.size} Photos", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                }
                Row {
                    IconButton(onClick = onOpenCamera) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera", tint = Color(0xFFFF9933))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            if (!hasPerm) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier
                            .padding(28.dp)
                            .liquidGlass(config, RoundedCornerShape(26.dp))
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, tint = Color(0xFFFF9933), modifier = Modifier.size(44.dp))
                        Text(if (bn) "গ্যালারি পারমিশন দিন" else "Allow Photos Access", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (bn) "আপনার ফোনের সব ছবি BharatOS গ্যালারিতে দেখতে অনুমতি দিন।" else "Grant media access to view all your photos inside BharatOS Photos.",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp
                        )
                        Button(
                            onClick = { permLauncher.launch(mediaPerm) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(if (bn) "অনুমতি দিন" else "Allow", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFFF9933))
                }
            } else if (photos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.PhotoCamera, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                        Text(if (bn) "এখনও কোনো ছবি নেই — BharatOS ক্যামেরা দিয়ে তুলুন!" else "No photos yet — snap one with BharatOS Camera!", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                        Button(
                            onClick = onOpenCamera,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(if (bn) "ক্যামেরা খুলুন" else "Open Camera", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(photos, key = { it.id }) { photo ->
                        GalleryPhotoThumb(
                            uri = photo.uri,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedPhoto = photo }
                        )
                    }
                }
            }
        }

        // Full-Screen Photo Viewer Modal
        AnimatedVisibility(visible = selectedPhoto != null, enter = fadeIn(), exit = fadeOut()) {
            selectedPhoto?.let { photo ->
                val fullBmp by produceState<ImageBitmap?>(initialValue = null, photo.uri) {
                    value = withContext(Dispatchers.IO) { decodeScaledUri(context, photo.uri, 1440)?.asImageBitmap() }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    if (fullBmp != null) {
                        Image(
                            bitmap = fullBmp!!,
                            contentDescription = photo.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                            .liquidGlass(config, RoundedCornerShape(50.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedPhoto = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Back", tint = Color.White)
                        }
                        Text(photo.displayName, color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            try {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/*"
                                    putExtra(Intent.EXTRA_STREAM, photo.uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(Intent.createChooser(share, "Share Photo"))
                            } catch (_: Throwable) {}
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Color.White)
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { WallpaperEngine.importCustomPhoto(context, photo.uri) }
                                if (ok) {
                                    onSetAsWallpaper(photo.uri)
                                    Toast.makeText(context, if (bn) "✓ BharatOS ওয়ালপেপার সেট হয়েছে!" else "✓ Applied as BharatOS Wallpaper!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp)
                    ) {
                        Icon(Icons.Rounded.Wallpaper, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (bn) "BharatOS ওয়ালপেপার সেট করুন" else "Set as BharatOS Wallpaper", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryPhotoThumb(uri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) { decodeScaledUri(context, uri, 320)?.asImageBitmap() }
    }
    Box(modifier = modifier.background(Color(0xFF151923)), contentAlignment = Alignment.Center) {
        if (bmp != null) {
            Image(bitmap = bmp!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

private fun queryDevicePhotos(context: Context): List<DevicePhotoItem> {
    val list = mutableListOf<DevicePhotoItem>()
    try {
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
        val cursor = context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )
        cursor?.use {
            val idCol = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            while (it.moveToNext() && list.size < 180) {
                val id = it.getLong(idCol)
                val name = it.getString(nameCol) ?: "Photo"
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                list.add(DevicePhotoItem(id, uri, name))
            }
        }
    } catch (_: Throwable) {}
    return list
}

private fun decodeScaledUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (_: Throwable) {
        null
    }
}
