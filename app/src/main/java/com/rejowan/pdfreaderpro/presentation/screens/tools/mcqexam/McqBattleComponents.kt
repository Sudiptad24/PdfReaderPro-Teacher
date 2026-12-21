package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.rejowan.pdfreaderpro.presentation.theme.resolveFontFamilyForText
import kotlinx.coroutines.delay

private val BattleBgDark = Color(0xFF0D1420)
private val BattleCardDark = Color(0xFF151F2E)
private val BattleBorder = Color(0xFF28364C)
private val GoldColor = Color(0xFFFFCA28)
private val SilverColor = Color(0xFFB0BEC5)
private val BronzeColor = Color(0xFFFF9800)

/**
 * Classroom Battle Mode Setup Card displayed inside MCQ Setup Hub when ExamMode.BATTLE is selected.
 */
@Composable
fun BattleSetupCard(
    state: McqExamState,
    onPlayerCountChange: (Int) -> Unit,
    onPlayerNameChange: (Int, String) -> Unit,
    onPlayerMascotChange: (Int, MascotGender) -> Unit,
    onPlayerPaletteCycle: (Int, Int) -> Unit,
    onQuestionsPerPlayerChange: (Int) -> Unit,
    onTurnTimerChange: (Int) -> Unit,
    onSpeedBonusChange: (Boolean) -> Unit,
    onNegativeMarkingChange: (Boolean) -> Unit,
    onChallengeModeChange: (Boolean) -> Unit,
    onChallengePenaltyChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val config = state.battleConfig
    val players = state.battlePlayers.take(config.playerCount.coerceIn(2, 4))
    var editingMascotIndex by remember { mutableStateOf<Int?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Title Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFFCA28), Color(0xFFFF6B9D))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFF1A1200),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VS ব্যাটেল সেটআপ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "প্রতিযোগীরা পালাক্রমে একই বোর্ডে উত্তর দেবে • মোট প্রশ্ন: ${state.battleTotalQuestions}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Player Count Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "প্রতিযোগীর সংখ্যা",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        val selected = config.playerCount == count
                        FilterChip(
                            selected = selected,
                            onClick = { onPlayerCountChange(count) },
                            label = {
                                Text(
                                    text = "$count জন",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("battle_player_count_$count"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // Competitor Name + Mascot Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "প্রতিযোগীদের নাম ও মাসকট",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                players.forEachIndexed { idx, player ->
                    val teamColor = player.palette.primary
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = teamColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, teamColor.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Tappable 3D mascot badge to change character
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF101826))
                                    .border(2.dp, teamColor, RoundedCornerShape(14.dp))
                                    .clickable { editingMascotIndex = idx }
                                    .testTag("battle_player_mascot_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                McqMascotAvatar(
                                    config = player.mascotConfig,
                                    mood = MascotMood.IDLE,
                                    size = 48.dp
                                )
                            }

                            OutlinedTextField(
                                value = player.name,
                                onValueChange = { onPlayerNameChange(idx, it) },
                                singleLine = true,
                                label = { Text("প্রতিযোগী ${idx + 1}") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battle_player_name_$idx"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = teamColor,
                                    focusedLabelColor = teamColor
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // Team color cycle dot (48.dp touch target)
                            IconButton(
                                onClick = {
                                    onPlayerPaletteCycle(idx, (player.paletteIndex + 1) % battleTeamPalettes.size)
                                },
                                modifier = Modifier.testTag("battle_player_color_$idx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(teamColor)
                                        .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Questions per player
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val maxPer = state.battleMaxQuestionsPerPlayer
                Text(
                    text = "প্রত্যেকের জন্য প্রশ্ন (সর্বোচ্চ $maxPer টি)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val qOptions = buildList {
                    listOf(2, 3, 5, 10).forEach { if (it <= maxPer) add(it) }
                    if (maxPer !in this && maxPer > 0) add(maxPer)
                }.distinct().sorted()

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    qOptions.forEach { qCount ->
                        val selected = state.battleEffectiveQuestionsPerPlayer == qCount
                        FilterChip(
                            selected = selected,
                            onClick = { onQuestionsPerPlayerChange(qCount) },
                            label = {
                                Text(
                                    text = "$qCount টি",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.testTag("battle_q_per_player_$qCount")
                        )
                    }
                }
            }

            // Turn Timer
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "প্রতি টার্নের সময়সীমা",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15 to "১৫ সে.", 20 to "২০ সে.", 30 to "৩০ সে.", 0 to "অফ").forEach { (sec, label) ->
                        FilterChip(
                            selected = config.turnTimerSeconds == sec,
                            onClick = { onTurnTimerChange(sec) },
                            leadingIcon = if (sec > 0) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("battle_timer_$sec")
                        )
                    }
                }
            }

            // Rule toggles
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    BattleRuleSwitchRow(
                        title = "স্পিড বোনাস (+১ থেকে +৫)",
                        subtitle = "অর্ধেক সময়ের মধ্যে সঠিক উত্তর দিলে বোনাস পয়েন্ট",
                        checked = config.enableSpeedBonus,
                        onCheckedChange = onSpeedBonusChange,
                        testTag = "battle_speed_bonus_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    BattleRuleSwitchRow(
                        title = "নেগেটিভ মার্কিং (−২)",
                        subtitle = "ভুল উত্তরে ২ পয়েন্ট কাটা যাবে",
                        checked = config.enableNegativeMarking,
                        onCheckedChange = onNegativeMarkingChange,
                        testTag = "battle_negative_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    BattleRuleSwitchRow(
                        title = "চ্যালেঞ্জ মোড (Exam)",
                        subtitle = "১ম জনের উত্তর গোপন লক থাকবে; অন্যজন ভিন্ন অপশনে চ্যালেঞ্জ করতে পারবে",
                        checked = config.enableChallengeMode,
                        onCheckedChange = onChallengeModeChange,
                        testTag = "battle_challenge_switch"
                    )
                    if (config.enableChallengeMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = config.challengePenaltyPoints == 10,
                                onClick = { onChallengePenaltyChange(10) },
                                label = { Text("ব্যালান্সড (+২০ / −১০)", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battle_penalty_balanced")
                            )
                            FilterChip(
                                selected = config.challengePenaltyPoints == 20,
                                onClick = { onChallengePenaltyChange(20) },
                                label = { Text("ডাবল রিস্ক (+২০ / −২০)", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battle_penalty_double")
                            )
                        }
                    }
                }
            }
        }
    }

    // Mascot Picker Dialog
    val pickIdx = editingMascotIndex
    if (pickIdx != null && pickIdx in players.indices) {
        val currentPlayer = players[pickIdx]
        Dialog(onDismissRequest = { editingMascotIndex = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = BattleCardDark,
                border = BorderStroke(1.dp, currentPlayer.palette.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${currentPlayer.displayName}-এর মাসকট",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = { editingMascotIndex = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                        }
                    }
                    val rows = MascotGender.entries.chunked(4)
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { gender ->
                                val isSelected = currentPlayer.mascotGender == gender
                                Surface(
                                    onClick = {
                                        onPlayerMascotChange(pickIdx, gender)
                                        editingMascotIndex = null
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) currentPlayer.palette.primary.copy(alpha = 0.22f) else BattleBgDark,
                                    border = BorderStroke(
                                        if (isSelected) 2.dp else 1.dp,
                                        if (isSelected) currentPlayer.palette.primary else BattleBorder
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        McqMascotAvatar(
                                            config = MascotConfig(
                                                gender = gender,
                                                palette = currentPlayer.palette.mascotPalette
                                            ),
                                            mood = if (isSelected) MascotMood.HAPPY_JUMP else MascotMood.IDLE,
                                            size = 46.dp
                                        )
                                        Text(
                                            text = stringResource(gender.labelRes),
                                            color = if (isSelected) currentPlayer.palette.glow else Color.White.copy(alpha = 0.85f),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleRuleSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Compact live VS Scoreboard strip rendered above the landscape quiz stage during Battle Mode.
 */
@Composable
fun BattleScoreboardStrip(
    players: List<BattlePlayer>,
    activePlayerIndex: Int,
    turnRemainingSeconds: Int,
    turnTimerEnabled: Boolean,
    isChallengeTurn: Boolean,
    lastBanner: String?,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "battle_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            players.forEachIndexed { idx, player ->
                val isActive = idx == activePlayerIndex
                val teamColor = player.palette.primary
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp),
                    color = if (isActive) teamColor.copy(alpha = 0.22f) else BattleCardDark.copy(alpha = 0.9f),
                    border = BorderStroke(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) teamColor.copy(alpha = pulseAlpha) else BattleBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(teamColor)
                            )
                            Text(
                                text = player.displayName,
                                fontFamily = resolveFontFamilyForText(player.displayName),
                                color = if (isActive) Color.White else Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isActive && isChallengeTurn) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = Color(0xFFFF6B9D)
                                ) {
                                    Text(
                                        text = "চ্যালেঞ্জ",
                                        color = Color.White,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (player.currentStreak >= 2) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = GoldColor,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = "${player.score}",
                                color = if (isActive) player.palette.glow else Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            if (turnTimerEnabled) {
                val urgent = turnRemainingSeconds in 1..5
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (urgent) Color(0xFFEF5350).copy(alpha = 0.25f) else BattleCardDark,
                    border = BorderStroke(
                        1.dp,
                        if (urgent) Color(0xFFEF5350) else Color(0xFF26C6DA).copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (urgent) Color(0xFFFF8A80) else Color(0xFF80DEEA),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${turnRemainingSeconds}s",
                            color = if (urgent) Color(0xFFFF8A80) else Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        if (!lastBanner.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = BattleCardDark.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, GoldColor.copy(alpha = 0.45f)),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = lastBanner,
                    fontFamily = resolveFontFamilyForText(lastBanner),
                    color = GoldColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/**
 * Fullscreen animated turn-handoff overlay shown for ~1.5s before each player's turn (or steal chance).
 */
@Composable
fun BattleTurnHandoffOverlay(
    visible: Boolean,
    player: BattlePlayer?,
    isStealOffer: Boolean,
    questionNumber: Int,
    totalQuestions: Int,
    onReadyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && player != null,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 1.06f),
        modifier = modifier
    ) {
        if (player != null) {
            val accent = if (isStealOffer) Color(0xFFFF6B9D) else player.palette.primary
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD8080D16))
                    .clickable { onReadyClick() },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = BattleCardDark,
                    border = BorderStroke(2.5.dp, accent),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .widthIn(min = 300.dp, max = 440.dp)
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isStealOffer) {
                                    Icon(Icons.Rounded.Bolt, null, tint = accent, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = if (isStealOffer) {
                                        "স্টিল চান্স!"
                                    } else {
                                        "প্রশ্ন $questionNumber / $totalQuestions"
                                    },
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        McqMascotAvatar(
                            config = player.mascotConfig,
                            mood = if (isStealOffer) MascotMood.HAPPY_JUMP else MascotMood.HERO_ENTRY,
                            size = 104.dp
                        )

                        val handoffHeading = if (isStealOffer) {
                            "স্টিল করবে: ${player.displayName}!"
                        } else {
                            "এখন পালা: ${player.displayName}!"
                        }
                        Text(
                            text = handoffHeading,
                            fontFamily = resolveFontFamilyForText(handoffHeading),
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = player.palette.labelBn,
                            color = player.palette.glow,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Button(
                            onClick = onReadyClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF0A1018)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("battle_ready_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("আমি প্রস্তুত!", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated Landscape Winner Podium for 2–4 player classroom Battle Mode.
 */
@Composable
fun BattlePodiumScreen(
    state: McqExamState,
    isCustomAudioPlaying: Boolean,
    hasCustomAudioForChampion: Boolean,
    onToggleChampionAudio: () -> Unit,
    onRematch: () -> Unit,
    onReturnToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ranked = state.rankedBattlePlayers
    val champion = ranked.firstOrNull()
    var showReview by remember { mutableStateOf(false) }
    var animateIn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(80L)
        animateIn = true
    }

    val infinite = rememberInfiniteTransition(label = "podium_crown")
    val crownFloat by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crown_float"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A101B), Color(0xFF131D2E), Color(0xFF0B111B))
                )
            )
    ) {
        // Celebration confetti/balloons atmosphere for the Battle Winner!
        McqResultScoreFxOverlay(
            isHighScore = true,
            triggerId = state.resultFxTriggerId
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Compact Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = GoldColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        val championHeading = if (champion != null) {
                            "চ্যাম্পিয়ন: ${champion.displayName}!"
                        } else {
                            "ব্যাটেল ফলাফল"
                        }
                        Text(
                            text = championHeading,
                            fontFamily = resolveFontFamilyForText(championHeading),
                            color = Color.White,
                            fontSize = 15.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val podiumSub = "${state.selectedExam?.title.orEmpty()} • ${ranked.size} জন প্রতিযোগী"
                        Text(
                            text = podiumSub,
                            fontFamily = resolveFontFamilyForText(podiumSub),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasCustomAudioForChampion || champion != null) {
                        IconButton(
                            onClick = onToggleChampionAudio,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCustomAudioPlaying) GoldColor.copy(alpha = 0.25f)
                                    else Color.White.copy(alpha = 0.1f)
                                )
                                .testTag("battle_champion_audio_button")
                        ) {
                            Icon(
                                imageVector = if (isCustomAudioPlaying) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = if (isCustomAudioPlaying) "অডিও থামান" else "অডিও শুনুন",
                                tint = if (isCustomAudioPlaying) GoldColor else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (showReview) GoldColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (showReview) GoldColor else BattleBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showReview = !showReview }
                            .testTag("battle_toggle_review_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = if (showReview) GoldColor else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (showReview) "পোডিয়াম" else "ব্যাখ্যা (${state.battleTurnRecords.size})",
                                color = if (showReview) GoldColor else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (!showReview) {
                // Main Podium Stage
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val stageH = maxHeight
                    val isWide = maxWidth >= 600.dp
                    val podiumOrder = remember(ranked) {
                        buildList {
                            if (ranked.size >= 2) add(1 to ranked[1]) // Left: 2nd
                            if (ranked.isNotEmpty()) add(0 to ranked[0]) // Center: 1st
                            if (ranked.size >= 3) add(2 to ranked[2]) // Right: 3rd
                        }
                    }

                    // Strict vertical budget so 1st > 2nd > 3rd ALWAYS holds without clipping crown/mascot/labels
                    val firstPedestalH = (stageH * 0.40f).coerceIn(58.dp, 114.dp)
                    val secondPedestalH = (stageH * 0.30f).coerceIn(44.dp, 86.dp)
                    val thirdPedestalH = (stageH * 0.22f).coerceIn(34.dp, 64.dp)
                    val firstMascotSize = (stageH * 0.23f).coerceIn(38.dp, 68.dp)
                    val otherMascotSize = (stageH * 0.18f).coerceIn(32.dp, 54.dp)
                    val ultraShort = stageH < 210.dp

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Top 3 Podium columns
                        Row(
                            modifier = Modifier
                                .weight(if (ranked.size >= 4 && isWide) 0.72f else 1f)
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            podiumOrder.forEach { (rankIdx, player) ->
                                val targetHeight = when (rankIdx) {
                                    0 -> firstPedestalH
                                    1 -> secondPedestalH
                                    else -> thirdPedestalH
                                }
                                val animatedHeight by animateDpAsState(
                                    targetValue = if (animateIn) targetHeight else 16.dp,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    ),
                                    label = "podium_height_$rankIdx"
                                )
                                val medalColor = when (rankIdx) {
                                    0 -> GoldColor
                                    1 -> SilverColor
                                    else -> BronzeColor
                                }
                                val rankText = when (rankIdx) {
                                    0 -> "১ম"
                                    1 -> "২য়"
                                    else -> "৩য়"
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    if (rankIdx == 0) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = "চ্যাম্পিয়ন",
                                            tint = GoldColor,
                                            modifier = Modifier
                                                .size(if (ultraShort) 14.dp else 18.dp)
                                                .graphicsLayer { translationY = crownFloat * 0.5f }
                                        )
                                    }
                                    McqMascotAvatar(
                                        config = player.mascotConfig,
                                        mood = when {
                                            rankIdx == 0 && isCustomAudioPlaying -> MascotMood.SPEAKING
                                            rankIdx == 0 -> MascotMood.RESULT_TROPHY
                                            rankIdx == 1 -> MascotMood.RESULT_CLAP
                                            else -> MascotMood.RESULT_CHEER
                                        },
                                        size = if (rankIdx == 0) firstMascotSize else otherMascotSize
                                    )
                                    Text(
                                        text = player.displayName,
                                        color = Color.White,
                                        fontSize = if (rankIdx == 0) 12.sp else 11.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${player.score} পয়েন্ট • ${player.gradeInfo.grade}",
                                        color = medalColor,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    // Rising pedestal
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(animatedHeight),
                                        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                                        color = medalColor.copy(alpha = 0.22f),
                                        border = BorderStroke(1.5.dp, medalColor.copy(alpha = 0.85f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            if (ultraShort && rankIdx == 2) {
                                                Text(
                                                    text = "$rankText • ঠিক ${player.correctCount}/${player.wrongCount}",
                                                    color = medalColor,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    text = rankText,
                                                    color = medalColor,
                                                    fontSize = if (rankIdx == 0) 17.sp else 14.sp,
                                                    fontWeight = FontWeight.Black,
                                                    lineHeight = 17.sp
                                                )
                                                Text(
                                                    text = "সঠিক ${player.correctCount} | ভুল ${player.wrongCount}",
                                                    color = Color.White.copy(alpha = 0.92f),
                                                    fontSize = 9.5.sp,
                                                    lineHeight = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                                if (player.answeredTurns > 0 && !ultraShort) {
                                                    Text(
                                                        text = "গড় ${"%.1f".format(player.averageAnswerSeconds)}s" +
                                                            if (player.challengeWinCount > 0) " • চ্যালেঞ্জ ${player.challengeWinCount}" else "",
                                                        color = Color.White.copy(alpha = 0.78f),
                                                        fontSize = 9.sp,
                                                        lineHeight = 11.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4th player card beside podium on wide screens
                        if (ranked.size >= 4 && isWide) {
                            val p4 = ranked[3]
                            Surface(
                                modifier = Modifier
                                    .weight(0.28f)
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = BattleCardDark,
                                border = BorderStroke(1.5.dp, p4.palette.primary.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "৪র্থ স্থান",
                                        color = p4.palette.glow,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    McqMascotAvatar(
                                        config = p4.mascotConfig,
                                        mood = MascotMood.RESULT_CHEER,
                                        size = 64.dp
                                    )
                                    Text(
                                        text = p4.displayName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${p4.score} পয়েন্ট • ${p4.gradeInfo.grade}",
                                        color = GoldColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "সঠিক ${p4.correctCount} | ভুল ${p4.wrongCount}",
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Review List showing who answered each question & explanation
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(state.battleTurnRecords) { rec ->
                        val borderColor = if (rec.isCorrect) Color(0xFF4CAF50) else Color(0xFFEF5350)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BattleCardDark,
                            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(rec.playerColor)
                                        )
                                        Text(
                                            text = "প্রশ্ন ${rec.questionIndex + 1} • ${rec.playerName}" +
                                                if (rec.isChallengeAttempt) " (চ্যালেঞ্জ)" else "",
                                            color = rec.playerColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = when {
                                            rec.isCorrect -> "+${rec.pointsDelta} পয়েন্ট"
                                            rec.pointsDelta < 0 -> "${rec.pointsDelta} পয়েন্ট"
                                            else -> "০ পয়েন্ট"
                                        },
                                        color = borderColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = rec.questionText,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val correctText = rec.options.getOrNull(rec.correctIndex).orEmpty()
                                Text(
                                    text = "সঠিক উত্তর: $correctText",
                                    color = Color(0xFF81C784),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                if (rec.explanation.isNotBlank()) {
                                    Text(
                                        text = rec.explanation,
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Bottom Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReturnToHub,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("battle_hub_button"),
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, BattleBorder)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("এক্সাম হাব", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Button(
                    onClick = onRematch,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(38.dp)
                        .testTag("battle_rematch_button"),
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldColor,
                        contentColor = Color(0xFF1A1200)
                    )
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("আবার লড়াই (Rematch)", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * Compact non-blocking Challenge Decision bar rendered on the Battle quiz stage after the primary
 * player blindly locks an answer. Leaves the question & all 4 options visible (with the primary
 * player's locked choice marked neutrally) so opponents can decide whether to Challenge (+20 / -penalty).
 */
@Composable
fun BattleChallengeDecisionBar(
    players: List<BattlePlayer>,
    primaryPlayerIndex: Int,
    penaltyPoints: Int,
    lockedOptionLetter: String? = null,
    onAcceptChallenge: (challengerIndex: Int) -> Unit,
    onDeclineChallenge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryPlayer = players.getOrNull(primaryPlayerIndex) ?: return
    val challengers = players.mapIndexedNotNull { idx, p ->
        if (idx == primaryPlayerIndex) null else idx to p
    }
    val lockLabel = if (!lockedOptionLetter.isNullOrBlank()) {
        "${primaryPlayer.displayName} (অপশন $lockedOptionLetter) লক • চ্যালেঞ্জ (+২০/−$penaltyPoints)?"
    } else {
        "${primaryPlayer.displayName} লক • চ্যালেঞ্জ (+২০/−$penaltyPoints)?"
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1B2438),
        border = BorderStroke(1.2.dp, Color(0xFFFFCA28).copy(alpha = 0.78f)),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = Color(0xFFFFCA28),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = lockLabel,
                fontFamily = resolveFontFamilyForText(lockLabel),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            challengers.forEach { (idx, challenger) ->
                Button(
                    onClick = { onAcceptChallenge(idx) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = challenger.palette.primary,
                        contentColor = Color(0xFF0A1219)
                    ),
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("battle_challenge_accept_$idx")
                ) {
                    val btnLabel = "${challenger.displayName} চ্যালেঞ্জ!"
                    Text(
                        text = btnLabel,
                        fontFamily = resolveFontFamilyForText(btnLabel),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
            }
            OutlinedButton(
                onClick = onDeclineChallenge,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .height(28.dp)
                    .testTag("battle_challenge_decline")
            ) {
                Text(
                    text = "ছেড়ে দিন",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                )
            }
        }
    }
}

