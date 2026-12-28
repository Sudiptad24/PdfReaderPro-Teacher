package com.rejowan.pdfreaderpro.presentation.screens.tools.splitview

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.presentation.navigation.navigateToReader
import com.rejowan.pdfreaderpro.util.FileOperations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SplitViewScreen(
    navController: NavController,
    initialFirstPath: String? = null,
    initialSecondPath: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var firstPath by rememberSaveable { mutableStateOf(initialFirstPath) }
    var secondPath by rememberSaveable { mutableStateOf(initialSecondPath) }
    var layoutMode by rememberSaveable { mutableStateOf(SplitLayoutMode.AUTO) }
    var splitFraction by rememberSaveable { mutableFloatStateOf(0.5f) }
    var syncPageTurn by rememberSaveable { mutableStateOf(false) }

    var firstDoc by remember { mutableStateOf<SplitPdfDocument?>(null) }
    var secondDoc by remember { mutableStateOf<SplitPdfDocument?>(null) }
    var firstError by remember { mutableStateOf<String?>(null) }
    var secondError by remember { mutableStateOf<String?>(null) }

    var firstPage by rememberSaveable { mutableStateOf(0) }
    var secondPage by rememberSaveable { mutableStateOf(0) }
    var firstPageRequest by remember { mutableStateOf<Int?>(null) }
    var secondPageRequest by remember { mutableStateOf<Int?>(null) }

    var firstZoom by rememberSaveable { mutableFloatStateOf(1f) }
    var secondZoom by rememberSaveable { mutableFloatStateOf(1f) }

    LaunchedEffect(firstPath) {
        firstDoc?.close()
        firstDoc = null
        firstError = null
        val path = firstPath ?: return@LaunchedEffect
        SplitPdfDocument.open(path)
            .onSuccess { firstDoc = it; firstPage = firstPage.coerceIn(0, (it.pageCount - 1).coerceAtLeast(0)) }
            .onFailure { firstError = it.message ?: context.getString(R.string.split_view_open_failed) }
    }

    LaunchedEffect(secondPath) {
        secondDoc?.close()
        secondDoc = null
        secondError = null
        val path = secondPath ?: return@LaunchedEffect
        SplitPdfDocument.open(path)
            .onSuccess { secondDoc = it; secondPage = secondPage.coerceIn(0, (it.pageCount - 1).coerceAtLeast(0)) }
            .onFailure { secondError = it.message ?: context.getString(R.string.split_view_open_failed) }
    }

    DisposableEffect(Unit) {
        onDispose {
            firstDoc?.close()
            secondDoc?.close()
        }
    }

    val pickFirstLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                FileOperations.copyContentUriToCache(context, uri)
            }
            if (copied != null) {
                firstPage = 0
                firstZoom = 1f
                firstPath = copied
            }
        }
    }

    val pickSecondLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                FileOperations.copyContentUriToCache(context, uri)
            }
            if (copied != null) {
                secondPage = 0
                secondZoom = 1f
                secondPath = copied
            }
        }
    }

    val useSideBySide = when (layoutMode) {
        SplitLayoutMode.AUTO -> isLandscape
        SplitLayoutMode.SIDE_BY_SIDE -> true
        SplitLayoutMode.TOP_BOTTOM -> false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Slim, adaptive top control bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier.testTag("split_view_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.tool_split_view),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val modeLabel = when (layoutMode) {
                        SplitLayoutMode.AUTO -> if (isLandscape) {
                            stringResource(R.string.split_view_mode_auto_side)
                        } else {
                            stringResource(R.string.split_view_mode_auto_stack)
                        }
                        SplitLayoutMode.SIDE_BY_SIDE -> stringResource(R.string.split_view_mode_side)
                        SplitLayoutMode.TOP_BOTTOM -> stringResource(R.string.split_view_mode_stack)
                    }
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Sync page navigation toggle
                IconButton(
                    onClick = { syncPageTurn = !syncPageTurn },
                    modifier = Modifier.testTag("split_view_sync_toggle")
                ) {
                    Icon(
                        imageVector = if (syncPageTurn) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                        contentDescription = stringResource(R.string.split_view_sync_pages),
                        tint = if (syncPageTurn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Layout toggle (Auto -> Side-by-Side -> Top/Bottom)
                IconButton(
                    onClick = {
                        layoutMode = when (layoutMode) {
                            SplitLayoutMode.AUTO -> if (isLandscape) SplitLayoutMode.TOP_BOTTOM else SplitLayoutMode.SIDE_BY_SIDE
                            SplitLayoutMode.SIDE_BY_SIDE -> SplitLayoutMode.TOP_BOTTOM
                            SplitLayoutMode.TOP_BOTTOM -> SplitLayoutMode.AUTO
                        }
                    },
                    modifier = Modifier.testTag("split_view_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (useSideBySide) Icons.Rounded.Splitscreen else Icons.Rounded.VerticalSplit,
                        contentDescription = stringResource(R.string.split_view_toggle_layout),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Swap panes
                IconButton(
                    onClick = {
                        val tmpPath = firstPath
                        firstPath = secondPath
                        secondPath = tmpPath
                        val tmpPage = firstPage
                        firstPage = secondPage
                        secondPage = tmpPage
                        val tmpZoom = firstZoom
                        firstZoom = secondZoom
                        secondZoom = tmpZoom
                    },
                    modifier = Modifier.testTag("split_view_swap")
                ) {
                    Icon(
                        imageVector = if (useSideBySide) Icons.Rounded.SwapHoriz else Icons.Rounded.SwapVert,
                        contentDescription = stringResource(R.string.split_view_swap)
                    )
                }
            }
        }

        // Main dual PDF area with draggable splitter
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val density = LocalDensity.current
            val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val totalHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            val firstName = firstPath?.let { File(it).name } ?: ""
            val secondName = secondPath?.let { File(it).name } ?: ""

            val handleFirstStep: (Int) -> Unit = { delta ->
                val doc = firstDoc
                if (doc != null && doc.pageCount > 0) {
                    val target = (firstPage + delta).coerceIn(0, doc.pageCount - 1)
                    firstPageRequest = target
                }
                if (syncPageTurn) {
                    val other = secondDoc
                    if (other != null && other.pageCount > 0) {
                        secondPageRequest = (secondPage + delta).coerceIn(0, other.pageCount - 1)
                    }
                }
            }

            val handleSecondStep: (Int) -> Unit = { delta ->
                val doc = secondDoc
                if (doc != null && doc.pageCount > 0) {
                    val target = (secondPage + delta).coerceIn(0, doc.pageCount - 1)
                    secondPageRequest = target
                }
                if (syncPageTurn) {
                    val other = firstDoc
                    if (other != null && other.pageCount > 0) {
                        firstPageRequest = (firstPage + delta).coerceIn(0, other.pageCount - 1)
                    }
                }
            }

            if (useSideBySide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    SplitPdfPane(
                        badgeLabel = "A",
                        accentColor = Color(0xFF0EA5E9),
                        document = firstDoc,
                        fileName = firstName,
                        errorMessage = firstError,
                        currentPage = firstPage,
                        pageJumpRequest = firstPageRequest,
                        onPageJumpHandled = { firstPageRequest = null },
                        onCurrentPageChanged = { firstPage = it },
                        onStepPage = handleFirstStep,
                        zoom = firstZoom,
                        onZoomChange = { firstZoom = it.coerceIn(1f, 3f) },
                        onPickPdf = { pickFirstLauncher.launch(arrayOf("application/pdf")) },
                        onOpenFull = firstPath?.let { path -> { navController.navigateToReader(path, firstPage) } },
                        testTagPrefix = "split_pane_a",
                        modifier = Modifier
                            .weight(splitFraction.coerceIn(0.28f, 0.72f))
                            .fillMaxHeight()
                    )

                    // Vertical draggable divider
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .pointerInput(totalWidthPx) {
                                detectTapGestures(onDoubleTap = { splitFraction = 0.5f })
                            }
                            .pointerInput(totalWidthPx) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    splitFraction = (splitFraction + dragAmount.x / totalWidthPx)
                                        .coerceIn(0.28f, 0.72f)
                                }
                            }
                            .testTag("split_view_divider"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                        )
                    }

                    SplitPdfPane(
                        badgeLabel = "B",
                        accentColor = Color(0xFF10B981),
                        document = secondDoc,
                        fileName = secondName,
                        errorMessage = secondError,
                        currentPage = secondPage,
                        pageJumpRequest = secondPageRequest,
                        onPageJumpHandled = { secondPageRequest = null },
                        onCurrentPageChanged = { secondPage = it },
                        onStepPage = handleSecondStep,
                        zoom = secondZoom,
                        onZoomChange = { secondZoom = it.coerceIn(1f, 3f) },
                        onPickPdf = { pickSecondLauncher.launch(arrayOf("application/pdf")) },
                        onOpenFull = secondPath?.let { path -> { navController.navigateToReader(path, secondPage) } },
                        testTagPrefix = "split_pane_b",
                        modifier = Modifier
                            .weight((1f - splitFraction).coerceIn(0.28f, 0.72f))
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    SplitPdfPane(
                        badgeLabel = "A",
                        accentColor = Color(0xFF0EA5E9),
                        document = firstDoc,
                        fileName = firstName,
                        errorMessage = firstError,
                        currentPage = firstPage,
                        pageJumpRequest = firstPageRequest,
                        onPageJumpHandled = { firstPageRequest = null },
                        onCurrentPageChanged = { firstPage = it },
                        onStepPage = handleFirstStep,
                        zoom = firstZoom,
                        onZoomChange = { firstZoom = it.coerceIn(1f, 3f) },
                        onPickPdf = { pickFirstLauncher.launch(arrayOf("application/pdf")) },
                        onOpenFull = firstPath?.let { path -> { navController.navigateToReader(path, firstPage) } },
                        testTagPrefix = "split_pane_a",
                        modifier = Modifier
                            .weight(splitFraction.coerceIn(0.28f, 0.72f))
                            .fillMaxWidth()
                    )

                    // Horizontal draggable divider
                    Box(
                        modifier = Modifier
                            .height(14.dp)
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .pointerInput(totalHeightPx) {
                                detectTapGestures(onDoubleTap = { splitFraction = 0.5f })
                            }
                            .pointerInput(totalHeightPx) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    splitFraction = (splitFraction + dragAmount.y / totalHeightPx)
                                        .coerceIn(0.28f, 0.72f)
                                }
                            }
                            .testTag("split_view_divider"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(46.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                        )
                    }

                    SplitPdfPane(
                        badgeLabel = "B",
                        accentColor = Color(0xFF10B981),
                        document = secondDoc,
                        fileName = secondName,
                        errorMessage = secondError,
                        currentPage = secondPage,
                        pageJumpRequest = secondPageRequest,
                        onPageJumpHandled = { secondPageRequest = null },
                        onCurrentPageChanged = { secondPage = it },
                        onStepPage = handleSecondStep,
                        zoom = secondZoom,
                        onZoomChange = { secondZoom = it.coerceIn(1f, 3f) },
                        onPickPdf = { pickSecondLauncher.launch(arrayOf("application/pdf")) },
                        onOpenFull = secondPath?.let { path -> { navController.navigateToReader(path, secondPage) } },
                        testTagPrefix = "split_pane_b",
                        modifier = Modifier
                            .weight((1f - splitFraction).coerceIn(0.28f, 0.72f))
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SplitPdfPane(
    badgeLabel: String,
    accentColor: Color,
    document: SplitPdfDocument?,
    fileName: String,
    errorMessage: String?,
    currentPage: Int,
    pageJumpRequest: Int?,
    onPageJumpHandled: () -> Unit,
    onCurrentPageChanged: (Int) -> Unit,
    onStepPage: (Int) -> Unit,
    zoom: Float,
    onZoomChange: (Float) -> Unit,
    onPickPdf: () -> Unit,
    onOpenFull: (() -> Unit)?,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var panX by remember(document?.filePath) { mutableFloatStateOf(0f) }
    val currentZoom by rememberUpdatedState(zoom)
    val currentOnZoomChange by rememberUpdatedState(onZoomChange)

    LaunchedEffect(zoom) {
        if (zoom <= 1.01f) {
            panX = 0f
        }
    }

    LaunchedEffect(pageJumpRequest, document) {
        val target = pageJumpRequest ?: return@LaunchedEffect
        if (document != null && target in 0 until document.pageCount) {
            listState.scrollToItem(target)
        }
        onPageJumpHandled()
    }

    val visiblePage by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }
    LaunchedEffect(visiblePage, document) {
        if (document != null && visiblePage in 0 until document.pageCount) {
            onCurrentPageChanged(visiblePage)
        }
    }

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        // Ultra-compact pane bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPickPdf)
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("${testTagPrefix}_pick_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeLabel,
                        color = accentColor,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }

                Text(
                    text = if (fileName.isNotBlank()) fileName else stringResource(R.string.split_view_select_pdf),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (fileName.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onPickPdf)
                        .padding(horizontal = 4.dp, vertical = 10.dp)
                )

                if (document != null && document.pageCount > 0) {
                    IconButton(
                        onClick = { onStepPage(-1) },
                        enabled = currentPage > 0,
                        modifier = Modifier.testTag("${testTagPrefix}_prev")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.teacher_prev),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "${currentPage + 1}/${document.pageCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { onStepPage(1) },
                        enabled = currentPage < document.pageCount - 1,
                        modifier = Modifier.testTag("${testTagPrefix}_next")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.teacher_next),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onZoomChange(zoom - 0.25f) },
                        enabled = zoom > 1f,
                        modifier = Modifier.testTag("${testTagPrefix}_zoom_out")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = stringResource(R.string.split_view_zoom_out),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onZoomChange(zoom + 0.25f) },
                        enabled = zoom < 3f,
                        modifier = Modifier.testTag("${testTagPrefix}_zoom_in")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.split_view_zoom_in),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (onOpenFull != null) {
                    IconButton(
                        onClick = onOpenFull,
                        modifier = Modifier.testTag("${testTagPrefix}_open_full")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.split_view_open_full),
                            tint = accentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // Content area
        if (document == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = errorMessage ?: stringResource(R.string.split_view_empty_pane, badgeLabel),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onPickPdf,
                            modifier = Modifier.testTag("${testTagPrefix}_choose_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.split_view_select_pdf))
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .pointerInput(document.filePath) {
                        awaitEachGesture {
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2) {
                                    val z = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val nextZoom = (currentZoom * z).coerceIn(1f, 3f)
                                    currentOnZoomChange(nextZoom)
                                    if (nextZoom > 1.02f) {
                                        val maxPan = (nextZoom - 1f) * size.width * 0.5f
                                        panX = (panX + pan.x).coerceIn(-maxPan, maxPan)
                                    } else {
                                        panX = 0f
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                val density = LocalDensity.current
                val paneWidthPx = with(density) { (maxWidth - 12.dp).toPx() }.coerceAtLeast(320f)
                val renderWidthPx = (paneWidthPx * zoom.coerceAtMost(2.2f)).toInt()

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = panX
                            scaleX = zoom
                            scaleY = zoom
                        }
                ) {
                    items(count = document.pageCount, key = { "${document.filePath}_$it" }) { pageIdx ->
                        SplitPdfPageItem(
                            document = document,
                            pageIndex = pageIdx,
                            targetWidthPx = renderWidthPx
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitPdfPageItem(
    document: SplitPdfDocument,
    pageIndex: Int,
    targetWidthPx: Int
) {
    var aspectRatio by remember(document.filePath, pageIndex) { mutableFloatStateOf(0.707f) }
    var bitmap by remember(document.filePath, pageIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(document.filePath, pageIndex, targetWidthPx) {
        aspectRatio = document.getPageAspectRatio(pageIndex)
        val rendered = document.renderPage(pageIndex, targetWidthPx)
        if (rendered != null) {
            bitmap = rendered
        }
    }

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
    ) {
        val current = bitmap
        if (current != null && !current.isRecycled) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = stringResource(R.string.page_current, pageIndex + 1),
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp
                )
            }
        }
    }
}
