package com.nh.opencode.util

object PromptEnhancer {

    fun looksLikeAppBuildPrompt(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length >= 90) return true
        val lower = trimmed.lowercase()
        val keywords = listOf(
            "create app", "build app", "make app", "android app", "jetpack compose",
            "application bana", "app bana", "admin panel", "user panel", "store app",
            "tracker app", "kotlin", "ecommerce", "kirana", "quiz app", "calculator app",
            "wallpaper app", "notes app", "expense", "hisab", "booking app"
        )
        return keywords.any { lower.contains(it) }
    }

    fun enhancePrompt(rawInput: String): String {
        val idea = rawInput.trim()
        if (idea.isBlank()) return rawInput

        // Avoid double-enhancing an already structured blueprint
        if (idea.contains("Technical Requirements:") && idea.contains("UI & Design:")) {
            return idea
        }

        val slug = idea
            .lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && it !in setOf("create", "build", "make", "app", "android", "for", "with", "the", "and", "banao", "bana", "ek", "wala") }
            .take(2)
            .joinToString("")
            .ifBlank { "studioapp" }

        val titleGuess = idea
            .split(Regex("[.\\n]"))
            .firstOrNull()
            ?.trim()
            ?.take(48)
            ?.ifBlank { "Pro Studio App" }
            ?: "Pro Studio App"

        return buildString {
            appendLine("Create a complete, production-ready Android Kotlin + Jetpack Compose application based on this goal:")
            appendLine("\"$idea\"")
            appendLine()
            appendLine("App Identity & Package:")
            appendLine("- App Name: $titleGuess")
            appendLine("- Package: com.nh.$slug")
            appendLine()
            appendLine("UI & Design:")
            appendLine("- Clean, modern Material 3 UI with smooth spring animations, crisp typography, well-spaced cards, and Light + Dark mode support.")
            appendLine("- Custom Compose Canvas animated splash screen and clean bottom navigation with 3-4 focused tabs.")
            appendLine("- Pre-populate realistic sample data on first launch (only once) so every screen looks rich and interactive immediately.")
            appendLine()
            appendLine("Core Features & UX:")
            appendLine("- Complete interactive CRUD flows (Add, View, Edit, Delete with Undo snackbar) and instant search/filter.")
            appendLine("- Dedicated Dashboard/Home overview with animated summary cards, plus a clean Settings screen (Theme toggle, Data export/share, Reset data dialog).")
            appendLine()
            appendLine("Technical Requirements:")
            appendLine("- Persist all user data locally using SharedPreferences + Gson JSON (avoid Room/kapt annotation issues so GitHub Actions builds cleanly on attempt 1).")
            appendLine("- Zero compilation errors, complete Gradle Kotlin DSL setup (compileSdk 35, minSdk 26), and valid Material Icons Extended imports.")
        }
    }
}
