package com.rejowan.pdfreaderpro.presentation.screens.reader

import com.rejowan.pdfreaderpro.data.local.database.entity.BookmarkEntity
import com.rejowan.pdfreaderpro.domain.model.Highlight
import com.rejowan.pdfreaderpro.domain.model.InkDrawing
import com.rejowan.pdfreaderpro.domain.model.StickyNote
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.ScreenInkPoint
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.SelectionAnchor
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.TappedHighlight
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.TextSelection
import com.rejowan.pdfreaderpro.presentation.components.pdf.model.TrackedHighlightAnchor
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.AttachmentItem
import com.rejowan.pdfreaderpro.presentation.screens.reader.components.OutlineItem

/**
 * Complete state for the PDF Reader screen.
 */
data class ReaderState(
    // Loading and error states
    val isLoading: Boolean = true,
    val error: String? = null,

    // Document info
    val documentPath: String = "",
    val documentTitle: String? = null,
    val totalPages: Int = 0,

    // Navigation
    val currentPage: Int = 0,
    /** Page (0-based) to offer going back to after a jump, or null. */
    val returnPage: Int? = null,

    // Zoom and scroll
    val zoom: Float = 1f,
    val minZoom: Float = 0.5f,
    val maxZoom: Float = 5f,
    val doubleTapZoom: Float = 2f,
    val scrollMode: ScrollMode = ScrollMode.VERTICAL,
    val isSnapEnabled: Boolean = false,
    val isBookMode: Boolean = false,
    val bookTurnSound: Boolean = true,

    // UI visibility
    val isToolbarVisible: Boolean = true,
    val isControlBarExpanded: Boolean = false,
    val isFullScreen: Boolean = false,
    /** Teacher presentation mode for external display / screen mirroring. */
    val isClassMode: Boolean = false,
    /** Temporary TV controls shown after tapping while Teacher Class Mode is active. */
    val isClassControlsVisible: Boolean = false,
    /** Stealth screen lock for distraction-free TV mirroring (hides toolbars & lock icon). */
    val isScreenLocked: Boolean = false,
    /** Temporarily shows the top-right unlock chip after tapping the hidden lock spot. */
    val isUnlockHintVisible: Boolean = false,
    /** Teacher drawing/laser mode overlay. */
    val isDrawingMode: Boolean = false,
    val activeDrawTool: TeacherDrawTool = TeacherDrawTool.PEN,
    val drawColor: Int = TeacherDrawColors.RED,
    val drawStrokeWidthDp: Float = 4f,
    /** Page-anchored ink strokes loaded from Room DB (survive zoom & page switches). */
    val inkDrawings: List<InkDrawing> = emptyList(),
    /** Per-page undo/redo operations backed by Room DB. */
    val inkUndoStack: Map<Int, List<InkUndoOp>> = emptyMap(),
    val inkRedoStack: Map<Int, List<InkUndoOp>> = emptyMap(),
    /** One-tap sticky note placement mode on the current page. */
    val isPlacingStickyNote: Boolean = false,
    /** Drag-box highlight mode for scanned or non-selectable PDFs. */
    val isAreaHighlightMode: Boolean = false,
    val areaHighlightColor: Int = HighlightColors.DEFAULT,
    val areaHighlightOpenNote: Boolean = false,
    val showQuickActions: Boolean = true,

    // Reader settings
    val brightness: Float = 1f,
    val keepScreenOn: Boolean = true,

    // Search
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResultCount: Int = 0,
    // 1-based: 1 = first match, searchResultCount = last match. 0 means no selection.
    val currentSearchIndex: Int = 0,

    // Table of Contents & Attachments
    val isTableOfContentsVisible: Boolean = false,
    val outline: List<OutlineItem> = emptyList(),
    val attachments: List<AttachmentItem> = emptyList(),

    // Page thumbnails
    val isPageThumbnailsVisible: Boolean = false,

    // Password
    val isPasswordRequired: Boolean = false,
    val isPasswordError: Boolean = false,
    val passwordSubmitted: Boolean = false,

    /** True once this document has been opened with a password. */
    val isPasswordProtected: Boolean = false,

    /** Set while a decrypted copy is being written. */
    val isSavingDecryptedCopy: Boolean = false,

    /** The app's own signature sheet is showing. */
    val isSignatureSheetVisible: Boolean = false,

    /** Signatures the user has kept for reuse. */
    val savedSignatures: List<SavedSignatureUi> = emptyList(),

    /**
     * Signatures placed on this document and not yet written into the file. Held
     * like highlights, so nothing has to be decided the moment one is placed.
     */
    val placedSignatureList: List<PlacedSignatureUi> = emptyList(),

    /** How many are placed but not written into the file yet. */
    val placedSignatures: Int = 0,

    /** Set while the signed copy is being written out. */
    val isSavingSignedCopy: Boolean = false,

    /**
     * Whether the signatures can be written back into the document itself.
     *
     * False when the reader is showing a cache copy, which happens for anything
     * opened through a content uri. Writing there would succeed and change
     * nothing the user can see, so the option is not offered.
     */
    val canSaveInPlace: Boolean = false,

    /** Confirmation before signatures are written into the document itself. */
    val isSignSaveConfirmVisible: Boolean = false,

    /**
     * Progress of the print render, 0..1, or null when no print job is running.
     * Preparing a print job rasterises every page and can take the better part of
     * a minute, so it needs to be visible rather than silent.
     */
    val printProgress: Float? = null,

    // Page jump dialog
    val isPageJumpDialogVisible: Boolean = false,

    // Settings panel
    val isSettingsPanelVisible: Boolean = false,

    // Bottom bar sheets
    val isViewModeSheetVisible: Boolean = false,
    val isZoomSheetVisible: Boolean = false,
    val isDisplaySheetVisible: Boolean = false,
    val isBookmarksSheetVisible: Boolean = false,
    val isMoreOptionsSheetVisible: Boolean = false,
    val isToolsSheetVisible: Boolean = false,
    /** Follows the Show Tools Tab setting, which turns the app into a reader only. */
    val showTools: Boolean = true,

    // Screen orientation
    val screenOrientation: ScreenOrientation = ScreenOrientation.AUTO,

    // Reading theme
    val readingTheme: ReadingTheme = ReadingTheme.LIGHT,

    // Auto-hide toolbar
    val autoHideToolbar: Boolean = false,

    // Show the page scrubber on scroll while the toolbar is hidden
    val scrubberOnScroll: Boolean = false,

    // In the dark and black themes, show images in their own colors
    val keepImageColors: Boolean = false,

    // Tap the sides of the page to move between pages
    val tapToTurnPage: Boolean = false,

    // PDF info dialog
    val isInfoDialogVisible: Boolean = false,

    // Delete confirmation dialog
    val isDeleteDialogVisible: Boolean = false,

    // Rotation lock
    val isRotationLocked: Boolean = false,

    // Page rotation (0, 90, 180, 270)
    val pageRotation: Int = 0,

    // Current page bookmark status
    val isCurrentPageBookmarked: Boolean = false,

    // Bookmarks for current PDF
    val bookmarks: List<BookmarkEntity> = emptyList(),

    // Auto-scroll
    val isAutoScrollActive: Boolean = false,
    val isAutoScrollPaused: Boolean = false,
    val autoScrollSpeed: Float = 50f, // pixels per second
    val isAutoScrollSheetVisible: Boolean = false,

    // Favorite status
    val isFavorite: Boolean = false,

    // Top bar menu
    val isTopBarMenuVisible: Boolean = false,

    // Remove favourite confirmation
    val isRemoveFavoriteDialogVisible: Boolean = false,

    // Highlights the app owns, from its database, in reading order
    val highlights: List<Highlight> = emptyList(),
    /** Teacher sticky notes saved separately from the PDF document. */
    val stickyNotes: List<StickyNote> = emptyList(),

    /**
     * Highlights the PDF file itself carries, read only. Either baked by us earlier
     * or added by another application.
     */
    val documentHighlights: List<Highlight> = emptyList(),

    /**
     * Native PDF /Text sticky notes embedded in the document.
     */
    val documentStickyNotes: List<StickyNote> = emptyList(),

    /**
     * Note currently opened in the yellow ruled notepad typewriter viewer popup.
     */
    val viewingStickyNote: StickyNote? = null,

    /**
     * Ephemeral interactive shapes (Arrow, Rectangle, Circle) movable across the page.
     */
    val pointerShapes: List<TeacherPointerShape> = emptyList(),

    // The live text selection, non-null while the user has text selected
    val pendingSelection: TextSelection? = null,

    /**
     * Snapshot taken when the user chooses to highlight.
     *
     * Held separately from [pendingSelection] because dismissing the selection
     * action mode clears the underlying selection, which would otherwise pull the
     * text out from under the colour picker before a colour is chosen.
     */
    val capturedSelection: TextSelection? = null,

    // Colour picker, shown for a new highlight or when editing an existing one
    val isHighlightPickerVisible: Boolean = false,

    // Set when the picker is editing an existing highlight rather than creating one
    val editingHighlightId: Long? = null,

    /** Where the highlight being edited sits, so its bar anchors to it. */
    val editingAnchor: SelectionAnchor? = null,

    /** Live viewport positions for open Red-Pin highlight note connectors across scroll & zoom. */
    val trackedHighlightAnchors: Map<Long, TrackedHighlightAnchor> = emptyMap(),

    val isHighlightsSheetVisible: Boolean = false,

    /** Pre-filled search for the highlights panel, set when opening it from search. */
    val highlightsSheetQuery: String = "",

    /**
     * Index into [highlights] of the highlight currently being stepped through,
     * or -1 when none is.
     */
    val currentHighlightIndex: Int = -1,

    /** The prev/next strip, shown after jumping to a highlight. */
    val isHighlightNavVisible: Boolean = false,

    /** Confirmation for exporting highlights, ink drawings, and sticky notes into a PDF. */
    val isBakeHighlightsDialogVisible: Boolean = false,

    val isBakingHighlights: Boolean = false,

    /** True while baking all teacher annotations (ink + highlights + sticky notes) into a PDF. */
    val isSavingAnnotatedPdf: Boolean = false,

    /**
     * Freezes horizontal panning at the page's current position. Stored per
     * document, not globally, and only meaningful in vertical scroll mode.
     */
    val lockHorizontalScroll: Boolean = false
) {
    val pageLabel: String
        get() = "${currentPage + 1} / $totalPages"

    /** The highlight the colour picker is currently editing, if any. */
    val editingHighlight: Highlight?
        get() = editingHighlightId?.let { id -> highlights.firstOrNull { it.id == id } }

    /**
     * Whether the horizontal lock can be used right now.
     *
     * Horizontal scroll mode needs that axis to move between pages, so the toggle
     * is shown disabled rather than hidden, which would leave people hunting for a
     * setting that silently vanished.
     */
    val canLockHorizontalScroll: Boolean
        get() = scrollMode == ScrollMode.VERTICAL

    /**
     * Everything the panel, navigation and search work from: the app's own
     * highlights and the document's own, in one reading order.
     */
    val allHighlights: List<Highlight>
        get() = (highlights + documentHighlights)
            .sortedWith(compareBy({ it.pageNumber }, { it.sortIndex }, { it.createdAt }))

    /** 1-based position for the navigation strip, e.g. "3 / 12". */
    val highlightPositionLabel: String
        get() = "${currentHighlightIndex + 1} / ${allHighlights.size}"

    /**
     * Highlights whose text matches the current search.
     *
     * Lets the search bar show how many of the hits the user has already marked.
     * Matched here rather than against the viewer's own results because PDF.js
     * reports match counts, not match positions, so there is nothing to intersect
     * a stored quad against.
     */
    val highlightsMatchingSearch: List<Highlight>
        get() = if (searchQuery.isBlank()) {
            emptyList()
        } else {
            allHighlights.filter { it.text.contains(searchQuery, ignoreCase = true) }
        }
}

