package com.nh.opencode.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.R
import com.nh.opencode.runtime.BabySpeakingState
import com.nh.opencode.ui.theme.LocalClaudePalette

@Composable
fun BabySpeakingPopup(
    state: BabySpeakingState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current

    AnimatedVisibility(
        visible = state.isSpeaking,
        enter = fadeIn(tween(220)) + scaleIn(
            initialScale = 0.82f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        ),
        exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.86f),
        modifier = modifier,
    ) {
        val pulse = rememberInfiniteTransition(label = "baby_ring_pulse")
        val ringScale by pulse.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ringScale",
        )
        val ringAlpha by pulse.animateFloat(
            initialValue = 0.55f,
            targetValue = 0.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ringAlpha",
        )
        val breatheScale by pulse.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.025f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breathe",
        )

        val avatarRes = when {
            state.isBlinking -> R.drawable.baby_blink
            state.mouthLevel >= 2 -> R.drawable.baby_mouth_open
            state.mouthLevel == 1 -> R.drawable.baby_mouth_half
            else -> R.drawable.baby_mouth_closed
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.bgElevated.copy(alpha = 0.97f),
            border = BorderStroke(1.2.dp, palette.accentTerracotta.copy(alpha = 0.55f)),
            shadowElevation = 14.dp,
            modifier = Modifier.widthIn(min = 240.dp, max = 290.dp),
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                // Close / Mute button top-right
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Mute",
                    tint = palette.textSecondary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(palette.bgSurface)
                        .clickable { onDismiss() }
                        .padding(4.dp),
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                ) {
                    // Realistic Indian Female Lip-Sync Avatar + Pulsing Terracotta Sound Wave Ring
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(134.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .scale(ringScale)
                                .alpha(ringAlpha)
                                .clip(CircleShape)
                                .border(2.5.dp, palette.accentTerracotta, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .scale(breatheScale)
                                .clip(CircleShape)
                                .border(2.5.dp, palette.accentTerracotta, CircleShape)
                        ) {
                            Image(
                                painter = painterResource(id = avatarRes),
                                contentDescription = "Baby AI Assistant",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(116.dp).clip(CircleShape),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Live 5-Bar Voice Equalizer driven by mouthLevel
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(18.dp),
                    ) {
                        val baseHeights = listOf(0.55f, 0.9f, 1.0f, 0.85f, 0.5f)
                        baseHeights.forEach { mult ->
                            val targetDp = when (state.mouthLevel) {
                                2 -> (16f * mult).dp
                                1 -> (10f * mult).dp
                                else -> 4.dp
                            }
                            val animH by animateDpAsState(targetValue = targetDp, animationSpec = tween(70), label = "eqBar")
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(animH)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(palette.accentTerracotta)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = state.caption,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
