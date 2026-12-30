package com.bharatos.launcher.ui.apps

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.ui.components.liquidGlass
import android.content.Intent
import android.util.Size
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

private data class CameraHardwareCaps(
    val hasPortrait: Boolean = false,
    val hasNight: Boolean = false,
    val hasHdr: Boolean = false,
    val aeMin: Int = 0,
    val aeMax: Int = 0,
    val resolutions: List<Size> = emptyList()
)

/**
 * BharatOS Native Camera App (Real Android Camera2 API):
 * - Live viewfinder (Front & Back camera switching)
 * - Real JPEG capture saved straight to DCIM/BharatOS in MediaStore
 * - Real Hardware HDR/Portrait/Night scene probing, EV exposure control & Camera2 resolution selector
 * - Flash toggle (Off / Auto / On), Zoom (1x / 2x / 4x), 3x3 Grid, Video launcher & Gallery shortcut
 */
@Composable
fun BharatCameraApp(
    config: LauncherConfig,
    onOpenGallery: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"

    BackHandler(enabled = true) { onDismiss() }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }
    val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK) {
            Toast.makeText(context, if (bn) "✓ ভিডিও গ্যালারিতে সেভ হয়েছে" else "✓ Video saved to Gallery", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(Unit) {
        if (!hasCameraPerm) permLauncher.launch(Manifest.permission.CAMERA)
    }

    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(0) } // 0=OFF, 1=AUTO, 2=ON
    var zoomLevel by remember { mutableFloatStateOf(1f) } // 1f, 2f, 4f
    var showGrid by remember { mutableStateOf(false) }
    var hdrEnabled by remember { mutableStateOf(false) }
    var evCompensation by remember { mutableIntStateOf(0) }
    var selectedResIdx by remember(useFrontCamera) { mutableIntStateOf(0) }
    var selectedMode by remember { mutableIntStateOf(0) } // 0=PHOTO, 1=PORTRAIT, 2=NIGHT, 3=PRO, 4=VIDEO
    var shutterFlash by remember { mutableStateOf(false) }
    var lastThumb by remember { mutableStateOf<ImageBitmap?>(null) }
    var captureTrigger by remember { mutableIntStateOf(0) }

    val camCaps = remember(useFrontCamera) {
        runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val facing = if (useFrontCamera) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            val id = cm?.cameraIdList?.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == facing }
            val chars = id?.let { cm.getCameraCharacteristics(it) }
            val scenes = chars?.get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)?.toSet().orEmpty()
            val aeRange = chars?.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
            val sizes = chars?.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                ?.getOutputSizes(ImageFormat.JPEG)
                ?.sortedByDescending { it.width * it.height }
                ?.take(4)
                .orEmpty()
            CameraHardwareCaps(
                hasPortrait = CaptureRequest.CONTROL_SCENE_MODE_PORTRAIT in scenes,
                hasNight = CaptureRequest.CONTROL_SCENE_MODE_NIGHT in scenes,
                hasHdr = CaptureRequest.CONTROL_SCENE_MODE_HDR in scenes,
                aeMin = aeRange?.lower ?: 0,
                aeMax = aeRange?.upper ?: 0,
                resolutions = sizes
            )
        }.getOrDefault(CameraHardwareCaps())
    }
    val chosenSize = camCaps.resolutions.getOrNull(selectedResIdx)

    val controller = remember { BharatCamera2Controller(context) }

    DisposableEffect(Unit) {
        onDispose { controller.close() }
    }

    LaunchedEffect(useFrontCamera, flashMode, zoomLevel, evCompensation, hdrEnabled, selectedResIdx, hasCameraPerm) {
        if (hasCameraPerm) {
            controller.updateParams(
                front = useFrontCamera,
                flash = flashMode,
                zoom = zoomLevel,
                evBias = evCompensation,
                hdr = hdrEnabled && camCaps.hasHdr,
                targetWidth = chosenSize?.width ?: 1280,
                targetHeight = chosenSize?.height ?: 960
            )
        }
    }

    LaunchedEffect(captureTrigger) {
        if (captureTrigger > 0 && hasCameraPerm) {
            shutterFlash = true
            if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 24L)
            controller.capturePhoto(
                onCaptured = { bytes ->
                    try {
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bmp != null) lastThumb = bmp.asImageBitmap()
                    } catch (_: Throwable) {}
                    Toast.makeText(
                        context,
                        if (bn) "✓ BharatOS গ্যালারিতে ছবি সেভ হয়েছে" else "✓ Saved to BharatOS Photos",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onError = { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            )
            delay(130L)
            shutterFlash = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!hasCameraPerm) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(28.dp)
                    .liquidGlass(config, RoundedCornerShape(28.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, null, tint = Color(0xFFFF9933), modifier = Modifier.size(48.dp))
                Text(
                    text = if (bn) "BharatOS ক্যামেরা" else "BharatOS Camera",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (bn) "BharatOS-এর নিজস্ব ক্যামেরা চালাতে ক্যামেরা পারমিশন দিন।" else "Grant Camera permission to use BharatOS Native Camera.",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp
                )
                Button(
                    onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(if (bn) "অনুমতি দিন" else "Allow Camera", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // Live Camera2 Viewfinder
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                controller.attachSurface(st, width, height, useFrontCamera, flashMode, zoomLevel)
                            }
                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}
                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                controller.close()
                                return true
                            }
                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Optional 3x3 Rule-of-Thirds Grid Overlay
            if (showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val col = Color.White.copy(alpha = 0.35f)
                    drawLine(col, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                    drawLine(col, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
                    drawLine(col, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
                    drawLine(col, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.5f)
                }
            }

            // Crisp White Shutter Flash Feedback
            AnimatedVisibility(visible = shutterFlash, enter = fadeIn(), exit = fadeOut()) {
                Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.72f)))
            }
        }

        // Top Liquid Glass Camera Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .liquidGlass(config, RoundedCornerShape(50.dp), opacityBoost = 0.08f)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { flashMode = (flashMode + 1) % 3 }) {
                    Icon(
                        when (flashMode) {
                            1 -> Icons.Rounded.FlashAuto
                            2 -> Icons.Rounded.FlashOn
                            else -> Icons.Rounded.FlashOff
                        },
                        contentDescription = "Flash",
                        tint = if (flashMode == 2) Color(0xFFFFD60A) else Color.White
                    )
                }
                IconButton(onClick = { showGrid = !showGrid }) {
                    Icon(
                        Icons.Rounded.GridOn,
                        contentDescription = "Grid",
                        tint = if (showGrid) Color(0xFFFF9933) else Color.White
                    )
                }
                TextButton(onClick = {
                    if (camCaps.hasHdr) {
                        hdrEnabled = !hdrEnabled
                    } else {
                        Toast.makeText(
                            context,
                            if (bn) "হার্ডওয়্যার HDR সিন মোড অনুপলব্ধ (Unavailable)" else "Hardware HDR scene mode unavailable",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) {
                    Text(
                        "HDR",
                        color = if (hdrEnabled && camCaps.hasHdr) Color(0xFFFFD60A) else Color.White.copy(alpha = if (camCaps.hasHdr) 0.72f else 0.35f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = chosenSize?.let { "${it.width}×${it.height}" } ?: "BharatCAM",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(end = 10.dp)
            )
        }

        // Bottom Liquid Glass Camera Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // PRO Manual EV Compensation & Camera2 JPEG Resolution Controls
            if (selectedMode == 3) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(config, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (camCaps.aeMax > camCaps.aeMin) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("EV Exposure (${camCaps.aeMin}..+${camCaps.aeMax})", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text(if (evCompensation >= 0) "+$evCompensation" else "$evCompensation", color = Color(0xFFFF9933), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = evCompensation.toFloat(),
                            onValueChange = { evCompensation = it.toInt().coerceIn(camCaps.aeMin, camCaps.aeMax) },
                            valueRange = camCaps.aeMin.toFloat()..camCaps.aeMax.toFloat()
                        )
                    } else {
                        Text("Camera2 Exposure Control: Unavailable on this sensor", color = Color(0xFFFCA5A5), fontSize = 10.sp)
                    }
                    if (camCaps.resolutions.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            camCaps.resolutions.forEachIndexed { rIdx, sz ->
                                val active = rIdx == selectedResIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) Color(0xFF34D399) else Color.White.copy(alpha = 0.1f))
                                        .clickable { selectedResIdx = rIdx }
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${sz.width}×${sz.height}", color = if (active) Color.Black else Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Zoom Pill (1x / 2x / 4x)
            Row(
                modifier = Modifier
                    .liquidGlass(config, RoundedCornerShape(50.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(1f to "1×", 2f to "2×", 4f to "4×").forEach { (z, lbl) ->
                    val active = zoomLevel == z
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) Color(0xFFFF9933) else Color.Transparent)
                            .clickable { zoomLevel = z }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Camera Mode Strip + Real Hardware Capability Badge
            val modes = if (bn) listOf("ফটো", "পোর্ট্রেট", "নাইট", "প্রো", "ভিডিও") else listOf("PHOTO", "PORTRAIT", "NIGHT", "PRO", "VIDEO")
            if (selectedMode == 1 && !camCaps.hasPortrait) {
                Text(if (bn) "হার্ডওয়্যার Portrait সিন মোড অনুপলব্ধ — স্ট্যান্ডার্ড ক্যাপচার ব্যবহৃত হবে" else "Hardware Portrait scene unavailable — using standard Photo pipeline", color = Color(0xFFFCA5A5), fontSize = 10.sp)
            } else if (selectedMode == 2 && !camCaps.hasNight) {
                Text(if (bn) "হার্ডওয়্যার Night সিন মোড অনুপলব্ধ — স্ট্যান্ডার্ড ক্যাপচার ব্যবহৃত হবে" else "Hardware Night scene unavailable — using standard Photo pipeline", color = Color(0xFFFCA5A5), fontSize = 10.sp)
            } else if (selectedMode == 4) {
                Text(if (bn) "ভিডিও রেকর্ড শুরু করতে নিচের লাল শাটার চাপুন" else "Tap red shutter below to launch hardware Video capture", color = Color(0xFF34D399), fontSize = 10.sp)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                modes.forEachIndexed { idx, label ->
                    val active = selectedMode == idx
                    Text(
                        text = label,
                        color = if (active) Color(0xFFFF9933) else Color.White.copy(alpha = 0.62f),
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        modifier = Modifier.clickable { selectedMode = idx }
                    )
                }
            }

            // Shutter Row: Gallery Thumbnail | Shutter | Flip Camera
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(34.dp), opacityBoost = 0.12f)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gallery Preview Button
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clickable { onOpenGallery() },
                    contentAlignment = Alignment.Center
                ) {
                    val thumb = lastThumb
                    if (thumb != null) {
                        Image(bitmap = thumb, contentDescription = "Photos", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Photos", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }

                // Flagship Double-Ring Shutter Button
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(
                            when (selectedMode) {
                                4 -> Color(0xFFEF4444)
                                2 -> Color(0xFFFFD60A)
                                else -> Color.White
                            }
                        )
                        .clickable {
                            if (selectedMode == 4) {
                                runCatching {
                                    videoLauncher.launch(Intent(MediaStore.ACTION_VIDEO_CAPTURE))
                                }.onFailure {
                                    Toast.makeText(context, "System video recorder unavailable", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                captureTrigger++
                            }
                        }
                )

                // Flip Front / Rear Camera Button
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable {
                            if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 16L)
                            useFrontCamera = !useFrontCamera
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

private class BharatCamera2Controller(private val context: Context) {
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var surfaceTexture: SurfaceTexture? = null
    private var previewWidth = 1280
    private var previewHeight = 720
    private var activeCameraId: String? = null
    private var sensorRect: Rect? = null
    private var maxZoom = 4f
    private var currentFront = false
    private var currentFlash = 0
    private var currentZoom = 1f
    private var currentEv = 0
    private var currentHdr = false
    private var desiredWidth = 1280
    private var desiredHeight = 960
    private var pendingCaptureCallback: ((ByteArray) -> Unit)? = null
    private var pendingErrorCallback: ((String) -> Unit)? = null

    private fun ensureThread() {
        if (bgThread == null) {
            bgThread = HandlerThread("BharatCamBg").also { it.start() }
            bgHandler = Handler(bgThread!!.looper)
        }
    }

    fun attachSurface(st: SurfaceTexture, w: Int, h: Int, front: Boolean, flash: Int, zoom: Float) {
        surfaceTexture = st
        previewWidth = w.coerceAtLeast(640)
        previewHeight = h.coerceAtLeast(480)
        currentFront = front
        currentFlash = flash
        currentZoom = zoom
        openCamera()
    }

    fun updateParams(
        front: Boolean,
        flash: Int,
        zoom: Float,
        evBias: Int = 0,
        hdr: Boolean = false,
        targetWidth: Int = 1280,
        targetHeight: Int = 960
    ) {
        val reopenNeeded = front != currentFront || targetWidth != desiredWidth || targetHeight != desiredHeight
        currentFront = front
        currentFlash = flash
        currentZoom = zoom
        currentEv = evBias
        currentHdr = hdr
        desiredWidth = targetWidth
        desiredHeight = targetHeight
        if (reopenNeeded && surfaceTexture != null) {
            reopenCamera()
        } else {
            applyRepeatingPreview()
        }
    }

    private fun reopenCamera() {
        closeCameraOnly()
        openCamera()
    }

    @SuppressLint("MissingPermission")
    private fun openCamera() {
        val st = surfaceTexture ?: return
        ensureThread()
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            val desiredFacing = if (currentFront) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == desiredFacing
            } ?: cm.cameraIdList.firstOrNull() ?: return

            activeCameraId = camId
            val chars = cm.getCameraCharacteristics(camId)
            sensorRect = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
            maxZoom = (chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 4f).coerceAtLeast(1f)

            val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val jpegSizes = map?.getOutputSizes(ImageFormat.JPEG)
            val matchedJpeg = jpegSizes?.firstOrNull { it.width == desiredWidth && it.height == desiredHeight }
                ?: jpegSizes?.filter { it.width <= 2560 && it.height <= 1920 }?.maxByOrNull { it.width * it.height }
                ?: jpegSizes?.minByOrNull { it.width * it.height }

            val jw = matchedJpeg?.width ?: 1280
            val jh = matchedJpeg?.height ?: 960
            imageReader?.close()
            imageReader = ImageReader.newInstance(jw, jh, ImageFormat.JPEG, 2).apply {
                setOnImageAvailableListener({ reader ->
                    val image = try { reader.acquireLatestImage() } catch (_: Throwable) { null } ?: return@setOnImageAvailableListener
                    try {
                        val buffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        saveJpegToMediaStore(bytes)
                        val cb = pendingCaptureCallback
                        pendingCaptureCallback = null
                        Handler(context.mainLooper).post { cb?.invoke(bytes) }
                    } catch (t: Throwable) {
                        val err = pendingErrorCallback
                        pendingErrorCallback = null
                        Handler(context.mainLooper).post { err?.invoke(t.message ?: "Save error") }
                    } finally {
                        image.close()
                    }
                }, bgHandler)
            }

            st.setDefaultBufferSize(1280, 960)
            cm.openCamera(camId, object : CameraDevice.StateCallback() {
                override fun onOpened(device: CameraDevice) {
                    cameraDevice = device
                    startPreviewSession(device, st)
                }
                override fun onDisconnected(device: CameraDevice) {
                    device.close()
                    cameraDevice = null
                }
                override fun onError(device: CameraDevice, error: Int) {
                    device.close()
                    cameraDevice = null
                }
            }, bgHandler)
        } catch (_: Throwable) {}
    }

    @Suppress("DEPRECATION")
    private fun startPreviewSession(device: CameraDevice, st: SurfaceTexture) {
        try {
            val previewSurface = Surface(st)
            val readerSurface = imageReader?.surface ?: return
            device.createCaptureSession(
                listOf(previewSurface, readerSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        applyRepeatingPreview()
                    }
                    override fun onConfigureFailed(session: CameraCaptureSession) {}
                },
                bgHandler
            )
        } catch (_: Throwable) {}
    }

    private fun applyZoomAndFlash(builder: CaptureRequest.Builder) {
        val z = currentZoom.coerceIn(1f, maxZoom)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                builder.set(CaptureRequest.CONTROL_ZOOM_RATIO, z)
            } catch (_: Throwable) {}
        } else {
            val rect = sensorRect
            if (rect != null && z > 1f) {
                val cw = (rect.width() / z).toInt()
                val ch = (rect.height() / z).toInt()
                val left = (rect.width() - cw) / 2
                val top = (rect.height() - ch) / 2
                builder.set(CaptureRequest.SCALER_CROP_REGION, Rect(left, top, left + cw, top + ch))
            }
        }
        try {
            builder.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, currentEv)
            if (currentHdr) {
                builder.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_USE_SCENE_MODE)
                builder.set(CaptureRequest.CONTROL_SCENE_MODE, CaptureRequest.CONTROL_SCENE_MODE_HDR)
            }
        } catch (_: Throwable) {}
        when (currentFlash) {
            1 -> builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH)
            2 -> {
                builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH)
            }
            else -> {
                builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
            }
        }
    }

    private fun applyRepeatingPreview() {
        val device = cameraDevice ?: return
        val session = captureSession ?: return
        val st = surfaceTexture ?: return
        try {
            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
            builder.addTarget(Surface(st))
            builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
            applyZoomAndFlash(builder)
            session.setRepeatingRequest(builder.build(), null, bgHandler)
        } catch (_: Throwable) {}
    }

    fun capturePhoto(onCaptured: (ByteArray) -> Unit, onError: (String) -> Unit) {
        val device = cameraDevice
        val session = captureSession
        val readerSurface = imageReader?.surface
        if (device == null || session == null || readerSurface == null) {
            onError("Camera not ready")
            return
        }
        pendingCaptureCallback = onCaptured
        pendingErrorCallback = onError
        try {
            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE)
            builder.addTarget(readerSurface)
            builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
            builder.set(CaptureRequest.JPEG_ORIENTATION, if (currentFront) 270 else 90)
            applyZoomAndFlash(builder)
            session.capture(builder.build(), null, bgHandler)
        } catch (t: Throwable) {
            onError(t.message ?: "Capture failed")
        }
    }

    private fun saveJpegToMediaStore(bytes: ByteArray) {
        val name = "BharatOS_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/BharatOS")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
        }
    }

    private fun closeCameraOnly() {
        try { captureSession?.close() } catch (_: Throwable) {}
        captureSession = null
        try { cameraDevice?.close() } catch (_: Throwable) {}
        cameraDevice = null
        try { imageReader?.close() } catch (_: Throwable) {}
        imageReader = null
    }

    fun close() {
        closeCameraOnly()
        try {
            bgThread?.quitSafely()
            bgThread = null
            bgHandler = null
        } catch (_: Throwable) {}
    }
}
