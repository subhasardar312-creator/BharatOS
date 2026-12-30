package com.bharatos.launcher.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Wallpaper gallery categories shown as filter chips. */
enum class WpCategory(val id: String, val bn: String, val en: String) {
    ALL("all", "সব", "All"),
    INDIA("india", "ভারত", "India"),
    IOS("ios", "iOS ও One UI", "iOS & One UI"),
    ABSTRACT("abstract", "অ্যাবস্ট্র্যাক্ট", "Abstract"),
    NATURE("nature", "প্রকৃতি", "Nature"),
    NOTHING("nothing", "Nothing", "Nothing"),
    SPACE("space", "স্পেস", "Space")
}

/** Procedural art styles. Every style x every palette = one HD wallpaper. */
enum class WpKind(val id: String, val bn: String, val en: String, val category: WpCategory) {
    CHAKRA("chakra", "চক্র", "Chakra", WpCategory.INDIA),
    MANDALA("mandala", "মন্ডালা", "Mandala", WpCategory.INDIA),
    TAJ("taj", "তাজমহল", "Taj Night", WpCategory.INDIA),
    LOTUS("lotus", "পদ্ম", "Lotus", WpCategory.INDIA),
    MESH("mesh", "মেশ", "Mesh", WpCategory.IOS),
    AURORA("aurora", "অরোরা", "Aurora", WpCategory.IOS),
    BOKEH("bokeh", "বোকে", "Bokeh", WpCategory.IOS),
    GRADIENT("gradient", "গ্রেডিয়েন্ট", "Gradient", WpCategory.ABSTRACT),
    STRIPES("stripes", "স্ট্রাইপ", "Stripes", WpCategory.ABSTRACT),
    LOWPOLY("lowpoly", "লো-পলি", "Low Poly", WpCategory.ABSTRACT),
    RINGS("rings", "রিংস", "Rings", WpCategory.ABSTRACT),
    WAVES("waves", "ঢেউ", "Waves", WpCategory.NATURE),
    MOUNTAINS("mountains", "পাহাড়", "Mountains", WpCategory.NATURE),
    SUNSET("sunset", "সূর্যাস্ত", "Sunset", WpCategory.NATURE),
    DOTS("dots", "ডট ম্যাট্রিক্স", "Dot Matrix", WpCategory.NOTHING),
    GLYPH("glyph", "গ্লিফ", "Glyph", WpCategory.NOTHING),
    STARFIELD("stars", "তারা", "Starfield", WpCategory.SPACE),
    PLANET("planet", "গ্রহ", "Planet", WpCategory.SPACE)
}

data class WpPalette(
    val id: String,
    val bn: String,
    val en: String,
    val top: Int,
    val mid: Int,
    val bottom: Int,
    val a1: Int,
    val a2: Int,
    val a3: Int
)

data class WallpaperSpec(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val kind: WpKind,
    val palette: WpPalette
)

/**
 * BharatOS Wallpaper Engine: renders 280+ crisp HD wallpapers procedurally (zero download size),
 * plus the user's own gallery photo. Same renderer feeds Home, Lock Screen, thumbnails AND the
 * Android system/lock wallpaper sync, so every surface always matches perfectly.
 */
object WallpaperEngine {

    const val WEATHER_LIVE = "weather_live"
    const val CUSTOM_PHOTO = "custom_photo"
    const val DEFAULT_ID = "chakra_tiranga"

    private fun c(v: Long): Int = v.toInt()

