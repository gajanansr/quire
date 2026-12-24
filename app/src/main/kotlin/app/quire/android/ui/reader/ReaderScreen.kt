package app.quire.android.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import app.quire.android.R
import app.quire.android.ui.bookmarks.Dot
import app.quire.android.ui.common.IconAction
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.ProgressLine
import app.quire.android.ui.common.RowLine
import app.quire.android.ui.common.floating
import app.quire.android.ui.common.pressable
import app.quire.android.ui.theme.QuireThemeName
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import app.quire.core.reading.Selection
import app.quire.core.reading.SelectionEdge
import app.quire.core.reading.TextAnchor
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.DrawableRes
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.theme.HighlightColour
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireHighlights
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import app.quire.core.paginate.Measure
import app.quire.core.paginate.BlockStyles
import app.quire.core.paginate.ChapterOpening
import app.quire.core.paginate.Indentation
import app.quire.core.paginate.trailingSpacingPx
import app.quire.core.paginate.spacingAbovePx
import app.quire.core.model.ContentBlock

/**
 * The Reader.
 *
 * The page itself is the whole screen; chrome appears only on a centre tap and
 * disappears again. The handoff's phrase for this part of the loop is "disappear",
 * and every decision here follows from that — no persistent bars, no progress
 * overlay, and nothing from the habit system on top of the text.
 */
