package app.quire.android.ui.importing

import app.quire.android.ui.common.ColourBehindClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.AreaButton
import app.quire.android.ui.common.Foot
import app.quire.android.ui.common.Gathering
import app.quire.android.ui.common.PaperFall
import app.quire.android.ui.common.ProgressLine
import app.quire.android.ui.common.TextAction
import app.quire.android.ui.common.areaBrush
import app.quire.android.ui.library.BookCover
import app.quire.android.ui.library.bookBrush
import app.quire.android.ui.library.bookTone
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.work.ImportProgressStore

/** The stages the user is shown, in the order the handoff shows them. */
enum class ImportStep(val label: String) {
    EXTRACTING(QuireStrings.EXTRACTING_TEXT),
    DETECTING(QuireStrings.DETECTING_CHAPTERS),
    ;

    companion object {
        /**
         * Which designed steps are complete at a given pipeline stage.
         *
         * The pipeline has nine states; the design shows two rows. Mapping rather
         * than exposing the pipeline keeps the promise that no machinery reaches
         * the user.
         */
        fun completedAt(stage: String): Set<ImportStep> = when (stage) {
            ImportProgressStore.STAGE_IMPORTING,
            ImportProgressStore.STAGE_DETECTING_FORMAT,
            ImportProgressStore.STAGE_EXTRACTING,
            ImportProgressStore.STAGE_OCR,
            -> emptySet()

            ImportProgressStore.STAGE_DETECTING_STRUCTURE -> setOf(EXTRACTING)

            ImportProgressStore.STAGE_NORMALIZING,
            ImportProgressStore.STAGE_READY,
            -> setOf(EXTRACTING, DETECTING)

            else -> emptySet()
        }

        /**
         * How many sheets of the drawing are folded at a stage.
         *
         * The drawing is the progress bar for a book whose length is not known, so it
         * moves when the work does and never on a timer. A bar that fills by itself is
         * a promise about a finish nobody can see.
         */
        fun sheetsAt(stage: String, pagesDone: Int, pagesTotal: Int): Int = when (stage) {
            ImportProgressStore.STAGE_IMPORTING -> 1
            ImportProgressStore.STAGE_DETECTING_FORMAT -> 2
            ImportProgressStore.STAGE_EXTRACTING, ImportProgressStore.STAGE_OCR ->
                if (pagesTotal > 0) 2 + (pagesDone.coerceAtMost(pagesTotal) * 3 / pagesTotal)
                else 3
            ImportProgressStore.STAGE_DETECTING_STRUCTURE -> 5
            ImportProgressStore.STAGE_NORMALIZING -> 6
            ImportProgressStore.STAGE_READY -> 7
            else -> 1
        }
    }
}

/**
 * A book being made ready.
 *
 * Deliberately vague about what is happening. Whether a book took the text path or
 * spent two minutes being looked at page by page is Quire's problem, not the reader's.
 * What it is not vague about is that they may go: the work carries on without them.
 */
@Composable
fun ImportProgressScreen(
    stage: String,
    pagesDone: Int,
    pagesTotal: Int,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    val completed = ImportStep.completedAt(stage)
    val current = ImportStep.entries.firstOrNull { it !in completed }

    ColourBehindClock()
    Column(modifier.fillMaxSize().background(colors.bg)) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(0.9f)
                .clip(QuireShapes.head)
                .background(areaBrush())
                .statusBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Gathering(
                ImportStep.sheetsAt(stage, pagesDone, pagesTotal),
                Modifier.width(250.dp),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp)
                .padding(top = 30.dp),
        ) {
            Text(
                QuireStrings.PREPARING, color = colors.ink,
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(16.dp))
            ImportStep.entries.forEach { step ->
                StepRow(step.label, done = step in completed, working = step == current)
            }
            // A long pass is the one case where silence would feel like a hang, so it
            // gets a page count, still without naming the technique.
            if (pagesTotal > 0) {
                Spacer(Modifier.height(16.dp))
                ProgressLine(pagesDone.toFloat() / pagesTotal.coerceAtLeast(1))
                Spacer(Modifier.height(10.dp))
                Text(
                    "Page $pagesDone of $pagesTotal", color = colors.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                QuireStrings.IMPORT_CARRIES_ON, color = colors.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Foot { TextAction(QuireStrings.BACK_TO_LIBRARY, onLeave) }
    }
}

@Composable
private fun StepRow(label: String, done: Boolean, working: Boolean) {
    val colors = Quire.colors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            done -> Box(
                Modifier.size(28.dp).clip(CircleShape).background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                QuireIcon(
                    QuireIcons.Done, contentDescription = null,
                    tint = colors.buttonText, size = 16.dp,
                )
            }
            working -> Turning()
            else -> Box(Modifier.size(28.dp).border(2.dp, colors.border, CircleShape))
        }
        Text(
            label, color = if (done || working) colors.ink else colors.muted,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** The one thing on this screen that moves on its own, on the step being worked on. */
@Composable
private fun Turning() {
    val colors = Quire.colors
    val turn by rememberInfiniteTransition(label = "working").animateFloat(
        0f, 360f, infiniteRepeatable(tween(1_100, easing = LinearEasing), RepeatMode.Restart),
        label = "turn",
    )
    Canvas(Modifier.size(28.dp).padding(2.dp)) {
        drawCircle(colors.accentSoft, style = Stroke(3.dp.toPx()))
        drawArc(
            colors.accent, startAngle = turn, sweepAngle = 90f, useCenter = false,
            style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

/** The book, ready, in its own colour. "Read now" opens it, which it did not use to. */
@Composable
fun BookReadyScreen(
    bookId: String,
    title: String,
    author: String?,
    coverPath: String?,
    onReadNow: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ColourBehindClock(whole = true)
    Box(modifier.fillMaxSize().background(bookBrush(bookId, coverPath))) {
        PaperFall()
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BookCover(
                    bookId = bookId, title = title, coverPath = coverPath, author = author,
                    modifier = Modifier
                        .shadow(24.dp, QuireShapes.cover)
                        .size(width = 164.dp, height = 241.dp),
                )
                Spacer(Modifier.height(26.dp))
                Text(
                    QuireStrings.BOOK_READY, color = Color.White, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
            Foot(background = Color.Transparent) {
                AreaButton(QuireStrings.READ_NOW, onReadNow, ink = bookTone(bookId, coverPath))
                TextAction(QuireStrings.BACK_TO_LIBRARY, onLeave, color = Color.White)
            }
        }
    }
}