/**
 * Scroll mode for PDF viewer.
 */
enum class ScrollMode {
    VERTICAL,
    HORIZONTAL
}

/**
 * Screen orientation options.
 */
enum class ScreenOrientation {
    AUTO,
    PORTRAIT,
    LANDSCAPE
}

/**
 * Reading theme options.
 */
enum class ReadingTheme {
    LIGHT,
    DARK,
    SEPIA,
    BLACK  // AMOLED black
}

/**
 * Reader events for one-time actions.
 */
/** A stored signature, as the reader needs it. */
data class SavedSignatureUi(
    val id: String,
    val filePath: String
)

/** A signature placed on the open document but not yet written into the file. */
data class PlacedSignatureUi(
    val id: Long,
    val pageIndex: Int,
    val imagePath: String
)

sealed class ReaderEvent {
    data class ShowMessage(val message: String) : ReaderEvent()
    data class NavigateToPage(val page: Int) : ReaderEvent()
    data class OpenHighlightNoteEditor(val highlightId: Long) : ReaderEvent()
    data object DocumentClosed : ReaderEvent()
    data object DocumentDeleted : ReaderEvent()
    data object ShareDocument : ReaderEvent()
    data object SaveDocumentPicker : ReaderEvent()
    data object BakeHighlightsPicker : ReaderEvent()
    data object ExportAnnotatedPdfPicker : ReaderEvent()
    data object SaveDecryptedCopyPicker : ReaderEvent()
    data object SaveSignedCopyPicker : ReaderEvent()
    data object FavoriteAdded : ReaderEvent()
    data class Error(val message: String) : ReaderEvent()
}

