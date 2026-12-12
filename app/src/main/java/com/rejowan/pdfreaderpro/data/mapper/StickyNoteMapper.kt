package com.rejowan.pdfreaderpro.data.mapper

import com.rejowan.pdfreaderpro.data.local.database.entity.AnnotationEntity
import com.rejowan.pdfreaderpro.domain.model.StickyNote

const val ANNOTATION_TYPE_STICKY_NOTE = "sticky_note"

/** Legacy coordinate columns are reused so this feature remains an additive DB change. */
fun AnnotationEntity.toStickyNote(): StickyNote? {
    if (type != ANNOTATION_TYPE_STICKY_NOTE || content.isNullOrBlank()) return null
    val left = startX ?: return null
    val top = startY ?: return null
    return StickyNote(
        id = id,
        pdfPath = pdfPath,
        pageNumber = pageNumber,
        text = content,
        x = left.coerceIn(0f, 1f),
        y = top.coerceIn(0f, 1f),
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
    startX = x.coerceIn(0f, 1f),
    startY = y.coerceIn(0f, 1f),
    createdAt = createdAt,
    updatedAt = updatedAt
)
