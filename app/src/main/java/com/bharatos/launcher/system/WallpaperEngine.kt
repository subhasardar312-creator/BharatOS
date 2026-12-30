package com.bharatos.launcher.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.net.Uri
import android.util.LruCache
import com.bharatos.launcher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Curated real-photography categories for the BharatOS HD Wallpaper Store. */
enum class WpCategory(val id: String, val bn: String, val en: String, val onlineQuery: String) {
    ALL("all", "ফিচার্ড HD", "Featured HD", "nature mountain flower sunset landscape"),
    NATURE("nature", "প্রকৃতি ও পাহাড়", "Nature", "mountain waterfall forest alpine lake landscape"),
    FLOWERS("flowers", "ফুল ও বাগান", "Flowers", "lotus rose sakura orchid tulip flower macro"),
    SUNSET("sunset", "সমুদ্র ও সূর্যাস্ত", "Ocean & Sky", "tropical beach ocean sunset aurora borealis"),
    INDIA("india", "ভারত", "India", "taj mahal himalaya kerala varanasi jaipur india"),
    WILDLIFE("wildlife", "বন্যপ্রাণী", "Wildlife", "bengal tiger peacock butterfly eagle wildlife"),
    SPACE("space", "মহাকাশ", "Space", "nebula milky way galaxy earth space hubble"),
    CITY("city", "শহর ও কার", "City & Cars", "tokyo night neon skyline sports car supercar"),
    MINIMAL("minimal", "লিকুইড গ্লাস", "Liquid Studio", "abstract dark glass neon minimal")
}

data class WallpaperSpec(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val category: WpCategory,
    val drawableRes: Int? = null,
    val studioMode: Int = 0, // Used only for 4 ultra-clean minimal studio backdrops
    val colors: IntArray = intArrayOf(0xFF0E172A.toInt(), 0xFF090D16.toInt(), 0xFF05070C.toInt())
)

data class OnlineWallpaperItem(
    val pageId: String,
    val title: String,
    val thumbUrl: String,
    val fullUrl: String,
    val width: Int,
    val height: Int
)

/**
 * BharatOS Real HD Photography Wallpaper Engine:
 * - 13 bundled offline 8K photographic wallpapers (Nature, Flowers, Ocean, Aurora, Taj Mahal, Royal Bengal Tiger)
 * - 4 clean Liquid Glass / Pure AMOLED studio dark backdrops
 * - Unlimited Live Online HD Photography Search & Category Browser (Wikimedia Commons high-res JPEG/PNG)
 * - Phone Gallery custom photo import (persisted locally across reboots)
 */
object WallpaperEngine {

    const val WEATHER_LIVE = "weather_live"
    const val CUSTOM_PHOTO = "custom_photo"
    const val DEFAULT_ID = "photo_1857_heritage"

    private const val USER_AGENT = "BharatOSLauncher/3.0 (https://github.com/subhasardar312-creator/BharatOS)"

