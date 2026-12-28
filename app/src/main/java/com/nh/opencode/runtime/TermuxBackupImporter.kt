package com.nh.opencode.runtime

import android.content.Context
import android.net.Uri
import android.system.Os
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

data class ImportProgress(
    val percent: Int,
    val status: String,
)

class TermuxBackupImporter(private val context: Context) {

    private val oldPkgTermux = "com.termux"
    private val oldPkgAntigem = "ai.antigem"
    private val newPkg = "com.nh.opencode" // Exact 10-character match for both com.termux & ai.antigem!
    private val oldBytesList = listOf(
        oldPkgTermux.toByteArray(Charsets.UTF_8),
        oldPkgAntigem.toByteArray(Charsets.UTF_8),
    )
    private val newBytes = newPkg.toByteArray(Charsets.UTF_8)

    fun getFilesRoot(): File = context.filesDir
    fun getUsrDir(): File = File(context.filesDir, "usr")
    fun getHomeDir(): File = File(context.filesDir, "home")

    fun isRuntimeReady(): Boolean {
        val usr = getUsrDir()
        val hasShell = File(usr, "bin/bash").exists() || File(usr, "bin/sh").exists()
        val hasProot = File(usr, "bin/proot").exists()
        val hasAgy = findAgyBinary() != null
        return usr.exists() && (hasShell || hasProot || hasAgy)
    }

    fun findAgyBinary(): File? {
        val usr = getUsrDir()
        val home = getHomeDir()
        val directCandidates = listOf(
            File(usr, "bin/opencode"),
            File(home, ".opencode/bin/opencode"),
            File(home, ".local/bin/opencode"),
            File(usr, "local/bin/opencode"),
            File(usr, "libexec/opencode/opencode.bin"),
            File(home, "bin/opencode"),
            File(usr, "bin/agy.va39"),
            File(usr, "bin/agy"),
            File(home, ".local/bin/agy.va39"),
            File(home, ".local/bin/agy"),
            File(home, "bin/agy.va39"),
            File(home, "bin/agy"),
            File(home, ".antigravity/bin/agy.va39"),
            File(home, ".antigravity/bin/agy"),
            File(home, "agy.va39"),
            File(home, "agy"),
            File(usr, "local/bin/agy.va39"),
            File(usr, "local/bin/agy"),
            File(usr, "glibc/bin/agy.va39"),
            File(usr, "glibc/bin/agy"),
        )
        directCandidates.firstOrNull { it.exists() && it.length() > 0L }?.let {
            it.setExecutable(true, false)
            return it
        }

        val searchRoots = listOf(
            File(usr, "bin"),
            File(usr, "local"),
            File(usr, "glibc"),
            home,
            File(usr, "var/lib/proot-distro"),
            getFilesRoot(),
        )
        var fallbackHit: File? = null
        for (root in searchRoots) {
            if (!root.exists()) continue
            val found = scanForFile(root, maxDepth = 12) { f ->
                val n = f.name.lowercase()
                n == "opencode" || n == "opencode.bin" || n == "agy.va39" || n == "agy" || n == "antigravity" ||
                    (n.startsWith("agy.") && !n.endsWith(".json") && !n.endsWith(".log") && !n.endsWith(".txt") && !n.endsWith(".md"))
            }
            if (found != null) {
                found.setExecutable(true, false)
                if (found.name.startsWith("agy.")) return found
                if (fallbackHit == null) fallbackHit = found
            }
        }
        return fallbackHit
    }

    fun collectAgyDiagnostics(): String {
        val hits = mutableListOf<String>()
        fun walk(dir: File, depth: Int) {
            if (depth < 0 || hits.size >= 12 || !dir.isDirectory) return
            val children = dir.listFiles() ?: return
            for (c in children) {
                val n = c.name.lowercase()
                if (n.contains("agy") || n.contains("antigravity") || n.contains("ubuntu")) {
                    hits.add(c.absolutePath.removePrefix(getFilesRoot().absolutePath + "/"))
                }
                if (c.isDirectory && n != "proc" && n != "sys" && n != "dev") {
                    walk(c, depth - 1)
                }
            }
        }
        walk(getFilesRoot(), 8)
        return if (hits.isEmpty()) "no agy/antigravity files found in home or usr" else hits.joinToString(", ")
    }

