package com.nh.opencode.util

import java.io.File

/**
 * Deterministic instant local patcher for well-known Android/AGP 8+/Kotlin CI errors,
 * plus exact broken-file snippet extractor so agy CLI always sees the exact failing lines.
 */
object LocalAutoPatcher {

    private val kotlinErrorLineRegex = Regex(
        """e:\s*(?:file://)?[^\s:]*?/(app/[^\s:]+\.(?:kt|java|kts|xml)):(\d+)(?::\d+)?\s*(.*)""",
        RegexOption.IGNORE_CASE,
    )

    private val jsonGetTooManyArgsRegex = Regex(
        """Too many arguments for ['"]?fun (getLong|getInt|getString|getBoolean|getDouble)\("""
    )

    private val r8MissingClassRegex = Regex(
        """Missing class ([a-zA-Z0-9_.$]+)"""
    )

    /**
     * Applies safe, deterministic local fixes directly on [projectDir] for known compiler/Gradle errors.
     * Returns a list of human-readable descriptions of every patch applied.
     */
    fun tryInstantFix(projectDir: File, errorLog: String): List<String> {
        val applied = mutableListOf<String>()
        if (errorLog.isBlank() || !projectDir.isDirectory) return applied

        // 1. AGP 8+ Unresolved reference 'BuildConfig' -> enable buildFeatures { buildConfig = true }
        if (errorLog.contains("Unresolved reference 'BuildConfig'", ignoreCase = true) ||
            errorLog.contains("Unresolved reference: BuildConfig", ignoreCase = true)
        ) {
            val ktsFile = File(projectDir, "app/build.gradle.kts")
            val groovyFile = File(projectDir, "app/build.gradle")
            when {
                ktsFile.isFile -> {
                    val orig = ktsFile.readText(Charsets.UTF_8)
                    if (!orig.contains("buildConfig = true")) {
                        val patched = when {
                            orig.contains("buildFeatures {") -> orig.replaceFirst(
                                "buildFeatures {",
                                "buildFeatures {\n        buildConfig = true"
                            )
                            orig.contains("android {") -> orig.replaceFirst(
                                "android {",
                                "android {\n    buildFeatures {\n        buildConfig = true\n    }"
                            )
                            else -> orig
                        }
                        if (patched != orig) {
                            ktsFile.writeText(patched, Charsets.UTF_8)
                            applied.add("Enabled buildFeatures { buildConfig = true } in app/build.gradle.kts")
                        }
                    }
                }
                groovyFile.isFile -> {
                    val orig = groovyFile.readText(Charsets.UTF_8)
                    if (!orig.contains("buildConfig true")) {
                        val patched = when {
                            orig.contains("buildFeatures {") -> orig.replaceFirst(
                                "buildFeatures {",
                                "buildFeatures {\n        buildConfig true"
                            )
                            orig.contains("android {") -> orig.replaceFirst(
                                "android {",
                                "android {\n    buildFeatures {\n        buildConfig true\n    }"
                            )
                            else -> orig
                        }
                        if (patched != orig) {
                            groovyFile.writeText(patched, Charsets.UTF_8)
                            applied.add("Enabled buildFeatures { buildConfig true } in app/build.gradle")
                        }
                    }
                }
            }
        }

        // 2. JSONObject.getLong(key, default) -> optLong(key, default) (and getInt/getString/getBoolean/getDouble)
        for (line in errorLog.lines()) {
            val m = kotlinErrorLineRegex.find(line) ?: continue
            val relPath = m.groupValues[1]
            val lineNum = m.groupValues[2].toIntOrNull() ?: continue
            val msg = m.groupValues[3]
            val getMatch = jsonGetTooManyArgsRegex.find(msg) ?: continue
            val fnName = getMatch.groupValues[1] // e.g., getLong
            val optName = "opt" + fnName.removePrefix("get") // optLong
            val targetFile = File(projectDir, relPath)
            if (targetFile.isFile) {
                val lines = targetFile.readLines(Charsets.UTF_8).toMutableList()
                val idx = lineNum - 1
                if (idx in lines.indices && lines[idx].contains(".$fnName(")) {
                    lines[idx] = lines[idx].replace(".$fnName(", ".$optName(")
                    targetFile.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8)
                    applied.add("Patched $relPath:$lineNum (.$fnName -> .$optName)")
                }
            }
        }

