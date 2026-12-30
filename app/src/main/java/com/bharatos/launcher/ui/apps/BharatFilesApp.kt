package com.bharatos.launcher.ui.apps

import android.content.Context
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSoundEngine
import com.bharatos.launcher.ui.components.liquidGlass
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private fun vaultDir(context: Context): File = File(context.filesDir, "bharat_private_vault").apply { mkdirs() }
private fun zipOutputDir(context: Context): File = File(context.filesDir, "bharat_archives").apply { mkdirs() }

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

private fun zipSingleFile(source: File, outZip: File): Boolean {
    return try {
        ZipOutputStream(FileOutputStream(outZip)).use { zos ->
            FileInputStream(source).use { fis ->
                zos.putNextEntry(ZipEntry(source.name))
                fis.copyTo(zos)
                zos.closeEntry()
            }
        }
        true
    } catch (_: Throwable) {
        false
    }
}

private fun unzipArchive(zipFile: File, destDir: File): Int {
    var count = 0
    return try {
        destDir.mkdirs()
        ZipInputStream(FileInputStream(zipFile)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val safeName = File(entry.name).name
                if (safeName.isNotBlank() && !entry.isDirectory) {
                    val outFile = File(destDir, safeName)
                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                    count++
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        count
    } catch (_: Throwable) {
        0
    }
}

/**
 * Built-In Bharat Files Manager:
 * - Fast File Browser (Downloads / Documents / Internal Storage)
 * - PIN-Protected Private Photo & File Vault
 * - Real Zip & Unzip Archive Utility (java.util.zip)
 * - 1-Tap Junk Cache Cleaner
 */
@Composable
fun BharatFilesApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var tab by remember { mutableIntStateOf(0) } // 0=Files, 1=Private Vault, 2=Zip/Unzip
    var currentDir by remember {
        mutableStateOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                .takeIf { it.exists() && it.canRead() }
                ?: context.filesDir
        )
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    var vaultUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }

    val dirFiles = remember(currentDir, refreshTick) {
        (currentDir.listFiles()?.toList() ?: emptyList()).sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
    }
    val vaultFiles = remember(refreshTick) {
        (vaultDir(context).listFiles()?.toList() ?: emptyList()).sortedByDescending { it.lastModified() }
    }
    val archiveFiles = remember(refreshTick) {
        (zipOutputDir(context).listFiles()?.toList() ?: emptyList()).sortedByDescending { it.lastModified() }
    }

    val importToVaultLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val name = "Vault_${System.currentTimeMillis()}.bin"
                val dest = File(vaultDir(context), name)
                context.contentResolver.openInputStream(uri)?.use { ins ->
                    FileOutputStream(dest).use { out -> ins.copyTo(out) }
                }
                refreshTick++
                BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                Toast.makeText(context, if (bn) "🔒 প্রাইভেট ভল্টে নিরাপদে লক হয়েছে!" else "🔒 Safely locked in Private Vault!", Toast.LENGTH_SHORT).show()
            } catch (e: Throwable) {
                Toast.makeText(context, "Vault import error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val zipPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val tmp = File(context.cacheDir, "file_${System.currentTimeMillis()}.dat")
                context.contentResolver.openInputStream(uri)?.use { ins -> FileOutputStream(tmp).use { ins.copyTo(it) } }
                val outZip = File(zipOutputDir(context), "BharatArchive_${System.currentTimeMillis() % 10000}.zip")
                if (zipSingleFile(tmp, outZip)) {
                    tmp.delete()
                    refreshTick++
                    Toast.makeText(context, if (bn) "✓ ZIP তৈরি হয়েছে: ${outZip.name}" else "✓ Created ZIP: ${outZip.name}", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Throwable) {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5080B12))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Junk Cleaner
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = onDismiss, modifier = Modifier.liquidGlass(config, CircleShape)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
                }
                Column {
                    Text(if (bn) "ভারত ফাইলস ও ভল্ট" else "Bharat Files & Vault", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(if (bn) "ফাইল ম্যানেজার • প্রাইভেট ভল্ট • Zip/Unzip" else "Fast Explorer • Private Vault • Zip/Unzip", color = Color(0xFF38BDF8), fontSize = 10.sp)
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF138808))
                    .clickable {
                        var freed = 0L
                        context.cacheDir.listFiles()?.forEach { f ->
                            if (f.isFile) {
                                freed += f.length()
                                f.delete()
                            }
                        }
                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                        Toast.makeText(context, if (bn) "✨ জাঙ্ক ক্যাশ ক্লিন: ${formatFileSize(freed)} ফ্রি!" else "✨ Junk Cache Cleaned: ${formatFileSize(freed)} freed!", Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(if (bn) "🧹 ক্লিন" else "🧹 Clean", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        // 3 Tabs
        Row(
            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(if (bn) "ফাইলস" else "Files", if (bn) "🔒 ভল্ট" else "🔒 Vault", "📦 Zip/Unzip").forEachIndexed { idx, lbl ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (tab == idx) Color(0xFF38BDF8) else Color.Transparent)
                        .clickable { tab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(lbl, color = if (tab == idx) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        when (tab) {
            0 -> {
                // Quick folder switcher
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Downloads" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "Pictures" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "BharatOS" to context.filesDir
                    ).forEach { (lbl, dir) ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (currentDir == dir) Color(0xFFFF9933) else Color.White.copy(alpha = 0.12f))
                                .clickable { currentDir = dir; refreshTick++ }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(lbl, color = if (currentDir == dir) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(currentDir.absolutePath, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(dirFiles, key = { it.absolutePath }) { f ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(config, RoundedCornerShape(18.dp))
                                .clickable {
                                    if (f.isDirectory) {
                                        currentDir = f
                                        refreshTick++
                                    } else if (f.name.endsWith(".zip", ignoreCase = true)) {
                                        val outDir = File(zipOutputDir(context), f.nameWithoutExtension)
                                        val n = unzipArchive(f, outDir)
                                        refreshTick++
                                        Toast.makeText(context, "Unzipped $n files to ${outDir.name}", Toast.LENGTH_SHORT).show()
                                    } else {
                                        val outZip = File(zipOutputDir(context), "${f.nameWithoutExtension}.zip")
                                        if (zipSingleFile(f, outZip)) {
                                            refreshTick++
                                            Toast.makeText(context, if (bn) "✓ জিপ করা হয়েছে: ${outZip.name}" else "✓ Zipped to ${outZip.name}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                if (f.isDirectory) Icons.Rounded.Folder else if (f.name.endsWith(".zip")) Icons.Rounded.FolderZip else Icons.Rounded.InsertDriveFile,
                                null,
                                tint = if (f.isDirectory) Color(0xFFFFB266) else Color(0xFF38BDF8),
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(f.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (f.isDirectory) "Folder" else formatFileSize(f.length()), color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                            }
                            if (!f.isDirectory) {
                                Text(if (f.name.endsWith(".zip")) "Unzip" else "Zip", color = Color(0xFF34D399), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            1 -> {
                if (!vaultUnlocked) {
                    Column(
                        modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(26.dp)).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = Color(0xFFFF9933), modifier = Modifier.size(40.dp))
                        Text(if (bn) "প্রাইভেট ফটো ও ফাইল ভল্ট" else "Private Photo & File Vault", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(if (bn) "আপনার BharatOS PIN দিন (ডিফল্ট: ${config.appLockPin})" else "Enter BharatOS PIN (Default: ${config.appLockPin})", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 6) pinInput = it },
                            singleLine = true,
                            label = { Text("PIN") },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = {
                                if (pinInput == config.appLockPin) {
                                    vaultUnlocked = true
                                    BharatSoundEngine.playUnlockChime(config.uiSoundEffectsEnabled)
                                } else {
                                    Toast.makeText(context, if (bn) "ভুল PIN!" else "Wrong PIN!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                            shape = CircleShape
                        ) {
                            Text(if (bn) "ভল্ট আনলক করুন" else "Unlock Vault", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Button(
                        onClick = { importToVaultLauncher.launch(arrayOf("*/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (bn) "+ ছবি বা ফাইল ভল্টে লুকান" else "+ Hide Photo or File in Vault", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(vaultFiles, key = { it.absolutePath }) { vf ->
                            Row(
                                modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.EnhancedEncryption, null, tint = Color(0xFF34D399), modifier = Modifier.size(22.dp))
                                    Column {
                                        Text(vf.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(formatFileSize(vf.length()), color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                                    }
                                }
                                IconButton(onClick = { vf.delete(); refreshTick++ }) {
                                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Button(
                    onClick = { zipPickerLauncher.launch(arrayOf("*/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FolderZip, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (bn) "+ যেকোনো ফাইল ZIP করুন" else "+ Pick File to Compress (ZIP)", color = Color.Black, fontWeight = FontWeight.Bold)
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(archiveFiles, key = { it.absolutePath }) { zf ->
                        Row(
                            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(if (zf.isDirectory) Icons.Rounded.FolderOpen else Icons.Rounded.FolderZip, null, tint = Color(0xFFFFB266), modifier = Modifier.size(22.dp))
                                Column {
                                    Text(zf.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (zf.isDirectory) "${zf.listFiles()?.size ?: 0} items" else formatFileSize(zf.length()), color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (zf.name.endsWith(".zip", ignoreCase = true)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFF138808))
                                            .clickable {
                                                val count = unzipArchive(zf, File(zipOutputDir(context), zf.nameWithoutExtension))
                                                refreshTick++
                                                Toast.makeText(context, if (bn) "✓ $count ফাইল আনজিপ হয়েছে!" else "✓ Extracted $count files!", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text("Unzip", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                IconButton(onClick = { zf.deleteRecursively(); refreshTick++ }, modifier = Modifier.size(28.dp)) {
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