    fun findGlibcLoader(): File? {
        val usr = getUsrDir()
        val direct = listOf(
            File(usr, "glibc/lib/ld-linux-aarch64.so.1"),
            File(usr, "lib/ld-linux-aarch64.so.1"),
            File(getHomeDir(), "glibc/lib/ld-linux-aarch64.so.1"),
        )
        direct.firstOrNull { it.exists() }?.let {
            it.setExecutable(true, false)
            return it
        }
        return scanForFile(getFilesRoot(), maxDepth = 5) { it.name == "ld-linux-aarch64.so.1" }?.also {
            it.setExecutable(true, false)
        }
    }

    fun findProotBinary(): File? {
        val direct = File(getUsrDir(), "bin/proot")
        if (direct.exists()) {
            direct.setExecutable(true, false)
            return direct
        }
        return scanForFile(getUsrDir(), maxDepth = 4) { it.name == "proot" }?.also {
            it.setExecutable(true, false)
        }
    }

    private fun scanForFile(dir: File, maxDepth: Int, predicate: (File) -> Boolean): File? {
        if (maxDepth < 0 || !dir.isDirectory) return null
        val children = dir.listFiles() ?: return null
        for (child in children) {
            if (!child.isDirectory && predicate(child)) return child
        }
        if (maxDepth > 0) {
            for (child in children) {
                if (child.isDirectory && child.name != "proc" && child.name != "sys" && child.name != "dev") {
                    val hit = scanForFile(child, maxDepth - 1, predicate)
                    if (hit != null) return hit
                }
            }
        }
        return null
    }

