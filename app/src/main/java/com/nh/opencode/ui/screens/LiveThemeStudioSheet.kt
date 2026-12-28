package com.nh.opencode.ui.screens

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.ui.theme.LocalClaudePalette

enum class ThemeCategory(val label: String) {
    ALL("All 25"),
    FAVORITES("Saved"),
    WARM("Warm"),
    OLED_DARK("OLED Dark"),
    FINTECH("Fintech"),
    VIBRANT("Vibrant"),
    NATURE("Nature"),
}

enum class ThemeCardStyle(val label: String) {
    ELEVATED("Elevated"),
    FLAT_BORDER("Flat Border"),
    GLASS_TINT("Glass Tint"),
}

data class StudioThemePreset(
    val id: String,
    val name: String,
    val category: ThemeCategory,
    val isDark: Boolean,
    val bgHex: String,
    val cardHex: String,
    val accentHex: String,
    val secondaryHex: String,
    val textHex: String,
) {
    val bgColor: Color get() = Color(android.graphics.Color.parseColor(bgHex))
    val cardColor: Color get() = Color(android.graphics.Color.parseColor(cardHex))
    val accentColor: Color get() = Color(android.graphics.Color.parseColor(accentHex))
    val secondaryColor: Color get() = Color(android.graphics.Color.parseColor(secondaryHex))
    val textColor: Color get() = Color(android.graphics.Color.parseColor(textHex))
}

