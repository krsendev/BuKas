package com.bukas.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukas.app.reminder.NotificationHelper
import com.bukas.app.security.BiometricLockHelper
import com.bukas.app.ui.BukasApp
import com.bukas.app.ui.MainViewModel
import com.bukas.app.ui.components.AppIcons
import com.bukas.app.ui.components.BukasMascotAvatar
import com.bukas.app.ui.theme.BukasTheme
import com.bukas.app.ui.theme.BukasThemeDefaults
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val quickActionFlow = MutableStateFlow<String?>(null)
    private var isLockedState = mutableStateOf(false)
    private var backgroundedAtMs: Long = 0L
    private var promptInFlight = false

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional user choice */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)

        if (savedInstanceState == null &&
            BiometricLockHelper.isLockEnabledCached(this) &&
            BiometricLockHelper.canAuthenticate(this)
        ) {
            isLockedState.value = true
        }

        intent?.getStringExtra(EXTRA_QUICK_ACTION)?.let { action ->
            quickActionFlow.value = action
            intent.removeExtra(EXTRA_QUICK_ACTION)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val uiState by viewModel.state.collectAsStateWithLifecycle()
            val quickAction by quickActionFlow.collectAsStateWithLifecycle()
            val isLocked by isLockedState

            LaunchedEffect(uiState.dashboard.settings.privacyBlurEnabled, uiState.dashboard.settings.biometricLockEnabled) {
                val secure = uiState.dashboard.settings.privacyBlurEnabled ||
                    uiState.dashboard.settings.biometricLockEnabled
                if (secure) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(isLocked) {
                if (isLocked && !promptInFlight) {
                    triggerUnlock()
                }
            }

            if (isLocked) {
                BukasTheme(themeMode = uiState.dashboard.settings.themeMode) {
                    val ext = BukasThemeDefaults.colors
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        BukasMascotAvatar(size = 84.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "BuKas terkunci",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Verifikasi untuk melihat catatan keuanganmu",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText
                        )
                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = { triggerUnlock() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(AppIcons.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Buka kunci", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                BukasApp(
                    viewModel = viewModel,
                    quickAction = quickAction,
                    onConsumeQuickAction = { quickActionFlow.value = null },
                    onRequestToggleBiometricLock = { enable ->
                        handleToggleBiometricLock(enable)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_QUICK_ACTION)?.let { action ->
            quickActionFlow.value = action
            intent.removeExtra(EXTRA_QUICK_ACTION)
        }
        setIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!promptInFlight) {
            backgroundedAtMs = SystemClock.elapsedRealtime()
        }
    }

    override fun onStart() {
        super.onStart()
        val elapsed = if (backgroundedAtMs > 0L) SystemClock.elapsedRealtime() - backgroundedAtMs else 0L
        if (elapsed > 30_000L &&
            BiometricLockHelper.isLockEnabledCached(this) &&
            BiometricLockHelper.canAuthenticate(this)
        ) {
            isLockedState.value = true
        }
        backgroundedAtMs = 0L
    }

    private fun triggerUnlock() {
        if (!BiometricLockHelper.canAuthenticate(this)) {
            isLockedState.value = false
            return
        }
        promptInFlight = true
        BiometricLockHelper.authenticate(
            activity = this,
            onSuccess = {
                promptInFlight = false
                isLockedState.value = false
            },
            onError = {
                promptInFlight = false
            }
        )
    }

    private fun handleToggleBiometricLock(enable: Boolean) {
        if (!enable) {
            BiometricLockHelper.setLockEnabledCached(this, false)
            viewModel.updateSettings { it.copy(biometricLockEnabled = false) }
            return
        }
        if (!BiometricLockHelper.canAuthenticate(this)) {
            Toast.makeText(this, "Aktifkan sidik jari atau kunci layar di pengaturan HP dulu", Toast.LENGTH_LONG).show()
            return
        }
        promptInFlight = true
        BiometricLockHelper.authenticate(
            activity = this,
            title = "Aktifkan kunci BuKas",
            subtitle = "Konfirmasi identitas untuk mengaktifkan kunci aplikasi",
            onSuccess = {
                promptInFlight = false
                BiometricLockHelper.setLockEnabledCached(this, true)
                viewModel.updateSettings { it.copy(biometricLockEnabled = true) }
            },
            onError = { msg ->
                promptInFlight = false
                Toast.makeText(this, msg.ifBlank { "Verifikasi dibatalkan" }, Toast.LENGTH_SHORT).show()
            }
        )
    }

    companion object {
        const val EXTRA_QUICK_ACTION = "com.bukas.app.QUICK_ACTION"
    }
}
