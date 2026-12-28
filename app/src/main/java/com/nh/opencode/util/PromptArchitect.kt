package com.nh.opencode.util

/**
 * Smart Prompt Architect & Project Naming Engine for NH OpenCode Autopilot.
 * Automatically transforms ANY short or rough user idea into a proven,
 * Attempt-1 zero-error Android Studio Kotlin + Jetpack Compose production blueprint.
 */
object PromptArchitect {

    private val quotedNameRegex = Regex("""["“'`]([A-Za-z0-9][A-Za-z0-9 _-]{1,36})["”'`]""")
    private val namedPatternRegex = Regex("""(?i)\b(?:named|called|app\s+name|project\s+name|title)\s*[:=-]?\s*([A-Za-z0-9][A-Za-z0-9 _-]{1,30})""")

    private val stopWords = setOf(
        "create", "build", "make", "generate", "develop", "write", "give", "want", "need",
        "complete", "production", "ready", "full", "modern", "smart", "simple", "clean", "best", "new",
        "android", "studio", "kotlin", "jetpack", "compose", "mobile", "app", "application", "project",
        "with", "for", "and", "the", "this", "that", "from", "into", "using", "offline", "online",
        "ek", "bana", "banao", "banana", "karo", "kardo", "mujhe", "chahiye", "mera", "meri", "mere",
        "wala", "wali", "wale", "liye", "ka", "ki", "ke", "ko", "mein", "me", "se", "aur", "hai", "ho",
        "please", "bro", "bhai", "achha", "accha", "badiya", "super", "pro", "v1", "v2",
    )

    /**
     * Extracts a clean PascalCase Android project/repo slug from any English or Hinglish prompt.
     * Prefers explicit quoted app names (e.g. "NH Khata Pro" -> NHKhataPro) over generic verbs.
     */
    fun suggestSmartProjectSlug(rawPrompt: String): String {
        val trimmed = rawPrompt.trim()
        if (trimmed.isEmpty()) return "NHStudioApp"

        // 1. Prefer explicit quoted app name like "NH Khata Pro"
        val quoted = quotedNameRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()
        if (!quoted.isNullOrBlank() && !quoted.contains(".") && !quoted.contains("/")) {
            val slug = toPascalSlug(quoted)
            if (slug.length >= 3) return slug
        }

        // 2. Check explicit "named X" / "called X"
        val named = namedPatternRegex.find(trimmed)?.groupValues?.getOrNull(1)
            ?.split(Regex("""[,.\n(]"""))?.firstOrNull()?.trim()
        if (!named.isNullOrBlank()) {
            val slug = toPascalSlug(named)
            if (slug.length >= 3) return slug
        }

        // 3. Extract meaningful domain nouns (skipping filler verbs & Hinglish stop words)
        val tokens = trimmed
            .replace(Regex("[^A-Za-z0-9 ]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it.lowercase() !in stopWords }
            .take(3)

        if (tokens.isEmpty()) return "NHStudioApp"
        val joined = tokens.joinToString("") { token ->
            if (token.length <= 3 && token.all { it.isUpperCase() }) token
            else token.replaceFirstChar { it.uppercaseChar() }
        }
        val clean = joined.take(26)
        return if (clean.endsWith("App", ignoreCase = true) || clean.endsWith("Pro", ignoreCase = true)) {
            clean
        } else {
            "${clean}App"
        }
    }

    private fun toPascalSlug(raw: String): String {
        val parts = raw.replace(Regex("[^A-Za-z0-9 ]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(4)
        return parts.joinToString("") { w ->
            if (w.length <= 3 && w.all { it.isUpperCase() }) w
            else w.replaceFirstChar { it.uppercaseChar() }
        }.take(28)
    }

    /**
     * Wraps any raw user prompt into a clean, structured, Attempt-1 zero-error Android Studio
     * Kotlin + Jetpack Compose production blueprint while preserving 100% of the user's request.
     */
    fun buildStructuredBlueprint(rawPrompt: String, projectName: String): String {
        val cleanPrompt = rawPrompt.trim()
        val lower = cleanPrompt.lowercase()
        val pkgSuffix = projectName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "studioapp" }.take(20)
        val appTitle = projectName.replace(Regex("([a-z])([A-Z])"), "$1 $2").trim().ifBlank { "NH Studio App" }

        val userRequestedRoomOrDb = lower.contains("room database") || lower.contains("sqlite") || lower.contains("firestore") || lower.contains("firebase")
        val storageRule = if (userRequestedRoomOrDb) {
            "Use the exact database/backend requested by the user cleanly with zero missing KSP/plugin imports."
        } else {
            "Persist all local data offline in SharedPreferences using org.json.JSONObject / JSONArray (NEVER add Room/KSP/Hilt annotation processors unless explicitly requested — guarantees fast Attempt-1 zero-error builds)."
        }

        return buildString {
            appendLine("Create a complete, production-ready Android Studio Kotlin + Jetpack Compose app named \"$appTitle\" (package: com.nh.$pkgSuffix).")
            appendLine()
            appendLine("USER REQUEST (IMPLEMENT 100% OF THESE FEATURES COMPLETELY):")
            appendLine(cleanPrompt)
            appendLine()
            appendLine("REQUIRED APP ARCHITECTURE & UI QUALITY:")
            appendLine("1. Multi-Screen Jetpack Compose UI: Organize cleanly into Dashboard/Home, core functional screens, and Settings with bottom navigation or smooth navigation routes — ZERO placeholder or 'Coming Soon' screens.")
            appendLine("2. Premium Material 3 Design: Polished Warm Light Theme + Dark Mode toggle persisted locally, crisp cards, meaningful Material icons, smooth Compose animations, empty-state illustrations, and instant search/filter where applicable.")
            appendLine("3. Data & Persistence: $storageRule")
            appendLine("4. Real Working Logic: Every button, form, dialog, chart, calculator, or action must work end-to-end offline with realistic validation and clean state management via ViewModel + StateFlow.")
            appendLine()
            appendLine("STRICT ZERO-ERROR BUILD GUARDRAILS (MUST PASS ON ATTEMPT 1):")
            appendLine("- compileSdk = 35, minSdk = 26, targetSdk = 35, JDK 17, Gradle 8.7, AGP 8.5.2, Kotlin 2.0.21, Compose BOM 2024.10.01, org.jetbrains.kotlin.plugin.compose, androidx.compose.material:material-icons-extended, androidx.fragment:fragment-ktx:1.8.4.")
            appendLine("- Enable buildFeatures { compose = true; buildConfig = true } and lint { checkReleaseBuilds = false; abortOnError = false } in app/build.gradle.kts.")
            appendLine("- Set android.enableR8.fullMode=false in gradle.properties.")
            appendLine("- For org.json.JSONObject, ALWAYS use optLong(k, 0L), optInt(k, 0), optString(k, \"\"), optBoolean(k, false) — NEVER pass a default argument to getLong/getInt/getString.")
            appendLine("- Inside Column { Box { ... } } or Row { Box { ... } }, ALWAYS write androidx.compose.animation.AnimatedVisibility(...) explicitly.")
            appendLine("- NEVER create any .github/workflows/*.yml files (NH OpenCode manages .github/workflows/build-apk.yml automatically).")
            appendLine("- Do NOT run ./gradlew locally on Android; write complete, verified, compile-ready source files directly on disk.")
        }.trim()
    }
}
