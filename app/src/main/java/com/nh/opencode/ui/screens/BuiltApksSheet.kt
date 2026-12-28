package com.nh.opencode.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nh.opencode.util.ApkXRayInspector
import com.nh.opencode.util.ApkXRayReport
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.BuiltApkItem
import com.nh.opencode.ui.theme.LocalClaudePalette
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuiltApksBottomSheet(
    apks: List<BuiltApkItem>,
    onDismiss: () -> Unit,
    onInstallApk: (File) -> Unit,
    onShareApk: (File) -> Unit,
    onDeleteApk: (BuiltApkItem) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    var xrayReport by remember { mutableStateOf<ApkXRayReport?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgElevated,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Android, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "My Built APKs (${apks.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
            }
            Text(
                text = "Saved in /sdcard/NHOpenCode/Builds — Re-Install or Share anytime",
                fontSize = 12.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )

            if (apks.isEmpty()) {
                Text(
                    text = "No built APKs saved yet. Run Autopilot or Linux Build to save APKs here automatically!",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                ) {
                    items(apks, key = { it.path }) { item ->
                        val file = File(item.path)
                        val mb = String.format(Locale.US, "%.1f MB", item.sizeBytes / (1024f * 1024f))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.bgSurface,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = item.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$mb • ${fmt.format(Date(item.lastModified))}",
                                    fontSize = 11.5.sp,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.accentTerracotta,
                                        modifier = Modifier.clickable { onInstallApk(file) },
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Install", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.bgElevated,
                                        border = BorderStroke(1.dp, palette.borderSubtle),
                                        modifier = Modifier.clickable { onShareApk(file) },
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.bgElevated,
                                        border = BorderStroke(1.dp, palette.borderSubtle),
                                        modifier = Modifier.clickable {
                                            ApkXRayInspector.inspect(file).onSuccess { xrayReport = it }
                                        },
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Analytics, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("X-Ray", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.bgElevated,
                                        border = BorderStroke(1.dp, palette.borderSubtle),
                                        modifier = Modifier.clickable { onDeleteApk(item) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = palette.diffRemovedText,
                                            modifier = Modifier.padding(6.dp).size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    xrayReport?.let { rep ->
        AlertDialog(
            onDismissRequest = { xrayReport = null },
            containerColor = palette.bgElevated,
            title = { Text("APK X-Ray · ${rep.fileName}", color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Total Size: ${ApkXRayInspector.formatSize(rep.totalBytes)} (${rep.entryCount} entries)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    Text("DEX (Code): ${ApkXRayInspector.formatSize(rep.dexBytes)}", fontSize = 12.sp, color = palette.textSecondary)
                    Text("Native Libs (.so): ${ApkXRayInspector.formatSize(rep.nativeLibBytes)} ${if (rep.abis.isNotEmpty()) "(${rep.abis.joinToString(", ")})" else ""}", fontSize = 12.sp, color = palette.textSecondary)
                    Text("Resources & Manifest: ${ApkXRayInspector.formatSize(rep.resourcesBytes)}", fontSize = 12.sp, color = palette.textSecondary)
                    Text("Assets: ${ApkXRayInspector.formatSize(rep.assetsBytes)}", fontSize = 12.sp, color = palette.textSecondary)
                    Text("Signed Cert (META-INF): ${if (rep.hasSigningBlock) "Verified" else "Unsigned / V2+"}", fontSize = 12.sp, color = palette.statusGreen, fontWeight = FontWeight.Medium)
                    if (rep.topLargestEntries.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Top Largest Entries:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        rep.topLargestEntries.forEach { (name, sz) ->
                            Text("• ${name.substringAfterLast('/')} (${ApkXRayInspector.formatSize(sz)})", fontSize = 11.5.sp, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { xrayReport = null }) {
                    Text("Close", color = palette.accentTerracotta, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}
