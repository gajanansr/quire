package app.quire.android.ui.habit

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import app.quire.android.ui.common.ColourBehindClock
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.quire.android.data.HabitSummary
import app.quire.android.notify.ReadingQuotes
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.AreaButton
import app.quire.android.ui.common.ChoicePill
import app.quire.android.ui.common.Foot
import app.quire.android.ui.common.Gathering
import app.quire.android.ui.common.IconAction
import app.quire.android.ui.common.PaperFall
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.ProgressLine
import app.quire.android.ui.common.QuireCard
import app.quire.android.ui.common.QuireRow
import app.quire.android.ui.common.RowLine
import app.quire.android.ui.common.ScreenHead
import app.quire.android.ui.common.TextAction
import app.quire.android.ui.common.areaBrush
import app.quire.android.ui.library.BookCover
import app.quire.android.ui.library.bookBrush
import app.quire.android.ui.library.bookTone
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.theme.QuireThemeName
import app.quire.core.habit.Goals
import app.quire.core.habit.Levels
import app.quire.core.habit.Milestone
import app.quire.core.habit.Quires
import app.quire.core.habit.ReadingDay
import app.quire.core.reading.ReadingEstimates
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reading streak.
 *
 * Two things at once, and the order matters. The run is the number; the quire above it
 * is what the number is made into. A run can end. The quire cannot be undone, so a
 * reader who missed a week still opens this screen to something they have.
 */
@Composable
fun StreakScreen(
    summary: HabitSummary,
    onBack: () -> Unit,
    onRead: () -> Unit,
    onShare: () -> Unit,
    onOpenMilestones: () -> Unit,
    onOpenLevel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    val quires = Quires.of(summary.daysRead)

    val scroll = rememberScrollState()
    ColourBehindClock(scroll, 300.dp)
    Box(modifier.fillMaxSize().background(colors.bg)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Column(
                Modifier.fillMaxWidth().clip(QuireShapes.head).background(areaBrush())
                    .statusBarsPadding().padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    IconAction(QuireIcons.Back, QuireStrings.BACK, onBack, tint = Color.White)
                    Spacer(Modifier.weight(1f))
                    IconAction(QuireIcons.Share, "Share your streak", onShare, tint = Color.White)
                }
                Gathering(quires.sheets, Modifier.offset(y = (-30).dp).width(212.dp))
                Text(
                    StreakWords.headline(summary), color = Color.White,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.offset(y = (-18).dp).padding(horizontal = 24.dp)
                        .semantics { heading() },
                )
                Text(
                    QuireStrings.quireSentence(quires), color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                    modifier = Modifier.offset(y = (-10).dp).padding(horizontal = 40.dp),
                )
            }

            Column(
                Modifier.padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                QuireCard {
                    FourWeeks(summary)
                    StreakWords.rest(summary)?.let {
                        Text(
                            it, color = colors.muted, textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth()
                                .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                        )
                    }
                }
                QuireCard {
                    QuireRow(
                        "Milestones",
                        subtitle = summary.locked.firstOrNull()?.let { "Next, ${it.title.lowercase()}" }
                            ?: "Every one reached",
                        icon = QuireIcons.Milestone, onClick = onOpenMilestones,
                    )
                    RowLine()
                    QuireRow(
                        "Level", subtitle = "${summary.level.name}, ${summary.xp} points",
                        icon = QuireIcons.Streak, onClick = onOpenLevel,
                    )
                }
                // The day's quotation, keyed on the same local day the reminder uses.
                // Every line is public domain and verified against a primary text.
                val quote = ReadingQuotes.forDay(summary.today)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "“${quote.text}”", color = colors.ink, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(quote.author, color = colors.muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Foot(Modifier.align(Alignment.BottomCenter)) {
            PrimaryButton(StreakWords.button(summary), onRead)
        }
    }
}

/**
 * What the streak screen says, apart from it so that a test can hold it to the truth.
 *
 * Written from what actually happened. A run may span a rest day, so nothing here
 * claims the days were consecutive, and a run that has ended is stated and not mourned.
 */
object StreakWords {

    fun headline(summary: HabitSummary): String = when {
        summary.currentStreak == 1 -> "1 day"
        summary.currentStreak > 1 -> "${summary.currentStreak} days"
        summary.daysRead == 0 -> "Fold the first sheet"
        else -> "Start a new run"
    }

    /**
     * What the run had to carry, named rather than hidden.
     *
     * Only when a rest day was actually carried. A run that quietly survived a missed
     * day and said nothing would be a lie by omission; a rule printed on every visit
     * for something that happens rarely is clutter.
     */
    fun rest(summary: HabitSummary): String? = when (summary.restDays.size) {
        0 -> null
        1 -> "The dashed day was a rest. One a week never breaks a run."
        else -> "The dashed days were rests. One a week never breaks a run."
    }

    /** The button names what is left today, because that is what pressing it is for. */
    fun button(summary: HabitSummary): String {
        val left = summary.goalMinutes - summary.minutesToday
        return when {
            summary.goalMet -> "Keep reading"
            summary.minutesToday > 0 && left == 1 -> "Read today's last minute"
            summary.minutesToday > 0 -> "Read today's last $left minutes"
            summary.daysRead == 0 -> QuireStrings.START_READING
            else -> "Read for ${summary.goalMinutes} minutes"
        }
    }
}

/**
 * Four weeks of real history, with the days of the week over it.
 *
 * A day with no reading is an empty square and a rest day is a dashed one. Filling a
 * rest day in would be the streak-freeze mistake: a day nobody read, painted as a day
 * they did.
 */
@Composable
private fun FourWeeks(summary: HabitSummary) {
    val colors = Quire.colors
    val days = summary.month()
    val rests = summary.restDays.toSet()
    val read = days.count { it.minutes > 0 }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp)
            // Twenty-eight unlabelled squares is not something to read out.
            .clearAndSetSemantics { contentDescription = "Read on $read of the last 28 days" },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            days.take(7).forEach { day ->
                Text(
                    LocalDate.ofEpochDay(day.epochDay).dayOfWeek.letter(),
                    color = colors.muted, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f),
                )
            }
        }
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        DaySquare(
                            day, summary.goalMinutes,
                            today = day.epochDay == summary.today, rest = day.epochDay in rests,
                        )
                    }
                }
            }
        }
    }
}