/**
 * Actions that can be performed on the reader.
 */
sealed class ReaderAction {
    // Load the document again after it failed to open
    data object RetryLoad : ReaderAction()

    // Navigation
    data class GoToPage(val page: Int) : ReaderAction()
    /** A deliberate jump, such as Go to page, that can be undone with [ReturnToPreviousPage]. */
    data class JumpToPage(val page: Int) : ReaderAction()
    data object ReturnToPreviousPage : ReaderAction()
    data object NextPage : ReaderAction()
    data object PreviousPage : ReaderAction()

    // A single tap on the page: turn the page when tap-to-turn is enabled and the tap
    // lands in an edge zone, otherwise toggle the toolbar. Coordinates and dimensions are
    // in CSS pixels relative to the viewer container's top-left.
    data class TapToTurnOrToggle(val x: Float, val y: Float, val width: Float, val height: Float) : ReaderAction()

    // Zoom
    data class SetZoom(val zoom: Float) : ReaderAction()
    data object ZoomIn : ReaderAction()
    data object ZoomOut : ReaderAction()
    data object ResetZoom : ReaderAction()
    data object ZoomFitPage : ReaderAction()
    data object ZoomFitWidth : ReaderAction()
    data object ZoomActualSize : ReaderAction()
    data class SetDoubleTapZoom(val zoom: Float) : ReaderAction()

