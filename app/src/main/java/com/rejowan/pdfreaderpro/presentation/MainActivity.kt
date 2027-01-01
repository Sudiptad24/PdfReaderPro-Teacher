package com.rejowan.pdfreaderpro.presentation

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.rejowan.pdfreaderpro.domain.repository.PreferencesRepository
import com.rejowan.pdfreaderpro.presentation.components.PermissionBottomSheet
import com.rejowan.pdfreaderpro.presentation.navigation.Home
import com.rejowan.pdfreaderpro.presentation.navigation.Onboarding
import com.rejowan.pdfreaderpro.presentation.navigation.PdfReaderNavGraph
import com.rejowan.pdfreaderpro.presentation.navigation.Reader
import com.rejowan.pdfreaderpro.presentation.theme.PdfReaderProTheme
import com.rejowan.pdfreaderpro.presentation.theme.ThemeMode
import com.rejowan.pdfreaderpro.util.FileOperations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import com.rejowan.pdfreaderpro.util.AppLanguage
import com.rejowan.pdfreaderpro.util.AppUpdateController
import com.rejowan.pdfreaderpro.util.configureAppCheck
import com.rejowan.pdfreaderpro.presentation.components.PremiumAppUpdateDialog

class MainActivity : AppCompatActivity() {

    private val preferencesRepository: PreferencesRepository by inject()
    private val appUpdateController: AppUpdateController by inject()

    /**
     * Checks if the app has storage permission.
     * On API 30+, checks MANAGE_EXTERNAL_STORAGE.
     * On API 29 and below, returns true (old permission model handled by system).
     */
    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true // On older APIs, scoped storage doesn't apply
        }
    }

    private var isReady by mutableStateOf(false)
    private var startDestination: Any by mutableStateOf(Home)
    private var showPermissionSheet by mutableStateOf(false)
    private var hasCompletedOnboarding by mutableStateOf(false)

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        AppLanguage.syncDefaultLocale()
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        // Keep splash visible while loading preferences
        splashScreen.setKeepOnScreenCondition { !isReady }

        // Clean up old cached PDFs in background
        lifecycleScope.launch(Dispatchers.IO) {
            FileOperations.cleanupOldCachedPdfs(this@MainActivity)
        }

        // Determine start destination (check for incoming intent first)
        lifecycleScope.launch {
            val prefs = preferencesRepository.preferences.first()
            hasCompletedOnboarding = prefs.hasCompletedOnboarding
            val hasPermission = hasStoragePermission()

            // Check if opened via intent with PDF
            val intentPdfPath = handleIncomingIntent(intent)

            startDestination = when {
                // If we have an intent with PDF, go directly to reader
                intentPdfPath != null -> Reader(path = intentPdfPath, fromIntent = true)
                // Normal app launch flow
                hasCompletedOnboarding && hasPermission -> Home
                hasCompletedOnboarding && !hasPermission -> {
                    showPermissionSheet = true
                    Home
                }
                else -> Onboarding
            }
            isReady = true
            if (hasCompletedOnboarding && intentPdfPath == null) {
                appUpdateController.checkOnLaunchOnce()
            }
        }

        // Re-check permission when returning from settings
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (isReady && hasCompletedOnboarding) {
                    val hasPermission = hasStoragePermission()
                    if (hasPermission) {
                        showPermissionSheet = false
                    }
                    appUpdateController.onHostResumed()
                }
            }
        }

        setContent {
            // Observe theme preference
            val preferences by preferencesRepository.preferences.collectAsState(
                initial = com.rejowan.pdfreaderpro.domain.model.AppPreferences()
            )
            val themeMode = when (preferences.themeMode) {
                com.rejowan.pdfreaderpro.domain.model.ThemeMode.LIGHT -> ThemeMode.LIGHT
                com.rejowan.pdfreaderpro.domain.model.ThemeMode.DARK -> ThemeMode.DARK
                com.rejowan.pdfreaderpro.domain.model.ThemeMode.BLACK -> ThemeMode.BLACK
                com.rejowan.pdfreaderpro.domain.model.ThemeMode.SYSTEM -> ThemeMode.SYSTEM
            }

            val customFontStore: com.rejowan.pdfreaderpro.data.local.CustomFontStore = org.koin.compose.koinInject()
            val customFontConfig by customFontStore.configFlow.collectAsState(
                initial = com.rejowan.pdfreaderpro.data.local.CustomFontConfig()
            )
            val bengaliFont = remember(customFontConfig.validBengaliSlot) {
                customFontConfig.resolveFontFamily(com.rejowan.pdfreaderpro.data.local.CustomFontLanguage.BENGALI)
            }
            val englishFont = remember(customFontConfig.validEnglishSlot) {
                customFontConfig.resolveFontFamily(com.rejowan.pdfreaderpro.data.local.CustomFontLanguage.ENGLISH)
            }

            PdfReaderProTheme(
                themeMode = themeMode,
                bengaliFontFamily = bengaliFont,
                englishFontFamily = englishFont,
                applyCustomFontsGlobally = customFontConfig.applyGlobally
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (isReady) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            PdfReaderNavGraph(startDestination = startDestination)

                            if (showPermissionSheet) {
                                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

                                LaunchedEffect(Unit) {
                                    sheetState.show()
                                }

                                PermissionBottomSheet(
                                    sheetState = sheetState,
                                    onDismiss = { showPermissionSheet = false },
                                    onGrantClick = { /* Settings will open, permission checked on resume */ }
                                )
                            }

                            val showUpdatePopup by appUpdateController.isPopupVisible.collectAsState()
                            val availableRelease by appUpdateController.availableRelease.collectAsState()
                            val currentAppVersion by appUpdateController.currentVersion.collectAsState()
                            val updateDownloadState by appUpdateController.downloadState.collectAsState()

                            val releaseForPopup = availableRelease
                            if (showUpdatePopup && releaseForPopup != null) {
                                PremiumAppUpdateDialog(
                                    release = releaseForPopup,
                                    currentVersion = currentAppVersion,
                                    downloadState = updateDownloadState,
                                    canInstall = appUpdateController.canInstallApks(),
                                    onUpdateNow = { appUpdateController.startUpdate() },
                                    onRetry = { appUpdateController.retryUpdate() },
                                    onCancelDownload = { appUpdateController.cancelDownload() },
                                    onInstallNow = {
                                        val launched = appUpdateController.installNow()
                                        if (!launched && !appUpdateController.canInstallApks()) {
                                            appUpdateController.getInstallPermissionIntent()?.let { permIntent ->
                                                runCatching { startActivity(permIntent) }
                                            }
                                        }
                                    },
                                    onRequestPermission = {
                                        appUpdateController.getInstallPermissionIntent()?.let { permIntent ->
                                            runCatching { startActivity(permIntent) }
                                        }
                                    },
                                    onSkipVersion = { appUpdateController.skipCurrentRelease() },
                                    onDismiss = { appUpdateController.dismissPopup() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Handles incoming intents (ACTION_VIEW, ACTION_SEND) with PDF files.
     * Returns the local file path if successful, null otherwise.
     */
    private suspend fun handleIncomingIntent(intent: Intent?): String? {
        if (intent == null) return null

        val uri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            else -> null
        }

        if (uri == null) return null

        return withContext(Dispatchers.IO) {
            try {
                val path = FileOperations.resolveUriToPath(this@MainActivity, uri)
                if (path == null) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "Failed to open PDF", Toast.LENGTH_SHORT).show()
                    }
                }
                path
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
                null
            }
        }
    }
}
