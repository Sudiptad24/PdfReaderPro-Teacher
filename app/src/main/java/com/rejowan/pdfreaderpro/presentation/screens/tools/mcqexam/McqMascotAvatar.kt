package com.rejowan.pdfreaderpro.presentation.screens.tools.mcqexam

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun McqMascotAvatar(
    config: MascotConfig,
    mood: MascotMood,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp
) {
    val infinite = rememberInfiniteTransition(label = "mascot_loop")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mascot_phase"
    )
    val fastPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mascot_fast_phase"
    )
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mascot_blink"
    )

    val isBlinking = blinkCycle in 0.91f..0.97f &&
        mood != MascotMood.HAPPY_JUMP &&
        mood != MascotMood.RESULT_TROPHY &&
        mood != MascotMood.SAD_POUT

    val palette = config.palette
    val bounceTarget = when (mood) {
        MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY -> -10f
        MascotMood.RESULT_CLAP, MascotMood.RESULT_CHEER -> -6f
        MascotMood.SAD_POUT -> 6f
        else -> 0f
    }
    val moodOffset by animateFloatAsState(
        targetValue = bounceTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mascot_mood_offset"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val unit = minOf(w, h) / 100f

        val bobY = when (mood) {
            MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY ->
                -abs(sin(fastPhase)) * 8.5f * unit + moodOffset * 0.22f * unit
            MascotMood.RESULT_CLAP, MascotMood.RESULT_CHEER ->
                -abs(sin(fastPhase * 0.85f)) * 5.2f * unit
            MascotMood.LISTENING -> sin(phase * 1.4f) * 2.0f * unit
            MascotMood.SPEAKING -> sin(fastPhase) * 1.8f * unit
            MascotMood.CHECK_WATCH -> sin(fastPhase * 0.7f) * 1.4f * unit
            MascotMood.SAD_POUT -> 3.5f * unit + sin(phase) * 1.1f * unit
            MascotMood.COMFORT, MascotMood.RESULT_HUG -> sin(phase) * 2.3f * unit
            MascotMood.PULL_EXPAND -> sin(fastPhase * 1.2f) * 1.6f * unit
            MascotMood.HERO_ENTRY -> sin(phase * 1.5f) * 2.4f * unit
            else -> sin(phase) * 2.2f * unit
        }

        val tiltDeg = when (mood) {
            MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY -> sin(fastPhase) * 7.5f
            MascotMood.LISTENING -> -5f + sin(phase) * 2.4f
            MascotMood.THINKING -> 6f + sin(phase * 0.7f) * 1.8f
            MascotMood.CHECK_WATCH -> -7f + sin(fastPhase * 0.5f) * 1.5f
            MascotMood.SAD_POUT -> -6f + sin(phase * 0.8f) * 2f
            MascotMood.COMFORT, MascotMood.RESULT_HUG -> sin(phase * 0.9f) * 3.8f
            MascotMood.PULL_EXPAND -> -16f + sin(fastPhase * 1.3f) * 2.5f
            MascotMood.RESULT_CHEER -> sin(fastPhase * 0.7f) * 5.8f
            else -> sin(phase * 0.7f) * 1.6f
        }

        // Ground contact shadow ellipse (anchored to floor for convincing 3D depth)
        val shadowScale = (1f - ((-bobY) / (30f * unit))).coerceIn(0.64f, 1.06f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.44f), Color.Transparent),
                center = Offset(cx, h - 6.8f * unit),
                radius = 25f * unit * shadowScale
            ),
            topLeft = Offset(cx - 24f * unit * shadowScale, h - 10.6f * unit),
            size = Size(48f * unit * shadowScale, 7.6f * unit)
        )

        // Atmospheric 3D rim aura behind character
        val auraAlpha = when (mood) {
            MascotMood.LISTENING -> 0.30f + 0.14f * sin(fastPhase)
            MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY, MascotMood.HERO_ENTRY -> 0.40f
            MascotMood.CHECK_WATCH -> 0.28f + 0.08f * sin(fastPhase)
            MascotMood.COMFORT, MascotMood.RESULT_HUG -> 0.26f
            MascotMood.SAD_POUT -> 0.14f
            else -> 0.20f
        }
        val auraColor = when (mood) {
            MascotMood.SAD_POUT -> Color(0xFF64B5F6)
            MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY -> Color(0xFFFFD54F)
            MascotMood.CHECK_WATCH -> Color(0xFFFFB74D)
            MascotMood.COMFORT, MascotMood.RESULT_HUG -> palette.glow
            else -> palette.primary
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraColor.copy(alpha = auraAlpha), Color.Transparent),
                center = Offset(cx, h * 0.48f),
                radius = 46f * unit
            ),
            radius = 46f * unit,
            center = Offset(cx, h * 0.48f)
        )

        // Listening sound-wave rings + mini equalizer bars
        if (mood == MascotMood.LISTENING) {
            val r1 = 35f * unit + ((phase / (2f * PI.toFloat())) * 10f * unit)
            val a1 = (1f - phase / (2f * PI.toFloat())).coerceIn(0f, 1f) * 0.55f
            drawCircle(
                color = palette.primary.copy(alpha = a1),
                radius = r1,
                center = Offset(cx, h * 0.44f),
                style = Stroke(width = 1.6f * unit)
            )
            for (i in 0..2) {
                val bh = (4f + abs(sin(fastPhase + i * 1.1f)) * 9f) * unit
                val xL = cx - (34f - i * 4.5f) * unit
                val xR = cx + (34f - i * 4.5f) * unit
                drawRoundRect(
                    color = palette.glow.copy(alpha = 0.85f),
                    topLeft = Offset(xL - 1.4f * unit, h * 0.52f - bh / 2f),
                    size = Size(2.8f * unit, bh),
                    cornerRadius = CornerRadius(2f * unit, 2f * unit)
                )
                drawRoundRect(
                    color = palette.glow.copy(alpha = 0.85f),
                    topLeft = Offset(xR - 1.4f * unit, h * 0.52f - bh / 2f),
                    size = Size(2.8f * unit, bh),
                    cornerRadius = CornerRadius(2f * unit, 2f * unit)
                )
            }
        }

        // Character render pipeline with grounded 3D transform
        translate(left = 0f, top = bobY) {
            rotate(degrees = tiltDeg, pivot = Offset(cx, h * 0.66f)) {
                when (config.gender) {
                    MascotGender.ROBO_CAT ->
                        drawRoboCat3D(cx, h * 0.50f, unit, palette, mood, isBlinking, phase, fastPhase)
                    MascotGender.DRUM_BUDDY ->
                        drawDrumBuddy3D(cx, h * 0.50f, unit, palette, mood, isBlinking, phase, fastPhase)
                    else ->
                        drawHumanoidCharacter3D(
                            cx = cx,
                            cy = h * 0.50f,
                            unit = unit,
                            gender = config.gender,
                            palette = palette,
                            mood = mood,
                            isBlinking = isBlinking,
                            phase = phase,
                            fastPhase = fastPhase
                        )
                }
            }
        }

        // Crisp floating mood props & particles
        drawMoodEffects(
            cx = cx,
            cy = h * 0.44f,
            unit = unit,
            palette = palette,
            mood = mood,
            phase = phase,
            fastPhase = fastPhase
        )
    }
}

private fun darken(color: Color, factor: Float = 0.72f): Color =
    Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = color.alpha
    )

private fun lighten(color: Color, amount: Float = 0.28f): Color =
    Color(
        red = (color.red + (1f - color.red) * amount).coerceIn(0f, 1f),
        green = (color.green + (1f - color.green) * amount).coerceIn(0f, 1f),
        blue = (color.blue + (1f - color.blue) * amount).coerceIn(0f, 1f),
        alpha = color.alpha
    )

