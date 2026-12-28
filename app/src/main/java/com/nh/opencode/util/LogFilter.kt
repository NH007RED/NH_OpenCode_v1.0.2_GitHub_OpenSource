package com.nh.opencode.util

/** Extracts crisp compiler errors + Gradle 'What went wrong' block from raw GitHub Actions logs. */
object LogFilter {

    private val timestamp = Regex("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z ?")
    private val ansi = Regex("\u001B\\[[0-9;]*[A-Za-z]")

    private const val MAX_LINES = 200
    private const val MAX_CHARS = 20_000

    fun clean(raw: String): List<String> {
        val out = ArrayList<String>()
        for (line in raw.lineSequence()) {
            var s = line.replace("\uFEFF", "")
            s = timestamp.replace(s, "")
            s = ansi.replace(s, "")
            out.add(s.trimEnd())
        }
        return out
    }

    private fun isErrorLine(line: String): Boolean {
        val l = line.trimStart()
        if (l.startsWith("at ")) return false
        if (l.startsWith("e: ") || l.startsWith("E: ")) return true
        if (l.startsWith("##[error]")) return true
        if (l.startsWith("Execution failed for task")) return true
        if (l.startsWith("Caused by:")) return true
        if (l.startsWith("> Task ") && l.endsWith(" FAILED")) return true
        if (l.contains("error:", ignoreCase = true)) return true
        if (l.contains("Could not resolve")) return true
        if (l.contains("Could not find")) return true
        if (l.contains("Unresolved reference")) return true
        if (l.contains("command not found", ignoreCase = true)) return true
        if (l.contains("AAPT:")) return true
        return false
    }

    fun extractErrors(raw: String): String {
        val lines = clean(raw)
        val out = ArrayList<String>()
        val seen = HashSet<String>()

        fun add(line: String) {
            if (line.isBlank()) {
                if (out.isNotEmpty() && out.last().isNotBlank()) out.add("")
            } else if (seen.add(line)) {
                out.add(line)
            }
        }

        // 1) Compiler / tool errors anywhere in log (stacktrace `at ...` skipped)
        for (line in lines) {
            if (isErrorLine(line)) add(line)
        }

        // 2) Gradle FAILURE -> What went wrong block (stops cleanly before * Try / * Exception is)
        val start = lines.indexOfFirst { it.startsWith("FAILURE:") }
        if (start >= 0) {
            if (out.isNotEmpty() && out.last().isNotBlank()) out.add("")
            var i = start
            while (i < lines.size) {
                val l = lines[i]
                if (l.startsWith("* Try:") || l.startsWith("* Exception is:")) break
                add(l)
                i++
            }
            val failed = lines.firstOrNull { it.startsWith("BUILD FAILED") }
            if (failed != null) add(failed)
        }

        // 3) Fallback to last 60 non-blank lines if nothing matched
        if (out.none { it.isNotBlank() }) {
            out.clear()
            out.addAll(lines.filter { it.isNotBlank() }.takeLast(60))
        }

        while (out.isNotEmpty() && out.last().isBlank()) out.removeAt(out.size - 1)

        var result = out.take(MAX_LINES).joinToString("\n")
        if (out.size > MAX_LINES || result.length > MAX_CHARS) {
            result = result.take(MAX_CHARS) + "\n... (truncated)"
        }
        return result
    }
}
