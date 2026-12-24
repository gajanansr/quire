package app.quire.android.ui.bookmarks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.quire.android.data.BookmarkEntity
import app.quire.android.data.BookmarkWithBook
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.ChoicePill
import app.quire.android.ui.common.EmptyState
import app.quire.android.ui.common.GroupTitle
import app.quire.android.ui.common.IconAction
import app.quire.android.ui.common.QuireCard
import app.quire.android.ui.common.QuireRow
import app.quire.android.ui.common.QuireSheet
import app.quire.android.ui.common.RowLine
import app.quire.android.ui.common.TabTitle
import app.quire.android.ui.common.pressable
import app.quire.android.ui.common.sheetRows
import app.quire.android.ui.library.BookCover
import app.quire.android.ui.note.NoteDraft
import app.quire.android.ui.theme.HighlightColour
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireHighlights
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.theme.QuireThemeName
import app.quire.android.ui.theme.highlightColourNamed
import app.quire.core.reading.TextAnchor
import app.quire.core.reading.TextSpan

/**
 * Everything the reader has marked, across the whole library.
 *
 * Each row shows the words in the colour they were marked with, because a chapter and
 * an offset mean nothing to a person scanning a list. The snippet was captured when
 * the mark was made, so it stays recognisable even if the book is later reprocessed.
 *
 * One card per book, one control per row. The row itself opens the page the mark is
 * on; everything else that can be done to it is behind the dots.
 */
@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkWithBook>,
    onOpen: (BookmarkWithBook) -> Unit,
    onShare: (BookmarkWithBook) -> Unit,
    onNote: (BookmarkWithBook) -> Unit,
    onRecolour: (Long, HighlightColour) -> Unit,
    onRemove: (BookmarkWithBook) -> Unit,
    modifier: Modifier = Modifier,
    /** Cover art by book id, for the small cover beside a book's name. */
    covers: Map<String, String?> = emptyMap(),
    /** Set when the reader came here from one book and wants only that book's marks. */
    onlyBookId: String? = null,
    onShowAllBooks: () -> Unit = {},
) {
    val colors = Quire.colors
    var colourName by rememberSaveable { mutableStateOf<String?>(null) }
    var optionsFor by remember { mutableStateOf<Long?>(null) }

    val here = if (onlyBookId == null) bookmarks
    else bookmarks.filter { it.bookmark.bookId == onlyBookId }

    if (here.isEmpty()) {
        Column(
            modifier.fillMaxSize().background(colors.bg).statusBarsPadding()
                .padding(horizontal = 20.dp).padding(top = 18.dp),
        ) {
            TabTitle(QuireStrings.BOOKMARKS)
            EmptyState(
                title = QuireStrings.NO_BOOKMARKS,
                hint = QuireStrings.NO_BOOKMARKS_HINT,
                modifier = Modifier.fillMaxSize(),
                picture = { MarkedPage() },
            )
        }
        return
    }

    val shown = MarkFilter.of(here, colourName)

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.bg),
        contentPadding = PaddingValues(
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 18.dp,
            bottom = 140.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "title") { TabTitle(QuireStrings.BOOKMARKS, Modifier.padding(horizontal = 20.dp)) }

        item(key = "colours") {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChoicePill(
                    if (onlyBookId == null) QuireStrings.ALL else "All books",
                    selected = colourName == null && onlyBookId == null, onPage = true,
                    onClick = { colourName = null; if (onlyBookId != null) onShowAllBooks() },
                )
                HighlightColour.entries.forEach { colour ->
                    ChoicePill(
                        colour.label, selected = colour.name == colourName, onPage = true,
                        onClick = { colourName = if (colourName == colour.name) null else colour.name },
                        leading = { Dot(colour, 12) },
                    )
                }
            }
        }

        if (shown.isEmpty()) {
            item(key = "none") {
                Text(
                    QuireStrings.NONE_IN_COLOUR, color = colors.muted,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
                )
            }
        }

        // One item per book rather than one per mark, because a card is one shape. A
        // reader with hundreds of marks in one book pays for them when they scroll to
        // it, and text rows are cheap.
        items(BookmarkGroups.of(shown), key = { "book-${it.bookId}" }) { group ->
            Column(
                Modifier.animateItem().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookCover(
                        group.bookId, group.bookTitle, covers[group.bookId],
                        Modifier.size(width = 26.dp, height = 38.dp), lettered = false,
                    )
                    GroupTitle(group.bookTitle, Modifier.weight(1f))
                }
                QuireCard {
                    group.marks.forEachIndexed { i, entry ->
                        if (i > 0) RowLine()
                        MarkRow(entry, onOpen = { onOpen(entry) }) { optionsFor = entry.bookmark.id }
                    }
                }
            }
        }
    }

    // Looked up by id on every draw rather than held, so the sheet shows the colour
    // the reader just chose and closes by itself if the mark goes.
    bookmarks.firstOrNull { it.bookmark.id == optionsFor }?.let { entry ->
        QuireSheet({ optionsFor = null }, gap = 14.dp) {
            MarkOptions(
                entry,
                onRecolour = { onRecolour(entry.bookmark.id, it) },
                onNote = { optionsFor = null; onNote(entry) },
                onShare = { optionsFor = null; onShare(entry) },
                onRemove = { optionsFor = null; onRemove(entry) },
            )
        }
    }
}

