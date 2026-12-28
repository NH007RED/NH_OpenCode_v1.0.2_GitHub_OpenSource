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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.ui.theme.LocalClaudePalette
import com.nh.opencode.util.PreFlightReport

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProToolsBottomSheet(
    activeRepoName: String,
    activeThemeLabel: String,
    activeBackendLabel: String = "",
    activeSkillCount: Int,
    onDismiss: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenBackendStudio: () -> Unit = {},
    onOpenScreenFlowMap: () -> Unit = {},
    onOpenUiDoctor: () -> Unit = {},
    onOpenPromptSkills: () -> Unit,
    onOpenSketchpad: () -> Unit,
    onRunPreFlightCheck: () -> PreFlightReport,
    onInjectPluginPrompt: (String) -> Unit,
    onCopyReleasePost: (String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    var preFlightResult by remember { mutableStateOf<PreFlightReport?>(null) }
    var showRebrandDialog by remember { mutableStateOf(false) }
    var newAppName by remember { mutableStateOf("") }
    var newPackageId by remember { mutableStateOf("com.nh.") }
    var newPrimaryHex by remember { mutableStateOf("#D97757") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgElevated,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pro Studio & Plug-Ins", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            }
            Text(
                text = "Next-level tools for faster, zero-error Android app development",
                fontSize = 12.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
            )

            // Row 1: Core Creative & Rule Tools
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ProToolGridCard(
                    icon = Icons.Outlined.Palette,
                    title = "Theme Studio",
                    subtitle = activeThemeLabel.ifBlank { "25 Live UI Themes" },
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenThemeStudio()
                    },
                )
                ProToolGridCard(
                    icon = Icons.Outlined.Rule,
                    title = "Prompt Skills",
                    subtitle = "$activeSkillCount active rules",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenPromptSkills()
                    },
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ProToolGridCard(
                    icon = Icons.Outlined.Brush,
                    title = "UI Sketchpad",
                    subtitle = "Draw → Compose",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenSketchpad()
                    },
                )
                ProToolGridCard(
                    icon = Icons.Outlined.Security,
                    title = "Pre-Flight Check",
                    subtitle = "1s Code & Secrets",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        preFlightResult = onRunPreFlightCheck()
                    },
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ProToolGridCard(
                    icon = Icons.Outlined.Dns,
                    title = "Backend & Admin",
                    subtitle = activeBackendLabel.ifBlank { "User + Admin Server" },
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenBackendStudio()
                    },
                )
                ProToolGridCard(
                    icon = Icons.Outlined.AccountTree,
                    title = "Screen Flow Map",
                    subtitle = "Visual App Graph",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenScreenFlowMap()
                    },
                )
            }

            Spacer(Modifier.height(10.dp))

            ProToolGridCard(
                icon = Icons.Outlined.AddPhotoAlternate,
                title = "Visual UI Doctor (Screenshot Fix)",
                subtitle = "Upload built app screenshot + circle bugs -> AI fixes UI",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onDismiss()
                    onOpenUiDoctor()
                },
            )

            // Inline Pre-Flight Result Card when triggered
            preFlightResult?.let { report ->
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (report.isClean) palette.statusGreen.copy(alpha = 0.12f) else palette.accentSoft,
                    border = BorderStroke(
                        0.9.dp,
                        if (report.isClean) palette.statusGreen.copy(alpha = 0.5f) else palette.accentTerracotta,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (report.isClean) {
                                "Pre-Flight Passed (${report.filesChecked} files checked · 0 issues, 0 secret leaks)"
                            } else {
                                "Pre-Flight Found ${report.issues.size} item(s) in ${report.filesChecked} file(s)"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (report.isClean) palette.statusGreen else palette.accentTerracotta,
                        )
                        report.issues.take(5).forEach { issue ->
                            Text(
                                text = "[${issue.severity}] ${issue.fileName.substringAfterLast('/')}: ${issue.message}",
                                fontSize = 11.5.sp,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.borderSubtle, modifier = Modifier.padding(vertical = 14.dp))

            Text("1-Tap Production Plug-Ins (Inject into Repo)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Spacer(Modifier.height(8.dp))

            val plugins = listOf(
                Triple(
                    Icons.Outlined.BugReport,
                    "Debug Crash Catcher Screen",
                    "Add a clean DebugCrashActivity with Thread.setDefaultUncaughtExceptionHandler so if this app crashes on phone, it displays the exact Kotlin stacktrace with a 1-tap 'Copy Crash Log' button to paste back into NH OpenCode."
                ),
                Triple(
                    Icons.Outlined.QrCode2,
                    "Zero-Gateway UPI QR + UTR Payment",
                    "Add a complete zero-gateway UPI QR Code payment screen (on-device QR generation via zxing + 12-digit UTR input + duplicate UTR check + Firebase RTDB order approval status) without Razorpay or backend servers."
                ),
                Triple(
                    Icons.Outlined.CloudSync,
                    "Firebase Realtime Database Sync",
                    "Integrate Firebase Realtime Database cleanly with offline disk persistence, lifecycle-safe ValueEventListener cleanup, and clear loading/error states."
                ),
                Triple(
                    Icons.Outlined.SystemUpdate,
                    "In-App Update Dialog + Version Check",
                    "Add a clean Material3 In-App Update Dialog that checks latest versionCode & APK download URL from Firebase/JSON and supports both optional and force updates."
                ),
                Triple(
                    Icons.Outlined.VerifiedUser,
                    "Play Store .AAB + Adaptive Vector Icon",
                    "Add a custom theme-matched adaptive vector launcher icon (zero default Android robot), animated splash screen, and update .github/workflows/build-apk.yml to support both Signed Release APK and Play Store bundleRelease (.aab)."
                ),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                plugins.forEach { (icon, title, prompt) ->
                    Surface(
                        onClick = {
                            onDismiss()
                            onInjectPluginPrompt(prompt)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.bgSurface,
                        border = BorderStroke(0.7.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(icon, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            Text("Inject", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.accentTerracotta)
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.borderSubtle, modifier = Modifier.padding(vertical = 14.dp))

            // Creator & Rebrand Actions
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = { showRebrandDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(0.8.dp, palette.borderSubtle),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rebrand App", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    }
                }

                Surface(
                    onClick = {
                        val repoLabel = activeRepoName.ifBlank { "My Android App" }
                        val post = buildString {
                            append("$repoLabel — New Signed Release Update!\n\n")
                            append("What's New:\n")
                            append("- Upgraded UI & smooth performance optimizations\n")
                            append("- Verified zero-error signed Release APK build\n")
                            append("- Bug fixes & stability improvements\n\n")
                            append("Built with NH OpenCode (Antigravity Studio)")
                        }
                        onCopyReleasePost(post)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentTerracotta,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Outlined.Campaign, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Release Post", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }

    if (showRebrandDialog) {
        AlertDialog(
            onDismissRequest = { showRebrandDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("1-Tap App Rebrand Wizard", color = palette.textPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Safely rename App Name, Package ID (applicationId/namespace), and Primary Color across the active repo:",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                    OutlinedTextField(
                        value = newAppName,
                        onValueChange = { newAppName = it },
                        placeholder = { Text("New App Name (e.g., Smart Khata Pro)", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newPackageId,
                        onValueChange = { newPackageId = it },
                        placeholder = { Text("New Package ID (e.g., com.nh.smartkhata)", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newPrimaryHex,
                        onValueChange = { newPrimaryHex = it },
                        placeholder = { Text("Primary Accent Hex (e.g., #059669)", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val appName = newAppName.trim().ifBlank { "MyNewApp" }
                        val pkg = newPackageId.trim().ifBlank { "com.nh.mynewapp" }
                        val hex = newPrimaryHex.trim().ifBlank { "#D97757" }
                        showRebrandDialog = false
                        onDismiss()
                        onInjectPluginPrompt(
                            "Rebrand this entire Android project cleanly without removing any existing features: " +
                                "change app_name to '$appName', update applicationId, namespace, and Kotlin package declarations to '$pkg', " +
                                "and update the primary theme accent color to $hex. Verify all imports and AndroidManifest references compile with 0 errors."
                        )
                    }
                ) {
                    Text("Run Rebrand", color = palette.accentTerracotta, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRebrandDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun ProToolGridCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = palette.bgSurface,
        border = BorderStroke(0.7.dp, palette.borderSubtle),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Icon(icon, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.5.sp, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