    // UI
    data object ToggleToolbar : ReaderAction()
    data object ToggleControlBarExpanded : ReaderAction()
    data object ToggleFullScreen : ReaderAction()
    data object ToggleClassMode : ReaderAction()
    data object HideClassControls : ReaderAction()
    data object LockScreen : ReaderAction()
    data object UnlockScreen : ReaderAction()
    data object RevealUnlockHint : ReaderAction()
    data object HideUnlockHint : ReaderAction()
    data object ToggleDrawingMode : ReaderAction()
    data class EnterDrawingFromLock(val tool: TeacherDrawTool) : ReaderAction()
    data class SetDrawTool(val tool: TeacherDrawTool) : ReaderAction()
    data class SetDrawColor(val color: Int) : ReaderAction()
    data class SetDrawStrokeWidth(val widthDp: Float) : ReaderAction()
    data class CommitInkStrokeFromScreen(
        val screenPoints: List<ScreenInkPoint>,
        val color: Int,
        val strokeWidthCssPx: Float
    ) : ReaderAction()
    data class EraseInkAtScreen(
        val xFrac: Float,
        val yFrac: Float,
        val radiusCssPx: Float
    ) : ReaderAction()
    data class UndoDraw(val page: Int) : ReaderAction()
    data class RedoDraw(val page: Int) : ReaderAction()
    data class ClearPageDrawings(val page: Int) : ReaderAction()
    data object ToggleStickyNotePlacement : ReaderAction()
    data object CancelStickyNotePlacement : ReaderAction()
    data object ToggleAreaHighlightMode : ReaderAction()
    data object CancelAreaHighlightMode : ReaderAction()
    data class SetAreaHighlightColor(val color: Int) : ReaderAction()
    data object ToggleAreaHighlightOpenNote : ReaderAction()
    data class AddAreaHighlightFromScreen(
        val leftFrac: Float,
        val topFrac: Float,
        val rightFrac: Float,
        val bottomFrac: Float
    ) : ReaderAction()
    data object ToggleQuickActions : ReaderAction()
    data object ShowPageJumpDialog : ReaderAction()
    data object HidePageJumpDialog : ReaderAction()
    data object ShowTableOfContents : ReaderAction()
    data object HideTableOfContents : ReaderAction()
    data object ShowPageThumbnails : ReaderAction()
    data object HidePageThumbnails : ReaderAction()
    data object ShowSettingsPanel : ReaderAction()
    data object HideSettingsPanel : ReaderAction()

    // Bottom bar sheets
    data object ShowViewModeSheet : ReaderAction()
    data object HideViewModeSheet : ReaderAction()
    data object ShowZoomSheet : ReaderAction()
    data object HideZoomSheet : ReaderAction()
    data object ShowDisplaySheet : ReaderAction()
    data object HideDisplaySheet : ReaderAction()
    data object ShowBookmarksSheet : ReaderAction()
    data object HideBookmarksSheet : ReaderAction()
    data object ShowMoreOptionsSheet : ReaderAction()
    data object HideMoreOptionsSheet : ReaderAction()
    data object ShowToolsSheet : ReaderAction()
    data object HideToolsSheet : ReaderAction()

