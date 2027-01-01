package com.rejowan.pdfreaderpro.util

import com.itextpdf.io.font.PdfEncodings
import com.itextpdf.kernel.colors.DeviceRgb
import com.itextpdf.kernel.geom.Rectangle
import com.itextpdf.kernel.pdf.PdfArray
import com.itextpdf.kernel.pdf.PdfDictionary
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfName
import com.itextpdf.kernel.pdf.PdfNumber
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.PdfString
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.kernel.pdf.annot.PdfAnnotation
import com.itextpdf.kernel.pdf.annot.PdfFreeTextAnnotation
import com.itextpdf.kernel.pdf.annot.PdfInkAnnotation
import com.itextpdf.kernel.pdf.annot.PdfTextAnnotation
import com.itextpdf.kernel.pdf.annot.PdfTextMarkupAnnotation
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.domain.model.HighlightQuad
import com.rejowan.pdfreaderpro.domain.model.InkDrawing
import com.rejowan.pdfreaderpro.domain.model.StickyNote
import com.rejowan.pdfreaderpro.presentation.screens.reader.PointerShapeType
import com.rejowan.pdfreaderpro.presentation.screens.reader.TeacherPointerShape
import java.io.File
import java.io.IOException
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Exports all in-app teacher annotations (text highlights, page-anchored ink drawings,
 * and sticky notes) into a standard PDF as native PDF annotations so they persist across
 * external viewers, sharing, and re-opening.
 */
object AnnotationBaker {

    /**
     * Writes [highlights], [inkDrawings], and [stickyNotes] onto [source] and streams the
     * resulting PDF to [destination].
     *
     * @return Total number of PDF annotations written.
     */
    fun bake(
        source: File,
        destination: OutputStream,
        highlights: List<Highlight>,
        inkDrawings: List<InkDrawing>,
        stickyNotes: List<StickyNote>,
        pointerShapes: List<TeacherPointerShape> = emptyList()
    ): Int {
        var written = 0

        PdfReader(source).use { reader ->
            PdfWriter(destination).use { writer ->
                val document = PdfDocument(reader, writer)
                val totalPages = document.numberOfPages

                // 1. Highlights
                highlights.groupBy { it.pageNumber }.forEach { (pageIndex, pageHighlights) ->
                    val pageNumber = pageIndex + 1
                    if (pageNumber !in 1..totalPages) return@forEach
                    val page = document.getPage(pageNumber)
                    val box = page.cropBox ?: page.mediaBox

                    pageHighlights.forEach { highlight ->
                        if (highlight.quads.isEmpty()) return@forEach
                        val quadPoints = highlight.quads
                            .flatMap { quadPointsFor(it, box).asIterable() }
                            .toFloatArray()

                        val annotation = PdfTextMarkupAnnotation.createHighLight(
                            boundingBoxOf(highlight.quads, box),
                            quadPoints
                        ).apply {
                            setColor(highlight.color.toDeviceRgb())
                            highlight.note?.takeIf { it.isNotBlank() }?.let { setContents(PdfString(it, PdfEncodings.UNICODE_BIG)) }
                            highlight.label?.takeIf { it.isNotBlank() }?.let { setTitle(PdfString(it, PdfEncodings.UNICODE_BIG)) }
                        }
                        page.addAnnotation(annotation)
                        written++
                    }
                }

                // 2. Page-anchored ink strokes
                inkDrawings.groupBy { it.pageNumber }.forEach { (pageIndex, pageStrokes) ->
                    val pageNumber = pageIndex + 1
                    if (pageNumber !in 1..totalPages) return@forEach
                    val page = document.getPage(pageNumber)
                    val box = page.cropBox ?: page.mediaBox

                    pageStrokes.forEach { stroke ->
                        if (stroke.points.isEmpty()) return@forEach

                        val strokeCoords = PdfArray()
                        var minX = Float.POSITIVE_INFINITY
                        var maxX = Float.NEGATIVE_INFINITY
                        var minY = Float.POSITIVE_INFINITY
                        var maxY = Float.NEGATIVE_INFINITY

                        stroke.points.forEach { pt ->
                            val px = (box.left + pt.x * box.width).coerceIn(box.left, box.right)
                            val py = (box.top - pt.y * box.height).coerceIn(box.bottom, box.top)
                            strokeCoords.add(PdfNumber(px.toDouble()))
                            strokeCoords.add(PdfNumber(py.toDouble()))
                            if (px < minX) minX = px
                            if (px > maxX) maxX = px
                            if (py < minY) minY = py
                            if (py > maxY) maxY = py
                        }

                        if (stroke.points.size == 1) {
                            // Single tap dot: duplicate point with slight offset so external viewers render a dot
                            val px = strokeCoords.getAsNumber(0).floatValue()
                            val py = strokeCoords.getAsNumber(1).floatValue()
                            strokeCoords.add(PdfNumber((px + 0.5f).toDouble()))
                            strokeCoords.add(PdfNumber((py + 0.5f).toDouble()))
                            maxX = px + 0.5f
                            maxY = py + 0.5f
                        }

                        val inkList = PdfArray().apply { add(strokeCoords) }
                        val pad = stroke.pdfStrokeWidth.coerceIn(1f, 24f)
                        val rect = Rectangle(
                            (minX - pad).coerceAtLeast(box.left),
                            (minY - pad).coerceAtLeast(box.bottom),
                            ((maxX - minX) + pad * 2f).coerceAtLeast(pad * 2f),
                            ((maxY - minY) + pad * 2f).coerceAtLeast(pad * 2f)
                        )

                        val inkAnnot = PdfInkAnnotation(rect, inkList).apply {
                            setColor(stroke.color.toDeviceRgb())
                            setBorderStyle(
                                PdfDictionary().apply {
                                    put(PdfName.S, PdfName.S)
                                    put(PdfName.W, PdfNumber(pad.toDouble()))
                                }
                            )
                            setFlags(PdfAnnotation.PRINT)
                        }
                        page.addAnnotation(inkAnnot)
                        written++
                    }
                }

                // 3. Sticky notes
                stickyNotes.groupBy { it.pageNumber }.forEach { (pageIndex, pageNotes) ->
                    val pageNumber = pageIndex + 1
                    if (pageNumber !in 1..totalPages) return@forEach
                    val page = document.getPage(pageNumber)
                    val box = page.cropBox ?: page.mediaBox

                    pageNotes.forEach { note ->
                        val cx = box.left + note.x * box.width
                        val cy = box.top - note.y * box.height
                        val left = (cx - 12f).coerceIn(box.left, (box.right - 24f).coerceAtLeast(box.left))
                        val bottom = (cy - 12f).coerceIn(box.bottom, (box.top - 24f).coerceAtLeast(box.bottom))
                        val rect = Rectangle(left, bottom, 24f, 24f)

                        val textAnnot = PdfTextAnnotation(rect).apply {
                            val bakedText = if (note.text.isBlank() && note.hasImage) "[Image note]" else note.text
                            setContents(PdfString(bakedText, PdfEncodings.UNICODE_BIG))
                            setName(PdfString("Comment"))
                            setColor(DeviceRgb(255, 193, 7))
                            setOpen(false)
                        }
                        page.addAnnotation(textAnnot)
                        written++
                    }
                }

                // 4. Teacher pointer shapes (arrow, line, rectangle, circle) and text annotations
                pointerShapes.groupBy { it.pageNumber }.forEach { (pageIndex, pageShapes) ->
                    val pageNumber = pageIndex + 1
                    if (pageNumber !in 1..totalPages) return@forEach
                    val page = document.getPage(pageNumber)
                    val box = page.cropBox ?: page.mediaBox
                    pageShapes.forEach { shape ->
                        written += writePointerShape(page, box, shape)
                    }
                }

                document.close()
            }
        }

        return written
    }

