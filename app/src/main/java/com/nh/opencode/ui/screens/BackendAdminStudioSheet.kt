package com.nh.opencode.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.ui.theme.LocalClaudePalette

enum class PanelArchMode(val label: String, val subtitle: String, val icon: ImageVector) {
    ALL_IN_ONE("User + Admin", "Single APK · Secret PIN unlocks Admin", Icons.Rounded.Layers),
    USER_APP("User App", "Customer storefront connected to DB", Icons.Rounded.Person),
    ADMIN_PANEL("Admin Panel", "Separate Owner APK for same DB", Icons.Rounded.AdminPanelSettings),
}

enum class BackendEngineOption(val label: String, val shortLabel: String, val urlHint: String) {
    FIREBASE_RTDB("Firebase RTDB (REST)", "Firebase RTDB", "https://your-project-default-rtdb.firebaseio.com"),
    CLOUDFLARE_KV("Cloudflare Worker + KV", "Cloudflare KV", "https://your-worker.yourname.workers.dev"),
    SUPABASE_REST("Supabase REST", "Supabase", "https://xyzproject.supabase.co"),
    CUSTOM_REST("Custom REST API", "Custom REST", "https://api.yourdomain.com/v1"),
}

data class DbSchemaPack(
    val id: String,
    val name: String,
    val nodes: List<String>,
)