@Composable
fun ReaderScreen(
    state: ReaderState,
    onTap: () -> Unit,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onBack: () -> Unit,
    onOpenContents: () -> Unit,
    onOpenTypography: () -> Unit,
    onBookmark: () -> Unit,
    onSharePage: () -> Unit,
    /** Turning past the last page, or saying so: the book is done. */
    onFinish: () -> Unit,
    /** Whether the page in view is already saved, which fills the bookmark in. */
    pageSaved: Boolean = false,
    onSelectionStart: (TextAnchor) -> Unit = {},
    onSelectionExtend: (TextAnchor) -> Unit = {},
    /** A tap while a passage is chosen: the anchor decides whether it survives. */
    onSelectionTap: (TextAnchor?) -> Unit = {},
    onHandleGrab: (SelectionEdge) -> Unit = {},
    onHandleMove: (TextAnchor) -> Unit = {},
    onHandleRelease: () -> Unit = {},
    /** Marks the chosen passage, in the colour the reader last used. */
    onHighlight: (HighlightColour) -> Unit = {},
    onCopySelection: () -> Unit = {},
    /** Write something of your own about the chosen passage. */
    onNoteSelection: () -> Unit = {},
    /**
     * Everything that hands the passage to another app — Share, Translate, Dictionary.
     *
     * Behind one control because only these three can be missing, which is what keeps
     * the bar exactly three buttons wide on every phone. See [SelectionMenu].
     */
    onMoreSelection: () -> Unit = {},
    /** Read or write the note on a mark the reader has already made. */
    onHighlightNote: (Long) -> Unit = {},
    /**
     * A tap that landed on a saved highlight, or null for one that did not.
     *
     * One callback for opening the options and for closing them, because a tap is one
     * gesture: while they are open, a tap on another mark moves to it and a tap
     * anywhere else dismisses.
     */
    onHighlightTap: (Long?) -> Unit = {},
    onHighlightRecolour: (Long, HighlightColour) -> Unit = { _, _ -> },
    onHighlightRemove: (Long) -> Unit = {},
    /** Reports the size of the text column, which is what pagination must measure. */
    onContentSize: (IntSize) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    val density = LocalDensity.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    // Where every drawn word is, rebuilt for each page. Keyed on the page *itself*,
    // not on its number: a typography change re-pages and lands the reader on the
    // same index more often than not — always on a chapter's first page. Keyed on the
    // index alone the map was reused, and blocks that had fallen off the page kept
    // their old rows. A press low on the page could then resolve into a block that
    // was no longer on screen, light up, and save a highlight against text the reader
    // never touched.
    val page = state.currentPage
    val textMap = remember(state.chapterIndex, state.pageIndex, page) { PageTextMap() }
    val selecting = state.hasSelection
    val handleRadiusPx = with(density) { HANDLE_RADIUS.toPx() }

    // Where the two ends of the live passage are on screen. Recomputed when the
    // selection moves *or* when the page finishes laying itself out — without the
    // revision key the first frame of a selection would draw no handles at all.
    val carets = remember(state.selection, textMap.revision) {
        state.selection?.let {
            SelectionCarets(
                start = textMap.caretAt(it.start, SelectionEdge.START),
                end = textMap.caretAt(it.end, SelectionEdge.END),
            )
        }
    }

    // Read inside the gesture handlers rather than captured, so a pointer input that
    // is not being torn down still sees the current answer.
    val liveCarets by rememberUpdatedState(carets)
    val liveSelecting by rememberUpdatedState(selecting)
    // Read inside the tap handler for the same reason the carets are: the pointer
    // input is keyed on the page, not on the reader's marks, so a highlight made
    // without turning a page would otherwise be untappable until the next one.
    val liveHighlights by rememberUpdatedState(state.highlights)
    val liveEditing by rememberUpdatedState(state.editingHighlightId != null)
    // Set for as long as a handle is held. The long-press detector stands down while
    // it is: a handle drag is not a new selection, and starting one would throw away
    // the passage the reader is in the middle of adjusting.
    val holding = remember { mutableStateOf<SelectionEdge?>(null) }
    // The two halves of telling a long press apart from a drag, one for each order
    // the two can happen in.
    //
    // [sweeping]: the press got there first, by being held past its timeout. The drag
    // loop stands down — a sweep that starts on the right edge and runs down the page
    // is a selection, and without this it would extend the passage *and* dim the
    // screen at once.
    //
    // [dragging]: the drag got there first, by moving past touch slop. The long press
    // stands down. It has to be told: `awaitLongPressOrCancellation` has **no slop
    // check** — disassembling foundation 1.12.1 shows it watching only consumption,
    // out-of-bounds and pointer-up — so its timer runs out under a moving finger like
    // any other. A slow page-turn swipe held past 500ms would otherwise pop a
    // selection under the thumb mid-swipe and swallow the page turn.
    val sweeping = remember { mutableStateOf(false) }
    val dragging = remember { mutableStateOf(false) }

    // Session brightness, and the level bar that shows it. Deliberately *not* stored,
    // because a brightness chosen in a dark room is the wrong one to restore in
    // daylight and the reader cannot see the gesture that would fix it — see
    // ScreenBrightness.
    //
    // Plain `remember`, and `rememberSaveable` would be actively wrong. A rotation
    // destroys this activity, `QuireRoot` holds the open book in a plain `remember`,
    // so the reader comes back to the Library and this composable never runs to
    // consume the saved value. An unconsumed entry is re-saved on every save after
    // that, and the *next* book they open would inherit a level set in another room
    // hours earlier: exactly the failure this design exists to avoid.
    var brightness by remember { mutableFloatStateOf(ScreenBrightness.FOLLOW_SYSTEM) }
    var brightnessShown by remember { mutableStateOf(false) }
    var brightnessHeld by remember { mutableStateOf(false) }
    var pageSize by remember { mutableStateOf(IntSize.Zero) }

    ReaderBrightness(brightness)

    LaunchedEffect(brightnessHeld, brightness) {
        if (brightnessShown && !brightnessHeld) {
            delay(BRIGHTNESS_LINGER_MS)
            brightnessShown = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.readerBg)
            .onSizeChanged { pageSize = it }
            // This Box is the surface that catches every touch, so its own top-left
            // is the origin everything about the page has to be stated against. The
            // Reader need not start at the root — the whole app used to sit inside a
            // statusBarsPadding — and the blocks register where they are in the
            // *root*. Left unreconciled, a long press selected a word a status bar
            // higher than the finger. See PageTextMap.origin.
            .onGloballyPositioned { textMap.origin = it.positionInRoot() }
            // Outermost, so it sees a touch last — and last is where it has to be,
            // because it is the one detector that cannot judge for itself. Its timer
            // is wall-clock: it will fire under a finger that has been sweeping across
            // the page for half a second. The drag loop below consumes once it has
            // classified, which cancels this, and [dragging] says the same thing a
            // second way in case an ordering surprise gets past the consumption.
            .pointerInput(state.chapterIndex, state.pageIndex, page) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        if (holding.value != null || dragging.value) {
                            return@detectDragGesturesAfterLongPress
                        }
                        sweeping.value = true
                        textMap.anchorAt(offset)?.let {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectionStart(it)
                        }
                    },
                    // Gated on `sweeping` rather than on the guards above: when the
                    // press was refused there is no passage this drag may touch, and
                    // extending on it would grow whatever selection happened to be
                    // left over from before.
                    onDrag = { change, _ ->
                        if (!sweeping.value || holding.value != null) {
                            return@detectDragGesturesAfterLongPress
                        }
                        textMap.anchorAt(change.position)?.let(onSelectionExtend)
                    },
                    onDragEnd = { sweeping.value = false },
                    onDragCancel = { sweeping.value = false },
                )
            }
            // Tap, page turn and brightness in one loop, because they are one
            // decision. Three detectors each guessing on their own is how a reader
            // ends up two pages further on when they meant to dim the screen.
            .pointerInput(state.chapterIndex, state.pageIndex, page) {
                val slop = viewConfiguration.touchSlop
                val longPress = viewConfiguration.longPressTimeoutMillis
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    var dx = 0f
                    var dy = 0f
                    var lastY = down.position.y
                    // Null until the finger has travelled far enough to mean
                    // something. Decided once and then held: re-deciding every frame
                    // makes a diagonal drag flicker between turning and dimming.
                    // DragIntent.NONE is a decision too — "this drag means nothing" —
                    // and is not the same as not having decided yet.
                    var intent: DragIntent? = null
                    var lifted = down

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break
                            // A handle took this gesture. It is innermost and
                            // consumes, so this is how the page hears about it.
                            if (change.isConsumed) return@awaitEachGesture
                            lifted = change
                            if (!change.pressed) break

                            dx += change.positionChange().x
                            dy += change.positionChange().y

                            if (intent == null && max(abs(dx), abs(dy)) >= slop) {
                                // The long press got there first, which it can only
                                // have done by being held past its timeout. This
                                // finger is choosing words, not turning a page.
                                if (sweeping.value) return@awaitEachGesture
                                intent = ReaderGestures.intentOf(
                                    down.position.x, size.width.toFloat(), dx, dy, slop,
                                )
                                dragging.value = true
                                if (intent == DragIntent.BRIGHTNESS) {
                                    // Seeded from the system on the very first drag,
                                    // so the screen moves from where it already is
                                    // instead of from an invented starting point.
                                    if (brightness == ScreenBrightness.FOLLOW_SYSTEM) {
                                        brightness = context.systemBrightnessSeed()
                                    }
                                    brightnessHeld = true
                                    brightnessShown = true
                                    lastY = change.position.y
                                }
                            }

                            if (intent == DragIntent.BRIGHTNESS) {
                                brightness = ScreenBrightness.dragged(
                                    current = brightness,
                                    dragPx = change.position.y - lastY,
                                    trackPx = size.height.toFloat(),
                                )
                                lastY = change.position.y
                            }

                            // Once this gesture is a drag it is not also a long press,
                            // and consuming is the only way to say so — the long-press
                            // detector has no slop check and would otherwise fire
                            // under a finger that has been swiping for half a second.
                            // Every classification consumes, DragIntent.NONE included:
                            // a drag that means nothing still is not a long press.
                            if (intent != null) change.consume()
                        }
                    } finally {
                        // Not the last statements of the block: a repagination while
                        // the finger is down changes this pointer input's keys, which
                        // resets it by throwing through here. Left unhandled that
                        // pinned the level bar on screen for the rest of the session.
                        dragging.value = false
                        if (intent == DragIntent.BRIGHTNESS) brightnessHeld = false
                    }

                    when {
                        // A page turn while a passage is chosen would take the page
                        // out from under it.
                        intent == DragIntent.PAGE_TURN && !liveSelecting ->
                            when (ReaderGestures.turnFor(dx, SWIPE_THRESHOLD)) {
                                PageTurn.NEXT -> onNextPage()
                                PageTurn.PREVIOUS -> onPreviousPage()
                                PageTurn.NONE -> Unit
                            }

                        // A tap: no drag decided, and the finger was not held long
                        // enough for the long press to have taken it.
                        intent == null &&
                            lifted.uptimeMillis - down.uptimeMillis < longPress -> {
                            if (liveSelecting) {
                                onSelectionTap(textMap.anchorAt(down.position))
                            } else {
                                val on = Highlights.at(
                                    liveHighlights, textMap.anchorAt(down.position),
                                )
                                when {
                                    // A mark is asked about before the page is turned,
                                    // and that order is the whole of it: the tap zones
                                    // are the outer quarters, so a highlight sitting in
                                    // one of them could never be opened otherwise.
                                    on != null -> onHighlightTap(on.id)
                                    // Options are open and the tap missed every mark:
                                    // dismiss, rather than turning the page out from
                                    // under the row of swatches.
                                    liveEditing -> onHighlightTap(null)
                                    else -> when (
                                        ReaderGestures.tapZone(
                                            down.position.x, size.width.toFloat(),
                                        )
                                    ) {
                                        TapZone.PREVIOUS -> onPreviousPage()
                                        TapZone.NEXT -> onNextPage()
                                        TapZone.CHROME -> onTap()
                                    }
                                }
                            }
                        }

                        else -> Unit
                    }
                }
            }
            // Innermost, so a press near a handle is seen here first and consumed
            // before anything above can read it as a tap or a page turn. This is the
            // whole of the disambiguation between grabbing a handle and everything
            // else — it is not a question of thresholds.
            .pointerInput(state.chapterIndex, state.pageIndex, page) {
                awaitEachGesture {
                    // Unconsumed only: the action bar is a child and so is deeper
                    // still, and it consumes its own press. Where it overlaps a
                    // handle's grab area, the button the reader can see wins.
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val found = liveCarets ?: return@awaitEachGesture
                    val edge = SelectionHandles.grabbed(
                        down.position, found.start, found.end, handleRadiusPx,
                    ) ?: return@awaitEachGesture

                    down.consume()
                    holding.value = edge
                    onHandleGrab(edge)

                    // The finger keeps the grip it took. Resolving the raw touch
                    // point would put the caret wherever the thumb is — a line below
                    // the text it is adjusting, since the handle hangs beneath it.
                    val caret = if (edge == SelectionEdge.START) found.start else found.end
                    val grip = down.position - Offset(
                        caret?.x ?: down.position.x,
                        caret?.let { (it.top + it.bottom) / 2f } ?: down.position.y,
                    )

                    var last: TextAnchor? = null
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break
                            change.consume()
                            if (!change.pressed) break

                            val at = textMap.anchorAt(change.position - grip) ?: continue
                            if (at == last) continue
                            last = at
                            // The only "which character am I on" signal there is
                            // without a magnifier, and the one Android itself gives.
                            // A tick per character is what makes a handle feel
                            // attached to the text rather than to the finger.
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onHandleMove(at)
                        }
                    } finally {
                        // Must be a finally. This pointer input is reset when its keys
                        // change — a repagination while a handle is held does it — and
                        // that throws straight through the loop. Leaving `holding` set
                        // would disable long-press selection for the rest of the
                        // session, silently and with nothing to point at.
                        holding.value = null
                        onHandleRelease()
                    }
                }
            },
    ) {
        if (state.loading) OpeningBook()

        PageContent(
            state = state,
            textMap = textMap,
            onContentSize = onContentSize,
            modifier = Modifier.fillMaxSize().turning(state),
        )

        if (selecting && carets != null) {
            SelectionHandleOverlay(carets, handleRadiusPx, colors.accent)
        }

        if (selecting) {
            // Above the passage when the passage is low on the page. A bar pinned to
            // the bottom sits on the words it is offering to copy, which is the one
            // place it must never be.
            val top = SelectionActionBar.prefersTop(
                // A passage whose far end is not on this page runs off the foot of
                // it, so it reaches as low as a passage can reach.
                selectionBottomPx = when {
                    carets?.end != null -> carets.end.bottom
                    carets?.start != null -> pageSize.height.toFloat()
                    else -> 0f
                },
                viewportHeightPx = pageSize.height.toFloat(),
            )
            SelectionActions(
                onHighlight = { onHighlight(state.highlightColour) },
                onNote = onNoteSelection,
                onCopy = onCopySelection,
                onMore = onMoreSelection,
                atTop = top,
                modifier = Modifier.align(
                    if (top) Alignment.TopCenter else Alignment.BottomCenter,
                ),
            )
        }

        // The options for a mark the reader tapped. Never at the same time as the
        // selection bar — a live selection closes them — so the two can share the
        // foot of the page without ever stacking.
        val editing = state.editingHighlight
        if (editing != null && !selecting) {
            // Off the mark's own end, the way the action bar works off the selection's:
            // a bar pinned to the bottom sits on the words it is offering to recolour.
            val caret = remember(editing.span, textMap.revision) {
                textMap.caretAt(editing.span.end, SelectionEdge.END)
            }
            val top = SelectionActionBar.prefersTop(
                // A mark whose end is on a later page runs off the foot of this one,
                // so it reaches as low as a mark can reach.
                selectionBottomPx = caret?.bottom ?: pageSize.height.toFloat(),
                viewportHeightPx = pageSize.height.toFloat(),
            )
            HighlightOptions(
                current = editing.colour,
                hasNote = editing.hasNote,
                onNote = { onHighlightNote(editing.id) },
                onChoose = { onHighlightRecolour(editing.id, it) },
                onRemove = { onHighlightRemove(editing.id) },
                atTop = top,
                modifier = Modifier.align(
                    if (top) Alignment.TopCenter else Alignment.BottomCenter,
                ),
            )
        }

        AnimatedVisibility(
            visible = brightnessShown,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            BrightnessLevel(level = brightness)
        }

        AnimatedVisibility(
            visible = state.chromeVisible && !selecting && editing == null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            TopBar(state, pageSaved, onBack, onBookmark)
        }

        AnimatedVisibility(
            visible = state.chromeVisible && !selecting && editing == null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            BottomBar(
                state = state,
                onOpenContents = onOpenContents,
                onOpenTypography = onOpenTypography,
                onSharePage = onSharePage,
                onFinish = onFinish,
            )
        }

        // The end of the book, said on the page itself. Only where there is empty
        // paper to say it on: a last page that is full keeps its last line, and
        // turning past it finishes the book just the same.
        val textFoot = remember(textMap, textMap.revision) { textMap.foot() }
        val roomAtFoot = with(density) { 150.dp.toPx() }
        AnimatedVisibility(
            visible = state.atBookEnd && !state.loading && !state.chromeVisible &&
                !selecting && editing == null &&
                textFoot != null && pageSize.height - textFoot > roomAtFoot,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Box(Modifier.navigationBarsPadding().padding(horizontal = 26.dp, vertical = 28.dp)) {
                PrimaryButton(QuireStrings.FINISH_BOOK, onFinish)
            }
        }
    }
}

