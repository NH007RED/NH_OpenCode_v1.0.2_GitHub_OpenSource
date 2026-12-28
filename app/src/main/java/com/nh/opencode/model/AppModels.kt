package com.nh.opencode.model

import java.util.UUID

data class AgyModelOption(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val effort: String = "",
)

val AgyCliModels = listOf(
    AgyModelOption("auto", "OpenCode Auto (Free)", "Built-in Free Coding Models • No Key Needed"),
    AgyModelOption("opencode/big-pickle", "OpenCode Big Pickle (Free)", "Free Deep Reasoning & Multi-File Coding"),
    AgyModelOption("opencode/glm-4.7-free", "OpenCode GLM 4.7 (Free)", "Ultra-Fast Free Coding & UI Edits"),
    AgyModelOption("openrouter/qwen/qwen3-coder:free", "Qwen3 Coder (OpenRouter Free)", "200+ Providers • OpenRouter Free Tier"),
    AgyModelOption("google/gemini-2.5-pro", "Gemini 2.5 Pro (API Key)", "Google AI Studio • High Precision"),
    AgyModelOption("anthropic/claude-sonnet-4-5", "Claude Sonnet 4.5 (API Key)", "Anthropic • Architecture & Refactor"),
)

enum class WorkspaceMode {
    GITHUB,
    LOCAL,
}

data class AppConnections(
    val runtimeInstalled: Boolean = false,
    val agyInstalled: Boolean = false,
    val agyLoggedIn: Boolean = false,
    val githubToken: String = "",
    val githubUsername: String = "",
    val githubDisplayName: String = "",
    val workspaceDir: String = "/sdcard/NHOpenCode",
    val workspaceMode: WorkspaceMode = WorkspaceMode.GITHUB,
    val selectedLocalPath: String = "/sdcard/NHOpenCode",
) {
    val isGitHubConnected: Boolean
        get() = githubToken.isNotBlank() && githubUsername.isNotBlank()
}

data class GitHubRepo(
    val id: Long,
    val name: String,
    val fullName: String,
    val owner: String,
    val defaultBranch: String,
    val isPrivate: Boolean,
)

data class GitHubTreeItem(
    val name: String,
    val path: String,
    val type: String,
    val sha: String,
)

data class AttachedFile(
    val repoFullName: String,
    val repoName: String,
    val branch: String,
    val path: String,
    val fileName: String,
    val sha: String,
    val content: String,
)

enum class StepStatus {
    DONE,
    ACTIVE,
    ERROR,
}

data class AgentStep(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val status: StepStatus = StepStatus.ACTIVE,
)

data class CodeArtifact(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val language: String,
    val code: String,
    val originalCode: String? = null,
    val targetRepoFullName: String? = null,
    val targetBranch: String? = null,
    val targetFilePath: String? = null,
    val targetFileSha: String? = null,
)

enum class MessageRole {
    USER,
    ASSISTANT,
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val attachedFiles: List<String> = emptyList(),
    val agentSteps: List<AgentStep> = emptyList(),
    val artifacts: List<CodeArtifact> = emptyList(),
    val isStreaming: Boolean = false,
    val animateReveal: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMs: Long = 0L,
    val estimatedTokens: Int = 0,
    val modelLabel: String = "",
)

data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Chat",
    val repoFullName: String? = null,
    val repoName: String? = null,
    val localProjectPath: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class GitHubWorkflow(
    val id: Long,
    val name: String,
    val path: String,
    val state: String,
)

data class GitHubWorkflowRun(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val branch: String,
    val htmlUrl: String,
    val createdAt: String,
)

data class GitHubArtifactItem(
    val id: Long,
    val name: String,
    val sizeInBytes: Long,
    val archiveDownloadUrl: String,
)

data class ReleaseSigningVault(
    val keystoreFileName: String = "",
    val keystoreBase64: String = "",
    val keyAlias: String = "",
    val storePassword: String = "",
    val keyPassword: String = "",
    val googleServicesFileName: String = "",
    val googleServicesBase64: String = "",
    val extraSecretsRaw: String = "",
) {
    val hasKeystore: Boolean
        get() = keystoreBase64.isNotBlank() && keyAlias.isNotBlank() && storePassword.isNotBlank() && keyPassword.isNotBlank()
    val hasGoogleServices: Boolean
        get() = googleServicesBase64.isNotBlank()
}

data class AutopilotCheckpoint(
    val prompt: String,
    val projectName: String,
    val localFolderPath: String,
    val createNewRepo: Boolean = true,
    val isPrivateRepo: Boolean = false,
    val isReleaseBuild: Boolean = false,
    val includeStandardWorkflow: Boolean = true,
    val stage: String = "GENERATING", // GENERATING -> GENERATED -> PUSHED -> BUILDING -> FIXING
    val repoFullName: String = "",
    val repoOwner: String = "",
    val repoName: String = "",
    val repoDefaultBranch: String = "main",
    val currentAttempt: Int = 1,
    val lastRunId: Long = 0L,
    val fixHistory: List<String> = emptyList(),
    val genSummary: String = "",
    val lastErrorLog: String = "",
)

data class BuiltApkItem(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val lastModified: Long,
)