val StudioThemePresets25 = listOf(
    // 1. Warm & Editorial (5)
    StudioThemePreset("warm_paper", "Warm Paper", ThemeCategory.WARM, false, "#F5F4EF", "#FDFDFB", "#D97757", "#8B5E3C", "#141413"),
    StudioThemePreset("sunset_apricot", "Sunset Apricot", ThemeCategory.WARM, false, "#FFF7F2", "#FFFFFF", "#EA580C", "#F59E0B", "#2B1810"),
    StudioThemePreset("kyoto_matcha", "Kyoto Matcha", ThemeCategory.WARM, false, "#F3F6F0", "#FCFDFA", "#4D7C0F", "#84CC16", "#1C2416"),
    StudioThemePreset("espresso_sand", "Espresso Sand", ThemeCategory.WARM, false, "#F6F1EB", "#FFFDF9", "#9A5B32", "#C2855A", "#231A14"),
    StudioThemePreset("rose_linen", "Rose Clay Linen", ThemeCategory.WARM, false, "#FDF2F4", "#FFFFFF", "#E11D48", "#FB7185", "#271219"),

    // 2. OLED & Luxury Dark (5)
    StudioThemePreset("midnight_oled", "Midnight OLED", ThemeCategory.OLED_DARK, true, "#0A0D14", "#141926", "#6366F1", "#22D3EE", "#F8FAFC"),
    StudioThemePreset("royal_gold_noir", "Royal Gold Noir", ThemeCategory.OLED_DARK, true, "#09090B", "#18181B", "#F59E0B", "#FDE047", "#FAFAFA"),
    StudioThemePreset("titanium_carbon", "Titanium Carbon", ThemeCategory.OLED_DARK, true, "#0F1115", "#1A1E26", "#38BDF8", "#818CF8", "#F1F5F9"),
    StudioThemePreset("cyber_magenta", "Cyber Magenta", ThemeCategory.OLED_DARK, true, "#0D0714", "#1B1029", "#EC4899", "#A855F7", "#FDF4FF"),
    StudioThemePreset("deep_space", "Deep Space Indigo", ThemeCategory.OLED_DARK, true, "#070B1E", "#111936", "#3B82F6", "#06B6D4", "#EFF6FF"),

    // 3. Fintech & Pro SaaS (5)
    StudioThemePreset("emerald_wealth", "Emerald Wealth", ThemeCategory.FINTECH, false, "#F0FDF4", "#FFFFFF", "#059669", "#10B981", "#064E3B"),
    StudioThemePreset("stripe_blurple", "Stripe Blurple", ThemeCategory.FINTECH, false, "#F5F7FF", "#FFFFFF", "#4F46E5", "#7C3AED", "#1E1B4B"),
    StudioThemePreset("nordic_ice", "Nordic Ice Blue", ThemeCategory.FINTECH, false, "#F0F9FF", "#FFFFFF", "#0284C7", "#38BDF8", "#0C4A6E"),
    StudioThemePreset("mint_banking", "Mint Banking Dark", ThemeCategory.FINTECH, true, "#071715", "#0E2623", "#10B981", "#34D399", "#ECFDF5"),
    StudioThemePreset("slate_graphite", "Slate Graphite Pro", ThemeCategory.FINTECH, false, "#F8FAFC", "#FFFFFF", "#334155", "#0EA5E9", "#0F172A"),

    // 4. Vibrant & Gen-Z (5)
    StudioThemePreset("electric_violet", "Electric Violet", ThemeCategory.VIBRANT, true, "#120A24", "#1F133B", "#A855F7", "#F472B6", "#FAF5FF"),
    StudioThemePreset("coral_pop", "Coral Sunset Pop", ThemeCategory.VIBRANT, false, "#FFF5F5", "#FFFFFF", "#FF5A5F", "#FF9F1C", "#2D1415"),
    StudioThemePreset("mango_citrus", "Mango Citrus", ThemeCategory.VIBRANT, false, "#FFFBEB", "#FFFFFF", "#D97706", "#F97316", "#291804"),
    StudioThemePreset("berry_aurora", "Berry Aurora", ThemeCategory.VIBRANT, true, "#1A0B16", "#2B1424", "#F43F5E", "#C084FC", "#FFF1F2"),
    StudioThemePreset("cyber_lime", "Cyber Lime Dark", ThemeCategory.VIBRANT, true, "#0B110B", "#141F14", "#84CC16", "#22C55E", "#F7FEE7"),

    // 5. Nature & Calm (5)
    StudioThemePreset("forest_sage", "Forest Sage", ThemeCategory.NATURE, false, "#F2F7F4", "#FFFFFF", "#2D6A4F", "#52B788", "#1B4332"),
    StudioThemePreset("ocean_teal", "Ocean Teal Mist", ThemeCategory.NATURE, false, "#EFFAFA", "#FFFFFF", "#0D9488", "#06B6D4", "#134E4A"),
    StudioThemePreset("lavender_cloud", "Lavender Cloud", ThemeCategory.NATURE, false, "#F7F5FF", "#FFFFFF", "#7C3AED", "#A78BFA", "#2E1065"),
    StudioThemePreset("terracotta_desert", "Desert Clay Dark", ThemeCategory.NATURE, true, "#191210", "#261C18", "#E07A5F", "#F2CC8F", "#FAF3ED"),
    StudioThemePreset("sakura_blossom", "Sakura Blossom", ThemeCategory.NATURE, false, "#FFF5F9", "#FFFFFF", "#DB2777", "#F472B6", "#3B0A23"),
)

private object ThemeFavoritesStore {
    private const val PREFS = "nh_theme_studio_v33"
    private const val KEY = "favorite_ids"

