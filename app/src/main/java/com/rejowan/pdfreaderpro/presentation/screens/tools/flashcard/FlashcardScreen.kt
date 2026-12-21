package com.rejowan.pdfreaderpro.presentation.screens.tools.flashcard

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.FlashcardDeck
import com.rejowan.pdfreaderpro.domain.model.FlashcardType
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardScreen(
    navController: NavController,
    viewModel: FlashcardViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingExportJson by remember { mutableStateOf<Pair<String, String>?>(null) }

    // TV Cast presentation mode: landscape orientation lock + keep screen awake + immersive bars
    DisposableEffect(state.phase, state.tvLandscapeLock, activity, view) {
        val window = activity?.window
        if (state.phase == FlashcardPhase.STUDY) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
            if (state.tvLandscapeLock) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
            } else {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importJsonFromUri(uri)
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val pending = pendingExportJson
        pendingExportJson = null
        if (uri != null && pending != null) {
            viewModel.writeJsonToUri(uri, pending.first, pending.second)
        }
    }

    fun launchJsonDownload(fileName: String, jsonContent: String, successLabel: String) {
        pendingExportJson = jsonContent to successLabel
        exportFileLauncher.launch(fileName)
    }

    fun copySampleToClipboard() {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Flashcard CQ Demo JSON", viewModel.sampleTemplate()))
        Toast.makeText(context, "ডেমো JSON কপি হয়েছে!", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.statusMessage ?: state.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeMessages()
        }
    }

    BackHandler(enabled = state.phase == FlashcardPhase.STUDY) {
        if (state.activeCqPartIndex != null) {
            viewModel.closeCqPartFullscreen()
        } else {
            viewModel.exitToHub()
        }
    }

    when (state.phase) {
        FlashcardPhase.HUB -> {
            var fontCardExpanded by remember { mutableStateOf(false) }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = stringResource(R.string.tool_flashcard_cq),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "টিভি কাস্ট ও সৃজনশীল (CQ) প্রশ্নোত্তর",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("flashcard_hub_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.go_back)
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleDarkMode() },
                                modifier = Modifier.testTag("flashcard_hub_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (state.isDarkMode) "লাইট মোড" else "ডার্ক মোড"
                                )
                            }
                            IconButton(
                                onClick = { viewModel.setShowSampleJsonDialog(true) },
                                modifier = Modifier.testTag("flashcard_hub_demo_json")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = "ডেমো JSON ফরম্যাট"
                                )
                            }
                        }
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
                ) {
                    // JSON Import / Paste / Demo Format / Download Row
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("flashcard_import_file_btn")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("JSON ইমপোর্ট", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { viewModel.setShowPasteDialog(true) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("flashcard_paste_json_btn")
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("JSON পেস্ট")
                            }
                            OutlinedButton(
                                onClick = { viewModel.setShowSampleJsonDialog(true) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("flashcard_demo_json_btn")
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ডেমো JSON")
                            }
                            OutlinedButton(
                                onClick = {
                                    launchJsonDownload(
                                        fileName = "all_flashcard_cq_decks.json",
                                        jsonContent = viewModel.encodeAllDecks(),
                                        successLabel = "সব ডেক JSON ডাউনলোড হয়েছে!"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("flashcard_export_all_btn")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("সব ডাউনলোড")
                            }
                        }
                    }

                    // TV Cast Landscape Mode + Dark/Light Theme Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tv,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "টিভি কাস্ট ল্যান্ডস্কেপ মোড",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "স্বয়ংক্রিয় ল্যান্ডস্কেপ, ফুলস্ক্রিন ও বড় উত্তরে ২-পেজ স্প্লিট ভিউ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = state.tvLandscapeLock,
                                    onCheckedChange = { viewModel.toggleTvLandscapeLock() },
                                    modifier = Modifier.testTag("flashcard_tv_landscape_switch")
                                )
                            }
                        }
                    }

                    // Pre-set Font Size Card (Question, Answer, Stimulus)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { fontCardExpanded = !fontCardExpanded }
                                        .testTag("flashcard_font_card_toggle"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FormatSize,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "প্রশ্ন ও উত্তরের ফন্ট সাইজ",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "প্রশ্ন ${state.questionFontSp.toInt()}sp • উত্তর ${state.answerFontSp.toInt()}sp • উদ্দীপক ${state.stimulusFontSp.toInt()}sp",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (fontCardExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null
                                    )
                                }

                                AnimatedVisibility(visible = fontCardExpanded) {
                                    Column(modifier = Modifier.padding(top = 10.dp)) {
                                        FlashcardFontConfigControls(
                                            questionFontSp = state.questionFontSp,
                                            answerFontSp = state.answerFontSp,
                                            stimulusFontSp = state.stimulusFontSp,
                                            onQuestionFontChange = viewModel::setQuestionFontSp,
                                            onAnswerFontChange = viewModel::setAnswerFontSp,
                                            onStimulusFontChange = viewModel::setStimulusFontSp,
                                            onApplyPreset = viewModel::applyFontPreset,
                                            palette = null
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Type Filter Chips
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlashcardTypeFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = state.typeFilter == filter,
                                    onClick = { viewModel.setTypeFilter(filter) },
                                    label = { Text(filter.labelBn, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.testTag("fc_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Deck Cards
                    if (state.filteredDecks.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Style,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "এই ফিল্টারে কোনো ডেক পাওয়া যায়নি",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "ফিল্টার পরিবর্তন করুন অথবা নতুন JSON ফাইল ইমপোর্ট করুন।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(state.filteredDecks, key = { it.id }) { deck ->
                            FlashcardDeckCard(
                                deck = deck,
                                onStart = { viewModel.startDeck(deck) },
                                onDownloadJson = {
                                    val safeName = deck.title
                                        .replace(Regex("[^a-zA-Z0-9\\u0980-\\u09FF._-]"), "_")
                                        .ifBlank { "flashcard_deck" }
                                    launchJsonDownload(
                                        fileName = "$safeName.json",
                                        jsonContent = viewModel.encodeDeck(deck),
                                        successLabel = "'${deck.title}' JSON ডাউনলোড হয়েছে!"
                                    )
                                },
                                onDelete = if (!deck.isBuiltIn) {
                                    { viewModel.deleteDeck(deck) }
                                } else null
                            )
                        }
                    }
                }
            }

            if (state.showPasteDialog) {
                PasteFlashcardJsonDialog(
                    sampleJson = viewModel.sampleTemplate(),
                    errorMessage = state.pasteJsonError,
                    onImport = { viewModel.importJsonFromText(it) },
                    onCopySample = {
                        copySampleToClipboard()
                        viewModel.setShowPasteDialog(false)
                    },
                    onDownloadSample = {
                        launchJsonDownload(
                            fileName = "flashcard_cq_demo_template.json",
                            jsonContent = viewModel.sampleTemplate(),
                            successLabel = "ডেমো JSON ফরম্যাট ডাউনলোড হয়েছে!"
                        )
                    },
                    onDismiss = { viewModel.setShowPasteDialog(false) }
                )
            }

            if (state.showSampleJsonDialog) {
                DemoFlashcardJsonDialog(
                    sampleJson = viewModel.sampleTemplate(),
                    onCopySample = {
                        copySampleToClipboard()
                        viewModel.setShowSampleJsonDialog(false)
                    },
                    onDownloadSample = {
                        launchJsonDownload(
                            fileName = "flashcard_cq_demo_template.json",
                            jsonContent = viewModel.sampleTemplate(),
                            successLabel = "ডেমো JSON ফরম্যাট ডাউনলোড হয়েছে!"
                        )
                        viewModel.setShowSampleJsonDialog(false)
                    },
                    onDismiss = { viewModel.setShowSampleJsonDialog(false) }
                )
            }
        }

        FlashcardPhase.STUDY -> {
            val palette = flashPalette(state.isDarkMode)
            val currentItem = state.currentItem
            val total = state.activeItems.size.coerceAtLeast(1)
            val progress = (state.currentIndex + 1).toFloat() / total.toFloat()

            var controlsVisible by remember { mutableStateOf(true) }
            var interactionTick by remember { mutableLongStateOf(0L) }

            val resetAutoHideTimer: () -> Unit = {
                controlsVisible = true
                interactionTick += 1L
            }
            val toggleControlsVisibility: () -> Unit = {
                if (controlsVisible) {
                    controlsVisible = false
                } else {
                    controlsVisible = true
                    interactionTick += 1L
                }
            }

            // Reset bars briefly when switching card or opening/closing CQ answer page
            LaunchedEffect(state.currentIndex, state.activeCqPartIndex) {
                controlsVisible = true
                interactionTick += 1L
            }

            // Auto-hide top & bottom toolbars after 3 seconds for unobstructed TV casting
            LaunchedEffect(controlsVisible, interactionTick, state.showFontDialog) {
                if (controlsVisible && !state.showFontDialog) {
                    delay(3_000L)
                    controlsVisible = false
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (controlsVisible) 4.dp else 6.dp),
                    verticalArrangement = Arrangement.spacedBy(if (controlsVisible) 4.dp else 0.dp)
                ) {
                    // Ultra-slim TV Cast Top Bar (auto-hides after 3 seconds)
                    AnimatedVisibility(
                        visible = controlsVisible,
                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            resetAutoHideTimer()
                                            viewModel.exitToHub()
                                        },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("flashcard_study_back")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.go_back),
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.activeDeck?.title.orEmpty(),
                                            color = palette.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            lineHeight = 14.sp
                                        )
                                        Text(
                                            text = "${toBengaliDigits(state.currentIndex + 1)}/${toBengaliDigits(total)} • ${currentItem?.type?.labelBn.orEmpty()}",
                                            color = palette.textSecondary,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            lineHeight = 11.sp
                                        )
                                    }

                                    // Ultra-compact A- / A+ font size adjustment for TV cast
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.subtleSurface,
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.height(26.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    resetAutoHideTimer()
                                                    viewModel.adjustActiveTextSize(-2f)
                                                },
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .testTag("flashcard_font_minus")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.TextDecrease,
                                                    contentDescription = "ফন্ট ছোট",
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    resetAutoHideTimer()
                                                    viewModel.adjustActiveTextSize(2f)
                                                },
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .testTag("flashcard_font_plus")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.TextIncrease,
                                                    contentDescription = "ফন্ট বড়",
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            resetAutoHideTimer()
                                            viewModel.toggleTvLandscapeLock()
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("flashcard_rotate_lock_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ScreenRotation,
                                            contentDescription = "ল্যান্ডস্কেপ লক",
                                            tint = if (state.tvLandscapeLock) palette.accent else palette.textSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            resetAutoHideTimer()
                                            viewModel.toggleShuffle()
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("flashcard_shuffle_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = "এলোমেলো করুন",
                                            tint = if (state.isShuffled) palette.accent else palette.textSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            resetAutoHideTimer()
                                            viewModel.setShowFontDialog(true)
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("flashcard_font_dialog_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FormatSize,
                                            contentDescription = "ফন্ট সেটিংস",
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            resetAutoHideTimer()
                                            viewModel.toggleDarkMode()
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("flashcard_study_theme_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = if (palette.isDark) "লাইট মোড" else "ডার্ক মোড",
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp),
                                    color = palette.accent,
                                    trackColor = palette.border
                                )
                            }
                        }
                    }

                    // Active Card Content (expands to fullscreen when bars auto-hide!)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectTapGestures { toggleControlsVisibility() }
                            }
                    ) {
                        if (currentItem != null) {
                            if (currentItem.type == FlashcardType.CREATIVE_CQ) {
                                CreativeQuestionStage(
                                    item = currentItem,
                                    stimulusFontSp = state.stimulusFontSp,
                                    questionFontSp = state.questionFontSp,
                                    palette = palette,
                                    onPartClick = { partIdx ->
                                        resetAutoHideTimer()
                                        viewModel.openCqPartFullscreen(partIdx)
                                    }
                                )
                            } else {
                                FlippableQaCard(
                                    item = currentItem,
                                    isFlipped = state.isFlipped,
                                    questionFontSp = state.questionFontSp,
                                    answerFontSp = state.answerFontSp,
                                    palette = palette,
                                    onFlip = {
                                        resetAutoHideTimer()
                                        viewModel.toggleFlip()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // Ultra-slim Bottom Navigation Bar (auto-hides after 3 seconds)
                    AnimatedVisibility(
                        visible = controlsVisible,
                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    resetAutoHideTimer()
                                    viewModel.previousCard()
                                },
                                enabled = state.currentIndex > 0,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("flashcard_prev_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("আগেরটি", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Button(
                                onClick = {
                                    resetAutoHideTimer()
                                    viewModel.nextCard()
                                },
                                enabled = state.currentIndex < total - 1,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("flashcard_next_btn")
                            ) {
                                Text("পরেরটি", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                // Fullscreen Answer Sheet with Smart 2-Page Split View for Creative Question (ক, খ, গ, ঘ)
                val cqPartIndex = state.activeCqPartIndex
                val cqPart = if (currentItem?.type == FlashcardType.CREATIVE_CQ && cqPartIndex != null) {
                    currentItem.cqParts.getOrNull(cqPartIndex)
                } else null

                AnimatedVisibility(
                    visible = cqPart != null && cqPartIndex != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    if (cqPart != null && cqPartIndex != null && currentItem != null) {
                        CqPartFullscreenAnswerOverlay(
                            allParts = currentItem.cqParts,
                            partIndex = cqPartIndex,
                            questionFontSp = state.questionFontSp,
                            answerFontSp = state.answerFontSp,
                            palette = palette,
                            answerViewMode = state.answerViewMode,
                            controlsVisible = controlsVisible,
                            onUserInteraction = resetAutoHideTimer,
                            onToggleControls = toggleControlsVisibility,
                            onSelectPart = { idx ->
                                resetAutoHideTimer()
                                viewModel.openCqPartFullscreen(idx)
                            },
                            onBack = {
                                resetAutoHideTimer()
                                viewModel.closeCqPartFullscreen()
                            },
                            onAdjustAnswerFont = { delta ->
                                resetAutoHideTimer()
                                viewModel.adjustAnswerFont(delta)
                            },
                            onCycleViewMode = {
                                resetAutoHideTimer()
                                viewModel.cycleAnswerViewMode()
                            },
                            onToggleDarkMode = {
                                resetAutoHideTimer()
                                viewModel.toggleDarkMode()
                            }
                        )
                    }
                }

                // Subtle floating reveal button when toolbars are auto-hidden
                AnimatedVisibility(
                    visible = !controlsVisible,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.surface.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = resetAutoHideTimer)
                            .testTag("flashcard_reveal_controls_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UnfoldMore,
                                contentDescription = "মেনু দেখুন",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "মেনু",
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (state.showFontDialog) {
                    FlashcardFontQuickDialog(
                        questionFontSp = state.questionFontSp,
                        answerFontSp = state.answerFontSp,
                        stimulusFontSp = state.stimulusFontSp,
                        palette = palette,
                        onQuestionFontChange = viewModel::setQuestionFontSp,
                        onAnswerFontChange = viewModel::setAnswerFontSp,
                        onStimulusFontChange = viewModel::setStimulusFontSp,
                        onApplyPreset = viewModel::applyFontPreset,
                        onDismiss = { viewModel.setShowFontDialog(false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardDeckCard(
    deck: FlashcardDeck,
    onStart: () -> Unit,
    onDownloadJson: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flashcard_deck_card_${deck.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deck.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(deck.subject)
                            if (deck.chapter.isNotBlank()) {
                                append(" • ")
                                append(deck.chapter)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDownloadJson,
                        modifier = Modifier.testTag("flashcard_deck_download_${deck.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "JSON ডাউনলোড করুন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "ডেক মুছুন",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (deck.description.isNotBlank()) {
                Text(
                    text = deck.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (deck.shortCount > 0) {
                        DeckStatPill("সংক্ষিপ্ত ${deck.shortCount}")
                    }
                    if (deck.comprehensionCount > 0) {
                        DeckStatPill("অনুধাবন ${deck.comprehensionCount}")
                    }
                    if (deck.cqCount > 0) {
                        DeckStatPill("সৃজনশীল ${deck.cqCount}")
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("flashcard_deck_start_${deck.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("শুরু করুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DeckStatPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
