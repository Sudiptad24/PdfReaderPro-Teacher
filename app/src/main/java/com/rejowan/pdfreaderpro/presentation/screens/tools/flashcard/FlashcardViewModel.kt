package com.rejowan.pdfreaderpro.presentation.screens.tools.flashcard

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rejowan.pdfreaderpro.data.local.FlashcardStore
import com.rejowan.pdfreaderpro.data.local.StoredFlashcardFontPrefs
import com.rejowan.pdfreaderpro.domain.model.CqAnswerViewMode
import com.rejowan.pdfreaderpro.domain.model.FlashcardDeck
import com.rejowan.pdfreaderpro.domain.model.FlashcardItem
import com.rejowan.pdfreaderpro.domain.model.FlashcardJsonCodec
import com.rejowan.pdfreaderpro.domain.model.FlashcardType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class FlashcardPhase {
    HUB,
    STUDY
}

enum class FlashcardTypeFilter(val labelBn: String) {
    ALL("সব ধরন"),
    SHORT_QA("সংক্ষিপ্ত"),
    COMPREHENSION("অনুধাবন"),
    CREATIVE_CQ("সৃজনশীল (CQ)")
}

data class FlashcardUiState(
    val phase: FlashcardPhase = FlashcardPhase.HUB,
    val decks: List<FlashcardDeck> = emptyList(),
    val typeFilter: FlashcardTypeFilter = FlashcardTypeFilter.ALL,
    val selectedSubject: String = "সব",
    val activeDeck: FlashcardDeck? = null,
    val activeItems: List<FlashcardItem> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val activeCqPartIndex: Int? = null,
    val questionFontSp: Float = 22f,
    val answerFontSp: Float = 20f,
    val stimulusFontSp: Float = 17f,
    val isDarkMode: Boolean = true,
    val answerViewMode: CqAnswerViewMode = CqAnswerViewMode.AUTO,
    val tvLandscapeLock: Boolean = true,
    val isShuffled: Boolean = false,
    val showPasteDialog: Boolean = false,
    val showSampleJsonDialog: Boolean = false,
    val pasteJsonError: String? = null,
    val showFontDialog: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val currentItem: FlashcardItem? get() = activeItems.getOrNull(currentIndex)
    val availableSubjects: List<String>
        get() = listOf("সব") + decks.map { it.subject.trim() }.filter { it.isNotEmpty() }.distinct()

    val filteredDecks: List<FlashcardDeck>
        get() = decks.filter { deck ->
            val subjectOk = selectedSubject == "সব" || deck.subject.equals(selectedSubject, ignoreCase = true)
            val typeOk = when (typeFilter) {
                FlashcardTypeFilter.ALL -> true
                FlashcardTypeFilter.SHORT_QA -> deck.shortCount > 0
                FlashcardTypeFilter.COMPREHENSION -> deck.comprehensionCount > 0
                FlashcardTypeFilter.CREATIVE_CQ -> deck.cqCount > 0
            }
            subjectOk && typeOk
        }
}