    private fun writePointerShape(
        page: com.itextpdf.kernel.pdf.PdfPage,
        box: Rectangle,
        shape: TeacherPointerShape
    ): Int {
        val sx = box.left + shape.startX.coerceIn(0f, 1f) * box.width
        val sy = box.top - shape.startY.coerceIn(0f, 1f) * box.height
        val ex = box.left + shape.endX.coerceIn(0f, 1f) * box.width
        val ey = box.top - shape.endY.coerceIn(0f, 1f) * box.height
        val strokeWidth = shape.strokeWidthDp.coerceIn(1f, 12f) * 0.9f

        if (shape.type == PointerShapeType.TEXT) {
            if (shape.text.isBlank()) return 0
            val fontSize = (14f + shape.strokeWidthDp * 3f).coerceIn(12f, 34f)
            val lines = shape.text.split('\n')
            val longest = (lines.maxOfOrNull { it.length } ?: 1).coerceAtLeast(1)
            val textW = (longest * fontSize * 0.62f + 16f).coerceAtMost(box.width * 0.85f)
            val textH = (lines.size * fontSize * 1.35f + 12f).coerceAtMost(box.height * 0.6f)
            val left = sx.coerceIn(box.left + 2f, (box.right - textW - 2f).coerceAtLeast(box.left + 2f))
            val top = sy.coerceIn(box.bottom + textH + 2f, box.top - 2f)
            val annot = PdfFreeTextAnnotation(
                Rectangle(left, top - textH, textW, textH),
                PdfString(shape.text, PdfEncodings.UNICODE_BIG)
            ).apply {
                setColor(DeviceRgb(255, 255, 255))
                setDefaultStyleString(PdfString("font: Helvetica; fontsize: $fontSize"))
                setFlags(PdfAnnotation.PRINT)
            }
            page.addAnnotation(annot)
            return 1
        }

        val strokeLists = mutableListOf<List<Pair<Float, Float>>>()
        when (shape.type) {
            PointerShapeType.LINE -> {
                strokeLists += listOf(sx to sy, ex to ey)
            }
            PointerShapeType.ARROW -> {
                strokeLists += listOf(sx to sy, ex to ey)
                val headLen = (strokeWidth * 4.2f).coerceIn(12f, 34f)
                val angle = kotlin.math.atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                val wing = Math.toRadians(26.0)
                val h1x = (ex - headLen * cos(angle - wing)).toFloat()
                val h1y = (ey - headLen * sin(angle - wing)).toFloat()
                val h2x = (ex - headLen * cos(angle + wing)).toFloat()
                val h2y = (ey - headLen * sin(angle + wing)).toFloat()
                strokeLists += listOf(h1x to h1y, ex to ey, h2x to h2y)
            }
            PointerShapeType.RECTANGLE -> {
                strokeLists += listOf(sx to sy, ex to sy, ex to ey, sx to ey, sx to sy)
            }
            PointerShapeType.CIRCLE -> {
                val cx = (sx + ex) / 2f
                val cy = (sy + ey) / 2f
                val rx = abs(ex - sx) / 2f
                val ry = abs(ey - sy) / 2f
                val pts = mutableListOf<Pair<Float, Float>>()
                val steps = 36
                for (i in 0..steps) {
                    val a = (i.toDouble() / steps) * Math.PI * 2.0
                    pts += (cx + rx * cos(a)).toFloat() to (cy + ry * sin(a)).toFloat()
                }
                strokeLists += pts
            }
            PointerShapeType.TEXT -> return 0
        }
        if (strokeLists.isEmpty()) return 0

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        val inkList = PdfArray()
        strokeLists.forEach { pts ->
            val arr = PdfArray()
            pts.forEach { (px, py) ->
                arr.add(PdfNumber(px.toDouble()))
                arr.add(PdfNumber(py.toDouble()))
                if (px < minX) minX = px
                if (px > maxX) maxX = px
                if (py < minY) minY = py
                if (py > maxY) maxY = py
            }
            inkList.add(arr)
        }
        if (!minX.isFinite()) return 0
        val pad = strokeWidth + 2f
        val rect = Rectangle(
            (minX - pad).coerceAtLeast(box.left),
            (minY - pad).coerceAtLeast(box.bottom),
            max((maxX - minX) + pad * 2f, pad * 2f),
            max((maxY - minY) + pad * 2f, pad * 2f)
        )
        val annot = PdfInkAnnotation(rect, inkList).apply {
            setColor(shape.color.toDeviceRgb())
            setBorderStyle(
                PdfDictionary().apply {
                    put(PdfName.S, PdfName.S)
                    put(PdfName.W, PdfNumber(strokeWidth.toDouble()))
                }
            )
            setFlags(PdfAnnotation.PRINT)
        }
        page.addAnnotation(annot)
        return 1
    }

