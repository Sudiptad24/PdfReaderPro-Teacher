package com.rejowan.pdfreaderpro.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a built-in 4-page bilingual (English + Bengali) sample study workbook PDF
 * so users on fresh devices or preview emulators can immediately test reading,
 * highlighting with Bengali notes, Teacher Class Mode drawing, and Study Assistant.
 */
object SampleStudyPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 44f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_X * 2).toInt()
    private const val SAMPLE_FILE_NAME = "Sample_Study_Workbook.pdf"

    suspend fun ensureSamplePdf(context: Context): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val targetFile = resolveTargetFile(context)
            if (targetFile.exists() && targetFile.length() > 1024L) {
                return@runCatching targetFile
            }
            generateSamplePdf(targetFile)
            targetFile
        }
    }

    fun getAppSamplesDir(context: Context): File {
        val extDocs = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
        val base = extDocs ?: context.filesDir
        return File(base, "Samples").apply {
            if (!exists()) mkdirs()
        }
    }

    private fun resolveTargetFile(context: Context): File {
        val publicDocs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val publicDir = File(publicDocs, "PdfReaderPro/Samples")
        if ((publicDir.exists() || publicDir.mkdirs()) && publicDir.canWrite()) {
            return File(publicDir, SAMPLE_FILE_NAME)
        }
        return File(getAppSamplesDir(context), SAMPLE_FILE_NAME)
    }

    private fun generateSamplePdf(outputFile: File) {
        val document = PdfDocument()

        val titlePaint = TextPaint().apply {
            color = Color.rgb(24, 34, 58)
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = TextPaint().apply {
            color = Color.rgb(88, 98, 122)
            textSize = 10.5f
            isAntiAlias = true
        }
        val sectionPaint = TextPaint().apply {
            color = Color.rgb(109, 40, 217)
            textSize = 13.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.rgb(31, 41, 55)
            textSize = 11.5f
            isAntiAlias = true
        }
        val mutedPaint = TextPaint().apply {
            color = Color.rgb(107, 114, 128)
            textSize = 9.5f
            isAntiAlias = true
        }
        val headerBgPaint = Paint().apply {
            color = Color.rgb(243, 240, 255)
            style = Paint.Style.FILL
        }
        val boxBorderPaint = Paint().apply {
            color = Color.rgb(196, 181, 253)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }

        // Page 1: English Grammar Practice (Right Form of Verbs)
        run {
            val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            val canvas = page.canvas
            var y = 48f

            canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 66f), 10f, 10f, headerBgPaint)
            y += drawText(canvas, "Class Practice Workbook — English & Bangla Study", titlePaint, MARGIN_X + 14f, y + 12f, CONTENT_WIDTH - 28)
            drawText(canvas, "Sample Study PDF • Page 1: Grammar Exercises & Verb Practice", subtitlePaint, MARGIN_X + 14f, y + 14f, CONTENT_WIDTH - 28)
            y += 44f

            y += drawText(canvas, "Part A: Correct Form of Verbs (Fill in the gaps)", sectionPaint, MARGIN_X, y) + 12f

            val questions = listOf(
                "1. Nasima Begum ______ (be) our English teacher.",
                "2. We ______ (be) happy to see you at the science fair today.",
                "3. Let us ______ (introduce) one another before starting the lesson.",
                "4. Fariba ______ (live) in Sreepur with her grandparents.",
                "5. She ______ (like) to play badminton with her friends every afternoon.",
                "6. The train ______ (leave) the station before we reached the platform.",
                "7. Always ______ (speak) the truth and respect your teachers.",
                "8. Water ______ (boil) at 100 degrees Celsius under normal pressure.",
                "9. They ______ (study) together for the upcoming model test.",
                "10. Reading books daily ______ (improve) vocabulary and comprehension."
            )
            questions.forEach { q ->
                y += drawText(canvas, q, bodyPaint, MARGIN_X, y) + 11f
            }

            y += 14f
            y += drawText(canvas, "Study Tip / পরীক্ষার টিপস:", sectionPaint, MARGIN_X, y) + 6f
            drawText(
                canvas,
                "Read the subject and time marker carefully before choosing singular or plural verbs. দীর্ঘ বাক্য পড়ার সময় Subject ও Tense আগে চিহ্নিত করো।",
                bodyPaint,
                MARGIN_X,
                y
            )
            drawFooter(canvas, 1, 4, mutedPaint)
            document.finishPage(page)
        }

        // Page 2: Comprehension & Bengali Vocabulary Notes
        run {
            val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
            val canvas = page.canvas
            var y = 48f

            y += drawText(canvas, "Part B: Reading Passage & Bangla Vocabulary", sectionPaint, MARGIN_X, y) + 12f
            y += drawText(
                canvas,
                "Discipline and perseverance are the true foundations of academic success. A punctual student plans each study hour carefully, reviews difficult topics after class, and asks thoughtful questions whenever something seems unclear.",
                bodyPaint,
                MARGIN_X,
                y
            ) + 16f

            y += drawText(
                canvas,
                "বাংলা অনুবাদ ও ব্যাখ্যা:",
                sectionPaint,
                MARGIN_X,
                y
            ) + 8f
            y += drawText(
                canvas,
                "শৃঙ্খলা ও অধ্যবসায় একাডেমিক সাফল্যের প্রকৃত ভিত্তি। একজন সময়নিষ্ঠ শিক্ষার্থী প্রতিদিন পড়ার সময় পরিকল্পনা করে, ক্লাসের পর কঠিন বিষয়গুলো পুনরায় চর্চা করে এবং কোনো বিষয় অস্পষ্ট মনে হলে শিক্ষকের কাছে প্রশ্ন করে পরিষ্কার করে নেয়।",
                bodyPaint,
                MARGIN_X,
                y
            ) + 18f

            y += drawText(canvas, "Key Words to Highlight (শব্দার্থ তালিকা):", sectionPaint, MARGIN_X, y) + 10f
            val vocab = listOf(
                "• Punctual (সময়নিষ্ঠ) — Doing things at the arranged or right time.",
                "• Perseverance (অধ্যবসায়) — Steady effort in spite of difficulties or delay.",
                "• Comprehension (বোধগম্যতা) — The ability to understand a passage completely.",
                "• Hypothesis (অনুমান/প্রকল্প) — A proposed scientific explanation to test further."
            )
            vocab.forEach { item ->
                y += drawText(canvas, item, bodyPaint, MARGIN_X, y) + 10f
            }

            drawFooter(canvas, 2, 4, mutedPaint)
            document.finishPage(page)
        }

        // Page 3: Science & Mathematics Quick Revision
        run {
            val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 3).create())
            val canvas = page.canvas
            var y = 48f

            y += drawText(canvas, "Part C: Science & Math Quick Study Guide", sectionPaint, MARGIN_X, y) + 12f
            y += drawText(canvas, "1. Photosynthesis (সালোকসংশ্লেষণ)", titlePaint.apply { textSize = 14f }, MARGIN_X, y) + 6f
            y += drawText(
                canvas,
                "Green plants convert sunlight, carbon dioxide (CO₂), and water (H₂O) into glucose (C₆H₁₂O₆) and oxygen (O₂) inside chloroplasts containing chlorophyll. দিনের বেলায় সূর্যালোকের উপস্থিতিতে পাতার ক্লোরোফিল খাদ্য তৈরি করে এবং অক্সিজেন নির্গত করে।",
                bodyPaint,
                MARGIN_X,
                y
            ) + 18f

            y += drawText(canvas, "2. Essential Algebra & Geometry Formulas", titlePaint, MARGIN_X, y) + 8f
            val formulas = listOf(
                "• Square Identity: (a + b)² = a² + 2ab + b²",
                "• Difference of Squares: a² - b² = (a + b)(a - b)",
                "• Quadratic Formula: x = (-b ± √(b² - 4ac)) / (2a)",
                "• Pythagorean Theorem: a² + b² = c² (right triangle hypotenuse c)",
                "• Area of a Circle: A = πr²  |  Circumference: C = 2πr"
            )
            formulas.forEach { formula ->
                y += drawText(canvas, formula, bodyPaint, MARGIN_X, y) + 10f
            }

            y += 16f
            y += drawText(canvas, "Short Practice Questions:", sectionPaint, MARGIN_X, y) + 8f
            y += drawText(
                canvas,
                "Q1. Why is chlorophyll essential during photosynthesis?\nQ2. If a = 5 and b = 3, find the value of (a² - b²).\nQ3. Find the hypotenuse of a right triangle with sides 6 cm and 8 cm.",
                bodyPaint,
                MARGIN_X,
                y
            )

            drawFooter(canvas, 3, 4, mutedPaint)
            document.finishPage(page)
        }

        // Page 4: Interactive Teaching Board & Self-Check Quiz
        run {
            val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 4).create())
            val canvas = page.canvas
            var y = 48f

            y += drawText(canvas, "Part D: Interactive Board & Classroom Quiz", sectionPaint, MARGIN_X, y) + 10f
            y += drawText(
                canvas,
                "Teachers can use Teacher Class Mode (Pen, Arrow, Underline, Laser, Screen Lock) in the box below to sketch diagrams, solve math problems step by step, or save notes directly into the PDF.",
                bodyPaint,
                MARGIN_X,
                y
            ) + 18f

            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 320f),
                12f,
                12f,
                boxBorderPaint
            )
            drawText(
                canvas,
                "Classroom Diagram / Solving Workspace (ড্রয়িং ও সমাধানের জন্য জায়গা)",
                mutedPaint,
                MARGIN_X + 14f,
                y + 12f,
                CONTENT_WIDTH - 28
            )
            y += 342f

            y += drawText(canvas, "Quick Self-Check:", sectionPaint, MARGIN_X, y) + 8f
            drawText(
                canvas,
                "1) Highlight any English or Bengali phrase above and attach a study note.\n2) Open Study Assistant to summarize pages 1–3 or generate practice MCQs.",
                bodyPaint,
                MARGIN_X,
                y
            )

            drawFooter(canvas, 4, 4, mutedPaint)
            document.finishPage(page)
        }

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int = CONTENT_WIDTH
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.18f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, totalPages: Int, paint: TextPaint) {
        val footerText = "PDF Reader Pro • Sample Study Workbook ($pageNum / $totalPages)"
        drawText(canvas, footerText, paint, MARGIN_X, PAGE_HEIGHT - 34f, CONTENT_WIDTH)
    }
}
