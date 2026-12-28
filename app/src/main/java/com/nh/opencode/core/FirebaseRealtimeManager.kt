package com.nh.opencode.core

import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.nh.opencode.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class AppUpdateConfig(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val apkDownloadUrl: String = "",
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false,
) {
    val isUpdateAvailable: Boolean
        get() = latestVersionCode > BuildConfig.VERSION_CODE && apkDownloadUrl.startsWith("http")
}

object FirebaseRealtimeManager {

    private const val PREFS = "nh_cai_vault_prefs"
    private const val KEY_INSTALL_ID = "install_id"

    private val _totalUsers = MutableStateFlow(0)
    val totalUsers: StateFlow<Int> = _totalUsers.asStateFlow()

    private val _onlineUsers = MutableStateFlow(0)
    val onlineUsers: StateFlow<Int> = _onlineUsers.asStateFlow()

    private val _updateConfig = MutableStateFlow<AppUpdateConfig?>(null)
    val updateConfig: StateFlow<AppUpdateConfig?> = _updateConfig.asStateFlow()

    private val _runtimeBanReason = MutableStateFlow<String?>(null)
    val runtimeBanReason: StateFlow<String?> = _runtimeBanReason.asStateFlow()

    @Volatile
    private var started = false

    @Volatile
    private var cachedInstallId: String = ""

    fun start(context: Context) {
        if (started) return
        started = true
        runCatching {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val installId = prefs.getString(KEY_INSTALL_ID, null) ?: UUID.randomUUID().toString().also {
                prefs.edit().putString(KEY_INSTALL_ID, it).apply()
            }
            cachedInstallId = installId

            val db = FirebaseDatabase.getInstance()
            val rootRef = db.getReference("nh_code_ai")
            val userRef = rootRef.child("users").child(installId)
            val connectedRef = db.getReference(".info/connected")

            // 1. Real-Time Online / Offline Presence via .info/connected + onDisconnect()
            connectedRef.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val connected = snapshot.getValue(Boolean::class.java) == true
                    if (connected) {
                        val onDisc = mapOf<String, Any>(
                            "isOnline" to false,
                            "lastSeen" to ServerValue.TIMESTAMP,
                        )
                        userRef.onDisconnect().updateChildren(onDisc)

                        val onlineUpdate = mapOf<String, Any>(
                            "installId" to installId,
                            "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}",
                            "androidVersion" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                            "appVersion" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            "isOnline" to true,
                            "lastSeen" to ServerValue.TIMESTAMP,
                        )
                        userRef.updateChildren(onlineUpdate)
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })

            // 2. Real-Time Per-User Ban / Unban Listener (instant runtime lock/unlock!)
            userRef.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val banned = snapshot.child("banned").getValue(Boolean::class.java) == true
                    val reason = snapshot.child("banReason").getValue(String::class.java)
                        ?.ifBlank { "Your device has been restricted by NH Developer." }
                        ?: "Your device has been restricted by NH Developer."
                    if (banned) {
                        _runtimeBanReason.value = reason
                    } else if (_runtimeBanReason.value?.startsWith("Maintenance:") != true) {
                        _runtimeBanReason.value = null
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })

            // 3. Live Total & Online User Count Listener
            rootRef.child("users").addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var total = 0
                    var online = 0
                    for (child in snapshot.children) {
                        total++
                        if (child.child("isOnline").getValue(Boolean::class.java) == true) online++
                    }
                    _totalUsers.value = total
                    _onlineUsers.value = online
                }
                override fun onCancelled(error: DatabaseError) {}
            })

            // 4. Live Global Maintenance & In-App Update Config Listener
            rootRef.child("config").addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val maint = snapshot.child("globalMaintenance").getValue(Boolean::class.java) == true
                    val maintMsg = snapshot.child("maintenanceMessage").getValue(String::class.java)
                        ?.ifBlank { "NH OpenCode is under maintenance. Please check back shortly." }
                        ?: "NH OpenCode is under maintenance. Please check back shortly."
                    if (maint) {
                        _runtimeBanReason.value = "Maintenance: $maintMsg"
                    } else if (_runtimeBanReason.value?.startsWith("Maintenance:") == true) {
                        _runtimeBanReason.value = null
                    }

                    val vCode = snapshot.child("latestVersionCode").getValue(Long::class.java)?.toInt() ?: 0
                    val vName = snapshot.child("latestVersionName").getValue(String::class.java).orEmpty()
                    val apkUrl = snapshot.child("apkDownloadUrl").getValue(String::class.java).orEmpty()
                    val notes = snapshot.child("releaseNotes").getValue(String::class.java).orEmpty()
                    val force = snapshot.child("forceUpdate").getValue(Boolean::class.java) == true
                    val cfg = AppUpdateConfig(vCode, vName, apkUrl, notes, force)
                    _updateConfig.value = if (cfg.isUpdateAvailable) cfg else null
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }
    }

    /**
     * Silently pushes Autopilot / Gradle / CLI failure diagnostics to Firebase RTDB
     * (/nh_code_ai/error_logs) so NH OpenCode Admin shows live errors with 1-tap Copy Log.
     */
    fun reportErrorLog(
        projectName: String,
        stage: String,
        attempt: Int,
        shortCause: String,
        errorLog: String,
    ) {
        if (errorLog.isBlank()) return
        runCatching {
            val db = FirebaseDatabase.getInstance()
            val ref = db.getReference("nh_code_ai").child("error_logs").push()
            val payload = mapOf<String, Any>(
                "installId" to cachedInstallId.ifBlank { "unknown" },
                "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}",
                "androidVersion" to "Android ${Build.VERSION.RELEASE}",
                "appVersion" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                "projectName" to projectName.ifBlank { "UnknownProject" },
                "stage" to stage.ifBlank { "FIXING" },
                "attempt" to attempt,
                "shortCause" to shortCause.ifBlank { "Build error" },
                "errorLog" to errorLog.take(7000),
                "timestamp" to ServerValue.TIMESTAMP,
            )
            ref.setValue(payload)
        }
    }
}
