package com.nh.opencode.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.nh.opencode.core.AppUpdateConfig
import com.nh.opencode.ui.theme.LocalClaudePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun InAppUpdateDialog(
    config: AppUpdateConfig,
    onDismiss: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isDownloading by remember { mutableStateOf(false) }
    var progressPct by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("") }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun triggerInstall(apk: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Dialog(
        onDismissRequest = { if (!config.forceUpdate && !isDownloading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !config.forceUpdate && !isDownloading,
            dismissOnClickOutside = !config.forceUpdate && !isDownloading,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgElevated,
            border = BorderStroke(1.dp, palette.accentTerracotta.copy(alpha = 0.5f)),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = palette.accentTerracotta,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "New Update Available",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accentSoft,
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Text(
                        text = "v${config.latestVersionName.ifBlank { config.latestVersionCode.toString() }} • Ready to Install",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentTerracotta,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }

                if (config.releaseNotes.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = config.releaseNotes,
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorText.orEmpty(),
                        fontSize = 12.sp,
                        color = palette.diffRemovedText,
                        textAlign = TextAlign.Center,
                    )
                }

                if (isDownloading) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { (progressPct / 100f).coerceIn(0f, 1f) },
                        color = palette.accentTerracotta,
                        trackColor = palette.bgSurface,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = statusText.ifBlank { "Downloading... $progressPct%" },
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!config.forceUpdate && !isDownloading) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(46.dp),
                        ) {
                            Text("Later", color = palette.textSecondary, fontWeight = FontWeight.Medium)
                        }
                    }

                    Button(
                        onClick = {
                            val existing = downloadedApk
                            if (existing != null && existing.exists()) {
                                triggerInstall(existing)
                                return@Button
                            }
                            if (isDownloading) return@Button
                            isDownloading = true
                            errorText = null
                            progressPct = 1
                            statusText = "Connecting to update server..."
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val http = OkHttpClient.Builder()
                                            .connectTimeout(20, TimeUnit.SECONDS)
                                            .readTimeout(120, TimeUnit.SECONDS)
                                            .followRedirects(true)
                                            .build()
                                        val req = Request.Builder().url(config.apkDownloadUrl).get().build()
                                        val outFile = File(context.cacheDir, "nh_code_ai_update_${config.latestVersionCode}.apk")
                                        http.newCall(req).execute().use { resp ->
                                            if (!resp.isSuccessful) throw IllegalStateException("Download failed (HTTP ${resp.code})")
                                            val body = resp.body ?: throw IllegalStateException("Empty APK response")
                                            val total = body.contentLength()
                                            var got = 0L
                                            val buf = ByteArray(65_536)
                                            body.byteStream().use { inp ->
                                                outFile.outputStream().use { out ->
                                                    var n = inp.read(buf)
                                                    while (n != -1) {
                                                        out.write(buf, 0, n)
                                                        got += n
                                                        val mb = String.format(Locale.US, "%.1f MB", got / (1024f * 1024f))
                                                        if (total > 0L) {
                                                            val pct = ((got * 100L) / total).toInt().coerceIn(1, 100)
                                                            val totalMb = String.format(Locale.US, "%.1f MB", total / (1024f * 1024f))
                                                            progressPct = pct
                                                            statusText = "Downloading $pct% ($mb / $totalMb)"
                                                        } else {
                                                            statusText = "Downloading ($mb)..."
                                                        }
                                                        n = inp.read(buf)
                                                    }
                                                }
                                            }
                                        }
                                        outFile
                                    }
                                }
                                isDownloading = false
                                res.onSuccess { apk ->
                                    downloadedApk = apk
                                    progressPct = 100
                                    statusText = "Download complete! Opening installer..."
                                    triggerInstall(apk)
                                }.onFailure { err ->
                                    errorText = err.message ?: "Update download failed."
                                }
                            }
                        },
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                        modifier = Modifier.weight(1.4f).height(46.dp),
                    ) {
                        Text(
                            text = when {
                                isDownloading -> "Downloading..."
                                downloadedApk != null -> "Install Now"
                                else -> "Download & Install"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
