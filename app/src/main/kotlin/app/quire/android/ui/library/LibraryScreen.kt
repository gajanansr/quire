package app.quire.android.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.quire.android.data.BookmarkWithBook
import app.quire.android.data.HabitSummary
import app.quire.android.data.LibraryBook
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.AreaButton
import app.quire.android.ui.common.EmptyState
import app.quire.android.ui.common.GroupTitle
import app.quire.android.ui.common.IconAction
import app.quire.android.ui.common.ProgressLine
import app.quire.android.ui.common.QuireCard
import app.quire.android.ui.common.SecondaryButton
import app.quire.android.ui.common.TabTitle
import app.quire.android.ui.common.pressable
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireHighlights
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.theme.highlightColourNamed
import kotlin.math.roundToInt

/**
 * The Library.
 *
 * The book in hand first, wearing its own colour, with the one button this screen is
 * for. Then the week, the shelf, and a line the reader once kept. Every value shown
 * comes from persisted data — there is no placeholder book anywhere in this file.
 */
@Composable
fun LibraryScreen(
    state: LibraryState,
    habits: HabitSummary,
    hourOfDay: Int,
    onOpenBook: (String) -> Unit,
    onRead: (LibraryBook) -> Unit,
    onAddBook: () -> Unit,
    onOpenStreak: () -> Unit,
    modifier: Modifier = Modifier,
    /** Every highlight the reader has made, for the one line shown back to them. */
    kept: List<BookmarkWithBook> = emptyList(),
    onOpenMark: (BookmarkWithBook) -> Unit = {},
) {
    val colors = Quire.colors
    val greeting = QuireStrings.greeting(hourOfDay)

    if (state.loading) {
        LibraryLoading(greeting, modifier)
        return
    }

    if (state.isEmpty) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp),
        ) {
            TabTitle(greeting)
            EmptyState(
                title = QuireStrings.LIBRARY_EMPTY,
                hint = QuireStrings.LIBRARY_EMPTY_HINT,
                actionLabel = QuireStrings.ADD_BOOK,
                actionIcon = QuireIcons.Add,
                onAction = onAddBook,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }

    val inHand = state.inHand
    val shelf = state.shelf
    val unread = state.unread

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize().background(colors.bg),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 18.dp,
            // The floating pill sits about 100dp tall with its inset, and the last
            // thing on the page has to clear it rather than sit behind it.
            bottom = 140.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        fun wide(key: String, content: @Composable () -> Unit) =
            item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

        wide("greeting") { TabTitle(greeting, Modifier.padding(horizontal = 4.dp)) }

        if (inHand != null) {
            wide("in-hand") {
                BookInHand(
                    book = inHand,
                    onOpen = { onOpenBook(inHand.id) },
                    onRead = { onRead(inHand) },
                )
            }
        }

        wide("week") { WeekCard(habits, onOpenStreak) }

        wide("shelf-title") {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GroupTitle(QuireStrings.YOUR_BOOKS, Modifier.weight(1f))
                IconAction(
                    QuireIcons.Add, QuireStrings.ADD_BOOK, onAddBook, tint = colors.accent,
                )
            }
        }

        items(shelf, key = { it.id }) { book ->
            BookOnShelf(book, Modifier.animateItem()) { onOpenBook(book.id) }
        }

        if (kept.isNotEmpty()) {
            wide("kept") { KeptLine(kept, habits.today, onOpenMark) }
        }

        // Offered only when there is a real choice to be spared.
        if (unread.size >= 2) {
            wide("pick") {
                SecondaryButton(
                    QuireStrings.PICK_FOR_ME,
                    onClick = { onOpenBook(unread.random().id) },
                    icon = QuireIcons.Shuffle,
                )
            }
        }
    }
}

/**
 * The book being read, and the button that opens it.
 *
 * The coloured area of the Library, and the reason the app looks different for each
 * book: the colour is the cover's own. A book not yet begun gets the same card with
 * "Start reading", so a first import is met by something to do rather than by a grid.
 */