    val catalog: List<WallpaperSpec> = listOf(
        // 🏛️ Bharat OS 3.0 "Kranti 1857" Edition Exclusive HD Artworks
        WallpaperSpec(
            id = "photo_1857_heritage",
            nameBn = "ক্রান্তি ১৮৫৭ ঐতিহাসিক দুর্গ",
            nameEn = "Kranti 1857 Fortress",
            category = WpCategory.INDIA,
            drawableRes = R.drawable.wp_heritage_1857,
            colors = intArrayOf(0xFF0E0B10.toInt(), 0xFF3E1219.toInt(), 0xFF8C5A2B.toInt())
        ),
        WallpaperSpec(
            id = "photo_1857_banner",
            nameBn = "ক্রান্তি ১৮৫৭ মহাবিদ্রোহ",
            nameEn = "Kranti 1857 Epic Banner",
            category = WpCategory.INDIA,
            drawableRes = R.drawable.bg_1857_banner,
            colors = intArrayOf(0xFF281014.toInt(), 0xFF5A2E1A.toInt(), 0xFF140E0D.toInt())
        ),

        // 🌿 Nature & Mountains (Real HD Offline Photos)
        WallpaperSpec(
            id = "photo_himalaya",
            nameBn = "হিমালয় সূর্যোদয়",
            nameEn = "Himalayan Sunrise",
            category = WpCategory.NATURE,
            drawableRes = R.drawable.wp_nature_himalaya,
            colors = intArrayOf(0xFF1A3A5C.toInt(), 0xFF284B59.toInt(), 0xFF0E2924.toInt())
        ),
        WallpaperSpec(
            id = "photo_waterfall",
            nameBn = "সবুজ ঝর্ণা ও রংধনু",
            nameEn = "Emerald Waterfall",
            category = WpCategory.NATURE,
            drawableRes = R.drawable.wp_nature_waterfall,
            colors = intArrayOf(0xFF1E3E26.toInt(), 0xFF0E4B45.toInt(), 0xFF0A2420.toInt())
        ),
        WallpaperSpec(
            id = "photo_forest",
            nameBn = "সূর্যকিরণ বনভূমি",
            nameEn = "Forest Sunbeams",
            category = WpCategory.NATURE,
            drawableRes = R.drawable.wp_nature_forest,
            colors = intArrayOf(0xFF2C3E1F.toInt(), 0xFF1B2E16.toInt(), 0xFF0E1B0B.toInt())
        ),
        WallpaperSpec(
            id = "photo_autumn",
            nameBn = "শরতের লাল অরণ্য",
            nameEn = "Autumn Maple Valley",
            category = WpCategory.NATURE,
            drawableRes = R.drawable.wp_nature_autumn,
            colors = intArrayOf(0xFF5C2D12.toInt(), 0xFF3E2212.toInt(), 0xFF1C1714.toInt())
        ),

        // 🌸 Flowers & Botanical (Real HD Offline Photos)
        WallpaperSpec(
            id = "photo_lotus",
            nameBn = "শিশিরভেজা পদ্মফুল",
            nameEn = "Sacred Pink Lotus",
            category = WpCategory.FLOWERS,
            drawableRes = R.drawable.wp_flower_lotus,
            colors = intArrayOf(0xFF3A1A2C.toInt(), 0xFF251A24.toInt(), 0xFF10221A.toInt())
        ),
        WallpaperSpec(
            id = "photo_sakura",
            nameBn = "সাকুরা চেরি ব্লসম",
            nameEn = "Sakura Blossoms",
            category = WpCategory.FLOWERS,
            drawableRes = R.drawable.wp_flower_sakura,
            colors = intArrayOf(0xFF543C54.toInt(), 0xFF422F45.toInt(), 0xFF261C28.toInt())
        ),
        WallpaperSpec(
            id = "photo_rose",
            nameBn = "লাল গোলাপ ও শিশির",
            nameEn = "Velvet Red Roses",
            category = WpCategory.FLOWERS,
            drawableRes = R.drawable.wp_flower_rose,
            colors = intArrayOf(0xFF4A0A14.toInt(), 0xFF2B070C.toInt(), 0xFF120A0C.toInt())
        ),
        WallpaperSpec(
            id = "photo_sunflower",
            nameBn = "সোনালি সূর্যমুখী",
            nameEn = "Golden Sunflowers",
            category = WpCategory.FLOWERS,
            drawableRes = R.drawable.wp_flower_sunflower,
            colors = intArrayOf(0xFF5C4414.toInt(), 0xFF333614.toInt(), 0xFF162410.toInt())
        ),
        WallpaperSpec(
            id = "photo_lavender",
            nameBn = "ল্যাভেন্ডার সূর্যাস্ত",
            nameEn = "Lavender Sunset",
            category = WpCategory.FLOWERS,
            drawableRes = R.drawable.wp_flower_lavender,
            colors = intArrayOf(0xFF5A2B4C.toInt(), 0xFF38224A.toInt(), 0xFF1E1432.toInt())
        ),

        // 🌅 Ocean, Sky & Aurora (Real HD Offline Photos)
        WallpaperSpec(
            id = "photo_ocean_sunset",
            nameBn = "সমুদ্র সৈকত সূর্যাস্ত",
            nameEn = "Tropical Ocean Sunset",
            category = WpCategory.SUNSET,
            drawableRes = R.drawable.wp_ocean_sunset,
            colors = intArrayOf(0xFF522A3A.toInt(), 0xFF2E3C4E.toInt(), 0xFF1B242E.toInt())
        ),
        WallpaperSpec(
            id = "photo_aurora",
            nameBn = "নর্দার্ন লাইটস অরোরা",
            nameEn = "Northern Lights Aurora",
            category = WpCategory.SUNSET,
            drawableRes = R.drawable.wp_sky_aurora,
            colors = intArrayOf(0xFF0E2938.toInt(), 0xFF0F3B36.toInt(), 0xFF08141E.toInt())
        ),

        // 🕌 India Heritage & 🐯 Wildlife (Real HD Offline Photos)
        WallpaperSpec(
            id = "photo_india_taj",
            nameBn = "তাজমহল সোনালি ভোর",
            nameEn = "Taj Mahal Golden Dawn",
            category = WpCategory.INDIA,
            drawableRes = R.drawable.wp_india_taj,
            colors = intArrayOf(0xFF4C3C30.toInt(), 0xFF3A3028.toInt(), 0xFF221E1A.toInt())
        ),
        WallpaperSpec(
            id = "photo_wildlife_tiger",
            nameBn = "রয়্যাল বেঙ্গল টাইগার",
            nameEn = "Royal Bengal Tiger",
            category = WpCategory.WILDLIFE,
            drawableRes = R.drawable.wp_wildlife_tiger,
            colors = intArrayOf(0xFF2A321C.toInt(), 0xFF2E2212.toInt(), 0xFF12180E.toInt())
        ),

        // 💎 Clean Studio Liquid Glass & Pure AMOLED (Only 4 refined minimal options!)
        WallpaperSpec(
            id = "studio_liquid_tiranga",
            nameBn = "তিরঙ্গা লিকুইড গ্লাস",
            nameEn = "Tiranga Liquid Glass",
            category = WpCategory.MINIMAL,
            studioMode = 1,
            colors = intArrayOf(0xFF3A1E0C.toInt(), 0xFF0E1A2B.toInt(), 0xFF092418.toInt())
        ),
        WallpaperSpec(
            id = "studio_ios_glass",
            nameBn = "iOS 26 স্যাফায়ার গ্লাস",
            nameEn = "iOS 26 Sapphire Glass",
            category = WpCategory.MINIMAL,
            studioMode = 2,
            colors = intArrayOf(0xFF0B1F4A.toInt(), 0xFF141838.toInt(), 0xFF060916.toInt())
        ),
        WallpaperSpec(
            id = "studio_emerald_prism",
            nameBn = "এমেরাল্ড ডার্ক প্রিজম",
            nameEn = "Emerald Dark Prism",
            category = WpCategory.MINIMAL,
            studioMode = 3,
            colors = intArrayOf(0xFF062C2B.toInt(), 0xFF091B28.toInt(), 0xFF050A12.toInt())
        ),
        WallpaperSpec(
            id = "studio_amoled_obsidian",
            nameBn = "পিওর AMOLED ব্ল্যাক",
            nameEn = "Pure AMOLED Black",
            category = WpCategory.MINIMAL,
            studioMode = 4,
            colors = intArrayOf(0xFF050608.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt())
        )
    )

