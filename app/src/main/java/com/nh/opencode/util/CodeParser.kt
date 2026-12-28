package com.nh.opencode.util

import com.nh.opencode.model.AttachedFile
import com.nh.opencode.model.CodeArtifact

sealed class MessageSegment {
    data class MarkdownText(val text: String) : MessageSegment()
    data class CodeBlock(val language: String, val code: String, val artifact: CodeArtifact) : MessageSegment()
}

data class DiffLine(val type: DiffType, val lineNumber: Int, val text: String)

enum class DiffType { UNCHANGED, ADDED, REMOVED }

object CodeParser {

    private val codeBlockRegex = Regex("```([a-zA-Z0-9_+.#-]*)\\n([\\s\\S]*?)```")
    private val fileHeaderRegex = Regex("^(?://|#|<!--|/\\*)\\s*File:\\s*([^\\s*]+)")

    fun parseSegments(
        markdown: String,
        primaryAttachedFile: AttachedFile? = null,
    ): Pair<List<MessageSegment>, List<CodeArtifact>> {
        val segments = mutableListOf<MessageSegment>()
        val artifacts = mutableListOf<CodeArtifact>()
        var lastIndex = 0
        var blockCounter = 0

        for (match in codeBlockRegex.findAll(markdown)) {
            if (match.range.first > lastIndex) {
                val textPart = markdown.substring(lastIndex, match.range.first).trim()
                if (textPart.isNotEmpty()) segments.add(MessageSegment.MarkdownText(textPart))
            }
            blockCounter++
            val lang = match.groupValues[1].trim().ifBlank { "code" }
            val rawCode = match.groupValues[2].trimEnd()
            val firstLine = rawCode.lineSequence().firstOrNull()?.trim().orEmpty()
            val fileHeaderMatch = fileHeaderRegex.find(firstLine)
            val detectedPath = fileHeaderMatch?.groupValues?.get(1)?.trim()?.trimEnd('*', '-', '>')
            val cleanCode = if (fileHeaderMatch != null) {
                rawCode.lines().drop(1).joinToString("\n").trimStart('\n')
            } else rawCode

            val resolvedFileName = detectedPath?.substringAfterLast('/')
                ?: primaryAttachedFile?.fileName
                ?: defaultFileNameFor(lang, blockCounter)

            val matchedOriginal = if (detectedPath != null && primaryAttachedFile?.path == detectedPath) {
                primaryAttachedFile.content
            } else if (detectedPath == null) {
                primaryAttachedFile?.content
            } else null

            val artifact = CodeArtifact(
                fileName = resolvedFileName,
                language = lang,
                code = cleanCode,
                originalCode = matchedOriginal,
                targetRepoFullName = primaryAttachedFile?.repoFullName,
                targetBranch = primaryAttachedFile?.branch,
                targetFilePath = detectedPath ?: primaryAttachedFile?.path,
                targetFileSha = if (detectedPath == null || detectedPath == primaryAttachedFile?.path) primaryAttachedFile?.sha else null,
            )
            artifacts.add(artifact)
            segments.add(MessageSegment.CodeBlock(lang, cleanCode, artifact))
            lastIndex = match.range.last + 1
        }

        if (lastIndex < markdown.length) {
            val tail = markdown.substring(lastIndex).trim()
            if (tail.isNotEmpty()) segments.add(MessageSegment.MarkdownText(tail))
        }
        return segments to artifacts
    }

    private fun defaultFileNameFor(language: String, index: Int): String {
        val ext = when (language.lowercase()) {
            "kotlin", "kt" -> "kt"
            "java" -> "java"
            "python", "py" -> "py"
            "javascript", "js" -> "js"
            "typescript", "ts" -> "ts"
            "html" -> "html"
            "css" -> "css"
            "xml" -> "xml"
            "json" -> "json"
            "bash", "sh" -> "sh"
            else -> "txt"
        }
        return if (index == 1) "Solution.$ext" else "Snippet_$index.$ext"
    }

    fun computeSimpleDiff(original: String?, updated: String): List<DiffLine> {
        val newLines = updated.lines()
        if (original.isNullOrBlank()) {
            return newLines.mapIndexed { idx, line -> DiffLine(DiffType.ADDED, idx + 1, line) }
        }
        val oldLines = original.lines()
        val oldSet = oldLines.toSet()
        val newSet = newLines.toSet()
        val result = mutableListOf<DiffLine>()
        var lineNo = 1
        val maxLen = maxOf(oldLines.size, newLines.size)
        for (i in 0 until maxLen) {
            val oldLine = oldLines.getOrNull(i)
            val newLine = newLines.getOrNull(i)
            when {
                oldLine == newLine && newLine != null -> result.add(DiffLine(DiffType.UNCHANGED, lineNo++, newLine))
                else -> {
                    if (oldLine != null && oldLine !in newSet) result.add(DiffLine(DiffType.REMOVED, lineNo, oldLine))
                    if (newLine != null) {
                        val type = if (newLine in oldSet) DiffType.UNCHANGED else DiffType.ADDED
                        result.add(DiffLine(type, lineNo++, newLine))
                    }
                }
            }
        }
        return result
    }
}
