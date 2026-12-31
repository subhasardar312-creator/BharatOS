package com.bharatos.launcher.vajra.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import com.bharatos.launcher.vajra.security.VajraSecurityEngine
import kotlin.math.abs

/**
 * VAJRA AI Vision Engine (Optional & Permission-Gated)
 *
 * Inspects local user-selected screenshots, photos, or documents on device.
 * Strictly checks the VAJRA Camera/Vision privacy switch before touching any Uri or pixels.
 * Honors zero hidden camera access and zero unauthorized cloud uploads.
 */
enum class VisionSceneClass(val labelEn: String, val labelBn: String) {
    DOCUMENT_OR_SCREENSHOT("Document / Screenshot Likely", "ডকুমেন্ট / স্ক্রিনশট"),
    DARK_LOW_KEY_SCENE("Night / Low-Light Scene", "রাতের / কম আলোর দৃশ্য"),
    HIGH_BRIGHTNESS_SCENE("Bright / Outdoor Photo", "উজ্জ্বল / দিনের আলো"),
    GENERAL_PHOTO("General Color Photograph", "সাধারণ ছবি")
}

data class VajraVisionAnalysis(
    val permitted: Boolean,
    val fileName: String,
    val widthPx: Int,
    val heightPx: Int,
    val avgLuminancePct: Int,
    val edgeContrastScore: Int,
    val dominantHueNote: String,
    val sceneClass: VisionSceneClass,
    val ocrNoteEn: String,
    val ocrNoteBn: String
)

object VajraVisionEngine {

    /**
     * Pure pixel grid classifier (also directly unit-testable on synthetic RGB sample arrays).
     */
    fun classifyLuminanceAndContrast(
        widthPx: Int,
        heightPx: Int,
        avgLuminance0To255: Int,
        avgEdgeDiff: Int,
        whiteRatioPct: Int,
        warmBias: Int
    ): Pair<VisionSceneClass, String> {
        val scene = when {
            whiteRatioPct >= 48 || (avgEdgeDiff >= 38 && whiteRatioPct >= 30) -> VisionSceneClass.DOCUMENT_OR_SCREENSHOT
            avgLuminance0To255 < 55 -> VisionSceneClass.DARK_LOW_KEY_SCENE
            avgLuminance0To255 > 180 -> VisionSceneClass.HIGH_BRIGHTNESS_SCENE
            else -> VisionSceneClass.GENERAL_PHOTO
        }
        val tone = when {
            warmBias > 18 -> "Warm / Golden tones dominant"
            warmBias < -18 -> "Cool / Cyan-Blue tones dominant"
            else -> "Neutral balanced tone"
        }
        return scene to "$tone (${widthPx}x${heightPx})"
    }

    fun inspectImageUri(
        context: Context,
        uri: Uri,
        cameraPrivacyAllowed: Boolean
    ): VajraVisionAnalysis {
        if (!cameraPrivacyAllowed) {
            return VajraVisionAnalysis(
                permitted = false,
                fileName = "blocked",
                widthPx = 0,
                heightPx = 0,
                avgLuminancePct = 0,
                edgeContrastScore = 0,
                dominantHueNote = "Blocked by VAJRA Vision Privacy Kill-Switch",
                sceneClass = VisionSceneClass.GENERAL_PHOTO,
                ocrNoteEn = "Enable Camera/Vision Privacy Switch in VAJRA Privacy Dashboard to inspect local images.",
                ocrNoteBn = "ছবি বিশ্লেষণ করতে প্রাইভেসি ড্যাশবোর্ড থেকে ক্যামেরা/ভিশন সুইচ চালু করুন।"
            )
        }

        var name = uri.lastPathSegment ?: "image.jpg"
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) name = c.getString(idx) ?: name
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        }
        val origW = bounds.outWidth.coerceAtLeast(1)
        val origH = bounds.outHeight.coerceAtLeast(1)

        val opts = BitmapFactory.Options().apply {
            inSampleSize = maxOf(1, maxOf(origW, origH) / 128)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()

        if (bmp == null) {
            return VajraVisionAnalysis(
                permitted = true,
                fileName = name,
                widthPx = origW,
                heightPx = origH,
                avgLuminancePct = 0,
                edgeContrastScore = 0,
                dominantHueNote = "Unable to decode bitmap stream",
                sceneClass = VisionSceneClass.GENERAL_PHOTO,
                ocrNoteEn = "Image metadata (${origW}x${origH}) read locally; pixel decoder unsupported.",
                ocrNoteBn = "ছবির মাপ (${origW}x${origH}) পড়া হয়েছে।"
            )
        }

        var totalLum = 0L
        var edgeSum = 0L
        var whitePx = 0
        var warmSum = 0L
        val w = bmp.width
        val h = bmp.height
        val count = (w * h).coerceAtLeast(1)

        for (y in 0 until h) {
            var prevLum = 0
            for (x in 0 until w) {
                val px = bmp.getPixel(x, y)
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val lum = (r * 299 + g * 587 + b * 114) / 1000
                totalLum += lum
                if (r > 220 && g > 220 && b > 220) whitePx++
                warmSum += (r - b)
                if (x > 0) edgeSum += abs(lum - prevLum)
                prevLum = lum
            }
        }
        bmp.recycle()

        val avgLum = (totalLum / count).toInt().coerceIn(0, 255)
        val avgEdge = (edgeSum / count).toInt().coerceIn(0, 255)
        val whitePct = ((whitePx * 100f) / count).toInt().coerceIn(0, 100)
        val warmBias = (warmSum / count).toInt()
        val (scene, toneNote) = classifyLuminanceAndContrast(origW, origH, avgLum, avgEdge, whitePct, warmBias)

        VajraSecurityEngine.appendAudit(context, "VajraVision", "Locally analyzed '$name' ($toneNote)", leftDevice = false)

        return VajraVisionAnalysis(
            permitted = true,
            fileName = name,
            widthPx = origW,
            heightPx = origH,
            avgLuminancePct = (avgLum * 100) / 255,
            edgeContrastScore = avgEdge,
            dominantHueNote = toneNote,
            sceneClass = scene,
            ocrNoteEn = if (scene == VisionSceneClass.DOCUMENT_OR_SCREENSHOT) {
                "High-contrast document/text layout detected locally ($whitePct% bright surface). Attach ML Kit / Tesseract offline model in build for full character OCR."
            } else {
                "Processed 100% locally: ${scene.labelEn}, ${origW}x${origH}px, luminance ${(avgLum * 100) / 255}%."
            },
            ocrNoteBn = if (scene == VisionSceneClass.DOCUMENT_OR_SCREENSHOT) {
                "উচ্চ-কনট্রাস্ট ডকুমেন্ট বা স্ক্রিনশট শনাক্ত হয়েছে ($whitePct% উজ্জ্বল পৃষ্ঠ)। অফলাইন OCR লাইব্রেরি সংযুক্তির জন্য প্রস্তুত।"
            } else {
                "১০০% লোকাল বিশ্লেষণ সম্পন্ন: ${scene.labelBn}, মাপ ${origW}x${origH}px।"
            }
        )
    }
}
