package com.bharatos.launcher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.ui.Strings

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconCell(
    app: InstalledApp,
    nothingMono: Boolean,
    showLabel: Boolean = true,
    iconSize: Dp = 54.dp,
    iconShapeMode: Int = 0,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val grayFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "icon_bounce"
    )
    val outerShape = when {
        nothingMono || iconShapeMode == 2 -> CircleShape
        iconShapeMode == 1 -> RoundedCornerShape(22.dp)
        iconShapeMode == 3 -> RoundedCornerShape(10.dp)
        else -> RoundedCornerShape(16.dp)
    }

    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(outerShape)
                .background(if (nothingMono) Color(0xE016181D) else Color.White.copy(alpha = 0.14f))
                .border(
                    width = 1.dp,
                    color = if (nothingMono) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.18f),
                    shape = outerShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                colorFilter = if (nothingMono) grayFilter else null,
                modifier = Modifier
                    .size(if (nothingMono) iconSize * 0.62f else iconSize * 0.82f)
                    .clip(if (nothingMono || iconShapeMode == 2) CircleShape else RoundedCornerShape(12.dp))
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun EdgePanelOverlay(
    apps: List<InstalledApp>,
    config: LauncherConfig,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onUpdateNote: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var noteDraft by remember(config.quickNote) { mutableStateOf(config.quickNote) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(268.dp)
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(topStart = 30.dp, bottomStart = 30.dp))
                .background(Color(0xEB13161B))
                .border(1.dp, GlassBorder, RoundedCornerShape(topStart = 30.dp, bottomStart = 30.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.get(config.language, "edge_panel"),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Apps", "Tools", "Notes").forEachIndexed { idx, label ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (tab == idx) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable { tab = idx }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (tab) {
                0 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(apps.take(15), key = { it.packageName }) { app ->
                            AppIconCell(
                                app = app,
                                nothingMono = config.nothingMonochrome,
                                iconSize = 46.dp,
                                onClick = {
                                    onDismiss()
                                    onLaunchApp(app)
                                },
                                onLongClick = {}
                            )
                        }
                    }
                }
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EdgeToolButton(Icons.Rounded.FlashlightOn, if (torchOn) "Torch: ON" else "Torch: OFF", torchOn) {
                            onToggleTorch()
                        }
                        EdgeToolButton(Icons.Rounded.QrCodeScanner, "Quick UPI Pay", false) {
                            DeviceSystemHelper.launchUpiApp(context)
                        }
                        EdgeToolButton(Icons.Rounded.Wifi, "Internet Panel", false) {
                            DeviceSystemHelper.openInternetPanel(context)
                        }
                        EdgeToolButton(Icons.Rounded.Settings, "BharatOS Settings", false) {
                            onDismiss()
                            onOpenSettings()
                        }
                        EdgeToolButton(Icons.Rounded.Home, Strings.get(config.language, "set_default_home"), false) {
                            DeviceSystemHelper.openHomeLauncherSettings(context)
                        }
                    }
                }
                else -> {
                    Text(
                        text = Strings.get(config.language, "quick_note_title"),
                        color = Color(0xFFFBBF24),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = {
                            noteDraft = it
                            onUpdateNote(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFBBF24),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EdgeToolButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) NothingRed else Color.White.copy(alpha = 0.1f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SpotlightSearchOverlay(
    apps: List<InstalledApp>,
    config: LauncherConfig,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongClickApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val mathResult = remember(query) { DeviceSystemHelper.evaluateSimpleMath(query) }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps.take(16)
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEB0A0C10))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(Strings.get(config.language, "search_hint"), color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.8f)) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White.copy(alpha = 0.4f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.08f)
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        if (mathResult != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x33F59E0B))
                    .border(1.dp, Color(0x66F59E0B), RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "$query =", color = Color(0xFFFDE68A), fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                Text(text = mathResult, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                AppIconCell(
                    app = app,
                    nothingMono = config.nothingMonochrome,
                    onClick = {
                        onDismiss()
                        onLaunchApp(app)
                    },
                    onLongClick = { onLongClickApp(app) }
                )
            }
        }
    }
}

