package com.rejowan.pdfreaderpro.presentation.screens.tools.flashcard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rejowan.pdfreaderpro.domain.model.CqAnswerViewMode
import com.rejowan.pdfreaderpro.domain.model.CqPart
import com.rejowan.pdfreaderpro.domain.model.FlashcardItem
import com.rejowan.pdfreaderpro.domain.model.FlashcardType
import com.rejowan.pdfreaderpro.presentation.theme.resolveFontFamilyForText

/**
 * Clean, TV-cast friendly Dark / Light palette with a single refined accent color.
 * Deliberately avoids rainbow per-question backgrounds for calm classroom legibility.
 */
@Immutable
internal data class FlashPalette(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val card: Color,
    val subtleSurface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color
)

internal val FlashDarkPalette = FlashPalette(
    isDark = true,
    bg = Color(0xFF0D1117),
    surface = Color(0xFF161B22),
    card = Color(0xFF161B22),
    subtleSurface = Color(0xFF21262D),
    border = Color(0xFF30363D),
    textPrimary = Color(0xFFF0F6FC),
    textSecondary = Color(0xFF9BA5B4),
    accent = Color(0xFF2DD4BF),
    onAccent = Color(0xFF042420)
)

internal val FlashLightPalette = FlashPalette(
    isDark = false,
    bg = Color(0xFFF3F5F8),
    surface = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    subtleSurface = Color(0xFFEBF0F5),
    border = Color(0xFFD5DCE6),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    accent = Color(0xFF0F766E),
    onAccent = Color(0xFFFFFFFF)
)

internal fun flashPalette(isDark: Boolean): FlashPalette =
    if (isDark) FlashDarkPalette else FlashLightPalette

/**
 * Clean TV-cast friendly 3D flipping flashcard for Short Q&A and Comprehension items.
 * Zero clutter and no "tap to reveal answer" hint text.
 */
