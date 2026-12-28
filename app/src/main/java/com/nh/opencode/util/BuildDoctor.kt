package com.nh.opencode.util

data class BuildDiagnosis(
    val title: String,
    val hint: String,
)

/** Analyzes extracted Gradle/Kotlin error logs to give agy Auto-Fix an immediate root-cause hint. */
object BuildDoctor {

    fun analyze(errorLog: String): List<BuildDiagnosis> {
        val out = ArrayList<BuildDiagnosis>()

        if (has(errorLog, "google-services.json") || has(errorLog, "GoogleServices") ||
            has(errorLog, "processDebugGoogleServices") || has(errorLog, "processReleaseGoogleServices") ||
            has(errorLog, "No matching client found for package name")
        ) {
            out.add(
                BuildDiagnosis(
                    "Missing/Mismatched google-services.json",
                    "Firebase plugin is applied without a matching app/google-services.json. Either remove unused google-services plugin or match package_name.",
                )
            )
        }

        if (has(errorLog, "Keystore file") || (has(errorLog, "keystore") && has(errorLog, "not found")) ||
            has(errorLog, "Failed to read key") || has(errorLog, "KeytoolException")
        ) {
            out.add(
                BuildDiagnosis(
                    "Release Keystore Path Missing",
                    "build.gradle.kts references a local storeFile that does not exist in CI. Make release signingConfig conditional or let CI apksigner sign the unsigned APK.",
                )
            )
        }

        if (has(errorLog, "SDK location not found") || (has(errorLog, "local.properties") && has(errorLog, "sdk.dir"))) {
            out.add(
                BuildDiagnosis(
                    "Hardcoded local.properties sdk.dir",
                    "Remove hardcoded sdk.dir in local.properties; GitHub Actions runner sets ANDROID_HOME automatically.",
                )
            )
        }

        if (has(errorLog, "Could not resolve") || has(errorLog, "Could not find")) {
            out.add(
                BuildDiagnosis(
                    "Unresolved Gradle Dependency",
                    "Verify dependency coordinates/versions and ensure google(), mavenCentral(), and jitpack (if needed) are declared in settings.gradle.kts.",
                )
            )
        }

        if (has(errorLog, "Unresolved reference")) {
            out.add(
                BuildDiagnosis(
                    "Unresolved Kotlin Reference / Missing Import",
                    "Check missing imports, renamed classes/parameters, or missing material-icons-extended dependency.",
                )
            )
        }

        if (has(errorLog, "cannot be called in this context with an implicit receiver")) {
            out.add(
                BuildDiagnosis(
                    "Compose Scope Shadowing",
                    "Qualify androidx.compose.animation.AnimatedVisibility(...) explicitly inside Column/Row/Box blocks.",
                )
            )
        }

        return out
    }

    fun formatForAgent(errorLog: String): String {
        val list = analyze(errorLog)
        if (list.isEmpty()) return ""
        return buildString {
            appendLine("[BuildDoctor Root-Cause Hints:]")
            list.forEach { d -> appendLine("- ${d.title}: ${d.hint}") }
        }
    }

    private fun has(log: String, s: String) = log.contains(s, ignoreCase = true)
}