    private val byId: Map<String, WallpaperSpec> by lazy { catalog.associateBy { it.id } }

    /** Cleanly migrates any older v1–v2.5.5 procedural wallpaper IDs to the new real HD photo collection. */
    fun normalizeId(raw: String?): String {
        return when {
            raw.isNullOrBlank() -> DEFAULT_ID
            raw == WEATHER_LIVE || raw == CUSTOM_PHOTO -> raw
            byId.containsKey(raw) -> raw
            raw.contains("taj") -> "photo_india_taj"
            raw.contains("lotus") -> "photo_lotus"
            raw.contains("rose") -> "photo_rose"
            raw.contains("forest") -> "photo_forest"
            raw.contains("sunset") || raw.contains("ocean") -> "photo_ocean_sunset"
            raw.contains("aurora") || raw.contains("star") -> "photo_aurora"
            raw.contains("lavender") -> "photo_lavender"
            raw.contains("tiranga") || raw.contains("chakra") -> "studio_liquid_tiranga"
            raw.contains("amoled") || raw.contains("mono") -> "studio_amoled_obsidian"
            else -> DEFAULT_ID
        }
    }

    fun find(id: String): WallpaperSpec? = byId[id]

    fun displayName(id: String, bn: Boolean): String = when (id) {
        WEATHER_LIVE -> if (bn) "লাইভ ওয়েদার" else "Live Weather"
        CUSTOM_PHOTO -> if (bn) "আমার ছবি / HD ফটো" else "My HD Photo"
        else -> find(id)?.let { if (bn) it.nameBn else it.nameEn } ?: "BharatOS HD"
    }

    fun baseColors(id: String): IntArray {
        val spec = find(id) ?: catalog.first()
        return spec.colors
    }