private fun DrawScope.drawHumanoidCharacter3D(
    cx: Float,
    cy: Float,
    unit: Float,
    gender: MascotGender,
    palette: MascotPalette,
    mood: MascotMood,
    isBlinking: Boolean,
    phase: Float,
    fastPhase: Float
) {
    val isNinja = gender == MascotGender.NINJA
    val isHero = gender == MascotGender.SKY_HERO
    val isFoodie = gender == MascotGender.FOODIE_BUDDY
    val isJester = gender == MascotGender.JESTER
    val isGirl = gender == MascotGender.GIRL

    val skinLight = when {
        isFoodie -> Color(0xFFFFD8B8)
        isJester -> Color(0xFFFFCFA8)
        isHero -> Color(0xFFFFD1A8)
        else -> Color(0xFFFFE7D4)
    }
    val skinMid = when {
        isFoodie -> Color(0xFFF0B384)
        isJester -> Color(0xFFE7A272)
        isHero -> Color(0xFFEDA672)
        else -> Color(0xFFF6CAA8)
    }
    val skinShadow = when {
        isHero || isJester || isFoodie -> Color(0xFFC98052)
        else -> Color(0xFFD99A72)
    }

    val outfitMain = when {
        isNinja -> Color(0xFF1F2B47)
        isFoodie -> Color(0xFFD32F2F) // Classic bright desi kurta red
        isJester -> Color(0xFFFFF8E1) // Cream Bengali panjabi/dhoti base
        isHero -> skinMid // Warm sun-kissed village kid hero torso
        else -> palette.primary
    }
    val outfitDark = when {
        isNinja -> Color(0xFF0E1526)
        isFoodie -> Color(0xFF8E0000)
        isJester -> Color(0xFFE6D5B8)
        isHero -> skinShadow
        else -> palette.secondary
    }
    val shoeColor = when {
        isNinja -> Color(0xFF111827)
        isJester -> Color(0xFF6D4C41)
        isHero -> Color(0xFF8D5524)
        isFoodie -> Color(0xFF3E2723)
        else -> Color(0xFF222E46)
    }

    // Flowing scarf tails for Ninja or festive sash flutter for Jester (no western cape for desi hero)
    if (isHero) {
        val sashWave = sin(phase * 1.3f) * 3.2f * unit
        val waistKnot = Path().apply {
            moveTo(cx + 12f * unit, cy + 22f * unit)
            quadraticTo(cx + 22f * unit + sashWave, cy + 27f * unit, cx + 20f * unit + sashWave, cy + 33f * unit)
            lineTo(cx + 15f * unit + sashWave * 0.6f, cy + 31f * unit)
            close()
        }
        drawPath(waistKnot, Color(0xFFFFB300))
    } else if (isNinja) {
        val sway = sin(fastPhase * 0.65f) * 4.5f * unit
        val tail1 = Path().apply {
            moveTo(cx + 15f * unit, cy - 19f * unit)
            quadraticTo(cx + 30f * unit, cy - 16f * unit + sway, cx + 38f * unit, cy - 8f * unit + sway)
            lineTo(cx + 34f * unit, cy - 3f * unit + sway)
            quadraticTo(cx + 26f * unit, cy - 11f * unit + sway * 0.5f, cx + 14f * unit, cy - 14f * unit)
            close()
        }
        val tail2 = Path().apply {
            moveTo(cx + 15f * unit, cy - 16f * unit)
            quadraticTo(cx + 28f * unit, cy - 9f * unit + sway * 0.7f, cx + 33f * unit, cy + 1f * unit + sway * 0.8f)
            lineTo(cx + 28f * unit, cy + 3f * unit + sway * 0.8f)
            quadraticTo(cx + 22f * unit, cy - 6f * unit, cx + 13f * unit, cy - 12f * unit)
            close()
        }
        drawPath(tail1, palette.primary)
        drawPath(tail2, palette.secondary)
    } else if (isGirl) {
        val hairDark = Color(0xFF281F3D)
        val hairMid = Color(0xFF423266)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(hairMid, hairDark),
                center = Offset(cx - 8f * unit, cy - 22f * unit),
                radius = 30f * unit
            ),
            topLeft = Offset(cx - 26f * unit, cy - 28f * unit),
            size = Size(52f * unit, 44f * unit)
        )
        val sway = sin(phase * 1.2f) * 2.5f * unit
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(lighten(hairMid, 0.14f), hairDark),
                center = Offset(cx - 27f * unit + sway, cy - 5f * unit),
                radius = 12f * unit
            ),
            topLeft = Offset(cx - 32.5f * unit + sway, cy - 12f * unit),
            size = Size(14f * unit, 23f * unit)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(lighten(hairMid, 0.14f), hairDark),
                center = Offset(cx + 23f * unit + sway, cy - 5f * unit),
                radius = 12f * unit
            ),
            topLeft = Offset(cx + 18.5f * unit + sway, cy - 12f * unit),
            size = Size(14f * unit, 23f * unit)
        )
    }

    // 3D Sneakers with impatient right-foot tap during CHECK_WATCH
    val footTapY = if (mood == MascotMood.CHECK_WATCH) -abs(sin(fastPhase * 1.6f)) * 2.8f * unit else 0f
    draw3DShoe(cx - 12.5f * unit, cy + 30.8f * unit, 10.5f * unit, 6.8f * unit, shoeColor, palette.hairAccent, unit)
    draw3DShoe(cx + 2.0f * unit, cy + 30.8f * unit + footTapY, 10.5f * unit, 6.8f * unit, shoeColor, palette.hairAccent, unit)

    // 3D Torso (wider rounded belly for Foodie Buddy, athletic for Sky Hero)
    val torsoHalfW = when {
        isFoodie -> 21.5f * unit
        isJester -> 18.5f * unit
        else -> 16.5f * unit
    }
    val torsoBotW = when {
        isFoodie -> 23f * unit
        isJester -> 20.5f * unit
        else -> 19f * unit
    }
    val bodyPath = Path().apply {
        moveTo(cx - torsoHalfW, cy + 12f * unit)
        quadraticTo(cx, cy + 6.5f * unit, cx + torsoHalfW, cy + 12f * unit)
        lineTo(cx + torsoBotW, cy + 31.5f * unit)
        quadraticTo(cx, cy + 35.5f * unit, cx - torsoBotW, cy + 31.5f * unit)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.radialGradient(
            colors = listOf(lighten(outfitMain, 0.24f), outfitMain, outfitDark),
            center = Offset(cx - 7f * unit, cy + 15f * unit),
            radius = 28f * unit
        )
    )
    // Specular rim stroke along top shoulder
    drawArc(
        color = Color.White.copy(alpha = 0.26f),
        startAngle = 195f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(cx - torsoHalfW + 1f * unit, cy + 8.5f * unit),
        size = Size(torsoHalfW * 2f - 2f * unit, 9f * unit),
        style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round)
    )

    // Character-specific outfit details
    when {
        isFoodie -> {
            // Classic jolly desi kurta vest: cream center placket, black sleeveless vest flaps & gold buttons
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF263238), Color(0xFF102027))),
                topLeft = Offset(cx - 20f * unit, cy + 11f * unit),
                size = Size(12.5f * unit, 21f * unit),
                cornerRadius = CornerRadius(4f * unit, 4f * unit)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF263238), Color(0xFF102027))),
                topLeft = Offset(cx + 7.5f * unit, cy + 11f * unit),
                size = Size(12.5f * unit, 21f * unit),
                cornerRadius = CornerRadius(4f * unit, 4f * unit)
            )
            // White kurta placket collar + gleaming buttons
            drawRoundRect(
                color = Color(0xFFFFF8E1),
                topLeft = Offset(cx - 4.2f * unit, cy + 9f * unit),
                size = Size(8.4f * unit, 13f * unit),
                cornerRadius = CornerRadius(2f * unit, 2f * unit)
            )
            drawCircle(Color(0xFFFFCA28), 1.6f * unit, Offset(cx, cy + 13.5f * unit))
            drawCircle(Color(0xFFFFCA28), 1.6f * unit, Offset(cx, cy + 18.2f * unit))
            // Festive waist belt band
            drawRoundRect(
                color = palette.primary,
                topLeft = Offset(cx - 21f * unit, cy + 28.5f * unit),
                size = Size(42f * unit, 3.8f * unit),
                cornerRadius = CornerRadius(1.8f * unit, 1.8f * unit)
            )
        }
        isHero -> {
            // Desi kid hero: strong rounded chest highlight, saffron dhoti-wrap with crisp gold border & armbands
            drawArc(
                color = Color.White.copy(alpha = 0.24f),
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(cx - 10f * unit, cy + 12f * unit),
                size = Size(20f * unit, 8f * unit),
                style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round)
            )
            // Saffron/orange dhoti wrap
            val dhotiPath = Path().apply {
                moveTo(cx - 17.5f * unit, cy + 21f * unit)
                lineTo(cx + 17.5f * unit, cy + 21f * unit)
                lineTo(cx + 19.5f * unit, cy + 32f * unit)
                quadraticTo(cx, cy + 36f * unit, cx - 19.5f * unit, cy + 32f * unit)
                close()
            }
            drawPath(
                dhotiPath,
                Brush.verticalGradient(listOf(Color(0xFFFF8F00), Color(0xFFE65100)))
            )
            // Gold dhoti belt & lower trim border
            drawRoundRect(
                color = Color(0xFFFFD54F),
                topLeft = Offset(cx - 18f * unit, cy + 20.5f * unit),
                size = Size(36f * unit, 3.6f * unit),
                cornerRadius = CornerRadius(1.6f * unit, 1.6f * unit)
            )
            drawLine(
                color = Color(0xFFFFE082),
                start = Offset(cx - 18f * unit, cy + 30.2f * unit),
                end = Offset(cx + 18f * unit, cy + 30.2f * unit),
                strokeWidth = 2.0f * unit,
                cap = StrokeCap.Round
            )
            // Central gold medallion dot
            drawCircle(Color(0xFFFFF59D), 2.3f * unit, Offset(cx, cy + 22.3f * unit))
        }
        isNinja -> {
            // Diagonal sash + theme belt
            drawLine(
                color = palette.primary,
                start = Offset(cx - 13f * unit, cy + 11f * unit),
                end = Offset(cx + 15f * unit, cy + 28f * unit),
                strokeWidth = 3.8f * unit,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = palette.secondary,
                topLeft = Offset(cx - 18f * unit, cy + 26.5f * unit),
                size = Size(36f * unit, 4f * unit),
                cornerRadius = CornerRadius(2f * unit, 2f * unit)
            )
            drawMiniStar(Offset(cx, cy + 28.5f * unit), 2.7f * unit, Color.White)
        }
        isJester -> {
            // Traditional Bengali dhoti-wrap + festive diagonal red/gold uttoriyo sash!
            drawPath(
                path = Path().apply {
                    moveTo(cx - 19f * unit, cy + 22f * unit)
                    lineTo(cx + 19f * unit, cy + 22f * unit)
                    lineTo(cx + 21f * unit, cy + 32f * unit)
                    quadraticTo(cx, cy + 36f * unit, cx - 21f * unit, cy + 32f * unit)
                    close()
                },
                color = Color(0xFFFFF3E0)
            )
            // Crimson & gold uttoriyo sash diagonally across torso
            drawLine(
                color = Color(0xFFC62828),
                start = Offset(cx - 14f * unit, cy + 10.5f * unit),
                end = Offset(cx + 16.5f * unit, cy + 26.5f * unit),
                strokeWidth = 5.4f * unit,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFFCA28),
                start = Offset(cx - 13.5f * unit, cy + 12f * unit),
                end = Offset(cx + 16f * unit, cy + 27.8f * unit),
                strokeWidth = 1.6f * unit,
                cap = StrokeCap.Round
            )
            // Gold dhoti border & waistband
            drawRoundRect(
                color = Color(0xFFFFB300),
                topLeft = Offset(cx - 19.5f * unit, cy + 22f * unit),
                size = Size(39f * unit, 3.2f * unit),
                cornerRadius = CornerRadius(1.6f * unit, 1.6f * unit)
            )
            drawLine(
                color = Color(0xFFC62828),
                start = Offset(cx - 19f * unit, cy + 30.8f * unit),
                end = Offset(cx + 19f * unit, cy + 30.8f * unit),
                strokeWidth = 2.0f * unit,
                cap = StrokeCap.Round
            )
        }
        else -> {
            // Stylish Girl & Boy hoodie drawstrings + star crest
            drawOval(
                color = outfitDark.copy(alpha = 0.55f),
                topLeft = Offset(cx - 11f * unit, cy + 8.5f * unit),
                size = Size(22f * unit, 6.2f * unit)
            )
            drawLine(Color.White.copy(alpha = 0.85f), Offset(cx - 4f * unit, cy + 13.5f * unit), Offset(cx - 4f * unit, cy + 19.5f * unit), 1.6f * unit, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.85f), Offset(cx + 4f * unit, cy + 13.5f * unit), Offset(cx + 4f * unit, cy + 19.5f * unit), 1.6f * unit, StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = 0.94f), 4.2f * unit, Offset(cx, cy + 24.5f * unit))
            drawMiniStar(Offset(cx, cy + 24.5f * unit), 3.0f * unit, palette.secondary)
        }
    }

    // Back arm layer (arms behind head for normal poses; front hand overlay drawn after head for THINKING & CHECK_WATCH!)
    val drawArmsBehind = mood != MascotMood.THINKING && mood != MascotMood.CHECK_WATCH
    if (drawArmsBehind) {
        drawArticulatedMoodArms(cx, cy, unit, outfitMain, skinLight, mood, fastPhase, phase)
    }

    // 3D Neck
    drawRoundRect(
        color = skinShadow,
        topLeft = Offset(cx - 4.5f * unit, cy + 5.5f * unit),
        size = Size(9f * unit, 6.5f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit)
    )

    // Ears (shaded)
    drawCircle(
        brush = Brush.radialGradient(listOf(skinMid, skinShadow), Offset(cx - 21f * unit, cy - 9f * unit), 6f * unit),
        radius = 4.6f * unit,
        center = Offset(cx - 21.5f * unit, cy - 8f * unit)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(skinMid, skinShadow), Offset(cx + 21f * unit, cy - 9f * unit), 6f * unit),
        radius = 4.6f * unit,
        center = Offset(cx + 21.5f * unit, cy - 8f * unit)
    )

    // 3D Rounded Head with key specular light from top-left
    val headW = if (isFoodie) 45f * unit else 43f * unit
    val headH = if (isFoodie) 38.5f * unit else 37.5f * unit
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skinLight, skinMid, skinShadow.copy(alpha = 0.92f)),
            center = Offset(cx - 8f * unit, cy - 18f * unit),
            radius = 29f * unit
        ),
        topLeft = Offset(cx - headW / 2f, cy - 28f * unit),
        size = Size(headW, headH)
    )

    // Soft glossy forehead 3D highlight
    if (!isNinja) {
        drawOval(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(cx - 12f * unit, cy - 22f * unit),
            size = Size(13f * unit, 5.5f * unit)
        )
    }

    // Rosy cheeks
    val cheekAlpha = if (mood == MascotMood.HAPPY_JUMP || mood == MascotMood.RESULT_TROPHY || isFoodie) 0.50f else 0.34f
    if (!isNinja) {
        drawOval(palette.cheekTint.copy(alpha = cheekAlpha), Offset(cx - 17.5f * unit, cy - 4.5f * unit), Size(7.8f * unit, 4.4f * unit))
        drawOval(palette.cheekTint.copy(alpha = cheekAlpha), Offset(cx + 9.7f * unit, cy - 4.5f * unit), Size(7.8f * unit, 4.4f * unit))
    }

    // Character Hair, Mask, Turban, Hat or Headphones
    when (gender) {
        MascotGender.GIRL -> drawGirlHairAndBow(cx, cy, unit, palette)
        MascotGender.BOY -> drawBoyHairAndHeadphones(cx, cy, unit, palette)
        MascotGender.NINJA -> drawNinjaHoodAndHeadband(cx, cy, unit, palette)
        MascotGender.JESTER -> drawJesterTurban(cx, cy, unit, palette)
        MascotGender.SKY_HERO -> drawSkyHeroHair(cx, cy, unit)
        MascotGender.FOODIE_BUDDY -> drawChefHat3D(cx, cy, unit, palette)
        else -> Unit
    }

    // Expressive Face (glances down-left when checking watch!)
    val glanceX = if (mood == MascotMood.CHECK_WATCH) -2.8f * unit else 0f
    val glanceY = if (mood == MascotMood.CHECK_WATCH) 2.2f * unit else 0f
    translate(left = glanceX, top = glanceY) {
        drawMascotFace(cx, cy, unit, palette, mood, isBlinking, fastPhase, isMaskFace = isNinja)
    }

    // Playful witty curled black moustache for both Jester (Gopal Bhar-style) & Foodie Buddy (Motu-Patlu-style)
    if ((isJester || isFoodie) && mood != MascotMood.SAD_POUT) {
        val stacheColor = Color(0xFF1A120F)
        val thick = if (isFoodie) 1.55f else 1.25f
        val stacheL = Path().apply {
            moveTo(cx, cy - 0.8f * unit)
            quadraticTo(cx - 6.5f * unit * thick, cy - 3.8f * unit * thick, cx - 10.2f * unit * thick, cy - 0.8f * unit)
            quadraticTo(cx - 12f * unit * thick, cy - 3.4f * unit, cx - 9.2f * unit * thick, cy - 4.4f * unit)
            quadraticTo(cx - 4.5f * unit * thick, cy - 1.5f * unit, cx, cy + 1.2f * unit)
            close()
        }
        val stacheR = Path().apply {
            moveTo(cx, cy - 0.8f * unit)
            quadraticTo(cx + 6.5f * unit * thick, cy - 3.8f * unit * thick, cx + 10.2f * unit * thick, cy - 0.8f * unit)
            quadraticTo(cx + 12f * unit * thick, cy - 3.4f * unit, cx + 9.2f * unit * thick, cy - 4.4f * unit)
            quadraticTo(cx + 4.5f * unit * thick, cy - 1.5f * unit, cx, cy + 1.2f * unit)
            close()
        }
        drawPath(stacheL, stacheColor)
        drawPath(stacheR, stacheColor)
    }

    // Foreground articulated poses (hand right on chin/mouth for THINKING, glowing smartwatch wrist for CHECK_WATCH!)
    if (!drawArmsBehind) {
        drawArticulatedMoodArms(cx, cy, unit, outfitMain, skinLight, mood, fastPhase, phase)
    }

    // Victory Golden Trophy when scoring A+ / A
    if (mood == MascotMood.RESULT_TROPHY) {
        drawTrophy3D(cx + 24f * unit, cy + 5f * unit + sin(fastPhase) * 2.5f * unit, unit)
    }
}

