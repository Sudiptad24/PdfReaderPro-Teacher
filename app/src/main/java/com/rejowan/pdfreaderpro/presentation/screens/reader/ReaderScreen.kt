package com.rejowan.pdfreaderpro.presentation.screens.reader

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import java.io.File
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.StickyNotePaperViewerDialog
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.presentation.components.pdf.PdfViewer
import com.rejowan.pdfreaderpro.presentation.components.pdf.print.DefaultPdfPrintAdapter
import com.rejowan.pdfreaderpro.util.findActivity
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.BakeHighlightsDialog
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.HighlightNavBar
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.HighlightsSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.DeleteConfirmDialog
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.EnhancedTableOfContents
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ErrorState
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.FloatingControlBar
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.FloatingSearchBar
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ReturnToPageChip
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ReaderToolsSheet
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToMergeTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToSplitTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToCompressTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToRotateTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToReorderTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToLockTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToUnlockTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToRemovePagesTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToWatermarkTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToPageNumbersTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToPdfToImageTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToMcqExamTool
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToMcqCreatorTool
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.PageJumpSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.PageScrubber
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.PasswordDialog
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.PdfInfoDialog
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ReaderSidebar
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ReaderTopBar
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ViewModeSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ZoomSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ZoomPreset
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.DisplaySheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.BookmarksSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.MoreOptionsSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.AutoScrollSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.AutoScrollOverlay
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.TopBarMenuPanel
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.RemoveFavoriteSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.SelectionActionBar
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.GamingHudPageButtons
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.ImeSafeNoteDialog
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.RedPinHighlightNotePopup
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.SignatureSheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.StealthCornerLockButton
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.StickyNoteEditorDialog
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToSplitViewTool
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.AreaHighlightOverlay
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.StickyNotesPageOverlay
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.TeacherClassControlBar
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.TeacherDrawingDock
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.TeacherDrawingOverlay
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.TtsAudioPlayerBar
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.AiStudySheet
import com.rejowan.pdfreaderpro.presentation.screens.reader.ai.AiStudyViewModel
import com.rejowan.pdfreaderpro.presentation.screens.reader.tts.PdfTtsManager
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.SelectionAnchor
import com.rejowan.pdfreaderpro.presentation.screens.reader.book.RealisticBookViewer
import org.koin.androidx.compose.koinViewModel

private data class OpenHighlightNote(
    val highlight: Highlight,
    val anchor: SelectionAnchor?
)