        // 3. InvalidFragmentVersionForActivityResult -> add fragment-ktx:1.8.4 + lint block
        if (errorLog.contains("InvalidFragmentVersionForActivityResult", ignoreCase = true) ||
            errorLog.contains("Upgrade Fragment version to at least 1.3.0", ignoreCase = true)
        ) {
            val ktsFile = File(projectDir, "app/build.gradle.kts")
            if (ktsFile.isFile) {
                var content = ktsFile.readText(Charsets.UTF_8)
                val orig = content
                if (!content.contains("androidx.fragment:fragment-ktx") && content.contains("dependencies {")) {
                    content = content.replaceFirst(
                        "dependencies {",
                        "dependencies {\n    implementation(\"androidx.fragment:fragment-ktx:1.8.4\")"
                    )
                }
                if (!content.contains("checkReleaseBuilds") && content.contains("android {")) {
                    content = content.replaceFirst(
                        "android {",
                        "android {\n    lint {\n        checkReleaseBuilds = false\n        abortOnError = false\n    }"
                    )
                }
                if (content != orig) {
                    ktsFile.writeText(content, Charsets.UTF_8)
                    applied.add("Added fragment-ktx:1.8.4 + lint safe config in app/build.gradle.kts")
                }
            }
        }

        // 4. R8 Missing class -> append -dontwarn <pkg>.** to app/proguard-rules.pro
        if (errorLog.contains("Missing classes detected while running R8", ignoreCase = true) ||
            errorLog.contains("R8: Missing class", ignoreCase = true)
        ) {
            val pkgs = r8MissingClassRegex.findAll(errorLog)
                .mapNotNull { m ->
                    val fqcn = m.groupValues[1]
                    val lastDot = fqcn.lastIndexOf('.')
                    if (lastDot > 0) fqcn.substring(0, lastDot) else null
                }
                .distinct()
                .toList()
            if (pkgs.isNotEmpty()) {
                val proFile = File(projectDir, "app/proguard-rules.pro")
                proFile.parentFile?.mkdirs()
                val existing = if (proFile.isFile) proFile.readText(Charsets.UTF_8) else ""
                val additions = pkgs.filter { pkg -> !existing.contains("-dontwarn $pkg.") }
                if (additions.isNotEmpty()) {
                    val appended = buildString {
                        append(existing.trimEnd())
                        if (existing.isNotBlank()) append("\n\n")
                        appendLine("# Auto-added by NH OpenCode for R8 missing annotations/classes")
                        additions.forEach { pkg -> appendLine("-dontwarn $pkg.**") }
                    }
                    proFile.writeText(appended, Charsets.UTF_8)
                    applied.add("Added ${additions.size} -dontwarn rule(s) to app/proguard-rules.pro")
                }
            }
        }

        return applied
    }

    /**
     * Extracts exact +/-15 line snippets around every failing file:line in [errorLog]
     * so agy CLI gets exact code context immediately without wasting turns searching.
     */
    fun extractBrokenFileSnippets(projectDir: File, errorLog: String, maxFiles: Int = 5): String {
        val fileLines = linkedMapOf<String, MutableList<Int>>()
        for (line in errorLog.lines()) {
            val m = kotlinErrorLineRegex.find(line) ?: continue
            val relPath = m.groupValues[1]
            val lineNum = m.groupValues[2].toIntOrNull() ?: continue
            fileLines.getOrPut(relPath) { mutableListOf() }.add(lineNum)
        }
        if (fileLines.isEmpty()) return ""

        return buildString {
            appendLine("EXACT FAILING CODE SNIPPETS ON DISK:")
            fileLines.entries.take(maxFiles).forEach { (relPath, nums) ->
                val f = File(projectDir, relPath)
                if (!f.isFile) return@forEach
                val allLines = runCatching { f.readLines(Charsets.UTF_8) }.getOrNull() ?: return@forEach
                val minLine = (nums.min() - 12).coerceAtLeast(1)
                val maxLine = (nums.max() + 12).coerceAtMost(allLines.size)
                appendLine("--- $relPath (error at line(s): ${nums.distinct().joinToString(",")}) ---")
                for (ln in minLine..maxLine) {
                    val marker = if (ln in nums) ">>>" else "   "
                    appendLine("$marker $ln: ${allLines[ln - 1]}")
                }
            }
        }.take(4500)
    }
}