private fun DrawScope.drawRoboCat3D(
    cx: Float,
    cy: Float,
    unit: Float,
    palette: MascotPalette,
    mood: MascotMood,
    isBlinking: Boolean,
    phase: Float,
    fastPhase: Float
) {
    // Glossy theme-tinted spherical robot cat body
    val shellMain = palette.primary
    val shellDark = palette.secondary
    val shellLight = lighten(shellMain, 0.36f)

    // Stubby white 3D feet
    draw3DShoe(cx - 12.5f * unit, cy + 30.8f * unit, 11f * unit, 6.4f * unit, Color(0xFFF1F5F9), palette.primary, unit)
    draw3DShoe(cx + 1.5f * unit, cy + 30.8f * unit, 11f * unit, 6.4f * unit, Color(0xFFF1F5F9), palette.primary, unit)

    // Round body shell
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(shellLight, shellMain, shellDark),
            center = Offset(cx - 8f * unit, cy + 14f * unit),
            radius = 25f * unit
        ),
        topLeft = Offset(cx - 19f * unit, cy + 7f * unit),
        size = Size(38f * unit, 27f * unit)
    )
    // Smooth white belly oval + signature 3D semicircular gadget pocket
    drawOval(
        brush = Brush.radialGradient(listOf(Color.White, Color(0xFFE2E8F0)), Offset(cx - 4f * unit, cy + 16f * unit), 16f * unit),
        topLeft = Offset(cx - 13f * unit, cy + 12f * unit),
        size = Size(26f * unit, 20f * unit)
    )
    drawArc(
        color = shellDark.copy(alpha = 0.65f),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - 8.5f * unit, cy + 16f * unit),
        size = Size(17f * unit, 12f * unit),
        style = Stroke(width = 1.6f * unit)
    )

    // Red collar & golden glowing bell
    drawRoundRect(
        color = Color(0xFFE53935),
        topLeft = Offset(cx - 15f * unit, cy + 6f * unit),
        size = Size(30f * unit, 4.2f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFB300)), Offset(cx - 1.5f * unit, cy + 9f * unit), 6f * unit),
        radius = 4.2f * unit,
        center = Offset(cx, cy + 10f * unit)
    )
    drawCircle(Color(0xFF4E342E), 1.0f * unit, Offset(cx, cy + 10.6f * unit))

    val drawArmsBehind = mood != MascotMood.THINKING && mood != MascotMood.CHECK_WATCH
    if (drawArmsBehind) {
        drawArticulatedMoodArms(cx, cy, unit, shellMain, Color(0xFFF8FAFC), mood, fastPhase, phase)
    }

    // Large glossy spherical robot cat head (3D plastic sheen!)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(shellLight, shellMain, shellDark),
            center = Offset(cx - 9f * unit, cy - 22f * unit),
            radius = 29f * unit
        ),
        radius = 24f * unit,
        center = Offset(cx, cy - 10f * unit)
    )
    // Inner smooth white face plate
    drawOval(
        brush = Brush.radialGradient(listOf(Color.White, Color(0xFFE8EEF5)), Offset(cx - 6f * unit, cy - 12f * unit), 24f * unit),
        topLeft = Offset(cx - 19f * unit, cy - 21f * unit),
        size = Size(38f * unit, 30f * unit)
    )
    // Cute round red glossy nose
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFF8A80), Color(0xFFD32F2F)), Offset(cx - 1.2f * unit, cy - 6.8f * unit), 5f * unit),
        radius = 3.2f * unit,
        center = Offset(cx, cy - 5.5f * unit)
    )
    // Whisker curves
    val ink = Color(0xFF263238)
    listOf(-1f, 1f).forEach { dir ->
        drawLine(ink, Offset(cx + dir * 7f * unit, cy - 4.5f * unit), Offset(cx + dir * 18f * unit, cy - 7f * unit), 1.3f * unit, StrokeCap.Round)
        drawLine(ink, Offset(cx + dir * 7f * unit, cy - 2.2f * unit), Offset(cx + dir * 18.5f * unit, cy - 2.2f * unit), 1.3f * unit, StrokeCap.Round)
        drawLine(ink, Offset(cx + dir * 7f * unit, cy + 0.2f * unit), Offset(cx + dir * 17.5f * unit, cy + 2.5f * unit), 1.3f * unit, StrokeCap.Round)
    }

    // Specular rim arc on top of sphere head
    drawArc(
        color = Color.White.copy(alpha = 0.40f),
        startAngle = 212f,
        sweepAngle = 52f,
        useCenter = false,
        topLeft = Offset(cx - 18f * unit, cy - 30f * unit),
        size = Size(36f * unit, 22f * unit),
        style = Stroke(width = 2.6f * unit, cap = StrokeCap.Round)
    )

    val glanceX = if (mood == MascotMood.CHECK_WATCH) -2.4f * unit else 0f
    val glanceY = if (mood == MascotMood.CHECK_WATCH) 1.8f * unit else 0f
    translate(left = glanceX, top = glanceY) {
        drawMascotFace(cx, cy - 3.5f * unit, unit, palette, mood, isBlinking, fastPhase, eyeOffsetCustom = 6.2f * unit)
    }

    if (!drawArmsBehind) {
        drawArticulatedMoodArms(cx, cy, unit, shellMain, Color(0xFFF8FAFC), mood, fastPhase, phase)
    }
    if (mood == MascotMood.RESULT_TROPHY) {
        drawTrophy3D(cx + 24f * unit, cy + 5f * unit + sin(fastPhase) * 2.5f * unit, unit)
    }
}