    // Reading settings
    data class SetBrightness(val brightness: Float) : ReaderAction()
    data class SetScrollMode(val mode: ScrollMode) : ReaderAction()
    data class SetSnapEnabled(val enabled: Boolean) : ReaderAction()
    data class SetKeepScreenOn(val enabled: Boolean) : ReaderAction()
    data class SetScreenOrientation(val orientation: ScreenOrientation) : ReaderAction()
    data class SetReadingTheme(val theme: ReadingTheme) : ReaderAction()
    data class SetAutoHideToolbar(val enabled: Boolean) : ReaderAction()
    data class SetScrubberOnScroll(val enabled: Boolean) : ReaderAction()
    data class SetKeepImageColors(val enabled: Boolean) : ReaderAction()
    data class SetTapToTurnPage(val enabled: Boolean) : ReaderAction()
    data class SetBookMode(val enabled: Boolean) : ReaderAction()
    data object ToggleBookMode : ReaderAction()
    data class SetBookTurnSound(val enabled: Boolean) : ReaderAction()
    data class SetLockHorizontalScroll(val enabled: Boolean) : ReaderAction()
    data class OpenLink(val url: String) : ReaderAction()

    // Search
    data class Search(val query: String) : ReaderAction()
    data object NextSearchResult : ReaderAction()
    data object PreviousSearchResult : ReaderAction()
    data object ClearSearch : ReaderAction()
    data object ToggleSearch : ReaderAction()

    // Password
    data class SubmitPassword(val password: String, val remember: Boolean) : ReaderAction()

    // Document actions
    data object ToggleFavorite : ReaderAction()
    data object ShareDocument : ReaderAction()
    data object PrintDocument : ReaderAction()
    data object OpenWithExternal : ReaderAction()
    data object SaveDocument : ReaderAction()
    data object CloseDocument : ReaderAction()

    // Top bar menu
    data object ShowTopBarMenu : ReaderAction()
    data object HideTopBarMenu : ReaderAction()

    // PDF info dialog
    data object ShowInfoDialog : ReaderAction()
    data object HideInfoDialog : ReaderAction()

    // Delete dialog
    data object ShowDeleteDialog : ReaderAction()
    data object HideDeleteDialog : ReaderAction()
    data object ConfirmDelete : ReaderAction()

    // Rotation lock
    data object ToggleRotationLock : ReaderAction()

    // Page rotation
    data object RotateClockwise : ReaderAction()
    data object RotateCounterClockwise : ReaderAction()

    // Bookmark current page
    data object TogglePageBookmark : ReaderAction()
    data class DeleteBookmark(val bookmark: BookmarkEntity) : ReaderAction()
    data class GoToBookmark(val bookmark: BookmarkEntity) : ReaderAction()

    // Auto-scroll
    data object ShowAutoScrollSheet : ReaderAction()
    data object HideAutoScrollSheet : ReaderAction()
    data class StartAutoScroll(val speed: Float) : ReaderAction()
    data object StopAutoScroll : ReaderAction()
    data object ToggleAutoScrollPause : ReaderAction()
    data class SetAutoScrollSpeed(val speed: Float) : ReaderAction()

    // Attachments
    data class OpenAttachment(val attachment: AttachmentItem) : ReaderAction()
    data class DownloadAttachment(val attachment: AttachmentItem) : ReaderAction()

    // Favourite actions
    data object ShowRemoveFavoriteDialog : ReaderAction()
    data object HideRemoveFavoriteDialog : ReaderAction()
    data object ConfirmRemoveFavorite : ReaderAction()
    data object AddToFavorite : ReaderAction()

    // Save with picker
    data object SaveDocumentWithPicker : ReaderAction()

