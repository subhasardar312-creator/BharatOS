package com.bharatos.launcher.ui.apps

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.ui.components.liquidGlass
import java.io.ByteArrayInputStream
import java.net.URLEncoder

private val AD_BLOCK_HOSTS = listOf(
    "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google",
    "pagead2.googlesyndication", "taboola.com", "outbrain.com", "popads.net", "adnxs.com",
    "criteo.com", "pubmatic.com", "rubiconproject.com", "moatads.com", "scorecardresearch.com",
    "amazon-adsystem.com", "ads.youtube.com", "adserver.", "analytics.google.com", "mgid.com"
)

private fun isAdUrl(url: String): Boolean {
    val low = url.lowercase()
    return AD_BLOCK_HOSTS.any { low.contains(it) }
}

private fun normalizeBrowserQuery(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return "https://www.google.com"
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    if (trimmed.contains(".") && !trimmed.contains(" ")) return "https://$trimmed"
    return "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
}

/**
 * Built-In Lightweight Bharat Browser with Real Host Ad-Blocker:
 * - Intercepts & blocks ad/tracker requests with live Shield Counter
 * - Speed Dial Indian Bookmarks (Google, Wikipedia, Cricinfo, ISRO, YouTube, GitHub)
 * - Desktop Mode toggle, Back/Forward/Reload/Home bar
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BharatBrowserApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val bn = config.language == "bn"
    var urlInput by remember { mutableStateOf("") }
    var activeUrl by remember { mutableStateOf<String?>(null) }
    var adBlockEnabled by remember { mutableStateOf(true) }
    var desktopMode by remember { mutableStateOf(false) }
    var blockedCount by remember { mutableIntStateOf(0) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val latestAdBlock by rememberUpdatedState(adBlockEnabled)

    fun navigateTo(raw: String) {
        val target = normalizeBrowserQuery(raw)
        urlInput = target
        activeUrl = target
        webViewRef?.loadUrl(target)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF8080B12))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Address Bar + Ad-Block Shield Counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp).liquidGlass(config, CircleShape)) {
                Icon(Icons.Rounded.Home, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }

            TextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = { Text(if (bn) "সার্চ বা ওয়েবসাইট লিখুন..." else "Search or enter URL...", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigateTo(urlInput) }),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.White.copy(alpha = 0.12f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.09f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            )

            // Live Ad-Block Shield Badge
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (adBlockEnabled) Color(0xFF138808) else Color.White.copy(alpha = 0.12f))
                    .clickable { adBlockEnabled = !adBlockEnabled }
                    .padding(horizontal = 9.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (adBlockEnabled) "🛡️ $blockedCount" else "Ads",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = Color(0xFFFF9933),
                trackColor = Color.Transparent
            )
        }

        if (activeUrl == null) {
            // Bharat Speed Dial Start Page
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Spacer(Modifier.height(24.dp))
                Text("🇮🇳 Bharat Browser", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text(
                    if (bn) "হালকা • সুপার ফাস্ট • বিল্ট-ইন অ্যাড-ব্লকার সক্রিয় 🛡️" else "Lightweight • Fast • Built-In Ad-Blocker Active 🛡️",
                    color = Color(0xFF34D399),
                    fontSize = 12.sp
                )
                val sites = listOf(
                    Triple("🔍", "Google", "https://www.google.com"),
                    Triple("📚", "Wikipedia", "https://en.m.wikipedia.org"),
                    Triple("🏏", "Cricinfo", "https://www.espncricinfo.com"),
                    Triple("🚀", "ISRO", "https://www.isro.gov.in"),
                    Triple("▶️", "YouTube", "https://m.youtube.com"),
                    Triple("💻", "GitHub", "https://github.com")
                )
                sites.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (em, name, url) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .liquidGlass(config, RoundedCornerShape(22.dp))
                                    .clickable { navigateTo(url) }
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(em, fontSize = 24.sp)
                                Text(name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) urlInput = url
                            }

                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                val u = request?.url?.toString().orEmpty()
                                if (latestAdBlock && isAdUrl(u)) {
                                    blockedCount++
                                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                                }
                                return super.shouldInterceptRequest(view, request)
                            }
                        }
                        webViewRef = this
                        loadUrl(activeUrl!!)
                    }
                },
                update = { wv ->
                    wv.settings.userAgentString = if (desktopMode) {
                        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"
                    } else null
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }

        // Bottom Browser Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xE810141E))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() else activeUrl = null }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
            }
            IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White)
            }
            IconButton(onClick = { activeUrl = null; urlInput = "" }) {
                Icon(Icons.Rounded.Dashboard, null, tint = Color(0xFFFF9933))
            }
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Rounded.Refresh, null, tint = Color.White)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (desktopMode) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.12f))
                    .clickable {
                        desktopMode = !desktopMode
                        webViewRef?.reload()
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(if (desktopMode) "PC" else "Mob", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
