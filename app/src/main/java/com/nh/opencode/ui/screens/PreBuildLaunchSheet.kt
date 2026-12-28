package com.nh.opencode.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.ui.theme.LocalClaudePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreBuildLaunchBottomSheet(
    promptText: String,
    activeThemeLabel: String,
    activeBackendLabel: String,
    onDismiss: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenBackendStudio: () -> Unit,
    onBuildAsIs: () -> Unit,
    onBuildWithSetup: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Auto Build Pre-Flight Setup",
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Preview UI Design & set Backend Server before Auto Mode builds",
                        fontSize = 11.5.sp,
                        color = palette.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Pasted Prompt Preview Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgSurface,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Your Prompt (${promptText.length} chars)",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentTerracotta,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = promptText.trim(),
                        fontSize = 12.sp,
                        color = palette.textPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Row 1: UI Design Preview (25 Themes)
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = if (activeThemeLabel.isNotBlank()) palette.accentSoft else palette.bgSurface,
                border = BorderStroke(
                    1.dp,
                    if (activeThemeLabel.isNotBlank()) palette.accentTerracotta else palette.borderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenThemeStudio() },
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFEC4899).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color(0xFFEC4899), modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("UI Design & Colour Theme", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(
                                text = activeThemeLabel.ifBlank { "Auto (Tap to preview 25 themes)" },
                                fontSize = 11.5.sp,
                                color = if (activeThemeLabel.isNotBlank()) palette.accentTerracotta else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgElevated,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                    ) {
                        Text(
                            text = if (activeThemeLabel.isNotBlank()) "Change" else "Preview",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Row 2: Backend Server & Admin/User Panel
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = if (activeBackendLabel.isNotBlank()) palette.accentSoft else palette.bgSurface,
                border = BorderStroke(
                    1.dp,
                    if (activeBackendLabel.isNotBlank()) palette.accentTerracotta else palette.borderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBackendStudio() },
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0EA5E9).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, tint = Color(0xFF0EA5E9), modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Backend Server & Admin/User", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(
                                text = activeBackendLabel.ifBlank { "Offline / As in Prompt (Tap to set)" },
                                fontSize = 11.5.sp,
                                color = if (activeBackendLabel.isNotBlank()) palette.accentTerracotta else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgElevated,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                    ) {
                        Text(
                            text = if (activeBackendLabel.isNotBlank()) "Edit" else "Set",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier
                        .weight(0.9f)
                        .clickable { onBuildAsIs() },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Build As-Is", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentTerracotta,
                    modifier = Modifier
                        .weight(1.3f)
                        .clickable { onBuildWithSetup() },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (activeThemeLabel.isNotBlank() || activeBackendLabel.isNotBlank()) Icons.Rounded.RocketLaunch else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Start Auto Build", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
