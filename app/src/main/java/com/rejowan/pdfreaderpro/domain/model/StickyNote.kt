package com.rejowan.pdfreaderpro.domain.model

/** A teacher note anchored to a PDF page using normalized (0..1) coordinates. */
data class StickyNote(
    val id: Long = 0,
    val pdfPath: String,
    /** Zero-based page index. */
    val pageNumber: Int,
    val text: String,
    val x: Float,
    val y: Float,
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isEditable: Boolean = true
) {
    val hasImage: Boolean get() = !imagePath.isNullOrBlank()
}