/** Which marks a colour filter lets through. Apart from the screen so it can be tested. */
object MarkFilter {
    /**
     * A saved page has no colour. It is shown with everything and under no colour,
     * rather than turning up in "Keep" because that is what the column defaults to.
     */
    fun of(marks: List<BookmarkWithBook>, colourName: String?): List<BookmarkWithBook> =
        if (colourName == null) marks
        else marks.filter {
            it.bookmark.isHighlight &&
                highlightColourNamed(it.bookmark.highlightColour).name == colourName
        }

    /** "Chapter 2, Keep", or what a page saved without choosing words is. */
    fun caption(mark: BookmarkEntity): String {
        val kind = if (mark.isHighlight) highlightColourNamed(mark.highlightColour).label
        else QuireStrings.SAVED_PAGE.replaceFirstChar { it.lowercase() }
        return "Chapter ${mark.chapterIndex + 1}, $kind"
    }
}

@Composable
private fun MarkRow(entry: BookmarkWithBook, onOpen: () -> Unit, onOptions: () -> Unit) {
    val colors = Quire.colors
    val mark = entry.bookmark
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onOpen)
            .padding(start = 18.dp, end = 8.dp, top = 16.dp, bottom = 4.dp),
    ) {
        MarkedWords(mark, maxLines = 5, modifier = Modifier.padding(end = 10.dp))
        // The reader's own words, under the book's and unlike them: one is what the
        // book says and the other is what they think about it. Shown in full up to six
        // lines, because this list is the only place a note can be found again.
        if (mark.hasNote) {
            Row(
                Modifier
                    .padding(top = 10.dp, end = 10.dp)
                    .fillMaxWidth()
                    .clip(QuireShapes.option)
                    .background(colors.bgAlt)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuireIcon(
                    QuireIcons.Note, contentDescription = QuireStrings.NOTE,
                    tint = colors.accent, size = QuireIcons.Size.Small,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    mark.note, color = colors.ink, maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium
                        .copy(fontWeight = FontWeight.Normal, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                MarkFilter.caption(mark), color = colors.muted,
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
            )
            IconAction(
                QuireIcons.More, QuireStrings.MARK_OPTIONS, onOptions, tint = colors.muted,
            )
        }
    }
}

/** The passage, set in the book's face and washed in the colour the reader chose. */
@Composable
internal fun MarkedWords(mark: BookmarkEntity, maxLines: Int, modifier: Modifier = Modifier) {
    val colors = Quire.colors
    val wash = bookmarkSwatch(mark, Quire.theme)
    Text(
        buildAnnotatedString {
            withStyle(
                if (wash == null) SpanStyle(color = colors.ink)
                else SpanStyle(color = colors.ink, background = wash),
            ) { append(mark.snippet.trim().ifBlank { QuireStrings.SAVED_PAGE }) }
        },
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.headlineSmall, modifier = modifier,
    )
}

@Composable
internal fun MarkOptions(
    entry: BookmarkWithBook,
    onRecolour: (HighlightColour) -> Unit,
    onNote: () -> Unit,
    onShare: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = Quire.colors
    val mark = entry.bookmark
    MarkedWords(mark, maxLines = 3)
    if (mark.isHighlight) {
        val current = highlightColourNamed(mark.highlightColour)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            HighlightColour.entries.forEach { colour ->
                val chosen = colour == current
                Column(
                    Modifier
                        .pressable(QuireShapes.option) { onRecolour(colour) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = colour.label
                            if (chosen) stateDescription = "Chosen"
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Dot(colour, 40, ring = chosen)
                    Text(
                        colour.label,
                        color = if (chosen) colors.ink else colors.muted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
    Column(Modifier.sheetRows()) {
        QuireRow(
            if (mark.hasNote) QuireStrings.EDIT_NOTE else "Add a note",
            icon = QuireIcons.Note, chevron = false, onClick = onNote,
        )
        RowLine()
        QuireRow(QuireStrings.SHARE_AS_CARD, icon = QuireIcons.Share, chevron = false, onClick = onShare)
        RowLine()
        QuireRow(
            QuireStrings.REMOVE, icon = QuireIcons.Remove, tint = colors.errorText,
            chevron = false, onClick = onRemove,
        )
    }
}

/**
 * One highlight colour as it will be seen on the page.
 *
 * Always drawn with an edge: on E-ink five of these are five greys, and the palest is
 * close enough to a card to disappear without one.
 */
@Composable
fun Dot(colour: HighlightColour, sizeDp: Int, ring: Boolean = false) {
    val colors = Quire.colors
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(QuireHighlights.over(Quire.theme, colour))
            .border(
                if (ring) 2.dp else 1.dp,
                if (ring) colors.ink else colors.muted.copy(alpha = 0.35f), CircleShape,
            ),
    )
}

/** Four marked lines and no words, for a reader who has marked none yet. */
@Composable
private fun MarkedPage() {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        listOf(
            190 to HighlightColour.KEEP, 150 to HighlightColour.LOOK_UP,
            172 to HighlightColour.LOVELY, 96 to HighlightColour.FACT,
        ).forEach { (width, colour) ->
            Box(
                Modifier.size(width = width.dp, height = 17.dp).clip(QuireShapes.chip)
                    .background(QuireHighlights.over(Quire.theme, colour)),
            )
        }
    }
}

/**
 * The colour to show beside one saved mark, or null when there is none to show.
 *
 * Pure, and the reason it is not written inline: this is the claim that the list and
 * the page agree about what "Doubt" looks like, and a claim like that is worth an
 * assertion rather than a reviewer's glance. Resolved through the same
 * [QuireHighlights.over] the reader's page uses, so the two cannot be changed apart.
 *
 * Null for a plain bookmark. A bookmark marks a place and has no words to colour;
 * a swatch there would invent a category the reader never chose.
 */
fun bookmarkSwatch(bookmark: BookmarkEntity, theme: QuireThemeName): Color? =
    if (!bookmark.isHighlight) null
    else QuireHighlights.over(theme, highlightColourNamed(bookmark.highlightColour))

/**
 * Builds the note sheet's draft from a saved mark.
 *
 * Here rather than inline in the row so that the one thing worth being sure of can be
 * asserted: that the draft carries all six coordinates of the mark and the id of its
 * row. Saving goes back through both, which is what keeps an edited note on the mark
 * it came from instead of creating a second one beside it.
 *
 * `saved` and `text` open equal, so reading a note is not editing it — [NoteEdit]
 * keeps Save dark until something actually changes.
 */
fun noteDraftOf(entry: BookmarkWithBook): NoteDraft = NoteDraft(
    span = TextSpan(
        TextAnchor(entry.bookmark.blockIndex, entry.bookmark.charOffset),
        TextAnchor(entry.bookmark.endBlockIndex, entry.bookmark.endCharOffset),
    ),
    // The list has no page on screen to look at, so the stored snippet is the only
    // thing that can say what the note is about.
    snippet = entry.bookmark.snippet,
    saved = entry.bookmark.note,
    bookmarkId = entry.bookmark.id,
)
