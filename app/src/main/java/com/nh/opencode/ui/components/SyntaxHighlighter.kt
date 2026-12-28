package com.nh.opencode.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.nh.opencode.ui.theme.ClaudePalette

object SyntaxHighlighter {

    private val keywords = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var",
        "return", "if", "else", "when", "for", "while", "try", "catch", "finally",
        "private", "public", "protected", "internal", "override", "suspend", "data",
        "sealed", "enum", "true", "false", "null", "def", "async", "await", "const",
        "let", "function", "export", "default", "from", "new", "this", "super",
    )

    private val tokenRegex = Regex(
        "(//.*$)|(#.*$)|(\"[^\"]*\")|('[^']*')|(\\b[A-Z][A-Za-z0-9_]*\\b)|(\\b[a-z_][A-Za-z0-9_]*\\b)",
        RegexOption.MULTILINE
    )

    fun highlight(code: String, palette: ClaudePalette): AnnotatedString {
        return buildAnnotatedString {
            append(code)
            for (match in tokenRegex.findAll(code)) {
                val start = match.range.first
                val end = match.range.last + 1
                when {
                    match.groups[1] != null || match.groups[2] != null -> {
                        addStyle(SpanStyle(color = palette.syntaxComment), start, end)
                    }
                    match.groups[3] != null || match.groups[4] != null -> {
                        addStyle(SpanStyle(color = palette.syntaxString), start, end)
                    }
                    match.groups[5] != null -> {
                        addStyle(SpanStyle(color = palette.syntaxType), start, end)
                    }
                    match.groups[6] != null && match.value in keywords -> {
                        addStyle(
                            SpanStyle(color = palette.syntaxKeyword, fontWeight = FontWeight.Medium),
                            start,
                            end
                        )
                    }
                }
            }
        }
    }
}