@Composable
private fun BookInHand(book: LibraryBook, onOpen: () -> Unit, onRead: () -> Unit) {
    val tone = bookTone(book.id, book.coverPath)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(QuireShapes.card)
            .background(bookBrush(book.id, book.coverPath))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().pressable(QuireShapes.option, onClick = onOpen),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BookCover(
                bookId = book.id, title = book.title, coverPath = book.coverPath,
                lettered = false,
                modifier = Modifier
                    .shadow(14.dp, QuireShapes.cover)
                    .size(width = 92.dp, height = 135.dp),
            )
            Column(Modifier.weight(1f).heightIn(min = 135.dp)) {
                Text(
                    book.title,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineMedium,
                )
                if (!book.author.isNullOrBlank()) {
                    Text(
                        book.author, color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(12.dp))
                if (book.started) {
                    ProgressLine(
                        book.progress.toFloat(),
                        track = Color.White.copy(alpha = 0.26f), fill = Color.White,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    LibraryWords.howFar(book),
                    color = Color.White.copy(alpha = 0.94f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        AreaButton(
            if (book.started) QuireStrings.CONTINUE_READING else QuireStrings.START_READING,
            onRead,
            height = 52.dp,
            ink = lerp(tone, Color.Black, 0.2f),
        )
    }
}

/** The last seven days and what today still needs. Opens the streak. */
@Composable
private fun WeekCard(habits: HabitSummary, onClick: () -> Unit) {
    val colors = Quire.colors
    QuireCard(onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // The real seven days, empty ones included. Drawing only the days that
            // were read would make every reader look perfect.
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                habits.week().forEach { day ->
                    val ratio = if (habits.goalMinutes <= 0) 0f
                    else (day.minutes.toFloat() / habits.goalMinutes).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .size(width = 7.dp, height = 28.dp)
                            .clip(CircleShape)
                            .background(
                                if (ratio <= 0f) colors.border
                                else lerp(colors.card, colors.accent, 0.35f + 0.65f * ratio),
                            ),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    LibraryWords.streakTitle(habits), color = colors.ink,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    LibraryWords.today(habits), color = colors.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            QuireIcon(QuireIcons.Forward, contentDescription = null, tint = colors.muted)
        }
    }
}

@Composable
private fun BookOnShelf(book: LibraryBook, modifier: Modifier, onClick: () -> Unit) {
    val colors = Quire.colors
    Column(
        modifier
            .padding(horizontal = 2.dp)
            .pressable(QuireShapes.cover, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(book.title, book.author).joinToString(", ")
            },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BookCover(
            bookId = book.id, title = book.title, coverPath = book.coverPath,
            author = book.author,
            modifier = Modifier.fillMaxWidth().aspectRatio(COVER_SHAPE),
        )
        Column {
            // Only under real art. A drawn cover already has its title on it, and a
            // cover made from a scanned first page usually has none anyone can read.
            if (book.coverPath != null) {
                Text(
                    book.title, color = colors.ink, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Text(
                LibraryWords.state(book), color = colors.muted, maxLines = 1,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

/**
 * One line the reader highlighted, brought back.
 *
 * A highlight nobody sees again was a waste of a highlight. The line changes with the
 * day, and the shuffle is for anyone who wants another now.
 */
@Composable
private fun KeptLine(
    kept: List<BookmarkWithBook>,
    today: Long,
    onOpen: (BookmarkWithBook) -> Unit,
) {
    val colors = Quire.colors
    var skipped by rememberSaveable { mutableIntStateOf(0) }
    val mark = kept[(today + skipped).mod(kept.size)]
    val tint = QuireHighlights.over(Quire.theme, highlightColourNamed(mark.bookmark.highlightColour))

    QuireCard(onClick = { onOpen(mark) }) {
        Column(Modifier.padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    QuireStrings.KEPT_LINE, color = colors.muted,
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                )
                if (kept.size > 1) {
                    IconAction(
                        QuireIcons.Shuffle, QuireStrings.ANOTHER_LINE,
                        onClick = { skipped++ }, tint = colors.accent, iconSize = 20.dp,
                    )
                } else {
                    Spacer(Modifier.height(40.dp))
                }
            }
            AnimatedContent(
                targetState = mark,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 6 }) togetherWith fadeOut()
                },
                label = "kept",
            ) { shown ->
                Column(
                    Modifier.fillMaxWidth().padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(background = tint, color = colors.ink)) {
                                append(shown.bookmark.snippet.trim())
                            }
                        },
                        color = colors.ink, maxLines = 5, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        "${shown.bookTitle}, chapter ${shown.bookmark.chapterIndex + 1}",
                        color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

/** The shape of the page before the database has answered. No spinner, no words. */
@Composable
private fun LibraryLoading(greeting: String, modifier: Modifier) {
    val colors = Quire.colors
    val shape = colors.bgAlt
    Column(
        modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TabTitle(greeting, Modifier.padding(horizontal = 4.dp))
        Box(Modifier.fillMaxWidth().height(222.dp).clip(QuireShapes.card).background(shape))
        Box(Modifier.fillMaxWidth().height(68.dp).clip(QuireShapes.card).background(shape))
        Row(
            Modifier.padding(top = 38.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(3) {
                Box(
                    Modifier.weight(1f).aspectRatio(COVER_SHAPE)
                        .clip(QuireShapes.cover).background(shape),
                )
            }
        }
    }
}

/** A cover's width over its height. */
internal const val COVER_SHAPE = 0.68f

/**
 * The Library's sentences, apart from the screen so that a test can read them.
 *
 * Each one is only ever said when it is true: no hours left for a scan, whose length
 * in words nobody knows, and no streak for a reader who has not got one.
 */
object LibraryWords {

    fun percent(progress: Double): Int = (progress.coerceIn(0.0, 1.0) * 100).roundToInt()

    /** Under a book on the shelf. */
    fun state(book: LibraryBook): String {
        val how = when {
            book.finished -> "Finished"
            // Between the first page and one percent there is a reader who started.
            book.started -> "${percent(book.progress).coerceAtLeast(1)}%"
            else -> "Not started"
        }
        return if (book.reflowFailed) "Scan, ${how.replaceFirstChar { it.lowercase() }}" else how
    }

    /** Under the title of the book in hand. */
    fun howFar(book: LibraryBook): String {
        val minutes = app.quire.core.reading.ReadingEstimates
            .minutesRemaining(book.totalChars, book.progress)
        val time = if (minutes > 0 && !book.reflowFailed) QuireStrings.duration(minutes) else null
        return when {
            !book.started -> time?.let { "About $it to read" } ?: "Ready when you are"
            time == null -> "${percent(book.progress).coerceAtLeast(1)}% read"
            else -> "${percent(book.progress).coerceAtLeast(1)}%, about $time left"
        }
    }

    fun streakTitle(habits: HabitSummary): String =
        if (habits.currentStreak > 0) "${habits.currentStreak}-day streak"
        else "Start a reading habit"

    fun today(habits: HabitSummary): String = when {
        habits.goalMet -> "Today's goal is done"
        habits.minutesToday > 0 ->
            "${habits.minutesToday} of ${habits.goalMinutes} minutes today"
        else -> "${habits.goalMinutes} minutes a day"
    }
}