class FlashcardViewModel(
    private val store: FlashcardStore,
    application: Application
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(FlashcardUiState())
    val state: StateFlow<FlashcardUiState> = _state.asStateFlow()

    init {
        val prefs = store.loadFontPrefs()
        val parsedViewMode = runCatching { CqAnswerViewMode.valueOf(prefs.answerViewMode) }
            .getOrDefault(CqAnswerViewMode.AUTO)
        _state.update {
            it.copy(
                questionFontSp = prefs.questionFontSp,
                answerFontSp = prefs.answerFontSp,
                stimulusFontSp = prefs.stimulusFontSp,
                isDarkMode = prefs.isDarkMode,
                answerViewMode = parsedViewMode,
                tvLandscapeLock = prefs.tvLandscapeLock
            )
        }
        viewModelScope.launch {
            store.decks.collect { list ->
                _state.update { it.copy(decks = list) }
            }
        }
    }

    fun setTypeFilter(filter: FlashcardTypeFilter) {
        _state.update { it.copy(typeFilter = filter) }
    }

    fun setSubjectFilter(subject: String) {
        _state.update { it.copy(selectedSubject = subject) }
    }

    fun setQuestionFontSp(sp: Float) {
        _state.update { it.copy(questionFontSp = sp.coerceIn(14f, 38f)) }
        persistPrefs()
    }

    fun setAnswerFontSp(sp: Float) {
        _state.update { it.copy(answerFontSp = sp.coerceIn(14f, 38f)) }
        persistPrefs()
    }

    fun setStimulusFontSp(sp: Float) {
        _state.update { it.copy(stimulusFontSp = sp.coerceIn(12f, 30f)) }
        persistPrefs()
    }

    fun adjustQuestionFont(delta: Float) = setQuestionFontSp(_state.value.questionFontSp + delta)

    fun adjustAnswerFont(delta: Float) = setAnswerFontSp(_state.value.answerFontSp + delta)

    fun adjustActiveTextSize(delta: Float) {
        val snap = _state.value
        val item = snap.currentItem
        if (snap.activeCqPartIndex != null || (item != null && item.type != FlashcardType.CREATIVE_CQ && snap.isFlipped)) {
            adjustAnswerFont(delta)
        } else {
            adjustQuestionFont(delta)
        }
    }

    fun applyFontPreset(questionSp: Float, answerSp: Float, stimulusSp: Float) {
        _state.update {
            it.copy(
                questionFontSp = questionSp.coerceIn(14f, 38f),
                answerFontSp = answerSp.coerceIn(14f, 38f),
                stimulusFontSp = stimulusSp.coerceIn(12f, 30f)
            )
        }
        persistPrefs()
    }

    fun toggleDarkMode() {
        _state.update { it.copy(isDarkMode = !it.isDarkMode) }
        persistPrefs()
    }

    fun setAnswerViewMode(mode: CqAnswerViewMode) {
        _state.update { it.copy(answerViewMode = mode) }
        persistPrefs()
    }

    fun cycleAnswerViewMode() {
        val next = when (_state.value.answerViewMode) {
            CqAnswerViewMode.AUTO -> CqAnswerViewMode.SPLIT
            CqAnswerViewMode.SPLIT -> CqAnswerViewMode.SINGLE
            CqAnswerViewMode.SINGLE -> CqAnswerViewMode.AUTO
        }
        setAnswerViewMode(next)
    }

    fun toggleTvLandscapeLock() {
        _state.update { it.copy(tvLandscapeLock = !it.tvLandscapeLock) }
        persistPrefs()
    }

    private fun persistPrefs() {
        val snap = _state.value
        store.saveFontPrefs(
            StoredFlashcardFontPrefs(
                questionFontSp = snap.questionFontSp,
                answerFontSp = snap.answerFontSp,
                stimulusFontSp = snap.stimulusFontSp,
                isDarkMode = snap.isDarkMode,
                answerViewMode = snap.answerViewMode.name,
                tvLandscapeLock = snap.tvLandscapeLock
            )
        )
    }

    fun startDeck(deck: FlashcardDeck, filterOverride: FlashcardTypeFilter = _state.value.typeFilter) {
        val items = when (filterOverride) {
            FlashcardTypeFilter.ALL -> deck.items
            FlashcardTypeFilter.SHORT_QA -> deck.items.filter { it.type == FlashcardType.SHORT_QA }.ifEmpty { deck.items }
            FlashcardTypeFilter.COMPREHENSION -> deck.items.filter { it.type == FlashcardType.COMPREHENSION }.ifEmpty { deck.items }
            FlashcardTypeFilter.CREATIVE_CQ -> deck.items.filter { it.type == FlashcardType.CREATIVE_CQ }.ifEmpty { deck.items }
        }
        if (items.isEmpty()) return
        _state.update {
            it.copy(
                phase = FlashcardPhase.STUDY,
                activeDeck = deck,
                activeItems = items,
                currentIndex = 0,
                isFlipped = false,
                activeCqPartIndex = null,
                isShuffled = false
            )
        }
    }

    fun exitToHub() {
        _state.update {
            it.copy(
                phase = FlashcardPhase.HUB,
                activeCqPartIndex = null,
                isFlipped = false
            )
        }
    }

    fun toggleFlip() {
        val item = _state.value.currentItem ?: return
        if (item.type == FlashcardType.CREATIVE_CQ) return
        _state.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun openCqPartFullscreen(partIndex: Int) {
        val item = _state.value.currentItem ?: return
        if (item.type != FlashcardType.CREATIVE_CQ) return
        if (partIndex in item.cqParts.indices) {
            _state.update { it.copy(activeCqPartIndex = partIndex) }
        }
    }

    fun closeCqPartFullscreen() {
        _state.update { it.copy(activeCqPartIndex = null) }
    }

    fun navigateCqPart(delta: Int) {
        val item = _state.value.currentItem ?: return
        val current = _state.value.activeCqPartIndex ?: return
        val target = (current + delta).coerceIn(0, item.cqParts.lastIndex)
        if (target != current) {
            _state.update { it.copy(activeCqPartIndex = target) }
        }
    }

    fun nextCard() {
        _state.update { snap ->
            if (snap.currentIndex >= snap.activeItems.lastIndex) snap
            else snap.copy(
                currentIndex = snap.currentIndex + 1,
                isFlipped = false,
                activeCqPartIndex = null
            )
        }
    }

    fun previousCard() {
        _state.update { snap ->
            if (snap.currentIndex <= 0) snap
            else snap.copy(
                currentIndex = snap.currentIndex - 1,
                isFlipped = false,
                activeCqPartIndex = null
            )
        }
    }

    fun toggleShuffle() {
        _state.update { snap ->
            val deck = snap.activeDeck ?: return@update snap
            val willShuffle = !snap.isShuffled
            val newItems = if (willShuffle) {
                snap.activeItems.shuffled()
            } else {
                when (snap.typeFilter) {
                    FlashcardTypeFilter.ALL -> deck.items
                    FlashcardTypeFilter.SHORT_QA -> deck.items.filter { it.type == FlashcardType.SHORT_QA }.ifEmpty { deck.items }
                    FlashcardTypeFilter.COMPREHENSION -> deck.items.filter { it.type == FlashcardType.COMPREHENSION }.ifEmpty { deck.items }
                    FlashcardTypeFilter.CREATIVE_CQ -> deck.items.filter { it.type == FlashcardType.CREATIVE_CQ }.ifEmpty { deck.items }
                }
            }
            snap.copy(
                activeItems = newItems,
                currentIndex = 0,
                isFlipped = false,
                activeCqPartIndex = null,
                isShuffled = willShuffle
            )
        }
    }

    fun setShowPasteDialog(show: Boolean) {
        _state.update { it.copy(showPasteDialog = show, pasteJsonError = null) }
    }

    fun setShowSampleJsonDialog(show: Boolean) {
        _state.update { it.copy(showSampleJsonDialog = show) }
    }

    fun setShowFontDialog(show: Boolean) {
        _state.update { it.copy(showFontDialog = show) }
    }

    fun importJsonFromText(raw: String, closeDialogOnSuccess: Boolean = true) {
        viewModelScope.launch {
            store.importJson(raw)
                .onSuccess { imported ->
                    _state.update {
                        it.copy(
                            showPasteDialog = if (closeDialogOnSuccess) false else it.showPasteDialog,
                            pasteJsonError = null,
                            statusMessage = "${imported.size}টি ডেক সফলভাবে ইমপোর্ট হয়েছে!"
                        )
                    }
                }
                .onFailure { err ->
                    val msg = err.message ?: "অবৈধ JSON ফরম্যাট।"
                    _state.update {
                        it.copy(
                            pasteJsonError = msg,
                            errorMessage = msg
                        )
                    }
                }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("ফাইলটি পড়া যায়নি।")
                }
            }
            readResult
                .onSuccess { raw -> importJsonFromText(raw, closeDialogOnSuccess = false) }
                .onFailure { err ->
                    _state.update { it.copy(errorMessage = err.message ?: "JSON ফাইল খোলা যায়নি।") }
                }
        }
    }

    fun writeJsonToUri(uri: Uri, content: String, successLabel: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("ফাইলটি সংরক্ষণ করা যায়নি।")
                }
            }
            result
                .onSuccess {
                    _state.update { it.copy(statusMessage = successLabel) }
                }
                .onFailure { err ->
                    _state.update { it.copy(errorMessage = err.message ?: "JSON ডাউনলোড ব্যর্থ হয়েছে।") }
                }
        }
    }

    fun deleteDeck(deck: FlashcardDeck) {
        if (deck.isBuiltIn) return
        viewModelScope.launch {
            store.delete(deck.id)
            _state.update { it.copy(statusMessage = "ডেকটি মুছে ফেলা হয়েছে।") }
        }
    }

    fun encodeDeck(deck: FlashcardDeck): String = FlashcardJsonCodec.encode(deck)

    fun encodeAllDecks(): String = FlashcardJsonCodec.encodeAll(_state.value.decks)

    fun sampleTemplate(): String = FlashcardJsonCodec.sampleJsonTemplate()

    fun consumeMessages() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
