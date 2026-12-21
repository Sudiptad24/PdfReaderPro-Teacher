package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.data.local.GradeAudioConfig
import com.rejowan.pdfreaderpro.data.local.GradeAudioStore
import com.rejowan.pdfreaderpro.domain.model.ExamMode
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqJsonCodec
import com.rejowan.pdfreaderpro.presentation.components.GradeAudioConfigSheet
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToMcqCreatorTool
import com.rejowan.pdfreaderpro.presentation.theme.resolveFontFamilyForText
import com.rejowan.pdfreaderpro.util.GradeAudioPlayer
import com.rejowan.pdfreaderpro.util.TextToSpeechHelper
import com.rejowan.pdfreaderpro.util.findActivity
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LibraryMusic
import java.util.Locale
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

private val ExamAccent = Color(0xFF26C6DA)
private val PracticeAccent = Color(0xFF4CAF50)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun McqExamScreen(
    navController: NavController,
    initialExamId: String? = null,
    viewModel: McqExamViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isLifecycleResumed by remember { mutableStateOf(true) }
    var isTtsSpeaking by remember { mutableStateOf(false) }
    var isCustomAudioPlaying by remember { mutableStateOf(false) }
    var showGradeAudioSheet by remember { mutableStateOf(false) }
    var lastHandledSpeakTrigger by remember { mutableLongStateOf(0L) }
    var lastHandledResultAudioFxId by remember { mutableLongStateOf(0L) }
    var greetingSpokenForSession by remember(state.activeQuestions) { mutableStateOf(false) }

    val latestState by rememberUpdatedState(state)
    val gradeAudioStore: GradeAudioStore = koinInject()
    val gradeAudioConfig by gradeAudioStore.configFlow.collectAsState(initial = GradeAudioConfig())
    val ttsHelper = remember(context) { TextToSpeechHelper(context) }
    val gradeAudioPlayer = remember { GradeAudioPlayer() }

    LaunchedEffect(Unit) {
        viewModel.setResultAudioHandledExternally(true)
    }
    val voiceCoordinatorHolder = remember { arrayOfNulls<McqVoiceCoordinator>(1) }
    val voiceCoordinator = remember(context) {
        McqVoiceCoordinator(
            context = context,
            onHypotheses = { hypotheses, isPartial ->
                when (latestState.phase) {
                    McqExamPhase.ACTIVE -> {
                        val matched = viewModel.onVoiceHypotheses(hypotheses, isPartial)
                        if (matched && isPartial) {
                            voiceCoordinatorHolder[0]?.notifyCommandMatched()
                        }
                    }
                    McqExamPhase.RESULT -> if (!isPartial) {
                        viewModel.onResultVoiceHypotheses(hypotheses)
                    }
                    McqExamPhase.SETUP -> Unit
                }
            },
            onStatusChanged = { status, partial ->
                viewModel.updateVoiceUiStatus(status, partial)
            }
        ).also { voiceCoordinatorHolder[0] = it }
    }

    LaunchedEffect(voiceCoordinator.isRecognitionAvailable) {
        viewModel.updateVoiceServiceAvailability(voiceCoordinator.isRecognitionAvailable)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.setVoiceControlEnabled(true)
        } else {
            viewModel.setVoiceControlEnabled(false)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.mcq_voice_permission_denied))
            }
        }
    }

    val requestEnableOrToggleVoice: (enableRequested: Boolean) -> Unit = { enableRequested ->
        if (!enableRequested) {
            viewModel.setVoiceControlEnabled(false)
        } else if (!voiceCoordinator.isRecognitionAvailable) {
            viewModel.updateVoiceServiceAvailability(false)
            viewModel.setVoiceControlEnabled(false)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.mcq_voice_service_missing))
            }
        } else {
            val grantedNow = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            hasMicPermission = grantedNow
            if (grantedNow) {
                viewModel.setVoiceControlEnabled(true)
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val onToggleActiveMic: () -> Unit = {
        val current = latestState
        if (!current.voiceControlEnabled) {
            requestEnableOrToggleVoice(true)
        } else {
            viewModel.toggleVoiceMute()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isLifecycleResumed = true
                    hasMicPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    isLifecycleResumed = false
                    ttsHelper.stop()
                    gradeAudioPlayer.stop()
                    isCustomAudioPlaying = false
                    isTtsSpeaking = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            gradeAudioPlayer.release()
            ttsHelper.shutdown()
            voiceCoordinator.destroy()
        }
    }

    // Read question & options aloud automatically when Read-Aloud is enabled, or when user/voice requests Repeat
    LaunchedEffect(
        state.phase,
        state.currentQuestion?.id,
        state.readQuestionsAloud,
        state.manualSpeakTriggerId,
        isLifecycleResumed
    ) {
        if (state.phase != McqExamPhase.ACTIVE || !isLifecycleResumed) {
            ttsHelper.stop()
            isTtsSpeaking = false
            return@LaunchedEffect
        }
        val question = state.currentQuestion ?: return@LaunchedEffect
        val manualTriggered = state.manualSpeakTriggerId > lastHandledSpeakTrigger
        if (manualTriggered) {
            lastHandledSpeakTrigger = state.manualSpeakTriggerId
        }
        if (state.readQuestionsAloud || manualTriggered) {
            val baseQuestionSpeech = McqVoiceCommandParser.buildQuestionSpeechText(
                question = question,
                questionNumber = state.currentQuestionIndex + 1,
                preferredMode = state.voiceLanguageMode
            )
            val speechText = if (
                state.currentQuestionIndex == 0 &&
                state.showHeroGreeting &&
                !greetingSpokenForSession &&
                state.readQuestionsAloud
            ) {
                greetingSpokenForSession = true
                val studentName = state.mascotConfig.studentName.trim().ifBlank {
                    context.getString(R.string.mcq_mascot_default_student)
                }
                val customLine = state.mascotConfig.customGreeting.trim().ifBlank {
                    context.getString(R.string.mcq_mascot_default_greeting)
                }
                val hello = context.getString(R.string.mcq_mascot_hello_format, studentName)
                "$hello $customLine $baseQuestionSpeech"
            } else {
                baseQuestionSpeech
            }
            val locale = if (McqVoiceCommandParser.hasBengaliScript(speechText)) {
                Locale("bn", "BD")
            } else {
                Locale.US
            }
            isTtsSpeaking = true
            ttsHelper.speak(
                text = speechText,
                preferredLocale = locale,
                onDone = {
                    mainHandler.post { isTtsSpeaking = false }
                }
            )
        } else {
            ttsHelper.stop()
            isTtsSpeaking = false
        }
    }

    // Offline per-grade custom device audio playback on solo Result screen & Battle Winner Podium
    val currentResultGradeInfo = remember(
        state.phase,
        state.isBattleMode,
        state.correctCount,
        state.activeQuestions.size,
        state.battlePlayers
    ) {
        if (state.isBattleMode) {
            state.rankedBattlePlayers.firstOrNull()?.gradeInfo ?: computeMcqGrade(0, 1)
        } else {
            computeMcqGrade(state.correctCount, state.activeQuestions.size.coerceAtLeast(1))
        }
    }
    val customSlotForResult = gradeAudioConfig.slotFor(currentResultGradeInfo.grade)

    val playOrStopResultCustomAudio: () -> Unit = {
        val slot = gradeAudioConfig.slotFor(currentResultGradeInfo.grade)
        if (isCustomAudioPlaying) {
            gradeAudioPlayer.stop()
            isCustomAudioPlaying = false
            isTtsSpeaking = false
        } else if (slot != null) {
            gradeAudioPlayer.playFile(
                filePath = slot.filePath,
                onPlayingChanged = { playing ->
                    isCustomAudioPlaying = playing
                    isTtsSpeaking = playing
                },
                onError = { msg ->
                    isCustomAudioPlaying = false
                    isTtsSpeaking = false
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )
        } else {
            // Fall back to built-in celebratory / sad-ice tone if no custom file assigned
            viewModel.playResultFallbackTone(isPositive = currentResultGradeInfo.percentage >= 50 || state.isBattleMode)
        }
    }

    LaunchedEffect(
        state.phase,
        state.resultFxTriggerId,
        state.isMuted,
        isLifecycleResumed
    ) {
        if (state.phase != McqExamPhase.RESULT) {
            gradeAudioPlayer.stop()
            isCustomAudioPlaying = false
            return@LaunchedEffect
        }
        if (!isLifecycleResumed) return@LaunchedEffect
        if (state.resultFxTriggerId > lastHandledResultAudioFxId) {
            lastHandledResultAudioFxId = state.resultFxTriggerId
            if (!state.isMuted) {
                val slot = gradeAudioConfig.slotFor(currentResultGradeInfo.grade)
                if (slot != null && gradeAudioConfig.autoPlayOnResult) {
                    gradeAudioPlayer.playFile(
                        filePath = slot.filePath,
                        onPlayingChanged = { playing ->
                            isCustomAudioPlaying = playing
                            isTtsSpeaking = playing
                        },
                        onError = {
                            isCustomAudioPlaying = false
                            isTtsSpeaking = false
                            if (gradeAudioConfig.fallbackToBuiltInTone) {
                                viewModel.playResultFallbackTone(
                                    isPositive = currentResultGradeInfo.percentage >= 50 || state.isBattleMode
                                )
                            }
                        }
                    )
                } else if (gradeAudioConfig.fallbackToBuiltInTone) {
                    viewModel.playResultFallbackTone(
                        isPositive = currentResultGradeInfo.percentage >= 50 || state.isBattleMode
                    )
                }
            }
        }
    }

    // Coordinate continuous hands-free SpeechRecognizer across ACTIVE quiz & RESULT scorecard phases
    LaunchedEffect(
        state.phase,
        state.voiceControlEnabled,
        state.isVoiceMuted,
        isTtsSpeaking,
        isLifecycleResumed,
        hasMicPermission,
        state.voiceLanguageMode,
        state.currentQuestion?.id
    ) {
        val activeEnabled = (state.phase == McqExamPhase.ACTIVE || state.phase == McqExamPhase.RESULT) &&
            state.voiceControlEnabled &&
            isLifecycleResumed &&
            hasMicPermission
        voiceCoordinator.updateSessionConfig(
            enabled = activeEnabled,
            muted = state.isVoiceMuted,
            ttsSpeaking = isTtsSpeaking,
            langMode = state.voiceLanguageMode,
            questionContainsBengali = state.phase == McqExamPhase.RESULT ||
                McqVoiceCommandParser.hasBengaliScript(state.currentQuestion?.question.orEmpty()) ||
                (state.currentQuestion?.options?.any { McqVoiceCommandParser.hasBengaliScript(it) } == true)
        )
    }

    LaunchedEffect(initialExamId) {
        viewModel.selectExamByIdIfPresent(initialExamId)
    }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.statusMessage ?: state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessages()
    }

    // Automatically launch Landscape Teacher Presentation Mode + Keep Screen On during active quiz & result studio
    val isLandscapeStudioPhase = state.phase == McqExamPhase.ACTIVE || state.phase == McqExamPhase.RESULT
    DisposableEffect(isLandscapeStudioPhase) {
        if (isLandscapeStudioPhase && activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                activity.window.attributes = activity.window.attributes.apply {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
            }
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (isLandscapeStudioPhase && activity != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = state.phase != McqExamPhase.SETUP) {
        when (state.phase) {
            McqExamPhase.ACTIVE -> {
                if (state.isPaletteVisible) {
                    viewModel.togglePalette()
                } else {
                    viewModel.returnToSetup()
                }
            }
            McqExamPhase.RESULT -> {
                if (state.isReviewFullscreen) {
                    viewModel.setReviewFullscreen(false)
                } else {
                    viewModel.returnToSetup()
                }
            }
            McqExamPhase.SETUP -> Unit
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importJsonFromUri(it) }
    }

    when (state.phase) {
        McqExamPhase.ACTIVE -> {
            LandscapeTeacherQuizStage(
                state = state,
                onSelectAnswer = viewModel::selectAnswer,
                onClearAnswer = { viewModel.clearCurrentAnswer() },
                onRevealExplanation = viewModel::revealCurrentExplanationForTeaching,
                onToggleShowAllOptions = viewModel::toggleShowAllOptionsInMistakeReview,
                onPrevious = viewModel::previousQuestion,
                onNextOrFinish = viewModel::nextQuestion,
                onFinishNow = { viewModel.finishQuiz(timedOut = false) },
                onConfirmSubmit = viewModel::confirmVoiceSubmit,
                onCancelSubmit = viewModel::cancelVoiceSubmit,
                onGoToQuestion = viewModel::goToQuestion,
                onToggleScratchTool = viewModel::setScratchTool,
                onToggleMute = viewModel::toggleMute,
                onToggleVoiceMic = onToggleActiveMic,
                onCycleVoiceLanguage = viewModel::cycleVoiceLanguageMode,
                onToggleReadAloud = viewModel::toggleReadQuestionsAloud,
                onSpeakCurrentQuestion = viewModel::triggerSpeakCurrentQuestion,
                onTogglePalette = viewModel::togglePalette,
                onExitToSetup = viewModel::returnToSetup,
                isTtsSpeaking = isTtsSpeaking,
                onDismissHeroGreeting = viewModel::dismissHeroGreeting,
                onDismissBattleHandoff = viewModel::dismissBattleHandoff,
                onAcceptBattleChallenge = viewModel::acceptBattleChallenge,
                onDeclineBattleChallenge = viewModel::declineBattleChallenge
            )
        }

        McqExamPhase.RESULT -> {
            if (state.isBattleMode) {
                BattlePodiumScreen(
                    state = state,
                    isCustomAudioPlaying = isCustomAudioPlaying,
                    hasCustomAudioForChampion = customSlotForResult != null,
                    onToggleChampionAudio = playOrStopResultCustomAudio,
                    onRematch = viewModel::rematchBattle,
                    onReturnToHub = viewModel::returnToSetup
                )
            } else {
                QuizScorecardScreen(
                    state = state,
                    onToggleMistakesOnly = viewModel::setShowMistakesOnlyInReview,
                    onRetryMistakes = viewModel::retryMistakesOnly,
                    onRetakeFull = { viewModel.startQuiz() },
                    onBackToSetup = viewModel::returnToSetup,
                    isTtsSpeaking = isTtsSpeaking || isCustomAudioPlaying,
                    hasCustomAudioForGrade = customSlotForResult != null,
                    onToggleVoiceMic = onToggleActiveMic,
                    onToggleReviewFullscreen = viewModel::toggleReviewFullscreen,
                    onReplayTeacherAdvice = playOrStopResultCustomAudio
                )
            }
        }

        McqExamPhase.SETUP -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = stringResource(R.string.tool_mcq_exam),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = stringResource(R.string.mcq_exam_hub_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("mcq_exam_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.go_back)
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showGradeAudioSheet = true },
                                modifier = Modifier.testTag("mcq_setup_grade_audio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = "গ্রেড অনুযায়ী কাস্টম অডিও"
                                )
                            }
                            IconButton(
                                onClick = viewModel::toggleMute,
                                modifier = Modifier.testTag("mcq_setup_sound_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.isMuted) {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = stringResource(R.string.mcq_toggle_sound)
                                )
                            }
                            IconButton(
                                onClick = { navController.navigateToMcqCreatorTool(null) },
                                modifier = Modifier.testTag("mcq_hub_create_new")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.tool_mcq_creator)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 780.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Import Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier.testTag("mcq_import_file_button")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_import_json_file))
                            }

                            OutlinedButton(
                                onClick = viewModel::showPasteDialog,
                                modifier = Modifier.testTag("mcq_import_paste_button")
                            ) {
                                Icon(Icons.Rounded.ContentPasteGo, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mcq_paste_json))
                            }

                            OutlinedButton(
                                onClick = { navController.navigateToMcqCreatorTool(null) },
                                modifier = Modifier.testTag("mcq_open_creator_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.tool_mcq_creator))
                            }
                        }

                        // Mode Switcher: Practice Mode vs Exam Mode (Timed from JSON)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.mcq_select_mode_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ModeOptionCard(
                                        title = stringResource(R.string.mcq_mode_practice),
                                        subtitle = stringResource(R.string.mcq_mode_practice_desc),
                                        icon = Icons.Rounded.School,
                                        accent = PracticeAccent,
                                        selected = state.mode == ExamMode.PRACTICE,
                                        onClick = { viewModel.setMode(ExamMode.PRACTICE) },
                                        testTag = "mcq_mode_practice_card",
                                        modifier = Modifier.weight(1f)
                                    )
                                    ModeOptionCard(
                                        title = stringResource(R.string.mcq_mode_exam),
                                        subtitle = stringResource(R.string.mcq_mode_exam_desc),
                                        icon = Icons.Rounded.Timer,
                                        accent = ExamAccent,
                                        selected = state.mode == ExamMode.EXAM,
                                        onClick = { viewModel.setMode(ExamMode.EXAM) },
                                        testTag = "mcq_mode_exam_card",
                                        modifier = Modifier.weight(1f)
                                    )
                                    ModeOptionCard(
                                        title = "ব্যাটেল (VS)",
                                        subtitle = "২–৪ জন প্রতিযোগিতা",
                                        icon = Icons.Rounded.EmojiEvents,
                                        accent = Color(0xFFFFCA28),
                                        selected = state.mode == ExamMode.BATTLE,
                                        onClick = { viewModel.setMode(ExamMode.BATTLE) },
                                        testTag = "mcq_mode_battle_card",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Subject & Chapter Filters
                        if (state.subjects.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.mcq_filter_subject),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = state.selectedSubjectFilter == null,
                                        onClick = { viewModel.setSubjectFilter(null) },
                                        label = { Text(stringResource(R.string.all_selected)) }
                                    )
                                    state.subjects.forEach { subj ->
                                        FilterChip(
                                            selected = state.selectedSubjectFilter == subj,
                                            onClick = { viewModel.setSubjectFilter(subj) },
                                            label = { Text(subj) }
                                        )
                                    }
                                }

                                if (state.chaptersForSubjectFilter.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = state.selectedChapterFilter == null,
                                            onClick = { viewModel.setChapterFilter(null) },
                                            label = { Text(stringResource(R.string.mcq_all_chapters)) }
                                        )
                                        state.chaptersForSubjectFilter.forEach { ch ->
                                            FilterChip(
                                                selected = state.selectedChapterFilter == ch,
                                                onClick = { viewModel.setChapterFilter(ch) },
                                                label = { Text(ch) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Exam Paper Library Cards
                        Text(
                            text = stringResource(R.string.mcq_available_papers),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.filteredExams.forEach { exam ->
                                ExamPaperCard(
                                    paper = exam,
                                    isSelected = state.selectedExam?.id == exam.id,
                                    onSelect = { viewModel.selectExam(exam) },
                                    onEdit = { navController.navigateToMcqCreatorTool(exam.id) },
                                    onDelete = if (!exam.isBuiltIn) {
                                        { viewModel.deleteExam(exam.id) }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }

                        // Session Controls: Battle Setup OR Solo Session Config
                        if (state.mode == ExamMode.BATTLE) {
                            BattleSetupCard(
                                state = state,
                                onPlayerCountChange = viewModel::setBattlePlayerCount,
                                onPlayerNameChange = viewModel::updateBattlePlayerName,
                                onPlayerMascotChange = viewModel::updateBattlePlayerMascot,
                                onPlayerPaletteCycle = viewModel::updateBattlePlayerPalette,
                                onQuestionsPerPlayerChange = viewModel::setBattleQuestionsPerPlayer,
                                onTurnTimerChange = viewModel::setBattleTurnTimerSeconds,
                                onSpeedBonusChange = viewModel::setBattleSpeedBonus,
                                onNegativeMarkingChange = viewModel::setBattleNegativeMarking,
                                onChallengeModeChange = viewModel::setBattleChallengeMode,
                                onChallengePenaltyChange = viewModel::setBattleChallengePenalty
                            )
                        } else if (state.selectedExam != null && state.availableQuestionCount > 0) {
                            SessionConfigCard(
                                availableCount = state.availableQuestionCount,
                                selectedCount = state.effectiveQuestionCount,
                                shuffleQuestions = state.shuffleQuestions,
                                shuffleOptions = state.shuffleOptions,
                                isExamMode = state.mode == ExamMode.EXAM,
                                examTimerSeconds = state.selectedExam!!.effectiveTimerSeconds,
                                onSelectCount = viewModel::setRequestedQuestionCount,
                                onToggleShuffleQuestions = viewModel::setShuffleQuestions,
                                onToggleShuffleOptions = viewModel::setShuffleOptions
                            )
                        }

                        // Pre-Exam Question & Option Typography Scale Control (Small / Medium / Large + Custom Slider)
                        FontScaleControlCard(
                            fontScale = state.fontScale,
                            sampleQuestion = state.availableQuestionsForSelection.firstOrNull()?.question
                                ?: stringResource(R.string.mcq_preview_sample_question),
                            sampleOptionA = state.availableQuestionsForSelection.firstOrNull()?.options?.getOrNull(0)
                                ?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.mcq_preview_sample_opt_a),
                            sampleOptionB = state.availableQuestionsForSelection.firstOrNull()?.options?.getOrNull(1)
                                ?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.mcq_preview_sample_opt_b),
                            onFontScaleChange = viewModel::setFontScale
                        )

                        // Hands-Free Bilingual Voice Control & Question Read-Aloud Setup Card
                        VoiceControlSetupCard(
                            voiceEnabled = state.voiceControlEnabled,
                            readAloudEnabled = state.readQuestionsAloud,
                            languageMode = state.voiceLanguageMode,
                            serviceAvailable = state.isSpeechServiceAvailable,
                            onToggleVoiceEnabled = requestEnableOrToggleVoice,
                            onToggleReadAloud = viewModel::setReadQuestionsAloud,
                            onSelectLanguageMode = viewModel::setVoiceLanguageMode
                        )

                        // Solo Animated Mascot Character, Color Theme & Personalized Q1 Hero Greeting
                        if (state.mode != ExamMode.BATTLE) {
                            MascotSetupCard(
                                config = state.mascotConfig,
                                onSelectGender = viewModel::setMascotGender,
                                onSelectPalette = viewModel::setMascotPalette,
                                onStudentNameChange = viewModel::setMascotStudentName,
                                onGreetingChange = viewModel::setMascotCustomGreeting
                            )
                        }

                        // Big Landscape Teacher Mode Launch CTA
                        Button(
                            onClick = { viewModel.startQuiz() },
                            enabled = state.selectedExam != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when (state.mode) {
                                    ExamMode.EXAM -> ExamAccent
                                    ExamMode.BATTLE -> Color(0xFFFFCA28)
                                    ExamMode.PRACTICE -> PracticeAccent
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("mcq_start_button")
                        ) {
                            Icon(
                                imageVector = if (state.mode == ExamMode.BATTLE) {
                                    Icons.Rounded.EmojiEvents
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = null,
                                tint = Color(0xFF061B1E),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (state.mode) {
                                    ExamMode.EXAM -> stringResource(R.string.mcq_start_landscape_exam)
                                    ExamMode.BATTLE -> "ব্যাটেল শুরু করুন (${state.battleConfig.playerCount} জন VS)"
                                    ExamMode.PRACTICE -> stringResource(R.string.mcq_start_landscape_practice)
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF061B1E)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            if (showGradeAudioSheet) {
                GradeAudioConfigSheet(
                    gradeAudioStore = gradeAudioStore,
                    onDismiss = { showGradeAudioSheet = false }
                )
            }

            if (state.isPasteDialogVisible) {
                PasteImportDialog(
                    input = state.pasteJsonInput,
                    error = state.pasteJsonError,
                    onInputChange = viewModel::updatePasteJsonInput,
                    onCopySample = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("MCQ JSON Sample", McqJsonCodec.sampleJsonTemplate()))
                    },
                    onImport = viewModel::importPastedJson,
                    onDismiss = viewModel::hidePasteDialog
                )
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExamPaperCard(
    paper: McqExamPaper,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) ExamAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) ExamAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("mcq_paper_card_${paper.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ExamAccent.copy(alpha = 0.16f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = null,
                        tint = ExamAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = paper.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val chapterPart = if (paper.chapter.isNotBlank()) " • ${paper.chapter}" else ""
                Text(
                    text = "${paper.subject}$chapterPart • ${paper.questions.size} MCQs • ${formatTimer(paper.effectiveTimerSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("mcq_edit_paper_${paper.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.mcq_reedit_action),
                    modifier = Modifier.size(20.dp)
                )
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("mcq_delete_paper_${paper.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_note),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PasteImportDialog(
    input: String,
    error: String?,
    onInputChange: (String) -> Unit,
    onCopySample: () -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .heightIn(max = 480.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.mcq_paste_json),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.cancel))
                        }
                        Button(
                            onClick = onImport,
                            enabled = input.isNotBlank(),
                            modifier = Modifier.testTag("mcq_confirm_paste_import")
                        ) {
                            Text(stringResource(R.string.mcq_import_action))
                        }
                    }

                    HorizontalDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onCopySample) {
                            Text(stringResource(R.string.mcq_copy_sample_format))
                        }

                        OutlinedTextField(
                            value = input,
                            onValueChange = onInputChange,
                            label = { Text(stringResource(R.string.mcq_json_input_label)) },
                            placeholder = { Text(stringResource(R.string.mcq_json_input_hint)) },
                            minLines = 5,
                            maxLines = 9,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (error != null) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionConfigCard(
    availableCount: Int,
    selectedCount: Int,
    shuffleQuestions: Boolean,
    shuffleOptions: Boolean,
    isExamMode: Boolean,
    examTimerSeconds: Int,
    onSelectCount: (Int) -> Unit,
    onToggleShuffleQuestions: (Boolean) -> Unit,
    onToggleShuffleOptions: (Boolean) -> Unit
) {
    val accent = if (isExamMode) ExamAccent else PracticeAccent
    val presets = remember(availableCount) {
        listOf(5, 10, 15, 20, 30, 50).filter { it < availableCount }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mcq_session_config_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = stringResource(R.string.mcq_session_config_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = stringResource(R.string.mcq_selected_count_of, selectedCount, availableCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Total MCQ Count Selector: Quick chips + Slider + -/+ stepper
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.mcq_total_questions_select),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = selectedCount == preset,
                            onClick = { onSelectCount(preset) },
                            label = { Text("$preset") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.testTag("mcq_count_chip_$preset")
                        )
                    }
                    FilterChip(
                        selected = selectedCount == availableCount,
                        onClick = { onSelectCount(availableCount) },
                        label = { Text(stringResource(R.string.mcq_all_count_format, availableCount)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("mcq_count_chip_all")
                    )
                }

                if (availableCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { onSelectCount(selectedCount - 1) },
                            enabled = selectedCount > 1,
                            modifier = Modifier.testTag("mcq_count_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.slower)
                            )
                        }
                        Slider(
                            value = selectedCount.toFloat(),
                            onValueChange = { onSelectCount(it.roundToInt()) },
                            valueRange = 1f..availableCount.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mcq_count_slider")
                        )
                        IconButton(
                            onClick = { onSelectCount(selectedCount + 1) },
                            enabled = selectedCount < availableCount,
                            modifier = Modifier.testTag("mcq_count_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.faster)
                            )
                        }
                    }
                }
            }

            if (isExamMode) {
                Text(
                    text = stringResource(R.string.mcq_exam_timer_badge_note, formatTimer(examTimerSeconds)),
                    style = MaterialTheme.typography.labelMedium,
                    color = ExamAccent
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleShuffleQuestions(!shuffleQuestions) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.mcq_shuffle_questions_label),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = shuffleQuestions,
                    onCheckedChange = onToggleShuffleQuestions,
                    modifier = Modifier.testTag("mcq_shuffle_questions_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleShuffleOptions(!shuffleOptions) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.mcq_shuffle_options_label),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = shuffleOptions,
                    onCheckedChange = onToggleShuffleOptions,
                    modifier = Modifier.testTag("mcq_shuffle_options_switch")
                )
            }
        }
    }
}

@Composable
private fun FontScaleControlCard(
    fontScale: Float,
    sampleQuestion: String,
    sampleOptionA: String,
    sampleOptionB: String,
    onFontScaleChange: (Float) -> Unit
) {
    val presets = listOf(
        Triple(0.85f, R.string.mcq_size_small, "mcq_font_small"),
        Triple(1.00f, R.string.mcq_size_medium, "mcq_font_medium"),
        Triple(1.18f, R.string.mcq_size_large, "mcq_font_large")
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mcq_font_scale_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatSize,
                    contentDescription = null,
                    tint = ExamAccent,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = stringResource(R.string.mcq_font_scale_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ExamAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${(fontScale * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ExamAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { (value, labelRes, tag) ->
                    val isSelected = abs(fontScale - value) < 0.04f
                    FilterChip(
                        selected = isSelected,
                        onClick = { onFontScaleChange(value) },
                        label = {
                            Text(
                                text = stringResource(labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ExamAccent.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tag)
                    )
                }
            }

            Slider(
                value = fontScale,
                onValueChange = onFontScaleChange,
                valueRange = 0.75f..1.40f,
                colors = SliderDefaults.colors(
                    thumbColor = ExamAccent,
                    activeTrackColor = ExamAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mcq_font_scale_slider")
            )

            // Classroom Dark Live Preview
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF171D2B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mcq_live_preview_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = ExamAccent
                    )
                    Text(
                        text = sampleQuestion,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = resolveFontFamilyForText(sampleQuestion),
                            fontSize = (18f * fontScale).sp,
                            lineHeight = (25f * fontScale).sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("A" to sampleOptionA, "B" to sampleOptionB).forEach { (letter, opt) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF1E2638),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$letter. $opt",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = resolveFontFamilyForText(opt),
                                        fontSize = (14f * fontScale).sp,
                                        lineHeight = (19f * fontScale).sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceControlSetupCard(
    voiceEnabled: Boolean,
    readAloudEnabled: Boolean,
    languageMode: VoiceLanguageMode,
    serviceAvailable: Boolean,
    onToggleVoiceEnabled: (Boolean) -> Unit,
    onToggleReadAloud: (Boolean) -> Unit,
    onSelectLanguageMode: (VoiceLanguageMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mcq_voice_setup_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = ExamAccent,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = stringResource(R.string.mcq_voice_setup_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
            }

            if (!serviceAvailable) {
                Text(
                    text = stringResource(R.string.mcq_voice_service_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleVoiceEnabled(!voiceEnabled) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mcq_voice_handsfree_label),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                    Text(
                        text = stringResource(R.string.mcq_voice_handsfree_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = voiceEnabled,
                    onCheckedChange = onToggleVoiceEnabled,
                    modifier = Modifier.testTag("mcq_voice_enable_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleReadAloud(!readAloudEnabled) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mcq_voice_read_aloud_label),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                    Text(
                        text = stringResource(R.string.mcq_voice_read_aloud_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = readAloudEnabled,
                    onCheckedChange = onToggleReadAloud,
                    modifier = Modifier.testTag("mcq_voice_read_aloud_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.mcq_voice_lang_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val langOptions = listOf(
                        Triple(VoiceLanguageMode.AUTO, R.string.mcq_voice_lang_auto, "mcq_voice_lang_auto"),
                        Triple(VoiceLanguageMode.ENGLISH, R.string.mcq_voice_lang_en, "mcq_voice_lang_en"),
                        Triple(VoiceLanguageMode.BENGALI, R.string.mcq_voice_lang_bn, "mcq_voice_lang_bn")
                    )
                    langOptions.forEach { (mode, labelRes, tag) ->
                        FilterChip(
                            selected = languageMode == mode,
                            onClick = { onSelectLanguageMode(mode) },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ExamAccent.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.testTag(tag)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ExamAccent.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, ExamAccent.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.mcq_voice_cheat_sheet),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MascotSetupCard(
    config: MascotConfig,
    onSelectGender: (MascotGender) -> Unit,
    onSelectPalette: (MascotPalette) -> Unit,
    onStudentNameChange: (String) -> Unit,
    onGreetingChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mcq_mascot_setup_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = config.palette.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mcq_mascot_setup_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = stringResource(R.string.mcq_mascot_setup_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 8 High-Detail 3D-Shaded Character Showcase Cards (horizontally scrollable)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MascotGender.entries.forEach { gender ->
                    val selected = config.gender == gender
                    val tag = "mcq_mascot_${gender.name.lowercase()}_card"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            config.palette.primary.copy(alpha = 0.16f)
                        } else {
                            Color(0xFF171D2B)
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) config.palette.primary else Color.White.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier
                            .width(98.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectGender(gender) }
                            .testTag(tag)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            McqMascotAvatar(
                                config = config.copy(gender = gender),
                                mood = if (selected) MascotMood.HAPPY_JUMP else MascotMood.IDLE,
                                size = 62.dp
                            )
                            Text(
                                text = stringResource(gender.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) config.palette.primary else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 6 Dynamic Color Theme Swatches
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.mcq_mascot_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MascotPalette.entries.forEach { palette ->
                        val isSelected = config.palette == palette
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.primary)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { onSelectPalette(palette) }
                                .testTag("mcq_mascot_color_${palette.key.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(palette.labelRes),
                                    tint = Color(0xFF0A1018),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Editable Student Name & Custom Hero Greeting for Question 1
            OutlinedTextField(
                value = config.studentName,
                onValueChange = onStudentNameChange,
                label = { Text(stringResource(R.string.mcq_mascot_student_name_label)) },
                placeholder = { Text(stringResource(R.string.mcq_mascot_student_name_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mcq_mascot_student_name_input")
            )

            OutlinedTextField(
                value = config.customGreeting,
                onValueChange = onGreetingChange,
                label = { Text(stringResource(R.string.mcq_mascot_greeting_label)) },
                placeholder = { Text(stringResource(R.string.mcq_mascot_greeting_hint)) },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mcq_mascot_greeting_input")
            )
        }
    }
}
