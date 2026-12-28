package com.nh.opencode.runtime

import android.content.Context
import org.json.JSONObject
import java.io.File

data class OpenCodeProviderConfig(
    val activeProvider: String = "free", // free, openrouter, gemini, groq, anthropic, openai
    val apiKey: String = "",
    val customBaseUrl: String = "",
    val localServerPort: Int = 4096,
)

object OpenCodeConfigStore {
    private const val PREFS_NAME = "nh_opencode_providers"
    private const val KEY_PROVIDER = "active_provider"
    private const val KEY_API_KEY = "provider_api_key"
    private const val KEY_CUSTOM_URL = "custom_base_url"
    private const val KEY_SERVER_PORT = "local_server_port"

    @Volatile
    private var localServerProcess: Process? = null

    fun load(context: Context): OpenCodeProviderConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return OpenCodeProviderConfig(
            activeProvider = prefs.getString(KEY_PROVIDER, "free") ?: "free",
            apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
            customBaseUrl = prefs.getString(KEY_CUSTOM_URL, "") ?: "",
            localServerPort = prefs.getInt(KEY_SERVER_PORT, 4096),
        )
    }

    fun save(context: Context, config: OpenCodeProviderConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_PROVIDER, config.activeProvider)
            .putString(KEY_API_KEY, config.apiKey.trim())
            .putString(KEY_CUSTOM_URL, config.customBaseUrl.trim())
            .putInt(KEY_SERVER_PORT, config.localServerPort)
            .apply()
        syncConfigJson(context, config)
    }

    fun applyEnvVars(context: Context, env: MutableMap<String, String>) {
        val cfg = load(context)
        val key = cfg.apiKey.trim()
        if (key.isNotEmpty()) {
            when (cfg.activeProvider) {
                "openrouter" -> env["OPENROUTER_API_KEY"] = key
                "gemini" -> {
                    env["GEMINI_API_KEY"] = key
                    env["GOOGLE_GENERATIVE_AI_API_KEY"] = key
                }
                "groq" -> env["GROQ_API_KEY"] = key
                "anthropic" -> env["ANTHROPIC_API_KEY"] = key
                "openai" -> env["OPENAI_API_KEY"] = key
            }
        }
        env["OPENCODE_AUTO_APPROVE"] = "1"
    }

    fun syncConfigJson(context: Context, cfg: OpenCodeProviderConfig = load(context)) {
        runCatching {
            val home = File(context.filesDir, "home")
            val cfgDir = File(home, ".config/opencode")
            cfgDir.mkdirs()
            val root = JSONObject()
            root.put("\$schema", "https://opencode.ai/config.json")
            root.put("permission", JSONObject().put("edit", "allow").put("bash", "allow"))
            if (cfg.customBaseUrl.isNotBlank() && cfg.apiKey.isNotBlank()) {
                val customProvider = JSONObject()
                    .put("options", JSONObject().put("baseURL", cfg.customBaseUrl.trim()).put("apiKey", cfg.apiKey.trim()))
                root.put("provider", JSONObject().put("custom", customProvider))
            }
            File(cfgDir, "opencode.json").writeText(root.toString(2), Charsets.UTF_8)
        }
    }

    fun isLocalServerRunning(): Boolean = localServerProcess?.isAlive == true

    fun startLocalServer(context: Context, port: Int = 4096): Result<String> = runCatching {
        if (isLocalServerRunning()) return@runCatching "http://127.0.0.1:$port"
        val root = context.filesDir.absolutePath
        val usr = "$root/usr"
        val home = "$root/home"
        val tmp = "$usr/tmp"
        File(tmp).mkdirs()
        File(home).mkdirs()
        syncConfigJson(context)

        val bridge = AntigravityCliBridge(context)
        val cmd = bridge.buildAgyCommand(
            listOf("serve", "--port", port.toString(), "--hostname", "127.0.0.1"),
            File(home),
        )
        val pb = ProcessBuilder(cmd)
        pb.directory(File(home))
        pb.redirectErrorStream(true)
        val env = pb.environment()
        env["HOME"] = home
        env["PREFIX"] = usr
        env["TMPDIR"] = tmp
        env["PATH"] = "$home/.opencode/bin:$home/.local/bin:$usr/bin:$usr/local/bin:/system/bin"
        env["LD_LIBRARY_PATH"] = "$usr/lib"
        applyEnvVars(context, env)
        localServerProcess = pb.start()
        "http://127.0.0.1:$port"
    }

    fun stopLocalServer() {
        runCatching { localServerProcess?.destroyForcibly() }
        localServerProcess = null
    }
}
