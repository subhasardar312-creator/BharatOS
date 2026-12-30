package com.bharatos.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.AppFolder
import com.bharatos.launcher.data.InstalledApp
import com.bharatos.launcher.system.DeviceSystemHelper

/** Compact 1x1 OR ColorOS Enlarged 2x2 Smart Home Folder (direct-launch inner apps when enlarged!). */
@Composable
fun HomeFolderCell(
    folder: AppFolder,
    allApps: List<InstalledApp>,
    nothingMono: Boolean,
    config: com.bharatos.launcher.data.LauncherConfig? = null,
    iconSize: androidx.compose.ui.unit.Dp = 54.dp,
    enableInternalClick: Boolean = true,
    onLaunchDirectApp: ((InstalledApp) -> Unit)? = null,
    onClick: () -> Unit
) {
    val previewApps = remember(folder.packages, allApps) {
        folder.packages.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg } }.take(4)
    }
    val grayFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val shape = resolveAppIconShape(config?.iconShapeMode ?: 0, nothingMono)
    val boxSize = if (folder.enlarged) (iconSize * 1.24f).coerceAtMost(74.dp) else iconSize

    val folderInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (enableInternalClick) {
                    Modifier.clickable(
                        interactionSource = folderInteraction,
                        indication = null
                    ) { onClick() }
                } else Modifier
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(boxSize)
                .then(
                    if (config != null) Modifier.liquidGlass(config, shape, borderWidth = if (folder.enlarged) 1.5.dp else 1.dp)
                    else Modifier.clip(shape).background(Color(0xB8181C24)).border(1.dp, Color.White.copy(alpha = 0.24f), shape)
                )
                .padding(if (folder.enlarged) 6.dp else 7.dp),
            contentAlignment = Alignment.Center
        ) {
            if (previewApps.isEmpty()) {
                Icon(Icons.Rounded.Folder, contentDescription = folder.name, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(boxSize * 0.44f))
            } else {
                val miniSize = if (folder.enlarged) (boxSize * 0.38f).coerceIn(18.dp, 26.dp) else (boxSize * 0.32f).coerceIn(14.dp, 22.dp)
                val directTapEnabled = folder.enlarged && onLaunchDirectApp != null
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        previewApps.getOrNull(0)?.let { app ->
                            Image(
                                app.icon, null,
                                colorFilter = if (nothingMono) grayFilter else null,
                                modifier = Modifier
                                    .size(miniSize)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(if (directTapEnabled) Modifier.clickable { onLaunchDirectApp?.invoke(app) } else Modifier)
                            )
                        }
                        previewApps.getOrNull(1)?.let { app ->
                            Image(
                                app.icon, null,
                                colorFilter = if (nothingMono) grayFilter else null,
                                modifier = Modifier
                                    .size(miniSize)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(if (directTapEnabled) Modifier.clickable { onLaunchDirectApp?.invoke(app) } else Modifier)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        previewApps.getOrNull(2)?.let { app ->
                            Image(
                                app.icon, null,
                                colorFilter = if (nothingMono) grayFilter else null,
                                modifier = Modifier
                                    .size(miniSize)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(if (directTapEnabled) Modifier.clickable { onLaunchDirectApp?.invoke(app) } else Modifier)
                            )
                        }
                        if (folder.enlarged && folder.packages.size > 3) {
                            Box(
                                modifier = Modifier
                                    .size(miniSize)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .clickable { onClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.GridView, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        } else {
                            previewApps.getOrNull(3)?.let { app ->
                                Image(
                                    app.icon, null,
                                    colorFilter = if (nothingMono) grayFilter else null,
                                    modifier = Modifier
                                        .size(miniSize)
                                        .clip(RoundedCornerShape(6.dp))
                                        .then(if (directTapEnabled) Modifier.clickable { onLaunchDirectApp?.invoke(app) } else Modifier)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = if (folder.enlarged) "⊞ ${folder.name}" else folder.name,
            color = Color.White,
            fontSize = (config?.iconLabelSizeSp ?: 11).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Expanded Frosted-Glass Folder Popup Modal with Rename, Enlarge/Compact (ColorOS 2x2), Remove App, and Delete Folder. */
@Composable
fun FolderExpandedOverlay(
    folder: AppFolder,
    allApps: List<InstalledApp>,
    nothingMono: Boolean,
    lang: String,
    onLaunchApp: (InstalledApp) -> Unit,
    onRename: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onDeleteFolder: () -> Unit,
    onToggleEnlarged: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val folderApps = remember(folder.packages, allApps) {
        folder.packages.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg } }
    }
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(folder.name) { mutableStateOf(folder.name) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC807090D))
            .clickable { onDismiss() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(Color(0xF0151820))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(32.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingName) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    IconButton(onClick = {
                        if (nameDraft.isNotBlank()) onRename(nameDraft.trim())
                        editingName = false
                    }) {
                        Icon(Icons.Rounded.Check, contentDescription = "Save", tint = Color(0xFF34D399))
                    }
                } else {
                    Text(
                        text = folder.name,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { editingName = true }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // ColorOS Enlarged 2x2 Smart Folder Toggle
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (folder.enlarged) Color(0xFFFF9933) else Color.White.copy(alpha = 0.12f))
                                .clickable { onToggleEnlarged() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (folder.enlarged) (if (lang == "bn") "২×২ বড়" else "2×2 Large") else (if (lang == "bn") "১×১" else "1×1"),
                                color = if (folder.enlarged) Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { editingName = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            onDeleteFolder()
                            onDismiss()
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFFF4D54), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (folderApps.isEmpty()) {
                Text(
                    text = if (lang == "bn") "ফোল্ডারে কোনো অ্যাপ নেই" else "Folder is empty",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 24.dp).align(Alignment.CenterHorizontally)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    items(folderApps, key = { it.packageName }) { app ->
                        AppIconCell(
                            app = app,
                            nothingMono = nothingMono,
                            onClick = {
                                onDismiss()
                                onLaunchApp(app)
                            },
                            onLongClick = { onRemoveApp(app.packageName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (lang == "bn") "ফোল্ডার থেকে সরাতে অ্যাপে লং-প্রেস করুন" else "Long-press an app to remove from folder",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

/** Dialog to Add an App into an Existing or Brand-New Home Folder. */
@Composable
fun AddToFolderDialog(
    app: InstalledApp,
    folders: List<AppFolder>,
    lang: String,
    onAddToExisting: (String) -> Unit,
    onCreateNew: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151820),
        title = {
            Text(
                text = if (lang == "bn") "ফোল্ডারে যোগ করুন" else "Add to Folder",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(app.label, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.09f))
                            .clickable {
                                onAddToExisting(folder.id)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📁 ${folder.name}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("${folder.packages.size}", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text(if (lang == "bn") "নতুন ফোল্ডারের নাম..." else "New folder name...", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalName = newName.trim().ifBlank { if (lang == "bn") "আমার ফোল্ডার" else "My Folder" }
                    onCreateNew(finalName)
                    onDismiss()
                }
            ) {
                Text(if (lang == "bn") "+ নতুন তৈরি করুন" else "+ Create New", color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (lang == "bn") "বাতিল" else "Cancel", color = Color.White.copy(alpha = 0.7f))
            }
        }
    )
}

/** App Lock & Hidden Space Authentication Dialog (Native Biometric + 4-Digit BharatOS PIN Pad). */
@Composable
fun AppLockAuthOverlay(
    title: String,
    expectedPin: String,
    useBiometric: Boolean,
    lang: String,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var entered by remember { mutableStateOf("") }
    var wrongError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (useBiometric) {
            DeviceSystemHelper.promptBiometric(
                context = context,
                title = title,
                subtitle = if (lang == "bn") "ফিঙ্গারপ্রিন্ট দিয়ে আনলক করুন" else "Authenticate with Fingerprint",
                onSuccess = {
                    DeviceSystemHelper.vibrateHaptic(context, 24L)
                    onUnlocked()
                },
                onFallbackToPin = {}
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEB080A0F))
            .clickable { onDismiss() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(Color(0xFF141821))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(32.dp))
                .clickable(enabled = false) {}
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFFF9933), modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (wrongError) {
                    if (lang == "bn") "ভুল পিন! আবার চেষ্টা করুন (ডিফল্ট: 1234)" else "Wrong PIN! Try again (Default: 1234)"
                } else {
                    if (lang == "bn") "৪-সংখ্যার পিন দিন অথবা ফিঙ্গারপ্রিন্ট ব্যবহার করুন" else "Enter 4-digit PIN or use Biometric"
                },
                color = if (wrongError) Color(0xFFFF4D54) else Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4 PIN Dots
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(4) { i ->
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (i < entered.length) Color.White else Color.White.copy(alpha = 0.18f))
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Numeric Keypad
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("FP", "0", "⌫"))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.1f))
                                    .clickable {
                                        DeviceSystemHelper.vibrateHaptic(context, 12L)
                                        when (key) {
                                            "⌫" -> {
                                                if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                                wrongError = false
                                            }
                                            "FP" -> {
                                                DeviceSystemHelper.promptBiometric(
                                                    context = context,
                                                    title = title,
                                                    subtitle = if (lang == "bn") "ফিঙ্গারপ্রিন্ট যাচাই করুন" else "Verify Fingerprint",
                                                    onSuccess = onUnlocked,
                                                    onFallbackToPin = {}
                                                )
                                            }
                                            else -> {
                                                if (entered.length < 4) {
                                                    entered += key
                                                    wrongError = false
                                                    if (entered.length == 4) {
                                                        if (entered == expectedPin) {
                                                            onUnlocked()
                                                        } else {
                                                            wrongError = true
                                                            entered = ""
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (key == "FP") {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = "Fingerprint", tint = Color(0xFF34D399), modifier = Modifier.size(26.dp))
                                } else {
                                    Text(text = key, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = onDismiss) {
                Text(if (lang == "bn") "বাতিল" else "Cancel", color = Color.White.copy(alpha = 0.65f))
            }
        }
    }
}

/** Secret Hidden Space Vault showing hidden apps with 1-tap Launch or Unhide. */
@Composable
fun HiddenSpaceOverlay(
    hiddenApps: List<InstalledApp>,
    nothingMono: Boolean,
    lang: String,
    onLaunchApp: (InstalledApp) -> Unit,
    onUnhideApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5090B10))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("BHARAT OS VAULT", color = Color(0xFFFF9933), fontSize = 10.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.6.sp)
                Text(if (lang == "bn") "হাইড করা অ্যাপ (${hiddenApps.size})" else "Hidden Space (${hiddenApps.size})", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (hiddenApps.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (lang == "bn") "কোনো অ্যাপ হাইড করা নেই।\nহোমে যেকোনো অ্যাপে লং-প্রেস করে Hide করুন।" else "No hidden apps.\nLong-press any app on Home to hide it.",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(hiddenApps, key = { it.packageName }) { app ->
                    AppIconCell(
                        app = app,
                        nothingMono = nothingMono,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onUnhideApp(app.packageName) }
                    )
                }
            }
            Text(
                text = if (lang == "bn") "আন-হাইড করতে অ্যাপে লং-প্রেস করুন" else "Long-press an app to Unhide",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