@Composable
fun ReaderScreen(
    navController: NavController,
    path: String,
    initialPage: Int = 0,
    startSigning: Boolean = false,
    viewModel: ReaderViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val isDarkMode = com.rejowan.pdfreaderpro.presentation.theme.LocalIsDarkTheme.current

    // SAF launcher for saving document
    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { viewModel.saveToUri(it) }
    }

    // Separate launcher from the plain save, so the suggested filename can make it
    // obvious which copy carries the highlights.
    val bakeHighlightsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { viewModel.bakeHighlightsToUri(it) }
    }

    val exportAnnotatedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { viewModel.exportAnnotatedPdfToUri(it) }
    }

    val decryptedCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { viewModel.saveDecryptedCopyToUri(it) }
    }

    val signedCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { viewModel.requestSignedCopy(it) }
    }

    val exportAnnotationsJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportAnnotationsJsonToUri(it) }
    }

    val importAnnotationsJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importAnnotationsJsonFromUri(it) }
    }

    val savePcStudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        uri?.let { viewModel.savePcStudioHtmlToUri(it) }
    }

    val state by viewModel.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val aiStudyViewModel: AiStudyViewModel = koinViewModel()
    var showAiStudySheet by remember { mutableStateOf(false) }
    val openAiStudy: () -> Unit = {
        aiStudyViewModel.prepareDocument(
            documentTitle = state.documentTitle?.takeIf { it.isNotBlank() } ?: viewModel.getDocumentFileName() ?: "Document",
            initialPage0 = state.currentPage,
            totalPages = state.totalPages.coerceAtLeast(1),
            extractor = { start0, end0, includeVision ->
                viewModel.extractAiSourceForRange(
                    startPage0 = start0,
                    endPage0 = end0,
                    includeVisionImages = includeVision
                )
            }
        )
        showAiStudySheet = true
    }
    val ttsManager = remember(context) { PdfTtsManager(context) }
    val ttsState by ttsManager.state.collectAsState()
    DisposableEffect(ttsManager) {
        onDispose { ttsManager.shutdown() }
    }

    var noteEditingHighlight by remember { mutableStateOf<Highlight?>(null) }
    var openRedPinHighlights by remember { mutableStateOf<List<OpenHighlightNote>>(emptyList()) }
    var pendingNoteHighlightId by remember { mutableStateOf<Long?>(null) }
    var pendingStickyCoords by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var editingStickyNote by remember { mutableStateOf<com.rejowan.pdfreaderpro.domain.model.StickyNote?>(null) }

    LaunchedEffect(state.editingHighlightId, state.editingAnchor) {
        val editingId = state.editingHighlightId ?: return@LaunchedEffect
        val hl = state.allHighlights.firstOrNull { it.id == editingId }
        if (hl != null && !hl.note.isNullOrBlank()) {
            val anchor = state.editingAnchor
            val existing = openRedPinHighlights.firstOrNull { it.highlight.id == hl.id }
            openRedPinHighlights = if (existing != null) {
                openRedPinHighlights.filterNot { it.highlight.id == hl.id } + OpenHighlightNote(hl, anchor ?: existing.anchor)
            } else {
                openRedPinHighlights + OpenHighlightNote(hl, anchor)
            }
            // Clear editing state immediately so SelectionActionBar stays hidden and tapping
            // another highlight (or the same highlight again) always fires cleanly.
            viewModel.onAction(ReaderAction.DismissHighlightPicker)
        }
    }

    LaunchedEffect(state.highlights, state.documentHighlights) {
        val byId = state.allHighlights.associateBy { it.id }
        openRedPinHighlights = openRedPinHighlights.mapNotNull { entry ->
            val fresh = byId[entry.highlight.id]
            if (fresh != null && !fresh.note.isNullOrBlank()) entry.copy(highlight = fresh) else null
        }
    }

    // Tell PDF.js which highlight note connector cards are currently open so it streams
    // live viewport coordinates during scroll, zoom, rotation, and resize.
    LaunchedEffect(openRedPinHighlights, state.isLoading, state.isBookMode) {
        if (!state.isLoading && !state.isBookMode) {
            viewModel.setTrackedHighlightNotes(openRedPinHighlights.map { it.highlight.id })
        } else if (state.isBookMode) {
            viewModel.setTrackedHighlightNotes(emptyList())
        }
    }

    LaunchedEffect(pendingNoteHighlightId, state.highlights) {
        val targetId = pendingNoteHighlightId ?: return@LaunchedEffect
        val match = state.highlights.firstOrNull { it.id == targetId }
        if (match != null) {
            noteEditingHighlight = match
            pendingNoteHighlightId = null
        }
    }

    BackHandler(enabled = openRedPinHighlights.isNotEmpty() || state.isDrawingMode || state.isPlacingStickyNote || state.isAreaHighlightMode || state.isScreenLocked) {
        when {
            openRedPinHighlights.isNotEmpty() -> openRedPinHighlights = openRedPinHighlights.dropLast(1)
            state.isDrawingMode -> viewModel.onAction(ReaderAction.ToggleDrawingMode)
            state.isPlacingStickyNote -> viewModel.onAction(ReaderAction.CancelStickyNotePlacement)
            state.isAreaHighlightMode -> viewModel.onAction(ReaderAction.CancelAreaHighlightMode)
            state.isScreenLocked -> viewModel.onAction(ReaderAction.RevealUnlockHint)
        }
    }

    // Arriving from the Sign PDF tool. The signature editor needs a loaded
    // document, so wait for the first render rather than firing on entry.
    var signingStarted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(startSigning, state.isLoading) {
        if (startSigning && !state.isLoading && !signingStarted) {
            signingStarted = true
            viewModel.onAction(ReaderAction.StartSigning)
        }
    }

    val activity = remember(context) { context.findActivity() }

    // Background color for PdfViewer — follows the app theme (true black in Black theme)
    val backgroundColor = MaterialTheme.colorScheme.background
    val backgroundColorArgb = backgroundColor.toArgb()

    // Track scrolling activity for showing page scrubber in immersive mode
    var isScrolling by remember { mutableStateOf(false) }
    var lastScrollTime by remember { mutableStateOf(0L) }

    // Show scrubber temporarily when page changes in immersive mode
    LaunchedEffect(state.currentPage) {
        if (!state.isToolbarVisible || state.isFullScreen) {
            isScrolling = true
            lastScrollTime = System.currentTimeMillis()
        }
    }

    // Auto-hide scrubber after 2 seconds of no scrolling
    LaunchedEffect(lastScrollTime) {
        if (isScrolling && lastScrollTime > 0) {
            kotlinx.coroutines.delay(2000)
            if (System.currentTimeMillis() - lastScrollTime >= 2000) {
                isScrolling = false
            }
        }
    }

    // Auto-hide toolbar after 5 seconds when enabled
    LaunchedEffect(state.isToolbarVisible, state.autoHideToolbar) {
        if (state.isToolbarVisible && state.autoHideToolbar && !state.isSearchActive) {
            kotlinx.coroutines.delay(5000)
            viewModel.onAction(ReaderAction.ToggleToolbar)
        }
    }

    // Track active drawing ink & HUD interaction to avoid obstructing the page or auto-hiding prematurely
    var isActivelyDrawingInk by remember { mutableStateOf(false) }
    var classControlInteractionKey by remember { mutableIntStateOf(0) }

    var hasSettledInitialClassHud by remember(state.isClassMode) { mutableStateOf(false) }

    // Keep the TV presentation clean: compact HUD + Gaming HUD controls disappear after a short pause,
    // unless the teacher is actively drawing, placing a note, editing highlights, or tapping HUD buttons.
    LaunchedEffect(
        state.isClassMode,
        state.isClassControlsVisible,
        state.isDrawingMode,
        state.isPlacingStickyNote,
        state.isAreaHighlightMode,
        state.isScreenLocked,
        state.isHighlightPickerVisible,
        state.pendingSelection,
        noteEditingHighlight,
        editingStickyNote,
        pendingStickyCoords,
        classControlInteractionKey
    ) {
        if (state.isClassMode &&
            state.isClassControlsVisible &&
            !state.isDrawingMode &&
            !state.isPlacingStickyNote &&
            !state.isAreaHighlightMode &&
            !state.isScreenLocked &&
            !state.isHighlightPickerVisible &&
            state.pendingSelection == null &&
            noteEditingHighlight == null &&
            editingStickyNote == null &&
            pendingStickyCoords == null
        ) {
            val timeoutMs = if (!hasSettledInitialClassHud) 6000L else 4000L
            kotlinx.coroutines.delay(timeoutMs)
            hasSettledInitialClassHud = true
            if (state.isClassMode && state.isClassControlsVisible && !state.isDrawingMode) {
                viewModel.onAction(ReaderAction.HideClassControls)
            }
        }
    }

    val density = LocalDensity.current

    // Jumps land below the top bar while it shows, and below the Back to page
    // chip that a jump brings up under it. The viewer works in CSS pixels,
    // which match dp.
    var topBarBottomPx by remember { mutableFloatStateOf(0f) }
    val topInset = if (state.isToolbarVisible && !state.isFullScreen) {
        with(density) {
            if (topBarBottomPx > 0f) topBarBottomPx.toDp().value.toInt()
            else WindowInsets.statusBars.getTop(density).toDp().value.toInt() + 72
        } + BACK_CHIP_CLEARANCE_DP
    } else 0
    LaunchedEffect(topInset, state.isLoading) {
        viewModel.setTopInset(topInset)
    }
    val statusBarHeightPx = WindowInsets.statusBars.getTop(density)
    val navBarHeightPx = WindowInsets.navigationBars.getBottom(density)
    // Room at the start and end of the document, so the first page starts
    // below the top bar and the last one can scroll clear of the control bar.
    // In CSS pixels (dp); until the bars are measured, their usual size.
    var controlBarGapPx by remember { mutableFloatStateOf(0f) }
    val topPadding = with(density) {
        if (topBarBottomPx > 0f) topBarBottomPx.toDp().value.toInt() + 8
        else statusBarHeightPx.toDp().value.toInt() + 80
    }
    val bottomPadding = with(density) {
        if (controlBarGapPx > 0f) controlBarGapPx.toDp().value.toInt() + 8
        else navBarHeightPx.toDp().value.toInt() + 88
    }
    LaunchedEffect(topPadding, bottomPadding, state.isLoading) {
        viewModel.setContentPadding(topPadding, bottomPadding)
    }

    // Handle immersive mode - hide system bars when toolbar is hidden or in full screen
    val shouldBeImmersive = !state.isToolbarVisible || state.isFullScreen
    DisposableEffect(shouldBeImmersive) {
        activity?.let {
            val window = it.window
            val controller = WindowCompat.getInsetsController(window, view)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            if (shouldBeImmersive) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }

        onDispose {
            activity?.let {
                val window = it.window
                val controller = WindowCompat.getInsetsController(window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Handle keep screen on
    DisposableEffect(state.keepScreenOn) {
        activity?.let {
            if (state.keepScreenOn) {
                it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                it.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Handle screen orientation
    DisposableEffect(state.screenOrientation) {
        activity?.let {
            it.requestedOrientation = when (state.screenOrientation) {
                ScreenOrientation.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                ScreenOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
                ScreenOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
            }
        }

        onDispose {
            // Reset to unspecified to respect device orientation settings
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Handle brightness
    DisposableEffect(state.brightness) {
        activity?.let {
            val layoutParams = it.window.attributes
            layoutParams.screenBrightness = state.brightness
            it.window.attributes = layoutParams
        }

        onDispose {
            // Reset to system brightness (-1)
            activity?.let {
                val layoutParams = it.window.attributes
                layoutParams.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                it.window.attributes = layoutParams
            }
        }
    }

    // Handle orientation changes - fit page in Class Mode, fit width in standard reading
    val configuration = LocalConfiguration.current
    var lastOrientation by remember { mutableIntStateOf(configuration.orientation) }

    LaunchedEffect(configuration.orientation) {
        if (lastOrientation != configuration.orientation) {
            lastOrientation = configuration.orientation
            if (state.isClassMode) {
                classControlInteractionKey++
                viewModel.onAction(ReaderAction.ZoomFitPage)
            } else {
                viewModel.onAction(ReaderAction.ZoomFitWidth)
            }
        }
    }

    // Handle events
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ReaderEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is ReaderEvent.NavigateToPage -> { }
                is ReaderEvent.OpenHighlightNoteEditor -> {
                    val existing = viewModel.state.value.highlights.firstOrNull { it.id == event.highlightId }
                    if (existing != null) {
                        noteEditingHighlight = existing
                    } else {
                        pendingNoteHighlightId = event.highlightId
                    }
                }
                is ReaderEvent.DocumentClosed -> {
                    navController.popBackStack()
                }
                is ReaderEvent.DocumentDeleted -> {
                    navController.popBackStack()
                }
                is ReaderEvent.ShareDocument -> {
                    try {
                        val file = File(path)
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.provider",
                            file
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share PDF"))
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar("Failed to share: ${e.message}")
                    }
                }
                is ReaderEvent.SaveDocumentPicker -> {
                    saveDocumentLauncher.launch(viewModel.getDocumentFileName())
                }
                is ReaderEvent.BakeHighlightsPicker -> {
                    bakeHighlightsLauncher.launch(viewModel.getHighlightedFileName())
                }
                is ReaderEvent.ExportAnnotatedPdfPicker -> {
                    exportAnnotatedLauncher.launch(viewModel.getAnnotatedFileName())
                }
                is ReaderEvent.SaveDecryptedCopyPicker -> {
                    decryptedCopyLauncher.launch(viewModel.getDecryptedFileName())
                }
                is ReaderEvent.SaveSignedCopyPicker -> {
                    signedCopyLauncher.launch(viewModel.getSignedFileName())
                }
                is ReaderEvent.FavoriteAdded -> {
                    snackbarHostState.showSnackbar("Added to favourites")
                }
                is ReaderEvent.Error -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    // Password dialog - show when library requests it
    if (state.isPasswordRequired) {
        PasswordDialog(
            isError = state.isPasswordError,
            onSubmit = { password, remember ->
                viewModel.onAction(ReaderAction.SubmitPassword(password, remember))
            },
            onDismiss = {
                navController.popBackStack()
            }
        )
    }

    // Error state
    state.error?.let { error ->
        if (!state.isLoading) {
            ErrorState(
                message = error,
                onRetry = { viewModel.onAction(ReaderAction.RetryLoad) },
                onBack = { navController.popBackStack() }
            )
            return
        }
    }

    var viewerWidthDp by remember { mutableFloatStateOf(configuration.screenWidthDp.toFloat()) }
    var viewerHeightDp by remember { mutableFloatStateOf(configuration.screenHeightDp.toFloat()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) {
                    with(density) {
                        viewerWidthDp = size.width.toDp().value
                        viewerHeightDp = size.height.toDp().value
                    }
                }
            }
    ) {
        // PDF Viewer
        AndroidView(
            factory = { ctx ->
                PdfViewer(ctx).apply {
                    setBackgroundColor(backgroundColorArgb)

                    // Set up print adapter
                    pdfPrintAdapter = DefaultPdfPrintAdapter(ctx).also {
                        it.defaultFileName = viewModel.pdfPath.substringAfterLast("/")
                    }

                    // Adds "Highlight" and "Add Note" beside Copy in the text selection menu.
                    selectionMenuItems = listOf(
                        PdfViewer.SelectionMenuItem(
                            id = MENU_ID_HIGHLIGHT,
                            title = ctx.getString(R.string.highlight)
                        ) {
                            viewModel.onAction(ReaderAction.StartHighlight)
                        },
                        PdfViewer.SelectionMenuItem(
                            id = MENU_ID_ADD_NOTE,
                            title = ctx.getString(R.string.add_note)
                        ) {
                            viewModel.onAction(ReaderAction.HighlightAndAddNote(HighlightColors.YELLOW))
                        }
                    )

                    onReady {
                        ui.toolbarEnabled = false
                        ui.isSideBarOpen = false
                        setContentPadding(topPadding, bottomPadding)
                        // Before loading, so reopening at the last page read lands
                        // below the top bar too.
                        setTopInset(topInset)
                        loadFromFile(viewModel.pdfPath)
                    }

                    viewModel.setPdfViewer(this)
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { pdfViewer ->
                val targetScrollMode = when (state.scrollMode) {
                    ScrollMode.VERTICAL -> PdfViewer.PageScrollMode.VERTICAL
                    ScrollMode.HORIZONTAL -> PdfViewer.PageScrollMode.HORIZONTAL
                }
                if (pdfViewer.isInitialized && pdfViewer.pageScrollMode != targetScrollMode) {
                    pdfViewer.pageScrollMode = targetScrollMode
                }
            },
            onRelease = { viewModel.clearPdfViewer() }
        )

        // Realistic 3D Physical Book Mode Overlay (Hardcover Page 1 + 3D curl flip + paper sound)
        if (state.isBookMode && !state.isLoading && state.error == null) {
            RealisticBookViewer(
                pdfPath = viewModel.pdfPath,
                password = null,
                currentPage = state.currentPage,
                totalPages = state.totalPages,
                readingTheme = state.readingTheme,
                isBookmarked = state.isCurrentPageBookmarked,
                soundEnabled = state.bookTurnSound,
                tapToTurnEnabled = state.tapToTurnPage,
                highlights = state.allHighlights,
                stickyNotes = state.stickyNotes + state.documentStickyNotes,
                onPageChanged = { page ->
                    openRedPinHighlights = emptyList()
                    viewModel.onAction(ReaderAction.GoToPage(page))
                },
                onCenterTap = { viewModel.onAction(ReaderAction.ToggleToolbar) },
                onHighlightTap = { hl, anchor ->
                    val existing = openRedPinHighlights.firstOrNull { it.highlight.id == hl.id }
                    openRedPinHighlights = if (existing != null) {
                        openRedPinHighlights.filterNot { it.highlight.id == hl.id }
                    } else {
                        openRedPinHighlights + OpenHighlightNote(hl, anchor)
                    }
                },
                onStickyNoteTap = { note ->
                    viewModel.onAction(ReaderAction.StickyNoteTapped(note.id))
                },
                onFallbackToWebView = {
                    viewModel.onAction(ReaderAction.SetBookMode(false))
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Teacher Drawing & Laser Overlay (passes touches through unless Pen/Eraser/Laser/Shapes is active)
        if (!state.isLoading && state.error == null && !state.isBookMode) {
            val currentInkCount = state.inkDrawings.count { it.pageNumber == state.currentPage }
            TeacherDrawingOverlay(
                isDrawingMode = state.isDrawingMode,
                activeTool = state.activeDrawTool,
                currentPage = state.currentPage,
                committedStrokeCount = currentInkCount,
                drawColor = state.drawColor,
                strokeWidthDp = state.drawStrokeWidthDp,
                pointerShapes = state.pointerShapes,
                onUpdatePointerShapes = { viewModel.onAction(ReaderAction.SetPointerShapes(it)) },
                onDrawingActiveChanged = { isActivelyDrawingInk = it },
                onScreenStrokeComplete = { points, color, width ->
                    viewModel.onAction(ReaderAction.CommitInkStrokeFromScreen(points, color, width))
                },
                onEraseAtScreen = { xFrac, yFrac, radiusCssPx ->
                    viewModel.onAction(ReaderAction.EraseInkAtScreen(xFrac, yFrac, radiusCssPx))
                }
            )

            // On-page sticky notes placement banner (tap to place note at exact PDF coordinates)
            if (state.isPlacingStickyNote) {
                StickyNotesPageOverlay(
                    notes = emptyList(),
                    isPlacingStickyNote = true,
                    isPinInteractive = false,
                    onPlaceAtNormalized = { screenX, screenY ->
                        viewModel.mapScreenPointToPdfPage(screenX, screenY) { mapped ->
                            if (mapped != null) {
                                val pageIdx = (mapped.pageNumber - 1).coerceAtLeast(0)
                                pendingStickyCoords = Triple(pageIdx, mapped.x, mapped.y)
                            } else {
                                pendingStickyCoords = Triple(state.currentPage, screenX, screenY)
                            }
                        }
                    },
                    onCancelPlacement = {
                        viewModel.onAction(ReaderAction.CancelStickyNotePlacement)
                    },
                    onNoteClick = {}
                )
            }

            // Drag-box highlight overlay for scanned / non-selectable PDFs
            if (state.isAreaHighlightMode) {
                AreaHighlightOverlay(
                    selectedColor = state.areaHighlightColor,
                    openNoteAfterHighlight = state.areaHighlightOpenNote,
                    onSelectColor = { color -> viewModel.onAction(ReaderAction.SetAreaHighlightColor(color)) },
                    onToggleOpenNote = { viewModel.onAction(ReaderAction.ToggleAreaHighlightOpenNote) },
                    onBoxComplete = { l, t, r, b ->
                        viewModel.onAction(ReaderAction.AddAreaHighlightFromScreen(l, t, r, b))
                    },
                    onCancel = { viewModel.onAction(ReaderAction.CancelAreaHighlightMode) }
                )
            }
        }

        // Loading overlay
        AnimatedVisibility(
            visible = state.isLoading,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF9575CD)
                )
            }
        }


        // Print preparation overlay. Rasterising every page takes tens of seconds
        // on a longer document, and until this existed the reader simply sat there.
        AnimatedVisibility(
            visible = state.printProgress != null || state.isSavingDecryptedCopy ||
                state.isSavingSignedCopy || state.isSavingAnnotatedPdf,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val progress = state.printProgress
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (progress != null) {
                        CircularProgressIndicator(
                            progress = { progress },
                            color = Color(0xFF9575CD)
                        )
                    } else {
                        CircularProgressIndicator(color = Color(0xFF9575CD))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = when {
                            state.isSavingAnnotatedPdf -> stringResource(R.string.export_annotations_saving)
                            state.isSavingSignedCopy -> stringResource(R.string.sign_saving)
                            state.isSavingDecryptedCopy ->
                                stringResource(R.string.save_decrypted_copy)
                            progress != null && progress > 0f -> stringResource(
                                R.string.print_preparing_percent,
                                (progress * 100).toInt()
                            )
                            else -> stringResource(R.string.print_preparing)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Main UI overlay
        if (!state.isLoading && state.error == null) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top bar (auto-hide)
                ReaderTopBar(
                    title = state.documentTitle ?: "PDF Reader",
                    isVisible = state.isToolbarVisible && !state.isSearchActive && !state.isFullScreen,
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    onPageJumpClick = { viewModel.onAction(ReaderAction.ShowPageJumpDialog) },
                    isBookMode = state.isBookMode,
                    onBookModeClick = {
                        openRedPinHighlights = emptyList()
                        viewModel.onAction(ReaderAction.ToggleBookMode)
                    },
                    onClassModeClick = { viewModel.onAction(ReaderAction.ToggleClassMode) },
                    onBackClick = { navController.popBackStack() },
                    onSearchClick = { viewModel.onAction(ReaderAction.ToggleSearch) },
                    onMenuClick = { viewModel.onAction(ReaderAction.ShowTopBarMenu) },
                    isDarkMode = isDarkMode,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .onGloballyPositioned { coordinates ->
                            // Hidden, the bar measures nothing; keep the last real size.
                            val bottom = coordinates.boundsInRoot().bottom
                            if (bottom > 0f) topBarBottomPx = bottom
                        }
                )

                // Search bar at top (replaces top bar when active)
                AnimatedVisibility(
                    visible = state.isSearchActive,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 48.dp),
                    enter = slideInVertically(
                        initialOffsetY = { -it },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { -it },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) + fadeOut()
                ) {
                    FloatingSearchBar(
                        query = state.searchQuery,
                        isSearching = state.isSearching,
                        resultCount = state.searchResultCount,
                        currentIndex = state.currentSearchIndex,
                        onQueryChange = { viewModel.onAction(ReaderAction.Search(it)) },
                        onPreviousResult = { viewModel.onAction(ReaderAction.PreviousSearchResult) },
                        onNextResult = { viewModel.onAction(ReaderAction.NextSearchResult) },
                        onClose = {
                            viewModel.onAction(ReaderAction.ClearSearch)
                            viewModel.onAction(ReaderAction.ToggleSearch)
                        },
                        isDarkMode = isDarkMode,
                        highlightMatchCount = state.highlightsMatchingSearch.size,
                        onHighlightMatchesClick = {
                            viewModel.onAction(
                                ReaderAction.ShowHighlightsSheet(state.searchQuery)
                            )
                        }
                    )
                }

                // Way back after a jump, just below the top bar
                ReturnToPageChip(
                    isVisible = state.isToolbarVisible && !state.isSearchActive && !state.isFullScreen &&
                        state.returnPage != null && state.returnPage != state.currentPage,
                    page = (state.returnPage ?: 0) + 1,
                    onClick = { viewModel.onAction(ReaderAction.ReturnToPreviousPage) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(start = 16.dp, top = 80.dp)
                )

                // Page scrubber (shows with toolbar OR when scrolling in immersive mode)
                // Vertical scrubber on right edge for vertical scroll mode
                // Horizontal scrubber above bottom bar for horizontal scroll mode
                // When the toolbar is hidden, the scroll-triggered scrubber is
                // gated by the user's "scrubber on scroll" preference.
                val showScrubber = (state.isToolbarVisible && !state.isSearchActive && !state.isFullScreen) ||
                    (isScrolling && state.scrubberOnScroll)
                val isHorizontalScroll = state.scrollMode == ScrollMode.HORIZONTAL

                // When toolbar visible: above control bar. When hidden: just above system nav
                val toolbarVisible = state.isToolbarVisible && !state.isFullScreen

                PageScrubber(
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    isVisible = showScrubber,
                    onPageChange = { viewModel.onAction(ReaderAction.GoToPage(it)) },
                    onPageJump = { viewModel.onAction(ReaderAction.JumpToPage(it)) },
                    isHorizontal = isHorizontalScroll,
                    isDarkMode = isDarkMode,
                    modifier = if (isHorizontalScroll) {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(bottom = if (toolbarVisible) 80.dp else 8.dp)
                    } else {
                        Modifier.align(Alignment.TopEnd)
                    }
                )

                // The app's own selection actions, anchored under the selection. The
                // system menu keeps Copy and friends above it.
                val isEditingRoomHighlight = state.isHighlightPickerVisible &&
                    state.editingHighlightId != null &&
                    state.editingHighlight != null
                val isCreatingHighlight = state.isHighlightPickerVisible &&
                    state.editingHighlightId == null &&
                    state.capturedSelection != null
                val activeAnchor = when {
                    isEditingRoomHighlight -> state.editingAnchor
                    isCreatingHighlight -> state.capturedSelection?.anchor
                    else -> state.pendingSelection?.anchor
                }
                val editingIsRedPin = state.editingHighlightId != null &&
                    openRedPinHighlights.any { it.highlight.id == state.editingHighlightId }
                SelectionActionBar(
                    isVisible = (isEditingRoomHighlight && !editingIsRedPin) || isCreatingHighlight || state.pendingSelection != null,
                    anchor = activeAnchor,
                    viewerWidthDp = viewerWidthDp,
                    viewerHeightDp = viewerHeightDp,
                    onHighlight = { color ->
                        if (isEditingRoomHighlight || isCreatingHighlight) {
                            viewModel.onAction(ReaderAction.ApplyHighlightColor(color))
                        } else {
                            viewModel.onAction(ReaderAction.HighlightSelection(color))
                        }
                    },
                    selectedColor = state.editingHighlight?.color,
                    onNoteClick = {
                        if (isEditingRoomHighlight) {
                            state.editingHighlight?.let { highlight ->
                                noteEditingHighlight = highlight
                                viewModel.onAction(ReaderAction.DismissHighlightPicker)
                            }
                        } else {
                            viewModel.onAction(ReaderAction.HighlightAndAddNote(HighlightColors.YELLOW))
                        }
                    },
                    hasNote = !state.editingHighlight?.note.isNullOrBlank(),
                    onDelete = state.editingHighlightId?.let { id ->
                        { viewModel.onAction(ReaderAction.DeleteHighlight(id)) }
                    },
                    modifier = Modifier.align(Alignment.TopStart)
                )

                // Highlight navigation strip, above the control bar. Jumping to a
                // highlight brings it near the top of the view, so a strip up there
                // covered the very thing it had just navigated to.
                HighlightNavBar(
                    isVisible = state.isHighlightNavVisible && !state.isHighlightPickerVisible,
                    positionLabel = state.highlightPositionLabel,
                    onPrevious = { viewModel.onAction(ReaderAction.PreviousHighlight) },
                    onNext = { viewModel.onAction(ReaderAction.NextHighlight) },
                    onClose = { viewModel.onAction(ReaderAction.HideHighlightNav) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = if (state.isToolbarVisible && !state.isFullScreen) 96.dp else 24.dp)
                )

                // Floating control bar at bottom
                AnimatedVisibility(
                    visible = state.isToolbarVisible && !state.isFullScreen,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .onGloballyPositioned { coordinates ->
                            // From the bar's top to the bottom of the screen;
                            // hidden, the bar measures nothing, so keep the last.
                            val root = coordinates.findRootCoordinates().size.height
                            val top = coordinates.boundsInRoot().top
                            if (coordinates.size.height > 0) controlBarGapPx = root - top
                        }
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 16.dp),
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) + fadeOut()
                ) {
                    FloatingControlBar(
                        isBookmarked = state.isCurrentPageBookmarked,
                        onTocClick = { viewModel.onAction(ReaderAction.ShowTableOfContents) },
                        onViewClick = { viewModel.onAction(ReaderAction.ShowViewModeSheet) },
                        onZoomClick = { viewModel.onAction(ReaderAction.ShowZoomSheet) },
                        onDisplayClick = { viewModel.onAction(ReaderAction.ShowDisplaySheet) },
                        onBookmarkClick = { viewModel.onAction(ReaderAction.TogglePageBookmark) },
                        onMoreClick = { viewModel.onAction(ReaderAction.ShowMoreOptionsSheet) },
                        isDarkMode = isDarkMode
                    )
                }

                // Minimal controls for teaching on a mirrored TV. The PDF remains
                // unobstructed until the teacher taps the page, and stays hidden when locked.
                val hasAnyAnnotations = state.highlights.isNotEmpty() || state.inkDrawings.isNotEmpty() || state.stickyNotes.isNotEmpty()
                val showClassHud = state.isClassMode && state.isClassControlsVisible && !state.isScreenLocked && !state.isDrawingMode &&
                    !state.isHighlightPickerVisible && state.pendingSelection == null && state.capturedSelection == null

                GamingHudPageButtons(
                    isVisible = showClassHud,
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    onPreviousPage = { viewModel.onAction(ReaderAction.PreviousPage) },
                    onNextPage = { viewModel.onAction(ReaderAction.NextPage) },
                    onUserInteraction = { classControlInteractionKey++ }
                )

                TeacherClassControlBar(
                    isVisible = showClassHud,
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    hasAnyAnnotations = hasAnyAnnotations,
                    onSaveToPdf = { viewModel.onAction(ReaderAction.ShowBakeHighlightsDialog) },
                    onPageJumpClick = { viewModel.onAction(ReaderAction.ShowPageJumpDialog) },
                    onOpenDraw = { viewModel.onAction(ReaderAction.ToggleDrawingMode) },
                    onPlaceStickyNote = { viewModel.onAction(ReaderAction.ToggleStickyNotePlacement) },
                    onOpenNotesList = { viewModel.onAction(ReaderAction.ShowHighlightsSheet()) },
                    onOpenAiStudy = openAiStudy,
                    onAreaHighlight = { viewModel.onAction(ReaderAction.ToggleAreaHighlightMode) },
                    onFitPage = { viewModel.onAction(ReaderAction.ZoomFitPage) },
                    onExitClassMode = { viewModel.onAction(ReaderAction.ToggleClassMode) },
                    onUserInteraction = { classControlInteractionKey++ },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Teacher mirror-friendly drawing dock (available both in Class Mode and quick-launched from Lock Mode)
                val currentInkCount = state.inkDrawings.count { it.pageNumber == state.currentPage }
                val canUndoDraw = state.inkUndoStack[state.currentPage].orEmpty().isNotEmpty()
                val canRedoDraw = state.inkRedoStack[state.currentPage].orEmpty().isNotEmpty()
                TeacherDrawingDock(
                    isVisible = state.isDrawingMode,
                    isActivelyDrawing = isActivelyDrawingInk,
                    isScreenLocked = state.isScreenLocked,
                    activeTool = state.activeDrawTool,
                    drawColor = state.drawColor,
                    strokeWidthDp = state.drawStrokeWidthDp,
                    canUndo = canUndoDraw,
                    canRedo = canRedoDraw,
                    hasStrokes = currentInkCount > 0,
                    hasAnyAnnotations = hasAnyAnnotations,
                    onSelectTool = { tool -> viewModel.onAction(ReaderAction.SetDrawTool(tool)) },
                    onSelectColor = { color -> viewModel.onAction(ReaderAction.SetDrawColor(color)) },
                    onSelectStrokeWidth = { width -> viewModel.onAction(ReaderAction.SetDrawStrokeWidth(width)) },
                    onUndo = { viewModel.onAction(ReaderAction.UndoDraw(state.currentPage)) },
                    onRedo = { viewModel.onAction(ReaderAction.RedoDraw(state.currentPage)) },
                    onClearPage = { viewModel.onAction(ReaderAction.ClearPageDrawings(state.currentPage)) },
                    onSaveToPdf = { viewModel.onAction(ReaderAction.ShowBakeHighlightsDialog) },
                    onDone = { viewModel.onAction(ReaderAction.ToggleDrawingMode) },
                    onBackToHud = {
                        classControlInteractionKey++
                        viewModel.onAction(ReaderAction.ToggleDrawingMode)
                    },
                    onUnlockScreen = { viewModel.onAction(ReaderAction.UnlockScreen) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Top-right stealth corner lock control
                StealthCornerLockButton(
                    isScreenLocked = state.isScreenLocked,
                    isUnlockHintVisible = state.isUnlockHintVisible,
                    isUnlockedButtonVisible = state.isClassMode && state.isClassControlsVisible && !state.isDrawingMode,
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    onPageJumpClick = { viewModel.onAction(ReaderAction.ShowPageJumpDialog) },
                    onLockClick = { viewModel.onAction(ReaderAction.LockScreen) },
                    onRevealUnlockHint = { viewModel.onAction(ReaderAction.RevealUnlockHint) },
                    onHideUnlockHint = { viewModel.onAction(ReaderAction.HideUnlockHint) },
                    onQuickDrawClick = { viewModel.onAction(ReaderAction.EnterDrawingFromLock(TeacherDrawTool.PEN)) },
                    onQuickArrowClick = { viewModel.onAction(ReaderAction.EnterDrawingFromLock(TeacherDrawTool.ARROW)) },
                    onQuickUnderlineClick = { viewModel.onAction(ReaderAction.EnterDrawingFromLock(TeacherDrawTool.LINE)) },
                    onQuickLaserClick = { viewModel.onAction(ReaderAction.EnterDrawingFromLock(TeacherDrawTool.LASER)) },
                    onUnlockClick = { viewModel.onAction(ReaderAction.UnlockScreen) },
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                // Realistic Red-Pin White Paper Note Popups (multiple can stay open simultaneously)
                openRedPinHighlights.forEachIndexed { idx, entry ->
                    key(entry.highlight.id) {
                        RedPinHighlightNotePopup(
                            highlight = entry.highlight,
                            anchor = entry.anchor,
                            liveAnchor = if (state.isBookMode) null else state.trackedHighlightAnchors[entry.highlight.id],
                            viewerWidthDp = viewerWidthDp,
                            viewerHeightDp = viewerHeightDp,
                            staggerIndex = idx,
                            onSpeakNote = { text ->
                                ttsManager.speakText(
                                    rawText = text,
                                    label = context.getString(R.string.note_pin_title)
                                )
                            },
                            onEditNote = { hl ->
                                openRedPinHighlights = openRedPinHighlights.filterNot { it.highlight.id == hl.id }
                                noteEditingHighlight = hl
                                viewModel.onAction(ReaderAction.DismissHighlightPicker)
                            },
                            onDeleteNote = { hl ->
                                viewModel.onAction(ReaderAction.SetHighlightNote(hl.id, null))
                                openRedPinHighlights = openRedPinHighlights.filterNot { it.highlight.id == hl.id }
                                viewModel.onAction(ReaderAction.DismissHighlightPicker)
                            },
                            onDismiss = {
                                openRedPinHighlights = openRedPinHighlights.filterNot { it.highlight.id == entry.highlight.id }
                            }
                        )
                    }
                }

                // Floating TTS Audio Reader Player Bar
                val classControlsShowing = state.isClassMode && state.isClassControlsVisible && !state.isScreenLocked && !state.isDrawingMode
                val ttsBottomPadding = when {
                    classControlsShowing -> 88.dp
                    state.isToolbarVisible && !state.isFullScreen -> 96.dp
                    else -> 20.dp
                }
                TtsAudioPlayerBar(
                    state = ttsState,
                    onTogglePlayPause = { ttsManager.togglePlayPause() },
                    onCycleSpeed = { ttsManager.cycleSpeed() },
                    onClose = { ttsManager.stopAndHide() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = ttsBottomPadding)
                )
            }
        }

        // Sidebar (settings panel)
        ReaderSidebar(
            isOpen = state.isSettingsPanelVisible,
            currentPage = state.currentPage + 1,
            totalPages = state.totalPages,
            brightness = state.brightness,
            keepScreenOn = state.keepScreenOn,
            isRotationLocked = state.isRotationLocked,
            onBrightnessChange = { viewModel.onAction(ReaderAction.SetBrightness(it)) },
            onKeepScreenOnChange = { viewModel.onAction(ReaderAction.SetKeepScreenOn(it)) },
            onRotationLockChange = { viewModel.onAction(ReaderAction.ToggleRotationLock) },
            onDismiss = { viewModel.onAction(ReaderAction.HideSettingsPanel) },
            isDarkMode = isDarkMode
        )

        // Snackbar host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp)
        )
    }

    // Table of Contents & Attachments sheet - using enhanced version
    if (state.isTableOfContentsVisible) {
        EnhancedTableOfContents(
            items = state.outline,
            attachments = state.attachments,
            currentPage = state.currentPage,
            onItemClick = { item ->
                viewModel.navigateToOutlineItem(item)
                viewModel.onAction(ReaderAction.HideTableOfContents)
            },
            onAttachmentOpen = { attachment ->
                viewModel.onAction(ReaderAction.OpenAttachment(attachment))
                viewModel.onAction(ReaderAction.HideTableOfContents)
            },
            onAttachmentDownload = { attachment ->
                viewModel.onAction(ReaderAction.DownloadAttachment(attachment))
            },
            onDismiss = { viewModel.onAction(ReaderAction.HideTableOfContents) }
        )
    }

    // Page jump sheet
    if (state.isPageJumpDialogVisible) {
        PageJumpSheet(
            currentPage = state.currentPage + 1,
            totalPages = state.totalPages,
            onPageSelected = {
                viewModel.onAction(ReaderAction.JumpToPage(it - 1))
                viewModel.onAction(ReaderAction.HidePageJumpDialog)
            },
            onDismiss = { viewModel.onAction(ReaderAction.HidePageJumpDialog) }
        )
    }

    // PDF info dialog
    if (state.isInfoDialogVisible) {
        PdfInfoDialog(
            info = viewModel.getPdfInfo(),
            onDismiss = { viewModel.onAction(ReaderAction.HideInfoDialog) }
        )
    }

    // Delete confirmation dialog
    if (state.isDeleteDialogVisible) {
        DeleteConfirmDialog(
            fileName = state.documentTitle ?: "this PDF",
            onConfirm = { viewModel.onAction(ReaderAction.ConfirmDelete) },
            onDismiss = { viewModel.onAction(ReaderAction.HideDeleteDialog) }
        )
    }

    // View Mode Sheet
    if (state.isViewModeSheetVisible) {
        ViewModeSheet(
            currentScrollMode = state.scrollMode,
            isSnapEnabled = state.isSnapEnabled,
            lockHorizontalScroll = state.lockHorizontalScroll,
            canLockHorizontalScroll = state.canLockHorizontalScroll,
            isAutoHideToolbar = state.autoHideToolbar,
            isScrubberOnScroll = state.scrubberOnScroll,
            isTapToTurnPage = state.tapToTurnPage,
            isBookMode = state.isBookMode,
            isBookTurnSound = state.bookTurnSound,
            onScrollModeChange = { mode ->
                viewModel.onAction(ReaderAction.SetScrollMode(mode))
            },
            onSnapToggle = { enabled ->
                viewModel.onAction(ReaderAction.SetSnapEnabled(enabled))
            },
            onLockHorizontalScrollToggle = { enabled ->
                viewModel.onAction(ReaderAction.SetLockHorizontalScroll(enabled))
            },
            onAutoHideToolbarToggle = { enabled ->
                viewModel.onAction(ReaderAction.SetAutoHideToolbar(enabled))
            },
            onScrubberOnScrollToggle = { enabled ->
                viewModel.onAction(ReaderAction.SetScrubberOnScroll(enabled))
            },
            onTapToTurnPageToggle = { enabled ->
                viewModel.onAction(ReaderAction.SetTapToTurnPage(enabled))
            },
            onBookModeToggle = { enabled ->
                openRedPinHighlights = emptyList()
                viewModel.onAction(ReaderAction.SetBookMode(enabled))
            },
            onBookTurnSoundToggle = { enabled ->
                viewModel.onAction(ReaderAction.SetBookTurnSound(enabled))
            },
            onDismiss = { viewModel.onAction(ReaderAction.HideViewModeSheet) }
        )
    }

    // Zoom Sheet
    if (state.isZoomSheetVisible) {
        ZoomSheet(
            currentZoom = state.zoom,
            currentOrientation = state.screenOrientation,
            currentDoubleTapZoom = state.doubleTapZoom,
            onZoomIn = { viewModel.onAction(ReaderAction.ZoomIn) },
            onZoomOut = { viewModel.onAction(ReaderAction.ZoomOut) },
            onZoomPreset = { preset ->
                when (preset) {
                    ZoomPreset.FIT_PAGE -> viewModel.onAction(ReaderAction.ZoomFitPage)
                    ZoomPreset.FIT_WIDTH -> viewModel.onAction(ReaderAction.ZoomFitWidth)
                    ZoomPreset.ACTUAL_SIZE -> viewModel.onAction(ReaderAction.ZoomActualSize)
                }
            },
            onOrientationChange = { orientation ->
                viewModel.onAction(ReaderAction.SetScreenOrientation(orientation))
            },
            onDoubleTapZoomChange = { zoom ->
                viewModel.onAction(ReaderAction.SetDoubleTapZoom(zoom))
            },
            onDismiss = { viewModel.onAction(ReaderAction.HideZoomSheet) }
        )
    }

    // Display Sheet
    if (state.isDisplaySheetVisible) {
        DisplaySheet(
            brightness = state.brightness,
            keepScreenOn = state.keepScreenOn,
            keepImageColors = state.keepImageColors,
            currentTheme = state.readingTheme,
            onBrightnessChange = { viewModel.onAction(ReaderAction.SetBrightness(it)) },
            onKeepScreenOnChange = { viewModel.onAction(ReaderAction.SetKeepScreenOn(it)) },
            onKeepImageColorsChange = { viewModel.onAction(ReaderAction.SetKeepImageColors(it)) },
            onThemeChange = { viewModel.onAction(ReaderAction.SetReadingTheme(it)) },
            onDismiss = { viewModel.onAction(ReaderAction.HideDisplaySheet) }
        )
    }

    // Bookmarks Sheet
    if (state.isBookmarksSheetVisible) {
        BookmarksSheet(
            bookmarks = state.bookmarks,
            currentPage = state.currentPage,
            onBookmarkClick = { bookmark ->
                viewModel.onAction(ReaderAction.GoToBookmark(bookmark))
            },
            onDeleteBookmark = { bookmark ->
                viewModel.onAction(ReaderAction.DeleteBookmark(bookmark))
            },
            onDismiss = { viewModel.onAction(ReaderAction.HideBookmarksSheet) }
        )
    }

    // Highlights Sheet
    if (state.isHighlightsSheetVisible) {
        HighlightsSheet(
            highlights = state.allHighlights,
            currentPage = state.currentPage,
            onHighlightClick = { highlight ->
                viewModel.onAction(ReaderAction.GoToHighlight(highlight.id))
            },
            onDeleteHighlight = { highlight ->
                viewModel.onAction(ReaderAction.DeleteHighlight(highlight.id))
            },
            onEditNote = { highlight ->
                noteEditingHighlight = highlight
            },
            onDismiss = { viewModel.onAction(ReaderAction.HideHighlightsSheet) },
            initialQuery = state.highlightsSheetQuery
        )
    }

    pendingStickyCoords?.let { (pageIdx, x, y) ->
        StickyNoteEditorDialog(
            initialText = "",
            initialImagePath = null,
            isEditing = false,
            onSave = { text, imagePath ->
                viewModel.onAction(ReaderAction.AddStickyNote(pageIdx, text, x, y, imagePath))
                pendingStickyCoords = null
                viewModel.onAction(ReaderAction.CancelStickyNotePlacement)
            },
            onDelete = null,
            onDismiss = {
                pendingStickyCoords = null
                viewModel.onAction(ReaderAction.CancelStickyNotePlacement)
            }
        )
    }

    state.viewingStickyNote?.let { note ->
        StickyNotePaperViewerDialog(
            note = note,
            onEdit = if (note.isEditable) {
                {
                    editingStickyNote = note
                    viewModel.onAction(ReaderAction.CloseStickyNoteViewer)
                }
            } else null,
            onDismiss = {
                viewModel.onAction(ReaderAction.CloseStickyNoteViewer)
            }
        )
    }

    editingStickyNote?.let { note ->
        StickyNoteEditorDialog(
            initialText = note.text,
            initialImagePath = note.imagePath,
            isEditing = true,
            onSave = { text, imagePath ->
                viewModel.onAction(ReaderAction.EditStickyNote(note.id, text, imagePath))
                editingStickyNote = null
            },
            onDelete = {
                viewModel.onAction(ReaderAction.DeleteStickyNote(note.id))
                editingStickyNote = null
            },
            onDismiss = { editingStickyNote = null }
        )
    }

    noteEditingHighlight?.let { highlight ->
        ImeSafeNoteDialog(
            title = stringResource(R.string.highlight_note_title),
            initialText = highlight.note.orEmpty(),
            label = stringResource(R.string.highlight_note_label),
            placeholder = stringResource(R.string.highlight_note_placeholder),
            subtitleQuote = highlight.preview,
            showDelete = !highlight.note.isNullOrBlank(),
            allowEmptySave = true,
            deleteContentDescription = stringResource(R.string.remove_note),
            onSave = { draftText ->
                viewModel.onAction(ReaderAction.SetHighlightNote(highlight.id, draftText))
                noteEditingHighlight = null
            },
            onDelete = {
                viewModel.onAction(ReaderAction.SetHighlightNote(highlight.id, null))
                noteEditingHighlight = null
            },
            onDismiss = { noteEditingHighlight = null }
        )
    }

    if (state.isSignSaveConfirmVisible) {
        AlertDialog(
            onDismissRequest = { viewModel.onAction(ReaderAction.DismissSignSaveConfirm) },
            title = { Text(stringResource(R.string.sign_save_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.sign_save_confirm_body,
                        viewModel.getDocumentFileName()
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.onAction(ReaderAction.SaveSignedInPlace) },
                    shape = RoundedCornerShape(8.dp)
                ) { Text(stringResource(R.string.sign_save_confirm_action)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.onAction(ReaderAction.DismissSignSaveConfirm) }
                ) { Text(stringResource(R.string.sign_save_confirm_cancel)) }
            }
        )
    }

    if (state.isSignatureSheetVisible) {
        SignatureSheet(
            placed = state.placedSignatureList,
            saved = state.savedSignatures,
            canSaveInPlace = state.canSaveInPlace,
            onPlaceSaved = { viewModel.onAction(ReaderAction.PlaceSavedSignature(it)) },
            onDeleteSaved = { viewModel.onAction(ReaderAction.DeleteSavedSignature(it)) },
            onRemovePlaced = { viewModel.onAction(ReaderAction.RemovePlacedSignature(it)) },
            onGoToPlaced = { viewModel.onAction(ReaderAction.GoToPlacedSignature(it.pageIndex)) },
            onCaptured = { bitmap, remember -> viewModel.onSignatureCaptured(bitmap, remember) },
            onSaveIntoFile = { viewModel.onAction(ReaderAction.ConfirmSaveSignedInPlace) },
            onSaveAsCopy = { viewModel.onAction(ReaderAction.SaveSignedCopy) },
            onRemoveAll = { viewModel.onAction(ReaderAction.DiscardSignatures) },
            onDismiss = { viewModel.onAction(ReaderAction.HideSignatureSheet) }
        )
    }

    // Tools for this document, from More Options
    if (state.isToolsSheetVisible) {
        ReaderToolsSheet(
            isPasswordProtected = state.isPasswordProtected,
            onToolClick = { toolId ->
                viewModel.onAction(ReaderAction.HideToolsSheet)
                val path = viewModel.pdfPath
                when (toolId) {
                    "merge" -> navController.navigateToMergeTool(listOf(path))
                    "split" -> navController.navigateToSplitTool(path)
                    "compress" -> navController.navigateToCompressTool(path)
                    "rotate" -> navController.navigateToRotateTool(path)
                    "reorder" -> navController.navigateToReorderTool(path)
                    "lock_pdf" -> navController.navigateToLockTool(path)
                    "unlock_pdf" -> navController.navigateToUnlockTool(path)
                    "remove_pages" -> navController.navigateToRemovePagesTool(path)
                    "watermark" -> navController.navigateToWatermarkTool(path)
                    "page_numbers" -> navController.navigateToPageNumbersTool(path)
                    "pdf_to_img" -> navController.navigateToPdfToImageTool(path)
                }
            },
            onDismiss = { viewModel.onAction(ReaderAction.HideToolsSheet) }
        )
    }

    // More Options Sheet
    if (state.isMoreOptionsSheetVisible) {
        MoreOptionsSheet(
            onHighlightsClick = {
                viewModel.onAction(ReaderAction.ShowHighlightsSheet())
            },
            onSaveWithHighlightsClick = {
                viewModel.onAction(ReaderAction.ShowBakeHighlightsDialog)
            },
            onSaveDecryptedCopyClick = {
                viewModel.onAction(ReaderAction.SaveDecryptedCopy)
            },
            onSignClick = {
                viewModel.onAction(ReaderAction.StartSigning)
            },
            isPasswordProtected = state.isPasswordProtected,
            hasHighlights = state.highlights.isNotEmpty() || state.inkDrawings.isNotEmpty() || state.stickyNotes.isNotEmpty(),
            onBookmarksClick = {
                viewModel.onAction(ReaderAction.ShowBookmarksSheet)
            },
            onAutoScrollClick = {
                viewModel.onAction(ReaderAction.ShowAutoScrollSheet)
            },
            onReadAloudClick = {
                coroutineScope.launch {
                    val pageText = viewModel.extractCurrentPageText()
                    if (pageText.isBlank()) {
                        snackbarHostState.showSnackbar(context.getString(R.string.tts_no_text_found))
                    } else {
                        ttsManager.speakText(
                            rawText = pageText,
                            label = context.getString(R.string.page_current, state.currentPage + 1)
                        )
                    }
                }
            },
            onAiStudyClick = openAiStudy,
            onGoToPageClick = {
                viewModel.onAction(ReaderAction.ShowPageJumpDialog)
            },
            onShareClick = {
                viewModel.onAction(ReaderAction.ShareDocument)
            },
            showTools = state.showTools,
            onToolsClick = {
                viewModel.onAction(ReaderAction.ShowToolsSheet)
            },
            onPrintClick = {
                viewModel.printDocument()
            },
            onDocumentInfoClick = {
                viewModel.onAction(ReaderAction.ShowInfoDialog)
            },
            onDismiss = { viewModel.onAction(ReaderAction.HideMoreOptionsSheet) },
            onClassModeClick = { viewModel.onAction(ReaderAction.ToggleClassMode) },
            onImportAnnotationsJsonClick = {
                importAnnotationsJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onExportAnnotationsJsonClick = {
                exportAnnotationsJsonLauncher.launch(viewModel.getAnnotationsJsonFileName())
            },
            onSavePcStudioClick = {
                savePcStudioLauncher.launch(viewModel.getPcStudioFileName())
            },
            onAreaHighlightClick = {
                viewModel.onAction(ReaderAction.ToggleAreaHighlightMode)
            },
            onOpenSplitViewClick = {
                navController.navigateToSplitViewTool(firstFilePath = path)
            }
        )
    }

    // Auto-Scroll Sheet
    if (state.isAutoScrollSheetVisible) {
        AutoScrollSheet(
            currentSpeed = state.autoScrollSpeed,
            onStartAutoScroll = { speed ->
                viewModel.onAction(ReaderAction.StartAutoScroll(speed))
            },
            onDismiss = { viewModel.onAction(ReaderAction.HideAutoScrollSheet) }
        )
    }

    // Auto-Scroll Overlay (shown when auto-scrolling)
    Box(modifier = Modifier.fillMaxSize()) {
        AutoScrollOverlay(
            isVisible = state.isAutoScrollActive,
            isPaused = state.isAutoScrollPaused,
            currentSpeed = state.autoScrollSpeed,
            onTogglePause = { viewModel.onAction(ReaderAction.ToggleAutoScrollPause) },
            onStop = { viewModel.onAction(ReaderAction.StopAutoScroll) },
            onSpeedChange = { speed -> viewModel.onAction(ReaderAction.SetAutoScrollSpeed(speed)) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 16.dp)
        )
    }

    // Top bar menu panel (slide from right)
    TopBarMenuPanel(
        isVisible = state.isTopBarMenuVisible,
        isFavorite = state.isFavorite,
        onClassModeClick = { viewModel.onAction(ReaderAction.ToggleClassMode) },
        onAiStudyClick = openAiStudy,
        onLockScreenClick = { viewModel.onAction(ReaderAction.LockScreen) },
        onInfoClick = { viewModel.onAction(ReaderAction.ShowInfoDialog) },
        onShareClick = { viewModel.onAction(ReaderAction.ShareDocument) },
        onPrintClick = { viewModel.onAction(ReaderAction.PrintDocument) },
        onOpenWithClick = { viewModel.onAction(ReaderAction.OpenWithExternal) },
        onSaveClick = { viewModel.onAction(ReaderAction.SaveDocumentWithPicker) },
        onFavoriteClick = {
            if (state.isFavorite) {
                viewModel.onAction(ReaderAction.ShowRemoveFavoriteDialog)
            } else {
                viewModel.onAction(ReaderAction.AddToFavorite)
            }
        },
        onDeleteClick = { viewModel.onAction(ReaderAction.ShowDeleteDialog) },
        onDismiss = { viewModel.onAction(ReaderAction.HideTopBarMenu) }
    )

    // Confirmation for writing highlights, ink drawings, and sticky notes into PDF
    if (state.isBakeHighlightsDialogVisible) {
        BakeHighlightsDialog(
            highlightCount = state.highlights.size,
            inkCount = state.inkDrawings.size,
            stickyNoteCount = state.stickyNotes.size,
            shapeCount = state.pointerShapes.size,
            canSaveInPlace = state.canSaveInPlace,
            onConfirm = { viewModel.onAction(ReaderAction.ConfirmBakeHighlights) },
            onConfirmInPlace = { viewModel.onAction(ReaderAction.ConfirmBakeAnnotationsInPlace) },
            onDismiss = { viewModel.onAction(ReaderAction.HideBakeHighlightsDialog) }
        )
    }

    // Remove favourite confirmation sheet
    if (state.isRemoveFavoriteDialogVisible) {
        RemoveFavoriteSheet(
            onConfirm = { viewModel.onAction(ReaderAction.ConfirmRemoveFavorite) },
            onDismiss = { viewModel.onAction(ReaderAction.HideRemoveFavoriteDialog) }
        )
    }

    // AI Study Assistant Sheet
    if (showAiStudySheet) {
        AiStudySheet(
            viewModel = aiStudyViewModel,
            onSpeakText = { textToSpeak ->
                ttsManager.speakText(
                    rawText = textToSpeak,
                    label = context.getString(R.string.ai_study_assistant)
                )
            },
            onOpenInExamTool = { examId ->
                navController.navigateToMcqExamTool(examId)
            },
            onOpenInCreatorTool = { examId ->
                navController.navigateToMcqCreatorTool(examId)
            },
            onDismiss = { showAiStudySheet = false }
        )
    }
}

/**
 * Menu item id for "Highlight" in the text selection menu.
 *
 * Must be stable, since the menu is rebuilt on every prepare pass and items are
 * matched back by id.
 */
private const val MENU_ID_HIGHLIGHT = 0x48_4C_47_31
private const val MENU_ID_ADD_NOTE = 0x48_4C_47_32

/** The Back to page chip's height and gap below the top bar. */
private const val BACK_CHIP_CLEARANCE_DP = 60
