package com.rejowan.pdfreaderpro.presentation.screens.tools.studynotes

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rejowan.pdfreaderpro.data.local.StudyNoteStore
import com.rejowan.pdfreaderpro.domain.model.StudyNote
import com.rejowan.pdfreaderpro.domain.model.StudyNoteType
import com.rejowan.pdfreaderpro.domain.repository.RecentRepository
import com.rejowan.pdfreaderpro.util.StudyPdfExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class StudyNotesUiState(
    val notes: List<StudyNote> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: StudyNoteType? = null,
    val selectedNote: StudyNote? = null,
    val isExportingPdf: Boolean = false,
    val lastExportedFile: File? = null,
    val userMessage: String? = null
)

class StudyNotesViewModel(
    private val store: StudyNoteStore,
    private val recentRepository: RecentRepository,
    application: Application
) : AndroidViewModel(application) {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow<StudyNoteType?>(null)
    private val _selectedNote = MutableStateFlow<StudyNote?>(null)
    private val _isExporting = MutableStateFlow(false)
    private val _lastExported = MutableStateFlow<File?>(null)
    private val _userMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<StudyNotesUiState> = combine(
        store.notes,
        _searchQuery,
        _selectedFilter,
        _selectedNote
    ) { notes, query, filter, selected ->
        Triple(notes, query, filter) to selected
    }.combine(
        combine(_isExporting, _lastExported, _userMessage) { exporting, exported, message ->
            Triple(exporting, exported, message)
        }
    ) { left, right ->
        val (notes, query, filter) = left.first
        val selected = left.second
        val (exporting, exported, message) = right

        val filtered = notes.filter { note ->
            val matchesFilter = filter == null || note.type == filter
            val matchesQuery = query.isBlank() ||
                note.title.contains(query, ignoreCase = true) ||
                note.sourceDocName.contains(query, ignoreCase = true) ||
                note.content.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
        StudyNotesUiState(
            notes = filtered,
            searchQuery = query,
            selectedFilter = filter,
            selectedNote = selected,
            isExportingPdf = exporting,
            lastExportedFile = exported,
            userMessage = message
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudyNotesUiState())

    fun onSearchQueryChanged(q: String) {
        _searchQuery.value = q
    }

    fun onFilterSelected(type: StudyNoteType?) {
        _selectedFilter.value = type
    }

    fun onSelectNote(note: StudyNote?) {
        _selectedNote.value = note
    }

    fun clearMessage() {
        _userMessage.value = null
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            store.delete(id)
            if (_selectedNote.value?.id == id) {
                _selectedNote.value = null
            }
        }
    }

    /** Edits a saved note's title, PDF text/content and credit. */
    fun updateNote(id: String, title: String, content: String, credit: String) {
        viewModelScope.launch {
            val existing = store.getById(id) ?: return@launch
            val saved = store.save(
                existing.copy(
                    title = title.trim().ifBlank { existing.title },
                    content = content.trim(),
                    credit = credit.trim()
                )
            )
            if (_selectedNote.value?.id == id) {
                _selectedNote.value = saved
            }
            _userMessage.value = "Note updated"
        }
    }

    fun saveCustomNote(title: String, content: String, sourceDoc: String = "", credit: String = "") {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            val newNote = StudyNote(
                id = "note_${UUID.randomUUID().toString().take(10)}",
                title = title.ifBlank { "Quick Study Note" },
                sourceDocName = sourceDoc,
                type = StudyNoteType.CUSTOM,
                content = content,
                credit = credit.trim()
            )
            store.save(newNote)
            _userMessage.value = "Note saved"
        }
    }

    fun exportNoteToPdf(context: Context, note: StudyNote, onDone: (File) -> Unit = {}) {
        viewModelScope.launch {
            _isExporting.value = true
            val typeLabel = when (note.type) {
                StudyNoteType.SUMMARY -> "Summary"
                StudyNoteType.EXPLANATION -> "Easy Explanation"
                StudyNoteType.MCQ -> "MCQ Quiz"
                StudyNoteType.CUSTOM -> "Study Note"
            }
            val res = StudyPdfExporter.exportStudyOutputToPdf(
                context = context,
                title = note.title,
                documentTitle = note.sourceDocName.ifBlank { "Study Notes" },
                pageRangeLabel = note.pageRangeLabel.ifBlank { "Notes" },
                contentType = typeLabel,
                contentMarkdown = note.content,
                credit = note.credit
            )
            _isExporting.value = false
            res.fold(
                onSuccess = { file ->
                    _lastExported.value = file
                    _userMessage.value = "Exported to ${file.name}"
                    store.updateExportedPdfPath(note.id, file.absolutePath)
                    recentRepository.addOrUpdateRecent(
                        path = file.absolutePath,
                        name = file.name,
                        size = file.length(),
                        totalPages = 1,
                        currentPage = 0
                    )
                    onDone(file)
                },
                onFailure = { err ->
                    _userMessage.value = "Export failed: ${err.localizedMessage ?: "Unknown error"}"
                }
            )
        }
    }
}
