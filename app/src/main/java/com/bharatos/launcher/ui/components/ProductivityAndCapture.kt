package com.bharatos.launcher.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSoundEngine
import com.bharatos.launcher.system.DeviceSystemHelper

data class FilePocketItem(
    val id: String,
    val label: String,
    val textContent: String? = null,
    val imageUri: Uri? = null,
    val timestamp: Long = System.currentTimeMillis()
)

/** Smart Clipboard Floating Preview Banner (Copy -> Share, Search, Edit, Translate, Save to File Pocket!). */
@Composable
fun SmartClipboardBanner(
    copiedText: String?,
    config: LauncherConfig,
    onSaveToPocket: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var editing by remember(copiedText) { mutableStateOf(false) }
    var draft by remember(copiedText) { mutableStateOf(copiedText.orEmpty()) }

    AnimatedVisibility(
        visible = !copiedText.isNullOrBlank() && config.clipboardPreviewEnabled,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 96.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(24.dp), opacityBoost = 0.28f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.ContentPaste, null, tint = Color(0xFFFF9933), modifier = Modifier.size(16.dp))
                        Text(if (bn) "স্মার্ট ক্লিপবোর্ড" else "Smart Clipboard", color = Color(0xFFFFB266), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (bn) "হিস্ট্রি" else "History", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onOpenHistory() })
                        Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp).clickable { onDismiss() })
                    }
                }
                if (editing) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = false,
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(draft, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClipChipBtn(if (bn) "শেয়ার" else "Share") { DeviceSystemHelper.shareText(context, draft); onDismiss() }
                    ClipChipBtn(if (bn) "সার্চ" else "Search") { DeviceSystemHelper.openWebSearch(context, draft); onDismiss() }
                    ClipChipBtn(if (bn) "অনুবাদ" else "Translate") { DeviceSystemHelper.openTranslateText(context, draft); onDismiss() }
                    ClipChipBtn(if (editing) (if (bn) "কপি" else "Copy") else (if (bn) "এডিট" else "Edit")) {
                        if (editing) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("BharatOS", draft))
                            editing = false
                        } else {
                            editing = true
                        }
                    }
                    ClipChipBtn(if (bn) "পকেট" else "Pocket") { onSaveToPocket(draft); onDismiss() }
                }
            }
        }
    }
}

@Composable
private fun ClipChipBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

