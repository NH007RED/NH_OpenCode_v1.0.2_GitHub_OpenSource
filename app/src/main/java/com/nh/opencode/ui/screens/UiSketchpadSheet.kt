package com.nh.opencode.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.ui.theme.LocalClaudePalette
import java.io.File
import java.io.FileOutputStream

private data class SketchStroke(
    val points: List<Offset>,
    val color: Color,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UiSketchpadBottomSheet(
    onDismiss: () -> Unit,
    onSendSketchPrompt: (sketchFilePath: String, userNote: String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<SketchStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(Color(0xFF141413)) }
    var noteText by remember { mutableStateOf("") }

    val swatches = listOf(
        Color(0xFF141413),
        Color(0xFFD97757),
        Color(0xFF2563EB),
        Color(0xFF059669),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgElevated,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Brush, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sketch-to-Compose UI", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgSurface,
                    ) {
                        Icon(Icons.Outlined.Undo, contentDescription = "Undo", tint = palette.textPrimary, modifier = Modifier.padding(7.dp).size(17.dp))
                    }
                    Surface(
                        onClick = { strokes.clear() },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgSurface,
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear", tint = palette.diffRemovedText, modifier = Modifier.padding(7.dp).size(17.dp))
                    }
                }
            }

            Text(
                text = "Draw a rough wireframe with your finger (cards, buttons, header) — NH OpenCode turns it into Jetpack Compose!",
                fontSize = 12.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
            )

            // Color swatches
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                swatches.forEach { c ->
                    val active = c == selectedColor
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(c)
                            .clickable { selectedColor = c },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (active) {
                            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color.White))
                        }
                    }
                }
            }

            // Interactive Drawing Canvas
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFDFDFB),
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedColor) {
                            detectDragGestures(
                                onDragStart = { offset -> activePoints = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activePoints = activePoints + change.position
                                },
                                onDragEnd = {
                                    if (activePoints.size >= 2) {
                                        strokes.add(SketchStroke(activePoints, selectedColor))
                                    }
                                    activePoints = emptyList()
                                },
                                onDragCancel = { activePoints = emptyList() },
                            )
                        },
                ) {
                    fun drawPts(pts: List<Offset>, col: Color) {
                        if (pts.size < 2) return
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        }
                        drawPath(
                            path = path,
                            color = col,
                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                    strokes.forEach { drawPts(it.points, it.color) }
                    drawPts(activePoints, selectedColor)
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                placeholder = { Text("Describe your sketch (e.g., Dashboard with 2 stat cards + bottom bar)", fontSize = 12.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))

            Surface(
                onClick = {
                    val savedPath = exportSketchPng(context, strokes.toList())
                    onSendSketchPrompt(
                        savedPath,
                        noteText.trim().ifBlank { "Convert this hand-drawn UI wireframe sketch into a clean, responsive Material3 Jetpack Compose screen." }
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                color = palette.accentTerracotta,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Generate Compose UI from Sketch", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

private fun exportSketchPng(context: Context, strokes: List<SketchStroke>): String {
    val dir = File(context.cacheDir, "sketches").apply { mkdirs() }
    val outFile = File(dir, "ui_sketch_${System.currentTimeMillis()}.png")
    runCatching {
        val bmp = Bitmap.createBitmap(900, 620, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        canvas.drawColor(0xFFFDFDFB.toInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { s ->
            if (s.points.size >= 2) {
                paint.color = s.color.toArgb()
                val p = AndroidPath()
                p.moveTo(s.points.first().x, s.points.first().y)
                for (i in 1 until s.points.size) p.lineTo(s.points[i].x, s.points[i].y)
                canvas.drawPath(p, paint)
            }
        }
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 92, it) }
        bmp.recycle()
    }
    return outFile.absolutePath
}
