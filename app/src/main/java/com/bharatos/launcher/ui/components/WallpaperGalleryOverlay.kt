package com.bharatos.launcher.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.system.WallpaperEngine
import com.bharatos.launcher.system.WallpaperSpec
import com.bharatos.launcher.system.WeatherSnapshot
import com.bharatos.launcher.system.WpCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen BharatOS Wallpaper Store & Studio:
 * - 288+ built-in procedural HD Wallpapers across 6 categories & 16 palettes
 * - Phone Gallery custom photo import (persisted across reboots)
 * - Live Weather Wallpaper toggle & Random Shuffle
 * - Full-screen Home / Lock Screen live preview before applying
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
    var selectedPaletteId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var previewSpec by remember { mutableStateOf<WallpaperSpec?>(null) }
    var previewAsLock by remember { mutableStateOf(true) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    WallpaperEngine.importCustomPhoto(context, uri)
                }
                if (ok) {
                    val rev = System.currentTimeMillis()
                    onUpdateConfig(
                        config.copy(
                            wallpaperId = WallpaperEngine.CUSTOM_PHOTO,
                            customWallpaperRev = rev
                        )
                    )
                    DeviceSystemHelper.vibrateHaptic(context, 20L)
                    Toast.makeText(
                        context,
                        if (bn) "✓ আপনার গ্যালারির ছবি ওয়ালপেপার হিসেবে সেট হয়েছে!" else "✓ Gallery photo applied!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        if (bn) "ছবিটি লোড করা যায়নি" else "Could not load photo",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val filteredWallpapers = remember(selectedCategory, selectedPaletteId, searchQuery) {
        val q = searchQuery.trim().lowercase()
        WallpaperEngine.catalog.filter { spec ->
            val catOk = selectedCategory == WpCategory.ALL || spec.kind.category == selectedCategory
            val palOk = selectedPaletteId == null || spec.palette.id == selectedPaletteId
            val queryOk = q.isEmpty() ||
                spec.nameBn.lowercase().contains(q) ||
                spec.nameEn.lowercase().contains(q) ||
                spec.kind.en.lowercase().contains(q) ||
                spec.palette.en.lowercase().contains(q)
            catOk && palOk && queryOk
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C10))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column {
                        Text(
                            text = if (bn) "BharatOS ওয়ালপেপার স্টোর" else "BharatOS Wallpaper Store",
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (bn) "${WallpaperEngine.catalog.size}+ HD ওয়ালপেপার • লাইভ ওয়েদার • গ্যালারি ফটো" else "${WallpaperEngine.catalog.size}+ HD Wallpapers • Live Weather • Gallery",
                            color = Color(0xFF34D399),
                            fontSize = 11.sp
                        )
                    }
                }

                // 1-Tap Random Shuffle Button
                IconButton(
                    onClick = {
                        val pick = WallpaperEngine.catalog.random()
                        onUpdateConfig(config.copy(wallpaperId = pick.id))
                        DeviceSystemHelper.vibrateHaptic(context, 18L)
                        Toast.makeText(
                            context,
                            "✓ ${if (bn) pick.nameBn else pick.nameEn}",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFFF9933).copy(alpha = 0.2f))
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = Color(0xFFFF9933))
                }
            }

            // Quick Action Hero Strip: Gallery Photo + Live Weather + Auto-Shuffle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Pick from Phone Gallery
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (config.wallpaperId == WallpaperEngine.CUSTOM_PHOTO)
                                Brush.horizontalGradient(listOf(Color(0xFFFF9933), Color(0xFFE85D04)))
                            else Brush.horizontalGradient(listOf(Color(0xFF1A1F2C), Color(0xFF151822)))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        .clickable { galleryPicker.launch("image/*") }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = if (config.wallpaperId == WallpaperEngine.CUSTOM_PHOTO) Color.Black else Color(0xFFFF9933),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (bn) "গ্যালারি ছবি" else "My Photo",
                            color = if (config.wallpaperId == WallpaperEngine.CUSTOM_PHOTO) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (bn) "ফোন থেকে নিন" else "From gallery",
                            color = if (config.wallpaperId == WallpaperEngine.CUSTOM_PHOTO) Color.Black.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.55f),
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }

                // Live Weather Wallpaper
                val liveActive = config.wallpaperId == WallpaperEngine.WEATHER_LIVE
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (liveActive)
                                Brush.horizontalGradient(listOf(Color(0xFF0A84FF), Color(0xFF0284C7)))
                            else Brush.horizontalGradient(listOf(Color(0xFF1A1F2C), Color(0xFF151822)))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        .clickable {
                            val next = if (liveActive) WallpaperEngine.DEFAULT_ID else WallpaperEngine.WEATHER_LIVE
                            onUpdateConfig(config.copy(wallpaperId = next))
                            DeviceSystemHelper.vibrateHaptic(context, 16L)
                        }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Cloud,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (bn) "লাইভ ওয়েদার" else "Live Weather",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "${weather.tempC}°C • ${if (liveActive) "ON" else "OFF"}",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // Search + Auto-Shuffle Toggle Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (bn) "ওয়ালপেপার খুঁজুন (তিরঙ্গা, তাজ, অরোরা, স্পেস...)" else "Search 288+ wallpapers...",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFF9933),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        focusedContainerColor = Color(0xFF151820),
                        unfocusedContainerColor = Color(0xFF151820)
                    ),
                    modifier = Modifier.weight(1f)
                )

                FilterChip(
                    selected = config.autoShuffleWallpaper,
                    onClick = {
                        onUpdateConfig(config.copy(autoShuffleWallpaper = !config.autoShuffleWallpaper))
                        DeviceSystemHelper.vibrateHaptic(context, 14L)
                    },
                    label = {
                        Text(
                            if (bn) "অটো চেঞ্জ" else "Auto",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Autorenew, null, modifier = Modifier.size(15.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF138808),
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = Color(0xFF151820),
                        labelColor = Color.White.copy(alpha = 0.78f),
                        iconColor = Color.White.copy(alpha = 0.78f)
                    )
                )
            }

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(WpCategory.entries) { cat ->
                    val active = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (active) Color(0xFFFF9933) else Color(0xFF161A24))
                            .border(1.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(50.dp))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (bn) cat.bn else cat.en,
                            color = if (active) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 16 Color Palette Swatch Filter Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp, top = 2.dp)
            ) {
                item {
                    val allActive = selectedPaletteId == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (allActive) Color.White else Color(0xFF161A24))
                            .clickable { selectedPaletteId = null }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (bn) "সব রঙ (${filteredWallpapers.size})" else "All Colors (${filteredWallpapers.size})",
                            color = if (allActive) Color.Black else Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                items(WallpaperEngine.palettes) { pal ->
                    val active = selectedPaletteId == pal.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (active) Color.White.copy(alpha = 0.22f) else Color(0xFF161A24))
                            .border(1.dp, if (active) Color.White else Color.White.copy(alpha = 0.10f), RoundedCornerShape(50.dp))
                            .clickable { selectedPaletteId = if (active) null else pal.id }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(pal.a1))
                        )
                        Text(
                            text = if (bn) pal.bn else pal.en,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // 3-Column HD Wallpaper Preview Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredWallpapers, key = { it.id }) { spec ->
                    val isSelected = config.wallpaperId == spec.id
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.49f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color(0xFF34D399) else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { previewSpec = spec }
                    ) {
                        WallpaperThumbnail(
                            wallpaperId = spec.id,
                            rev = config.customWallpaperRev,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Bottom Label Gradient
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 7.dp)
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

                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF34D399)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Active",
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Live Wallpaper Preview Modal (Home / Lock Preview + 1-Tap Apply)
        AnimatedVisibility(
            visible = previewSpec != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            previewSpec?.let { spec ->
                Box(modifier = Modifier.fillMaxSize()) {
                    BharatWallpaperBackdrop(
                        wallpaperId = spec.id,
                        weather = weather,
                        modifier = Modifier.fillMaxSize(),
                        rev = config.customWallpaperRev
                    )

                    // Simulated Lock Screen or Home Screen Preview Overlay
                    if (previewAsLock) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = dateText,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = timeText,
                                color = Color.White,
                                fontSize = 84.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-3).sp
                            )
                        }
                    } else {
                        // Simulated Home Screen Dock + Icons preview
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 48.dp, start = 24.dp, end = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color.Black.copy(alpha = 0.36f))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                                    .padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(timeText, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text(dateText, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                                }
                                Text("${weather.tempC}°C", color = Color(0xFFFF9933), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Top Preview Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { previewSpec = null },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f))
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(if (previewAsLock) Color.White else Color.Transparent)
                                    .clickable { previewAsLock = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (bn) "লক স্ক্রিন" else "Lock Screen",
                                    color = if (previewAsLock) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(if (!previewAsLock) Color.White else Color.Transparent)
                                    .clickable { previewAsLock = false }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (bn) "হোম স্ক্রিন" else "Home Screen",
                                    color = if (!previewAsLock) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Bottom Apply Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(18.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0xE612151E))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(26.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (bn) spec.nameBn else spec.nameEn,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${if (bn) spec.kind.category.bn else spec.kind.category.en} • BharatOS HD Engine",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.sp
                                )
                            }
                            if (config.wallpaperId == spec.id) {
                                Text(
                                    text = if (bn) "✓ সেট করা আছে" else "✓ Active",
                                    color = Color(0xFF34D399),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onUpdateConfig(config.copy(wallpaperId = spec.id))
                                DeviceSystemHelper.vibrateHaptic(context, 22L)
                                Toast.makeText(
                                    context,
                                    if (bn) "✓ হোম ও লক স্ক্রিনে ওয়ালপেপার সেট হয়েছে!" else "✓ Applied to Home & Lock Screen!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                previewSpec = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (bn) "হোম ও লক স্ক্রিনে সেট করুন" else "Apply to Home & Lock Screen",
                                color = Color.Black,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