private fun DayOfWeek.letter(): String = name.take(1)

@Composable
private fun DaySquare(day: ReadingDay, goalMinutes: Int, today: Boolean, rest: Boolean) {
    val colors = Quire.colors
    // Intensity by how much of the goal was met, so a heavy day reads darker.
    val ratio = if (goalMinutes <= 0) 0f
    else (day.minutes.toFloat() / goalMinutes).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(11.dp)
    Box(
        Modifier.size(42.dp)
            .then(if (today) Modifier.border(2.dp, colors.accent, RoundedCornerShape(15.dp)) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(34.dp).clip(shape).background(
                if (ratio <= 0f) colors.bgAlt
                else lerp(colors.card, colors.accent, 0.3f + 0.7f * ratio),
            ),
        )
        if (rest) {
            Canvas(Modifier.size(34.dp)) {
                drawRoundRect(
                    colors.muted,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(11.dp.toPx()),
                    style = Stroke(
                        1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                    ),
                )
            }
        }
    }
}

// ------------------------------------------------------------------- milestones

/** Every milestone as a stamp: inked once reached, an outline until then. */
@Composable
fun MilestonesScreen(
    summary: HabitSummary,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val achieved = summary.achieved.map { it.id }.toSet()
    val all = summary.achieved + summary.locked
    Column(
        modifier.fillMaxSize().background(Quire.colors.bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHead("Milestones", onBack, Modifier.offset(x = (-8).dp))
        all.chunked(2).forEach { pair ->
            // Both cards as tall as the taller, or a row with one long line in it steps.
            Row(
                Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { milestone ->
                    MilestoneCard(
                        milestone, milestone.id in achieved,
                        Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MilestoneCard(milestone: Milestone, reached: Boolean, modifier: Modifier) {
    val colors = Quire.colors
    QuireCard(modifier.semantics(mergeDescendants = true) {}) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Stamp(milestone.id, reached)
            Spacer(Modifier.height(10.dp))
            Text(
                milestone.title, textAlign = TextAlign.Center,
                color = if (reached) colors.ink else colors.muted,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                milestone.detail.removeSuffix("."), textAlign = TextAlign.Center,
                color = colors.muted, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** What a milestone's stamp is printed with. */
private data class Ink(@DrawableRes val icon: Int, val colour: Color)

private fun inkOf(id: String): Ink = when (id) {
    "first_page" -> Ink(QuireIcons.Book, Color(0xFF2F6191))
    "first_ten" -> Ink(QuireIcons.Goal, Color(0xFFA95A26))
    "first_chapter" -> Ink(QuireIcons.Bookmark, Color(0xFF3E6B4B))
    "first_book" -> Ink(QuireIcons.Done, Color(0xFF7A4468))
    "three_days" -> Ink(QuireIcons.Streak, Color(0xFFA8473F))
    "one_week" -> Ink(QuireIcons.Milestone, Color(0xFF214F7C))
    "ten_hours" -> Ink(QuireIcons.Hours, Color(0xFF806217))
    "five_books" -> Ink(QuireIcons.Library, Color(0xFF4A5578))
    else -> Ink(QuireIcons.Milestone, Color(0xFF4A5578))
}

/** A round stamp with a cut edge. Grey on E-ink, like everything else there. */
@Composable
private fun Stamp(id: String, reached: Boolean) {
    val colors = Quire.colors
    val ink = inkOf(id)
    val fill = when {
        !reached -> colors.bgAlt
        Quire.theme == QuireThemeName.EINK -> Color(0xFF3A3A3A)
        else -> ink.colour
    }
    Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val middle = Offset(size.width / 2, size.height / 2)
            val outer = size.width * 0.485f
            val inner = size.width * 0.445f
            val edge = Path().apply {
                repeat(TEETH * 4) { i ->
                    val angle = 2 * PI * i / (TEETH * 4)
                    val r = if (i % 4 < 2) outer else inner
                    val x = middle.x + (r * cos(angle)).toFloat()
                    val y = middle.y + (r * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(edge, fill)
            if (reached) {
                drawCircle(
                    Color.White.copy(alpha = 0.5f), size.width * 0.36f, middle,
                    style = Stroke(1.4.dp.toPx()),
                )
            } else {
                drawPath(
                    edge, colors.border,
                    style = Stroke(
                        1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                    ),
                )
            }
        }
        QuireIcon(
            ink.icon, contentDescription = if (reached) "Reached" else "Not yet",
            tint = if (reached) Color.White else colors.muted, size = 25.dp,
        )
    }
}

private const val TEETH = 14

// ------------------------------------------------------------------------ level

/** Where the reader's minutes and books have got them. */
@Composable
fun LevelScreen(
    summary: HabitSummary,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    val scroll = rememberScrollState()
    ColourBehindClock(scroll, 200.dp)
    Column(
        modifier.fillMaxSize().background(colors.bg).verticalScroll(scroll),
    ) {
        Column(
            Modifier.fillMaxWidth().clip(QuireShapes.head).background(areaBrush())
                .statusBarsPadding().padding(bottom = 28.dp),
        ) {
            IconAction(
                QuireIcons.Back, QuireStrings.BACK, onBack, tint = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 10.dp)) {
                Text(
                    "Level ${summary.level.index}", color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    summary.level.name, color = Color.White,
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(16.dp))
                ProgressLine(
                    summary.levelProgress.toFloat(), height = 8.dp,
                    track = Color.White.copy(alpha = 0.24f), fill = Color.White,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    summary.nextLevel?.let {
                        "${summary.xp} points, ${it.minXp - summary.xp} to ${it.name}"
                    } ?: "${summary.xp} points, every level reached",
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Column(
            Modifier.navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            QuireCard {
                Levels.all.forEachIndexed { i, level ->
                    if (i > 0) RowLine()
                    val reached = level.index <= summary.level.index
                    QuireRow(
                        level.name, value = "%,d".format(level.minXp),
                        tint = if (reached) null else colors.muted,
                        leading = {
                            Box(
                                Modifier.size(32.dp).clip(CircleShape)
                                    .background(if (reached) colors.accent else colors.bgAlt),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (level.index < summary.level.index) {
                                    QuireIcon(
                                        QuireIcons.Done, contentDescription = "Reached",
                                        tint = colors.buttonText, size = 16.dp,
                                    )
                                } else {
                                    Text(
                                        "${level.index}",
                                        color = if (reached) colors.buttonText else colors.muted,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        },
                    )
                }
            }
            Text(
                "A minute of reading is ${Levels.XP_PER_MINUTE} point. A finished book is ${Levels.XP_PER_BOOK}.",
                color = colors.muted, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

// ------------------------------------------------------------------------- goal

/** "How much would you like to read each day?", asked once, on first run. */
@Composable
fun GoalScreen(
    selected: Int,
    onSelect: (Int) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    Column(modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(top = 40.dp, bottom = 20.dp),
        ) {
            Text(
                "How much would you like to read each day?", color = colors.ink,
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Small is fine. You can change it whenever you like.", color = colors.muted,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(48.dp))
            GoalPicker(selected, onSelect)
        }
        Foot { PrimaryButton("Start with ${minutes(selected)}", onContinue) }
    }
}

/**
 * Any number of minutes, with the four most people want one tap away.
 *
 * One control for first run and for Settings. There used to be a list of rows on one
 * and a stepper with chips on the other, and they answered the same question.
 */
@Composable
fun GoalPicker(selected: Int, onSelect: (Int) -> Unit) {
    val colors = Quire.colors
    val haptics = LocalHapticFeedback.current
    fun set(value: Int) {
        if (value != selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSelect(value)
    }
    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Dimmed and inert at a limit rather than removed: a control that
            // disappears moves everything beside it.
            val canLess = selected > Goals.MIN
            val canMore = selected < Goals.MAX
            IconAction(
                QuireIcons.Less, QuireStrings.GOAL_LESS, { set(Goals.decrease(selected)) },
                size = 56.dp, background = colors.bgAlt, enabled = canLess,
                tint = if (canLess) colors.ink else colors.muted.copy(alpha = 0.4f),
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$selected", color = colors.ink,
                    style = MaterialTheme.typography.displayLarge
                        .copy(fontSize = 74.sp, lineHeight = 82.sp, letterSpacing = (-2).sp),
                )
                Text(
                    if (selected == 1) "minute a day" else "minutes a day", color = colors.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            IconAction(
                QuireIcons.Add, QuireStrings.GOAL_MORE, { set(Goals.increase(selected)) },
                size = 56.dp, background = colors.bgAlt, enabled = canMore,
                tint = if (canMore) colors.ink else colors.muted.copy(alpha = 0.4f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Goals.PRESETS.forEach { value ->
                ChoicePill("$value", value == selected, { set(value) }, Modifier.weight(1f))
            }
        }
        Text(
            goalInPages(selected), color = colors.muted, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth(),
        )
    }
}

fun minutes(count: Int): String = if (count == 1) "1 minute" else "$count minutes"

/** A number of minutes as something a reader can picture. An average, and it says so. */
fun goalInPages(goal: Int): String {
    val chars = goal * ReadingEstimates.DEFAULT_WORDS_PER_MINUTE * ReadingEstimates.CHARS_PER_WORD
    val pages = (chars / ReadingEstimates.CHARS_PER_PAGE).toInt().coerceAtLeast(1)
    return if (pages == 1) "About a page a day" else "About $pages pages a day"
}

// ---------------------------------------------------------------------- moments

/**
 * The day's goal, met.
 *
 * The whole screen, because it happens once a day at most and is the point of the
 * number the reader set. Two ways on, and neither is a trick: going back to the book
 * goes back to the book.
 */
@Composable
fun GoalCompleteScreen(
    goalMinutes: Int,
    daysRead: Int,
    onKeepReading: (() -> Unit)?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val quires = Quires.of(daysRead)
    Moment(
        modifier.background(areaBrush()),
        foot = {
            if (onKeepReading != null) {
                AreaButton("Keep reading", onKeepReading)
                TextAction("That's enough for today", onDone, color = Color.White)
            } else {
                AreaButton(QuireStrings.BACK_TO_LIBRARY, onDone)
            }
        },
    ) {
        Gathering(quires.sheets.coerceAtLeast(1), Modifier.width(236.dp))
        Spacer(Modifier.height(20.dp))
        Text(
            "${minutes(goalMinutes)}, done", color = Color.White, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp, lineHeight = 47.sp),
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            if (quires.justBound) "Seven sheets folded. That quire is bound."
            else "Today's sheet is folded. ${
                if (quires.left == 1) "One more day binds the quire."
                else "${quires.left} more days bind the quire."
            }",
            color = Color.White.copy(alpha = 0.92f), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/**
 * A finished book.
 *
 * Written and never shown until now: the reader's Finish button left the book and
 * nothing else happened. It fills the screen with the book's own colour and says one
 * thing. There is no "in 8 hours", because Quire does not know how long one book took.
 */
@Composable
fun BookCompleteScreen(
    bookId: String,
    title: String,
    author: String?,
    coverPath: String?,
    pages: Int,
    onDone: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Moment(
        modifier.background(bookBrush(bookId, coverPath)),
        foot = {
            AreaButton("Pick the next one", onDone, ink = bookTone(bookId, coverPath))
            TextAction("Share this", onShare, color = Color.White)
        },
    ) {
        BookCover(
            bookId = bookId, title = title, coverPath = coverPath, author = author,
            modifier = Modifier.shadow(24.dp, QuireShapes.cover).size(width = 160.dp, height = 235.dp),
        )
        Spacer(Modifier.height(28.dp))
        Text(
            "You finished it", color = Color.White, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (pages > 0) "$title, $pages pages" else title,
            color = Color.White.copy(alpha = 0.92f), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** The frame both moments share: falling paper, one buzz, words in the middle. */
@Composable
private fun Moment(
    modifier: Modifier,
    foot: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    ColourBehindClock(whole = true)
    Box(modifier.fillMaxSize()) {
        PaperFall()
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) { content() }
            Foot(background = Color.Transparent) { foot() }
        }
    }
}