    val palettes: List<WpPalette> = listOf(
        WpPalette("tiranga", "তিরঙ্গা", "Tiranga", c(0xFF331C0F), c(0xFF101926), c(0xFF0A2418), c(0xFFFF9933), c(0xFFFFFFFF), c(0xFF138808)),
        WpPalette("kesari", "কেশরী", "Saffron", c(0xFF3A1A08), c(0xFF1E1210), c(0xFF0E0A0A), c(0xFFFF9933), c(0xFFFFD27A), c(0xFFE85D04)),
        WpPalette("ocean", "সমুদ্র", "Ocean", c(0xFF06263D), c(0xFF0A1A2F), c(0xFF050B16), c(0xFF22D3EE), c(0xFF3B82F6), c(0xFF14B8A6)),
        WpPalette("emerald", "পান্না", "Emerald", c(0xFF052E1F), c(0xFF0A1F17), c(0xFF04100C), c(0xFF34D399), c(0xFFA3E635), c(0xFF10B981)),
        WpPalette("royal", "রাজকীয়", "Royal", c(0xFF1E0B3A), c(0xFF140A2A), c(0xFF0A0616), c(0xFFA855F7), c(0xFFEC4899), c(0xFF6366F1)),
        WpPalette("godhuli", "গোধূলি", "Dusk", c(0xFF3B0D1A), c(0xFF2A0E20), c(0xFF120814), c(0xFFFB7185), c(0xFFF59E0B), c(0xFFF97316)),
        WpPalette("midnight", "মধ্যরাত", "Midnight", c(0xFF0B1026), c(0xFF080C1C), c(0xFF03050D), c(0xFF60A5FA), c(0xFF818CF8), c(0xFFC084FC)),
        WpPalette("rose", "গোলাপ", "Rose", c(0xFF3A0F25), c(0xFF22091A), c(0xFF10050C), c(0xFFF472B6), c(0xFFFDA4AF), c(0xFFE11D48)),
        WpPalette("jaipur", "জয়পুর", "Jaipur", c(0xFF3B1D12), c(0xFF23140E), c(0xFF130D0B), c(0xFFF59E0B), c(0xFFFDBA74), c(0xFFB45309)),
        WpPalette("himalaya", "হিমালয়", "Himalaya", c(0xFF0D2842), c(0xFF13243B), c(0xFF081B22), c(0xFFBAE6FD), c(0xFF7DD3FC), c(0xFFE0F2FE)),
        WpPalette("mono", "নাথিং মনো", "Nothing Mono", c(0xFF141519), c(0xFF0A0B0D), c(0xFF050505), c(0xFFFFFFFF), c(0xFF9CA3AF), c(0xFFFF3B30)),
        WpPalette("forest", "বনভূমি", "Forest", c(0xFF0F2417), c(0xFF0B1A10), c(0xFF050D08), c(0xFF86EFAC), c(0xFF4ADE80), c(0xFFFACC15)),
        WpPalette("cyber", "সাইবার", "Cyber", c(0xFF0A0A1F), c(0xFF120626), c(0xFF05030F), c(0xFF22D3EE), c(0xFFF0ABFC), c(0xFFA3E635)),
        WpPalette("amoled", "AMOLED ব্ল্যাক", "AMOLED Black", c(0xFF000000), c(0xFF000000), c(0xFF000000), c(0xFF3B82F6), c(0xFFF43F5E), c(0xFF22C55E)),
        WpPalette("sonali", "সোনালি", "Golden", c(0xFF2A1E05), c(0xFF1A1405), c(0xFF0B0802), c(0xFFFCD34D), c(0xFFF59E0B), c(0xFFFEF3C7)),
        WpPalette("lavender", "ল্যাভেন্ডার", "Lavender", c(0xFF2B2145), c(0xFF1C1830), c(0xFF0E0C18), c(0xFFC4B5FD), c(0xFFA5B4FC), c(0xFFF9A8D4))
    )

    val catalog: List<WallpaperSpec> by lazy {
        val list = mutableListOf<WallpaperSpec>()
        for (kind in WpKind.entries) {
            for (p in palettes) {
                list.add(
                    WallpaperSpec(
                        id = "${kind.id}_${p.id}",
                        nameBn = "${p.bn} ${kind.bn}",
                        nameEn = "${p.en} ${kind.en}",
                        kind = kind,
                        palette = p
                    )
                )
            }
        }
        list
    }

    private val byId: Map<String, WallpaperSpec> by lazy { catalog.associateBy { it.id } }

    /** Maps old v1–v2.5 wallpaper ids onto the new gallery so existing users keep their look. */
    fun normalizeId(raw: String?): String {
        return when (raw) {
            null, "", "system", "tiranga" -> DEFAULT_ID
            "nothing" -> "dots_mono"
            "himalaya" -> "mountains_himalaya"
            "jaipur" -> "gradient_jaipur"
            WEATHER_LIVE, CUSTOM_PHOTO -> raw
            else -> if (byId.containsKey(raw)) raw else DEFAULT_ID
        }
    }

    fun find(id: String): WallpaperSpec? = byId[id]

    fun displayName(id: String, bn: Boolean): String = when (id) {
        WEATHER_LIVE -> if (bn) "লাইভ ওয়েদার" else "Live Weather"
        CUSTOM_PHOTO -> if (bn) "আমার ছবি" else "My Photo"
        else -> find(id)?.let { if (bn) it.nameBn else it.nameEn } ?: "BharatOS"
    }

    /** Instant placeholder gradient colors (shown for a few ms until the HD bitmap is ready). */
    fun baseColors(id: String): IntArray {
        val p = find(id)?.palette ?: palettes.first()
        return intArrayOf(p.top, p.mid, p.bottom)
    }

