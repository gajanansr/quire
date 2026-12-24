package app.quire.android.ui.details

import app.quire.android.ui.common.ColourBehindClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.Foot
import app.quire.android.ui.common.GroupTitle
import app.quire.android.ui.common.IconAction
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.QuireCard
import app.quire.android.ui.common.QuireRow
import app.quire.android.ui.common.QuireSheet
import app.quire.android.ui.common.RowLine
import app.quire.android.ui.common.SheetTitle
import app.quire.android.ui.common.sheetRows
import app.quire.android.ui.library.BookCover
import app.quire.android.ui.library.bookBrush
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes

/**
 * One book.
 *
 * The cover standing in its own colour, the figures that matter where the reader is,
 * and one button. Every figure comes from the book's own persisted state. Where a
 * value is genuinely unknown the row is not drawn, rather than drawn with a dash.
 */
@Composable
fun BookDetailsScreen(
    state: BookDetailsState,
    /** How many highlights, notes and saved pages this book has. */
    markCount: Int,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onReadOriginal: () -> Unit,
    onOpenContents: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onShare: () -> Unit,
    onFinish: () -> Unit,
    onStartOver: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    var showAbout by remember { mutableStateOf(false) }
    var showOptions by remember { mutableStateOf(false) }

    val scroll = rememberScrollState()
    ColourBehindClock(scroll, 260.dp)
    Box(modifier.fillMaxSize().background(colors.bg)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            CoverHead(state, onBack, onOptions = { showOptions = true })

            Column(
                Modifier.padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                state.synopsis?.let {
                    // Three lines here and the whole of it behind "About this book".
                    // Some publishers' descriptions are longer than the first chapter.
                    Text(
                        it, color = colors.muted, maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }

                Figures(state.figures)

                if (state.reflowFailed) {
                    // Said before the reader opens it, not discovered afterwards. A
                    // fact about the file, not an apology: nothing has gone wrong.
                    QuireCard {
                        Column(
                            Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            GroupTitle(QuireStrings.SCANNED_TITLE)
                            Text(
                                QuireStrings.SCANNED_EXPLAINER, color = colors.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                } else if (!state.finished) {
                    state.paceSentence?.let { Pace(it) }
                }

                BookRows(state, markCount, onOpenContents, onOpenBookmarks) { showAbout = true }
            }
        }

        Foot(Modifier.align(Alignment.BottomCenter)) {
            if (state.reflowFailed) {
                PrimaryButton(QuireStrings.READ_SCANNED_PAGES, onReadOriginal)
            } else {
                PrimaryButton(
                    when {
                        state.finished -> "Read it again"
                        state.started -> QuireStrings.CONTINUE_READING
                        else -> QuireStrings.START_READING
                    },
                    onClick = if (state.finished) onStartOver else onContinue,
                )
            }
        }
    }

    if (showAbout) AboutBookSheet(state) { showAbout = false }

    if (showOptions) {
        BookOptionsSheet(
            state = state,
            onDismiss = { showOptions = false },
            onShare = { showOptions = false; onShare() },
            onFinish = { showOptions = false; onFinish() },
            onStartOver = { showOptions = false; onStartOver() },
            onRemove = { showOptions = false; onRemove() },
        )
    }
}

@Composable
private fun CoverHead(state: BookDetailsState, onBack: () -> Unit, onOptions: () -> Unit) {
    val glass = Color.Black.copy(alpha = 0.24f)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(QuireShapes.head)
            .background(bookBrush(state.id, state.coverPath))
            .statusBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
            IconAction(QuireIcons.Back, QuireStrings.BACK, onBack, tint = Color.White, background = glass)
            Spacer(Modifier.weight(1f))
            IconAction(
                QuireIcons.More, QuireStrings.BOOK_OPTIONS, onOptions,
                tint = Color.White, background = glass,
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 26.dp).padding(top = 14.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BookCover(
                bookId = state.id, title = state.title, coverPath = state.coverPath,
                lettered = false,
                modifier = Modifier
                    .shadow(20.dp, QuireShapes.cover)
                    .size(width = 118.dp, height = 173.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                state.title, color = Color.White, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            state.author?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    it, color = Color.White.copy(alpha = 0.92f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun Figures(figures: List<Pair<String, String>>) {
    val colors = Quire.colors
    QuireCard {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 14.dp)) {
            figures.forEach { (value, label) ->
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        value, color = colors.ink, maxLines = 1,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        label, color = colors.muted, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall
                            .copy(fontWeight = FontWeight.Normal),
                    )
                }
            }
        }
    }
}

@Composable
private fun Pace(sentence: String) {
    val colors = Quire.colors
    Row(
        Modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuireIcon(QuireIcons.Goal, contentDescription = null, tint = colors.accent, size = 20.dp)
        Text(sentence, color = colors.muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun BookRows(
    state: BookDetailsState,
    markCount: Int,
    onOpenContents: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onAbout: () -> Unit,
) {
    QuireCard {
        // A scan has no chapters to list and no words to mark, so neither row is
        // offered. A row that opens on "nothing here" is worse than one fewer row.
        if (!state.reflowFailed && state.chapterCount > 0) {
            QuireRow(
                QuireStrings.CONTENTS,
                subtitle = if (state.started && !state.finished) {
                    "Chapter ${state.chapterIndex + 1} of ${state.chapterCount}"
                } else {
                    chapters(state.chapterCount)
                },
                icon = QuireIcons.Contents, onClick = onOpenContents,
            )
            RowLine()
        }
        if (markCount > 0) {
            QuireRow(
                QuireStrings.MARKS_AND_NOTES, subtitle = "$markCount saved",
                icon = QuireIcons.Highlight, onClick = onOpenBookmarks,
            )
            RowLine()
        }
        QuireRow(
            QuireStrings.ABOUT_BOOK, subtitle = state.format,
            icon = QuireIcons.Book, onClick = onAbout,
        )
    }
}

private fun chapters(count: Int) = if (count == 1) "1 chapter" else "$count chapters"

@Composable
private fun AboutBookSheet(state: BookDetailsState, onDismiss: () -> Unit) {
    QuireSheet(onDismiss) { AboutBook(state) }
}

@Composable
internal fun AboutBook(state: BookDetailsState) {
    val colors = Quire.colors
    SheetTitle(QuireStrings.ABOUT_BOOK)
    state.synopsis?.let {
        Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
            Text(it, color = colors.muted, style = MaterialTheme.typography.bodyLarge)
        }
    }
    val facts = buildList {
        add("Format" to state.format)
        if (!state.reflowFailed) {
            add("Chapters" to "${state.chapterCount}")
            if (state.pageCount > 0) add("Length" to "About ${state.pageCount} pages")
        }
        if (state.subjects.isNotEmpty()) add("Subjects" to state.subjects.take(3).joinToString(", "))
    }
    Column(Modifier.sheetRows()) {
        facts.forEachIndexed { i, (name, value) ->
            if (i > 0) RowLine()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(name, color = colors.ink, style = MaterialTheme.typography.titleMedium)
                Text(
                    value, color = colors.muted, textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BookOptionsSheet(
    state: BookDetailsState,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onFinish: () -> Unit,
    onStartOver: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = Quire.colors
    QuireSheet(onDismiss, gap = 12.dp) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCover(
                state.id, state.title, state.coverPath,
                Modifier.size(width = 44.dp, height = 65.dp), lettered = false,
            )
            Column {
                Text(
                    state.title, color = colors.ink, maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmall,
                )
                state.author?.let {
                    Text(it, color = colors.muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Column(Modifier.sheetRows()) {
            QuireRow(QuireStrings.SHARE_BOOK, icon = QuireIcons.Share, chevron = false, onClick = onShare)
            RowLine()
            if (!state.finished) {
                QuireRow(QuireStrings.MARK_FINISHED, icon = QuireIcons.Done, chevron = false, onClick = onFinish)
                RowLine()
            }
            if (state.started) {
                QuireRow(QuireStrings.FROM_THE_START, icon = QuireIcons.Book, chevron = false, onClick = onStartOver)
                RowLine()
            }
            // Last, red, and one more question away. Removing a book is rare and
            // permanent, and the one thing here nobody may do by accident.
            QuireRow(
                QuireStrings.REMOVE_BOOK, icon = QuireIcons.Remove, tint = colors.errorText,
                chevron = false, onClick = onRemove,
            )
        }
    }
}
