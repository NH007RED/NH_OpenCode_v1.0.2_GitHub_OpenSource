package com.nh.opencode.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.nh.opencode.model.AgentStep
import com.nh.opencode.model.AppConnections
import com.nh.opencode.model.ChatMessage
import com.nh.opencode.model.ChatSession
import com.nh.opencode.model.CodeArtifact
import com.nh.opencode.model.MessageRole
import com.nh.opencode.model.StepStatus
import com.nh.opencode.model.AutopilotCheckpoint
import com.nh.opencode.model.ReleaseSigningVault
import com.nh.opencode.model.WorkspaceMode
import org.json.JSONArray
import org.json.JSONObject

class LocalStore(context: Context) {

    private val prefs: SharedPreferences = createSecurePrefs(context)

    private fun createSecurePrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "nh_cai_secure_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Throwable) {
            context.getSharedPreferences("nh_cai_prefs", Context.MODE_PRIVATE)
        }
    }

    fun saveConnections(conn: AppConnections) {
        prefs.edit()
            .putBoolean(KEY_RUNTIME, conn.runtimeInstalled)
            .putBoolean(KEY_AGY_LOGIN, conn.agyLoggedIn)
            .putString(KEY_GH_TOKEN, conn.githubToken)
            .putString(KEY_GH_USER, conn.githubUsername)
            .putString(KEY_GH_NAME, conn.githubDisplayName)
            .putString(KEY_WORKSPACE, conn.workspaceDir)
            .putString(KEY_WS_MODE, conn.workspaceMode.name)
            .putString(KEY_LOCAL_PATH, conn.selectedLocalPath)
            .apply()
    }

    fun loadConnections(): AppConnections {
        return AppConnections(
            runtimeInstalled = prefs.getBoolean(KEY_RUNTIME, false),
            agyLoggedIn = prefs.getBoolean(KEY_AGY_LOGIN, false),
            githubToken = prefs.getString(KEY_GH_TOKEN, "") ?: "",
            githubUsername = prefs.getString(KEY_GH_USER, "") ?: "",
            githubDisplayName = prefs.getString(KEY_GH_NAME, "") ?: "",
            workspaceDir = prefs.getString(KEY_WORKSPACE, "/sdcard/NHOpenCode") ?: "/sdcard/NHOpenCode",
            workspaceMode = runCatching {
                WorkspaceMode.valueOf(prefs.getString(KEY_WS_MODE, WorkspaceMode.GITHUB.name) ?: WorkspaceMode.GITHUB.name)
            }.getOrDefault(WorkspaceMode.GITHUB),
            selectedLocalPath = prefs.getString(KEY_LOCAL_PATH, "/sdcard/NHOpenCode") ?: "/sdcard/NHOpenCode",
        )
    }

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)
    fun setDarkTheme(dark: Boolean) = prefs.edit().putBoolean(KEY_DARK_THEME, dark).apply()

    fun getSelectedModelId(): String = prefs.getString(KEY_MODEL, "auto") ?: "auto"
    fun setSelectedModelId(id: String) = prefs.edit().putString(KEY_MODEL, id).apply()


    fun saveSigningVault(v: ReleaseSigningVault) {
        prefs.edit()
            .putString(KEY_KS_NAME, v.keystoreFileName)
            .putString(KEY_KS_B64, v.keystoreBase64)
            .putString(KEY_KS_ALIAS, v.keyAlias)
            .putString(KEY_KS_SPASS, v.storePassword)
            .putString(KEY_KS_KPASS, v.keyPassword)
            .putString(KEY_GS_NAME, v.googleServicesFileName)
            .putString(KEY_GS_B64, v.googleServicesBase64)
            .putString(KEY_EXTRA_SECRETS, v.extraSecretsRaw)
            .apply()
    }

    fun loadSigningVault(): ReleaseSigningVault {
        return ReleaseSigningVault(
            keystoreFileName = prefs.getString(KEY_KS_NAME, "") ?: "",
            keystoreBase64 = prefs.getString(KEY_KS_B64, "") ?: "",
            keyAlias = prefs.getString(KEY_KS_ALIAS, "") ?: "",
            storePassword = prefs.getString(KEY_KS_SPASS, "") ?: "",
            keyPassword = prefs.getString(KEY_KS_KPASS, "") ?: "",
            googleServicesFileName = prefs.getString(KEY_GS_NAME, "") ?: "",
            googleServicesBase64 = prefs.getString(KEY_GS_B64, "") ?: "",
            extraSecretsRaw = prefs.getString(KEY_EXTRA_SECRETS, "") ?: "",
        )
    }

    fun getPreferredVoiceName(): String = prefs.getString(KEY_VOICE_NAME, "") ?: ""
    fun getGeminiTtsKey(): String = prefs.getString(KEY_GEMINI_TTS, "") ?: ""
    fun setGeminiTtsKey(key: String) = prefs.edit().putString(KEY_GEMINI_TTS, key.trim()).apply()
    fun isOnlineVoiceEnabled(): Boolean = prefs.getBoolean(KEY_ONLINE_VOICE, false)
    fun setOnlineVoiceEnabled(online: Boolean) = prefs.edit().putBoolean(KEY_ONLINE_VOICE, online).apply()
    fun setPreferredVoiceName(name: String) = prefs.edit().putString(KEY_VOICE_NAME, name).apply()


    fun saveAutopilotCheckpoint(cp: AutopilotCheckpoint?) {
        if (cp == null) {
            prefs.edit().remove(KEY_AUTOPILOT_CP).apply()
            return
        }
        val obj = JSONObject()
            .put("prompt", cp.prompt)
            .put("projectName", cp.projectName)
            .put("localFolderPath", cp.localFolderPath)
            .put("createNewRepo", cp.createNewRepo)
            .put("isPrivateRepo", cp.isPrivateRepo)
            .put("isReleaseBuild", cp.isReleaseBuild)
            .put("includeStandardWorkflow", cp.includeStandardWorkflow)
            .put("stage", cp.stage)
            .put("repoFullName", cp.repoFullName)
            .put("repoOwner", cp.repoOwner)
            .put("repoName", cp.repoName)
            .put("repoDefaultBranch", cp.repoDefaultBranch)
            .put("currentAttempt", cp.currentAttempt)
            .put("lastRunId", cp.lastRunId)
            .put("fixHistory", JSONArray(cp.fixHistory))
            .put("genSummary", cp.genSummary.take(1500))
            .put("lastErrorLog", cp.lastErrorLog.take(6000))
        prefs.edit().putString(KEY_AUTOPILOT_CP, obj.toString()).apply()
    }

    fun loadAutopilotCheckpoint(): AutopilotCheckpoint? {
        val raw = prefs.getString(KEY_AUTOPILOT_CP, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val fhArr = obj.optJSONArray("fixHistory") ?: JSONArray()
            val fh = (0 until fhArr.length()).map { fhArr.getString(it) }
            AutopilotCheckpoint(
                prompt = obj.optString("prompt"),
                projectName = obj.optString("projectName"),
                localFolderPath = obj.optString("localFolderPath"),
                createNewRepo = obj.optBoolean("createNewRepo", true),
                isPrivateRepo = obj.optBoolean("isPrivateRepo", false),
                isReleaseBuild = obj.optBoolean("isReleaseBuild", false),
                includeStandardWorkflow = obj.optBoolean("includeStandardWorkflow", true),
                stage = obj.optString("stage", "GENERATING"),
                repoFullName = obj.optString("repoFullName"),
                repoOwner = obj.optString("repoOwner"),
                repoName = obj.optString("repoName"),
                repoDefaultBranch = obj.optString("repoDefaultBranch", "main").ifBlank { "main" },
                currentAttempt = obj.optInt("currentAttempt", 1).coerceAtLeast(1),
                lastRunId = obj.optLong("lastRunId", 0L),
                fixHistory = fh,
                genSummary = obj.optString("genSummary"),
                lastErrorLog = obj.optString("lastErrorLog"),
            )
        }.getOrNull()
    }

    fun saveSessions(sessions: List<ChatSession>) {
        val arr = JSONArray()
        sessions.take(30).forEach { s ->
            val obj = JSONObject()
                .put("id", s.id)
                .put("title", s.title)
                .put("updatedAt", s.updatedAt)
            if (s.repoFullName != null) obj.put("repoFullName", s.repoFullName)
            if (s.repoName != null) obj.put("repoName", s.repoName)
            if (s.localProjectPath != null) obj.put("localProjectPath", s.localProjectPath)

            val msgs = JSONArray()
            s.messages.forEach { m ->
                val mObj = JSONObject()
                    .put("id", m.id)
                    .put("role", m.role.name)
                    .put("content", m.content)
                    .put("timestamp", m.timestamp)
                    .put("durationMs", m.durationMs)
                    .put("estimatedTokens", m.estimatedTokens)
                    .put("modelLabel", m.modelLabel)
                    .put("attachedFiles", JSONArray(m.attachedFiles))

                val steps = JSONArray()
                m.agentSteps.forEach { st ->
                    steps.put(JSONObject().put("id", st.id).put("label", st.label).put("status", st.status.name))
                }
                mObj.put("agentSteps", steps)

                val arts = JSONArray()
                m.artifacts.forEach { a ->
                    val aObj = JSONObject()
                        .put("id", a.id)
                        .put("fileName", a.fileName)
                        .put("language", a.language)
                        .put("code", a.code)
                    if (a.originalCode != null) aObj.put("originalCode", a.originalCode)
                    if (a.targetRepoFullName != null) aObj.put("targetRepoFullName", a.targetRepoFullName)
                    if (a.targetBranch != null) aObj.put("targetBranch", a.targetBranch)
                    if (a.targetFilePath != null) aObj.put("targetFilePath", a.targetFilePath)
                    if (a.targetFileSha != null) aObj.put("targetFileSha", a.targetFileSha)
                    arts.put(aObj)
                }
                mObj.put("artifacts", arts)
                msgs.put(mObj)
            }
            obj.put("messages", msgs)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_SESSIONS, arr.toString()).apply()
    }

    fun loadSessions(): List<ChatSession> {
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val msgsJson = obj.optJSONArray("messages") ?: JSONArray()
                    val msgs = buildList {
                        for (j in 0 until msgsJson.length()) {
                            val mObj = msgsJson.getJSONObject(j)
                            val filesJson = mObj.optJSONArray("attachedFiles") ?: JSONArray()
                            val attached = (0 until filesJson.length()).map { filesJson.getString(it) }
                            val stepsJson = mObj.optJSONArray("agentSteps") ?: JSONArray()
                            val steps = (0 until stepsJson.length()).map { k ->
                                val st = stepsJson.getJSONObject(k)
                                AgentStep(
                                    id = st.optString("id"),
                                    label = st.optString("label"),
                                    status = runCatching { StepStatus.valueOf(st.optString("status", StepStatus.DONE.name)) }.getOrDefault(StepStatus.DONE)
                                )
                            }
                            val artsJson = mObj.optJSONArray("artifacts") ?: JSONArray()
                            val arts = (0 until artsJson.length()).map { k ->
                                val a = artsJson.getJSONObject(k)
                                CodeArtifact(
                                    id = a.optString("id"),
                                    fileName = a.optString("fileName", "Solution.kt"),
                                    language = a.optString("language", "kotlin"),
                                    code = a.optString("code", ""),
                                    originalCode = if (a.has("originalCode")) a.optString("originalCode") else null,
                                    targetRepoFullName = if (a.has("targetRepoFullName")) a.optString("targetRepoFullName") else null,
                                    targetBranch = if (a.has("targetBranch")) a.optString("targetBranch") else null,
                                    targetFilePath = if (a.has("targetFilePath")) a.optString("targetFilePath") else null,
                                    targetFileSha = if (a.has("targetFileSha")) a.optString("targetFileSha") else null,
                                )
                            }
                            add(
                                ChatMessage(
                                    id = mObj.optString("id"),
                                    role = runCatching { MessageRole.valueOf(mObj.optString("role", MessageRole.USER.name)) }.getOrDefault(MessageRole.USER),
                                    content = mObj.optString("content"),
                                    attachedFiles = attached,
                                    agentSteps = steps,
                                    artifacts = arts,
                                    isStreaming = false,
                                    animateReveal = false,
                                    timestamp = mObj.optLong("timestamp", System.currentTimeMillis()),
                                    durationMs = mObj.optLong("durationMs", 0L),
                                    estimatedTokens = mObj.optInt("estimatedTokens", 0),
                                    modelLabel = mObj.optString("modelLabel", ""),
                                )
                            )
                        }
                    }
                    add(
                        ChatSession(
                            id = obj.optString("id"),
                            title = obj.optString("title", "Chat"),
                            repoFullName = if (obj.has("repoFullName")) obj.optString("repoFullName") else null,
                            repoName = if (obj.has("repoName")) obj.optString("repoName") else null,
                            localProjectPath = if (obj.has("localProjectPath")) obj.optString("localProjectPath") else null,
                            messages = msgs,
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_KS_NAME = "vault_ks_name"
        private const val KEY_KS_B64 = "vault_ks_b64"
        private const val KEY_KS_ALIAS = "vault_ks_alias"
        private const val KEY_KS_SPASS = "vault_ks_spass"
        private const val KEY_KS_KPASS = "vault_ks_kpass"
        private const val KEY_GS_NAME = "vault_gs_name"
        private const val KEY_GS_B64 = "vault_gs_b64"
        private const val KEY_EXTRA_SECRETS = "vault_extra_secrets"
        private const val KEY_VOICE_NAME = "preferred_voice_name"
        private const val KEY_GEMINI_TTS = "gemini_tts_api_key"
        private const val KEY_ONLINE_VOICE = "online_voice_enabled"
        private const val KEY_AUTOPILOT_CP = "autopilot_checkpoint_json"
        private const val KEY_RUNTIME = "runtime_installed"
        private const val KEY_AGY_LOGIN = "agy_logged_in"
        private const val KEY_GH_TOKEN = "github_token"
        private const val KEY_GH_USER = "github_user"
        private const val KEY_GH_NAME = "github_name"
        private const val KEY_WORKSPACE = "workspace_dir"
        private const val KEY_WS_MODE = "workspace_mode"
        private const val KEY_LOCAL_PATH = "selected_local_path"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_MODEL = "selected_model"
        private const val KEY_SESSIONS = "chat_sessions"
    }
}
