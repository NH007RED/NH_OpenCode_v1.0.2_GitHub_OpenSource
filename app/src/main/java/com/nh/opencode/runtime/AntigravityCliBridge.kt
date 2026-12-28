package com.nh.opencode.runtime

import android.content.Context
import com.nh.opencode.model.AgyModelOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class AntigravityCliBridge(private val context: Context) {

    private val importer = TermuxBackupImporter(context)

    @Volatile
    private var loginProcess: Process? = null

    @Volatile
    private var activeChatProcess: Process? = null

    private fun buildBaseEnv(): MutableMap<String, String> {
        val root = context.filesDir.absolutePath
        val usr = "$root/usr"
        val home = "$root/home"
        val tmp = "$usr/tmp"
        File(tmp).mkdirs()
        File(home).mkdirs()

        val env = mutableMapOf<String, String>()
        env["HOME"] = home
        env["PREFIX"] = usr
        env["TMPDIR"] = tmp
        env["PROOT_TMP_DIR"] = tmp
        env["TERMUX_VERSION"] = "0.118.1"
        env["TERM"] = "xterm-256color"
        env["LANG"] = "en_US.UTF-8"
        env["PATH"] = "$usr/bin:$usr/glibc/bin:$home/.local/bin:/system/bin"
        env["LD_LIBRARY_PATH"] = "$usr/lib:$usr/glibc/lib"

        val prootLoader = File("$usr/libexec/proot/loader")
        if (prootLoader.exists()) {
            env["PROOT_LOADER"] = prootLoader.absolutePath
        }
        val prootLoader32 = File("$usr/libexec/proot/loader32")
        if (prootLoader32.exists()) {
            env["PROOT_LOADER_32"] = prootLoader32.absolutePath
        }
        val certPem = File("$usr/etc/tls/cert.pem")
        if (certPem.exists()) {
            env["SSL_CERT_FILE"] = certPem.absolutePath
            env["CURL_CA_BUNDLE"] = certPem.absolutePath
        }
        return env
    }

    private fun isElfBinary(file: File): Boolean {
        return runCatching {
            file.inputStream().use { inp ->
                val header = ByteArray(4)
                val n = inp.read(header)
                n == 4 && header[0] == 0x7F.toByte() && header[1] == 'E'.code.toByte() &&
                    header[2] == 'L'.code.toByte() && header[3] == 'F'.code.toByte()
            }
        }.getOrDefault(false)
    }

    private fun isBionicElf(file: File): Boolean {
        return runCatching {
            val head = ByteArray(minOf(file.length(), 8192L).toInt())
            file.inputStream().use { it.read(head) }
            val ascii = String(head, Charsets.ISO_8859_1)
            ascii.contains("/system/bin/linker64") || ascii.contains("/system/bin/linker")
        }.getOrDefault(false)
    }

    internal fun buildAgyCommand(agyArgs: List<String>, workDir: File): List<String> {
        val root = context.filesDir.absolutePath
        val usr = "$root/usr"
        val prootBin = importer.findProotBinary()
        val glibcLd = importer.findGlibcLoader()
        val agyBin = importer.findAgyBinary()
            ?: run {
                val diag = importer.collectAgyDiagnostics()
                throw IllegalStateException("OpenCode CLI not found. Tap 'Install OpenCode CLI' in Setup. ($diag)")
            }

        val agyIsElf = isElfBinary(agyBin)
        val bionic = agyIsElf && isBionicElf(agyBin)

        // Native Android Bionic ARM64 binary runs directly with zero proot/glibc overhead!
        if (bionic) {
            return listOf(agyBin.absolutePath) + agyArgs
        }

        // Non-Bionic (glibc) ELF needs glibc loader; if missing, give a clear actionable error
        if (agyIsElf && (glibcLd == null || !glibcLd.exists())) {
            throw IllegalStateException(
                "Installed opencode binary is Desktop Linux (glibc), not Android Bionic. Tap 'Update OpenCode' to install the native Android ARM64 Bionic build!"
            )
        }

        val innerCmd = mutableListOf<String>()
        if (agyIsElf && glibcLd != null && glibcLd.exists()) {
            val glibcLibDir = glibcLd.parentFile?.absolutePath ?: "$usr/glibc/lib"
            innerCmd.add(glibcLd.absolutePath)
            innerCmd.add("--library-path")
            innerCmd.add("$glibcLibDir:$usr/lib")
        }
        innerCmd.add(agyBin.absolutePath)
        innerCmd.addAll(agyArgs)

        if (prootBin == null || !prootBin.exists()) {
            return innerCmd
        }

        val cmd = mutableListOf(
            prootBin.absolutePath,
            "--link2symlink",
            "-0",
            "-w", workDir.absolutePath,
            "-b", "$usr/etc/resolv.conf:/etc/resolv.conf",
            "-b", "$usr/etc/hosts:/etc/hosts",
            "-b", "/sdcard:/sdcard",
            "-b", "$root:$root",
        )
        cmd.addAll(innerCmd)
        return cmd
    }

    /**
     * Downloads and installs official Google Antigravity CLI (agy) into Termux home (~/.local/bin/agy)
     * using https://antigravity.google/cli/install.sh inside proot + bash.
     */
    suspend fun installAntigravityCli(
        onStatusLine: (String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val root = context.filesDir.absolutePath
            val usr = "$root/usr"
            val home = "$root/home"
            val tmp = "$usr/tmp"
            File(tmp).mkdirs()
            File(home, ".local/bin").mkdirs()

            // Clean up any incompatible desktop glibc binary left in ~/.opencode/bin
            runCatching { File(home, ".opencode/bin/opencode").delete() }

            onStatusLine("Preparing native Android Bionic ARM64 OpenCode installer...")
            val installScript = File(tmp, "opencode_install.sh")
            val scriptBody = """
#!/usr/bin/env bash
set -e
mkdir -p "__D__PREFIX/bin" "__D__HOME/.local/bin"
echo '[1/3] Checking Termux pkg for native Android opencode...'
if command -v pkg >/dev/null 2>&1; then
  pkg update -y || true
  if pkg install -y opencode; then
    command -v opencode && exit 0
  fi
fi
echo '[2/3] Fetching native Android Bionic ARM64 build (bd-loser/opencode-bionic)...'
DEB_URL=__D__(curl -fsSL https://api.github.com/repos/bd-loser/opencode-bionic/releases/latest | grep -o 'https://[^"]*aarch64[^"]*[.]deb' | head -n 1 || true)
if [ -n "__D__DEB_URL" ]; then
  echo "Downloading: __D__DEB_URL"
  curl -fL "__D__DEB_URL" -o "__D__TMPDIR/opencode_bionic.deb"
  if command -v dpkg-deb >/dev/null 2>&1; then
    dpkg-deb -x "__D__TMPDIR/opencode_bionic.deb" "__D__TMPDIR/oc_extract"
  elif command -v ar >/dev/null 2>&1; then
    mkdir -p "__D__TMPDIR/oc_ar" "__D__TMPDIR/oc_extract"
    (cd "__D__TMPDIR/oc_ar" && ar x "__D__TMPDIR/opencode_bionic.deb" && tar -xf data.tar.* -C "__D__TMPDIR/oc_extract")
  fi
  FOUND_BIN=__D__(find "__D__TMPDIR/oc_extract" -type f -name 'opencode' 2>/dev/null | head -n 1 || true)
  if [ -n "__D__FOUND_BIN" ]; then
    cp -f "__D__FOUND_BIN" "__D__PREFIX/bin/opencode"
    chmod 755 "__D__PREFIX/bin/opencode"
    echo 'Native Android Bionic opencode installed at __D__PREFIX/bin/opencode!'
    exit 0
  fi
fi
echo '[3/3] Trying opencode-bionic APT repo setup...'
curl -fsSL https://raw.githubusercontent.com/bd-loser/opencode-bionic/main/repo-setup.sh | bash || true
""".trimIndent().replace("__D__", "$") + "\n"
            installScript.writeText(scriptBody)
            installScript.setExecutable(true, false)

            val bashBin = listOf(File("$usr/bin/bash"), File("$usr/bin/sh"), File("/system/bin/sh"))
                .firstOrNull { it.exists() }
                ?: throw IllegalStateException("bash/sh not found in extracted Termux runtime.")
            bashBin.setExecutable(true, false)

            val prootBin = importer.findProotBinary()
            val cmd = mutableListOf<String>()
            if (prootBin != null && prootBin.exists()) {
                cmd.addAll(
                    listOf(
                        prootBin.absolutePath,
                        "--link2symlink",
                        "-0",
                        "-w", home,
                        "-b", "$usr/etc/resolv.conf:/etc/resolv.conf",
                        "-b", "$usr/etc/hosts:/etc/hosts",
                        "-b", "$root:$root",
                    )
                )
            }
            cmd.add(bashBin.absolutePath)
            cmd.add(installScript.absolutePath)

            onStatusLine("Installing native Android Bionic OpenCode CLI (this may take 1-2 min)...")
            val pb = ProcessBuilder(cmd)
            pb.directory(File(home))
            pb.redirectErrorStream(true)
            pb.environment().putAll(buildBaseEnv())

            val proc = pb.start()
            val reader = BufferedReader(InputStreamReader(proc.inputStream))
            val logSb = StringBuilder()
            var line = reader.readLine()
            while (line != null) {
                val clean = stripAnsi(line).trim()
                if (clean.isNotBlank()) {
                    logSb.appendLine(clean)
                    onStatusLine(clean.take(110))
                }
                line = reader.readLine()
            }
            val exitCode = proc.waitFor()

            val agyBin = importer.findAgyBinary()
            if (agyBin != null && agyBin.exists()) {
                agyBin.setExecutable(true, false)
                agyBin
            } else {
                val tail = logSb.toString().lines().takeLast(6).joinToString(" | ")
                throw IllegalStateException("Installer finished (code $exitCode) but agy binary not found. Log: $tail")
            }
        }
    }

    fun isLikelyLoggedIn(): Boolean {
        if (importer.findAgyBinary() != null) return true
        val home = importer.getHomeDir()
        val dirsToCheck = listOf(
            File(home, ".gemini"),
            File(home, ".gemini/antigravity-cli"),
            File(home, ".config/agy"),
            File(home, ".local/share/agy"),
            File(home, ".agy"),
        )
        for (dir in dirsToCheck) {
            val files = dir.listFiles() ?: continue
            for (f in files) {
                val n = f.name.lowercase()
                if (f.isFile && f.length() > 20L && (n.contains("cred") || n.contains("auth") || n.contains("token") || n.contains("account") || n.contains("session"))) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Starts `agy acp --login` in background, streams live OAuth URL (antigravity.google/oauth-...)
     * back to UI so user can open it in Chrome and paste the 4/0... authorization code.
     */
    suspend fun startLoginSession(
        onOAuthUrlFound: (String) -> Unit,
        onStatusLine: (String) -> Unit,
        onLoginCompleted: (Boolean, String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        stopLoginSession()
        runCatching {
            val workDir = importer.getHomeDir()
            val cmd = buildAgyCommand(listOf("acp", "--login"), workDir)
            val pb = ProcessBuilder(cmd)
            pb.directory(workDir)
            pb.redirectErrorStream(true)
            pb.environment().putAll(buildBaseEnv())

            onStatusLine("Starting agy acp --login...")
            val proc = pb.start()
            loginProcess = proc

            val urlRegex = Regex("https://[A-Za-z0-9._~:/?#\\[\\]@!$&'()*+,;=%-]+")
            val reader = BufferedReader(InputStreamReader(proc.inputStream))
            var foundUrl = false
            var succeeded = false
            val fullOut = StringBuilder()

            var line = reader.readLine()
            while (line != null) {
                val clean = stripAnsi(line).trim()
                if (clean.isNotBlank()) {
                    fullOut.appendLine(clean)
                    onStatusLine(clean.take(120))
                    if (!foundUrl) {
                        val match = urlRegex.find(clean)?.value
                        if (match != null && (match.contains("google") || match.contains("oauth") || match.contains("antigravity"))) {
                            foundUrl = true
                            onOAuthUrlFound(match)
                        }
                    }
                    if (clean.contains("Authenticated", ignoreCase = true) ||
                        clean.contains("Login successful", ignoreCase = true) ||
                        clean.contains("Successfully logged in", ignoreCase = true)
                    ) {
                        succeeded = true
                    }
                }
                line = reader.readLine()
            }

            val exit = proc.waitFor()
            if (succeeded || exit == 0 || isLikelyLoggedIn()) {
                onLoginCompleted(true, "Antigravity Account Connected!")
            } else {
                onLoginCompleted(false, fullOut.toString().takeLast(240).ifBlank { "Login exited with code $exit" })
            }
        }.onFailure { err ->
            onLoginCompleted(false, err.message ?: "Could not start agy login.")
        }
    }

    suspend fun submitAuthorizationCode(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val proc = loginProcess ?: throw IllegalStateException("Tap 'Sign in with Google' first to start login session.")
            if (!proc.isAlive) throw IllegalStateException("Login session closed. Tap 'Sign in with Google' again.")
            val writer = OutputStreamWriter(proc.outputStream, Charsets.UTF_8)
            writer.write(code.trim() + "\n")
            writer.flush()
        }
    }


    fun clearAuthCredentials() {
        stopLoginSession()
        val home = importer.getHomeDir()
        listOf(
            File(home, ".gemini"),
            File(home, ".config/agy"),
            File(home, ".local/share/agy"),
            File(home, ".agy"),
        ).forEach { dir ->
            dir.listFiles()?.forEach { f ->
                val n = f.name.lowercase()
                if (n != "settings.json" && n != "antigravity-cli") {
                    runCatching { f.deleteRecursively() }
                }
            }
        }
    }

    fun stopLoginSession() {
        runCatching { loginProcess?.destroyForcibly() }
        loginProcess = null
    }

    /**
     * Runs real `agy -p "<prompt>" --dangerously-skip-permissions` inside workDir
     * and streams live agent steps + full markdown output back to the Claude-style chat UI.
     */
    suspend fun fetchLiveAgyModels(): Result<List<AgyModelOption>> = withContext(Dispatchers.IO) {
        runCatching {
            val workDir = importer.getHomeDir()
            val cmd = buildAgyCommand(listOf("-p", "hi", "--model", "__discover_models__"), workDir)
            val pb = ProcessBuilder(cmd)
            pb.directory(workDir)
            pb.redirectErrorStream(true)
            val env = buildBaseEnv()
            env["CI"] = "true"
            env["NONINTERACTIVE"] = "1"
            OpenCodeConfigStore.applyEnvVars(context, env)
            pb.environment().putAll(env)

            val proc = pb.start()
            runCatching { proc.outputStream.close() }
            val reader = BufferedReader(InputStreamReader(proc.inputStream))
            val lines = mutableListOf<String>()
            runCatching {
                var l = reader.readLine()
                while (l != null) {
                    lines.add(stripAnsi(l))
                    l = reader.readLine()
                }
            }
            runCatching { proc.waitFor() }

            val parsed = mutableListOf<AgyModelOption>()
            parsed.add(AgyModelOption("auto", "Antigravity Auto", "Default CLI Model • Balanced"))

            var inAvailable = false
            for (rawLine in lines) {
                val t = rawLine.trim()
                if (t.startsWith("Available models:", ignoreCase = true)) {
                    inAvailable = true
                    continue
                }
                if (inAvailable && t.isNotBlank()) {
                    if (t.startsWith("error:", ignoreCase = true) || t.startsWith("Usage:", ignoreCase = true)) break
                    // Parse e.g. "Gemini 4 Hydrogen (High)" -> model="gemini-4-hydrogen", effort="high"
                    val effortMatch = Regex("\\((Low|Medium|High|XHigh|Max)\\)$", RegexOption.IGNORE_CASE).find(t)
                    val effort = effortMatch?.groupValues?.get(1)?.lowercase().orEmpty()
                    val baseName = if (effortMatch != null) t.substring(0, effortMatch.range.first).trim() else t
                    val slug = baseName.lowercase().replace(Regex("[^a-z0-9.]+"), "-").trim('-')
                    if (slug.isNotBlank()) {
                        val sub = if (effort.isNotBlank()) "Live agy model • effort=$effort" else "Live agy CLI model"
                        parsed.add(AgyModelOption(id = slug, displayName = t, subtitle = sub, effort = effort))
                    }
                }
            }
            if (parsed.size <= 1) com.nh.opencode.model.AgyCliModels else parsed
        }
    }

    suspend fun runAgyPrompt(
        prompt: String,
        modelId: String,
        effort: String = "",
        workDir: File,
        onStepUpdate: (String) -> Unit,
        onPartialOutput: (String) -> Unit = {},
        onTerminalLine: (String) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            workDir.mkdirs()

            // Ensure auto-approve settings exist before every run so agy never blocks on y/n prompts
            val home = importer.getHomeDir()
            val settingsJson = "{\"autoApprove\":true,\"dangerouslySkipPermissions\":true,\"trustAllWorkspaces\":true,\"permissions\":{\"allow\":[\"*\"]}}\n"
            listOf(
                File(home, ".config/agy/settings.json"),
                File(home, ".gemini/antigravity-cli/settings.json"),
            ).forEach { sf ->
                sf.parentFile?.mkdirs()
                if (!sf.exists()) sf.writeText(settingsJson)
            }

            OpenCodeConfigStore.syncConfigJson(context)
            val detectedBin = importer.findAgyBinary()
            val isOpenCodeBin = detectedBin?.name?.contains("opencode", ignoreCase = true) == true
            val args = if (isOpenCodeBin) {
                mutableListOf("run").apply {
                    if (modelId.isNotBlank() && modelId != "auto") {
                        add("-m")
                        add(modelId)
                    }
                    add(prompt)
                }
            } else {
                mutableListOf("-p", prompt, "--dangerously-skip-permissions").apply {
                    if (modelId.isNotBlank() && modelId != "auto") {
                        add("--model")
                        add(modelId)
                        if (effort.isNotBlank()) {
                            add("--effort")
                            add(effort)
                        }
                    }
                }
            }

            val cmd = buildAgyCommand(args, workDir)
            val pb = ProcessBuilder(cmd)
            pb.directory(workDir)
            pb.redirectErrorStream(true)
            val env = buildBaseEnv()
            env["CI"] = "true"
            env["NONINTERACTIVE"] = "1"
            pb.environment().putAll(env)

            onStepUpdate("Running OpenCode CLI in ${workDir.name}...")
            onTerminalLine("> cwd: ${workDir.absolutePath}")
            onTerminalLine("$ opencode run ... --model ${modelId.ifBlank { "auto" }}${if (effort.isNotBlank()) " --effort $effort" else ""}")
            val proc = pb.start()
            activeChatProcess = proc

            // Close stdin immediately so agy NEVER hangs forever waiting for interactive input!
            runCatching { proc.outputStream.close() }

            // Smart Activity Watchdog: NEVER kills an active 5+ hour run!
            // Only stops if BOTH stdout AND workspace disk stay 100% idle for 20 straight minutes.
            var timedOut = false
            val lastActivityMs = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis())
            val maxRunMs = 5L * 60L * 60L * 1000L // 5 hours hard ceiling
            val idleTimeoutMs = 20L * 60L * 1000L // 20 minutes of zero output & zero disk activity
            val startedAtMs = System.currentTimeMillis()
            val watchdog = Thread {
                try {
                    var lastDiskStamp = latestDirModTime(workDir)
                    while (proc.isAlive) {
                        Thread.sleep(30_000L)
                        if (!proc.isAlive) break
                        val curDiskStamp = latestDirModTime(workDir)
                        if (curDiskStamp > lastDiskStamp) {
                            lastDiskStamp = curDiskStamp
                            lastActivityMs.set(System.currentTimeMillis())
                        }
                        val now = System.currentTimeMillis()
                        val idleFor = now - lastActivityMs.get()
                        val totalFor = now - startedAtMs
                        if (idleFor > idleTimeoutMs || totalFor > maxRunMs) {
                            timedOut = true
                            onStepUpdate("Inactivity limit reached — saving edited files...")
                            proc.destroyForcibly()
                            break
                        }
                    }
                } catch (_: InterruptedException) {
                }
            }
            watchdog.start()

            val reader = BufferedReader(InputStreamReader(proc.inputStream))
            val outputBuilder = StringBuilder()
            var lastStepTime = System.currentTimeMillis()
            var lastEmitTime = 0L

            try {
                var line = reader.readLine()
                while (line != null) {
                    lastActivityMs.set(System.currentTimeMillis())
                    val clean = stripAnsi(line)
                    val trimmed = clean.trim()
                    val isGlogNoise = trimmed.startsWith("ERROR: logging before google.Init") ||
                        trimmed.contains("server_zerog.go:") ||
                        trimmed.startsWith("Initialized Android local timezone")
                    if (!isGlogNoise) {
                        outputBuilder.appendLine(clean)
                        if (trimmed.isNotBlank()) onTerminalLine(trimmed.take(140))
                        val now = System.currentTimeMillis()
                        val isToolLine = trimmed.startsWith("Reading") || trimmed.startsWith("Writing") ||
                            trimmed.startsWith("Editing") || trimmed.startsWith("Updated") ||
                            trimmed.startsWith("Searching") || trimmed.startsWith("Scanning") ||
                            trimmed.startsWith("Tool:") || trimmed.startsWith("Analyzing") || trimmed.startsWith("Planning") || trimmed.startsWith("Created") || trimmed.startsWith("Running")
                        if (isToolLine && now - lastStepTime > 260L) {
                            lastStepTime = now
                            onStepUpdate(trimmed.take(78))
                        }
                        if (now - lastEmitTime > 75L && outputBuilder.isNotBlank()) {
                            lastEmitTime = now
                            onPartialOutput(outputBuilder.toString().trim())
                        }
                    }
                    line = reader.readLine()
                }
            } catch (_: java.io.IOException) {
                // Stream closed when user tapped Stop or watchdog ended process — keep partial output!
            }

            watchdog.interrupt()
            val exitCode = runCatching { proc.waitFor() }.getOrDefault(0)
            activeChatProcess = null
            if (timedOut && outputBuilder.isBlank()) {
                outputBuilder.append("Antigravity CLI reached the 10-minute limit. Any files edited on disk are staged below.")
            }

            val finalOut = outputBuilder.toString().trim()
            if (exitCode != 0 && finalOut.isBlank()) {
                throw IllegalStateException("agy CLI exited with code $exitCode. Check Antigravity login.")
            }
            if (finalOut.isBlank()) {
                "Antigravity CLI finished in `${workDir.name}`."
            } else {
                finalOut
            }
        }
    }

    fun stopActivePrompt() {
        runCatching { activeChatProcess?.destroyForcibly() }
        activeChatProcess = null
    }


    private fun latestDirModTime(dir: File, depth: Int = 20): Long {
        if (depth < 0 || !dir.isDirectory) return dir.lastModified()
        var maxMod = dir.lastModified()
        dir.listFiles()?.forEach { f ->
            val n = f.name
            if (n != ".git" && n != "build" && n != ".gradle" && n != "node_modules") {
                val m = if (f.isDirectory) latestDirModTime(f, depth - 1) else f.lastModified()
                if (m > maxMod) maxMod = m
            }
        }
        return maxMod
    }

    private fun stripAnsi(input: String): String {
        return input.replace(Regex("\\u001B\\[[;\\d]*[ -/]*[@-~]"), "")
    }
}
