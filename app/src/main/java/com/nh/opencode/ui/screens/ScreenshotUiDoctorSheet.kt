package com.nh.opencode.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.AttachedFile
import com.nh.opencode.model.CodeArtifact
import com.nh.opencode.ui.theme.LocalClaudePalette
import java.io.File
import java.io.FileOutputStream

private data class AnnotatedScreenshot(
    val uri: Uri,
    val bitmap: Bitmap,
    val strokes: List<List<Offset>> = emptyList(),
    val canvasSize: IntSize = IntSize.Zero,
)

private val QuickUiFixChips = listOf(
    "Fix Text Cut & Overlap",
    "Upgrade Spacing & Cards",
    "Fix Colours & Contrast",
    "Fix Alignment & Bottom Bar",
    "Apple / Material 3 Polish",
    "Match Reference Design",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScreenshotUiDoctorBottomSheet(
    workspaceBasePath: String,
    attachedFiles: List<AttachedFile>,
    sessionArtifacts: List<CodeArtifact>,
    isAutopilotOn: Boolean,
    onDismiss: () -> Unit,
    onSubmitUiFixPrompt: (String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val screenshots = remember { mutableStateListOf<AnnotatedScreenshot>() }
    var activeIdx by remember { mutableIntStateOf(0) }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedFixes by remember { mutableStateOf(setOf("Upgrade Spacing & Cards")) }
    var userNote by remember { mutableStateOf("") }

    val screenChoices = remember(attachedFiles, sessionArtifacts) {
        val names = LinkedHashSet<String>()
        names += "Auto-Detect Screen"
        sessionArtifacts.map { it.fileName }
            .filter { it.endsWith(".kt", true) && (it.contains("Screen", true) || it.contains("Tab", true) || it.contains("Activity", true)) }
            .forEach { names += it }
        attachedFiles.map { it.fileName }
            .filter { it.endsWith(".kt", true) && (it.contains("Screen", true) || it.contains("Tab", true) || it.contains("Activity", true)) }
            .forEach { names += it }
        names.toList()
    }
    var selectedScreen by remember(screenChoices) { mutableStateOf(screenChoices.first()) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.take(3 - screenshots.size).forEach { uri ->
            val bmp = decodeScaledBitmap(context, uri, 1080)
            if (bmp != null) {
                screenshots.add(AnnotatedScreenshot(uri = uri, bitmap = bmp))
                activeIdx = screenshots.lastIndex
            }
        }
    }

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = Color(0xFFEC4899), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Visual UI Doctor",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFEC4899).copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "${screenshots.size}/3 Screenshots",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEC4899),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = "Upload built app screenshots, circle problem areas with red marker, and let AI polish the UI without touching logic.",
                fontSize = 12.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 3.dp, bottom = 12.dp),
            )

            // Upload or Preview + Red Marker Canvas
            if (screenshots.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(1.2.dp, Color(0xFFEC4899).copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clickable { galleryPicker.launch("image/*") },
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEC4899).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = Color(0xFFEC4899), modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Tap to Upload App Screenshot (1-3)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text("Supports built app UI bugs or reference design screenshots", fontSize = 11.sp, color = palette.textSecondary)
                    }
                }
            } else {
                val safeIdx = activeIdx.coerceIn(0, screenshots.lastIndex)
                val current = screenshots[safeIdx]

                // Thumbnail Strip + Add More
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    screenshots.forEachIndexed { idx, item ->
                        val isSel = idx == safeIdx
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.bgSurface)
                                .clickable { activeIdx = idx },
                        ) {
                            Image(
                                bitmap = item.bitmap.asImageBitmap(),
                                contentDescription = "Screenshot ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (isSel) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(2.dp, Color(0xFFEC4899)),
                                    modifier = Modifier.fillMaxSize(),
                                ) {}
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .clickable {
                                        screenshots.removeAt(idx)
                                        if (activeIdx >= screenshots.size) {
                                            activeIdx = (screenshots.size - 1).coerceAtLeast(0)
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                    if (screenshots.size < 3) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.bgSurface,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier
                                .size(58.dp)
                                .clickable { galleryPicker.launch("image/*") },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Add more", tint = palette.accentTerracotta, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                // Interactive Red Marker Highlight Canvas
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Circle issue area with finger (optional)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Undo,
                            contentDescription = "Undo mark",
                            tint = if (current.strokes.isNotEmpty()) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f),
                            modifier = Modifier
                                .size(19.dp)
                                .clickable(enabled = current.strokes.isNotEmpty()) {
                                    screenshots[safeIdx] = current.copy(strokes = current.strokes.dropLast(1))
                                },
                        )
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear marks",
                            tint = if (current.strokes.isNotEmpty()) Color(0xFFEF4444) else palette.textSecondary.copy(alpha = 0.4f),
                            modifier = Modifier
                                .size(19.dp)
                                .clickable(enabled = current.strokes.isNotEmpty()) {
                                    screenshots[safeIdx] = current.copy(strokes = emptyList())
                                },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111111))
                        .onSizeChanged { sz ->
                            if (sz != current.canvasSize) {
                                screenshots[safeIdx] = current.copy(canvasSize = sz)
                            }
                        }
                        .pointerInput(safeIdx) {
                            detectDragGestures(
                                onDragStart = { pt -> activeStroke = listOf(pt) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.size > 1 && safeIdx in screenshots.indices) {
                                        val latest = screenshots[safeIdx]
                                        screenshots[safeIdx] = latest.copy(strokes = latest.strokes + listOf(activeStroke))
                                    }
                                    activeStroke = emptyList()
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = current.bitmap.asImageBitmap(),
                        contentDescription = "Active Screenshot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val allStrokes = current.strokes + if (activeStroke.size > 1) listOf(activeStroke) else emptyList()
                        allStrokes.forEach { pts ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFFEF4444),
                                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Target Screen Picker
            Text("Target Screen to Polish", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                screenChoices.forEach { scr ->
                    val active = scr == selectedScreen
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) palette.accentTerracotta else palette.bgSurface,
                        border = BorderStroke(1.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                        modifier = Modifier.clickable { selectedScreen = scr },
                    ) {
                        Text(
                            text = scr,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 1-Tap UI Fix Chips
            Text("What Should AI Fix? (Tap 1 or more)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Spacer(Modifier.height(7.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                QuickUiFixChips.forEach { chip ->
                    val active = chip in selectedFixes
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) Color(0xFFEC4899).copy(alpha = 0.15f) else palette.bgSurface,
                        border = BorderStroke(1.dp, if (active) Color(0xFFEC4899) else palette.borderSubtle),
                        modifier = Modifier.clickable {
                            selectedFixes = if (active) selectedFixes - chip else selectedFixes + chip
                        },
                    ) {
                        Text(
                            text = chip,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color(0xFFEC4899) else palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Optional Hinglish Note
            OutlinedTextField(
                value = userNote,
                onValueChange = { userNote = it },
                label = { Text("Extra UI Instruction (Optional, Hinglish/English)", fontSize = 12.sp) },
                placeholder = { Text("e.g. Top card ka padding badhao aur button full width karo", fontSize = 11.5.sp) },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accentTerracotta,
                    unfocusedBorderColor = palette.borderSubtle,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))

            // Submit Button
            val canSubmit = screenshots.isNotEmpty()
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = if (canSubmit) palette.accentTerracotta else palette.accentTerracotta.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = canSubmit) {
                        val savedPaths = screenshots.mapIndexedNotNull { idx, item ->
                            exportAnnotatedScreenshot(context, workspaceBasePath, item, idx + 1)
                        }
                        val prompt = buildString {
                            appendLine("[VISUAL UI DOCTOR — SCREENSHOT-BASED UI FIX]")
                            appendLine("Inspect the uploaded app screenshot(s) below carefully (red marker circles/strokes highlight the exact problem areas):")
                            savedPaths.forEachIndexed { idx, path ->
                                appendLine("- Screenshot ${idx + 1}: `$path`")
                            }
                            appendLine()
                            appendLine("Target Screen: $selectedScreen")
                            if (selectedFixes.isNotEmpty()) {
                                appendLine("Requested Visual Fixes:")
                                selectedFixes.forEach { appendLine("- $it") }
                            }
                            if (userNote.isNotBlank()) {
                                appendLine("Extra User Note: ${userNote.trim()}")
                            }
                            appendLine()
                            appendLine("STRICT SAFETY RULE: Fix ONLY the UI layout, spacing, typography, colours, alignment, and visual polish shown in the screenshot(s). Do NOT remove or break any existing functions, state, ViewModel methods, navigation callbacks, or backend logic.")
                        }
                        onDismiss()
                        onSubmitUiFixPrompt(prompt)
                    },
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (isAutopilotOn) "Fix UI from Screenshot & Rebuild" else "Fix UI from Screenshot",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
        val maxSide = maxOf(raw.width, raw.height)
        if (maxSide <= maxDim) {
            raw
        } else {
            val scale = maxDim.toFloat() / maxSide.toFloat()
            Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt().coerceAtLeast(1), (raw.height * scale).toInt().coerceAtLeast(1), true)
        }
    }.getOrNull()
}

private fun exportAnnotatedScreenshot(
    context: Context,
    workspaceBasePath: String,
    item: AnnotatedScreenshot,
    index: Int,
): String? {
    return runCatching {
        val outBmp = item.bitmap.copy(Bitmap.Config.ARGB_8888, true)
        if (item.strokes.isNotEmpty() && item.canvasSize.width > 0 && item.canvasSize.height > 0) {
            val canvas = AndroidCanvas(outBmp)
            val cw = item.canvasSize.width.toFloat()
            val ch = item.canvasSize.height.toFloat()
            val bw = outBmp.width.toFloat()
            val bh = outBmp.height.toFloat()

            // Map ContentScale.Fit canvas coordinates back onto bitmap coordinates
            val fitScale = minOf(cw / bw, ch / bh)
            val drawnW = bw * fitScale
            val drawnH = bh * fitScale
            val offsetX = (cw - drawnW) / 2f
            val offsetY = (ch - drawnH) / 2f

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#EF4444")
                style = Paint.Style.STROKE
                strokeWidth = (maxOf(bw, bh) / 140f).coerceIn(5f, 12f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            item.strokes.forEach { pts ->
                if (pts.size > 1) {
                    val path = AndroidPath()
                    pts.forEachIndexed { idx, pt ->
                        val bx = ((pt.x - offsetX) / fitScale).coerceIn(0f, bw)
                        val by = ((pt.y - offsetY) / fitScale).coerceIn(0f, bh)
                        if (idx == 0) path.moveTo(bx, by) else path.lineTo(bx, by)
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }

        val preferredDir = File(workspaceBasePath.ifBlank { context.cacheDir.absolutePath }, ".nh_ui_refs")
        val targetDir = if (preferredDir.exists() || preferredDir.mkdirs()) {
            preferredDir
        } else {
            File(context.cacheDir, "nh_ui_refs").apply { mkdirs() }
        }
        val outFile = File(targetDir, "ui_fix_${System.currentTimeMillis()}_$index.png")
        FileOutputStream(outFile).use { outBmp.compress(Bitmap.CompressFormat.PNG, 92, it) }
        outFile.absolutePath
    }.getOrNull()
}
