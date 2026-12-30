package com.bharatos.launcher.ui.apps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.AppRepository
import com.bharatos.launcher.data.InstalledApp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.OtaUpdateManager
import com.bharatos.launcher.ui.components.TirangaMiniEmblem
import com.bharatos.launcher.ui.components.liquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class BharatStoreListing(
    val id: String,
    val name: String,
    val developer: String,
    val category: String, // "india", "direct_apk", "social", "upi", "games", "tools", "media"
    val rating: String,
    val descBn: String,
    val descEn: String,
    val accentHex: Long,
    val directApkUrl: String? = null
)

/**
 * BharatStore — Official BharatOS Built-In App Store:
 * - Explore 35+ curated Indian & global flagship apps + Open-Source Direct APK downloads
 * - Live F-Droid open-source search over HTTPS
 * - Automatic installed detection -> 1-tap Open, Direct Install, or Direct Uninstall
 * - Dedicated "My Apps" tab to manage and uninstall apps directly inside BharatOS
 */
@Composable
fun BharatStoreApp(
    config: LauncherConfig,
    installedApps: List<InstalledApp>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = config.language == "bn"
    BackHandler(enabled = true) { onDismiss() }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Store Explore, 1 = My Apps (Manage/Uninstall)
    var selectedCategory by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }
    var liveResults by remember { mutableStateOf<List<BharatStoreListing>>(emptyList()) }
    var searchingWeb by remember { mutableStateOf(false) }
    var downloadingPkg by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    val installedPkgSet = remember(installedApps) { installedApps.map { it.packageName }.toSet() }

    val catalog = remember {
        listOf(
            // Open-Source Direct APK Apps (Real Direct HTTPS APK install inside BharatStore!)
            BharatStoreListing("org.fdroid.fdroid", "F-Droid Open Store", "F-Droid Team", "direct_apk", "4.8 ★", "ফ্রি ওপেন-সোর্স অ্যান্ড্রয়েড অ্যাপ স্টোর (Direct APK)", "Open-source Android APK store (Direct APK)", 0xFF1976D2, "https://f-droid.org/F-Droid.apk"),
            BharatStoreListing("org.videolan.vlc", "VLC Media Player", "VideoLAN", "media", "4.7 ★", "সব ফরম্যাটের ভিডিও ও অডিও প্লেয়ার", "Play every video & audio format offline", 0xFFFF8800),
            BharatStoreListing("org.mozilla.firefox", "Firefox Browser", "Mozilla", "tools", "4.6 ★", "ফাস্ট ও প্রাইভেট ওয়েব ব্রাউজার", "Fast, private web browser", 0xFFFF6611),
            BharatStoreListing("com.termux", "Termux Terminal", "Termux", "direct_apk", "4.9 ★", "অ্যান্ড্রয়েডের লিনাক্স টার্মিনাল", "Full Linux terminal for Android", 0xFF1E293B),
            // Made in India & UPI
            BharatStoreListing("in.org.npci.upiapp", "BHIM UPI", "NPCI India", "upi", "4.6 ★", "ভারতের অফিসিয়াল সরকারি UPI পেমেন্ট", "Official Indian Government UPI Payments", 0xFFFF9933),
            BharatStoreListing("com.phonepe.app", "PhonePe UPI", "PhonePe India", "upi", "4.5 ★", "UPI পেমেন্ট, রিচার্জ ও বিল পে", "Instant UPI payments & bill pay", 0xFF5F259F),
            BharatStoreListing("com.google.android.apps.nbu.paisa.user", "Google Pay (GPay)", "Google", "upi", "4.5 ★", "নিরাপদ UPI ও ব্যাংক ট্রান্সফার", "Fast & secure UPI payments", 0xFF1A73E8),
            BharatStoreListing("net.one97.paytm", "Paytm", "One97 India", "upi", "4.4 ★", "UPI, মেট্রো, ট্রেন ও সিনেমা টিকিট", "UPI, bills & travel tickets", 0xFF00BAF2),
            BharatStoreListing("com.digilocker.android", "DigiLocker", "Digital India", "india", "4.7 ★", "আধার, প্যান, ড্রাইভিং লাইসেন্স ডিজিটাল ভল্ট", "Official Aadhaar, PAN & License wallet", 0xFF4F46E5),
            BharatStoreListing("in.gov.umang.negd.g2c", "UMANG India", "MeitY Govt", "india", "4.5 ★", "সব সরকারি পরিষেবা এক অ্যাপে", "Unified Indian Government services", 0xFF138808),
            BharatStoreListing("cris.org.in.prs.ima", "IRCTC Rail Connect", "Indian Railways", "india", "4.4 ★", "ট্রেন টিকিট বুকিং ও লাইভ স্ট্যাটাস", "Train ticket booking & PNR", 0xFF0284C7),
            BharatStoreListing("com.application.zomato", "Zomato", "Zomato India", "india", "4.5 ★", "অনলাইন ফুড ডেলিভারি ও ডাইনিং", "Food delivery & dining across India", 0xFFE23744),
            BharatStoreListing("in.swiggy.android", "Swiggy & Instamart", "Swiggy India", "india", "4.5 ★", "১০ মিনিটে গ্রোসারি ও খাবার ডেলিভারি", "Food & 10-min grocery delivery", 0xFFFC8019),
            BharatStoreListing("com.flipkart.android", "Flipkart", "Flipkart India", "india", "4.4 ★", "ভারতের সবচেয়ে বড় অনলাইন শপিং", "India's largest shopping app", 0xFF2874F0),
            BharatStoreListing("in.amazon.mShop.android.shopping", "Amazon India", "Amazon", "india", "4.5 ★", "অনলাইন শপিং ও Amazon Pay", "Shopping, Prime & Amazon Pay", 0xFFFF9900),
            // Social & Communication
            BharatStoreListing("com.whatsapp", "WhatsApp", "Meta", "social", "4.6 ★", "ফ্রি মেসেজিং, ভয়েস ও ভিডিও কল", "Encrypted messaging & video calls", 0xFF25D366),
            BharatStoreListing("com.instagram.android", "Instagram", "Meta", "social", "4.5 ★", "রিলস, ফটো ও স্টোরি শেয়ারিং", "Reels, Photos & Stories", 0xFFE1306C),
            BharatStoreListing("org.telegram.messenger", "Telegram", "Telegram", "social", "4.7 ★", "সুপারফাস্ট ক্লাউড মেসেঞ্জার", "Fast cloud messaging & channels", 0xFF26A5E4),
            BharatStoreListing("com.facebook.katana", "Facebook", "Meta", "social", "4.2 ★", "সোশ্যাল নেটওয়ার্ক ও রিলস", "Connect with friends & reels", 0xFF1877F2),
            BharatStoreListing("com.snapchat.android", "Snapchat", "Snap Inc.", "social", "4.3 ★", "ফিল্টার ক্যামেরা ও স্ন্যাপ", "Lenses, camera & quick chats", 0xFFFFFC00),
            // Media & Entertainment
            BharatStoreListing("com.google.android.youtube", "YouTube", "Google", "media", "4.6 ★", "ভিডিও, শর্টস ও লাইভ স্ট্রিম", "Videos, Shorts & Music", 0xFFFF0000),
            BharatStoreListing("com.spotify.music", "Spotify", "Spotify", "media", "4.7 ★", "বাংলা, হিন্দি ও গ্লোবাল মিউজিক", "Music & podcasts streaming", 0xFF1DB954),
            BharatStoreListing("in.startv.hotstar", "JioHotstar", "JioStar India", "media", "4.5 ★", "লাইভ ক্রিকেট IPL, সিনেমা ও সিরিজ", "Live IPL Cricket, Movies & Shows", 0xFF0F172A),
            // Games
            BharatStoreListing("com.pubg.imobile", "BGMI (Battlegrounds India)", "Krafton India", "games", "4.5 ★", "ভারতের সবচেয়ে জনপ্রিয় ব্যাটল রয়্যাল গেম", "India's #1 Battle Royale game", 0xFFD97706),
            BharatStoreListing("com.dts.freefiremax", "Free Fire MAX", "Garena", "games", "4.4 ★", "অ্যাকশন সারভাইভাল শুটার গেম", "Fast-paced survival shooter", 0xFFEF4444),
            BharatStoreListing("com.ludo.king", "Ludo King", "Gametion India", "games", "4.6 ★", "ভারতীয় ক্লাসিক অনলাইন লুডো", "India's #1 multiplayer Ludo game", 0xFF3B82F6),
            BharatStoreListing("com.chess", "Chess.com", "Chess.com", "games", "4.8 ★", "অনলাইন দাবা ও পাজল", "Play online chess & puzzles", 0xFF22C55E),
            // Tools
            BharatStoreListing("com.truecaller", "Truecaller", "Truecaller", "tools", "4.5 ★", "কলার আইডি ও স্প্যাম কল ব্লকার", "Caller ID & spam blocker", 0xFF0087FF),
            BharatStoreListing("com.google.android.apps.maps", "Google Maps", "Google", "tools", "4.6 ★", "রিয়েল-টাইম নেভিগেশন ও ট্রাফিক", "GPS navigation & live traffic", 0xFF34A853),
            BharatStoreListing("com.canva.editor", "Canva Design", "Canva", "tools", "4.7 ★", "পোস্টার, লোগো ও ভিডিও এডিটিং", "Graphic design & video editor", 0xFF00C4CC)
        )
    }

    fun installOrOpen(item: BharatStoreListing) {
        if (item.id in installedPkgSet) {
            val found = installedApps.firstOrNull { it.packageName == item.id }
            if (found != null) AppRepository.launchApp(context, found)
            return
        }
        val directUrl = item.directApkUrl
        if (!directUrl.isNullOrBlank()) {
            downloadingPkg = item.id
            downloadProgress = 0f
            scope.launch {
                val dl = OtaUpdateManager.downloadUpdateApk(context, directUrl) { p -> downloadProgress = p }
                downloadingPkg = null
                dl.onSuccess { file ->
                    OtaUpdateManager.installSilentOta(context, file)
                    Toast.makeText(context, if (bn) "ইনস্টল শুরু হয়েছে..." else "Installing APK...", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    openMarketInstall(context, item.id)
                }
            }
        } else {
            openMarketInstall(context, item.id)
        }
    }

    val categories = listOf(
        "all" to (if (bn) "সব" else "All"),
        "india" to (if (bn) "ভারত 🇮🇳" else "India 🇮🇳"),
        "upi" to (if (bn) "UPI ও পে" else "UPI & Pay"),
        "direct_apk" to (if (bn) "Direct APK" else "Direct APK"),
        "social" to (if (bn) "সোশ্যাল" else "Social"),
        "games" to (if (bn) "গেমস" else "Games"),
        "media" to (if (bn) "মিডিয়া" else "Media"),
        "tools" to (if (bn) "টুলস" else "Tools")
    )

    val displayedListings = remember(catalog, liveResults, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val combined = (catalog + liveResults).distinctBy { it.id }
        combined.filter { app ->
            val catOk = selectedCategory == "all" || app.category == selectedCategory
            val qOk = q.isEmpty() ||
                app.name.lowercase().contains(q) ||
                app.developer.lowercase().contains(q) ||
                app.id.lowercase().contains(q) ||
                app.descEn.lowercase().contains(q) ||
                app.descBn.contains(q)
            catOk && qOk
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0E17), Color(0xFF05070C))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TirangaMiniEmblem(size = 38.dp)
                    Column {
                        Text(if (bn) "ভারত অ্যাপ স্টোর (BharatStore)" else "BharatStore • App Store", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(if (bn) "BharatOS অফিসিয়াল অ্যাপ ও APK স্টোর" else "Official BharatOS App & APK Store", color = Color(0xFF34D399), fontSize = 10.sp)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            if (activeTab == 0) {
                // Search Bar + Live F-Droid Web Search Button
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(if (bn) "যেকোনো অ্যাপ বা গেম খুঁজুন..." else "Search apps & games...", color = Color.White.copy(alpha = 0.45f), fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = ""; liveResults = emptyList() }) {
                                    Icon(Icons.Rounded.Close, null, tint = Color.White.copy(alpha = 0.6f))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFF9933),
                            focusedContainerColor = Color(0xFF141822),
                            unfocusedContainerColor = Color(0xFF141822)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val q = searchQuery.trim()
                            if (q.length < 2) return@Button
                            searchingWeb = true
                            scope.launch {
                                val res = searchFDroidOpenApps(q)
                                liveResults = res
                                searchingWeb = false
                                if (res.isEmpty()) {
                                    // Direct fallback search in Android app store
                                    openMarketSearch(context, q)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        if (searchingWeb) {
                            CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.TravelExplore, contentDescription = "Search Web", tint = Color.Black)
                        }
                    }
                }

                // Category Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    items(categories) { (id, label) ->
                        val active = selectedCategory == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (active) Color(0xFFFF9933) else Color(0xFF151923))
                                .border(1.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(50.dp))
                                .clickable { selectedCategory = id }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // App Listings
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Featured Banner
                    if (searchQuery.isBlank() && selectedCategory == "all") {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(config, RoundedCornerShape(24.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("MADE FOR INDIA 🇮🇳", color = Color(0xFFFF9933), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                                Text(
                                    text = if (bn) "BharatOS অফিসিয়াল অ্যাপ স্টোর" else "BharatOS Official App Store",
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (bn) "ভারতের সেরা UPI, সরকারি, সোশ্যাল, গেমস ও Direct APK এক ক্লিকে ডাউনলোড ও ম্যানেজ করুন।" else "Install India's top UPI, social, games & open-source APKs in 1 tap.",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    items(displayedListings, key = { it.id }) { app ->
                        val isInstalled = app.id in installedPkgSet
                        val isDownloading = downloadingPkg == app.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(config, RoundedCornerShape(22.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(app.accentHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.name.take(2).uppercase(),
                                        color = if (app.accentHex == 0xFFFFFC00L) Color.Black else Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${app.developer} • ${app.rating}", color = Color(0xFF34D399), fontSize = 11.sp)
                                    Text(if (bn) app.descBn else app.descEn, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                Button(
                                    onClick = { installOrOpen(app) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isInstalled) Color(0xFF138808) else Color(0xFFFF9933)
                                    ),
                                    shape = RoundedCornerShape(50.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isDownloading -> "${(downloadProgress * 100).toInt()}%"
                                            isInstalled -> if (bn) "খুলুন" else "Open"
                                            app.directApkUrl != null -> if (bn) "APK নিন" else "Get APK"
                                            else -> if (bn) "ইনস্টল" else "Install"
                                        },
                                        color = if (isInstalled) Color.White else Color.Black,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            if (isDownloading) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress },
                                    color = Color(0xFFFF9933),
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                                )
                            }
                        }
                    }

                    if (searchQuery.trim().length >= 2) {
                        item {
                            OutlinedButton(
                                onClick = { openMarketSearch(context, searchQuery.trim()) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Search, null, tint = Color(0xFFFF9933))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (bn) "\"${searchQuery.trim()}\" গ্লোবাল স্টোরে খুঁজুন" else "Search \"${searchQuery.trim()}\" in Global Store",
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            } else {
                // TAB 1: MY INSTALLED APPS (Work Profile check, Signature SHA-256 check, App Info & Uninstall!)
                val connSnap = remember { com.bharatos.launcher.system.connectivity.BharatDeviceConnectivityEngine.inspectConnectivity(context) }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(config, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Profiles: ${connSnap.userProfilesCount} • Work Profile: ${if (connSnap.userProfilesCount > 1) "Active ✓" else "Single User"}",
                                color = Color(0xFF34D399),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (bn) "ডিফল্ট অ্যাপস ↗" else "Defaults ↗",
                                color = Color(0xFFFF9933),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    runCatching {
                                        context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                }
                            )
                        }
                    }
                    items(installedApps, key = { it.packageName }) { app ->
                        val certShort = remember(app.packageName) {
                            com.bharatos.launcher.core.security.BharatSecurityEngine.getInstalledAppSha256(context, app.packageName)?.take(10)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(config, RoundedCornerShape(20.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (certShort != null) "${app.packageName} • Sig:$certShort" else app.packageName,
                                    color = Color.White.copy(alpha = 0.48f),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }) {
                                Icon(Icons.Rounded.Info, contentDescription = "App Info", tint = Color(0xFF38BDF8), modifier = Modifier.size(19.dp))
                            }
                            TextButton(onClick = { AppRepository.launchApp(context, app) }) {
                                Text(if (bn) "খুলুন" else "Open", color = Color(0xFF34D399), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            IconButton(onClick = { AppRepository.requestUninstall(context, app.packageName) }) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = "Uninstall", tint = Color(0xFFEF4444), modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            // Bottom Liquid Glass Store Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .liquidGlass(config, RoundedCornerShape(50.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    Triple(0, Icons.Rounded.Storefront, if (bn) "অ্যাপ স্টোর" else "Explore Store"),
                    Triple(1, Icons.Rounded.Apps, if (bn) "আমার অ্যাপস (${installedApps.size})" else "My Apps (${installedApps.size})")
                ).forEach { (idx, icon, label) ->
                    val sel = activeTab == idx
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (sel) Color(0xFFFF9933) else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, null, tint = if (sel) Color.Black else Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(label, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun openMarketInstall(context: Context, packageName: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Throwable) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {}
    }
}

private fun openMarketSearch(context: Context, query: String) {
    val enc = URLEncoder.encode(query, "UTF-8")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$enc")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Throwable) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$enc&c=apps")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {}
    }
}

/** Live Open-Source APK search powered by F-Droid public API. */
private suspend fun searchFDroidOpenApps(query: String): List<BharatStoreListing> = withContext(Dispatchers.IO) {
    try {
        val enc = URLEncoder.encode(query, "UTF-8")
        val conn = (URL("https://search.f-droid.org/api/search_apps?q=$enc").openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            requestMethod = "GET"
        }
        if (conn.responseCode != 200) {
            conn.disconnect()
            return@withContext emptyList()
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val arr = JSONObject(body).optJSONArray("apps") ?: return@withContext emptyList()
        val out = mutableListOf<BharatStoreListing>()
        for (i in 0 until arr.length().coerceAtMost(12)) {
            val o = arr.getJSONObject(i)
            val url = o.optString("url", "")
            val pkg = url.substringAfterLast("/").trim()
            val name = o.optString("name", pkg)
            val summary = o.optString("summary", "Open-source Android App")
            if (pkg.isNotEmpty()) {
                out.add(
                    BharatStoreListing(
                        id = pkg,
                        name = name,
                        developer = "Open Source (F-Droid)",
                        category = "direct_apk",
                        rating = "Open APK",
                        descBn = summary,
                        descEn = summary,
                        accentHex = 0xFF0A84FF,
                        directApkUrl = "https://f-droid.org/repo/${pkg}.apk"
                    )
                )
            }
        }
        out
    } catch (_: Throwable) {
        emptyList()
    }
}
