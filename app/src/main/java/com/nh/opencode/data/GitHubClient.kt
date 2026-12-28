package com.nh.opencode.data

import android.util.Base64
import com.nh.opencode.model.GitHubArtifactItem
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.model.GitHubTreeItem
import com.nh.opencode.model.GitHubWorkflow
import com.nh.opencode.model.GitHubWorkflowRun
import com.nh.opencode.util.LogFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import com.goterl.lazysodium.interfaces.Box
import com.goterl.lazysodium.SodiumAndroid
import com.goterl.lazysodium.LazySodiumAndroid
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

data class GitHubUserResult(val username: String, val displayName: String)
data class GitHubFileContent(val content: String, val sha: String)
data class GitHubCommitResult(val shortSha: String, val htmlUrl: String)

class GitHubClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun Request.Builder.applyGitHubAuth(token: String): Request.Builder {
        return header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "NHOpenCode-Android/3.0")
            .header("Authorization", "Bearer ${token.trim()}")
    }

    suspend fun verifyUser(token: String): Result<GitHubUserResult> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("https://api.github.com/user").applyGitHubAuth(token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("GitHub token invalid (HTTP ${resp.code}): ${extractError(body)}")
                val json = JSONObject(body)
                val login = json.optString("login", "developer")
                GitHubUserResult(username = login, displayName = json.optString("name", "").ifBlank { login })
            }
        }
    }


    suspend fun createRepository(
        token: String,
        repoName: String,
        isPrivate: Boolean = false,
    ): Result<GitHubRepo> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = repoName.trim().replace(Regex("[^A-Za-z0-9._-]"), "-").trim('-').ifBlank { "NHAutoApp" }
            val payload = JSONObject()
                .put("name", clean)
                .put("description", "Generated and built automatically by NH OpenCode")
                .put("private", isPrivate)
                .put("auto_init", true)
            val req = Request.Builder()
                .url("https://api.github.com/user/repos")
                .applyGitHubAuth(token)
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Create repo error (HTTP ${resp.code}): ${extractError(body)}")
                }
                val obj = JSONObject(body)
                GitHubRepo(
                    id = obj.optLong("id"),
                    name = obj.optString("name", clean),
                    fullName = obj.optString("full_name"),
                    owner = obj.optJSONObject("owner")?.optString("login").orEmpty(),
                    defaultBranch = obj.optString("default_branch", "main").ifBlank { "main" },
                    isPrivate = obj.optBoolean("private", isPrivate),
                )
            }
        }
    }


    suspend fun getRepository(
        token: String,
        owner: String,
        repoName: String,
    ): Result<GitHubRepo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$owner/$repoName")
                .applyGitHubAuth(token)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Get repo error (HTTP ${resp.code}): ${extractError(body)}")
                }
                val obj = JSONObject(body)
                GitHubRepo(
                    id = obj.optLong("id"),
                    name = obj.optString("name", repoName),
                    fullName = obj.optString("full_name", "$owner/$repoName"),
                    owner = obj.optJSONObject("owner")?.optString("login") ?: owner,
                    defaultBranch = obj.optString("default_branch", "main").ifBlank { "main" },
                    isPrivate = obj.optBoolean("private", false),
                )
            }
        }
    }

    suspend fun fetchRepos(token: String): Result<List<GitHubRepo>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/user/repos?sort=updated&per_page=40&affiliation=owner,collaborator")
                .applyGitHubAuth(token)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Repos error (HTTP ${resp.code}): ${extractError(body)}")
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val ownerObj = obj.optJSONObject("owner")
                        add(
                            GitHubRepo(
                                id = obj.getLong("id"),
                                name = obj.optString("name", "repo"),
                                fullName = obj.optString("full_name", ""),
                                owner = ownerObj?.optString("login", "") ?: "",
                                defaultBranch = obj.optString("default_branch", "main").ifBlank { "main" },
                                isPrivate = obj.optBoolean("private", false),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun downloadRepoToWorkspace(
        token: String,
        repo: GitHubRepo,
        workspaceRoot: File,
        onStatus: (String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val targetDir = File(workspaceRoot, repo.name)
            targetDir.mkdirs()
            onStatus("Syncing ${repo.fullName} to ${targetDir.absolutePath}...")
            val zipUrl = "https://api.github.com/repos/${repo.fullName}/zipball/${repo.defaultBranch}"
            val req = Request.Builder().url(zipUrl).applyGitHubAuth(token).get().build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Repo download failed (HTTP ${resp.code})")
                val stream = resp.body?.byteStream() ?: throw IllegalStateException("Empty zipball stream")
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val stripped = entry.name.substringAfter('/', "")
                        if (stripped.isNotBlank() && !stripped.contains("..")) {
                            val out = File(targetDir, stripped)
                            if (entry.isDirectory) {
                                out.mkdirs()
                            } else {
                                out.parentFile?.mkdirs()
                                out.outputStream().use { fos -> zis.copyTo(fos) }
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            targetDir
        }
    }

    suspend fun fetchDirectoryContents(
        token: String,
        repoFullName: String,
        branch: String,
        path: String = "",
    ): Result<List<GitHubTreeItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = path.trim('/')
            val seg = if (clean.isBlank()) "" else "/$clean"
            val url = "https://api.github.com/repos/$repoFullName/contents$seg?ref=$branch"
            val req = Request.Builder().url(url).applyGitHubAuth(token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Files error (HTTP ${resp.code})")
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            GitHubTreeItem(
                                name = obj.optString("name"),
                                path = obj.optString("path"),
                                type = obj.optString("type"),
                                sha = obj.optString("sha"),
                            )
                        )
                    }
                }.sortedWith(compareBy<GitHubTreeItem> { it.type != "dir" }.thenBy { it.name.lowercase() })
            }
        }
    }

    suspend fun fetchFileContent(
        token: String,
        repoFullName: String,
        branch: String,
        filePath: String,
    ): Result<GitHubFileContent> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = filePath.trim('/')
            val url = "https://api.github.com/repos/$repoFullName/contents/$clean?ref=$branch"
            val req = Request.Builder().url(url).applyGitHubAuth(token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Read failed (HTTP ${resp.code})")
                val json = JSONObject(body)
                val sha = json.optString("sha", "")
                val encoded = json.optString("content", "").replace("\n", "").replace("\r", "")
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                GitHubFileContent(content = String(bytes, Charsets.UTF_8), sha = sha)
            }
        }
    }

    suspend fun commitFileChange(
        token: String,
        repoFullName: String,
        branch: String,
        filePath: String,
        commitMessage: String,
        newContent: String,
        knownSha: String?,
    ): Result<GitHubCommitResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = filePath.trim('/')
            val url = "https://api.github.com/repos/$repoFullName/contents/$clean"
            val resolvedSha = knownSha?.takeIf { it.isNotBlank() } ?: run {
                val checkReq = Request.Builder().url("$url?ref=$branch").applyGitHubAuth(token).get().build()
                httpClient.newCall(checkReq).execute().use { checkResp ->
                    if (checkResp.isSuccessful) {
                        runCatching { JSONObject(checkResp.body?.string().orEmpty()).optString("sha", "") }.getOrDefault("")
                    } else ""
                }
            }

            val b64 = Base64.encodeToString(newContent.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val payload = JSONObject()
                .put("message", commitMessage.ifBlank { "Update $clean via NH OpenCode" })
                .put("content", b64)
                .put("branch", branch)
            if (resolvedSha.isNotBlank()) payload.put("sha", resolvedSha)

            val req = Request.Builder().url(url).applyGitHubAuth(token).put(payload.toString().toRequestBody(jsonMedia)).build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Commit failed (HTTP ${resp.code}): ${extractError(body)}")
                val commitObj = JSONObject(body).optJSONObject("commit")
                GitHubCommitResult(
                    shortSha = commitObj?.optString("sha", "")?.take(7).orEmpty().ifBlank { "pushed" },
                    htmlUrl = commitObj?.optString("html_url", "").orEmpty(),
                )
            }
        }
    }

    suspend fun commitMultipleFiles(
        token: String,
        repoFullName: String,
        branch: String,
        commitMessage: String,
        filesToPush: List<Pair<String, String>>,
        deletedPaths: List<String> = emptyList(),
    ): Result<GitHubCommitResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (filesToPush.isEmpty() && deletedPaths.isEmpty()) throw IllegalStateException("No files to push.")

            val refUrl = "https://api.github.com/repos/$repoFullName/git/ref/heads/$branch"
            val latestSha: String
            httpClient.newCall(Request.Builder().url(refUrl).applyGitHubAuth(token).get().build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Ref error (HTTP ${resp.code}): ${extractError(body)}")
                latestSha = JSONObject(body).getJSONObject("object").getString("sha")
            }

            val baseTreeSha: String
            val cUrl = "https://api.github.com/repos/$repoFullName/git/commits/$latestSha"
            httpClient.newCall(Request.Builder().url(cUrl).applyGitHubAuth(token).get().build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Base commit error (HTTP ${resp.code})")
                baseTreeSha = JSONObject(body).getJSONObject("tree").getString("sha")
            }

            val treeArr = JSONArray()
            filesToPush.forEach { (p, content) ->
                treeArr.put(
                    JSONObject()
                        .put("path", p.trim('/'))
                        .put("mode", "100644")
                        .put("type", "blob")
                        .put("content", content)
                )
            }
            deletedPaths.distinct().forEach { delPath ->
                val clean = delPath.trim('/')
                if (clean.isNotBlank()) {
                    treeArr.put(
                        JSONObject()
                            .put("path", clean)
                            .put("mode", "100644")
                            .put("type", "blob")
                            .put("sha", JSONObject.NULL)
                    )
                }
            }
            val treePayload = JSONObject().put("base_tree", baseTreeSha).put("tree", treeArr)
            val newTreeSha: String
            val treeReq = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/git/trees")
                .applyGitHubAuth(token)
                .post(treePayload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(treeReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Tree error (HTTP ${resp.code}): ${extractError(body)}")
                newTreeSha = JSONObject(body).getString("sha")
            }

            val commitPayload = JSONObject()
                .put("message", commitMessage.ifBlank { "Update ${filesToPush.size} file(s) via NH OpenCode" })
                .put("tree", newTreeSha)
                .put("parents", JSONArray().put(latestSha))
            val newCommitSha: String
            val htmlUrl: String
            val commitReq = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/git/commits")
                .applyGitHubAuth(token)
                .post(commitPayload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(commitReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Commit error (HTTP ${resp.code}): ${extractError(body)}")
                val obj = JSONObject(body)
                newCommitSha = obj.getString("sha")
                htmlUrl = obj.optString("html_url", "")
            }

            val patchRefUrl = "https://api.github.com/repos/$repoFullName/git/refs/heads/$branch"
            val patchReq = Request.Builder()
                .url(patchRefUrl)
                .applyGitHubAuth(token)
                .patch(JSONObject().put("sha", newCommitSha).put("force", false).toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(patchReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    throw IllegalStateException("Ref update error (HTTP ${resp.code}): ${extractError(body)}")
                }
            }
            GitHubCommitResult(shortSha = newCommitSha.take(7), htmlUrl = htmlUrl)
        }
    }


    suspend fun uploadRepoSecret(
        token: String,
        repoFullName: String,
        secretName: String,
        secretValue: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = secretName.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_")
            if (cleanName.isBlank() || secretValue.isBlank()) return@runCatching

            val pkUrl = "https://api.github.com/repos/$repoFullName/actions/secrets/public-key"
            val keyId: String
            val publicKeyB64: String
            httpClient.newCall(Request.Builder().url(pkUrl).applyGitHubAuth(token).get().build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Secret public-key error (HTTP ${resp.code}): ${extractError(body)}")
                }
                val obj = JSONObject(body)
                keyId = obj.getString("key_id")
                publicKeyB64 = obj.getString("key")
            }

            val lazySodium = LazySodiumAndroid(SodiumAndroid())
            val pubKeyBytes = Base64.decode(publicKeyB64, Base64.DEFAULT)
            val msgBytes = secretValue.toByteArray(Charsets.UTF_8)
            val cipher = ByteArray(Box.SEALBYTES + msgBytes.size)
            val sealed = lazySodium.cryptoBoxSeal(cipher, msgBytes, msgBytes.size.toLong(), pubKeyBytes)
            if (!sealed) throw IllegalStateException("Failed to encrypt secret $cleanName")
            val encryptedB64 = Base64.encodeToString(cipher, Base64.NO_WRAP)

            val putUrl = "https://api.github.com/repos/$repoFullName/actions/secrets/$cleanName"
            val payload = JSONObject()
                .put("encrypted_value", encryptedB64)
                .put("key_id", keyId)
            val putReq = Request.Builder()
                .url(putUrl)
                .applyGitHubAuth(token)
                .put(payload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(putReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Upload secret $cleanName failed (HTTP ${resp.code}): ${extractError(body)}")
                }
            }
        }
    }

    suspend fun fetchWorkflows(token: String, repoFullName: String): Result<List<GitHubWorkflow>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("https://api.github.com/repos/$repoFullName/actions/workflows").applyGitHubAuth(token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Workflows error (HTTP ${resp.code})")
                val arr = JSONObject(body).optJSONArray("workflows") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(GitHubWorkflow(obj.getLong("id"), obj.optString("name", "Build"), obj.optString("path", ""), obj.optString("state", "active")))
                    }
                }
            }
        }
    }

    suspend fun triggerWorkflow(token: String, repoFullName: String, workflowId: Long, branch: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/actions/workflows/$workflowId/dispatches")
                .applyGitHubAuth(token)
                .post(JSONObject().put("ref", branch).toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Trigger error (HTTP ${resp.code}): ${extractError(resp.body?.string().orEmpty())}")
            }
        }
    }


    suspend fun fetchWorkflowRunsForFile(
        token: String,
        repoFullName: String,
        workflowFile: String = "build-apk.yml",
    ): Result<List<GitHubWorkflowRun>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/actions/workflows/$workflowFile/runs?per_page=10")
                .applyGitHubAuth(token)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    // Fallback to all repo runs if build-apk.yml isn't registered yet
                    return@runCatching fetchWorkflowRuns(token, repoFullName).getOrThrow()
                }
                val arr = JSONObject(body).optJSONArray("workflow_runs") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            GitHubWorkflowRun(
                                id = obj.getLong("id"),
                                name = obj.optString("name", "Build Android APK"),
                                status = obj.optString("status", "unknown"),
                                conclusion = if (obj.isNull("conclusion")) null else obj.optString("conclusion"),
                                branch = obj.optString("head_branch", "main"),
                                htmlUrl = obj.optString("html_url", ""),
                                createdAt = obj.optString("created_at", ""),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun fetchWorkflowRuns(token: String, repoFullName: String): Result<List<GitHubWorkflowRun>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("https://api.github.com/repos/$repoFullName/actions/runs?per_page=8").applyGitHubAuth(token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Runs error (HTTP ${resp.code})")
                val arr = JSONObject(body).optJSONArray("workflow_runs") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val conc = if (obj.isNull("conclusion")) null else obj.optString("conclusion")
                        add(GitHubWorkflowRun(obj.getLong("id"), obj.optString("name", "Linux Build"), obj.optString("status", "completed"), conc, obj.optString("head_branch", "main"), obj.optString("html_url", ""), obj.optString("created_at", "")))
                    }
                }
            }
        }
    }

    suspend fun fetchRunArtifacts(token: String, repoFullName: String, runId: Long): Result<List<GitHubArtifactItem>> = withContext(Dispatchers.IO) {
        runCatching {
            fun parseArtifacts(url: String): List<GitHubArtifactItem> {
                val req = Request.Builder().url(url).applyGitHubAuth(token).get().build()
                return httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("Artifacts API HTTP ${resp.code}: ${extractError(body)}")
                    val arr = JSONObject(body).optJSONArray("artifacts") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            if (!obj.optBoolean("expired", false)) {
                                add(
                                    GitHubArtifactItem(
                                        id = obj.getLong("id"),
                                        name = obj.optString("name", "APK"),
                                        sizeInBytes = obj.optLong("size_in_bytes", 0L),
                                        archiveDownloadUrl = obj.optString("archive_download_url", ""),
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Retry up to 4 times (3s apart) for GitHub artifact indexing right after run completes
            var list = emptyList<GitHubArtifactItem>()
            for (attempt in 1..4) {
                list = parseArtifacts("https://api.github.com/repos/$repoFullName/actions/runs/$runId/artifacts")
                if (list.isNotEmpty()) break
                kotlinx.coroutines.delay(3000L)
            }
            if (list.isEmpty()) {
                // Fallback to repo-level newest non-expired artifacts
                list = parseArtifacts("https://api.github.com/repos/$repoFullName/actions/artifacts?per_page=10")
            }
            list
        }
    }

    suspend fun fetchFailedBuildLog(token: String, repoFullName: String, runId: Long): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            // Give GitHub/Azure 3.5s to finish flushing job logs right after run transitions to completed
            kotlinx.coroutines.delay(3500L)

            val jobsReq = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/actions/runs/$runId/jobs")
                .applyGitHubAuth(token)
                .get()
                .build()
            var failedJobId = 0L
            val failedSteps = mutableListOf<String>()
            httpClient.newCall(jobsReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Jobs error (HTTP ${resp.code}): ${extractError(body)}")
                val jobs = JSONObject(body).optJSONArray("jobs") ?: JSONArray()
                for (i in 0 until jobs.length()) {
                    val j = jobs.getJSONObject(i)
                    if (i == 0) failedJobId = j.getLong("id")
                    if (j.optString("conclusion") == "failure") {
                        failedJobId = j.getLong("id")
                        val steps = j.optJSONArray("steps")
                        if (steps != null) {
                            for (s in 0 until steps.length()) {
                                val st = steps.getJSONObject(s)
                                if (st.optString("conclusion") == "failure") {
                                    failedSteps.add(st.optString("name", "step"))
                                }
                            }
                        }
                        break
                    }
                }
            }
            if (failedJobId == 0L) throw IllegalStateException("No jobs found for run #$runId")

            val noRedirectClient = httpClient.newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build()

            val diagnostics = mutableListOf<String>()
            var rawLogText = ""

            // TIER 1: Direct Job Logs endpoint (with 2 retries & clean strip-auth on 302 Azure redirect)
            for (tryIdx in 1..2) {
                val res = runCatching {
                    val logUrl = "https://api.github.com/repos/$repoFullName/actions/jobs/$failedJobId/logs"
                    val firstReq = Request.Builder().url(logUrl).applyGitHubAuth(token).get().build()
                    noRedirectClient.newCall(firstReq).execute().use { resp ->
                        when {
                            resp.code in 301..308 -> {
                                val loc = resp.header("Location") ?: throw IllegalStateException("302 missing Location")
                                httpClient.newCall(Request.Builder().url(loc).get().build()).execute().use { dl ->
                                    val txt = dl.body?.string().orEmpty()
                                    if (!dl.isSuccessful) throw IllegalStateException("Azure HTTP ${dl.code}")
                                    txt
                                }
                            }
                            resp.isSuccessful -> resp.body?.string().orEmpty()
                            else -> throw IllegalStateException("JobLog HTTP ${resp.code}")
                        }
                    }
                }
                if (res.isSuccess && res.getOrNull()?.isNotBlank() == true) {
                    rawLogText = res.getOrThrow()
                    break
                } else {
                    diagnostics.add("T1#$tryIdx:${res.exceptionOrNull()?.message}")
                    if (tryIdx == 1) kotlinx.coroutines.delay(3000L)
                }
            }

            // TIER 2: Fallback to Run Logs ZIP (/actions/runs/{runId}/logs) and extract all .txt logs
            if (rawLogText.isBlank()) {
                val zipRes = runCatching {
                    val zipUrl = "https://api.github.com/repos/$repoFullName/actions/runs/$runId/logs"
                    val firstReq = Request.Builder().url(zipUrl).applyGitHubAuth(token).get().build()
                    val zipBytes: ByteArray = noRedirectClient.newCall(firstReq).execute().use { resp ->
                        when {
                            resp.code in 301..308 -> {
                                val loc = resp.header("Location") ?: throw IllegalStateException("RunLog 302 missing Location")
                                httpClient.newCall(Request.Builder().url(loc).get().build()).execute().use { dl ->
                                    if (!dl.isSuccessful) throw IllegalStateException("RunLog Azure HTTP ${dl.code}")
                                    dl.body?.bytes() ?: ByteArray(0)
                                }
                            }
                            resp.isSuccessful -> resp.body?.bytes() ?: ByteArray(0)
                            else -> throw IllegalStateException("RunLog HTTP ${resp.code}")
                        }
                    }
                    val sb = StringBuilder()
                    ZipInputStream(zipBytes.inputStream()).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory && entry.name.endsWith(".txt", ignoreCase = true)) {
                                sb.appendLine("=== ${entry.name} ===")
                                sb.appendLine(zis.readBytes().toString(Charsets.UTF_8))
                            }
                            entry = zis.nextEntry
                        }
                    }
                    sb.toString()
                }
                if (zipRes.isSuccess && zipRes.getOrNull()?.isNotBlank() == true) {
                    rawLogText = zipRes.getOrThrow()
                } else {
                    diagnostics.add("T2:${zipRes.exceptionOrNull()?.message}")
                }
            }

            // TIER 3: Always check GitHub Check-Run Annotations (structured compiler errors, zero Azure dependency!)
            val annotationsText = runCatching {
                val annReq = Request.Builder()
                    .url("https://api.github.com/repos/$repoFullName/check-runs/$failedJobId/annotations")
                    .applyGitHubAuth(token)
                    .get()
                    .build()
                httpClient.newCall(annReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    buildString {
                        for (i in 0 until arr.length()) {
                            val a = arr.getJSONObject(i)
                            val path = a.optString("path")
                            val line = a.optInt("start_line", 0)
                            val msg = a.optString("message")
                            if (msg.isNotBlank()) {
                                appendLine("ANNOTATION $path:$line -> $msg")
                            }
                        }
                    }
                }
            }.getOrDefault("")

            val header = buildString {
                if (failedSteps.isNotEmpty()) appendLine("Failed Step(s): ${failedSteps.joinToString(", ")}")
                if (annotationsText.isNotBlank()) appendLine(annotationsText.trim())
            }

            if (rawLogText.isNotBlank()) {
                val extracted = LogFilter.extractErrors(rawLogText)
                (header + extracted).trim()
            } else if (header.isNotBlank()) {
                (header + "\nDiagnostics: ${diagnostics.joinToString(" | ")}").trim()
            } else {
                throw IllegalStateException("Could not download CI logs (${diagnostics.joinToString(" | ")})")
            }
        }
    }

    suspend fun downloadAndExtractApk(token: String, downloadUrl: String, cacheDir: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val noRedirectClient = httpClient.newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
            val zipFile = File(cacheDir, "nh_build_artifact.zip")
            val primaryAccept = if (downloadUrl.contains("/actions/artifacts/")) "application/vnd.github+json" else "application/octet-stream"
            val firstReq = Request.Builder()
                .url(downloadUrl)
                .header("Authorization", "Bearer $token")
                .header("Accept", primaryAccept)
                .header("X-GitHub-Api-Version", "2022-11-28")
                .get()
                .build()
            noRedirectClient.newCall(firstReq).execute().use { resp ->
                if (resp.code in 301..308) {
                    val loc = resp.header("Location")
                        ?: throw IllegalStateException("APK redirect missing Location")
                    val signedReq = Request.Builder().url(loc).get().build()
                    httpClient.newCall(signedReq).execute().use { dlResp ->
                        if (!dlResp.isSuccessful) throw IllegalStateException("APK download error (HTTP ${dlResp.code})")
                        val stream = dlResp.body?.byteStream() ?: throw IllegalStateException("Empty stream")
                        zipFile.outputStream().use { out -> stream.copyTo(out) }
                    }
                } else if (resp.isSuccessful) {
                    val stream = resp.body?.byteStream() ?: throw IllegalStateException("Empty stream")
                    zipFile.outputStream().use { out -> stream.copyTo(out) }
                } else {
                    throw IllegalStateException("APK download error (HTTP ${resp.code})")
                }
            }
            var apk: File? = null
            ZipInputStream(zipFile.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                        val outFile = File(cacheDir, File(entry.name).name)
                        outFile.outputStream().use { out -> zis.copyTo(out) }
                        apk = outFile
                        break
                    }
                    entry = zis.nextEntry
                }
            }
            apk ?: throw IllegalStateException("No .apk found inside artifact.")
        }
    }

    suspend fun deleteRepository(
        token: String,
        repoFullName: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName")
                .applyGitHubAuth(token)
                .delete()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 403) {
                    throw IllegalStateException(
                        "GitHub Token mein 'delete_repo' permission enable nahi hai! GitHub Settings -> Developer Settings -> Tokens (classic) par 'delete_repo' tick karke token update karein."
                    )
                }
                if (!resp.isSuccessful && resp.code != 204) {
                    throw IllegalStateException("Delete repo error (HTTP ${resp.code}): ${extractError(body)}")
                }
            }
        }
    }

    suspend fun downloadRepoTextFiles(
        token: String,
        repoFullName: String,
        branch: String,
        maxFiles: Int = 90,
        maxFileBytes: Int = 140_000,
    ): Result<LinkedHashMap<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val zipUrl = "https://api.github.com/repos/$repoFullName/zipball/$branch"
            val req = Request.Builder().url(zipUrl).applyGitHubAuth(token).get().build()
            val skippedSegments = setOf(".git", "build", ".gradle", "node_modules", ".idea", "dist", "out")
            val binaryExts = setOf(
                "png", "jpg", "jpeg", "webp", "gif", "ico", "bmp",
                "jks", "keystore", "jar", "aar", "so", "apk", "aab",
                "zip", "gz", "tar", "pdf", "mp3", "mp4", "wav", "ogg",
                "ttf", "otf", "woff", "woff2", "class", "dex", "bin",
            )
            val collected = mutableListOf<Pair<String, String>>()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Repo scan failed (HTTP ${resp.code}): ${extractError(resp.body?.string().orEmpty())}")
                }
                val stream = resp.body?.byteStream() ?: throw IllegalStateException("Empty zipball stream")
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null && collected.size < maxFiles) {
                        val stripped = entry.name.substringAfter('/', "")
                        if (!entry.isDirectory && stripped.isNotBlank() && !stripped.contains("..")) {
                            val parts = stripped.split('/')
                            val hasSkippedDir = parts.any { it in skippedSegments }
                            val ext = stripped.substringAfterLast('.', "").lowercase()
                            if (!hasSkippedDir && ext !in binaryExts) {
                                val bytes = zis.readBytes()
                                if (bytes.isNotEmpty() && bytes.size <= maxFileBytes && !bytes.contains(0.toByte())) {
                                    collected.add(stripped to String(bytes, Charsets.UTF_8))
                                }
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            val result = LinkedHashMap<String, String>()
            collected.sortedBy { it.first }.forEach { (k, v) -> result[k] = v }
            result
        }
    }

    private fun extractError(raw: String): String {
        return runCatching { JSONObject(raw).optString("message", raw.take(160)) }
            .getOrDefault(raw.take(160).ifBlank { "Unknown error" })
    }
}
