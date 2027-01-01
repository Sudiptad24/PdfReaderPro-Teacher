package com.rejowan.pdfreaderpro.presentation.components.pdf.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Point in normalised 0..1 page coordinates (unrotated PDF crop/media box, top-left origin).
 */
@Serializable
data class NormalizedInkPoint(
    val x: Float,
    val y: Float
)

/**
 * Ink stroke payload sent to PDF.js SVG overlay for rendering across zoom & rotation.
 */
@Serializable
data class RenderedInkStroke(
    val id: Long,
    @SerialName("page") val pageNumber: Int,
    val color: String,
    @SerialName("width") val pdfWidth: Float,
    val points: List<NormalizedInkPoint>
)

/**
 * Container-relative point (0..1 of the WebView viewport) captured while drawing on screen.
 */
@Serializable
data class ScreenInkPoint(
    val x: Float,
    val y: Float
)

/**
 * Page-anchored ink result returned from PDF.js coordinate mapping.
 *
 * @param pageNumber 1-based page number from PDF.js.
 */
@Serializable
data class MappedInkStroke(
    @SerialName("page") val pageNumber: Int,
    @SerialName("pdfStrokeWidth") val pdfStrokeWidth: Float,
    val points: List<NormalizedInkPoint>
)

/**
 * Sticky note payload sent to PDF.js overlay so pins stay locked to PDF page coordinates.
 */
@Serializable
data class RenderedStickyNote(
    val id: Long,
    @SerialName("page") val pageNumber: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val isEditable: Boolean = true,
    val hasImage: Boolean = false
)

/**
 * Sticky note read back from a PDF file's native /Text annotations.
 */
@Serializable
data class DocumentStickyNote(
    val id: Long,
    @SerialName("page") val pageNumber: Int,
    val x: Float,
    val y: Float,
    val text: String
)

/**
 * Single normalized PDF page coordinate returned from tapping a rendered page on screen.
 */
@Serializable
data class MappedPdfPoint(
    @SerialName("page") val pageNumber: Int,
    val x: Float,
    val y: Float
)
