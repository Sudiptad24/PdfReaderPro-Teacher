package com.rejowan.pdfreaderpro.domain.model

import com.rejowan.pdfreaderpro.presentation.components.pdf.model.NormalizedInkPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnotationBundleCodecTest {

    @Test
    fun `round-trips Bengali highlights, sticky notes, and ink drawings cleanly`() {
        val highlights = listOf(
            Highlight(
                id = 5,
                pdfPath = "/tmp/source.pdf",
                pageNumber = 1,
                text = "বলের একক নিউটন",
                quads = listOf(HighlightQuad(0.1f, 0.2f, 0.4f, 0.03f)),
                color = 0xFFFFFF98.toInt(),
                label = "গুরুত্বপূর্ণ",
                note = "পরীক্ষায় প্রায়ই আসে"
            )
        )
        val stickyNotes = listOf(
            StickyNote(
                id = 9,
                pdfPath = "/tmp/source.pdf",
                pageNumber = 0,
                text = "এখানে উদাহরণ দিয়ে বুঝাবে",
                x = 0.72f,
                y = 0.35f
            )
        )
        val inkDrawings = listOf(
            InkDrawing(
                id = 12,
                pdfPath = "/tmp/source.pdf",
                pageNumber = 2,
                points = listOf(NormalizedInkPoint(0.1f, 0.1f), NormalizedInkPoint(0.5f, 0.4f)),
                color = 0xFFFF3B30.toInt(),
                pdfStrokeWidth = 3.5f
            )
        )

        val encoded = AnnotationBundleCodec.encode(
            pdfName = "physics.pdf",
            highlights = highlights,
            stickyNotes = stickyNotes,
            inkDrawings = inkDrawings,
            exportedAt = 123456L
        )
        val decoded = AnnotationBundleCodec.decode(encoded, "/tmp/target.pdf").getOrThrow()

        assertEquals("physics.pdf", decoded.pdfName)
        assertEquals(3, decoded.totalCount)

        assertEquals(1, decoded.highlights.size)
        val hl = decoded.highlights.first()
        assertEquals("/tmp/target.pdf", hl.pdfPath)
        assertEquals(HighlightSource.APP, hl.source)
        assertTrue(hl.isEditable)
        assertEquals(1, hl.pageNumber)
        assertEquals("বলের একক নিউটন", hl.text)
        assertEquals("গুরুত্বপূর্ণ", hl.label)
        assertEquals("পরীক্ষায় প্রায়ই আসে", hl.note)
        assertEquals(0xFFFFFF98.toInt(), hl.color)

        assertEquals(1, decoded.stickyNotes.size)
        val sn = decoded.stickyNotes.first()
        assertTrue(sn.isEditable)
        assertEquals("এখানে উদাহরণ দিয়ে বুঝাবে", sn.text)
        assertEquals(0.72f, sn.x, 0.001f)
        assertEquals(0.35f, sn.y, 0.001f)

        assertEquals(1, decoded.inkDrawings.size)
        val ink = decoded.inkDrawings.first()
        assertEquals(2, ink.pageNumber)
        assertEquals(0xFFFF3B30.toInt(), ink.color)
        assertEquals(3.5f, ink.pdfStrokeWidth, 0.001f)
        assertEquals(2, ink.points.size)
    }

    @Test
    fun `rejects invalid format and skips blank sticky notes or empty quads`() {
        val badFormat = """{"format":"other_app","version":1}"""
        assertTrue(AnnotationBundleCodec.decode(badFormat, "/a.pdf").isFailure)

        val partial = """
            {
              "format": "pdfreaderpro_annotations",
              "version": 1,
              "highlights": [
                {"pageNumber": 0, "text": "Bad", "quads": [], "color": "#FF4F5F"},
                {"pageNumber": 0, "text": "Good", "quads": [{"x": 0.1, "y": 0.2, "w": 0.5, "h": 0.05}], "color": "#FF4F5F", "note": "Keep"}
              ],
              "stickyNotes": [
                {"pageNumber": 0, "x": 0.5, "y": 0.5, "text": "   "},
                {"pageNumber": 0, "x": 1.4, "y": -0.2, "text": "Clamped"}
              ]
            }
        """.trimIndent()
        val decoded = AnnotationBundleCodec.decode(partial, "/a.pdf").getOrThrow()
        assertEquals(1, decoded.highlights.size)
        assertEquals(0xFFFF4F5F.toInt(), decoded.highlights.first().color)
        assertEquals(1, decoded.stickyNotes.size)
        assertEquals(0.98f, decoded.stickyNotes.first().x, 0.001f)
        assertEquals(0.02f, decoded.stickyNotes.first().y, 0.001f)
    }
}
