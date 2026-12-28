package com.nh.opencode.ui.screens

import android.content.Context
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.ui.theme.LocalClaudePalette
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PromptSkillRule(
    val id: String,
    val title: String,
    val instruction: String,
    val enabled: Boolean = false,
    val isBuiltIn: Boolean = false,
)

object PromptSkillsVault {
    private const val PREFS = "nh_cai_prompt_skills_v1"
    private const val KEY_RULES = "rules_json"

    private val defaults = listOf(
        PromptSkillRule(
            id = "builtin_zero_error",
            title = "Zero-Error Compose Guard",
            instruction = "Use compileSdk=35, Kotlin 2.0.21, Material3, explicit androidx.compose.animation.AnimatedVisibility inside Row/Column, optLong/optInt on JSONObject, and zero placeholder stubs.",
            enabled = true,
            isBuiltIn = true,
        ),
        PromptSkillRule(
            id = "builtin_warm_ui",
            title = "Premium Warm Editorial UI",
            instruction = "Design with clean warm-paper typography, rounded cards, subtle borders, generous whitespace, and Material Icons (zero raw emojis as UI icons).",
            enabled = false,
            isBuiltIn = true,
        ),
        PromptSkillRule(
            id = "builtin_crash_catcher",
            title = "Auto Debug Crash Catcher",
            instruction = "Include a lightweight Thread.setDefaultUncaughtExceptionHandler CrashActivity that displays exact stacktrace with a 1-tap 'Copy Crash Log' button.",
            enabled = false,
            isBuiltIn = true,
        ),
        PromptSkillRule(
            id = "builtin_firebase",
            title = "Firebase RTDB Ready",
            instruction = "Structure Firebase Realtime Database access cleanly with ValueEventListener cleanup in DisposableEffect/onCleared and offline disk persistence.",
            enabled = false,
            isBuiltIn = true,
        ),
        PromptSkillRule(
            id = "builtin_upi_qr",
            title = "Zero-Gateway UPI QR + UTR",
            instruction = "Implement dynamic UPI deep-link QR generation + 12-digit UTR submission and Firebase RTDB order approval queue without external payment gateways.",
            enabled = false,
            isBuiltIn = true,
        ),
        PromptSkillRule(
            id = "builtin_playstore",
            title = "Play Store Release Ready",
            instruction = "Configure R8-safe proguard rules, android.enableR8.fullMode=false, adaptive vector launcher icon, and clean splash screen.",
            enabled = false,
            isBuiltIn = true,
        ),
    )

    fun load(context: Context): List<PromptSkillRule> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_RULES, null)
            ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<PromptSkillRule>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    PromptSkillRule(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title", "Custom Rule"),
                        instruction = o.optString("instruction", ""),
                        enabled = o.optBoolean("enabled", false),
                        isBuiltIn = o.optBoolean("isBuiltIn", false),
                    )
                )
            }
            if (out.isEmpty()) defaults else out
        }.getOrDefault(defaults)
    }

    fun save(context: Context, rules: List<PromptSkillRule>) {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("title", r.title)
                    .put("instruction", r.instruction)
                    .put("enabled", r.enabled)
                    .put("isBuiltIn", r.isBuiltIn)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RULES, arr.toString())
            .apply()
    }

    fun buildActivePromptBlock(rules: List<PromptSkillRule>): String {
        val active = rules.filter { it.enabled && it.instruction.isNotBlank() }
        if (active.isEmpty()) return ""
        return buildString {
            append("\n[ACTIVE CUSTOM SKILLS & RULES]\n")
            active.forEach { r ->
                append("- ${r.title}: ${r.instruction}\n")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptSkillsBottomSheet(
    rules: List<PromptSkillRule>,
    onToggleRule: (String) -> Unit,
    onAddRule: (title: String, instruction: String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    var newTitle by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Rule, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "My Prompt Skills (${rules.count { it.enabled }} active)",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
            }
            Text(
                text = "Toggle reusable rules (like .cursorrules) — active rules auto-attach to every Chat & Autopilot prompt",
                fontSize = 12.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp),
            ) {
                items(rules, key = { it.id }) { rule ->
                    Surface(
                        onClick = { onToggleRule(rule.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (rule.enabled) palette.accentSoft else palette.bgSurface,
                        border = BorderStroke(
                            if (rule.enabled) 1.1.dp else 0.7.dp,
                            if (rule.enabled) palette.accentTerracotta else palette.borderSubtle,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (rule.enabled) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (rule.enabled) palette.accentTerracotta else palette.textSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = rule.instruction,
                                    fontSize = 11.5.sp,
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!rule.isBuiltIn) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete rule",
                                    tint = palette.diffRemovedText,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onDeleteRule(rule.id) },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Add Custom Skill Rule", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                placeholder = { Text("Rule title (e.g., Hinglish Comments Only)", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newBody,
                    onValueChange = { newBody = it },
                    placeholder = { Text("Exact instruction for AI...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentTerracotta,
                    modifier = Modifier.clickable {
                        if (newTitle.isNotBlank() && newBody.isNotBlank()) {
                            onAddRule(newTitle.trim(), newBody.trim())
                            newTitle = ""
                            newBody = ""
                        }
                    },
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Add", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}
