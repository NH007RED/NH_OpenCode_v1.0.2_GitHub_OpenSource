package com.nh.opencode.util

import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

data class ApkXRayReport(
    val fileName: String,
    val totalBytes: Long,
    val dexBytes: Long,
    val nativeLibBytes: Long,
    val assetsBytes: Long,
    val resourcesBytes: Long,
    val otherBytes: Long,
    val entryCount: Int,
    val abis: List<String>,
    val topLargestEntries: List<Pair<String, Long>>,
    val hasSigningBlock: Boolean,
)

/**
 * Real on-device APK X-Ray Size & Structure Inspector using java.util.zip.ZipFile.
 * Shows exact breakdown of DEX, Native .so libs, Assets, Resources, ABIs, and Top 5 Largest Files.
 */
object ApkXRayInspector {

    fun inspect(apkFile: File): Result<ApkXRayReport> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0L) { "APK file not found." }
        var dex = 0L
        var nativeLibs = 0L
        var assets = 0L
        var resources = 0L
        var other = 0L
        var count = 0
        val abiSet = linkedSetOf<String>()
        val entriesList = mutableListOf<Pair<String, Long>>()
        var hasMetaInfCert = false

        ZipFile(apkFile).use { zip ->
            val en = zip.entries()
            while (en.hasMoreElements()) {
                val e = en.nextElement()
                if (e.isDirectory) continue
                count++
                val sz = if (e.compressedSize > 0L) e.compressedSize else e.size.coerceAtLeast(0L)
                val name = e.name
                entriesList.add(name to sz)

                when {
                    name.endsWith(".dex", ignoreCase = true) -> dex += sz
                    name.startsWith("lib/") -> {
                        nativeLibs += sz
                        val parts = name.split("/")
                        if (parts.size >= 2) abiSet.add(parts[1])
                    }
                    name.startsWith("assets/") -> assets += sz
                    name.startsWith("res/") || name == "resources.arsc" || name == "AndroidManifest.xml" -> resources += sz
                    else -> {
                        other += sz
                        if (name.startsWith("META-INF/") && (name.endsWith(".RSA") || name.endsWith(".EC") || name.endsWith(".DSA") || name.endsWith(".SF"))) {
                            hasMetaInfCert = true
                        }
                    }
                }
            }
        }

        val top5 = entriesList.sortedByDescending { it.second }.take(5)
        ApkXRayReport(
            fileName = apkFile.name,
            totalBytes = apkFile.length(),
            dexBytes = dex,
            nativeLibBytes = nativeLibs,
            assetsBytes = assets,
            resourcesBytes = resources,
            otherBytes = other,
            entryCount = count,
            abis = abiSet.toList(),
            topLargestEntries = top5,
            hasSigningBlock = hasMetaInfCert,
        )
    }

    fun formatSize(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}