    fun load(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        return raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun save(context: Context, ids: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, ids.joinToString(","))
            .apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveThemeStudioBottomSheet(
    initialPresetId: String = "warm_paper",
    onDismiss: () -> Unit,
    onApplyThemeToPrompt: (String, String) -> Unit,
    onCopyThemeKt: (String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember { mutableStateOf(ThemeCategory.ALL) }
    var selected by remember {
        mutableStateOf(StudioThemePresets25.firstOrNull { it.id == initialPresetId } ?: StudioThemePresets25.first())
    }
    var cornerRadius by remember { mutableFloatStateOf(18f) }
    var cardStyle by remember { mutableStateOf(ThemeCardStyle.ELEVATED) }
    var favoriteIds by remember { mutableStateOf(ThemeFavoritesStore.load(context)) }

    val filteredPresets = remember(selectedCategory, favoriteIds) {
        when (selectedCategory) {
            ThemeCategory.ALL -> StudioThemePresets25
            ThemeCategory.FAVORITES -> StudioThemePresets25.filter { it.id in favoriteIds }.ifEmpty { StudioThemePresets25.take(5) }
            else -> StudioThemePresets25.filter { it.category == selectedCategory }
        }
    }

    val animBg by animateColorAsState(selected.bgColor, tween(280), label = "t_bg")
    val animCard by animateColorAsState(selected.cardColor, tween(280), label = "t_card")
    val animAccent by animateColorAsState(selected.accentColor, tween(280), label = "t_acc")
    val animSecondary by animateColorAsState(selected.secondaryColor, tween(280), label = "t_sec")
    val animText by animateColorAsState(selected.textColor, tween(280), label = "t_txt")
    val animRadius by animateDpAsState(cornerRadius.dp, tween(200), label = "t_rad")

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Live Theme Studio (25)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = animAccent.copy(alpha = 0.14f),
                    modifier = Modifier.clickable {
                        val next = if (selected.id in favoriteIds) favoriteIds - selected.id else favoriteIds + selected.id
                        favoriteIds = next
                        ThemeFavoritesStore.save(context, next)
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (selected.id in favoriteIds) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Save favorite",
                            tint = animAccent,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (selected.id in favoriteIds) "Saved" else "Save",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = animAccent,
                        )
                    }
                }
            }
            Text(
                text = "25 curated colour palettes with live mini-app preview — lock directly into your next AI build",
                fontSize = 12.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 3.dp, bottom = 12.dp),
            )

            // Upgraded Live Interactive Mini-App Preview
            val cardSurfaceColor = when (cardStyle) {
                ThemeCardStyle.GLASS_TINT -> animAccent.copy(alpha = if (selected.isDark) 0.14f else 0.08f)
                else -> animCard
            }
            val cardBorder = when (cardStyle) {
                ThemeCardStyle.FLAT_BORDER -> BorderStroke(1.2.dp, animAccent.copy(alpha = 0.35f))
                ThemeCardStyle.GLASS_TINT -> BorderStroke(1.dp, animAccent.copy(alpha = 0.45f))
                ThemeCardStyle.ELEVATED -> BorderStroke(0.8.dp, animText.copy(alpha = 0.08f))
            }
            val cardElevation = if (cardStyle == ThemeCardStyle.ELEVATED) 4.dp else 0.dp

            Surface(
                shape = RoundedCornerShape(animRadius),
                color = animBg,
                border = BorderStroke(1.2.dp, animAccent.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Mini App Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(listOf(animAccent, animSecondary))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Wallet, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(selected.name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = animText)
                                Text(
                                    text = if (selected.isDark) "OLED Dark UI" else "Light Editorial UI",
                                    fontSize = 10.sp,
                                    color = animText.copy(alpha = 0.62f),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = animAccent.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (selected.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    contentDescription = null,
                                    tint = animAccent,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Live Preview", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = animAccent)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Mini Hero KPI + Mini Animated Bar Chart Card
                    Surface(
                        shape = RoundedCornerShape((cornerRadius * 0.8f).coerceAtLeast(8f).dp),
                        color = cardSurfaceColor,
                        border = cardBorder,
                        shadowElevation = cardElevation,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("Monthly Balance", fontSize = 10.5.sp, color = animText.copy(alpha = 0.65f))
                                    Text("Rs 48,920", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = animText)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = animAccent,
                                ) {
                                    Text(
                                        text = "+24.8%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            // Mini Bar Chart Preview
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                val bars = listOf(0.45f, 0.72f, 0.58f, 0.95f, 0.68f, 0.84f)
                                bars.forEachIndexed { idx, frac ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height((34 * frac).dp)
                                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                            .background(
                                                if (idx == 3) Brush.verticalGradient(listOf(animAccent, animSecondary))
                                                else Brush.verticalGradient(listOf(animAccent.copy(alpha = 0.35f), animAccent.copy(alpha = 0.14f)))
                                            )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Mini Action Row + Hex Swatches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "Bg ${selected.bgHex}",
                            "Card ${selected.cardHex}",
                            "Acc ${selected.accentHex}",
                        ).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = cardSurfaceColor,
                                border = BorderStroke(0.7.dp, animText.copy(alpha = 0.1f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = animText.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Mini Bottom Navigation Bar Preview
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardSurfaceColor,
                        border = BorderStroke(0.7.dp, animText.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(animAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = animAccent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Home", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = animAccent)
                            }
                            Icon(Icons.Rounded.PieChart, contentDescription = null, tint = animText.copy(alpha = 0.45f), modifier = Modifier.size(16.dp))
                            Icon(Icons.Rounded.Wallet, contentDescription = null, tint = animText.copy(alpha = 0.45f), modifier = Modifier.size(16.dp))
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = animText.copy(alpha = 0.45f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                ThemeCategory.entries.forEach { cat ->
                    val active = cat == selectedCategory
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) palette.accentTerracotta else palette.bgSurface,
                        modifier = Modifier.clickable { selectedCategory = cat },
                    ) {
                        Text(
                            text = cat.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 2-Column Compact Visual Palette Grid
            val rows = filteredPresets.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { preset ->
                            val isSel = preset.id == selected.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSel) palette.accentSoft else palette.bgSurface,
                                border = BorderStroke(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) palette.accentTerracotta else palette.borderSubtle,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selected = preset },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Dual-tone Swatch Circle
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(preset.accentColor, preset.secondaryColor))),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(preset.bgColor)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (preset.isDark) "Dark · ${preset.accentHex}" else "Light · ${preset.accentHex}",
                                            fontSize = 9.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Card Style Selector
            Text("Card Surface Style", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeCardStyle.entries.forEach { st ->
                    val active = st == cardStyle
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) palette.accentSoft else palette.bgSurface,
                        border = BorderStroke(1.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { cardStyle = st },
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = st.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) palette.accentTerracotta else palette.textSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Corner Radius Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Corner Radius", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                Text("${cornerRadius.toInt()} dp", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = palette.accentTerracotta)
            }
            Slider(
                value = cornerRadius,
                onValueChange = { cornerRadius = it },
                valueRange = 6f..28f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accentTerracotta,
                    activeTrackColor = palette.accentTerracotta,
                ),
            )

            Spacer(Modifier.height(10.dp))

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
                        .weight(1f)
                        .clickable {
                            onCopyThemeKt(generateStudioThemeKt(selected, cornerRadius.toInt(), cardStyle))
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Theme.kt", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentTerracotta,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            val blueprint = buildString {
                                appendLine("[LOCKED UI DESIGN THEME — ${selected.name.uppercase()}]")
                                appendLine("Apply this exact colour & component theme over any generic defaults:")
                                appendLine("- Mode: ${if (selected.isDark) "Dark OLED" else "Light Clean"}")
                                appendLine("- Background: ${selected.bgHex}")
                                appendLine("- Card Surface: ${selected.cardHex} (Style: ${cardStyle.label})")
                                appendLine("- Primary Accent: ${selected.accentHex}")
                                appendLine("- Secondary Accent: ${selected.secondaryHex}")
                                appendLine("- Primary Ink/Text: ${selected.textHex}")
                                appendLine("- Card Corner Radius: ${cornerRadius.toInt()}.dp")
                            }
                            onApplyThemeToPrompt(blueprint, "${selected.name} · ${cornerRadius.toInt()}dp")
                            onDismiss()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lock for AI", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun generateStudioThemeKt(p: StudioThemePreset, radius: Int, style: ThemeCardStyle): String = buildString {
    appendLine("package com.app.ui.theme")
    appendLine()
    appendLine("import androidx.compose.ui.graphics.Color")
    appendLine("import androidx.compose.ui.unit.dp")
    appendLine()
    appendLine("// Generated by NH OpenCode v3.3.0 Live Theme Studio (${p.name} • ${style.label})")
    appendLine("object AppStudioTheme {")
    appendLine("    const val IS_DARK = ${p.isDark}")
    appendLine("    val Background = Color(0xFF${p.bgHex.removePrefix("#")})")
    appendLine("    val CardSurface = Color(0xFF${p.cardHex.removePrefix("#")})")
    appendLine("    val Accent = Color(0xFF${p.accentHex.removePrefix("#")})")
    appendLine("    val Secondary = Color(0xFF${p.secondaryHex.removePrefix("#")})")
    appendLine("    val InkText = Color(0xFF${p.textHex.removePrefix("#")})")
    appendLine("    val CardCornerRadius = ${radius}.dp")
    appendLine("}")
}
