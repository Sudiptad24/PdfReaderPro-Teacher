package com.rejowan.pdfreaderpro.domain.model

import com.rejowan.pdfreaderpro.presentation.components.pdf.model.NormalizedInkPoint
import com.rejowan.pdfreaderpro.util.BengaliTextRepairUtil
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/**
 * Shared JSON bundle format for exchanging editable annotations (highlights + notes,
 * sticky notes, and freehand ink drawings) between the Android app and the PC HTML Studio.
 *
 * All page numbers are 0-based and all coordinates are normalized to 0..1 against the
 * unrotated PDF page box (top-left origin).
 */
@Serializable
data class AnnotationBundleJson(
    val format: String = ANNOTATION_BUNDLE_FORMAT,
    val version: Int = ANNOTATION_BUNDLE_VERSION,
    val pdfName: String = "",
    val exportedAt: Long = 0L,
    val highlights: List<HighlightBundleItem> = emptyList(),
    val stickyNotes: List<StickyNoteBundleItem> = emptyList(),
    val inkDrawings: List<InkDrawingBundleItem> = emptyList()
)

@Serializable
data class HighlightBundleItem(
    val pageNumber: Int = 0,
    val text: String = "",
    val quads: List<HighlightQuad> = emptyList(),
    val color: String = "#FFFF98",
    val label: String? = null,
    val note: String? = null
)

@Serializable
data class StickyNoteBundleItem(
    val pageNumber: Int = 0,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val text: String = ""
)

@Serializable
data class InkDrawingBundleItem(
    val pageNumber: Int = 0,
    val color: String = "#FF3B30",
    val pdfStrokeWidth: Float = 3f,
    val points: List<NormalizedInkPoint> = emptyList()
)

data class DecodedAnnotationBundle(
    val pdfName: String,
    val highlights: List<Highlight>,
    val stickyNotes: List<StickyNote>,
    val inkDrawings: List<InkDrawing>
) {
    val totalCount: Int get() = highlights.size + stickyNotes.size + inkDrawings.size
}

const val ANNOTATION_BUNDLE_FORMAT = "pdfreaderpro_annotations"
const val ANNOTATION_BUNDLE_VERSION = 1

object AnnotationBundleCodec {

    private const val DEFAULT_HIGHLIGHT_COLOR = 0xFFFFFF98.toInt()
    private const val DEFAULT_INK_COLOR = 0xFFFF3B30.toInt()

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun encode(
        pdfName: String,
        highlights: List<Highlight>,
        stickyNotes: List<StickyNote>,
        inkDrawings: List<InkDrawing>,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val bundle = AnnotationBundleJson(
            format = ANNOTATION_BUNDLE_FORMAT,
            version = ANNOTATION_BUNDLE_VERSION,
            pdfName = pdfName,
            exportedAt = exportedAt,
            highlights = highlights.map { hl ->
                HighlightBundleItem(
                    pageNumber = hl.pageNumber.coerceAtLeast(0),
                    text = hl.text,
                    quads = hl.quads.map { q ->
                        HighlightQuad(
                            x = q.x.coerceIn(0f, 1f),
                            y = q.y.coerceIn(0f, 1f),
                            w = q.w.coerceIn(0f, 1f),
                            h = q.h.coerceIn(0f, 1f)
                        )
                    },
                    color = argbToHexRgb(hl.color),
                    label = hl.label?.takeIf { it.isNotBlank() },
                    note = hl.note?.takeIf { it.isNotBlank() }
                )
            },
            stickyNotes = stickyNotes.map { note ->
                StickyNoteBundleItem(
                    pageNumber = note.pageNumber.coerceAtLeast(0),
                    x = note.x.coerceIn(0f, 1f),
                    y = note.y.coerceIn(0f, 1f),
                    text = note.text
                )
            },
            inkDrawings = inkDrawings.map { stroke ->
                InkDrawingBundleItem(
                    pageNumber = stroke.pageNumber.coerceAtLeast(0),
                    color = argbToHexRgb(stroke.color),
                    pdfStrokeWidth = stroke.pdfStrokeWidth.coerceIn(0.5f, 24f),
                    points = stroke.points.map { pt ->
                        NormalizedInkPoint(
                            x = pt.x.coerceIn(0f, 1f),
                            y = pt.y.coerceIn(0f, 1f)
                        )
                    }
                )
            }
        )
        return json.encodeToString(bundle)
    }

    fun decode(rawJson: String, targetPdfPath: String): Result<DecodedAnnotationBundle> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Empty annotation JSON" }
        val bundle = json.decodeFromString<AnnotationBundleJson>(trimmed)
        if (bundle.format.isNotBlank() && bundle.format != ANNOTATION_BUNDLE_FORMAT) {
            throw IllegalArgumentException("Unsupported format: ${bundle.format}")
        }

        val now = System.currentTimeMillis()