    // ---------------- Memory & Disk Caches ----------------
    private val fullCache = LruCache<String, Bitmap>(3)
    private val thumbCache = object : LruCache<String, Bitmap>(36 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val onlineThumbCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun customPhotoFile(context: Context): File = File(context.filesDir, "bharatos_custom_wallpaper.jpg")

    fun hasCustomPhoto(context: Context): Boolean = customPhotoFile(context).let { it.exists() && it.length() > 1024 }

    fun invalidateCustomCaches() {
        fullCache.evictAll()
        thumbCache.evictAll()
    }

    /** Copies the user's chosen phone gallery photo into persistent internal storage. */
    fun importCustomPhoto(context: Context, uri: Uri): Boolean {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 2200) sample *= 2

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return false

            val out = customPhotoFile(context)
            FileOutputStream(out).use { fos -> bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos) }
            bmp.recycle()
            invalidateCustomCaches()
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** Downloads a full HD online wallpaper and stores it permanently offline in BharatOS storage! */
    suspend fun importOnlinePhoto(context: Context, imageUrl: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", USER_AGENT)
                connectTimeout = 14000
                readTimeout = 20000
                instanceFollowRedirects = true
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return@withContext false
            }
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()
            if (bytes.size < 2048) return@withContext false

            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 2200) sample *= 2

            val bmp = BitmapFactory.decodeByteArray(
                bytes, 0, bytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return@withContext false

            val out = customPhotoFile(context)
            FileOutputStream(out).use { fos -> bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos) }
            bmp.recycle()
            invalidateCustomCaches()
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** Live Wikimedia Commons HD real photography search (Nature, Flowers, Ocean, India, Space, Wildlife, Cars). */
    suspend fun searchOnlineWallpapers(query: String, limit: Int = 28): List<OnlineWallpaperItem> = withContext(Dispatchers.IO) {
        try {
            val q = URLEncoder.encode("filetype:bitmap $query", "UTF-8")
            val apiUrl = "https://commons.wikimedia.org/w/api.php?action=query&format=json&origin=*" +
                "&generator=search&gsrnamespace=6&gsrlimit=$limit&gsrsearch=$q" +
                "&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=480"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", USER_AGENT)
                connectTimeout = 10000
                readTimeout = 12000
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return@withContext emptyList()
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return@withContext emptyList()
            val results = mutableListOf<OnlineWallpaperItem>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val pageId = keys.next()
                val pageObj = pages.optJSONObject(pageId) ?: continue
                val rawTitle = pageObj.optString("title", "")
                    .removePrefix("File:")
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .trim()
                val infoArr = pageObj.optJSONArray("imageinfo") ?: continue
                if (infoArr.length() == 0) continue
                val info = infoArr.optJSONObject(0) ?: continue
                val mime = info.optString("mime", "").lowercase()
                if (mime != "image/jpeg" && mime != "image/png" && mime != "image/webp") continue
                val w = info.optInt("width", 0)
                val h = info.optInt("height", 0)
                if (w < 600 || h < 600) continue
                val thumbUrl = info.optString("thumburl", "")
                val origUrl = info.optString("url", "")
                if (!thumbUrl.startsWith("https://")) continue
                // Build a clean 1200px full HD URL (fast & sharp, avoids 25MB raw DSLR files)
                val hdUrl = if (thumbUrl.contains("/480px-")) {
                    thumbUrl.replace("/480px-", "/1200px-")
                } else {
                    origUrl.ifBlank { thumbUrl }
                }
                results.add(
                    OnlineWallpaperItem(
                        pageId = pageId,
                        title = rawTitle.take(42).ifBlank { "HD Photo" },
                        thumbUrl = thumbUrl,
                        fullUrl = hdUrl,
                        width = w,
                        height = h
                    )
                )
            }
            results.sortedByDescending { it.height.toFloat() / it.width.coerceAtLeast(1) }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun loadOnlineBitmap(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        onlineThumbCache.get(url)?.let { return@withContext it }
        try {
            val cacheDir = File(context.cacheDir, "wp_online_cache").apply { mkdirs() }
            val cacheFile = File(cacheDir, "${url.hashCode().toUInt()}.jpg")
            if (cacheFile.exists() && cacheFile.length() > 1024) {
                BitmapFactory.decodeFile(cacheFile.absolutePath)?.let { bmp ->
                    onlineThumbCache.put(url, bmp)
                    return@withContext bmp
                }
            }
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", USER_AGENT)
                connectTimeout = 10000
                readTimeout = 12000
                instanceFollowRedirects = true
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return@withContext null
            }
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            try { FileOutputStream(cacheFile).use { it.write(bytes) } } catch (_: Throwable) {}
            onlineThumbCache.put(url, bmp)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun cachedFull(id: String, rev: Long, w: Int, h: Int): Bitmap? = fullCache.get("$id:$rev:${w}x$h")

    fun renderFullCached(context: Context, id: String, rev: Long, w: Int, h: Int): Bitmap {
        val key = "$id:$rev:${w}x$h"
        fullCache.get(key)?.let { return it }
        val bmp = renderById(context, id, w, h)
        fullCache.put(key, bmp)
        return bmp
    }

    fun cachedThumb(id: String, rev: Long): Bitmap? = thumbCache.get("$id:$rev")

    fun renderThumbCached(context: Context, id: String, rev: Long): Bitmap {
        val key = "$id:$rev"
        thumbCache.get(key)?.let { return it }
        val bmp = renderById(context, id, 280, 496)
        thumbCache.put(key, bmp)
        return bmp
    }

    fun renderById(context: Context, id: String, w: Int, h: Int): Bitmap {
        if (id == CUSTOM_PHOTO) {
            val file = customPhotoFile(context)
            if (file.exists()) {
                try {
                    val src = BitmapFactory.decodeFile(file.absolutePath)
                    if (src != null) return centerCropBitmap(src, w, h)
                } catch (_: Throwable) {}
            }
        }
        val spec = find(normalizeId(id)) ?: catalog.first()
        if (spec.drawableRes != null) {
            try {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    if (w <= 360) inSampleSize = 2
                }
                val decoded = BitmapFactory.decodeResource(context.resources, spec.drawableRes, opts)
                if (decoded != null) return centerCropBitmap(decoded, w, h)
            } catch (_: Throwable) {}
        }
        return renderStudioBackdrop(spec, w, h)
    }

    private fun centerCropBitmap(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val out = Bitmap.createBitmap(targetW.coerceAtLeast(64), targetH.coerceAtLeast(64), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val srcAspect = src.width.toFloat() / src.height.coerceAtLeast(1)
        val dstAspect = targetW.toFloat() / targetH.coerceAtLeast(1)
        val srcRect = if (srcAspect > dstAspect) {
            val cropW = (src.height * dstAspect).toInt().coerceIn(1, src.width)
            val left = (src.width - cropW) / 2
            Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstAspect).toInt().coerceIn(1, src.height)
            val top = (src.height - cropH) / 2
            Rect(0, top, src.width, top + cropH)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, srcRect, Rect(0, 0, targetW, targetH), paint)
        if (src != out) src.recycle()
        return out
    }

    /** Ultra-smooth minimalist Liquid Glass & AMOLED studio gradients (4 curated options). */
    private fun renderStudioBackdrop(spec: WallpaperSpec, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(64), h.coerceAtLeast(64), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val wf = w.toFloat()
        val hf = h.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(
            0f, 0f, wf * 0.4f, hf,
            spec.colors, floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, wf, hf, paint)

        when (spec.studioMode) {
            1 -> {
                // Tiranga Liquid Glass soft prism orbs
                drawSoftOrb(canvas, wf * 0.18f, hf * 0.22f, wf * 0.85f, 0x88FF9933.toInt())
                drawSoftOrb(canvas, wf * 0.82f, hf * 0.48f, wf * 0.72f, 0x44FFFFFF)
                drawSoftOrb(canvas, wf * 0.30f, hf * 0.82f, wf * 0.90f, 0x88138808.toInt())
            }
            2 -> {
                // iOS 26 Sapphire Liquid Glass
                drawSoftOrb(canvas, wf * 0.78f, hf * 0.20f, wf * 0.88f, 0xAA38BDF8.toInt())
                drawSoftOrb(canvas, wf * 0.20f, hf * 0.55f, wf * 0.82f, 0x99818CF8.toInt())
                drawSoftOrb(canvas, wf * 0.68f, hf * 0.86f, wf * 0.78f, 0x770EA5E9.toInt())
            }
            3 -> {
                // Emerald Dark Prism
                drawSoftOrb(canvas, wf * 0.25f, hf * 0.26f, wf * 0.82f, 0x9910B981.toInt())
                drawSoftOrb(canvas, wf * 0.80f, hf * 0.68f, wf * 0.88f, 0x8806B6D4.toInt())
            }
            else -> {
                // Pure AMOLED Black with subtle glass sheen
                drawSoftOrb(canvas, wf * 0.50f, hf * 0.18f, wf * 0.65f, 0x22FFFFFF)
            }
        }
        return bmp
    }

    private fun drawSoftOrb(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(cx, cy, radius, intArrayOf(color, 0x00000000), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, p)
    }
}