    // Highlights
    data class TextSelectionChanged(val selection: TextSelection?) : ReaderAction()
    /** Opens the colour picker for the current selection. */
    data object StartHighlight : ReaderAction()
    /** Highlights the current selection straight away, from the selection action bar. */
    data class HighlightSelection(val color: Int) : ReaderAction()
    /** Highlights the current selection (or uses captured selection) and immediately opens the note editor. */
    data class HighlightAndAddNote(val color: Int) : ReaderAction()
    /** Creates a highlight from the current selection, or recolours the one being edited. */
    data class ApplyHighlightColor(val color: Int) : ReaderAction()
    data class HighlightTapped(val highlight: TappedHighlight) : ReaderAction()
    data class DeleteHighlight(val highlightId: Long) : ReaderAction()
    data class SetHighlightLabel(val highlightId: Long, val label: String?) : ReaderAction()
    data class SetHighlightNote(val highlightId: Long, val note: String?) : ReaderAction()
    /** Add a text and/or image note at normalized page coordinates (0..1). */
    data class AddStickyNote(
        val pageNumber: Int,
        val text: String,
        val x: Float,
        val y: Float,
        val imagePath: String? = null
    ) : ReaderAction()
    data class EditStickyNote(
        val noteId: Long,
        val text: String,
        val imagePath: String? = null
    ) : ReaderAction()
    data class DeleteStickyNote(val noteId: Long) : ReaderAction()
    data class StickyNoteTapped(val noteId: Long) : ReaderAction()
    data object CloseStickyNoteViewer : ReaderAction()
    data class SetPointerShapes(val shapes: List<TeacherPointerShape>) : ReaderAction()
    data object DismissHighlightPicker : ReaderAction()
    data class GoToHighlight(val highlightId: Long) : ReaderAction()
    data class ShowHighlightsSheet(val query: String = "") : ReaderAction()
    data object HideHighlightsSheet : ReaderAction()
    data object NextHighlight : ReaderAction()
    data object PreviousHighlight : ReaderAction()
    data object HideHighlightNav : ReaderAction()
    data object ShowBakeHighlightsDialog : ReaderAction()
    data object HideBakeHighlightsDialog : ReaderAction()
    data object ConfirmBakeHighlights : ReaderAction()
    data object ConfirmBakeAnnotationsInPlace : ReaderAction()

    /** Write a copy of a password protected document with the encryption removed. */
    data object SaveDecryptedCopy : ReaderAction()

    // Signing
    /** Open the app's signature sheet. */
    data object StartSigning : ReaderAction()

    data object HideSignatureSheet : ReaderAction()

    /** Place a signature the user kept earlier. */
    data class PlaceSavedSignature(val id: String) : ReaderAction()

    data class DeleteSavedSignature(val id: String) : ReaderAction()

    /** Throw away placements that have not been written into the file. */
    data object DiscardSignatures : ReaderAction()

    /** Remove a single placement. */
    data class RemovePlacedSignature(val id: Long) : ReaderAction()

    /** Jump to the page a placement sits on. */
    data class GoToPlacedSignature(val pageIndex: Int) : ReaderAction()

    /** Write a copy carrying the placed signatures. */
    data object SaveSignedCopy : ReaderAction()

    /** Ask before writing the placed signatures into the document itself. */
    data object ConfirmSaveSignedInPlace : ReaderAction()

    data object DismissSignSaveConfirm : ReaderAction()

    /** Write the placed signatures back into the document itself. */
    data object SaveSignedInPlace : ReaderAction()
}

/** Tools available in Teacher Drawing Mode. */
enum class TeacherDrawTool {
    HAND,
    PEN,
    ARROW,
    RECTANGLE,
    CIRCLE,
    ERASER,
    LASER,
    LINE,
    TEXT
}

enum class PointerShapeType {
    ARROW,
    RECTANGLE,
    CIRCLE,
    LINE,
    TEXT
}

data class TeacherPointerShape(
    val id: Long = System.nanoTime(),
    val pageNumber: Int,
    val type: PointerShapeType,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val color: Int,
    val strokeWidthDp: Float = 4f,
    /** Only used by [PointerShapeType.TEXT]; the typed annotation. */
    val text: String = ""
)

/** Normalized point (0..1 relative to canvas dimensions). */
data class DrawPoint(
    val x: Float,
    val y: Float
)

/** Undo/redo unit for persisted ink strokes on a page. */
sealed class InkUndoOp {
    data class Added(val stroke: InkDrawing) : InkUndoOp()
    data class Removed(val strokes: List<InkDrawing>) : InkUndoOp()
}

/** High-contrast classroom ink palette for TV / projector mirroring. */
object TeacherDrawColors {
    const val RED: Int = 0xFFFF3B30.toInt()
    const val BLUE: Int = 0xFF2979FF.toInt()
    const val GREEN: Int = 0xFF00C853.toInt()
    const val YELLOW: Int = 0xFFFFD600.toInt()

    val ALL: List<Int> = listOf(RED, BLUE, GREEN, YELLOW)
}