@Composable
internal fun FlippableQaCard(
    item: FlashcardItem,
    isFlipped: Boolean,
    questionFontSp: Float,
    answerFontSp: Float,
    palette: FlashPalette,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "flashcard_flip"
    )
    val showBack = rotation > 90f
    val displayText = if (showBack) item.answer else item.question
    val activeFontFamily = resolveFontFamilyForText(displayText)
    val fontSizeSp = if (showBack) answerFontSp else questionFontSp

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.card,
        border = BorderStroke(1.2.dp, if (showBack) palette.accent.copy(alpha = 0.65f) else palette.border),
        shadowElevation = if (palette.isDark) 4.dp else 2.dp,
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onFlip)
            .testTag("flashcard_flip_surface")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (showBack) rotationY = 180f
                }
                .padding(horizontal = 28.dp, vertical = 22.dp)
        ) {
            // Minimal header row — clean tag only
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (showBack) palette.accent.copy(alpha = 0.16f) else palette.subtleSurface
                ) {
                    Text(
                        text = if (showBack) "উত্তর" else item.type.labelBn,
                        color = if (showBack) palette.accent else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (item.chapter.isNotBlank()) {
                    Text(
                        text = item.chapter,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }

            // Generous centered TV-readable Question or Answer
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = displayText,
                        fontFamily = activeFontFamily,
                        color = palette.textPrimary,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.48f).sp,
                        fontWeight = if (showBack) FontWeight.Medium else FontWeight.SemiBold,
                        textAlign = if (showBack && displayText.length > 100) TextAlign.Start else TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Clean, uniform Creative Question (সৃজনশীল প্রশ্ন / CQ) presentation stage.
 * Automatically switches to a 2-column TV landscape layout (Left: উদ্দীপক | Right: ক, খ, গ, ঘ)
 * with unified Dark/Light mode styling and NO rainbow per-question backgrounds.
 */
@Composable
internal fun CreativeQuestionStage(
    item: FlashcardItem,
    stimulusFontSp: Float,
    questionFontSp: Float,
    palette: FlashPalette,
    onPartClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val stimulusFont = resolveFontFamilyForText(item.stimulus)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth >= 600.dp

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // LEFT PANE: উদ্দীপক (Stimulus)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .weight(0.41f)
                        .fillMaxHeight()
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight()
                                .background(palette.accent)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "উদ্দীপক",
                                    color = palette.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.chapter.isNotBlank()) {
                                    Text(
                                        text = item.chapter,
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = palette.border)
                            Text(
                                text = item.stimulus,
                                fontFamily = stimulusFont,
                                color = palette.textPrimary,
                                fontSize = stimulusFontSp.sp,
                                lineHeight = (stimulusFontSp * 1.46f).sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }

                // RIGHT PANE: Uniform ক, খ, গ, ঘ question rows distributed evenly so zero clipping occurs
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(0.59f)
                        .fillMaxHeight()
                ) {
                    val partCount = item.cqParts.size.coerceAtLeast(1)
                    val fitEvenly = maxHeight >= (partCount * 44).dp
                    if (fitEvenly) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.cqParts.forEachIndexed { idx, part ->
                                CqUniformQuestionRow(
                                    part = part,
                                    partIndex = idx,
                                    questionFontSp = (questionFontSp * 0.78f).coerceIn(13f, 24f),
                                    compact = true,
                                    palette = palette,
                                    onClick = { onPartClick(idx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.cqParts.forEachIndexed { idx, part ->
                                CqUniformQuestionRow(
                                    part = part,
                                    partIndex = idx,
                                    questionFontSp = (questionFontSp * 0.78f).coerceIn(13f, 24f),
                                    compact = true,
                                    palette = palette,
                                    onClick = { onPartClick(idx) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Portrait stacked layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(palette.accent)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "উদ্দীপক",
                                    color = palette.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.chapter.isNotBlank()) {
                                    Text(
                                        text = item.chapter,
                                        color = palette.textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            Text(
                                text = item.stimulus,
                                fontFamily = stimulusFont,
                                color = palette.textPrimary,
                                fontSize = stimulusFontSp.sp,
                                lineHeight = (stimulusFontSp * 1.5f).sp
                            )
                        }
                    }
                }

                item.cqParts.forEachIndexed { idx, part ->
                    CqUniformQuestionRow(
                        part = part,
                        partIndex = idx,
                        questionFontSp = (questionFontSp * 0.86f).coerceIn(14f, 28f),
                        compact = false,
                        palette = palette,
                        onClick = { onPartClick(idx) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CqUniformQuestionRow(
    part: CqPart,
    partIndex: Int,
    questionFontSp: Float,
    compact: Boolean,
    palette: FlashPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qFont = resolveFontFamilyForText(part.question)
    val badgeSize = if (compact) 28.dp else 34.dp
    Surface(
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 12.dp else 14.dp))
            .clickable(onClick = onClick)
            .testTag("cq_part_card_$partIndex")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 11.dp else 14.dp, vertical = if (compact) 6.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.subtleSurface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = part.label,
                        fontFamily = qFont,
                        color = palette.textPrimary,
                        fontSize = if (compact) 13.5.sp else 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = part.question,
                fontFamily = qFont,
                color = palette.textPrimary,
                fontSize = questionFontSp.sp,
                lineHeight = (questionFontSp * 1.32f).sp,
                fontWeight = FontWeight.Medium,
                maxLines = if (compact) 3 else 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = palette.subtleSurface
            ) {
                Text(
                    text = toBengaliDigits(part.marks),
                    color = palette.textSecondary,
                    fontSize = if (compact) 10.5.sp else 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Fullscreen Answer Sheet for Creative Question parts (ক, খ, গ, ঘ).
 * Features:
 * - Smart Book-Style 2-Page Split View in landscape when answers are long (AUTO / SINGLE / SPLIT)
 * - Quick A- / A+ text size adjustment right in the top bar
 * - Dark / Light mode toggle
 * - Quick ক / খ / গ / ঘ part switcher pills
 */
@Composable
internal fun CqPartFullscreenAnswerOverlay(
    allParts: List<CqPart>,
    partIndex: Int,
    questionFontSp: Float,
    answerFontSp: Float,
    palette: FlashPalette,
    answerViewMode: CqAnswerViewMode,
    controlsVisible: Boolean,
    onUserInteraction: () -> Unit,
    onToggleControls: () -> Unit,
    onSelectPart: (Int) -> Unit,
    onBack: () -> Unit,
    onAdjustAnswerFont: (Float) -> Unit,
    onCycleViewMode: () -> Unit,
    onToggleDarkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val part = allParts.getOrNull(partIndex) ?: return
    val qFont = resolveFontFamilyForText(part.question)
    val aFont = resolveFontFamilyForText(part.answer)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var spreadIndex by remember(partIndex, answerFontSp, answerViewMode) { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .pointerInput(Unit) {
                detectTapGestures { onToggleControls() }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = if (controlsVisible) 4.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (controlsVisible) 4.dp else 5.dp)
        ) {
            // Ultra-slim TV-cast Answer Top Bar (auto-hides after 3s)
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                onUserInteraction()
                                onBack()
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("cq_fullscreen_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "প্রশ্নে ফিরুন",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Text(
                            text = "${part.label}) পূর্ণমান ${toBengaliDigits(part.marks)}",
                            color = palette.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // Ultra-compact A- / A+ quick text size controls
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
                                        onUserInteraction()
                                        onAdjustAnswerFont(-2f)
                                    },
                                    modifier = Modifier
                                        .size(26.dp)
                                        .testTag("cq_answer_font_minus")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TextDecrease,
                                        contentDescription = "ফন্ট ছোট",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "${answerFontSp.toInt()}",
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = {
                                        onUserInteraction()
                                        onAdjustAnswerFont(2f)
                                    },
                                    modifier = Modifier
                                        .size(26.dp)
                                        .testTag("cq_answer_font_plus")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TextIncrease,
                                        contentDescription = "ফন্ট বড়",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        // Compact 1-Page / 2-Page / Auto view toggle chip
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onUserInteraction()
                                    onCycleViewMode()
                                }
                                .testTag("cq_answer_view_mode_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = when (answerViewMode) {
                                        CqAnswerViewMode.SINGLE -> Icons.Rounded.ViewAgenda
                                        CqAnswerViewMode.SPLIT -> Icons.Rounded.MenuBook
                                        CqAnswerViewMode.AUTO -> Icons.Rounded.AutoAwesome
                                    },
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = answerViewMode.labelBn,
                                    color = palette.accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        // Dark / Light mode toggle
                        IconButton(
                            onClick = {
                                onUserInteraction()
                                onToggleDarkMode()
                            },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("cq_answer_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (palette.isDark) "লাইট মোড" else "ডার্ক মোড",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Ultra-compact Question Prompt Strip (sleek, minimal vertical footprint)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleControls)
            ) {
                val promptFontSp = (questionFontSp * 0.72f).coerceIn(12.5f, 19f)
                Text(
                    text = "${part.label}) ${part.question}",
                    fontFamily = qFont,
                    color = palette.accent,
                    fontSize = promptFontSp.sp,
                    lineHeight = (promptFontSp * 1.28f).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = if (controlsVisible) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            // Main Answer Surface: Exact-Height Balanced 2-Page Split View or Single Page View
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val containerW = maxWidth
                val containerH = maxHeight
                val isWide = containerW >= 540.dp
                val answerStyle = remember(answerFontSp, aFont, palette.textPrimary) {
                    TextStyle(
                        fontFamily = aFont,
                        fontSize = answerFontSp.sp,
                        lineHeight = (answerFontSp * 1.46f).sp,
                        color = palette.textPrimary
                    )
                }

                // Subtract generous padding & footer height explicitly so ZERO lines clip at the bottom!
                val singleContentWPx = with(density) { (containerW - 44.dp).coerceAtLeast(120.dp).roundToPx() }
                val singleContentHPx = with(density) { (containerH - 34.dp).coerceAtLeast(80.dp).roundToPx() }
                val overflowsSinglePage = remember(part.answer, answerStyle, singleContentWPx, singleContentHPx) {
                    val result = textMeasurer.measure(
                        text = part.answer.trim(),
                        style = answerStyle,
                        constraints = Constraints(maxWidth = singleContentWPx)
                    )
                    result.size.height > singleContentHPx
                }

                val useSplitView = isWide && when (answerViewMode) {
                    CqAnswerViewMode.SPLIT -> true
                    CqAnswerViewMode.SINGLE -> false
                    CqAnswerViewMode.AUTO -> overflowsSinglePage
                }

                if (useSplitView) {
                    // Exact available text box inside each half-page:
                    // Card border(2dp) + divider(1dp) + left/right padding(2*14+2*14=56dp) -> 62dp total width deduction
                    // Card vertical padding(2*10=20dp) + footer row(18dp) + top gap(4dp) + safety buffer(14dp) -> 56dp height deduction
                    val halfPageWPx = with(density) { ((containerW - 64.dp) / 2f).coerceAtLeast(100.dp).roundToPx() }
                    val halfPageHPx = with(density) { (containerH - 58.dp).coerceAtLeast(60.dp).roundToPx() }
                    val pages = remember(part.answer, answerStyle, halfPageWPx, halfPageHPx) {
                        paginateAnswerText(
                            text = part.answer,
                            style = answerStyle,
                            pageWidthPx = halfPageWPx,
                            pageHeightPx = halfPageHPx,
                            textMeasurer = textMeasurer
                        )
                    }
                    val totalSpreads = ((pages.size + 1) / 2).coerceAtLeast(1)
                    val safeSpread = spreadIndex.coerceIn(0, totalSpreads - 1)
                    val leftPageIdx = safeSpread * 2
                    val rightPageIdx = leftPageIdx + 1
                    val leftText = pages.getOrElse(leftPageIdx) { "" }
                    val rightText = pages.getOrNull(rightPageIdx).orEmpty()

                    // When >2 pages (multiple spreads), reserve compact pager height by tightening card slightly
                    val showPager = totalSpreads > 1
                    val finalHalfPageHPx = if (showPager) {
                        with(density) { (containerH - 92.dp).coerceAtLeast(60.dp).roundToPx() }
                    } else {
                        halfPageHPx
                    }
                    val finalPages = remember(part.answer, answerStyle, halfPageWPx, finalHalfPageHPx, showPager) {
                        if (showPager) {
                            paginateAnswerText(
                                text = part.answer,
                                style = answerStyle,
                                pageWidthPx = halfPageWPx,
                                pageHeightPx = finalHalfPageHPx,
                                textMeasurer = textMeasurer
                            )
                        } else {
                            pages
                        }
                    }
                    val finalTotalSpreads = ((finalPages.size + 1) / 2).coerceAtLeast(1)
                    val finalSafeSpread = safeSpread.coerceIn(0, finalTotalSpreads - 1)
                    val finalLeftIdx = finalSafeSpread * 2
                    val finalRightIdx = finalLeftIdx + 1
                    val finalLeftText = finalPages.getOrElse(finalLeftIdx) { leftText }
                    val finalRightText = finalPages.getOrNull(finalRightIdx).orEmpty()

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            AnimatedContent(
                                targetState = finalSafeSpread,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
                                label = "cq_answer_spread"
                            ) { _ ->
                                Row(modifier = Modifier.fillMaxSize()) {
                                    // LEFT PAGE (zero clipping!)
                                    CqSplitPageColumn(
                                        text = finalLeftText,
                                        pageNumber = finalLeftIdx + 1,
                                        totalPages = finalPages.size,
                                        answerStyle = answerStyle,
                                        palette = palette,
                                        onTap = onToggleControls,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )

                                    VerticalDivider(
                                        thickness = 1.dp,
                                        color = palette.border,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )

                                    // RIGHT PAGE (zero clipping!)
                                    if (finalRightText.isNotBlank()) {
                                        CqSplitPageColumn(
                                            text = finalRightText,
                                            pageNumber = finalRightIdx + 1,
                                            totalPages = finalPages.size,
                                            answerStyle = answerStyle,
                                            palette = palette,
                                            onTap = onToggleControls,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .pointerInput(Unit) { detectTapGestures { onToggleControls() } },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "— সমাপ্ত —",
                                                color = palette.textSecondary.copy(alpha = 0.45f),
                                                fontSize = 12.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (finalTotalSpreads > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onUserInteraction()
                                        spreadIndex = (finalSafeSpread - 1).coerceAtLeast(0)
                                    },
                                    enabled = finalSafeSpread > 0,
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("আগের পাতা", color = palette.textPrimary, fontSize = 10.5.sp)
                                }
                                Text(
                                    text = "  ${toBengaliDigits(finalSafeSpread + 1)} / ${toBengaliDigits(finalTotalSpreads)}  ",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = {
                                        onUserInteraction()
                                        spreadIndex = (finalSafeSpread + 1).coerceAtMost(finalTotalSpreads - 1)
                                    },
                                    enabled = finalSafeSpread < finalTotalSpreads - 1,
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("পরের পাতা", color = palette.textPrimary, fontSize = 10.5.sp)
                                }
                            }
                        }
                    }
                } else {
                    // Clean Single-Page Reading View
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 880.dp)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = part.answer.trim(),
                                    style = answerStyle
                                )
                            }
                        }
                    }
                }
            }

            // Ultra-slim Bottom Part Switcher Bar (auto-hides after 3s)
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        allParts.forEachIndexed { idx, p ->
                            val active = idx == partIndex
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) palette.accent else palette.surface,
                                border = BorderStroke(1.dp, if (active) palette.accent else palette.border),
                                modifier = Modifier
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onUserInteraction()
                                        onSelectPart(idx)
                                    }
                                    .testTag("cq_bottom_part_$idx")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = p.label,
                                        color = if (active) palette.onAccent else palette.textPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    OutlinedButton(
                        onClick = {
                            onUserInteraction()
                            onBack()
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("প্রশ্নে ফিরুন", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CqSplitPageColumn(
    text: String,
    pageNumber: Int,
    totalPages: Int,
    answerStyle: TextStyle,
    palette: FlashPalette,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .pointerInput(Unit) { detectTapGestures { onTap() } }
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopStart
        ) {
            Text(
                text = text,
                style = answerStyle
            )
        }
        Text(
            text = "পৃষ্ঠা ${toBengaliDigits(pageNumber)} / ${toBengaliDigits(totalPages)}",
            color = palette.textSecondary.copy(alpha = 0.78f),
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 2.dp)
        )
    }
}

/**
 * Splits long text strictly on line/paragraph boundaries using Compose TextMeasurer so
 * each page in the 2-page TV spread fits 100% inside its visible bounds without clipping
 * AND 2-page spreads balance evenly across Left and Right pages.
 */
private fun paginateAnswerText(
    text: String,
    style: TextStyle,
    pageWidthPx: Int,
    pageHeightPx: Int,
    textMeasurer: androidx.compose.ui.text.TextMeasurer
): List<String> {
    val clean = text.trim()
    if (clean.isEmpty()) return listOf("")
    if (pageWidthPx <= 0 || pageHeightPx <= 0) return listOf(clean)

    // Safety factor accounts for Bengali glyph ascenders/descenders and font padding variance
    val safeHeightPx = (pageHeightPx * 0.94f).toInt().coerceAtLeast(36)

    val layout = textMeasurer.measure(
        text = clean,
        style = style,
        constraints = Constraints(maxWidth = pageWidthPx)
    )
    val lineCount = layout.lineCount
    if (lineCount == 0) return listOf(clean)

    fun sliceLines(startLine: Int, endLineInclusive: Int): String {
        val startOffset = layout.getLineStart(startLine).coerceIn(0, clean.length)
        val endOffset = layout.getLineEnd(endLineInclusive, visibleEnd = true).coerceIn(startOffset, clean.length)
        return clean.substring(startOffset, endOffset).trim()
    }

    // 1. Greedy strict pagination guaranteed to fit each page inside safeHeightPx
    val pages = mutableListOf<String>()
    var startLine = 0
    while (startLine < lineCount) {
        val pageTopPx = layout.getLineTop(startLine)
        var endLine = startLine
        while (endLine < lineCount && (layout.getLineBottom(endLine) - pageTopPx) <= safeHeightPx) {
            endLine++
        }
        val actualEndLine = if (endLine > startLine) endLine - 1 else startLine
        val slice = sliceLines(startLine, actualEndLine)
        if (slice.isNotBlank()) pages.add(slice)
        startLine = actualEndLine + 1
    }

    // 2. Always balance 2-page spreads cleanly around the middle line/paragraph boundary
    // so both pages look like a symmetrical open textbook spread and BOTH still fit cleanly!
    val totalHeightPx = layout.getLineBottom(lineCount - 1) - layout.getLineTop(0)
    if (pages.size <= 2 && totalHeightPx <= safeHeightPx * 1.92f && lineCount >= 2) {
        val candidates = mutableListOf<Int>()
        // Prefer paragraph breaks (\n\n) near the middle
        val paragraphs = clean.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        if (paragraphs.size >= 2) {
            var bestLeft = ""
            var bestRight = ""
            var bestDiff = Int.MAX_VALUE
            for (splitIdx in 1 until paragraphs.size) {
                val left = paragraphs.take(splitIdx).joinToString("\n\n").trim()
                val right = paragraphs.drop(splitIdx).joinToString("\n\n").trim()
                val leftH = textMeasurer.measure(left, style, constraints = Constraints(maxWidth = pageWidthPx)).size.height
                val rightH = textMeasurer.measure(right, style, constraints = Constraints(maxWidth = pageWidthPx)).size.height
                if (leftH <= safeHeightPx && rightH <= safeHeightPx) {
                    val diff = kotlin.math.abs(leftH - rightH)
                    if (diff < bestDiff) {
                        bestDiff = diff
                        bestLeft = left
                        bestRight = right
                    }
                }
            }
            if (bestLeft.isNotEmpty() && bestRight.isNotEmpty()) {
                return listOf(bestLeft, bestRight)
            }
        }

        // Fall back to balanced line split near the vertical midpoint
        val midLine = lineCount / 2
        for (delta in listOf(0, -1, 1, -2, 2)) {
            val splitLine = midLine + delta
            if (splitLine in 0 until lineCount - 1) candidates.add(splitLine)
        }
        for (splitLine in candidates) {
            val left = sliceLines(0, splitLine)
            val right = sliceLines(splitLine + 1, lineCount - 1)
            if (left.isNotEmpty() && right.isNotEmpty()) {
                val leftH = textMeasurer.measure(left, style, constraints = Constraints(maxWidth = pageWidthPx)).size.height
                val rightH = textMeasurer.measure(right, style, constraints = Constraints(maxWidth = pageWidthPx)).size.height
                if (leftH <= safeHeightPx && rightH <= safeHeightPx) {
                    return listOf(left, right)
                }
            }
        }
    }

    return pages.ifEmpty { listOf(clean) }
}

/**
 * Reusable font size configurator with independent Question, Answer, and Stimulus sliders
 * plus quick classroom/TV presets and a live preview.
 */
@Composable
internal fun FlashcardFontConfigControls(
    questionFontSp: Float,
    answerFontSp: Float,
    stimulusFontSp: Float,
    onQuestionFontChange: (Float) -> Unit,
    onAnswerFontChange: (Float) -> Unit,
    onStimulusFontChange: (Float) -> Unit,
    onApplyPreset: (Float, Float, Float) -> Unit,
    palette: FlashPalette? = null
) {
    val labelColor = palette?.textPrimary ?: MaterialTheme.colorScheme.onSurface
    val mutedColor = palette?.textSecondary ?: MaterialTheme.colorScheme.onSurfaceVariant
    val accent = palette?.accent ?: MaterialTheme.colorScheme.primary
    val border = palette?.border ?: MaterialTheme.colorScheme.outlineVariant
    val previewBg = palette?.bg ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple("ছোট", Triple(17f, 16f, 14f), "small"),
                Triple("মাঝারি", Triple(22f, 20f, 17f), "medium"),
                Triple("বড়", Triple(26f, 23f, 19f), "large"),
                Triple("টিভি কাস্ট", Triple(32f, 26f, 22f), "tv")
            ).forEach { (title, sizes, tag) ->
                val isActive = kotlin.math.abs(questionFontSp - sizes.first) < 1f &&
                    kotlin.math.abs(answerFontSp - sizes.second) < 1f
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isActive) accent.copy(alpha = 0.16f) else Color.Transparent,
                    border = BorderStroke(1.dp, if (isActive) accent else border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onApplyPreset(sizes.first, sizes.second, sizes.third) }
                        .testTag("fc_font_preset_$tag")
                ) {
                    Text(
                        text = title,
                        color = if (isActive) accent else labelColor,
                        fontSize = 11.5.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        FontSliderRow("প্রশ্ন ফন্ট সাইজ", questionFontSp, 14f..38f, accent, labelColor, onQuestionFontChange)
        FontSliderRow("উত্তর ফন্ট সাইজ", answerFontSp, 14f..38f, accent, labelColor, onAnswerFontChange)
        FontSliderRow("উদ্দীপক (CQ) ফন্ট সাইজ", stimulusFontSp, 12f..30f, accent, labelColor, onStimulusFontChange)

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = previewBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "প্রশ্ন: বাংলা বর্ণমালায় মাত্রাহীন বর্ণ কয়টি?",
                    fontFamily = resolveFontFamilyForText("বাংলা"),
                    color = labelColor,
                    fontSize = questionFontSp.sp,
                    lineHeight = (questionFontSp * 1.25f).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "উত্তর: মোট ১০টি।",
                    fontFamily = resolveFontFamilyForText("বাংলা"),
                    color = accent,
                    fontSize = answerFontSp.sp,
                    lineHeight = (answerFontSp * 1.25f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "প্রিভিউ (${questionFontSp.toInt()}sp / ${answerFontSp.toInt()}sp / ${stimulusFontSp.toInt()}sp)",
                    color = mutedColor,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun FontSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    labelColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, color = labelColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(text = "${value.toInt()} sp", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
internal fun FlashcardFontQuickDialog(
    questionFontSp: Float,
    answerFontSp: Float,
    stimulusFontSp: Float,
    palette: FlashPalette,
    onQuestionFontChange: (Float) -> Unit,
    onAnswerFontChange: (Float) -> Unit,
    onStimulusFontChange: (Float) -> Unit,
    onApplyPreset: (Float, Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ফন্ট সাইজ সেটিংস",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = palette.textPrimary)
                    }
                }
                FlashcardFontConfigControls(
                    questionFontSp = questionFontSp,
                    answerFontSp = answerFontSp,
                    stimulusFontSp = stimulusFontSp,
                    onQuestionFontChange = onQuestionFontChange,
                    onAnswerFontChange = onAnswerFontChange,
                    onStimulusFontChange = onStimulusFontChange,
                    onApplyPreset = onApplyPreset,
                    palette = palette
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                ) {
                    Text("সম্পন্ন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun DemoFlashcardJsonDialog(
    sampleJson: String,
    onCopySample: () -> Unit,
    onDownloadSample: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "ডেমো JSON ফরম্যাট",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Text(
                    text = "এই ফরম্যাটে সংক্ষিপ্ত (short_qa), অনুধাবন (comprehension) ও উদ্দীপকসহ সৃজনশীল (creative_cq) প্রশ্ন তৈরি করে ইমপোর্ট করতে পারবেন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    Text(
                        text = sampleJson,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        lineHeight = 16.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopySample,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("কপি করুন")
                    }
                    Button(
                        onClick = onDownloadSample,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ডাউনলোড", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PasteFlashcardJsonDialog(
    sampleJson: String,
    errorMessage: String?,
    onImport: (String) -> Unit,
    onCopySample: () -> Unit,
    onDownloadSample: () -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf("") }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "JSON পেস্ট করে ইমপোর্ট",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = { text = sampleJson }) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ডেমো বসান")
                    }
                    TextButton(onClick = onCopySample) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ডেমো কপি")
                    }
                    TextButton(onClick = onDownloadSample) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ডেমো ডাউনলোড")
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("এখানে JSON পেস্ট করুন...") },
                    minLines = 6,
                    maxLines = 11,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flashcard_paste_json_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = { onImport(text) },
                        enabled = text.isNotBlank(),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("flashcard_paste_json_confirm"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ইমপোর্ট করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

internal fun toBengaliDigits(value: Int): String {
    val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return value.toString().map { ch ->
        if (ch in '0'..'9') map[ch - '0'] else ch
    }.joinToString("")
}