private val BackendSchemaPacks = listOf(
    DbSchemaPack("store", "Shop / Kirana Store", listOf("/products", "/categories", "/orders", "/banners", "/app_config")),
    DbSchemaPack("notes", "PDF Notes / Course", listOf("/courses", "/pdfs", "/purchases", "/notices", "/upi_config")),
    DbSchemaPack("booking", "Service / Booking", listOf("/services", "/bookings", "/slots", "/reviews", "/app_config")),
    DbSchemaPack("media", "Media / Live Content", listOf("/items", "/featured", "/categories", "/banners", "/app_config")),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackendAdminStudioBottomSheet(
    hasActiveLock: Boolean,
    onDismiss: () -> Unit,
    onLockBackendBlueprint: (String, String) -> Unit,
    onClearBackendLock: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var panelMode by remember { mutableStateOf(PanelArchMode.ALL_IN_ONE) }
    var engine by remember { mutableStateOf(BackendEngineOption.FIREBASE_RTDB) }
    var schemaPack by remember { mutableStateOf(BackendSchemaPacks.first()) }

    var enableCrud by remember { mutableStateOf(true) }
    var enableUpiUtr by remember { mutableStateOf(false) }
    var enableBanners by remember { mutableStateOf(true) }
    var enableMaintenance by remember { mutableStateOf(true) }
    var enableStats by remember { mutableStateOf(true) }
    var generateConfigFile by remember { mutableStateOf(true) }

    var serverUrl by remember { mutableStateOf("") }
    var adminPin by remember { mutableStateOf("1234") }
    var upiId by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgElevated,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Dns, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Backend & Admin-User Studio",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                }
                if (hasActiveLock) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.12f),
                        modifier = Modifier.clickable {
                            onClearBackendLock()
                            onDismiss()
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Clear", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFDC2626))
                        }
                    }
                }
            }
            Text(
                text = "Lock User Panel / Admin Panel + Live Backend schema so both apps stay 100% synced.",
                fontSize = 12.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 3.dp, bottom = 14.dp),
            )

            // 1. Panel Architecture Mode
            Text("1. Panel Mode", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PanelArchMode.entries.forEach { mode ->
                    val active = mode == panelMode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) palette.accentSoft else palette.bgSurface,
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) palette.accentTerracotta else palette.borderSubtle,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { panelMode = mode },
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = null,
                                tint = if (active) palette.accentTerracotta else palette.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = mode.label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = mode.subtitle,
                                fontSize = 9.5.sp,
                                color = palette.textSecondary,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 2. Backend Engine
            Text("2. Backend Server Engine", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BackendEngineOption.entries.forEach { opt ->
                    val active = opt == engine
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) palette.accentTerracotta else palette.bgSurface,
                        border = BorderStroke(1.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                        modifier = Modifier.clickable { engine = opt },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = if (active) Color.White else palette.textSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = opt.label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else palette.textPrimary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 3. Auto-Sync Database Blueprint Pack
            Text("3. Auto-Sync Database Schema", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BackendSchemaPacks.forEach { pack ->
                    val active = pack.id == schemaPack.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) palette.accentSoft else palette.bgSurface,
                        border = BorderStroke(1.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                        modifier = Modifier.clickable { schemaPack = pack },
                    ) {
                        Text(
                            text = pack.name,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.accentTerracotta else palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.bgSurface,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Text(
                    text = "Synced Nodes: ${schemaPack.nodes.joinToString("  •  ")}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.accentTerracotta,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            // 4. Admin Power Toggles
            Text("4. Admin & Backend Powers", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            BackendToggleRow("CRUD Manager (Add / Edit / Delete items)", enableCrud) { enableCrud = it }
            BackendToggleRow("UPI QR + 12-Digit UTR Approve/Reject Queue", enableUpiUtr) { enableUpiUtr = it }
            BackendToggleRow("Live Banners & Announcement Notice", enableBanners) { enableBanners = it }
            BackendToggleRow("Maintenance Mode & Force Update Switch", enableMaintenance) { enableMaintenance = it }
            BackendToggleRow("Real-time Stats Dashboard (Orders / Revenue)", enableStats) { enableStats = it }
            BackendToggleRow("Generate Editable BackendConfig.kt (Beginner Safe)", generateConfigFile) { generateConfigFile = it }

            Spacer(Modifier.height(12.dp))

            // 5. Optional Connection Details
            Text("5. Optional Config (Leave blank for editable placeholder)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("${engine.shortLabel} URL (Optional)", fontSize = 12.sp) },
                placeholder = { Text(engine.urlHint, fontSize = 11.5.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accentTerracotta,
                    unfocusedBorderColor = palette.borderSubtle,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = adminPin,
                    onValueChange = { if (it.length <= 8) adminPin = it },
                    label = { Text("Admin PIN", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentTerracotta,
                        unfocusedBorderColor = palette.borderSubtle,
                    ),
                    modifier = Modifier.weight(1f),
                )
                if (enableUpiUtr) {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (Optional)", fontSize = 12.sp) },
                        placeholder = { Text("shop@upi", fontSize = 11.5.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentTerracotta,
                            unfocusedBorderColor = palette.borderSubtle,
                        ),
                        modifier = Modifier.weight(1.4f),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Lock Action Button
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = palette.accentTerracotta,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val effectiveUrl = serverUrl.trim().ifBlank { engine.urlHint }
                        val powers = buildList {
                            if (enableCrud) add("Full CRUD Manager (Add/Edit/Delete items with image URL, title, price)")
                            if (enableUpiUtr) add("Dynamic UPI QR Code + 12-Digit UTR submission with duplicate UTR check & Admin Approve/Reject queue" + if (upiId.isNotBlank()) " (UPI ID: ${upiId.trim()})" else "")
                            if (enableBanners) add("Live Home Banners & Announcement Notice control")
                            if (enableMaintenance) add("Remote Maintenance Mode & Force Update dialog toggle")
                            if (enableStats) add("Real-time Admin Stats Dashboard (Total Items, Orders, Pending, Revenue)")
                        }
                        val blueprint = buildString {
                            appendLine("[LOCKED BACKEND & ADMIN-USER ARCHITECTURE]")
                            appendLine("Apply this exact backend & panel setup over any generic defaults:")
                            appendLine("- Panel Architecture Mode: ${panelMode.label} (${panelMode.subtitle})")
                            appendLine("- Backend Engine: ${engine.label} (use lightweight HttpURLConnection / OkHttp REST JSON calls so it compiles cleanly without requiring google-services.json)")
                            appendLine("- Base Server / Database URL: $effectiveUrl")
                            appendLine("- Synced Database Schema Pack (${schemaPack.name}): ${schemaPack.nodes.joinToString(", ")}")
                            if (panelMode != PanelArchMode.USER_APP) {
                                appendLine("- Secret Admin PIN: ${adminPin.trim().ifBlank { "1234" }}")
                            }
                            if (generateConfigFile) {
                                appendLine("- Beginner-Safe Config: Put BASE_URL, ADMIN_PIN, and API_KEY constants inside a single clean `BackendConfig.kt` file so the user can edit 1 line later.")
                            }
                            if (powers.isNotEmpty()) {
                                appendLine("- Enabled Backend & Admin Powers:")
                                powers.forEach { appendLine("  * $it") }
                            }
                        }
                        val label = "${engine.shortLabel} · ${panelMode.label}"
                        onLockBackendBlueprint(blueprint, label)
                        onDismiss()
                    },
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Lock Backend & Panel for AI", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BackendToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalClaudePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f).padding(end = 10.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accentTerracotta,
            ),
        )
    }
}
