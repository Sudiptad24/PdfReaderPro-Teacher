package com.rejowan.pdfreaderpro.data.mapper

import com.rejowan.pdfreaderpro.data.local.database.entity.AnnotationEntity
import com.rejowan.pdfreaderpro.domain.model.StickyNote

const val ANNOTATION_TYPE_STICKY_NOTE = "sticky_note"

/** Legacy coordinate columns and selectedText are reused so image notes stay an additive zero-migration change. */
fun AnnotationEntity.toStickyNote(): StickyNote? {
    if (type != ANNOTATION_TYPE_STICKY_NOTE) return null
    val hasText = !content.isNullOrBlank()
    val hasImg = !selectedText.isNullOrBlank()
    if (!hasText && !hasImg) return null
    val left = startX ?: return null
    val top = startY ?: return null
    return StickyNote(
        id = id,
        pdfPath = pdfPath,
        pageNumber = pageNumber,
        text = content.orEmpty(),
        x = left.coerceIn(0f, 1f),
        y = top.coerceIn(0f, 1f),
        imagePath = selectedText?.takeIf { it.isNotBlank() },
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun StickyNote.toAnnotationEntity(): AnnotationEntity = AnnotationEntity(
    id = id,
    pdfPath = pdfPath,
    pageNumber = pageNumber,
    type = ANNOTATION_TYPE_STICKY_NOTE,
    content = text,
    color = null,
    selectedText = imagePath?.takeIf { it.isNotBlank() },
    startX = x.coerceIn(0f, 1f),
    startY = y.coerceIn(0f, 1f),
    createdAt = createdAt,
    updatedAt = updatedAt
)