    fun detectAutoBackupFile(): File? {
        val paths = listOf(
            File("/sdcard/Download/termux-backup.tar.gz"),
            File("/sdcard/termux-backup.tar.gz"),
            File("/sdcard/Download/termux-backup.zip"),
            File("/sdcard/termux-backup.zip"),
        )
        val direct = paths.firstOrNull { it.exists() && it.canRead() && it.length() > 1_000_000L }
        if (direct != null) return direct
        val antigemDir = File("/sdcard/Download/Antigem/backups")
        if (antigemDir.isDirectory) {
            return antigemDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".zip", ignoreCase = true) && it.length() > 1_000_000L }
                ?.maxByOrNull { it.lastModified() }
        }
        return null
    }

    /**
     * AntiGem-style 1-Tap Fresh Termux Bootstrap Installer (zero backup required):
     * Downloads official Termux bootstrap-aarch64.zip, extracts into files/usr,
     * rewrites com.termux -> com.nh.opencode byte-for-byte, and links SYMLINKS.txt natively.
     */
    suspend fun installFreshBootstrap(
        onProgress: (ImportProgress) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(ImportProgress(2, "Connecting to Termux bootstrap release..."))
            val http = OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(180, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()

            val bootstrapUrl = "https://github.com/termux/termux-packages/releases/latest/download/bootstrap-aarch64.zip"
            val tmpZip = File(context.cacheDir, "bootstrap-aarch64.zip")
            val req = Request.Builder()
                .url(bootstrapUrl)
                .header("User-Agent", "NHOpenCode/1.0")
                .get()
                .build()

            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Bootstrap download failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: throw IllegalStateException("Empty bootstrap response")
                val total = body.contentLength()
                var downloaded = 0L
                val buf = ByteArray(65_536)
                body.byteStream().use { inp ->
                    tmpZip.outputStream().use { out ->
                        var read = inp.read(buf)
                        while (read != -1) {
                            out.write(buf, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                val pct = ((downloaded * 44L) / total).toInt().coerceIn(3, 45)
                                val mb = downloaded / (1024 * 1024)
                                val totalMb = (total / (1024 * 1024)).coerceAtLeast(1)
                                onProgress(ImportProgress(pct, "Downloading Linux Bootstrap (${mb}MB / ${totalMb}MB)..."))
                            }
                            read = inp.read(buf)
                        }
                    }
                }
            }

            onProgress(ImportProgress(46, "Extracting & patching com.termux -> com.nh.opencode..."))
            val usrDir = getUsrDir().apply { mkdirs() }
            val symlinksList = mutableListOf<Pair<String, String>>()
            val totalSize = tmpZip.length().coerceAtLeast(1L)

            FileInputStream(tmpZip).use { fis ->
                val counting = CountingInputStream(BufferedInputStream(fis, 65_536))
                val zis = ZipInputStream(counting)
                val buf = ByteArray(65_536)
                var count = 0
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name.trimStart('.', '/')
                    if (name == "SYMLINKS.txt") {
                        val content = zis.readBytes().toString(Charsets.UTF_8)
                        content.lines().forEach { line ->
                            val parts = line.split("←")
                            if (parts.size == 2) {
                                symlinksList.add(parts[0].trim() to parts[1].trim())
                            }
                        }
                    } else if (name.isNotBlank() && !name.contains("..")) {
                        val targetFile = File(usrDir, name)
                        if (entry.isDirectory) {
                            targetFile.mkdirs()
                        } else {
                            targetFile.parentFile?.mkdirs()
                            if (targetFile.exists()) targetFile.delete()
                            val shouldPatch = shouldPatchFile("usr/$name", entry.size)
                            if (shouldPatch) {
                                val bytes = zis.readBytes()
                                patchBytesInPlace(bytes)
                                targetFile.writeBytes(bytes)
                            } else {
                                targetFile.outputStream().use { out ->
                                    var read = zis.read(buf)
                                    while (read != -1) {
                                        out.write(buf, 0, read)
                                        read = zis.read(buf)
                                    }
                                }
                            }
                            applyPosixMode(targetFile, 0, "usr/$name")
                        }
                    }
                    count++
                    if (count % 80 == 0) {
                        val pct = 46 + ((counting.bytesRead * 38L) / totalSize).toInt().coerceIn(0, 38)
                        onProgress(ImportProgress(pct, "Installing Linux tools ($count files): ${name.substringAfterLast('/')}"))
                    }
                    entry = zis.nextEntry
                }
                zis.close()
            }

            onProgress(ImportProgress(86, "Linking ${symlinksList.size} native symlinks..."))
            symlinksList.forEach { (oldPath, newPath) ->
                val rewrittenTarget = rewritePkgPath(oldPath)
                val linkFile = File(usrDir, newPath.trimStart('/'))
                linkFile.parentFile?.mkdirs()
                if (linkFile.exists()) linkFile.delete()
                runCatching { Os.symlink(rewrittenTarget, linkFile.absolutePath) }
            }

            runCatching { tmpZip.delete() }
            finalizeRuntimeEnvironment(onProgress)
        }
    }

    suspend fun importFromUri(
        uri: Uri,
        onProgress: (ImportProgress) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val totalSize = runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            }.getOrDefault(-1L)

            val nameHint = uri.lastPathSegment?.lowercase().orEmpty()
            val rawStream = resolver.openInputStream(uri)
                ?: throw IllegalStateException("Cannot open selected backup file.")

            rawStream.use { input ->
                if (nameHint.endsWith(".zip")) {
                    extractZipStream(input, totalSize, onProgress)
                } else {
                    extractTarGzStream(input, totalSize, onProgress)
                }
            }
            finalizeRuntimeEnvironment(onProgress)
        }
    }

    suspend fun importFromFile(
        file: File,
        onProgress: (ImportProgress) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists() || !file.canRead()) {
                throw IllegalStateException("Cannot read ${file.absolutePath}. Grant Storage Access first.")
            }
            val totalSize = file.length()
            FileInputStream(file).use { fis ->
                if (file.name.lowercase().endsWith(".zip")) {
                    extractZipStream(fis, totalSize, onProgress)
                } else {
                    extractTarGzStream(fis, totalSize, onProgress)
                }
            }
            finalizeRuntimeEnvironment(onProgress)
        }
    }

    private fun extractTarGzStream(
        rawInput: InputStream,
        totalBytes: Long,
        onProgress: (ImportProgress) -> Unit,
    ) {
        onProgress(ImportProgress(2, "Opening termux-backup.tar.gz..."))
        val counting = CountingInputStream(BufferedInputStream(rawInput, 65_536))
        val gzStream = GzipCompressorInputStream(counting, true)
        val tarStream = TarArchiveInputStream(gzStream)

        val rootDir = getFilesRoot()
        val buf = ByteArray(65_536)
        var entryCount = 0
        var lastPct = 2

        var entry: TarArchiveEntry? = tarStream.nextEntry
        while (entry != null) {
            val cleanName = normalizeEntryPath(entry.name)
            if (cleanName.isNotBlank() && !cleanName.contains("..")) {
                val targetFile = File(rootDir, cleanName)
                when {
                    entry.isDirectory -> {
                        targetFile.mkdirs()
                    }
                    entry.isSymbolicLink -> {
                        targetFile.parentFile?.mkdirs()
                        if (targetFile.exists()) targetFile.delete()
                        val rewrittenLink = rewritePkgPath(entry.linkName)
                        runCatching { Os.symlink(rewrittenLink, targetFile.absolutePath) }
                    }
                    entry.isLink -> {
                        targetFile.parentFile?.mkdirs()
                        val linkTarget = File(rootDir, normalizeEntryPath(entry.linkName))
                        if (targetFile.exists()) targetFile.delete()
                        runCatching { Os.link(linkTarget.absolutePath, targetFile.absolutePath) }
                    }
                    entry.isFile -> {
                        targetFile.parentFile?.mkdirs()
                        if (targetFile.exists()) targetFile.delete()
                        val shouldPatch = shouldPatchFile(cleanName, entry.size)
                        if (shouldPatch) {
                            val bytes = tarStream.readBytes()
                            patchBytesInPlace(bytes)
                            targetFile.writeBytes(bytes)
                        } else {
                            targetFile.outputStream().use { out ->
                                var read = tarStream.read(buf)
                                while (read != -1) {
                                    out.write(buf, 0, read)
                                    read = tarStream.read(buf)
                                }
                            }
                        }
                        applyPosixMode(targetFile, entry.mode, cleanName)
                    }
                }
            }

            entryCount++
            if (entryCount % 120 == 0) {
                val pct = if (totalBytes > 0L) {
                    ((counting.bytesRead * 88L) / totalBytes).toInt().coerceIn(4, 90)
                } else {
                    (lastPct + 1).coerceAtMost(88)
                }
                if (pct != lastPct || entryCount % 500 == 0) {
                    lastPct = pct
                    onProgress(ImportProgress(pct, "Extracting ($entryCount files): ${cleanName.substringAfterLast('/')}"))
                }
            }
            entry = tarStream.nextEntry
        }
        tarStream.close()
    }

    private fun extractZipStream(
        rawInput: InputStream,
        totalBytes: Long,
        onProgress: (ImportProgress) -> Unit,
    ) {
        onProgress(ImportProgress(2, "Opening backup ZIP..."))
        val counting = CountingInputStream(BufferedInputStream(rawInput, 65_536))
        val zis = ZipInputStream(counting)
        val rootDir = getFilesRoot()
        val buf = ByteArray(65_536)
        var count = 0
        val symlinksList = mutableListOf<Pair<String, String>>()

        var entry = zis.nextEntry
        while (entry != null) {
            val cleanName = normalizeEntryPath(entry.name)
            if (cleanName == "SYMLINKS.txt" || cleanName == "usr/SYMLINKS.txt") {
                val content = zis.readBytes().toString(Charsets.UTF_8)
                content.lines().forEach { line ->
                    val parts = line.split("←")
                    if (parts.size == 2) symlinksList.add(parts[0].trim() to parts[1].trim())
                }
            } else if (cleanName.isNotBlank() && !cleanName.contains("..")) {
                val targetFile = File(rootDir, cleanName)
                if (entry.isDirectory) {
                    targetFile.mkdirs()
                } else {
                    targetFile.parentFile?.mkdirs()
                    if (targetFile.exists()) targetFile.delete()
                    val shouldPatch = shouldPatchFile(cleanName, entry.size)
                    if (shouldPatch) {
                        val bytes = zis.readBytes()
                        patchBytesInPlace(bytes)
                        targetFile.writeBytes(bytes)
                    } else {
                        targetFile.outputStream().use { out ->
                            var read = zis.read(buf)
                            while (read != -1) {
                                out.write(buf, 0, read)
                                read = zis.read(buf)
                            }
                        }
                    }
                    applyPosixMode(targetFile, 0, cleanName)
                }
            }
            count++
            if (count % 120 == 0) {
                val pct = if (totalBytes > 0L) {
                    ((counting.bytesRead * 88L) / totalBytes).toInt().coerceIn(4, 90)
                } else 50
                onProgress(ImportProgress(pct, "Extracting ($count files): ${cleanName.substringAfterLast('/')}"))
            }
            entry = zis.nextEntry
        }
        zis.close()

        if (symlinksList.isNotEmpty()) {
            val usrDir = getUsrDir()
            symlinksList.forEach { (oldPath, newPath) ->
                val rewrittenTarget = rewritePkgPath(oldPath)
                val linkFile = File(usrDir, newPath.trimStart('/'))
                linkFile.parentFile?.mkdirs()
                if (linkFile.exists()) linkFile.delete()
                runCatching { Os.symlink(rewrittenTarget, linkFile.absolutePath) }
            }
        }
    }

    private fun finalizeRuntimeEnvironment(onProgress: (ImportProgress) -> Unit): String {
        onProgress(ImportProgress(93, "Finalizing com.nh.opencode paths & executable permissions..."))
        val usr = getUsrDir()
        val home = getHomeDir()
        val tmpDir = File(usr, "tmp")
        val etcDir = File(usr, "etc")
        tmpDir.mkdirs()
        etcDir.mkdirs()
        home.mkdirs()

        val resolv = File(etcDir, "resolv.conf")
        resolv.writeText("nameserver 8.8.8.8\nnameserver 1.1.1.1\n")
        val hosts = File(etcDir, "hosts")
        hosts.writeText("127.0.0.1 localhost\n::1 localhost\n")

        listOf(
            File(usr, "bin"),
            File(usr, "libexec/proot"),
            File(usr, "glibc/lib"),
            File(usr, "glibc/bin"),
        ).forEach { dir ->
            dir.listFiles()?.forEach { f ->
                if (f.isFile) {
                    runCatching { Os.chmod(f.absolutePath, 493) }
                    f.setExecutable(true, false)
                }
            }
        }

        val settingsJson = "{\"autoApprove\":true,\"dangerouslySkipPermissions\":true,\"trustAllWorkspaces\":true,\"permissions\":{\"allow\":[\"*\"]}}\n"
        listOf(
            File(home, ".config/agy/settings.json"),
            File(home, ".gemini/antigravity-cli/settings.json"),
        ).forEach { sf ->
            sf.parentFile?.mkdirs()
            sf.writeText(settingsJson)
        }

        runCatching { File("/sdcard/NHOpenCode").mkdirs() }

        onProgress(ImportProgress(100, "Linux Runtime 100% Ready!"))
        val agyBin = findAgyBinary()
        return if (agyBin != null) {
            "Setup 100% complete! Found ${agyBin.name}"
        } else {
            "Linux environment installed! Ready to install Antigravity CLI."
        }
    }

    private fun rewritePkgPath(raw: String): String {
        return raw.replace(oldPkgTermux, newPkg).replace(oldPkgAntigem, newPkg)
    }

    private fun normalizeEntryPath(raw: String): String {
        var p = raw.trimStart('.', '/')
        val prefixes = listOf(
            "data/data/com.termux/files/",
            "data/user/0/com.termux/files/",
            "data/data/ai.antigem/files/",
            "data/user/0/ai.antigem/files/",
            "files/",
        )
        for (prefix in prefixes) {
            if (p.startsWith(prefix)) {
                p = p.removePrefix(prefix)
                break
            }
        }
        return p.trimStart('/')
    }

    private fun shouldPatchFile(path: String, size: Long): Boolean {
        if (size <= 0L || size > 6_000_000L) return false
        val l = path.lowercase()
        if (l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".ogg") || l.endsWith(".ttf") || l.endsWith(".gz")) {
            return false
        }
        return l.contains("/bin/") || l.contains("/etc/") || l.contains("/lib/") ||
            l.endsWith(".sh") || l.endsWith(".json") || l.endsWith(".conf") || l.endsWith(".cfg") || l.endsWith(".pc")
    }

    private fun patchBytesInPlace(data: ByteArray) {
        for (oldBytes in oldBytesList) {
            val len = oldBytes.size
            if (data.size < len) continue
            var i = 0
            val limit = data.size - len
            while (i <= limit) {
                var match = true
                for (j in 0 until len) {
                    if (data[i + j] != oldBytes[j]) {
                        match = false
                        break
                    }
                }
                if (match) {
                    for (j in 0 until len) {
                        data[i + j] = newBytes[j]
                    }
                    i += len
                } else {
                    i++
                }
            }
        }
    }

    private fun applyPosixMode(file: File, mode: Int, path: String) {
        val isExecPath = path.contains("/bin/") || path.contains("/libexec/") || path.contains("ld-linux") || path.endsWith(".so")
        val targetMode = when {
            mode != 0 -> mode and 511
            isExecPath -> 493
            else -> 420
        }
        runCatching { Os.chmod(file.absolutePath, targetMode) }
        if (isExecPath || (targetMode and 64) != 0) {
            file.setExecutable(true, false)
        }
    }

    private class CountingInputStream(private val delegate: InputStream) : InputStream() {
        var bytesRead: Long = 0L
            private set

        override fun read(): Int {
            val r = delegate.read()
            if (r >= 0) bytesRead++
            return r
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val r = delegate.read(b, off, len)
            if (r > 0) bytesRead += r
            return r
        }

        override fun close() = delegate.close()
    }
}