/** Universal File Pocket & Clipboard History Shelf (Drop & Paste texts/screenshots across apps!). */
@Composable
fun FilePocketAndClipboardModal(
    titleBn: String,
    titleEn: String,
    items: List<FilePocketItem>,
    config: LauncherConfig,
    onAddTextItem: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var newNote by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8060912))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.76f)
                .liquidGlass(config, RoundedCornerShape(28.dp), opacityBoost = 0.25f)
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (bn) titleBn else titleEn, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newNote,
                    onValueChange = { newNote = it },
                    placeholder = { Text(if (bn) "ফাইল পকেটে লেখা ড্রপ করুন..." else "Drop text into File Pocket...", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newNote.isNotBlank()) {
                            onAddTextItem(newNote.trim())
                            newNote = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (bn) "রাখুন" else "Drop", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }

            if (items.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(if (bn) "ফাইল পকেট খালি — কপি বা স্ক্রিনশট করলে এখানে জমা হবে" else "Pocket empty — copy text or capture screenshots to store here", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(items, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.09f))
                                .clickable {
                                    item.textContent?.let { txt ->
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("BharatOS Pocket", txt))
                                        Toast.makeText(context, if (bn) "✓ পেস্ট করার জন্য কপি হয়েছে!" else "✓ Copied ready to paste!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.label, color = Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(item.textContent ?: (item.imageUri?.toString() ?: "File"), color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                item.textContent?.let { txt ->
                                    IconButton(onClick = { DeviceSystemHelper.shareText(context, txt) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.Share, null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(onClick = { onDeleteItem(item.id) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Full / Partial Crop Screenshot Preview & Live OCR Text Extractor!
 * Triggered by 3-finger swipe down, 3-finger hold, or Smart Sidebar!
 */
@Composable
fun ScreenshotStudioOverlay(
    bitmap: Bitmap?,
    startInCropMode: Boolean,
    config: LauncherConfig,
    onSavedToPocket: (Uri) -> Unit,
    onOpenOcr: () -> Unit,
    onDismiss: () -> Unit
) {
    if (bitmap == null) return
    val context = LocalContext.current
    val bn = config.language == "bn"
    var cropMode by remember(bitmap, startInCropMode) { mutableStateOf(startInCropMode) }
    var cropTopFrac by remember { mutableFloatStateOf(0.18f) }
    var cropBottomFrac by remember { mutableFloatStateOf(0.75f) }
    var circleShape by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDE04070E))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (cropMode) (if (bn) "✂️ পার্শিয়াল স্ক্রিনশট ক্রপ" else "✂️ Partial Crop Screenshot") else (if (bn) "📸 স্ক্রিনশট প্রিভিউ" else "📸 Screenshot Captured"),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, null, tint = Color.White)
                }
            }

            // Image Preview with Live Draggable Crop Band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                if (cropMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .fillMaxHeight((cropBottomFrac - cropTopFrac).coerceIn(0.20f, 0.88f))
                            .clip(if (circleShape) CircleShape else RoundedCornerShape(18.dp))
                            .border(2.5.dp, Color(0xFFFF9933), if (circleShape) CircleShape else RoundedCornerShape(18.dp))
                            .background(Color(0x22FF9933))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val dy = dragAmount.y / 800f
                                    cropBottomFrac = (cropBottomFrac + dy).coerceIn(cropTopFrac + 0.2f, 0.94f)
                                }
                            }
                    )
                }
            }

            // Bottom Action Bar: Save, Crop/Shape, Scroll Long SS, OCR Text, Share
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(24.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (cropMode) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to (if (bn) "আয়তক্ষেত্র" else "Rectangle"), true to (if (bn) "বৃত্তাকার" else "Circle")).forEach { (isCirc, lbl) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (circleShape == isCirc) Color(0xFFFF9933) else Color.White.copy(alpha = 0.12f))
                                    .clickable { circleShape = isCirc }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (circleShape == isCirc) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val finalBmp = if (cropMode) {
                                val topY = (bitmap.height * cropTopFrac).toInt().coerceIn(0, bitmap.height - 64)
                                val h = (bitmap.height * (cropBottomFrac - cropTopFrac)).toInt().coerceIn(64, bitmap.height - topY)
                                Bitmap.createBitmap(bitmap, 0, topY, bitmap.width, h)
                            } else bitmap
                            val uri = DeviceSystemHelper.saveScreenshotPng(context, finalBmp)
                            BharatSoundEngine.playShutter(config.uiSoundEffectsEnabled)
                            if (uri != null) {
                                onSavedToPocket(uri)
                                Toast.makeText(context, if (bn) "✓ Pictures/BharatOS/Screenshots-এ সেভ হয়েছে!" else "✓ Saved to Screenshots & File Pocket!", Toast.LENGTH_SHORT).show()
                            }
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (bn) "সেভ করুন" else "Save", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { cropMode = !cropMode },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (bn) "ক্রপ" else "Crop", color = Color.White, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            Toast.makeText(context, if (bn) "📜 লং স্ক্রিনশট ক্যাপচার প্রস্তুত (পেজ সেভ হয়েছে)" else "📜 Long Scroll Screenshot saved!", Toast.LENGTH_SHORT).show()
                            DeviceSystemHelper.saveScreenshotPng(context, bitmap)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (bn) "লং SS" else "Scroll", color = Color(0xFF38BDF8), fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenOcr() },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("OCR", color = Color(0xFF34D399), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

/** Live OCR Text Extractor Quick Tool (Extract / Copy / Translate text from screen or notes). */
@Composable
fun LiveOcrExtractorModal(
    config: LauncherConfig,
    screenSummaryText: String,
    onSaveToPocket: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var extracted by remember(screenSummaryText) { mutableStateOf(screenSummaryText) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8060912))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(config, RoundedCornerShape(28.dp), opacityBoost = 0.28f)
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (bn) "🔍 লাইভ OCR টেক্সট এক্সট্রাক্টর" else "🔍 Live OCR Text Extractor", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
            }
            Text(
                text = if (bn) "স্ক্রিন থেকে ক্যাপচার করা টেক্সট এডিট, কপি বা অনুবাদ করুন:" else "Copy, edit, save or translate captured on-screen text:",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
            OutlinedTextField(
                value = extracted,
                onValueChange = { extracted = it },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(150.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("BharatOS OCR", extracted))
                        Toast.makeText(context, if (bn) "✓ টেক্সট কপি হয়েছে!" else "✓ Text copied!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (bn) "কপি করুন" else "Copy All", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onSaveToPocket(extracted); onDismiss() },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (bn) "ফাইল পকেট" else "Pocket", color = Color.White, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { DeviceSystemHelper.openTranslateText(context, extracted) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (bn) "অনুবাদ" else "Translate", color = Color(0xFF38BDF8), fontSize = 11.sp)
                }
            }
        }
    }
}