        val highlights = bundle.highlights.mapIndexedNotNull { idx, item ->
            if (item.pageNumber < 0) return@mapIndexedNotNull null
            val validQuads = item.quads.mapNotNull { q ->
                val x = q.x.coerceIn(0f, 1f)
                val y = q.y.coerceIn(0f, 1f)
                val w = q.w.coerceIn(0f, 1f - x)
                val h = q.h.coerceIn(0f, 1f - y)
                if (w <= 0f || h <= 0f) null else HighlightQuad(x, y, w, h)
            }
            if (validQuads.isEmpty()) return@mapIndexedNotNull null
            val cleanText = BengaliTextRepairUtil.repairBengaliMojibake(item.text.trim())
            val cleanLabel = item.label?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { BengaliTextRepairUtil.repairBengaliMojibake(it) }
            val cleanNote = item.note?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { BengaliTextRepairUtil.repairBengaliMojibake(it) }
            Highlight(
                id = 0,
                pdfPath = targetPdfPath,
                pageNumber = item.pageNumber,
                text = cleanText,
                quads = validQuads,
                color = parseHexColorOrDefault(item.color, DEFAULT_HIGHLIGHT_COLOR),
                label = cleanLabel,
                note = cleanNote,
                sortIndex = idx,
                source = HighlightSource.APP,
                createdAt = now + idx,
                updatedAt = now + idx
            )
        }

        val stickyNotes = bundle.stickyNotes.mapIndexedNotNull { idx, item ->
            if (item.pageNumber < 0) return@mapIndexedNotNull null
            val cleanText = BengaliTextRepairUtil.repairBengaliMojibake(item.text.trim())
            if (cleanText.isEmpty()) return@mapIndexedNotNull null
            StickyNote(
                id = 0,
                pdfPath = targetPdfPath,
                pageNumber = item.pageNumber,
                text = cleanText,
                x = item.x.coerceIn(0.02f, 0.98f),
                y = item.y.coerceIn(0.02f, 0.98f),
                createdAt = now + idx,
                updatedAt = now + idx,
                isEditable = true
            )
        }

        val inkDrawings = bundle.inkDrawings.mapIndexedNotNull { idx, item ->
            if (item.pageNumber < 0) return@mapIndexedNotNull null
            val pts = item.points.map { pt ->
                NormalizedInkPoint(pt.x.coerceIn(0f, 1f), pt.y.coerceIn(0f, 1f))
            }
            if (pts.isEmpty()) return@mapIndexedNotNull null
            InkDrawing(
                id = 0,
                pdfPath = targetPdfPath,
                pageNumber = item.pageNumber,
                points = pts,
                color = parseHexColorOrDefault(item.color, DEFAULT_INK_COLOR),
                pdfStrokeWidth = item.pdfStrokeWidth.coerceIn(0.5f, 24f),
                createdAt = now + idx
            )
        }

        DecodedAnnotationBundle(
            pdfName = bundle.pdfName,
            highlights = highlights,
            stickyNotes = stickyNotes,
            inkDrawings = inkDrawings
        )
    }

    /** Generates a stable key for skipping exact duplicate highlights on repeated imports. */
    fun highlightDedupKey(h: Highlight): String {
        val q = h.quads.firstOrNull()
        val rx = q?.let { (it.x * 1000).roundToInt() } ?: -1
        val ry = q?.let { (it.y * 1000).roundToInt() } ?: -1
        return "${h.pageNumber}|$rx|$ry|${h.text.trim()}|${h.note.orEmpty().trim()}"
    }

    /** Generates a stable key for skipping exact duplicate sticky notes on repeated imports. */
    fun stickyNoteDedupKey(n: StickyNote): String {
        val rx = (n.x * 1000).roundToInt()
        val ry = (n.y * 1000).roundToInt()
        return "${n.pageNumber}|$rx|$ry|${n.text.trim()}"
    }

    /** Generates a stable key for skipping exact duplicate ink strokes on repeated imports. */
    fun inkDedupKey(d: InkDrawing): String {
        val first = d.points.firstOrNull()
        val last = d.points.lastOrNull()
        val fx = first?.let { (it.x * 1000).roundToInt() } ?: -1
        val fy = first?.let { (it.y * 1000).roundToInt() } ?: -1
        val lx = last?.let { (it.x * 1000).roundToInt() } ?: -1
        val ly = last?.let { (it.y * 1000).roundToInt() } ?: -1
        return "${d.pageNumber}|${d.points.size}|$fx|$fy|$lx|$ly|${argbToHexRgb(d.color)}"
    }

    fun argbToHexRgb(color: Int): String {
        val rgb = color and 0x00FFFFFF
        return String.format("#%06X", rgb)
    }

    fun parseHexColorOrDefault(raw: String, fallback: Int): Int {
        val cleaned = raw.trim().removePrefix("#")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { (0xFF000000L or it).toInt() } ?: fallback
            8 -> cleaned.toLongOrNull(16)?.toInt() ?: fallback
            else -> fallback
        }
    }
}