private const val SWIPE_THRESHOLD = 80f

/**
 * The drawn radius of a selection handle.
 *
 * The *touch* target is much larger — see [SelectionHandles] — because the drawing is
 * the affordance and the grabbable area is what has to fit a thumb. A control drawn
 * and hit-tested at the same 10dp is one nobody can hit, and a reader's conclusion is
 * that the handles do not work rather than that they missed.
 */
private val HANDLE_RADIUS = 10.dp

/** How long the brightness bar stays after the finger lifts. */
private const val BRIGHTNESS_LINGER_MS = 800L

/** Where the two ends of the live passage are, on the page currently drawn. */
data class SelectionCarets(val start: CaretRect?, val end: CaretRect?)

/**
 * The two grabbable ends of the chosen passage.
 *
 * Drawn over the text rather than in it, so nothing here changes a metric and nothing
 * here can move a line break — which is what keeps `MeasureMatchesRenderTest` true
 * while the reader has a selection open.
 *
 * A null caret means that end is on a block this page does not draw. It is simply not
 * drawn: a passage can run off the foot of a page, and a handle parked in the margin
 * would be a lie about where the passage stops.
 */
@Composable
private fun SelectionHandleOverlay(
    carets: SelectionCarets,
    radiusPx: Float,
    color: Color,
) {
    Canvas(Modifier.fillMaxSize()) {
        listOfNotNull(
            carets.start?.let { SelectionEdge.START to it },
            carets.end?.let { SelectionEdge.END to it },
        ).forEach { (edge, caret) ->
            // The caret bar itself. Without it the teardrop hangs under the line with
            // nothing saying which character it is actually holding.
            drawRect(
                color = color,
                topLeft = Offset(caret.x - CARET_WIDTH_PX / 2f, caret.top),
                size = Size(CARET_WIDTH_PX, caret.height),
            )

            val centre = SelectionHandles.centreOf(caret, edge, radiusPx)
            drawCircle(color = color, radius = radiusPx, center = centre)
            // The square corner that points back at the caret, which is what turns a
            // circle into the teardrop every Android reader recognises — and which
            // says, without a label, which end of the passage this handle is.
            drawRect(
                color = color,
                topLeft = Offset(
                    x = if (edge == SelectionEdge.START) caret.x - radiusPx else caret.x,
                    y = caret.bottom,
                ),
                size = Size(radiusPx, radiusPx),
            )
        }
    }
}