private fun DrawScope.drawDrumBuddy3D(
    cx: Float,
    cy: Float,
    unit: Float,
    palette: MascotPalette,
    mood: MascotMood,
    isBlinking: Boolean,
    phase: Float,
    fastPhase: Float
) {
    // Grounded playful stick legs
    val footTapY = if (mood == MascotMood.CHECK_WATCH) -abs(sin(fastPhase * 1.6f)) * 2.8f * unit else 0f
    drawLine(Color(0xFF4E342E), Offset(cx - 9f * unit, cy + 23f * unit), Offset(cx - 10f * unit, cy + 33f * unit), 4.6f * unit, StrokeCap.Round)
    drawLine(Color(0xFF4E342E), Offset(cx + 9f * unit, cy + 23f * unit), Offset(cx + 10f * unit, cy + 33f * unit + footTapY), 4.6f * unit, StrokeCap.Round)
    draw3DShoe(cx - 15f * unit, cy + 30.8f * unit, 10.5f * unit, 6.2f * unit, palette.secondary, palette.hairAccent, unit)
    draw3DShoe(cx + 4.5f * unit, cy + 30.8f * unit + footTapY, 10.5f * unit, 6.2f * unit, palette.secondary, palette.hairAccent, unit)

    val drawArmsBehind = mood != MascotMood.THINKING && mood != MascotMood.CHECK_WATCH
    if (drawArmsBehind) {
        drawArticulatedMoodArms(cx, cy, unit, Color(0xFF795548), Color(0xFFFFD180), mood, fastPhase, phase)
    }

    // 3D Carved Mahogany Wooden Cylinder Drum Body (viral Tung-Tung rhythm buddy look!)
    val woodLight = Color(0xFFE09F63)
    val woodMid = Color(0xFF8D4925)
    val woodDark = Color(0xFF421E0C)
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(woodDark, woodLight, woodMid, woodDark),
            startX = cx - 22f * unit,
            endX = cx + 22f * unit
        ),
        topLeft = Offset(cx - 21f * unit, cy - 22f * unit),
        size = Size(42f * unit, 48f * unit),
        cornerRadius = CornerRadius(12f * unit, 12f * unit)
    )
    // Bright vertical wood-grain specular highlight streak
    drawRoundRect(
        color = Color.White.copy(alpha = 0.22f),
        topLeft = Offset(cx - 11.5f * unit, cy - 14f * unit),
        size = Size(5.5f * unit, 34f * unit),
        cornerRadius = CornerRadius(3f * unit, 3f * unit)
    )
    // Cream top drum-head ellipse with gleaming golden rim
    drawOval(
        brush = Brush.radialGradient(listOf(Color(0xFFFFF8E1), Color(0xFFEAD0A0)), Offset(cx - 6f * unit, cy - 22f * unit), 24f * unit),
        topLeft = Offset(cx - 20f * unit, cy - 26f * unit),
        size = Size(40f * unit, 11f * unit)
    )
    drawOval(
        color = Color(0xFFFFCA28),
        topLeft = Offset(cx - 20.5f * unit, cy - 26.5f * unit),
        size = Size(41f * unit, 11.5f * unit),
        style = Stroke(width = 2.8f * unit)
    )
    // Sharp braided gold lacing band around lower drum
    val lace = Path().apply {
        moveTo(cx - 19f * unit, cy + 16f * unit)
        lineTo(cx - 10f * unit, cy + 24f * unit)
        lineTo(cx, cy + 16f * unit)
        lineTo(cx + 10f * unit, cy + 24f * unit)
        lineTo(cx + 19f * unit, cy + 16f * unit)
    }
    drawPath(lace, Color(0xFFFFD54F), style = Stroke(width = 2.4f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Cute rosy cheeks & giant glossy 3D cartoon eyes on the polished drum body
    drawOval(palette.cheekTint.copy(alpha = 0.45f), Offset(cx - 17.5f * unit, cy + 4.5f * unit), Size(7.4f * unit, 4.2f * unit))
    drawOval(palette.cheekTint.copy(alpha = 0.45f), Offset(cx + 10.1f * unit, cy + 4.5f * unit), Size(7.4f * unit, 4.2f * unit))

    val glanceX = if (mood == MascotMood.CHECK_WATCH) -2.4f * unit else 0f
    val glanceY = if (mood == MascotMood.CHECK_WATCH) 1.8f * unit else 0f
    translate(left = glanceX, top = glanceY) {
        drawMascotFace(cx, cy + 3f * unit, unit * 1.12f, palette, mood, isBlinking, fastPhase, eyeOffsetCustom = 8.4f * unit)
    }

    if (!drawArmsBehind) {
        drawArticulatedMoodArms(cx, cy, unit, Color(0xFF795548), Color(0xFFFFD180), mood, fastPhase, phase)
    }
    if (mood == MascotMood.RESULT_TROPHY) {
        drawTrophy3D(cx + 24f * unit, cy + 5f * unit + sin(fastPhase) * 2.5f * unit, unit)
    }
}

private fun DrawScope.draw3DShoe(
    left: Float,
    top: Float,
    w: Float,
    h: Float,
    bodyColor: Color,
    accent: Color,
    unit: Float
) {
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(lighten(bodyColor, 0.18f), bodyColor, darken(bodyColor, 0.7f))),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(3.4f * unit, 3.4f * unit)
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(left + 1.1f * unit, top + h - 2.3f * unit),
        size = Size(w - 2.2f * unit, 1.7f * unit),
        cornerRadius = CornerRadius(1f * unit, 1f * unit)
    )
}

private fun DrawScope.drawGirlHairAndBow(cx: Float, cy: Float, unit: Float, palette: MascotPalette) {
    val hairDark = Color(0xFF281F3D)
    val hairMid = Color(0xFF423266)
    val bangPath = Path().apply {
        moveTo(cx - 23f * unit, cy - 12f * unit)
        quadraticTo(cx - 22f * unit, cy - 33f * unit, cx, cy - 32.5f * unit)
        quadraticTo(cx + 22f * unit, cy - 33f * unit, cx + 23f * unit, cy - 12f * unit)
        quadraticTo(cx + 14f * unit, cy - 20f * unit, cx + 7f * unit, cy - 14.5f * unit)
        quadraticTo(cx, cy - 21.5f * unit, cx - 7f * unit, cy - 14.5f * unit)
        quadraticTo(cx - 14f * unit, cy - 20f * unit, cx - 23f * unit, cy - 12f * unit)
        close()
    }
    drawPath(bangPath, Brush.radialGradient(listOf(hairMid, hairDark), Offset(cx - 6f * unit, cy - 26f * unit), 26f * unit))
    drawArc(
        color = Color.White.copy(alpha = 0.28f),
        startAngle = 205f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(cx - 14f * unit, cy - 27f * unit),
        size = Size(28f * unit, 12f * unit),
        style = Stroke(width = 2.4f * unit, cap = StrokeCap.Round)
    )
    val bowCx = cx + 12.5f * unit
    val bowCy = cy - 24.5f * unit
    rotate(degrees = 18f, pivot = Offset(bowCx, bowCy)) {
        drawOval(
            brush = Brush.radialGradient(listOf(lighten(palette.primary, 0.28f), palette.secondary)),
            topLeft = Offset(bowCx - 9f * unit, bowCy - 4.4f * unit),
            size = Size(8.5f * unit, 8.6f * unit)
        )
        drawOval(
            brush = Brush.radialGradient(listOf(lighten(palette.primary, 0.28f), palette.secondary)),
            topLeft = Offset(bowCx + 0.5f * unit, bowCy - 4.4f * unit),
            size = Size(8.5f * unit, 8.6f * unit)
        )
        drawCircle(palette.hairAccent, 3.0f * unit, Offset(bowCx, bowCy))
    }
}

