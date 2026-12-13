package com.rejowan.pdfreaderpro.data.mapper

import com.rejowan.pdfreaderpro.data.local.database.entity.AnnotationEntity
import com.rejowan.pdfreaderpro.domain.model.InkDrawing
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.NormalizedInkPoint
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.RenderedInkStroke
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

const val ANNOTATION_TYPE_INK_DRAWING = "ink_drawing"

private const val DEFAULT_INK_COLOR = 0xFFFF3B30.toInt()
private const val DEFAULT_INK_WIDTH = 3f
private val inkJson = Json { ignoreUnknownKeys = true }

fun decodeInkPoints(raw: String?): List<NormalizedInkPoint> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        inkJson.decodeFromString<List<NormalizedInkPoint>>(raw)
    } catch (_: SerializationException) {
        emptyList()
    } catch (_: IllegalArgumentException) {
        emptyList()
    }
}

fun encodeInkPoints(points: List<NormalizedInkPoint>): String = inkJson.encodeToString(points)

fun AnnotationEntity.toInkDrawing(): InkDrawing? {
    if (type != ANNOTATION_TYPE_INK_DRAWING) return null
    val pts = decodeInkPoints(quads)
    if (pts.isEmpty()) return null
    return InkDrawing(
        id = id,
        pdfPath = pdfPath,
        pageNumber = pageNumber,
        points = pts,
        color = color ?: DEFAULT_INK_COLOR,
        pdfStrokeWidth = (startX ?: DEFAULT_INK_WIDTH).coerceAtLeast(0.5f),
        createdAt = createdAt
    )
}

fun InkDrawing.toEntity(): AnnotationEntity = AnnotationEntity(
    id = id,
    pdfPath = pdfPath,
    pageNumber = pageNumber,
    type = ANNOTATION_TYPE_INK_DRAWING,
    content = null,
    color = color,
    selectedText = null,
    quads = encodeInkPoints(points),
    label = null,
    sortIndex = 0,
    startX = pdfStrokeWidth,
    createdAt = createdAt,
    updatedAt = System.currentTimeMillis()
)

fun InkDrawing.toRendered(): RenderedInkStroke = RenderedInkStroke(
    id = id,
    pageNumber = pageNumber + 1,
    color = color.toCssHex(),
    pdfWidth = pdfStrokeWidth,
    points = points
)

private fun Int.toCssHex(): String {
    val rgb = this and 0x00FFFFFF
    return String.format("#%06X", rgb)
}