private const val CARET_WIDTH_PX = 4f

/**
 * How bright the screen is, while the reader is changing it.
 *
 * A level that fills, and nothing that outlives the gesture. The sun sits on the filled
 * part so it stays legible at the floor — feedback that disappears as the screen dims
 * is feedback exactly when it is needed.
 */
@Composable
private fun BrightnessLevel(level: Float) {
    val colors = Quire.colors
    val shown = level.coerceIn(ScreenBrightness.FLOOR, ScreenBrightness.CEILING)
    Box(
        modifier = Modifier
            // Inboard of the strip the thumb is on, or the thumb covers the only
            // feedback the gesture has.
            .padding(end = 40.dp)
            .floating(QuireShapes.button)
            .size(width = 52.dp, height = 220.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(Modifier.fillMaxHeight(shown).fillMaxWidth().background(colors.accent))
        QuireIcon(
            QuireIcons.Light, contentDescription = null,
            tint = if (shown > 0.16f) colors.buttonText else colors.ink,
            size = QuireIcons.Size.Large, modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}

/** The moment before the first page is laid out. Usually too short to read. */
@Composable
private fun OpeningBook() {
    val colors = Quire.colors
    // Held back, so that a book that opens in a blink opens onto its page and not onto
    // a flash of a message about opening it.
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(450); slow = true }
    AnimatedVisibility(slow, enter = fadeIn(), exit = fadeOut()) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            QuireIcon(R.drawable.quire_mark, contentDescription = null, tint = colors.border, size = QuireIcons.Size.Hero)
            Text("Finding your page", color = colors.muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * A page arriving from the side it was turned from.
 *
 * Short, and only for a turn: changing the type size also moves the reader to a page
 * that starts somewhere else, and that must not look like one. Drawn rather than laid
 * out — `translate` inside `drawWithContent` — because the words report where they are
 * for selection, and a layout that slid would report the wrong place for every one.
 *
 * Never on E-ink. A panel that takes half a second to change a pixel turns a slide into
 * a smear.
 */
@Composable
private fun Modifier.turning(state: ReaderState): Modifier {
    if (Quire.theme == QuireThemeName.EINK) return this
    val here = state.position
    val layout = state.windowLayout
    val last = remember { object { var at = here; var laidOut = layout; var seen = false } }
    val from = remember(here, layout) {
        val moved = compareValuesBy(
            here, last.at, { it.chapterIndex }, { it.blockIndex }, { it.charOffset },
        )
        val turned = last.seen && last.laidOut == layout && moved != 0
        last.at = here
        last.laidOut = layout
        last.seen = state.currentPage != null
        if (turned) moved.coerceIn(-1, 1).toFloat() else 0f
    }
    val slide = remember(here, layout) { Animatable(from) }
    LaunchedEffect(slide) { slide.animateTo(0f, tween(200, easing = LinearOutSlowInEasing)) }
    return this
        .graphicsLayer { alpha = 1f - abs(slide.value) * 0.85f }
        .drawWithContent {
            translate(left = slide.value * 34.dp.toPx()) { this@drawWithContent.drawContent() }
        }
}

@Composable
private fun PageContent(
    state: ReaderState,
    textMap: PageTextMap,
    onContentSize: (IntSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    val density = LocalDensity.current
    val chapter = state.chapter
    val page = state.currentPage

    // The padding lives here and the size is reported from inside it, so the box
    // pagination measures is by construction the box the text renders into. Keeping
    // them as two separate declarations invites them to drift apart, and the symptom
    // — a clipped last line — looks like lost text rather than a layout mismatch.
    // The column is capped and centred rather than filling the screen. Past about
    // 66 characters the eye loses its way back to the start of the next line; on a
    // phone this never binds, on a tablet or in landscape it is the difference
    // between a page and a spreadsheet. Capped here, where the size is reported, so
    // pagination measures the column the text is actually set in.
    BoxWithConstraints(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp)
            .padding(top = 26.dp, bottom = 40.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
    val availablePx = with(density) { maxWidth.toPx() }
    val constraintsHeightPx = with(density) { maxHeight.toPx() }
    val columnPx = Measure.widthPx(
        availablePx,
        state.preferences.toSettings(with(density) { 1.sp.toPx() }),
    )

    Column(
        modifier = Modifier
            .width(with(density) { columnPx.toDp() })
            // Must fill the height, or onSizeChanged reports the height of whatever
            // is currently drawn rather than the page's. That reading feeds straight
            // back into pagination as the viewport, and the two collapse together:
            // less content gives a smaller page, which fits less content.
            .fillMaxHeight()
            .onSizeChanged(onContentSize),
    ) {
        // The chapter label only heads its first page; repeating it on every page
        // would be the running header the reflow pipeline works to remove. It is
        // also skipped when the chapter's own first heading already says it.
        if (state.showsChapterHeader) {
            // A chapter opens low on the page. That drop is what tells a reader at
            // a glance that one thing has ended and another has begun, and it is
            // the oldest signal in book design.
            //
            // Quire's mark stands at the foot of that drop, the way a printer's
            // ornament does. Inside the space the paginator has already budgeted and
            // not in addition to it, or the page would lose its last line to it.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { ChapterOpening.sinkPx(constraintsHeightPx).toDp() })
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                QuireIcon(
                    R.drawable.quire_mark, contentDescription = null,
                    tint = colors.accent, size = 30.dp,
                )
            }
            Text(
                // The same expression the "does the chapter already say this?" check
                // compares against, so the two cannot drift into disagreeing.
                text = state.chapterLabel,
                color = colors.muted,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.fillMaxWidth(),
            )
            chapter?.title?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = it,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(30.dp))
        }

        if (chapter == null || page == null) return@Column

        // Spacing above each block and none after the last, mirroring exactly what
        // the paginator budgeted. A fixed gap drawn after every block — including
        // the last — is space the page was never laid out for, and it pushes the
        // final line off the bottom.
        val settings = state.preferences.toSettings(with(density) { 1.sp.toPx() })
        // Found once for the page, not once per block drawn on it. The search stops at
        // the chapter's first paragraph, so it is usually a step or two — but a chapter
        // with no paragraph at all (a plates section, a reflow that produced only
        // headings) walks every block, and asking per slice did that on every frame.
        val openingIndex = ChapterOpening.openingIndex(chapter.blocks)
        page.slices.forEachIndexed { position, slice ->
            val block = chapter.blocks.getOrNull(slice.blockIndex) ?: return@forEachIndexed
            // The chapter's cached text, not block.plainText: this runs for every
            // visible block on every recomposition.
            val text = chapter.blockTexts.getOrNull(slice.blockIndex)
                ?: return@forEachIndexed

            val above = spacingAbovePx(block, settings, isFirstOnPage = position == 0)
            if (above > 0f) Spacer(Modifier.height(with(density) { above.toDp() }))

            if (slice.length == 0) {
                if (block is ContentBlock.PageBreak) Spacer(Modifier.height(8.dp))
                return@forEachIndexed
            }
            val portion = text.substring(
                slice.startChar.coerceIn(0, text.length),
                slice.endChar.coerceIn(0, text.length),
            )
            BlockText(
                block = block,
                text = portion,
                state = state,
                indented = Indentation.shouldIndent(
                    chapter.blocks, slice.blockIndex, slice.startChar,
                ),
                opensChapter = ChapterOpening.opensChapter(
                    openingIndex, slice.blockIndex, slice.startChar,
                ),
                // Marks are cut to this slice here, where both the span and the
                // slice are in hand. A highlight stated in chapter coordinates and
                // drawn against a page's own indices lands on the wrong words.
                marks = marksFor(state, slice.blockIndex, slice.startChar, slice.endChar),
                textMap = textMap,
                blockIndex = slice.blockIndex,
                sliceStart = slice.startChar,
            )

            val below = trailingSpacingPx(block, settings)
            if (below > 0f) Spacer(Modifier.height(with(density) { below.toDp() }))
        }
    }
    }
}

@Composable
private fun BlockText(
    block: ContentBlock,
    text: String,
    state: ReaderState,
    indented: Boolean,
    opensChapter: Boolean,
    marks: List<ReaderMark>,
    textMap: PageTextMap,
    blockIndex: Int,
    sliceStart: Int,
) {
    val colors = Quire.colors
    val density = LocalDensity.current
    val prefs = state.preferences

    // Asked for, not restated. Every place this was described separately from the
    // paginator, the two drifted and the page lost its last line.
    val settings = prefs.toSettings(with(density) { 1.sp.toPx() })
    val blockStyle = BlockStyles.of(block, settings)
        .copy(openingInitial = opensChapter)
        .let {
            if (indented) {
                it.copy(firstLineIndentPx = BlockStyles.firstLineIndentPx(settings))
            } else {
                it
            }
        }
    val style = readerTextStyle(blockStyle, prefs.font.family(), density)

    // Compose's own layout of this block, kept so a touch can be resolved to a
    // character. Nothing else can answer that question, and re-deriving it from font
    // metrics would be a second description of a line that already exists.
    var layout by remember(text, style) { mutableStateOf<TextLayoutResult?>(null) }
    var topLeft by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    fun register() {
        val result = layout ?: return
        textMap.put(
            PageTextMap.Entry(
                blockIndex = blockIndex,
                sliceStart = sliceStart,
                topLeft = topLeft,
                size = size,
                layout = result,
            ),
        )
    }

    Text(
        // The same annotated text the paginator measured, initial and all. A mark is
        // a background and a text colour, both of which are paint rather than layout
        // and so cannot move a line break — MeasureMatchesRenderTest keeps that true.
        // The block's own colour is the *unmarked* one: a quotation stays muted, and
        // the run inside it that the reader marked comes back to full ink.
        text = readerText(text, blockStyle, marks),
        color = if (block is ContentBlock.BlockQuote) colors.muted else colors.ink,
        style = style,
        onTextLayout = { layout = it; register() },
        modifier = Modifier
            .padding(start = with(density) { blockStyle.indentPx.toDp() })
            .onGloballyPositioned { coordinates ->
                topLeft = coordinates.positionInRoot()
                size = coordinates.size
                register()
            },
    )
}

/**
 * The marks to paint behind one slice of one block: saved highlights first, the live
 * selection over them.
 *
 * Saved highlights and a selection are the same shape — both are spans in chapter
 * coordinates — so both go through the same arithmetic and neither can drift from the
 * other. Only the colour differs: a saved mark wears the reader's choice, resolved
 * against the theme in force at the moment it is drawn rather than at the moment it
 * was made.
 */
@Composable
private fun marksFor(
    state: ReaderState,
    blockIndex: Int,
    sliceStart: Int,
    sliceEnd: Int,
): List<ReaderMark> {
    val colors = Quire.colors
    val theme = Quire.theme
    val saved = state.highlights.mapNotNull { highlight ->
        Selection.portionOf(highlight.span, blockIndex, sliceStart, sliceEnd)
            ?.let { ReaderMark(it, QuireHighlights.tint(theme, highlight.colour), colors.ink) }
    }
    val live = state.selection
        ?.let { Selection.portionOf(it, blockIndex, sliceStart, sliceEnd) }
        ?.let { ReaderMark(it, colors.accentSoft, colors.ink) }
    return if (live == null) saved else saved + live
}

/**
 * What a reader can do with the passage they have chosen.
 *
 * Sits where the reader's tools would, and replaces them: both at once would cover the
 * page, and the reader is looking at the words, not at the controls.
 *
 * Three actions and a More, and the rule behind that division is [SelectionMenu]'s:
 * what stays in Quire is on the bar, what leaves it is behind More.
 */
@Composable
private fun SelectionActions(
    onHighlight: () -> Unit,
    onNote: () -> Unit,
    onCopy: () -> Unit,
    onMore: () -> Unit,
    atTop: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    Row(
        modifier = modifier.besideThePage(atTop).floating(QuireShapes.pill).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionMenu.PRIMARY.forEach { action ->
            BarAction(
                icon = when (action) {
                    SelectionAction.HIGHLIGHT -> QuireIcons.Highlight
                    SelectionAction.NOTE -> QuireIcons.Note
                    else -> QuireIcons.Copy
                },
                label = SelectionMenu.label(action),
                onClick = when (action) {
                    SelectionAction.HIGHLIGHT -> onHighlight
                    SelectionAction.NOTE -> onNote
                    else -> onCopy
                },
            )
        }
        Box(Modifier.width(1.dp).height(24.dp).background(colors.border))
        IconAction(QuireIcons.More, QuireStrings.MORE, onMore, size = 48.dp)
    }
}

/** Clear of the system bars, at whichever end of the page the words are not. */
private fun Modifier.besideThePage(atTop: Boolean): Modifier = this.then(
    if (atTop) Modifier.statusBarsPadding().padding(top = 18.dp)
    else Modifier.navigationBarsPadding().padding(bottom = 22.dp),
)

@Composable
private fun BarAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    val colors = Quire.colors
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressable(QuireShapes.pill, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuireIcon(icon, contentDescription = null, tint = colors.accent)
        Text(label, color = colors.ink, maxLines = 1, style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * What a reader can do with a mark they have already made.
 *
 * Shown the moment a passage is highlighted and again whenever one is tapped. The
 * colours have names, and the name of the chosen one is said under them with what it is
 * for: five dots with no words were five dots nobody could tell the meaning of.
 *
 * Choosing a colour leaves the card open. A colour is a thing people compare, and a
 * picker that dismisses on the first tap makes trying the next one a whole new gesture.
 */
@Composable
private fun HighlightOptions(
    current: HighlightColour,
    hasNote: Boolean,
    onNote: () -> Unit,
    onChoose: (HighlightColour) -> Unit,
    onRemove: () -> Unit,
    atTop: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    Column(
        modifier = modifier
            .besideThePage(atTop)
            .padding(horizontal = 12.dp)
            .widthIn(max = 420.dp)
            .floating(QuireShapes.card)
            .swallowTaps()
            .padding(top = 12.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HighlightColour.entries.forEach { colour ->
                val chosen = colour == current
                Box(
                    Modifier
                        .size(48.dp)
                        .pressable(CircleShape, role = Role.RadioButton) { onChoose(colour) }
                        .semantics { contentDescription = colour.label; selected = chosen },
                    contentAlignment = Alignment.Center,
                ) {
                    // The chosen one is larger as well as ringed, so the ring is not
                    // the only tell.
                    Dot(colour, if (chosen) 34 else 26, ring = chosen)
                }
            }
        }
        Text(
            "${current.label}, ${current.meaning}", color = colors.muted,
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
        RowLine()
        Row {
            BarAction(QuireIcons.Note, if (hasNote) QuireStrings.EDIT_NOTE else "Add a note", onNote)
            BarAction(QuireIcons.Remove, QuireStrings.REMOVE, onRemove)
        }
    }
}

/** Keeps a tap on the space between two buttons from turning the page behind them. */
private fun Modifier.swallowTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }

@Composable
private fun TopBar(
    state: ReaderState,
    pageSaved: Boolean,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
) {
    val colors = Quire.colors
    Column(Modifier.fillMaxWidth().background(colors.readerBg).swallowTaps().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(QuireIcons.Back, QuireStrings.BACK, onBack)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    state.bookTitle, color = colors.ink, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    state.chapterLabel, color = colors.muted, maxLines = 1,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            IconAction(
                QuireIcons.Bookmark,
                if (pageSaved) "Remove this page's bookmark" else QuireStrings.BOOKMARK,
                onBookmark,
                tint = if (pageSaved) colors.buttonText else colors.accent,
                background = if (pageSaved) colors.accent else Color.Transparent,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
    }
}

@Composable
private fun BottomBar(
    state: ReaderState,
    onOpenContents: () -> Unit,
    onOpenTypography: () -> Unit,
    onSharePage: () -> Unit,
    onFinish: () -> Unit,
) {
    val colors = Quire.colors
    Column(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 14.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .floating(QuireShapes.card)
            .swallowTaps()
            .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ProgressLine(state.progress.toFloat())
        // Pages counted in the book, not in the pages currently laid out: a chapter is
        // laid out a window at a time, so that number would be the size of the window.
        // "About", because `ReadingEstimates` counts characters and an estimate
        // presented as exact is worse than one honestly labelled.
        val line = state.readingLine.split(" \u00B7 ")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            line.forEach {
                Text(
                    it.replaceFirstChar(Char::uppercase), color = colors.muted,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        if (state.atBookEnd) PrimaryButton(QuireStrings.FINISH_BOOK, onFinish)
        Row(Modifier.fillMaxWidth()) {
            Tool(QuireIcons.Contents, QuireStrings.CONTENTS, onOpenContents)
            Tool(QuireIcons.Typography, QuireStrings.TYPOGRAPHY, onOpenTypography)
            Tool(QuireIcons.Share, QuireStrings.SHARE, onSharePage)
        }
    }
}

/**
 * One of the reader's tools, with its name under it.
 *
 * There were five here and none had a name. One of them was a tick that closed the
 * book, which nobody could have guessed. Three with words is quicker to use than five
 * without, and the page is behind them only while they are asked for.
 */
@Composable
private fun RowScope.Tool(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    val colors = Quire.colors
    Column(
        Modifier.weight(1f).heightIn(min = 58.dp).pressable(QuireShapes.option, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
    ) {
        QuireIcon(icon, contentDescription = null, tint = colors.accent, size = QuireIcons.Size.Large)
        Text(label, color = colors.ink, style = MaterialTheme.typography.labelSmall)
    }
}
