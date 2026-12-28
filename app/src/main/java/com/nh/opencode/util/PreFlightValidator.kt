package com.nh.opencode.util

import com.nh.opencode.model.AttachedFile
import com.nh.opencode.model.CodeArtifact

data class PreFlightIssue(
    val fileName: String,
    val severity: String, // "SECRET", "ERROR", "WARN"
    val message: String,
)

data class PreFlightReport(
    val filesChecked: Int,
    val issues: List<PreFlightIssue>,
) {
    val secretCount: Int get() = issues.count { it.severity == "SECRET" }
    val errorCount: Int get() = issues.count { it.severity == "ERROR" }
    val warnCount: Int get() = issues.count { it.severity == "WARN" }
    val isClean: Boolean get() = issues.isEmpty()
}

/**
 * 1-Second On-Device Pre-Flight Validator & Secret Leak Guard.
 * Catches common CI/Kotlin/XML errors and leaked tokens BEFORE waiting 3+ minutes on GitHub Actions.
 */
object PreFlightValidator {

    private val secretPatterns = listOf(
        "GitHub Classic Token" to Regex("""ghp_[A-Za-z0-9]{20,}"""),
        "GitHub Fine-Grained Token" to Regex("""github_pat_[A-Za-z0-9_]{20,}"""),
        "Google / Gemini API Key" to Regex("""AIzaSy[A-Za-z0-9_\-]{25,}"""),
        "OpenAI / Generic Secret Key" to Regex("""sk-[A-Za-z0-9]{20,}"""),
        "Private Key Block" to Regex("""-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----"""),
    )

    fun scan(attachedFiles: List<AttachedFile>, artifacts: List<CodeArtifact>): PreFlightReport {
        val pairs = mutableListOf<Pair<String, String>>()
        attachedFiles.forEach { pairs.add(it.path to it.content) }
        artifacts.forEach { a ->
            val key = a.targetFilePath ?: a.fileName
            if (pairs.none { it.first == key }) {
                pairs.add(key to a.code)
            }
        }
        return scanPairs(pairs)
    }

    fun scanPairs(files: List<Pair<String, String>>): PreFlightReport {
        val issues = mutableListOf<PreFlightIssue>()
        for ((name, content) in files) {
            val lower = name.lowercase()

            // 1. Secret Leak Check
            for ((label, regex) in secretPatterns) {
                if (regex.containsMatchIn(content)) {
                    issues.add(PreFlightIssue(name, "SECRET", "Possible $label detected — remove before pushing to a public repo!"))
                }
            }

            // 2. Kotlin / Compose Checks
            if (lower.endsWith(".kt")) {
                var depth = 0
                var inBlockComment = false
                for (line in content.lines()) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("/*")) inBlockComment = true
                    if (inBlockComment) {
                        if (trimmed.contains("*/")) inBlockComment = false
                        continue
                    }
                    if (trimmed.startsWith("//")) continue
                    depth += line.count { it == '{' } - line.count { it == '}' }
                }
                if (depth != 0) {
                    issues.add(PreFlightIssue(name, "ERROR", "Unbalanced curly braces '{ }' (delta = $depth)."))
                }
                if (Regex("""(?<!\.)AnimatedVisibility\s*\(""").containsMatchIn(content) &&
                    !content.contains("androidx.compose.animation.AnimatedVisibility")
                ) {
                    issues.add(PreFlightIssue(name, "WARN", "Bare AnimatedVisibility() found — prefer explicit androidx.compose.animation.AnimatedVisibility inside Row/Column."))
                }
                if (Regex("""\.(getLong|getInt|getString|getBoolean|getDouble)\s*\(\s*"[^"]+"\s*,""").containsMatchIn(content)) {
                    issues.add(PreFlightIssue(name, "ERROR", "JSONObject.getX(key, default) has too many arguments — use optLong/optInt/optString instead."))
                }
                if (content.contains("\${{") && !content.contains("\${'\$'}{{")) {
                    issues.add(PreFlightIssue(name, "ERROR", "Unescaped GitHub expression '\${{' inside Kotlin string — escape as \${'\$'}{{"))
                }
            }

            // 3. XML Sanity Check
            if (lower.endsWith(".xml")) {
                val opens = Regex("""<[A-Za-z][^/>]*>""").findAll(content).count()
                val closes = Regex("""</[A-Za-z][^>]*>""").findAll(content).count()
                if (opens != closes) {
                    issues.add(PreFlightIssue(name, "WARN", "XML open/close tag count mismatch ($opens open vs $closes close) — verify XML structure."))
                }
            }

            // 4. GitHub Workflow Sanity Check
            if (lower.endsWith(".yml") || lower.endsWith(".yaml")) {
                if (Regex("""^\s*if:.*secrets\.""", RegexOption.MULTILINE).containsMatchIn(content)) {
                    issues.add(PreFlightIssue(name, "ERROR", "Workflow YAML uses secrets.* directly in 'if:' expression (invalid in GitHub Actions)."))
                }
            }
        }
        return PreFlightReport(filesChecked = files.size, issues = issues)
    }
}
