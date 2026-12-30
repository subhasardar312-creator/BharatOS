package com.bharatos.launcher.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed class PreviewTarget {
    data class Local(val spec: WallpaperSpec) : PreviewTarget()
    data class Online(val item: OnlineWallpaperItem) : PreviewTarget()
}

/**
 * BharatOS Real HD Photo Wallpaper Store & Studio:
 * - 13 Built-In Offline 8K Photography Wallpapers (Nature, Flowers, Ocean, Aurora, Taj Mahal, Royal Bengal Tiger)
 * - Unlimited Live Online HD Photography Browser across 8 Categories + Live Search (Nature, Flowers, Wildlife, Space, Cities, Cars, India)
 * - Phone Gallery photo picker & Animated Live Weather Wallpaper
 * - Full-screen Lock / Home interactive preview + 1-Tap Apply (saves permanently offline & syncs Android System Wallpaper!)
 */
@Composable
fun WallpaperGalleryOverlay(
    config: LauncherConfig,
    weather: WeatherSnapshot,
    timeText: String,
    dateText: String,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = config.language == "bn"

    var selectedCategory by remember { mutableStateOf(WpCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var committedOnlineQuery by remember { mutableStateOf(WpCategory.ALL.onlineQuery) }
    var onlineItems by remember { mutableStateOf<List<OnlineWallpaperItem>>(emptyList()) }
    var loadingOnline by remember { mutableStateOf(false) }
    var applyingOnline by remember { mutableStateOf(false) }

    var previewTarget by remember { mutableStateOf<PreviewTarget?>(null) }
    var previewAsLock by remember { mutableStateOf(true) }

    // Fetch live HD photography from Wikimedia Commons whenever category or search changes
    LaunchedEffect(selectedCategory, committedOnlineQuery) {
        if (selectedCategory == WpCategory.MINIMAL && searchQuery.isBlank()) {
            onlineItems = emptyList()
            loadingOnline = false
            return@LaunchedEffect
        }
        loadingOnline = true
        val q = if (searchQuery.isNotBlank()) committedOnlineQuery else selectedCategory.onlineQuery
        onlineItems = WallpaperEngine.searchOnlineWallpapers(q, limit = 28)
        loadingOnline = false
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { WallpaperEngine.importCustomPhoto(context, uri) }
                if (ok) {
                    val rev = System.currentTimeMillis()
                    onUpdateConfig(config.copy(wallpaperId = WallpaperEngine.CUSTOM_PHOTO, customWallpaperRev = rev))
                    DeviceSystemHelper.vibrateHaptic(context, 20L)
                    Toast.makeText(
                        context,
                        if (bn) "✓ আপনার গ্যালারির ছবি ওয়ালপেপার হিসেবে সেট হয়েছে!" else "✓ Gallery photo applied!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(context, if (bn) "ছবিটি লোড করা যায়নি" else "Could not load photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val localFiltered = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        WallpaperEngine.catalog.filter { spec ->
            val catOk = selectedCategory == WpCategory.ALL || spec.category == selectedCategory
            val qOk = q.isEmpty() ||
                spec.nameBn.lowercase().contains(q) ||
                spec.nameEn.lowercase().contains(q) ||
                spec.category.en.lowercase().contains(q)
            catOk && qOk
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070A10))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Liquid Glass Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .liquidGlass(config, RoundedCornerShape(24.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column {
                        Text(
                            text = if (bn) "BharatOS HD ওয়ালপেপার স্টোর" else "BharatOS HD Wallpapers",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (bn) "প্রকৃতি • ফুল • পাহাড় • সমুদ্র • সূর্যাস্ত • অনলাইন HD ফটো" else "Nature • Flowers • Ocean • Wildlife • Unlimited HD Photos",
                            color = Color(0xFF34D399),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = {
                        val pick = WallpaperEngine.catalog.random()
                        onUpdateConfig(config.copy(wallpaperId = pick.id))
                        DeviceSystemHelper.vibrateHaptic(context, 18L)
                        Toast.makeText(context, "✓ ${if (bn) pick.nameBn else pick.nameEn}", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFFF9933).copy(alpha = 0.22f))
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = Color(0xFFFF9933))
                }
            }

            // Quick Actions: Gallery Photo + Live Weather
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlass(config, RoundedCornerShape(18.dp))
                        .clickable { galleryPicker.launch("image/*") }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, tint = Color(0xFFFF9933), modifier = Modifier.size(19.dp))
                    Column {
                        Text(
                            text = if (bn) "গ্যালারি ফটো" else "My Gallery",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (bn) "নিজের ছবি সেট করুন" else "Pick own photo",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 10.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (config.wallpaperId == WallpaperEngine.WEATHER_LIVE) {
                                Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            } else {
                                Modifier.liquidGlass(config, RoundedCornerShape(18.dp))
                            }
                        )
                        .clickable {
                            onUpdateConfig(config.copy(wallpaperId = WallpaperEngine.WEATHER_LIVE))
                            Toast.makeText(context, if (bn) "✓ লাইভ ওয়েদার ওয়ালপেপার চালু" else "✓ Live Weather Wallpaper", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WbSunny, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(19.dp))
                    Column {
                        Text(
                            text = if (bn) "লাইভ ওয়েদার" else "Live Weather",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${weather.tempC}°C • ${if (bn) weather.labelBn else weather.labelEn}",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Live HD Photo Search Bar (search any flower, mountain, animal, car, space, etc.)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .liquidGlass(config, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = Color(0xFFFF9933), modifier = Modifier.size(19.dp))
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (bn) "যেকোনো HD ফটো খুঁজুন (যেমন: rose, waterfall, lotus, peacock, moon)..."
                            else "Search unlimited HD photos (rose, waterfall, mountain, peacock, car)...",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                if (searchQuery.isNotBlank()) {
                    IconButton(
                        onClick = { committedOnlineQuery = searchQuery.trim() },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowForward, contentDescription = "Search", tint = Color(0xFF34D399), modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = {
                            searchQuery = ""
                            committedOnlineQuery = selectedCategory.onlineQuery
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Category Filter Chips (Nature, Flowers, Ocean, India, Wildlife, Space, City & Cars, Liquid Studio)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(WpCategory.entries) { cat ->
                    val active = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(Color(0xFFFF9933), Color(0xFF138808)))
                                else Brush.horizontalGradient(listOf(Color(0xFF171D28), Color(0xFF131720)))
                            )
                            .border(1.dp, if (active) Color.White.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(50.dp))
                            .clickable {
                                selectedCategory = cat
                                searchQuery = ""
                                committedOnlineQuery = cat.onlineQuery
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (bn) cat.bn else cat.en,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Unified Crisp 3-Column HD Photography Grid (Offline Masterpieces + Live Online HD Photography!)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (localFiltered.isNotEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        Text(
                            text = if (bn) "✨ অফলাইন ৮K ফটোগ্রাফি কালেকশন (${localFiltered.size})" else "✨ Offline 8K Photography Collection (${localFiltered.size})",
                            color = Color(0xFFFFB266),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                        )
                    }
                    items(localFiltered, key = { "loc_${it.id}" }) { spec ->
                        val active = config.wallpaperId == spec.id
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.58f)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) Color(0xFFFF9933) else Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { previewTarget = PreviewTarget.Local(spec) }
                        ) {
                            WallpaperThumbnail(wallpaperId = spec.id, rev = 0L, modifier = Modifier.fillMaxSize())
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                                    .padding(horizontal = 7.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = if (bn) spec.nameBn else spec.nameEn,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF138808)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }

                // Online Unlimited HD Photography Section
                item(span = { GridItemSpan(3) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (bn) "🌐 লাইভ অনলাইন HD ফটো (${onlineItems.size}+)" else "🌐 Live Online HD Photography (${onlineItems.size}+)",
                            color = Color(0xFF38BDF8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (loadingOnline) {
                            CircularProgressIndicator(color = Color(0xFF38BDF8), strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                items(onlineItems, key = { "net_${it.pageId}" }) { item ->
                    OnlineWallpaperTile(
                        item = item,
                        onClick = { previewTarget = PreviewTarget.Online(item) }
                    )
                }
            }
        }

        // Full-Screen Live Preview Modal (Lock / Home Toggle + 1-Tap Apply)
        AnimatedVisibility(
            visible = previewTarget != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val target = previewTarget
            if (target != null) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    when (target) {
                        is PreviewTarget.Local -> {
                            BharatWallpaperBackdrop(
                                wallpaperId = target.spec.id,
                                weather = weather,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        is PreviewTarget.Online -> {
                            val bmp by produceState<ImageBitmap?>(initialValue = null, target.item.fullUrl) {
                                value = WallpaperEngine.loadOnlineBitmap(context, target.item.thumbUrl)?.asImageBitmap()
                                WallpaperEngine.loadOnlineBitmap(context, target.item.fullUrl)?.asImageBitmap()?.let { value = it }
                            }
                            if (bmp != null) {
                                Image(bitmap = bmp!!, contentDescription = target.item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = Color(0xFFFF9933))
                                }
                            }
                        }
                    }

                    // Simulated Lock or Home overlay preview
                    if (previewAsLock) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 62.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(dateText, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(timeText, color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // Top Preview Controls
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { previewTarget = null },
                            modifier = Modifier.liquidGlass(config, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White)
                        }
                        Row(
                            modifier = Modifier.liquidGlass(config, RoundedCornerShape(50.dp)).padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(true to (if (bn) "লক স্ক্রিন" else "Lock"), false to (if (bn) "হোম স্ক্রিন" else "Home")).forEach { (isLock, lbl) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(if (previewAsLock == isLock) Color.White else Color.Transparent)
                                        .clickable { previewAsLock = isLock }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(lbl, color = if (previewAsLock == isLock) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Bottom Liquid Glass Apply Bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(16.dp)
                            .liquidGlass(config, RoundedCornerShape(26.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val title = when (target) {
                            is PreviewTarget.Local -> if (bn) target.spec.nameBn else target.spec.nameEn
                            is PreviewTarget.Online -> target.item.title
                        }
                        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                when (target) {
                                    is PreviewTarget.Local -> {
                                        onUpdateConfig(config.copy(wallpaperId = target.spec.id))
                                        DeviceSystemHelper.vibrateHaptic(context, 22L)
                                        Toast.makeText(context, if (bn) "✓ HD ওয়ালপেপার সেট হয়েছে!" else "✓ HD Wallpaper applied!", Toast.LENGTH_SHORT).show()
                                        previewTarget = null
                                    }
                                    is PreviewTarget.Online -> {
                                        if (applyingOnline) return@Button
                                        applyingOnline = true
                                        scope.launch {
                                            val ok = WallpaperEngine.importOnlinePhoto(context, target.item.fullUrl)
                                            applyingOnline = false
                                            if (ok) {
                                                val rev = System.currentTimeMillis()
                                                onUpdateConfig(config.copy(wallpaperId = WallpaperEngine.CUSTOM_PHOTO, customWallpaperRev = rev))
                                                DeviceSystemHelper.vibrateHaptic(context, 24L)
                                                Toast.makeText(context, if (bn) "✓ অনলাইন HD ওয়ালপেপার সেভ ও সেট হয়েছে!" else "✓ HD Photo saved & applied!", Toast.LENGTH_SHORT).show()
                                                previewTarget = null
                                            } else {
                                                Toast.makeText(context, if (bn) "ডাউনলোড ব্যর্থ — ইন্টারনেট চেক করুন" else "Download failed — check connection", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            if (applyingOnline) {
                                CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (bn) "HD ডাউনলোড হচ্ছে..." else "Downloading HD...", color = Color.Black, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.CheckCircle, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (bn) "হোম ও লক স্ক্রিনে সেট করুন" else "Apply to Home & Lock Screen",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineWallpaperTile(
    item: OnlineWallpaperItem,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(initialValue = null, item.thumbUrl) {
        value = WallpaperEngine.loadOnlineBitmap(context, item.thumbUrl)?.asImageBitmap()
    }
    Box(
        modifier = Modifier
            .aspectRatio(0.58f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF141822))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp!!,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Image, null, tint = Color.White.copy(alpha = 0.25f), modifier = Modifier.size(22.dp))
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Text(
                text = item.title,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
