package com.nh.opencode.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nh.opencode.ui.theme.LocalClaudePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClaudeStarburstHero(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    animate: Boolean = true,
) {
    val palette = LocalClaudePalette.current
    val transition = rememberInfiniteTransition(label = "starburst_hero")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (animate) 360f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "angle",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size).scale(breathe)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val glowRadius = this.size.minDimension * 0.50f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentTerracotta.copy(alpha = 0.30f),
                        palette.accentTerracotta.copy(alpha = 0.0f),
                    ),
                    center = center,
                    radius = glowRadius,
                ),
                radius = glowRadius,
                center = center,
            )
            rotate(degrees = angle, pivot = center) {
                drawStarburstPath(
                    center = center,
                    outerRadius = this.size.minDimension * 0.36f,
                    innerRadius = this.size.minDimension * 0.12f,
                    points = 8,
                    color = palette.accentTerracotta,
                )
            }
        }
    }
}

@Composable
fun ClaudeStarburstBadge(
    isSpinning: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
) {
    val palette = LocalClaudePalette.current
    val transition = rememberInfiniteTransition(label = "starburst_badge")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spin",
    )
    val ringScale by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_scale",
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_alpha",
    )

    Box(modifier = modifier.size(size + 8.dp), contentAlignment = Alignment.Center) {
        if (isSpinning) {
            Canvas(modifier = Modifier.size(size).scale(ringScale)) {
                drawCircle(
                    color = palette.accentTerracotta.copy(alpha = ringAlpha),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(palette.accentTerracotta),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(size * 0.66f)) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                rotate(degrees = if (isSpinning) angle else 0f, pivot = center) {
                    drawStarburstPath(
                        center = center,
                        outerRadius = this.size.minDimension * 0.48f,
                        innerRadius = this.size.minDimension * 0.16f,
                        points = 8,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStarburstPath(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    points: Int,
    color: Color,
) {
    val path = Path()
    val totalSteps = points * 2
    val stepAngle = (2.0 * PI) / totalSteps
    for (i in 0 until totalSteps) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val theta = i * stepAngle - PI / 2.0
        val x = center.x + (r * cos(theta)).toFloat()
        val y = center.y + (r * sin(theta)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
