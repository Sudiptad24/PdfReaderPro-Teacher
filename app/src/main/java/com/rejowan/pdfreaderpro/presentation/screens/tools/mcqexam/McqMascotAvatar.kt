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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R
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

    Canvas(
        modifier = modifier.size(size)
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val unit = minOf(w, h) / 100f

        val bobY = when (mood) {
            MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY -> -abs(sin(fastPhase)) * 9f * unit + moodOffset * 0.25f * unit
            MascotMood.RESULT_CLAP, MascotMood.RESULT_CHEER -> -abs(sin(fastPhase * 0.85f)) * 5.5f * unit
            MascotMood.LISTENING -> sin(phase * 1.4f) * 2.2f * unit
            MascotMood.SPEAKING -> sin(fastPhase) * 2f * unit
            MascotMood.SAD_POUT -> 3.5f * unit + sin(phase) * 1.2f * unit
            MascotMood.COMFORT, MascotMood.RESULT_HUG -> sin(phase) * 2.4f * unit
            MascotMood.PULL_EXPAND -> sin(fastPhase) * 1.5f * unit
            MascotMood.HERO_ENTRY -> sin(phase * 1.5f) * 2.5f * unit
            else -> sin(phase) * 2.5f * unit
        }

        val tiltDeg = when (mood) {
            MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY -> sin(fastPhase) * 8f
            MascotMood.LISTENING -> -5f + sin(phase) * 2.5f
            MascotMood.THINKING -> 4f + sin(phase * 0.7f) * 1.5f
            MascotMood.SAD_POUT -> -6f + sin(phase * 0.8f) * 2f
            MascotMood.COMFORT, MascotMood.RESULT_HUG -> sin(phase * 0.9f) * 4f
            MascotMood.PULL_EXPAND -> -14f + sin(fastPhase) * 3f
            MascotMood.RESULT_CHEER -> sin(fastPhase * 0.7f) * 6f
            else -> sin(phase * 0.7f) * 1.8f
        }

        // Ground shadow (stays anchored so jumping looks truly airborne!)
        val shadowScale = (1f - ((-bobY) / (30f * unit))).coerceIn(0.65f, 1.05f)
        drawOval(
            color = Color.Black.copy(alpha = 0.34f),
            topLeft = Offset(cx - 22f * unit * shadowScale, h - 10f * unit),
            size = Size(44f * unit * shadowScale, 6.5f * unit)
        )

        // Subtle aura glow behind character
        val auraAlpha = when (mood) {
            MascotMood.LISTENING -> 0.28f + 0.14f * sin(fastPhase)
            MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY, MascotMood.HERO_ENTRY -> 0.36f
            MascotMood.COMFORT, MascotMood.RESULT_HUG -> 0.25f
            MascotMood.SAD_POUT -> 0.12f
            else -> 0.18f
        }
        val auraColor = when (mood) {
            MascotMood.SAD_POUT -> Color(0xFF64B5F6)
            MascotMood.HAPPY_JUMP, MascotMood.RESULT_TROPHY -> Color(0xFFFFD54F)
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

        // Listening sound-wave rings + mini bars (pure Canvas, zero layout shift)
        if (mood == MascotMood.LISTENING) {
            val r1 = 36f * unit + ((phase / (2f * PI.toFloat())) * 10f * unit)
            val a1 = (1f - phase / (2f * PI.toFloat())).coerceIn(0f, 1f) * 0.55f
            drawCircle(
                color = palette.primary.copy(alpha = a1),
                radius = r1,
                center = Offset(cx, h * 0.44f),
                style = Stroke(width = 1.6f * unit)
            )
            // Compact mini equalizer bars at bottom-left & bottom-right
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

        // Character transform
        translate(left = 0f, top = bobY) {
            rotate(degrees = tiltDeg, pivot = Offset(cx, h * 0.65f)) {
                drawCuteCharacter(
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

        // Mood particles overlaid crisply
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

private fun DrawScope.drawCuteCharacter(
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
    val skinLight = Color(0xFFFFE4CF)
    val skinShadow = Color(0xFFF3C3A1)
    val hairDark = if (gender == MascotGender.GIRL) Color(0xFF281F3D) else Color(0xFF1F2438)
    val hairMid = if (gender == MascotGender.GIRL) Color(0xFF3E305C) else Color(0xFF323956)
    val outfitDark = palette.secondary
    val outfitMain = palette.primary
    val shoeColor = Color(0xFF26324A)

    // Back hair for Girl (flowing twin-bob / ponytail silhouette)
    if (gender == MascotGender.GIRL) {
        drawOval(
            color = hairDark,
            topLeft = Offset(cx - 26f * unit, cy - 28f * unit),
            size = Size(52f * unit, 44f * unit)
        )
        // Cute side ponytails with dynamic sway
        val sway = sin(phase * 1.2f) * 2.5f * unit
        drawOval(
            color = hairMid,
            topLeft = Offset(cx - 32f * unit + sway, cy - 12f * unit),
            size = Size(14f * unit, 23f * unit)
        )
        drawOval(
            color = hairMid,
            topLeft = Offset(cx + 18f * unit + sway, cy - 12f * unit),
            size = Size(14f * unit, 23f * unit)
        )
    }

    // Little sneakers/shoes
    drawRoundRect(
        color = shoeColor,
        topLeft = Offset(cx - 12.5f * unit, cy + 31f * unit),
        size = Size(10f * unit, 6.5f * unit),
        cornerRadius = CornerRadius(3.5f * unit, 3.5f * unit)
    )
    drawRoundRect(
        color = shoeColor,
        topLeft = Offset(cx + 2.5f * unit, cy + 31f * unit),
        size = Size(10f * unit, 6.5f * unit),
        cornerRadius = CornerRadius(3.5f * unit, 3.5f * unit)
    )
    // Shoe accent stripes
    drawRoundRect(
        color = palette.hairAccent,
        topLeft = Offset(cx - 11.5f * unit, cy + 35.2f * unit),
        size = Size(8f * unit, 1.8f * unit),
        cornerRadius = CornerRadius(1f * unit, 1f * unit)
    )
    drawRoundRect(
        color = palette.hairAccent,
        topLeft = Offset(cx + 3.5f * unit, cy + 35.2f * unit),
        size = Size(8f * unit, 1.8f * unit),
        cornerRadius = CornerRadius(1f * unit, 1f * unit)
    )

    // Stylish Hoodie / Sweater Body
    val bodyPath = Path().apply {
        moveTo(cx - 16f * unit, cy + 12f * unit)
        quadraticTo(cx, cy + 7f * unit, cx + 16f * unit, cy + 12f * unit)
        lineTo(cx + 19f * unit, cy + 32f * unit)
        quadraticTo(cx, cy + 35f * unit, cx - 19f * unit, cy + 32f * unit)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(outfitMain, outfitDark),
            startY = cy + 9f * unit,
            endY = cy + 34f * unit
        )
    )

    // Hoodie collar highlight & center drawstrings
    drawOval(
        color = outfitDark.copy(alpha = 0.6f),
        topLeft = Offset(cx - 11f * unit, cy + 8.5f * unit),
        size = Size(22f * unit, 6.5f * unit)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(cx - 4f * unit, cy + 13.5f * unit),
        end = Offset(cx - 4f * unit, cy + 20f * unit),
        strokeWidth = 1.6f * unit,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(cx + 4f * unit, cy + 13.5f * unit),
        end = Offset(cx + 4f * unit, cy + 20f * unit),
        strokeWidth = 1.6f * unit,
        cap = StrokeCap.Round
    )
    // Chest crest (star for Boy, sparkling heart/star badge for Girl)
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = 4.2f * unit,
        center = Offset(cx, cy + 24.5f * unit)
    )
    drawMiniStar(
        center = Offset(cx, cy + 24.5f * unit),
        radius = 3.1f * unit,
        color = palette.secondary
    )

    // Arms with expressive mood poses!
    drawMoodArms(cx, cy, unit, outfitMain, skinLight, mood, fastPhase, phase)

    // Neck
    drawRoundRect(
        color = skinShadow,
        topLeft = Offset(cx - 4.5f * unit, cy + 5.5f * unit),
        size = Size(9f * unit, 6.5f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit)
    )

    // Ears
    drawCircle(color = skinShadow, radius = 4.4f * unit, center = Offset(cx - 21.5f * unit, cy - 8f * unit))
    drawCircle(color = skinShadow, radius = 4.4f * unit, center = Offset(cx + 21.5f * unit, cy - 8f * unit))

    // Cute Rounded Head
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(skinLight, skinShadow.copy(alpha = 0.94f)),
            startY = cy - 29f * unit,
            endY = cy + 10f * unit
        ),
        topLeft = Offset(cx - 21.5f * unit, cy - 28f * unit),
        size = Size(43f * unit, 37.5f * unit)
    )

    // Rosy cheeks
    val cheekAlpha = if (mood == MascotMood.HAPPY_JUMP || mood == MascotMood.RESULT_TROPHY) 0.52f else 0.34f
    drawOval(
        color = palette.cheekTint.copy(alpha = cheekAlpha),
        topLeft = Offset(cx - 17f * unit, cy - 4.5f * unit),
        size = Size(7.5f * unit, 4.2f * unit)
    )
    drawOval(
        color = palette.cheekTint.copy(alpha = cheekAlpha),
        topLeft = Offset(cx + 9.5f * unit, cy - 4.5f * unit),
        size = Size(7.5f * unit, 4.2f * unit)
    )

    // Hair Bangs & Accessories
    if (gender == MascotGender.GIRL) {
        val bangPath = Path().apply {
            moveTo(cx - 23f * unit, cy - 12f * unit)
            quadraticTo(cx - 22f * unit, cy - 33f * unit, cx, cy - 32.5f * unit)
            quadraticTo(cx + 22f * unit, cy - 33f * unit, cx + 23f * unit, cy - 12f * unit)
            quadraticTo(cx + 14f * unit, cy - 20f * unit, cx + 7f * unit, cy - 14.5f * unit)
            quadraticTo(cx, cy - 21.5f * unit, cx - 7f * unit, cy - 14.5f * unit)
            quadraticTo(cx - 14f * unit, cy - 20f * unit, cx - 23f * unit, cy - 12f * unit)
            close()
        }
        drawPath(path = bangPath, color = hairDark)
        // Glossy hair highlight arc
        drawArc(
            color = Color.White.copy(alpha = 0.25f),
            startAngle = 205f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(cx - 14f * unit, cy - 27f * unit),
            size = Size(28f * unit, 12f * unit),
            style = Stroke(width = 2.4f * unit, cap = StrokeCap.Round)
        )
        // Stylish Bow / Ribbon Clip
        val bowCx = cx + 12.5f * unit
        val bowCy = cy - 24.5f * unit
        rotate(degrees = 18f, pivot = Offset(bowCx, bowCy)) {
            drawOval(
                color = palette.primary,
                topLeft = Offset(bowCx - 9f * unit, bowCy - 4.2f * unit),
                size = Size(8.5f * unit, 8.4f * unit)
            )
            drawOval(
                color = palette.primary,
                topLeft = Offset(bowCx + 0.5f * unit, bowCy - 4.2f * unit),
                size = Size(8.5f * unit, 8.4f * unit)
            )
            drawCircle(color = palette.hairAccent, radius = 3.0f * unit, center = Offset(bowCx, bowCy))
        }
    } else {
        // Cool Modern Boy Hair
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
        drawPath(path = boyHair, color = hairDark)
        drawArc(
            color = Color.White.copy(alpha = 0.24f),
            startAngle = 210f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(cx - 13f * unit, cy - 29f * unit),
            size = Size(26f * unit, 11f * unit),
            style = Stroke(width = 2.4f * unit, cap = StrokeCap.Round)
        )
        // Stylish Study Headphones Arc & Ear Cups
        drawArc(
            color = palette.primary,
            startAngle = 185f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(cx - 25f * unit, cy - 34f * unit),
            size = Size(50f * unit, 44f * unit),
            style = Stroke(width = 3.6f * unit, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = palette.primary,
            topLeft = Offset(cx - 26.8f * unit, cy - 13.5f * unit),
            size = Size(6.5f * unit, 12f * unit),
            cornerRadius = CornerRadius(3f * unit, 3f * unit)
        )
        drawRoundRect(
            color = palette.hairAccent,
            topLeft = Offset(cx - 25.2f * unit, cy - 11f * unit),
            size = Size(3f * unit, 7f * unit),
            cornerRadius = CornerRadius(2f * unit, 2f * unit)
        )
        drawRoundRect(
            color = palette.primary,
            topLeft = Offset(cx + 20.3f * unit, cy - 13.5f * unit),
            size = Size(6.5f * unit, 12f * unit),
            cornerRadius = CornerRadius(3f * unit, 3f * unit)
        )
        drawRoundRect(
            color = palette.hairAccent,
            topLeft = Offset(cx + 22.2f * unit, cy - 11f * unit),
            size = Size(3f * unit, 7f * unit),
            cornerRadius = CornerRadius(2f * unit, 2f * unit)
        )
    }

    // Expressive Face (Eyes, Eyebrows, Mouth)
    drawMascotFace(cx, cy, unit, palette, mood, isBlinking, fastPhase)

    // Victory Golden Trophy when scoring A+ / A
    if (mood == MascotMood.RESULT_TROPHY) {
        val tx = cx + 23f * unit
        val ty = cy + 6f * unit + sin(fastPhase) * 2.5f * unit
        drawRoundRect(
            color = Color(0xFFFFD54F),
            topLeft = Offset(tx - 6f * unit, ty - 7f * unit),
            size = Size(12f * unit, 9.5f * unit),
            cornerRadius = CornerRadius(3f * unit, 3f * unit)
        )
        drawLine(
            color = Color(0xFFFFA000),
            start = Offset(tx, ty + 2.5f * unit),
            end = Offset(tx, ty + 7.5f * unit),
            strokeWidth = 2.4f * unit,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFFD54F),
            start = Offset(tx - 4.5f * unit, ty + 8f * unit),
            end = Offset(tx + 4.5f * unit, ty + 8f * unit),
            strokeWidth = 2.6f * unit,
            cap = StrokeCap.Round
        )
        drawMiniStar(center = Offset(tx, ty - 2f * unit), radius = 2.8f * unit, color = Color.White)
    }
}

private fun DrawScope.drawMoodArms(
    cx: Float,
    cy: Float,
    unit: Float,
    sleeveColor: Color,
    skinColor: Color,
    mood: MascotMood,
    fastPhase: Float,
    phase: Float
) {
    val shoulderL = Offset(cx - 15.5f * unit, cy + 15f * unit)
    val shoulderR = Offset(cx + 15.5f * unit, cy + 15f * unit)

    val (handL, handR) = when (mood) {
        MascotMood.HAPPY_JUMP -> {
            val lift = abs(sin(fastPhase)) * 5f * unit
            Offset(cx - 27f * unit, cy - 1f * unit - lift) to
                Offset(cx + 27f * unit, cy - 1f * unit - lift)
        }
        MascotMood.RESULT_TROPHY -> {
            Offset(cx - 26f * unit, cy + 1f * unit) to
                Offset(cx + 24f * unit, cy + 7f * unit)
        }
        MascotMood.RESULT_CLAP -> {
            val gap = 2.5f * unit + abs(sin(fastPhase * 1.4f)) * 7f * unit
            Offset(cx - gap, cy + 18f * unit) to Offset(cx + gap, cy + 18f * unit)
        }
        MascotMood.RESULT_CHEER -> {
            val pump = sin(fastPhase * 1.2f) * 5f * unit
            Offset(cx - 26f * unit, cy + 2f * unit + pump) to
                Offset(cx + 26f * unit, cy + 2f * unit - pump)
        }
        MascotMood.THINKING -> {
            Offset(cx - 22f * unit, cy + 25f * unit) to
                Offset(cx + 8f * unit, cy + 6f * unit)
        }
        MascotMood.COMFORT, MascotMood.RESULT_HUG -> {
            val wave = sin(phase * 1.6f) * 4f * unit
            Offset(cx - 24f * unit, cy + 10f * unit + wave) to
                Offset(cx + 24f * unit, cy + 11f * unit - wave * 0.4f)
        }
        MascotMood.SAD_POUT -> {
            Offset(cx - 21f * unit, cy + 27f * unit) to
                Offset(cx + 21f * unit, cy + 27f * unit)
        }
        MascotMood.PULL_EXPAND -> {
            // Both hands reaching rightward gripping the edge of the Review Card to pull it left!
            val tug = sin(fastPhase * 1.2f) * 2.5f * unit
            Offset(cx + 26f * unit - tug, cy + 12f * unit) to
                Offset(cx + 28f * unit - tug, cy + 21f * unit)
        }
        MascotMood.HERO_ENTRY -> {
            Offset(cx - 26f * unit, cy + 14f * unit) to
                Offset(cx + 26f * unit, cy + 2f * unit)
        }
        else -> {
            val sway = sin(phase) * 2f * unit
            Offset(cx - 22.5f * unit, cy + 24f * unit + sway) to
                Offset(cx + 22.5f * unit, cy + 24f * unit - sway)
        }
    }

    drawLine(
        color = sleeveColor,
        start = shoulderL,
        end = handL,
        strokeWidth = 7.4f * unit,
        cap = StrokeCap.Round
    )
    drawLine(
        color = sleeveColor,
        start = shoulderR,
        end = handR,
        strokeWidth = 7.4f * unit,
        cap = StrokeCap.Round
    )
    drawCircle(color = skinColor, radius = 3.8f * unit, center = handL)
    drawCircle(color = skinColor, radius = 3.8f * unit, center = handR)
}

private fun DrawScope.drawMascotFace(
    cx: Float,
    cy: Float,
    unit: Float,
    palette: MascotPalette,
    mood: MascotMood,
    isBlinking: Boolean,
    fastPhase: Float
) {
    val eyeY = cy - 8.5f * unit
    val eyeOffsetX = 9.2f * unit
    val darkInk = Color(0xFF1F2233)

    when {
        mood == MascotMood.HAPPY_JUMP || mood == MascotMood.RESULT_TROPHY || mood == MascotMood.RESULT_CLAP -> {
            // Sparkling joyful crescent eyes
            listOf(cx - eyeOffsetX, cx + eyeOffsetX).forEach { ex ->
                drawArc(
                    color = darkInk,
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
                drawLine(
                    color = darkInk,
                    start = Offset(ex - 4.2f * unit, eyeY + 0.5f * unit),
                    end = Offset(ex + 4.2f * unit, eyeY + 0.5f * unit),
                    strokeWidth = 2.3f * unit,
                    cap = StrokeCap.Round
                )
            }
        }
        else -> {
            listOf(cx - eyeOffsetX, cx + eyeOffsetX).forEach { ex ->
                // Glossy anime-modern eyes
                drawOval(
                    color = darkInk,
                    topLeft = Offset(ex - 4.2f * unit, eyeY - 4.8f * unit),
                    size = Size(8.4f * unit, 9.6f * unit)
                )
                // Lower iris accent glow
                drawArc(
                    color = palette.primary,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(ex - 3f * unit, eyeY - 2.2f * unit),
                    size = Size(6f * unit, 5.8f * unit),
                    style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round)
                )
                // Double white catchlights
                drawCircle(
                    color = Color.White,
                    radius = 1.85f * unit,
                    center = Offset(ex - 1.5f * unit, eyeY - 2.1f * unit)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = 0.95f * unit,
                    center = Offset(ex + 1.6f * unit, eyeY + 1.8f * unit)
                )
            }
        }
    }

    // Eyebrows convey emotion immediately
    val browColor = Color(0xFF281F3D)
    when (mood) {
        MascotMood.SAD_POUT -> {
            drawLine(browColor, Offset(cx - 13f * unit, eyeY - 7f * unit), Offset(cx - 6f * unit, eyeY - 9.2f * unit), 1.8f * unit, StrokeCap.Round)
            drawLine(browColor, Offset(cx + 13f * unit, eyeY - 7f * unit), Offset(cx + 6f * unit, eyeY - 9.2f * unit), 1.8f * unit, StrokeCap.Round)
        }
        MascotMood.PULL_EXPAND -> {
            // Determined cute eyebrow tilt
            drawLine(browColor, Offset(cx - 13f * unit, eyeY - 9.5f * unit), Offset(cx - 5.8f * unit, eyeY - 7.5f * unit), 2f * unit, StrokeCap.Round)
            drawLine(browColor, Offset(cx + 13f * unit, eyeY - 9.5f * unit), Offset(cx + 5.8f * unit, eyeY - 7.5f * unit), 2f * unit, StrokeCap.Round)
        }
        MascotMood.LISTENING, MascotMood.HERO_ENTRY -> {
            drawLine(browColor, Offset(cx - 12.5f * unit, eyeY - 9.2f * unit), Offset(cx - 6f * unit, eyeY - 9.8f * unit), 1.7f * unit, StrokeCap.Round)
            drawLine(browColor, Offset(cx + 6f * unit, eyeY - 9.8f * unit), Offset(cx + 12.5f * unit, eyeY - 9.2f * unit), 1.7f * unit, StrokeCap.Round)
        }
        else -> Unit
    }

    // Expressive Mouth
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
            // Cute sulky inverted pout arc
            drawArc(
                color = darkInk,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - 4.2f * unit, mouthY + 1.2f * unit),
                size = Size(8.4f * unit, 5.2f * unit),
                style = Stroke(width = 2f * unit, cap = StrokeCap.Round)
            )
            // Tiny glossy teardrop beside right eye
            drawCircle(
                color = Color(0xFF64B5F6),
                radius = 1.9f * unit,
                center = Offset(cx + 14f * unit, eyeY + 4f * unit)
            )
        }
        MascotMood.SPEAKING -> {
            val openH = (2.6f + abs(sin(fastPhase * 1.5f)) * 4.0f) * unit
            drawOval(
                color = Color(0xFFD84E68),
                topLeft = Offset(cx - 3.6f * unit, mouthY - openH / 2f + 1.4f * unit),
                size = Size(7.2f * unit, openH)
            )
        }
        MascotMood.LISTENING -> {
            // Curious cute small "o" smile
            drawCircle(
                color = darkInk,
                radius = 2.1f * unit,
                center = Offset(cx, mouthY + 2f * unit),
                style = Stroke(width = 1.8f * unit)
            )
        }
        MascotMood.THINKING -> {
            drawLine(
                color = darkInk,
                start = Offset(cx - 3.2f * unit, mouthY + 1.8f * unit),
                end = Offset(cx + 3.4f * unit, mouthY + 1.0f * unit),
                strokeWidth = 2f * unit,
                cap = StrokeCap.Round
            )
        }
        MascotMood.PULL_EXPAND -> {
            drawOval(
                color = Color(0xFFD84E68),
                topLeft = Offset(cx - 3.2f * unit, mouthY + 0.2f * unit),
                size = Size(6.4f * unit, 4f * unit)
            )
        }
        else -> {
            // Warm friendly smile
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
                val px = cx + cos(angle) * dist
                val py = cy + sin(angle) * dist * 0.78f
                drawMiniStar(Offset(px, py), (3.4f + (i % 2) * 1.4f) * unit, colors[i % colors.size])
            }
        }
        MascotMood.THINKING -> {
            // Rising gentle thought bubbles
            for (i in 0..2) {
                val r = (1.6f + i * 1.0f) * unit
                val bx = cx + (17f + i * 5.2f) * unit
                val by = cy - (18f + i * 5.2f) * unit + sin(phase + i) * 1.5f * unit
                drawCircle(Color.White.copy(alpha = 0.55f + i * 0.14f), r, Offset(bx, by))
            }
        }
        MascotMood.SAD_POUT -> {
            // Tiny sulky blue puff cloud
            val sx = cx - 25f * unit
            val sy = cy - 22f * unit + sin(phase * 1.3f) * 2f * unit
            drawCircle(Color(0xFF90CAF9).copy(alpha = 0.65f), 3.6f * unit, Offset(sx, sy))
            drawCircle(Color(0xFF90CAF9).copy(alpha = 0.55f), 2.8f * unit, Offset(sx + 3.8f * unit, sy + 1f * unit))
        }
        MascotMood.COMFORT, MascotMood.RESULT_HUG -> {
            // Warm glowing heart sparkle floating gently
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
            // Sweeping cinematic spotlight beams + expanding shockwave ring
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
                    .graphicsLayer {
                        shadowElevation = 18f
                    }
            ) {
                McqMascotAvatar(
                    config = config,
                    mood = MascotMood.HERO_ENTRY,
                    size = 152.dp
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