    /**
     * Atomically writes annotations back into [target] via a neighboring staging file.
     */
    fun bakeInPlace(
        target: File,
        highlights: List<Highlight>,
        inkDrawings: List<InkDrawing>,
        stickyNotes: List<StickyNote>,
        pointerShapes: List<TeacherPointerShape> = emptyList()
    ): Int {
        if (!target.canWrite()) throw IOException("File is read-only")
        val staging = File(target.parentFile, "${target.name}.annotating")
        val count: Int
        try {
            count = staging.outputStream().use { out ->
                bake(target, out, highlights, inkDrawings, stickyNotes, pointerShapes)
            }
            if (!staging.renameTo(target)) {
                staging.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
        } finally {
            if (staging.exists()) staging.delete()
        }
        return count
    }

    private fun quadPointsFor(quad: HighlightQuad, box: Rectangle): FloatArray {
        val left = box.left + quad.x * box.width
        val right = box.left + (quad.x + quad.w) * box.width
        val top = box.top - quad.y * box.height
        val bottom = box.top - (quad.y + quad.h) * box.height
        return floatArrayOf(left, top, right, top, left, bottom, right, bottom)
    }

    private fun boundingBoxOf(quads: List<HighlightQuad>, box: Rectangle): Rectangle {
        val lefts = quads.map { box.left + it.x * box.width }
        val rights = quads.map { box.left + (it.x + it.w) * box.width }
        val tops = quads.map { box.top - it.y * box.height }
        val bottoms = quads.map { box.top - (it.y + it.h) * box.height }
        val left = lefts.min()
        val bottom = bottoms.min()
        return Rectangle(left, bottom, rights.max() - left, tops.max() - bottom)
    }

    private fun Int.toDeviceRgb(): DeviceRgb =
        DeviceRgb((this shr 16) and 0xFF, (this shr 8) and 0xFF, this and 0xFF)
}
