package com.nh.opencode.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.ui.theme.LocalClaudePalette

enum class WarmTab {
    CHAT,
    PROJECTS,
    CODE,
    ARTIFACTS,
}

@Composable
fun WarmMenuCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.bgElevated,
        border = BorderStroke(0.6.dp, palette.borderSubtle),
        shadowElevation = 2.dp,
        modifier = modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Box(
                    modifier = Modifier
                        .width(15.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.textPrimary)
                )
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.textPrimary)
                )
            }
        }
    }
}

@Composable
fun WarmHeaderCapsule(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = LocalClaudePalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.bgElevated,
        border = BorderStroke(0.6.dp, palette.borderSubtle),
        shadowElevation = 2.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
    }
}

@Composable
fun WarmCapsuleIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    tintOverride: Color? = null,
    onClick: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) palette.accentSoft else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tintOverride ?: if (active) palette.accentTerracotta else palette.textPrimary,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
fun WarmBottomNav(
    activeTab: WarmTab,
    onSelectTab: (WarmTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current
    Surface(
        color = palette.bgElevated,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WarmNavIconItem(
                selected = activeTab == WarmTab.CHAT,
                icon = if (activeTab == WarmTab.CHAT) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                contentDescription = "Chat",
                onClick = { onSelectTab(WarmTab.CHAT) },
            )
            WarmNavIconItem(
                selected = activeTab == WarmTab.PROJECTS,
                icon = if (activeTab == WarmTab.PROJECTS) Icons.Filled.FolderCopy else Icons.Outlined.FolderCopy,
                contentDescription = "Projects",
                onClick = { onSelectTab(WarmTab.PROJECTS) },
            )
            WarmNavIconItem(
                selected = activeTab == WarmTab.CODE,
                icon = Icons.Outlined.Code,
                contentDescription = "Code",
                onClick = { onSelectTab(WarmTab.CODE) },
            )
            WarmNavIconItem(
                selected = activeTab == WarmTab.ARTIFACTS,
                icon = if (activeTab == WarmTab.ARTIFACTS) Icons.Filled.Layers else Icons.Outlined.Layers,
                contentDescription = "Artifacts",
                onClick = { onSelectTab(WarmTab.ARTIFACTS) },
            )
        }
    }
}

@Composable
private fun WarmNavIconItem(
    selected: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) palette.bgSurface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) palette.textPrimary else palette.textSecondary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun WarmSplashOverlay() {
    val palette = LocalClaudePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ClaudeStarburstHero(size = 84.dp, animate = true)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "NH OpenCode",
                fontFamily = FontFamily.Serif,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Antigravity Studio",
                fontSize = 13.sp,
                color = palette.textSecondary,
                letterSpacing = 0.6.sp,
            )
        }
    }
}
