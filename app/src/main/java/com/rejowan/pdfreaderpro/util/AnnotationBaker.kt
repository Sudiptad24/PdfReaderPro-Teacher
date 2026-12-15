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
import com.itextpdf.kernel.pdf.annot.PdfInkAnnotation
import com.itextpdf.kernel.pdf.annot.PdfTextAnnotation
import com.itextpdf.kernel.pdf.annot.PdfTextMarkupAnnotation
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.domain.model.HighlightQuad
import com.rejowan.pdfreaderpro.domain.model.InkDrawing
import com.rejowan.pdfreaderpro.domain.model.StickyNote
import java.io.File
import java.io.IOException
import java.io.OutputStream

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
        stickyNotes: List<StickyNote>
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
                            setContents(PdfString(note.text, PdfEncodings.UNICODE_BIG))
                            setName(PdfString("Comment"))
                            setColor(DeviceRgb(255, 193, 7))
                            setOpen(false)
                        }
                        page.addAnnotation(textAnnot)
                        written++
                    }
                }

                document.close()
            }
        }

        return written
    }

    /**
     * Atomically writes annotations back into [target] via a neighboring staging file.
     */
    fun bakeInPlace(
        target: File,
        highlights: List<Highlight>,
        inkDrawings: List<InkDrawing>,
        stickyNotes: List<StickyNote>
    ): Int {
        if (!target.canWrite()) throw IOException("File is read-only")
        val staging = File(target.parentFile, "${target.name}.annotating")
        val count: Int
        try {
            count = staging.outputStream().use { out ->
                bake(target, out, highlights, inkDrawings, stickyNotes)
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
