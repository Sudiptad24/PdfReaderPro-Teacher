package com.rejowan.pdfreaderpro.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class StudyNoteType {
    SUMMARY,
    EXPLANATION,
    MCQ,
    CUSTOM
}

@Serializable
data class StudyNote(
    val id: String,
    val title: String,
    val sourceDocName: String = "",
    val pageRangeLabel: String = "",
    val type: StudyNoteType = StudyNoteType.SUMMARY,
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val exportedPdfPath: String? = null,
    val credit: String = ""
)