private fun DrawScope.drawBoyHairAndHeadphones(cx: Float, cy: Float, unit: Float, palette: MascotPalette) {
    val hairDark = Color(0xFF1F2438)
    val hairMid = Color(0xFF394264)
    val boyHair = Path().apply {
        moveTo(cx - 22.5f * unit, cy - 11f * unit)
        quadraticTo(cx - 24f * unit, cy - 32f * unit, cx - 4f * unit, cy - 34f * unit)
        lineTo(cx + 3f * unit, cy - 37f * unit)
        lineTo(cx + 8f * unit, cy - 32.5f * unit)
        quadraticTo(cx + 24f * unit, cy - 30f * unit, cx + 22.5f * unit, cy - 11f * unit)
        quadraticTo(cx + 15f * unit, cy - 20f * unit, cx + 8f * unit, cy - 15.5f * unit)
        lineTo(cx + 1f * unit, cy - 22f * unit)
        lineTo(cx - 5f * unit, cy - 15f * unit)
        quadraticTo(cx - 14f * unit, cy - 20f * unit, cx - 22.5f * unit, cy - 11f * unit)
        close()
    }
    drawPath(boyHair, Brush.radialGradient(listOf(hairMid, hairDark), Offset(cx - 6f * unit, cy - 26f * unit), 26f * unit))
    drawArc(
        color = Color.White.copy(alpha = 0.28f),
        startAngle = 210f,
        sweepAngle = 60f,
        useCenter = false,
        topLeft = Offset(cx - 13f * unit, cy - 29f * unit),
        size = Size(26f * unit, 11f * unit),
        style = Stroke(width = 2.4f * unit, cap = StrokeCap.Round)
    )
    drawArc(
        color = palette.primary,
        startAngle = 185f,
        sweepAngle = 170f,
        useCenter = false,
        topLeft = Offset(cx - 25f * unit, cy - 34f * unit),
        size = Size(50f * unit, 44f * unit),
        style = Stroke(width = 3.8f * unit, cap = StrokeCap.Round)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(lighten(palette.primary, 0.2f), palette.secondary)),
        topLeft = Offset(cx - 26.8f * unit, cy - 13.5f * unit),
        size = Size(6.5f * unit, 12f * unit),
        cornerRadius = CornerRadius(3f * unit, 3f * unit)
    )
    drawRoundRect(palette.hairAccent, Offset(cx - 25.2f * unit, cy - 11f * unit), Size(3f * unit, 7f * unit), CornerRadius(2f * unit, 2f * unit))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(lighten(palette.primary, 0.2f), palette.secondary)),
        topLeft = Offset(cx + 20.3f * unit, cy - 13.5f * unit),
        size = Size(6.5f * unit, 12f * unit),
        cornerRadius = CornerRadius(3f * unit, 3f * unit)
    )
    drawRoundRect(palette.hairAccent, Offset(cx + 22.2f * unit, cy - 11f * unit), Size(3f * unit, 7f * unit), CornerRadius(2f * unit, 2f * unit))
}

private fun DrawScope.drawNinjaHoodAndHeadband(cx: Float, cy: Float, unit: Float, palette: MascotPalette) {
    // Sleek stealth mask wrapping lower face & hood over hair
    val hood = Path().apply {
        moveTo(cx - 22.5f * unit, cy - 12f * unit)
        quadraticTo(cx - 23f * unit, cy - 32f * unit, cx, cy - 33f * unit)
        quadraticTo(cx + 23f * unit, cy - 32f * unit, cx + 22.5f * unit, cy - 12f * unit)
        close()
    }
    drawPath(hood, Brush.radialGradient(listOf(Color(0xFF334155), Color(0xFF0F172A)), Offset(cx - 6f * unit, cy - 26f * unit), 26f * unit))
    // Lower stealth mask
    val mask = Path().apply {
        moveTo(cx - 21f * unit, cy - 4f * unit)
        quadraticTo(cx, cy - 6.5f * unit, cx + 21f * unit, cy - 4f * unit)
        quadraticTo(cx + 19f * unit, cy + 10.5f * unit, cx, cy + 10.5f * unit)
        quadraticTo(cx - 19f * unit, cy + 10.5f * unit, cx - 21f * unit, cy - 4f * unit)
        close()
    }
    drawPath(mask, Brush.verticalGradient(listOf(Color(0xFF26334F), Color(0xFF0D1422))))
    // Headband with metallic shinobi crest
    drawRoundRect(
        color = palette.primary,
        topLeft = Offset(cx - 22.5f * unit, cy - 21.5f * unit),
        size = Size(45f * unit, 6.4f * unit),
        cornerRadius = CornerRadius(2.4f * unit, 2.4f * unit)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))),
        topLeft = Offset(cx - 9f * unit, cy - 22f * unit),
        size = Size(18f * unit, 7.2f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit)
    )
    drawMiniStar(Offset(cx, cy - 18.4f * unit), 2.5f * unit, palette.secondary)
}

private fun DrawScope.drawJesterTurban(cx: Float, cy: Float, unit: Float, palette: MascotPalette) {
    // Classic Gopal Bhar-inspired Bengali wit: glossy bald dome with curly dark side hair tufts & tiny red tilak!
    val hairDark = Color(0xFF1A151A)
    val hairMid = Color(0xFF362C36)
    // Side hair tufts framing the glossy bald head
    drawOval(
        brush = Brush.radialGradient(listOf(hairMid, hairDark), Offset(cx - 21f * unit, cy - 11f * unit), 10f * unit),
        topLeft = Offset(cx - 25.5f * unit, cy - 16.5f * unit),
        size = Size(8.5f * unit, 13f * unit)
    )
    drawOval(
        brush = Brush.radialGradient(listOf(hairMid, hairDark), Offset(cx + 18f * unit, cy - 11f * unit), 10f * unit),
        topLeft = Offset(cx + 17f * unit, cy - 16.5f * unit),
        size = Size(8.5f * unit, 13f * unit)
    )
    // Glossy specular shine patch on top of smooth bald head
    drawOval(
        color = Color.White.copy(alpha = 0.44f),
        topLeft = Offset(cx - 9.5f * unit, cy - 25.5f * unit),
        size = Size(13f * unit, 6.2f * unit)
    )
    // Iconic witty top-back hair curl tuft (tikki)
    val tuft = Path().apply {
        moveTo(cx - 2.5f * unit, cy - 28f * unit)
        quadraticTo(cx, cy - 35.5f * unit, cx + 6.5f * unit, cy - 33.5f * unit)
        quadraticTo(cx + 3f * unit, cy - 31f * unit, cx + 2.5f * unit, cy - 28f * unit)
        close()
    }
    drawPath(tuft, hairDark)
    // Crimson Bengali tilak dot on forehead
    drawCircle(Color(0xFFD32F2F), 2.3f * unit, Offset(cx, cy - 17.5f * unit))
}

private fun DrawScope.drawSkyHeroHair(cx: Float, cy: Float, unit: Float) {
    // Classic desi village kid hero (Chhota Bheem-style inspired): glossy spiky dark hair + curved golden forehead band
    val hairDark = Color(0xFF1A1412)
    val hairMid = Color(0xFF3E2E28)
    val path = Path().apply {
        moveTo(cx - 22f * unit, cy - 11f * unit)
        quadraticTo(cx - 24f * unit, cy - 28f * unit, cx - 14f * unit, cy - 34f * unit)
        lineTo(cx - 8f * unit, cy - 31f * unit)
        lineTo(cx - 2f * unit, cy - 38f * unit)
        lineTo(cx + 4f * unit, cy - 31.5f * unit)
        lineTo(cx + 11f * unit, cy - 36f * unit)
        lineTo(cx + 15f * unit, cy - 30f * unit)
        quadraticTo(cx + 24f * unit, cy - 27f * unit, cx + 22f * unit, cy - 11f * unit)
        quadraticTo(cx + 14f * unit, cy - 20f * unit, cx + 6f * unit, cy - 17f * unit)
        quadraticTo(cx, cy - 22f * unit, cx - 6f * unit, cy - 17f * unit)
        quadraticTo(cx - 14f * unit, cy - 20f * unit, cx - 22f * unit, cy - 11f * unit)
        close()
    }
    drawPath(path, Brush.radialGradient(listOf(hairMid, hairDark), Offset(cx - 6f * unit, cy - 28f * unit), 26f * unit))
    // Subtle glossy rim stroke on hair
    drawArc(
        color = Color(0xFFFFE082).copy(alpha = 0.25f),
        startAngle = 210f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(cx - 14f * unit, cy - 32f * unit),
        size = Size(26f * unit, 10f * unit),
        style = Stroke(width = 2.0f * unit, cap = StrokeCap.Round)
    )
    // Iconic golden hero forehead tilak arc
    drawArc(
        color = Color(0xFFFFCA28),
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - 20f * unit, cy - 23f * unit),
        size = Size(40f * unit, 10f * unit),
        style = Stroke(width = 2.6f * unit, cap = StrokeCap.Round)
    )
    drawCircle(Color(0xFFFF6F00), 2.1f * unit, Offset(cx, cy - 17.5f * unit))
}

