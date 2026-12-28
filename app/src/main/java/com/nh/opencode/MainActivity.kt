package com.nh.opencode

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nh.opencode.core.FirebaseRealtimeManager
import com.nh.opencode.core.NhCreditVault
import com.nh.opencode.ui.components.InAppUpdateDialog
import com.nh.opencode.ui.components.OpenCodeTouchFieldOverlay
import com.nh.opencode.core.VaultStatus
import com.nh.opencode.runtime.AgentForegroundService
import com.nh.opencode.runtime.SystemBabyOverlay
import com.nh.opencode.ui.screens.MainScreen
import com.nh.opencode.ui.screens.ProtectionLockScreen
import com.nh.opencode.ui.theme.NHOpenCodeTheme
import com.nh.opencode.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AgentForegroundService.ensureChannels(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val initialStatus: VaultStatus = try {
            NhCreditVault.verifyLocalAndSync(this)
        } catch (t: Throwable) {
            VaultStatus(isAllowed = false, reason = "Security check error: ${t.message}")
        }

        FirebaseRealtimeManager.start(this)
        SystemBabyOverlay.isAppInForeground = true
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides this@MainActivity) {
                val liveStatus by NhCreditVault.vaultStatus.collectAsState()
                val runtimeBan by FirebaseRealtimeManager.runtimeBanReason.collectAsState()
                val updateCfg by FirebaseRealtimeManager.updateConfig.collectAsState()
                var updateDismissed by remember(updateCfg?.latestVersionCode) { mutableStateOf(false) }

                val effectiveStatus = when {
                    !initialStatus.isAllowed -> initialStatus
                    !liveStatus.isAllowed -> liveStatus
                    !runtimeBan.isNullOrBlank() -> VaultStatus(
                        isAllowed = false,
                        reason = runtimeBan.orEmpty(),
                        telegramUrl = NhCreditVault.getOfficialTelegramUrl(),
                    )
                    else -> liveStatus
                }

                if (!effectiveStatus.isAllowed) {
                    NHOpenCodeTheme(darkTheme = false) {
                        OpenCodeTouchFieldOverlay(isDark = false) {
                            ProtectionLockScreen(
                                reason = effectiveStatus.reason,
                                telegramUrl = effectiveStatus.telegramUrl,
                            )
                        }
                    }
                } else {
                    val vm: MainViewModel = viewModel()
                    val uiState by vm.uiState.collectAsState()
                    NHOpenCodeTheme(darkTheme = uiState.isDarkTheme) {
                        OpenCodeTouchFieldOverlay(isDark = uiState.isDarkTheme) {
                            MainScreen(viewModel = vm)
                            val activeUpdate = updateCfg
                            if (activeUpdate != null && (!updateDismissed || activeUpdate.forceUpdate)) {
                                InAppUpdateDialog(
                                    config = activeUpdate,
                                    onDismiss = { updateDismissed = true },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SystemBabyOverlay.isAppInForeground = true
        SystemBabyOverlay.hideImmediate()
    }

    override fun onPause() {
        SystemBabyOverlay.isAppInForeground = false
        super.onPause()
    }
}
