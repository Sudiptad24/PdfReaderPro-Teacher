package com.rejowan.pdfreaderpro.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R

/**
 * Hind Siliguri — crisp, high-legibility Bengali + Latin geometric typeface
 * bundled locally across Regular, Medium, SemiBold, and Bold weights so
 * Bengali vowel signs, conjuncts (যুক্তবর্ণ), and English text render cleanly
 * across all Android devices and TV mirroring displays.
 */
val HindSiliguriFontFamily = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold)
)

val bodyFontFamily = HindSiliguriFontFamily
val displayFontFamily = HindSiliguriFontFamily

private val baseline = Typography()

fun buildAppTypography(fontFamily: FontFamily): Typography = Typography(
    displayLarge = baseline.displayLarge.copy(
        fontFamily = fontFamily,
        lineHeight = 66.sp
    ),
    displayMedium = baseline.displayMedium.copy(
        fontFamily = fontFamily,
        lineHeight = 54.sp
    ),
    displaySmall = baseline.displaySmall.copy(
        fontFamily = fontFamily,
        lineHeight = 46.sp
    ),
    headlineLarge = baseline.headlineLarge.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        lineHeight = 42.sp
    ),
    headlineMedium = baseline.headlineMedium.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 38.sp
    ),
    headlineSmall = baseline.headlineSmall.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 34.sp
    ),
    titleLarge = baseline.titleLarge.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        lineHeight = 30.sp
    ),
    titleMedium = baseline.titleMedium.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 26.sp
    ),
    titleSmall = baseline.titleSmall.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp
    ),
    bodyLarge = baseline.bodyLarge.copy(
        fontFamily = fontFamily,
        lineHeight = 26.sp
    ),
    bodyMedium = baseline.bodyMedium.copy(
        fontFamily = fontFamily,
        lineHeight = 22.sp
    ),
    bodySmall = baseline.bodySmall.copy(
        fontFamily = fontFamily,
        lineHeight = 18.sp
    ),
    labelLarge = baseline.labelLarge.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        lineHeight = 22.sp
    ),
    labelMedium = baseline.labelMedium.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp
    ),
    labelSmall = baseline.labelSmall.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        lineHeight = 17.sp
    ),
)

val AppTypography = buildAppTypography(HindSiliguriFontFamily)

// Reader-specific typography
object ReaderTypography {
    val pageNumber = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    val searchResult = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    val tocItem = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    )

    val tocItemBold = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    )
}