private fun DrawScope.drawChefHat3D(cx: Float, cy: Float, unit: Float, palette: MascotPalette) {
    // Classic side-parted glossy black hair (jolly desi foodie buddy — Motu-Patlu-style inspired!)
    val hairDark = Color(0xFF141114)
    val hairMid = Color(0xFF342E38)
    val hair = Path().apply {
        moveTo(cx - 23f * unit, cy - 11f * unit)
        quadraticTo(cx - 25f * unit, cy - 33f * unit, cx - 2f * unit, cy - 34f * unit)
        quadraticTo(cx + 25f * unit, cy - 33f * unit, cx + 23f * unit, cy - 11f * unit)
        quadraticTo(cx + 15f * unit, cy - 22f * unit, cx + 2f * unit, cy - 19f * unit)
        quadraticTo(cx - 6f * unit, cy - 24f * unit, cx - 14f * unit, cy - 17f * unit)
        quadraticTo(cx - 19f * unit, cy - 19f * unit, cx - 23f * unit, cy - 11f * unit)
        close()
    }
    drawPath(hair, Brush.radialGradient(listOf(hairMid, hairDark), Offset(cx - 6f * unit, cy - 28f * unit), 26f * unit))
    // Side-part highlight arc
    drawArc(
        color = Color.White.copy(alpha = 0.28f),
        startAngle = 212f,
        sweepAngle = 52f,
        useCenter = false,
        topLeft = Offset(cx - 15f * unit, cy - 29f * unit),
        size = Size(30f * unit, 11f * unit),
        style = Stroke(width = 2.2f * unit, cap = StrokeCap.Round)
    )
    // Cute sideburn curls
    drawRoundRect(hairDark, Offset(cx - 23.5f * unit, cy - 12f * unit), Size(3.6f * unit, 6.4f * unit), CornerRadius(1.5f * unit, 1.5f * unit))
    drawRoundRect(hairDark, Offset(cx + 19.9f * unit, cy - 12f * unit), Size(3.6f * unit, 6.4f * unit), CornerRadius(1.5f * unit, 1.5f * unit))
}

private fun DrawScope.drawArticulatedMoodArms(
    cx: Float,
    cy: Float,
    unit: Float,
    sleeveColor: Color,
    skinColor: Color,
    mood: MascotMood,
    fastPhase: Float,
    phase: Float
) {
    val shoulderL = Offset(cx - 15.5f * unit, cy + 14.5f * unit)
    val shoulderR = Offset(cx + 15.5f * unit, cy + 14.5f * unit)

    when (mood) {
        MascotMood.THINKING -> {
            // Left arm relaxed at waist; RIGHT arm bends up with hand resting thoughtfully right on chin/mouth!
            val handL = Offset(cx - 21f * unit, cy + 25f * unit)
            val elbowR = Offset(cx + 21f * unit, cy + 18f * unit)
            val chinTap = sin(phase * 1.4f) * 1.1f * unit
            val handR = Offset(cx + 5.5f * unit, cy + 1.8f * unit + chinTap)

            drawLine(sleeveColor, shoulderL, handL, 7.2f * unit, StrokeCap.Round)
            drawCircle(skinColor, 3.8f * unit, handL)

            val armPath = Path().apply {
                moveTo(shoulderR.x, shoulderR.y)
                lineTo(elbowR.x, elbowR.y)
                lineTo(handR.x, handR.y)
            }
            drawPath(armPath, sleeveColor, style = Stroke(width = 7.4f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Hand + tiny curled thinking fingers resting on chin
            drawCircle(skinColor, 4.1f * unit, handR)
            drawLine(
                color = darken(skinColor, 0.85f),
                start = Offset(handR.x - 1.5f * unit, handR.y - 1.2f * unit),
                end = Offset(handR.x - 1.5f * unit, handR.y - 4.2f * unit),
                strokeWidth = 2.0f * unit,
                cap = StrokeCap.Round
            )
        }
        MascotMood.CHECK_WATCH -> {
            // Right arm relaxed on hip; LEFT arm bends inward & raises wrist showing a glowing smartwatch!
            val handR = Offset(cx + 22f * unit, cy + 22f * unit)
            val elbowL = Offset(cx - 23f * unit, cy + 17f * unit)
            val pulseWrist = sin(fastPhase * 1.2f) * 1.1f * unit
            val handL = Offset(cx - 7.5f * unit, cy + 8.5f * unit + pulseWrist)

            drawLine(sleeveColor, shoulderR, handR, 7.2f * unit, StrokeCap.Round)
            drawCircle(skinColor, 3.8f * unit, handR)

            val armPath = Path().apply {
                moveTo(shoulderL.x, shoulderL.y)
                lineTo(elbowL.x, elbowL.y)
                lineTo(handL.x, handL.y)
            }
            drawPath(armPath, sleeveColor, style = Stroke(width = 7.4f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(skinColor, 4.0f * unit, handL)

            // Glowing Mini Smartwatch strapped around wrist!
            val watchPos = Offset(cx - 12.2f * unit, cy + 11.4f * unit + pulseWrist * 0.6f)
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(watchPos.x - 4.4f * unit, watchPos.y - 4.4f * unit),
                size = Size(8.8f * unit, 8.8f * unit),
                cornerRadius = CornerRadius(2.4f * unit, 2.4f * unit)
            )
            drawCircle(Color(0xFF26C6DA).copy(alpha = 0.25f + 0.2f * abs(sin(fastPhase))), 5.2f * unit, watchPos)
            drawCircle(Color(0xFF0F172A), 3.3f * unit, watchPos)
            drawCircle(Color(0xFFFFCA28), 3.3f * unit, watchPos, style = Stroke(width = 1.0f * unit))
            // Animated ticking hands
            val secAngle = fastPhase * 2f
            drawLine(
                color = Color.White,
                start = watchPos,
                end = Offset(watchPos.x + cos(secAngle) * 2.3f * unit, watchPos.y + sin(secAngle) * 2.3f * unit),
                strokeWidth = 1.0f * unit,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFF8A65),
                start = watchPos,
                end = Offset(watchPos.x + 1.5f * unit, watchPos.y - 1.2f * unit),
                strokeWidth = 1.1f * unit,
                cap = StrokeCap.Round
            )
        }
        MascotMood.PULL_EXPAND -> {
            // Both arms straining rightward to grip the outer left edge of the review card!
            val tug = sin(fastPhase * 1.3f) * 2.2f * unit
            val handL = Offset(cx + 30f * unit - tug, cy + 11f * unit)
            val handR = Offset(cx + 31f * unit - tug, cy + 21f * unit)
            drawLine(sleeveColor, shoulderL, handL, 7.2f * unit, StrokeCap.Round)
            drawLine(sleeveColor, shoulderR, handR, 7.2f * unit, StrokeCap.Round)
            drawCircle(skinColor, 4.0f * unit, handL)
            drawCircle(skinColor, 4.0f * unit, handR)
        }
        else -> {
            val (handL, handR) = when (mood) {
                MascotMood.HAPPY_JUMP -> {
                    val lift = abs(sin(fastPhase)) * 5f * unit
                    Offset(cx - 27f * unit, cy - 1f * unit - lift) to Offset(cx + 27f * unit, cy - 1f * unit - lift)
                }
                MascotMood.RESULT_TROPHY ->
                    Offset(cx - 26f * unit, cy + 1f * unit) to Offset(cx + 24f * unit, cy + 7f * unit)
                MascotMood.RESULT_CLAP -> {
                    val gap = 2.5f * unit + abs(sin(fastPhase * 1.4f)) * 7f * unit
                    Offset(cx - gap, cy + 18f * unit) to Offset(cx + gap, cy + 18f * unit)
                }
                MascotMood.RESULT_CHEER -> {
                    val pump = sin(fastPhase * 1.2f) * 5f * unit
                    Offset(cx - 26f * unit, cy + 2f * unit + pump) to Offset(cx + 26f * unit, cy + 2f * unit - pump)
                }
                MascotMood.COMFORT, MascotMood.RESULT_HUG -> {
                    val wave = sin(phase * 1.6f) * 4f * unit
                    Offset(cx - 24f * unit, cy + 10f * unit + wave) to Offset(cx + 24f * unit, cy + 11f * unit - wave * 0.4f)
                }
                MascotMood.SAD_POUT ->
                    Offset(cx - 21f * unit, cy + 27f * unit) to Offset(cx + 21f * unit, cy + 27f * unit)
                MascotMood.HERO_ENTRY ->
                    Offset(cx - 26f * unit, cy + 14f * unit) to Offset(cx + 26f * unit, cy + 2f * unit)
                else -> {
                    val sway = sin(phase) * 2f * unit
                    Offset(cx - 22.5f * unit, cy + 24f * unit + sway) to Offset(cx + 22.5f * unit, cy + 24f * unit - sway)
                }
            }
            drawLine(sleeveColor, shoulderL, handL, 7.2f * unit, StrokeCap.Round)
            drawLine(sleeveColor, shoulderR, handR, 7.2f * unit, StrokeCap.Round)
            drawCircle(skinColor, 3.8f * unit, handL)
            drawCircle(skinColor, 3.8f * unit, handR)
        }
    }
}

private fun DrawScope.drawMascotFace(
    cx: Float,
    cy: Float,
    unit: Float,
    palette: MascotPalette,
    mood: MascotMood,
    isBlinking: Boolean,
    fastPhase: Float,
    isMaskFace: Boolean = false,
    eyeOffsetCustom: Float? = null
) {
    val eyeY = cy - 8.5f * unit
    val eyeOffsetX = eyeOffsetCustom ?: 9.2f * unit
    val darkInk = Color(0xFF1F2233)

    when {
        mood == MascotMood.HAPPY_JUMP || mood == MascotMood.RESULT_TROPHY || mood == MascotMood.RESULT_CLAP -> {
            listOf(cx - eyeOffsetX, cx + eyeOffsetX).forEach { ex ->
                drawArc(
                    color = if (isMaskFace) Color.White else darkInk,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(ex - 4.4f * unit, eyeY - 2.6f * unit),
                    size = Size(8.8f * unit, 6.2f * unit),
                    style = Stroke(width = 2.6f * unit, cap = StrokeCap.Round)
                )
            }
        }
        isBlinking -> {
            listOf(cx - eyeOffsetX, cx + eyeOffsetX).forEach { ex ->
                drawLine(darkInk, Offset(ex - 4.2f * unit, eyeY + 0.5f * unit), Offset(ex + 4.2f * unit, eyeY + 0.5f * unit), 2.3f * unit, StrokeCap.Round)
            }
        }
        else -> {
            listOf(cx - eyeOffsetX, cx + eyeOffsetX).forEach { ex ->
                if (isMaskFace) {
                    // Sharp glowing ninja eyes
                    drawOval(Color.White, Offset(ex - 4.5f * unit, eyeY - 3.6f * unit), Size(9f * unit, 7.2f * unit))
                    drawCircle(palette.glow, 2.3f * unit, Offset(ex, eyeY))
                    drawCircle(darkInk, 1.3f * unit, Offset(ex, eyeY))
                } else {
                    drawOval(darkInk, Offset(ex - 4.2f * unit, eyeY - 4.8f * unit), Size(8.4f * unit, 9.6f * unit))
                    drawArc(
                        color = palette.primary,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(ex - 3f * unit, eyeY - 2.2f * unit),
                        size = Size(6f * unit, 5.8f * unit),
                        style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round)
                    )
                    drawCircle(Color.White, 1.85f * unit, Offset(ex - 1.5f * unit, eyeY - 2.1f * unit))
                    drawCircle(Color.White.copy(alpha = 0.85f), 0.95f * unit, Offset(ex + 1.6f * unit, eyeY + 1.8f * unit))
                }
            }
        }
    }

    if (isMaskFace) return

    val browColor = Color(0xFF281F3D)
    when (mood) {
        MascotMood.SAD_POUT -> {
            drawLine(browColor, Offset(cx - 13f * unit, eyeY - 7f * unit), Offset(cx - 6f * unit, eyeY - 9.2f * unit), 1.8f * unit, StrokeCap.Round)
            drawLine(browColor, Offset(cx + 13f * unit, eyeY - 7f * unit), Offset(cx + 6f * unit, eyeY - 9.2f * unit), 1.8f * unit, StrokeCap.Round)
        }
        MascotMood.PULL_EXPAND, MascotMood.CHECK_WATCH -> {
            drawLine(browColor, Offset(cx - 13f * unit, eyeY - 9.5f * unit), Offset(cx - 5.8f * unit, eyeY - 7.5f * unit), 2f * unit, StrokeCap.Round)
            drawLine(browColor, Offset(cx + 13f * unit, eyeY - 9.5f * unit), Offset(cx + 5.8f * unit, eyeY - 7.5f * unit), 2f * unit, StrokeCap.Round)
        }
        MascotMood.LISTENING, MascotMood.HERO_ENTRY -> {
            drawLine(browColor, Offset(cx - 12.5f * unit, eyeY - 9.2f * unit), Offset(cx - 6f * unit, eyeY - 9.8f * unit), 1.7f * unit, StrokeCap.Round)
            drawLine(browColor, Offset(cx + 6f * unit, eyeY - 9.8f * unit), Offset(cx + 12.5f * unit, eyeY - 9.2f * unit), 1.7f * unit, StrokeCap.Round)
        }
        else -> Unit
    }

    val mouthY = cy - 0.2f * unit
    when (mood) {
        MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY, MascotMood.RESULT_CHEER -> {
            val smile = Path().apply {
                moveTo(cx - 5.2f * unit, mouthY - 0.5f * unit)
                quadraticTo(cx, mouthY + 6.5f * unit, cx + 5.2f * unit, mouthY - 0.5f * unit)
                close()
            }
            drawPath(smile, Color(0xFFD84E68))
            drawPath(smile, darkInk, style = Stroke(width = 1.4f * unit, join = StrokeJoin.Round))
        }
        MascotMood.SAD_POUT -> {
            drawArc(
                color = darkInk,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - 4.2f * unit, mouthY + 1.2f * unit),
                size = Size(8.4f * unit, 5.2f * unit),
                style = Stroke(width = 2f * unit, cap = StrokeCap.Round)
            )
            drawCircle(Color(0xFF64B5F6), 1.9f * unit, Offset(cx + 14f * unit, eyeY + 4f * unit))
        }
        MascotMood.SPEAKING -> {
            val openH = (2.6f + abs(sin(fastPhase * 1.5f)) * 4.0f) * unit
            drawOval(Color(0xFFD84E68), Offset(cx - 3.6f * unit, mouthY - openH / 2f + 1.4f * unit), Size(7.2f * unit, openH))
        }
        MascotMood.LISTENING -> {
            drawCircle(darkInk, 2.1f * unit, Offset(cx, mouthY + 2f * unit), style = Stroke(width = 1.8f * unit))
        }
        MascotMood.THINKING, MascotMood.CHECK_WATCH -> {
            drawLine(darkInk, Offset(cx - 3.2f * unit, mouthY + 1.8f * unit), Offset(cx + 3.4f * unit, mouthY + 1.0f * unit), 2f * unit, StrokeCap.Round)
        }
        MascotMood.PULL_EXPAND -> {
            drawOval(Color(0xFFD84E68), Offset(cx - 3.2f * unit, mouthY + 0.2f * unit), Size(6.4f * unit, 4f * unit))
        }
        else -> {
            drawArc(
                color = darkInk,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - 4.4f * unit, mouthY - 2f * unit),
                size = Size(8.8f * unit, 5.8f * unit),
                style = Stroke(width = 2f * unit, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawTrophy3D(tx: Float, ty: Float, unit: Float) {
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFCA28), Color(0xFFEF6C00))),
        topLeft = Offset(tx - 6.2f * unit, ty - 7.2f * unit),
        size = Size(12.4f * unit, 9.8f * unit),
        cornerRadius = CornerRadius(3.2f * unit, 3.2f * unit)
    )
    drawLine(Color(0xFFFFA000), Offset(tx, ty + 2.6f * unit), Offset(tx, ty + 7.5f * unit), 2.5f * unit, StrokeCap.Round)
    drawLine(Color(0xFFFFD54F), Offset(tx - 4.8f * unit, ty + 8f * unit), Offset(tx + 4.8f * unit, ty + 8f * unit), 2.7f * unit, StrokeCap.Round)
    drawMiniStar(Offset(tx, ty - 2f * unit), 2.8f * unit, Color.White)
}

