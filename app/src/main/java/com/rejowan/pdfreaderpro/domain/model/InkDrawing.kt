package com.rejowan.pdfreaderpro.domain.model

import com.rejowan.pdfreaderpro.presentation.components.pdf.model.NormalizedInkPoint

/**
 * Freehand ink stroke anchored to normalized 0..1 page coordinates on a PDF page.
 *
 * @param pageNumber 0-based page index matching Room annotations and bookmarks.
 */
data class InkDrawing(
    val id: Long = 0,
    val pdfPath: String,
    val pageNumber: Int,
    val points: List<NormalizedInkPoint>,
    val color: Int,
    val pdfStrokeWidth: Float,
    val createdAt: Long = System.currentTimeMillis()
)