@Composable
fun AppDrawerOverlay(
    apps: List<InstalledApp>,
    config: LauncherConfig,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongClickApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    var rawPullY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = rawPullY,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.85f,
            stiffness = 420f
        ),
        label = "drawer_pull"
    )

    // Overscroll NestedScrollConnection: when grid is at top, pulling down smoothly dismisses App Drawer!
    val nestedConnection = remember(gridState) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f) {
                    rawPullY = (rawPullY + available.y).coerceAtLeast(0f)
                    if (rawPullY > 155f) {
                        rawPullY = 0f
                        onDismiss()
                    }
                    return androidx.compose.ui.geometry.Offset(0f, available.y)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity
            ): androidx.compose.ui.unit.Velocity {
                if (rawPullY > 95f) {
                    rawPullY = 0f
                    onDismiss()
                } else {
                    rawPullY = 0f
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedOffsetY
                alpha = (1f - (animatedOffsetY / 520f)).coerceIn(0.45f, 1f)
            }
            .background(Color(0xF20B0D11))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Pull-down Handle + Draggable Header (Swipe down directly returns to Home!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (rawPullY > 90f) {
                                rawPullY = 0f
                                onDismiss()
                            } else {
                                rawPullY = 0f
                            }
                        },
                        onDragCancel = { rawPullY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount > 0f || rawPullY > 0f) {
                                rawPullY = (rawPullY + dragAmount).coerceAtLeast(0f)
                                if (rawPullY > 170f) {
                                    rawPullY = 0f
                                    onDismiss()
                                }
                            }
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.45f))
                        .clickable { onDismiss() }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (config.language == "bn") "নিচে টানলে হোম স্ক্রিন" else "Swipe down for Home",
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${Strings.get(config.language, "all_apps")} (${apps.size})",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(Strings.get(config.language, "search_hint"), color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.7f)) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color.White.copy(alpha = 0.35f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.08f)
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(config.gridColumns),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .nestedScroll(nestedConnection)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                AppIconCell(
                    app = app,
                    nothingMono = config.nothingMonochrome,
                    iconSize = config.appIconSizeDp.dp,
                    iconShapeMode = config.iconShapeMode,
                    onClick = {
                        onDismiss()
                        onLaunchApp(app)
                    },
                    onLongClick = { onLongClickApp(app) }
                )
            }
        }
    }
}

@Composable
fun AppContextDialog(
    app: InstalledApp,
    isPinned: Boolean,
    isLocked: Boolean,
    lang: String,
    onTogglePin: () -> Unit,
    onAddToFolder: () -> Unit,
    onToggleLock: () -> Unit,
    onHideApp: () -> Unit,
    onOpenInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val bn = lang == "bn"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF15181E),
        title = {
            Text(text = app.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = app.packageName, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                EdgeToolButton(
                    icon = if (isPinned) Icons.Rounded.PushPin else Icons.Rounded.AddCircleOutline,
                    label = Strings.get(lang, if (isPinned) "unpin_home" else "pin_home"),
                    active = isPinned,
                    onClick = { onTogglePin(); onDismiss() }
                )
                EdgeToolButton(
                    icon = Icons.Rounded.CreateNewFolder,
                    label = if (bn) "ফোল্ডারে যোগ করুন" else "Add to Folder",
                    active = false,
                    onClick = { onDismiss(); onAddToFolder() }
                )
                EdgeToolButton(
                    icon = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    label = if (isLocked) {
                        if (bn) "অ্যাপ আনলক করুন" else "Remove App Lock"
                    } else {
                        if (bn) "অ্যাপ লক করুন (PIN/FP)" else "Lock App (PIN/FP)"
                    },
                    active = isLocked,
                    onClick = { onToggleLock(); onDismiss() }
                )
                EdgeToolButton(
                    icon = Icons.Rounded.VisibilityOff,
                    label = if (bn) "অ্যাপ হাইড করুন" else "Hide App",
                    active = false,
                    onClick = { onHideApp(); onDismiss() }
                )
                EdgeToolButton(
                    icon = Icons.Rounded.Info,
                    label = Strings.get(lang, "app_info"),
                    active = false,
                    onClick = { onOpenInfo(); onDismiss() }
                )
                EdgeToolButton(
                    icon = Icons.Rounded.DeleteOutline,
                    label = Strings.get(lang, "uninstall"),
                    active = false,
                    onClick = { onUninstall(); onDismiss() }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(lang, "close"), color = Color.White)
            }
        }
    )
}