private fun DrawScope.drawMoodEffects(
    cx: Float,
    cy: Float,
    unit: Float,
    palette: MascotPalette,
    mood: MascotMood,
    phase: Float,
    fastPhase: Float
) {
    when (mood) {
        MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY, MascotMood.HERO_ENTRY -> {
            val colors = listOf(Color(0xFFFFD54F), palette.primary, Color(0xFFFF85B3), Color(0xFF69F0AE))
            for (i in 0..5) {
                val angle = phase + i * (PI.toFloat() / 3f)
                val dist = (30f + sin(fastPhase + i) * 5f) * unit
                drawMiniStar(
                    Offset(cx + cos(angle) * dist, cy + sin(angle) * dist * 0.78f),
                    (3.4f + (i % 2) * 1.4f) * unit,
                    colors[i % colors.size]
                )
            }
        }
        MascotMood.THINKING -> {
            for (i in 0..2) {
                val r = (1.6f + i * 1.1f) * unit
                drawCircle(
                    Color.White.copy(alpha = 0.58f + i * 0.14f),
                    r,
                    Offset(cx + (18f + i * 5f) * unit, cy - (18f + i * 5.2f) * unit + sin(phase + i) * 1.4f * unit)
                )
            }
        }
        MascotMood.CHECK_WATCH -> {
            // Pulsing amber mini clock indicator floating above left side
            val clockPos = Offset(cx - 27f * unit, cy - 18f * unit + sin(fastPhase) * 1.5f * unit)
            drawCircle(Color(0xFFFFCA28).copy(alpha = 0.25f), 7.5f * unit, clockPos)
            drawCircle(Color(0xFF1E293B), 5.6f * unit, clockPos)
            drawCircle(Color(0xFFFFCA28), 5.6f * unit, clockPos, style = Stroke(width = 1.4f * unit))
            val a = fastPhase * 1.8f
            drawLine(Color.White, clockPos, Offset(clockPos.x + cos(a) * 3.4f * unit, clockPos.y + sin(a) * 3.4f * unit), 1.3f * unit, StrokeCap.Round)
            drawLine(Color(0xFFFF7043), clockPos, Offset(clockPos.x, clockPos.y - 2.6f * unit), 1.4f * unit, StrokeCap.Round)
        }
        MascotMood.SAD_POUT -> {
            val sx = cx - 25f * unit
            val sy = cy - 22f * unit + sin(phase * 1.3f) * 2f * unit
            drawCircle(Color(0xFF90CAF9).copy(alpha = 0.65f), 3.6f * unit, Offset(sx, sy))
            drawCircle(Color(0xFF90CAF9).copy(alpha = 0.55f), 2.8f * unit, Offset(sx + 3.8f * unit, sy + 1f * unit))
        }
        MascotMood.COMFORT, MascotMood.RESULT_HUG -> {
            val hy = cy - 25f * unit + sin(phase * 1.2f) * 3f * unit
            val hx = cx + 22f * unit
            drawCircle(palette.cheekTint.copy(alpha = 0.85f), 3.4f * unit, Offset(hx - 2.1f * unit, hy))
            drawCircle(palette.cheekTint.copy(alpha = 0.85f), 3.4f * unit, Offset(hx + 2.1f * unit, hy))
            val tri = Path().apply {
                moveTo(hx - 5.1f * unit, hy + 1.2f * unit)
                lineTo(hx + 5.1f * unit, hy + 1.2f * unit)
                lineTo(hx, hy + 7.2f * unit)
                close()
            }
            drawPath(tri, palette.cheekTint.copy(alpha = 0.85f))
        }
        MascotMood.RESULT_CLAP, MascotMood.RESULT_CHEER -> {
            drawMiniStar(Offset(cx - 28f * unit, cy - 16f * unit), 3.6f * unit, palette.glow)
            drawMiniStar(Offset(cx + 28f * unit, cy - 16f * unit), 3.6f * unit, Color(0xFFFFD54F))
        }
        else -> Unit
    }
}