    // ---------------- Caches ----------------
    private val fullCache = LruCache<String, Bitmap>(3)
    private val thumbCache = object : LruCache<String, Bitmap>(28 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun cachedFull(id: String, rev: Long, w: Int, h: Int): Bitmap? = fullCache.get("$id#$rev@${w}x$h")
    fun cachedThumb(id: String, rev: Long): Bitmap? = thumbCache.get("$id#$rev")

    fun renderFullCached(context: Context, id: String, rev: Long, w: Int, h: Int): Bitmap {
        val key = "$id#$rev@${w}x$h"
        fullCache.get(key)?.let { return it }
        val bmp = renderById(context, id, w, h)
        fullCache.put(key, bmp)
        return bmp
    }

    fun renderThumbCached(context: Context, id: String, rev: Long): Bitmap {
        val key = "$id#$rev"
        thumbCache.get(key)?.let { return it }
        val bmp = renderById(context, id, 216, 468)
        thumbCache.put(key, bmp)
        return bmp
    }

    fun renderById(context: Context, id: String, w: Int, h: Int): Bitmap {
        return when (id) {
            CUSTOM_PHOTO -> renderCustomPhoto(context, w, h) ?: render(byId.getValue(DEFAULT_ID), w, h)
            WEATHER_LIVE -> render(byId["gradient_midnight"] ?: byId.getValue(DEFAULT_ID), w, h)
            else -> render(byId[id] ?: byId.getValue(DEFAULT_ID), w, h)
        }
    }

    // ---------------- Custom gallery photo ----------------
    fun customPhotoFile(context: Context): File = File(context.filesDir, "bharatos_custom_wallpaper.jpg")

    fun hasCustomPhoto(context: Context): Boolean = customPhotoFile(context).let { it.exists() && it.length() > 0 }

    /** Copies the picked photo into private storage (downscaled + EXIF-rotated) so it survives reboots. */
    fun importCustomPhoto(context: Context, uri: Uri): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
            var sample = 1
            while (min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1300) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return false

            val rotation = try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    when (android.media.ExifInterface(input).getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )) {
                        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (_: Throwable) { 0f }
            if (rotation != 0f) {
                val m = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                if (rotated != bmp) bmp.recycle()
                bmp = rotated
            }
            FileOutputStream(customPhotoFile(context)).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            bmp.recycle()
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun renderCustomPhoto(context: Context, w: Int, h: Int): Bitmap? {
        return try {
            val f = customPhotoFile(context)
            if (!f.exists()) return null
            val src = BitmapFactory.decodeFile(f.absolutePath) ?: return null
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val cv = Canvas(out)
            val scale = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
            val dw = src.width * scale
            val dh = src.height * scale
            val left = (w - dw) / 2f
            val top = (h - dh) / 2f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            cv.drawBitmap(src, null, RectF(left, top, left + dw, top + dh), paint)
            src.recycle()
            out
        } catch (_: Throwable) {
            null
        }
    }

    // ---------------- Color helpers ----------------
    private fun withAlpha(color: Int, a: Int): Int = (color and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    private fun lerpColor(a: Int, b: Int, t: Float): Int {
        val tt = t.coerceIn(0f, 1f)
        val aa = (a ushr 24) and 0xFF; val ar = (a shr 16) and 0xFF; val ag = (a shr 8) and 0xFF; val ab = a and 0xFF
        val ba = (b ushr 24) and 0xFF; val br = (b shr 16) and 0xFF; val bg = (b shr 8) and 0xFF; val bb = b and 0xFF
        return ((aa + (ba - aa) * tt).toInt() shl 24) or
            ((ar + (br - ar) * tt).toInt() shl 16) or
            ((ag + (bg - ag) * tt).toInt() shl 8) or
            (ab + (bb - ab) * tt).toInt()
    }

    private val BLACK = 0xFF000000.toInt()
    private val WHITE = 0xFFFFFFFF.toInt()

    private fun darken(color: Int, f: Float): Int = lerpColor(color, BLACK, f)

    private fun glow(cv: Canvas, paint: Paint, x: Float, y: Float, r: Float, color: Int, alpha: Int) {
        if (r <= 1f) return
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(x, y, r, intArrayOf(withAlpha(color, alpha), withAlpha(color, 0)), null, Shader.TileMode.CLAMP)
        cv.drawCircle(x, y, r, paint)
        paint.shader = null
    }

    private fun stars(cv: Canvas, paint: Paint, rnd: Random, w: Float, h: Float, count: Int, maxY: Float, s: Float) {
        paint.style = Paint.Style.FILL
        paint.shader = null
        repeat(count) {
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * maxY
            val r = (0.6f + rnd.nextFloat() * 2.0f) * s
            paint.color = withAlpha(WHITE, 70 + rnd.nextInt(185))
            cv.drawCircle(x, y, r, paint)
        }
    }

    // ---------------- Master renderer ----------------
    fun render(spec: WallpaperSpec, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val p = spec.palette
        val rnd = Random(spec.id.hashCode())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val W = w.toFloat()
        val H = h.toFloat()
        val s = W / 1080f

        // Base vertical gradient
        paint.shader = LinearGradient(0f, 0f, 0f, H, intArrayOf(p.top, p.mid, p.bottom), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, W, H, paint)
        paint.shader = null

        when (spec.kind) {
            WpKind.CHAKRA -> drawChakra(cv, paint, p, W, H, s)
            WpKind.MANDALA -> drawMandala(cv, paint, p, W, H, s)
            WpKind.TAJ -> drawTaj(cv, paint, p, rnd, W, H, s)
            WpKind.LOTUS -> drawLotus(cv, paint, p, W, H, s)
            WpKind.MESH -> drawMesh(cv, paint, p, rnd, W, H)
            WpKind.AURORA -> drawAurora(cv, paint, p, rnd, W, H, s)
            WpKind.BOKEH -> drawBokeh(cv, paint, p, rnd, W, H, s)
            WpKind.GRADIENT -> drawGradient(cv, paint, p, W, H)
            WpKind.STRIPES -> drawStripes(cv, paint, p, W, H)
            WpKind.LOWPOLY -> drawLowPoly(cv, paint, p, rnd, W, H)
            WpKind.RINGS -> drawRings(cv, paint, p, W, H, s)
            WpKind.WAVES -> drawWaves(cv, paint, p, rnd, W, H)
            WpKind.MOUNTAINS -> drawMountains(cv, paint, p, rnd, W, H)
            WpKind.SUNSET -> drawSunset(cv, paint, p, W, H)
            WpKind.DOTS -> drawDots(cv, paint, p, W, H, s)
            WpKind.GLYPH -> drawGlyph(cv, paint, p, W, H, s)
            WpKind.STARFIELD -> drawStarfield(cv, paint, p, rnd, W, H, s)
            WpKind.PLANET -> drawPlanet(cv, paint, p, rnd, W, H, s)
        }

        // Soft vignette + bottom dim so Home icons & Lock clock always stay readable
        paint.style = Paint.Style.FILL
        paint.maskFilter = null
        paint.shader = RadialGradient(
            W / 2f, H * 0.45f, H * 0.78f,
            intArrayOf(withAlpha(BLACK, 0), withAlpha(BLACK, 0), withAlpha(BLACK, 120)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        cv.drawRect(0f, 0f, W, H, paint)
        paint.shader = LinearGradient(0f, H * 0.78f, 0f, H, intArrayOf(withAlpha(BLACK, 0), withAlpha(BLACK, 90)), null, Shader.TileMode.CLAMP)
        cv.drawRect(0f, H * 0.78f, W, H, paint)
        paint.shader = null
        return bmp
    }

    // ---------------- India ----------------
    private fun drawChakra(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float, s: Float) {
        glow(cv, paint, W * 0.15f, H * 0.04f, W * 1.0f, p.a1, 150)
        glow(cv, paint, W * 0.9f, H * 0.98f, W * 1.05f, p.a3, 150)
        glow(cv, paint, W * 0.5f, H * 0.45f, W * 0.6f, p.a2, 36)
        val cx = W * 0.5f
        val cy = H * 0.45f
        val r = W * 0.30f
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.color = withAlpha(p.a2, 90)
        paint.strokeWidth = 7f * s
        cv.drawCircle(cx, cy, r, paint)
        paint.strokeWidth = 2.5f * s
        paint.color = withAlpha(p.a2, 70)
        for (i in 0 until 24) {
            val ang = (i * 15.0) * PI / 180.0
            cv.drawLine(
                cx + (r * 0.12f) * cos(ang).toFloat(), cy + (r * 0.12f) * sin(ang).toFloat(),
                cx + r * cos(ang).toFloat(), cy + r * sin(ang).toFloat(), paint
            )
        }
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(p.a2, 90)
        cv.drawCircle(cx, cy, r * 0.1f, paint)
        // Tricolor ribbons
        paint.shader = LinearGradient(0f, 0f, W, 0f, intArrayOf(withAlpha(p.a1, 0), withAlpha(p.a1, 110), withAlpha(p.a1, 0)), null, Shader.TileMode.CLAMP)
        cv.drawRect(0f, H * 0.80f, W, H * 0.80f + 6f * s, paint)
        paint.shader = LinearGradient(0f, 0f, W, 0f, intArrayOf(withAlpha(p.a2, 0), withAlpha(p.a2, 90), withAlpha(p.a2, 0)), null, Shader.TileMode.CLAMP)
        cv.drawRect(0f, H * 0.80f + 14f * s, W, H * 0.80f + 20f * s, paint)
        paint.shader = LinearGradient(0f, 0f, W, 0f, intArrayOf(withAlpha(p.a3, 0), withAlpha(p.a3, 120), withAlpha(p.a3, 0)), null, Shader.TileMode.CLAMP)
        cv.drawRect(0f, H * 0.80f + 28f * s, W, H * 0.80f + 34f * s, paint)
        paint.shader = null
    }

    private fun drawMandala(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float, s: Float) {
        val cx = W * 0.5f
        val cy = H * 0.44f
        glow(cv, paint, cx, cy, W * 0.75f, p.a1, 110)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        for (ring in 0 until 6) {
            val r = W * (0.07f + ring * 0.075f)
            val petals = 8 + ring * 4
            val pw = W * (0.018f + ring * 0.006f)
            val ph = W * (0.035f + ring * 0.008f)
            paint.strokeWidth = (2.2f + ring * 0.3f) * s
            paint.color = withAlpha(lerpColor(p.a1, p.a2, ring / 5f), 170 - ring * 18)
            for (k in 0 until petals) {
                cv.save()
                cv.rotate(k * 360f / petals + ring * 7f, cx, cy)
                cv.drawOval(RectF(cx - pw, cy - r - ph, cx + pw, cy - r + ph), paint)
                cv.restore()
            }
            paint.strokeWidth = 1.4f * s
            paint.color = withAlpha(p.a3, 80)
            cv.drawCircle(cx, cy, r + ph + 6f * s, paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(p.a2, 150)
        cv.drawCircle(cx, cy, W * 0.03f, paint)
    }

    private fun drawTaj(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float, s: Float) {
        stars(cv, paint, rnd, W, H, 110, H * 0.5f, s)
        // Moon
        glow(cv, paint, W * 0.76f, H * 0.15f, W * 0.32f, p.a2, 90)
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(lerpColor(p.a2, WHITE, 0.6f), 235)
        cv.drawCircle(W * 0.76f, H * 0.15f, W * 0.075f, paint)
        // Horizon glow
        glow(cv, paint, W * 0.5f, H * 0.70f, W * 0.8f, p.a1, 90)

        val sil = darken(p.bottom, 0.55f)
        paint.color = sil
        // Main dome & body
        cv.drawOval(RectF(W * 0.365f, H * 0.425f, W * 0.635f, H * 0.585f), paint)
        cv.drawRect(W * 0.497f, H * 0.385f, W * 0.503f, H * 0.43f, paint)
        cv.drawRect(W * 0.32f, H * 0.53f, W * 0.68f, H * 0.665f, paint)
        // Small side domes
        cv.drawCircle(W * 0.37f, H * 0.535f, W * 0.04f, paint)
        cv.drawCircle(W * 0.63f, H * 0.535f, W * 0.04f, paint)
        // Minarets
        cv.drawRect(W * 0.215f, H * 0.47f, W * 0.245f, H * 0.665f, paint)
        cv.drawRect(W * 0.755f, H * 0.47f, W * 0.785f, H * 0.665f, paint)
        cv.drawCircle(W * 0.23f, H * 0.468f, W * 0.022f, paint)
        cv.drawCircle(W * 0.77f, H * 0.468f, W * 0.022f, paint)
        // Platform
        cv.drawRect(W * 0.16f, H * 0.665f, W * 0.84f, H * 0.70f, paint)
        // Arch glow
        paint.color = withAlpha(p.a1, 120)
        cv.drawRoundRect(RectF(W * 0.47f, H * 0.585f, W * 0.53f, H * 0.665f), W * 0.03f, W * 0.03f, paint)
        // Water + reflection shimmer
        paint.shader = LinearGradient(0f, H * 0.70f, 0f, H, intArrayOf(darken(p.mid, 0.2f), darken(p.bottom, 0.6f)), null, Shader.TileMode.CLAMP)
        cv.drawRect(0f, H * 0.70f, W, H, paint)
        paint.shader = null
        for (k in 0 until 16) {
            val y = H * 0.715f + k * H * 0.014f
            val half = W * (0.26f - k * 0.013f)
            paint.color = withAlpha(p.a2, 70 - k * 4)
            cv.drawRoundRect(RectF(W * 0.5f - half, y, W * 0.5f + half, y + 3f * s), 2f * s, 2f * s, paint)
        }
    }

    private fun drawLotus(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float, s: Float) {
        val cx = W * 0.5f
        val cy = H * 0.66f
        glow(cv, paint, cx, cy - W * 0.15f, W * 0.85f, p.a1, 120)
        val angles = floatArrayOf(-78f, -52f, -26f, 0f, 26f, 52f, 78f)
        val lens = floatArrayOf(0.20f, 0.27f, 0.33f, 0.37f, 0.33f, 0.27f, 0.20f)
        for (i in angles.indices) {
            val len = W * lens[i]
            val pw = W * 0.085f
            val path = Path().apply {
                moveTo(cx, cy)
                quadTo(cx - pw, cy - len * 0.55f, cx, cy - len)
                quadTo(cx + pw, cy - len * 0.55f, cx, cy)
                close()
            }
            cv.save()
            cv.rotate(angles[i], cx, cy)
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(cx, cy, cx, cy - len, intArrayOf(withAlpha(p.a3, 210), withAlpha(p.a1, 200), withAlpha(p.a2, 230)), null, Shader.TileMode.CLAMP)
            cv.drawPath(path, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f * s
            paint.color = withAlpha(p.a2, 150)
            cv.drawPath(path, paint)
            cv.restore()
        }
        // Ripples
        paint.style = Paint.Style.STROKE
        for (k in 1..5) {
            paint.strokeWidth = 2f * s
            paint.color = withAlpha(p.a2, 80 - k * 12)
            cv.drawOval(RectF(cx - W * 0.12f * k, cy + 10f * s, cx + W * 0.12f * k, cy + 10f * s + W * 0.035f * k), paint)
        }
        paint.style = Paint.Style.FILL
    }

    // ---------------- iOS / One UI ----------------
    private fun drawMesh(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float) {
        val cols = intArrayOf(p.a1, p.a2, p.a3, p.a1, p.a3, p.a2)
        for (i in cols.indices) {
            val x = rnd.nextFloat() * W
            val y = rnd.nextFloat() * H * 0.95f
            val r = W * (0.55f + rnd.nextFloat() * 0.45f)
            glow(cv, paint, x, y, r, cols[i], 150 + rnd.nextInt(60))
        }
    }

    private fun drawAurora(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float, s: Float) {
        stars(cv, paint, rnd, W, H, 90, H * 0.7f, s)
        val cols = intArrayOf(p.a1, p.a3, p.a2, p.a1)
        paint.maskFilter = BlurMaskFilter(46f * s, BlurMaskFilter.Blur.NORMAL)
        for (i in 0 until 4) {
            val y0 = H * (0.14f + i * 0.11f)
            val thick = H * (0.14f + rnd.nextFloat() * 0.06f)
            val amp = H * (0.03f + rnd.nextFloat() * 0.03f)
            val freq = 1.2f + rnd.nextFloat() * 1.4f
            val phase = rnd.nextFloat() * 6.28f
            val path = Path()
            val steps = 24
            for (k in 0..steps) {
                val x = W * k / steps
                val y = y0 + amp * sin(freq * k / steps * 2 * PI + phase).toFloat()
                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            for (k in steps downTo 0) {
                val x = W * k / steps
                val y = y0 + thick + amp * sin(freq * k / steps * 2 * PI + phase + 0.6f).toFloat()
                path.lineTo(x, y)
            }
            path.close()
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(0f, y0, 0f, y0 + thick, intArrayOf(withAlpha(cols[i], 0), withAlpha(cols[i], 170), withAlpha(cols[i], 0)), null, Shader.TileMode.CLAMP)
            cv.drawPath(path, paint)
        }
        paint.maskFilter = null
        paint.shader = null
        // Dark ridge silhouette
        val ridge = Path().apply {
            moveTo(0f, H)
            lineTo(0f, H * 0.82f)
            var x = 0f
            while (x <= W) {
                lineTo(x, H * (0.80f + rnd.nextFloat() * 0.05f))
                x += W / 10f
            }
            lineTo(W, H)
            close()
        }
        paint.color = darken(p.bottom, 0.6f)
        cv.drawPath(ridge, paint)
    }

    private fun drawBokeh(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float, s: Float) {
        glow(cv, paint, W * 0.3f, H * 0.3f, W * 0.9f, p.a1, 80)
        glow(cv, paint, W * 0.8f, H * 0.75f, W * 0.9f, p.a3, 80)
        val cols = intArrayOf(p.a1, p.a2, p.a3)
        repeat(46) {
            val x = rnd.nextFloat() * W
            val y = rnd.nextFloat() * H
            val r = (24f + rnd.nextFloat() * 120f) * s
            val col = cols[rnd.nextInt(3)]
            val a = 40 + rnd.nextInt(80)
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(x, y, r, intArrayOf(withAlpha(col, a), withAlpha(col, (a * 0.45f).toInt())), null, Shader.TileMode.CLAMP)
            cv.drawCircle(x, y, r, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.6f * s
            paint.color = withAlpha(col, a + 30)
            cv.drawCircle(x, y, r, paint)
        }
        paint.style = Paint.Style.FILL
    }

    // ---------------- Abstract ----------------
    private fun drawGradient(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float) {
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, 0f, W, H, intArrayOf(withAlpha(p.a1, 170), withAlpha(p.a2, 70), withAlpha(p.a3, 0)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, W, H, paint)
        paint.shader = null
        glow(cv, paint, W * 0.95f, H * 0.92f, W * 0.95f, p.a3, 140)
    }

    private fun drawStripes(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float) {
        val cols = intArrayOf(p.a1, p.a2, p.a3, p.mid, p.a1, p.a3)
        cv.save()
        cv.rotate(-32f, W / 2f, H / 2f)
        val band = W * 0.2f
        var x = -H
        var i = 0
        while (x < W + H) {
            paint.style = Paint.Style.FILL
            val col = cols[i % cols.size]
            paint.shader = LinearGradient(0f, -H, 0f, H * 2f, intArrayOf(withAlpha(col, 30), withAlpha(col, 130), withAlpha(col, 20)), null, Shader.TileMode.CLAMP)
            cv.drawRect(x, -H, x + band * 0.92f, H * 2f, paint)
            x += band
            i++
        }
        paint.shader = null
        cv.restore()
    }

    private fun drawLowPoly(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float) {
        val cols = 7
        val rows = 14
        val cw = W / cols
        val ch = H / rows
        val px = Array(rows + 1) { FloatArray(cols + 1) }
        val py = Array(rows + 1) { FloatArray(cols + 1) }
        for (r in 0..rows) for (c in 0..cols) {
            val jx = if (c == 0 || c == cols) 0f else (rnd.nextFloat() - 0.5f) * cw * 0.7f
            val jy = if (r == 0 || r == rows) 0f else (rnd.nextFloat() - 0.5f) * ch * 0.7f
            px[r][c] = c * cw + jx
            py[r][c] = r * ch + jy
        }
        paint.style = Paint.Style.FILL
        paint.shader = null
        for (r in 0 until rows) for (c in 0 until cols) {
            val t = r / rows.toFloat()
            val baseCol = if (t < 0.5f) lerpColor(p.a1, p.a2, t * 2f) else lerpColor(p.a2, p.a3, (t - 0.5f) * 2f)
            for (tri in 0 until 2) {
                val shade = 0.45f + rnd.nextFloat() * 0.35f
                paint.color = lerpColor(darken(baseCol, shade), p.mid, 0.25f)
                val path = Path()
                if (tri == 0) {
                    path.moveTo(px[r][c], py[r][c]); path.lineTo(px[r][c + 1], py[r][c + 1]); path.lineTo(px[r + 1][c], py[r + 1][c])
                } else {
                    path.moveTo(px[r][c + 1], py[r][c + 1]); path.lineTo(px[r + 1][c + 1], py[r + 1][c + 1]); path.lineTo(px[r + 1][c], py[r + 1][c])
                }
                path.close()
                cv.drawPath(path, paint)
            }
        }
    }

    private fun drawRings(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float, s: Float) {
        paint.style = Paint.Style.STROKE
        paint.shader = null
        for (i in 0 until 22) {
            paint.strokeWidth = W * 0.032f
            paint.color = withAlpha(lerpColor(p.a1, p.a2, i / 21f), 170 - i * 7)
            cv.drawCircle(W * 1.05f, H * 0.12f, (i + 1) * W * 0.085f, paint)
        }
        for (i in 0 until 12) {
            paint.strokeWidth = W * 0.022f
            paint.color = withAlpha(p.a3, 120 - i * 9)
            cv.drawCircle(-W * 0.1f, H * 0.95f, (i + 1) * W * 0.07f, paint)
        }
        paint.style = Paint.Style.FILL
        paint.strokeWidth = 1f * s
    }

    // ---------------- Nature ----------------
    private fun drawWaves(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float) {
        glow(cv, paint, W * 0.5f, H * 0.18f, W * 0.9f, p.a1, 120)
        paint.style = Paint.Style.FILL
        paint.shader = null
        for (i in 0 until 6) {
            val y0 = H * (0.42f + i * 0.09f)
            val amp = H * (0.022f + rnd.nextFloat() * 0.02f)
            val freq = 0.8f + rnd.nextFloat() * 1.2f
            val ph = rnd.nextFloat() * 6.28f
            val path = Path().apply {
                moveTo(0f, H)
                val steps = 30
                for (k in 0..steps) {
                    val x = W * k / steps
                    lineTo(x, y0 + amp * sin(freq * k / steps * 2 * PI + ph).toFloat())
                }
                lineTo(W, H)
                close()
            }
            val t = i / 5f
            paint.color = withAlpha(lerpColor(p.a1, darken(p.a2, 0.55f), t), 110 + i * 25)
            cv.drawPath(path, paint)
        }
    }

    private fun drawMountains(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float) {
        glow(cv, paint, W * 0.68f, H * 0.30f, W * 0.55f, p.a1, 140)
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(lerpColor(p.a2, WHITE, 0.4f), 220)
        cv.drawCircle(W * 0.68f, H * 0.30f, W * 0.07f, paint)
        for (i in 0 until 5) {
            val baseY = H * (0.50f + i * 0.085f)
            val peak = H * 0.13f * (1f - i * 0.12f)
            val path = Path().apply {
                moveTo(0f, H)
                lineTo(0f, baseY - rnd.nextFloat() * peak)
                var x = 0f
                val step = W / (8 + i)
                while (x < W) {
                    x += step
                    lineTo(x.coerceAtMost(W), baseY - rnd.nextFloat() * peak)
                }
                lineTo(W, H)
                close()
            }
            paint.color = lerpColor(lerpColor(p.mid, p.a3, 0.35f), BLACK, 0.22f + i * 0.15f)
            cv.drawPath(path, paint)
            // Mist layer
            paint.shader = LinearGradient(0f, baseY - peak, 0f, baseY + H * 0.06f, intArrayOf(withAlpha(WHITE, 0), withAlpha(p.a2, 26), withAlpha(WHITE, 0)), null, Shader.TileMode.CLAMP)
            cv.drawRect(0f, baseY - peak, W, baseY + H * 0.06f, paint)
            paint.shader = null
        }
    }

    private fun drawSunset(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float) {
        val horizon = H * 0.62f
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, 0f, 0f, horizon, intArrayOf(p.top, darken(p.a3, 0.35f), p.a1), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, W, horizon, paint)
        paint.shader = null
        glow(cv, paint, W * 0.5f, horizon, W * 0.7f, p.a2, 150)
        paint.shader = LinearGradient(0f, horizon - W * 0.17f, 0f, horizon, intArrayOf(lerpColor(p.a2, WHITE, 0.3f), p.a1), null, Shader.TileMode.CLAMP)
        cv.save()
        cv.clipRect(0f, 0f, W, horizon)
        cv.drawCircle(W * 0.5f, horizon, W * 0.17f, paint)
        cv.restore()
        paint.shader = LinearGradient(0f, horizon, 0f, H, intArrayOf(darken(p.a3, 0.55f), darken(p.bottom, 0.4f)), null, Shader.TileMode.CLAMP)
        cv.drawRect(0f, horizon, W, H, paint)
        paint.shader = null
        for (k in 0 until 20) {
            val y = horizon + H * 0.012f + k * H * 0.017f
            val half = W * (0.2f - k * 0.008f) + (if (k % 2 == 0) W * 0.03f else 0f)
            paint.color = withAlpha(p.a2, 150 - k * 6)
            cv.drawRoundRect(RectF(W * 0.5f - half, y, W * 0.5f + half, y + H * 0.004f), 4f, 4f, paint)
        }
    }

    // ---------------- Nothing ----------------
    private fun drawDots(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float, s: Float) {
        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = withAlpha(BLACK, 150)
        cv.drawRect(0f, 0f, W, H, paint)
        val step = 26f * s
        val cx = W * 0.5f
        val cy = H * 0.40f
        val ringR = W * 0.32f
        var y = step / 2f
        while (y < H) {
            var x = step / 2f
            while (x < W) {
                val d = hypot(x - cx, y - cy)
                val onRing = abs(d - ringR) < step * 1.1f
                val onLine = abs(x - cx) < step * 0.6f && y > cy + ringR + step * 2 && y < H * 0.85f
                if (onRing || onLine) {
                    paint.color = withAlpha(p.a1, 225)
                    cv.drawCircle(x, y, 4.6f * s, paint)
                } else {
                    paint.color = withAlpha(p.a2, 38)
                    cv.drawCircle(x, y, 2.6f * s, paint)
                }
                x += step
            }
            y += step
        }
        // Signature accent dot
        paint.color = p.a3
        cv.drawCircle(cx + ringR * 0.707f, cy - ringR * 0.707f, 9f * s, paint)
    }

    private fun drawGlyph(cv: Canvas, paint: Paint, p: WpPalette, W: Float, H: Float, s: Float) {
        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = withAlpha(BLACK, 185)
        cv.drawRect(0f, 0f, W, H, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (pass in 0..1) {
            if (pass == 0) {
                paint.maskFilter = BlurMaskFilter(26f * s, BlurMaskFilter.Blur.NORMAL)
                paint.color = withAlpha(p.a1, 140)
                paint.strokeWidth = 22f * s
            } else {
                paint.maskFilter = null
                paint.color = withAlpha(WHITE, 235)
                paint.strokeWidth = 9f * s
            }
            cv.drawArc(RectF(W * 0.14f, H * 0.14f, W * 0.46f, H * 0.14f + W * 0.32f), 200f, 260f, false, paint)
            cv.drawLine(W * 0.62f, H * 0.17f, W * 0.80f, H * 0.29f, paint)
            cv.drawLine(W * 0.5f, H * 0.46f, W * 0.5f, H * 0.66f, paint)
            cv.drawArc(RectF(W * 0.28f, H * 0.74f, W * 0.72f, H * 0.74f + W * 0.44f), 200f, 140f, false, paint)
        }
        paint.maskFilter = null
        paint.style = Paint.Style.FILL
        paint.color = p.a3
        cv.drawCircle(W * 0.5f, H * 0.70f, 12f * s, paint)
        paint.strokeCap = Paint.Cap.BUTT
    }

    // ---------------- Space ----------------
    private fun drawStarfield(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float, s: Float) {
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(BLACK, 110)
        cv.drawRect(0f, 0f, W, H, paint)
        glow(cv, paint, W * 0.25f, H * 0.35f, W * 0.7f, p.a1, 95)
        glow(cv, paint, W * 0.75f, H * 0.55f, W * 0.65f, p.a2, 85)
        glow(cv, paint, W * 0.45f, H * 0.75f, W * 0.5f, p.a3, 70)
        stars(cv, paint, rnd, W, H, 360, H, s)
        // Bright flare stars
        paint.strokeWidth = 1.6f * s
        repeat(7) {
            val x = rnd.nextFloat() * W
            val y = rnd.nextFloat() * H
            val r = (14f + rnd.nextFloat() * 18f) * s
            glow(cv, paint, x, y, r * 1.6f, WHITE, 120)
            paint.color = withAlpha(WHITE, 200)
            cv.drawLine(x - r, y, x + r, y, paint)
            cv.drawLine(x, y - r, x, y + r, paint)
        }
    }

    private fun drawPlanet(cv: Canvas, paint: Paint, p: WpPalette, rnd: Random, W: Float, H: Float, s: Float) {
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(BLACK, 120)
        cv.drawRect(0f, 0f, W, H, paint)
        stars(cv, paint, rnd, W, H, 220, H, s)
        val cx = W * 0.56f
        val cy = H * 0.64f
        val r = W * 0.42f
        glow(cv, paint, cx, cy, r * 1.35f, p.a1, 90)
        paint.shader = RadialGradient(cx - r * 0.45f, cy - r * 0.5f, r * 1.7f, intArrayOf(lerpColor(p.a1, WHITE, 0.15f), darken(p.a2, 0.45f), BLACK), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        cv.drawCircle(cx, cy, r, paint)
        paint.shader = null
        // Rings
        cv.save()
        cv.rotate(-16f, cx, cy)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 7f * s
        paint.color = withAlpha(p.a2, 170)
        cv.drawOval(RectF(cx - r * 1.55f, cy - r * 0.2f, cx + r * 1.55f, cy + r * 0.2f), paint)
        paint.strokeWidth = 3f * s
        paint.color = withAlpha(p.a3, 130)
        cv.drawOval(RectF(cx - r * 1.75f, cy - r * 0.26f, cx + r * 1.75f, cy + r * 0.26f), paint)
        cv.restore()
        paint.style = Paint.Style.FILL
    }
}
