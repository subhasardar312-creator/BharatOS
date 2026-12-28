package com.bharatos.launcher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.system.*
import java.text.SimpleDateFormat
import java.util.*

/** Full iOS × BharatOS Notification Center with Silky Full-Screen Swipe-Up-to-Home Dismissal. */
@Composable
fun BharatNotificationCenterOverlay(
    timeText: String,
    dateText: String,
    weather: WeatherSnapshot,
    notifications: List<LiveNotificationItem>,
    lang: String,
    onOpenControlCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = lang == "bn"
    val listenerActive = LiveMediaAndNotifBus.isListenerEnabled(context)
    val listState = rememberLazyListState()

    var pullUpY by remember { mutableFloatStateOf(0f) }
    val smoothOffsetY by animateFloatAsState(
        targetValue = pullUpY,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "notif_swipe_up"
    )

    val notifNestedScroll = remember(listState) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && !listState.canScrollForward) {
                    pullUpY = (pullUpY + available.y).coerceAtMost(0f)
                    if (pullUpY < -130f) {
                        pullUpY = 0f
                        onDismiss()
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pullUpY < -75f) {
                    pullUpY = 0f
                    onDismiss()
                } else {
                    pullUpY = 0f
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = smoothOffsetY
                alpha = (1f - (-smoothOffsetY / 520f)).coerceIn(0.45f, 1f)
            }
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEB080B10), Color(0xF20A0D14), Color(0xEB0E121B))
                )
            )
            .nestedScroll(notifNestedScroll)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (pullUpY < -80f) {
                            pullUpY = 0f
                            onDismiss()
                        } else {
                            pullUpY = 0f
                        }
                    },
                    onDragCancel = { pullUpY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount < 0f || pullUpY < 0f) {
                            pullUpY = (pullUpY + dragAmount).coerceAtMost(0f)
                            if (pullUpY < -145f) {
                                pullUpY = 0f
                                onDismiss()
                            }
                        }
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = timeText,
                            color = Color.White,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "$dateText • ${weather.tempC}°C ${if (bn) weather.labelBn else weather.labelEn}",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable {
                                    onDismiss()
                                    onOpenControlCenter()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(if (bn) "কন্ট্রোল" else "Control", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (bn) "নোটিফিকেশন সেন্টার" else "Notification Center", color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    if (!listenerActive) {
                        Text(
                            text = if (bn) "চালু করুন ›" else "Enable ›",
                            color = Color(0xFFFF9933),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { LiveMediaAndNotifBus.openListenerSettings(context) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!listenerActive) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.09f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                            .clickable { LiveMediaAndNotifBus.openListenerSettings(context) }
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = Color(0xFFFF9933), modifier = Modifier.size(30.dp))
                        Text(if (bn) "লাইভ নোটিফিকেশন অ্যাক্সেস চালু করুন" else "Enable Live Notification Access", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(
                            text = if (bn) "এখানে ট্যাপ করে BharatOS-কে অনুমতি দিলে WhatsApp, মেসেজ ও ফোনের সব নোটিফিকেশন এখানেই দেখাবে।" else "Tap here to allow BharatOS to show live messages, calls & media alerts.",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (notifications.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(if (bn) "কোনো নতুন নোটিফিকেশন নেই" else "No new notifications", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(notifications, key = { it.key }) { item ->
                            val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(Date(item.postTime))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color(0xB8181C24))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                                    .clickable {
                                        val intent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                                        if (intent != null) {
                                            onDismiss()
                                            context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                                        }
                                    }
                                    .padding(14.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.appName, color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text(timeStr, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(item.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (item.text.isNotEmpty()) {
                                    Text(item.text, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Home Bar Handle
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (bn) "↑ ওপরে টানলে হোম স্ক্রিন" else "↑ Swipe up for Home",
                    color = Color.White.copy(alpha = 0.42f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.65f))
                        .clickable { onDismiss() }
                )
            }
        }
    }
}

/** Built-In "Exit to Original OS" Dialog so user can smoothly exit BharatOS anytime. */
@Composable
fun ExitOriginalOsDialog(
    lang: String,
    onSwitchDefaultLauncher: () -> Unit,
    onMinimizeToOriginalOs: () -> Unit,
    onDismiss: () -> Unit
) {
    val bn = lang == "bn"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141821),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ExitToApp, null, tint = Color(0xFFFF9933), modifier = Modifier.size(24.dp))
                Text(if (bn) "ফোনের অরিজিনাল OS" else "Exit to Original OS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (bn) "আপনি BharatOS থেকে বেরিয়ে ফোনের অরিজিনাল অপারেটিং সিস্টেমে যেতে পারেন:" else "Leave BharatOS and return to your phone's original OS:",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 13.sp
                )
                Button(
                    onClick = { onDismiss(); onSwitchDefaultLauncher() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (bn) "অরিজিনাল হোম OS সিলেক্ট করুন" else "Switch Default Home OS", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onDismiss(); onMinimizeToOriginalOs() },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (bn) "সাময়িকভাবে বেরিয়ে যান (Minimize)" else "Temporarily Exit (Minimize)", color = Color.White, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (bn) "BharatOS-এ থাকুন" else "Stay in BharatOS", color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
            }
        }
    )
}