private fun DrawScope.drawMiniStar(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + radius * 0.22f, center.y - radius * 0.22f, center.x + radius, center.y)
        quadraticTo(center.x + radius * 0.22f, center.y + radius * 0.22f, center.x, center.y + radius)
        quadraticTo(center.x - radius * 0.22f, center.y + radius * 0.22f, center.x - radius, center.y)
        quadraticTo(center.x - radius * 0.22f, center.y - radius * 0.22f, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

/**
 * Fullscreen non-blocking Result Score FX Overlay:
 *  - High score (>= 50%): rising glossy 3D balloons + fluttering multi-color confetti.
 *  - Low score (< 50%): frost vignette + crystalline ice-crack shatter lines + brief cool lightning flash.
 */
@Composable
fun McqResultScoreFxOverlay(
    isHighScore: Boolean,
    triggerId: Long,
    modifier: Modifier = Modifier
) {
    var progressTarget by remember(triggerId) { mutableFloatStateOf(0f) }
    LaunchedEffect(triggerId) {
        if (triggerId > 0L) {
            progressTarget = 0f
            delay(40L)
            progressTarget = 1f
        }
    }
    val durationMs = if (isHighScore) 4200 else 2900
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        label = "result_score_fx"
    )

    if (triggerId <= 0L || progress >= 0.995f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val fadeOut = ((1f - progress) / 0.26f).coerceIn(0f, 1f)

        if (isHighScore) {
            // Glossy 3D Balloons rising from bottom
            val balloonColors = listOf(
                Color(0xFFFF5E7E), Color(0xFFFFD54F), Color(0xFF26C6DA),
                Color(0xFF69F0AE), Color(0xFF9C7CFA), Color(0xFFFF8A65)
            )
            for (i in 0..8) {
                val baseX = ((i + 0.55f) / 9f) * w
                val speed = 1.1f + (i % 3) * 0.24f
                val swayX = sin(progress * 6f + i * 1.4f) * 18f
                val y = h + 60f - (progress * speed * (h + 220f))
                val r = 20f + (i % 3) * 5.5f
                val col = balloonColors[i % balloonColors.size].copy(alpha = 0.88f * fadeOut)
                // String
                drawLine(
                    color = Color.White.copy(alpha = 0.55f * fadeOut),
                    start = Offset(baseX + swayX, y + r * 1.15f),
                    end = Offset(baseX + swayX * 0.4f, y + r * 2.9f),
                    strokeWidth = 2f
                )
                // Balloon 3D body
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(lighten(col, 0.45f), col, darken(col, 0.72f)),
                        center = Offset(baseX + swayX - r * 0.32f, y - r * 0.3f),
                        radius = r * 1.5f
                    ),
                    topLeft = Offset(baseX + swayX - r * 0.88f, y - r * 1.12f),
                    size = Size(r * 1.76f, r * 2.24f)
                )
                // Highlight glint
                drawOval(
                    color = Color.White.copy(alpha = 0.42f * fadeOut),
                    topLeft = Offset(baseX + swayX - r * 0.48f, y - r * 0.65f),
                    size = Size(r * 0.34f, r * 0.62f)
                )
            }

            // Fluttering multi-color confetti pieces
            for (j in 0..42) {
                val seed = j * 137.5f
                val startX = ((seed % 100f) / 100f) * w
                val fallY = -30f + (progress * (0.9f + (j % 5) * 0.2f)) * (h + 100f)
                val driftX = sin(progress * 8f + j) * 26f
                val cw = 7f + (j % 3) * 3f
                val ch = 4f + (j % 2) * 3f
                val rot = progress * (360f + (j % 4) * 140f)
                val cCol = balloonColors[j % balloonColors.size].copy(alpha = 0.9f * fadeOut)
                rotate(degrees = rot, pivot = Offset(startX + driftX, fallY)) {
                    drawRoundRect(
                        color = cCol,
                        topLeft = Offset(startX + driftX - cw / 2f, fallY - ch / 2f),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
        } else {
            // Icy frost vignette creeping inward then melting smoothly
            val frostAlpha = (if (progress < 0.18f) progress / 0.18f else fadeOut) * 0.44f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFFB3E5FC).copy(alpha = frostAlpha)),
                    center = Offset(w / 2f, h / 2f),
                    radius = maxOf(w, h) * 0.62f
                )
            )
            // Crystalline ice-crack shatter lines spreading from corners
            val crackProgress = (progress / 0.36f).coerceIn(0f, 1f)
            val crackAlpha = fadeOut * 0.85f
            val iceWhite = Color(0xFFE1F5FE).copy(alpha = crackAlpha)
            val iceBlue = Color(0xFF4FC3F7).copy(alpha = crackAlpha * 0.72f)
            val crackOrigins = listOf(
                Offset(0f, 0f) to listOf(Offset(0.24f, 0.22f), Offset(0.14f, 0.36f), Offset(0.32f, 0.12f)),
                Offset(w, 0f) to listOf(Offset(0.76f, 0.24f), Offset(0.86f, 0.38f), Offset(0.68f, 0.14f)),
                Offset(0f, h) to listOf(Offset(0.20f, 0.72f), Offset(0.12f, 0.58f)),
                Offset(w, h) to listOf(Offset(0.80f, 0.74f), Offset(0.88f, 0.60f))
            )
            crackOrigins.forEach { (origin, targets) ->
                targets.forEachIndexed { idx, frac ->
                    val mid = Offset(
                        origin.x + (frac.x * w - origin.x) * 0.52f * crackProgress + if (idx % 2 == 0) 14f else -14f,
                        origin.y + (frac.y * h - origin.y) * 0.52f * crackProgress - 10f
                    )
                    val end = Offset(
                        origin.x + (frac.x * w - origin.x) * crackProgress,
                        origin.y + (frac.y * h - origin.y) * crackProgress
                    )
                    val path = Path().apply {
                        moveTo(origin.x, origin.y)
                        lineTo(mid.x, mid.y)
                        lineTo(end.x, end.y)
                    }
                    drawPath(path, iceBlue, style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, iceWhite, style = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            // Brief dramatic lightning flash & jagged sky bolt in first 30%
            val flashAlpha = when {
                progress in 0.04f..0.10f -> 0.36f
                progress in 0.14f..0.19f -> 0.22f
                else -> 0f
            }
            if (flashAlpha > 0f) {
                drawRect(Color(0xFFE0F7FA).copy(alpha = flashAlpha))
                val boltX = w * 0.52f
                val bolt = Path().apply {
                    moveTo(boltX, 0f)
                    lineTo(boltX - 28f, h * 0.22f)
                    lineTo(boltX + 16f, h * 0.25f)
                    lineTo(boltX - 22f, h * 0.54f)
                    lineTo(boltX + 12f, h * 0.56f)
                    lineTo(boltX - 18f, h * 0.80f)
                }
                drawPath(bolt, Color(0xFF81D4FA).copy(alpha = flashAlpha * 2.1f), style = Stroke(width = 8f, join = StrokeJoin.Round))
                drawPath(bolt, Color.White.copy(alpha = flashAlpha * 2.6f), style = Stroke(width = 2.8f, join = StrokeJoin.Round))
            }
        }
    }
}

/**
 * Hollywood-level Hero/Heroine entrance shown on Question 1 with spotlight sweep,
 * shockwave ring, spring overshoot zoom-in, and personalized greeting speech bubble.
 */
@Composable
fun HollywoodHeroGreetingOverlay(
    visible: Boolean,
    config: MascotConfig,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedShock by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
        label = "hero_shockwave"
    )

    val displayName = config.studentName.trim().ifBlank {
        stringResource(R.string.mcq_mascot_default_student)
    }
    val customLine = config.customGreeting.trim().ifBlank {
        stringResource(R.string.mcq_mascot_default_greeting)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + scaleIn(
            initialScale = 0.25f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        exit = fadeOut(tween(280)) + scaleOut(targetScale = 0.85f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070A12).copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.42f, size.height * 0.50f)
                val beamLeft = Path().apply {
                    moveTo(size.width * 0.15f, 0f)
                    lineTo(size.width * 0.34f, 0f)
                    lineTo(c.x + 80.dp.toPx(), size.height)
                    lineTo(c.x - 160.dp.toPx(), size.height)
                    close()
                }
                drawPath(
                    path = beamLeft,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            config.palette.glow.copy(alpha = 0.24f),
                            config.palette.primary.copy(alpha = 0.04f)
                        )
                    )
                )
                val beamRight = Path().apply {
                    moveTo(size.width * 0.65f, 0f)
                    lineTo(size.width * 0.85f, 0f)
                    lineTo(c.x + 160.dp.toPx(), size.height)
                    lineTo(c.x - 60.dp.toPx(), size.height)
                    close()
                }
                drawPath(
                    path = beamRight,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFD54F).copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
                val ringRadius = (60f + animatedShock * 260f).dp.toPx()
                val ringAlpha = (1f - animatedShock).coerceIn(0f, 1f) * 0.7f
                if (ringAlpha > 0.01f) {
                    drawCircle(
                        color = config.palette.glow.copy(alpha = ringAlpha),
                        radius = ringRadius,
                        center = c,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .graphicsLayer { shadowElevation = 18f }
            ) {
                McqMascotAvatar(
                    config = config,
                    mood = MascotMood.HERO_ENTRY,
                    size = 154.dp
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF141B29).copy(alpha = 0.96f),
                    border = BorderStroke(1.8.dp, config.palette.glow),
                    shadowElevation = 16.dp,
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mcq_mascot_hello_format, displayName),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = config.palette.hairAccent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = customLine,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Medium,
                                lineHeight = 22.sp
                            ),
                            color = Color.White.copy(alpha = 0.94f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
