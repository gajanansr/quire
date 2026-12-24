package app.quire.android.ui.settings

import androidx.annotation.RawRes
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.quire.android.R
import app.quire.android.data.AppSettingsEntity
import app.quire.android.notify.Reminders
import app.quire.android.share.Author
import app.quire.android.share.QuireLinks
import app.quire.android.share.QuireRelease
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.ChoicePill
import app.quire.android.ui.common.GroupTitle
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.QuireCard
import app.quire.android.ui.common.QuireRow
import app.quire.android.ui.common.QuireSheet
import app.quire.android.ui.common.QuireSwitch
import app.quire.android.ui.common.RowLine
import app.quire.android.ui.common.ScreenHead
import app.quire.android.ui.common.SheetTitle
import app.quire.android.ui.common.TabTitle
import app.quire.android.ui.common.pressable
import app.quire.android.ui.habit.GoalPicker
import app.quire.android.ui.habit.minutes
import app.quire.android.ui.theme.Lora
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireColors
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuirePalettes
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.theme.QuireThemeName
import app.quire.android.ui.theme.SourceSerif
import app.quire.android.ui.theme.WorkSans
import app.quire.android.ui.theme.label

/** The pages behind Settings. The front page answers "how is this set?" on its own. */
enum class SettingsPage { REMINDERS, ABOUT, LICENCES }

/**
 * Settings.
 *
 * Three things that can be changed, two that are worth being told, and a way to the
 * rest. It was one long page with the fonts' licences on it, and the switch a reader
 * came for was somewhere in the middle.
 */
@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    theme: QuireThemeName,
    bookCount: Int,
    onGoalChange: (Int) -> Unit,
    onThemeChange: (QuireThemeName) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier,
    /** Whether Android will actually deliver anything Quire posts. */
    canPostNotifications: Boolean = true,
    use24HourClock: Boolean = false,
) {
    var pickingGoal by remember { mutableStateOf(false) }
    var pickingTheme by remember { mutableStateOf(false) }

    Column(
        modifier.fillMaxSize().background(Quire.colors.bg)
            .verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TabTitle("Settings", Modifier.padding(horizontal = 4.dp))

        QuireCard {
            QuireRow(
                QuireStrings.DAILY_GOAL, value = minutes(settings.dailyGoalMinutes),
                icon = QuireIcons.Goal, onClick = { pickingGoal = true },
            )
            RowLine()
            QuireRow(
                "Theme", value = theme.label(), icon = QuireIcons.Light,
                onClick = { pickingTheme = true },
            )
            RowLine()
            QuireRow(
                QuireStrings.REMINDERS_TITLE,
                // The time when they work, and the reason when they do not. A row that
                // reads "On" while Android delivers nothing is how a reader ends up
                // wondering why Quire stopped reminding them.
                value = when (val status = QuireStrings.reminderStatus(settings.remindersEnabled, canPostNotifications)) {
                    QuireStrings.REMINDERS_ON ->
                        Reminders.formatTime(settings.reminderMinuteOfDay, use24HourClock)
                    QuireStrings.REMINDERS_BLOCKED -> "Blocked"
                    else -> status
                },
                icon = QuireIcons.Reminder, onClick = { onOpenPage(SettingsPage.REMINDERS) },
            )
        }

        QuireCard {
            QuireRow(
                "Your books",
                subtitle = when (bookCount) {
                    0 -> "None yet"
                    1 -> "1 book, on this device"
                    else -> "$bookCount books, all on this device"
                },
                icon = QuireIcons.Library,
            )
            RowLine()
            // Worth stating plainly rather than burying in a privacy policy, and
            // true in a way that can be checked: there is no INTERNET permission.
            QuireRow(
                "Private by design", subtitle = "Quire cannot reach the internet",
                icon = QuireIcons.Private,
            )
        }

        QuireCard {
            QuireRow(
                "About Quire", value = QuireRelease.VERSION_NAME, icon = QuireIcons.Book,
                onClick = { onOpenPage(SettingsPage.ABOUT) },
            )
        }
    }

    if (pickingGoal) {
        // Held here until it is set. The old row wrote the database on every tap of
        // the stepper, so stepping from 10 to 25 rewrote the goal fifteen times.
        var goal by remember { mutableIntStateOf(settings.dailyGoalMinutes) }
        QuireSheet({ pickingGoal = false }, gap = 20.dp) {
            SheetTitle(QuireStrings.DAILY_GOAL)
            GoalPicker(goal) { goal = it }
            PrimaryButton(
                "Set ${minutes(goal)}", { pickingGoal = false; onGoalChange(goal) },
                enabled = goal != settings.dailyGoalMinutes,
            )
        }
    }

    if (pickingTheme) {
        QuireSheet({ pickingTheme = false }) {
            SheetTitle("Theme")
            ThemePicker(theme, onThemeChange)
            Text(
                "Changes the whole app, not only the page. E-ink uses greys only.",
                color = Quire.colors.muted, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/**
 * The five themes, each drawn as the page it makes.
 *
 * Every tile draws from [QuirePalettes], so a theme cannot look like one thing here and
 * another once chosen. Used by Settings, which used to cycle through them blind, and by
 * the reader's own sheet.
 */
@Composable
fun ThemePicker(selected: QuireThemeName, onSelect: (QuireThemeName) -> Unit) {
    val colors = Quire.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuireThemeName.entries.forEach { name ->
            val palette = QuirePalettes.of(name)
            val chosen = name == selected
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier.weight(1f).pressable(shape) { onSelect(name) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = name.label()
                        this.selected = chosen
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(62.dp).clip(shape).background(palette.readerBg)
                        .border(
                            if (chosen) 3.dp else 1.dp,
                            if (chosen) colors.accent else colors.border, shape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Aa", color = palette.ink, fontFamily = SourceSerif, fontSize = 22.sp)
                }
                Text(
                    name.label(), maxLines = 1,
                    color = if (chosen) colors.accent else colors.muted,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

// -------------------------------------------------------------------- reminders

@Composable
fun RemindersScreen(
    settings: AppSettingsEntity,
    canPostNotifications: Boolean,
    use24HourClock: Boolean,
    onBack: () -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onTimeChange: (Int) -> Unit,
    onKindsChange: (daily: Boolean, streak: Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    var picking by remember { mutableStateOf(false) }
    val blocked = settings.remindersEnabled && !canPostNotifications

    SettingsSubPage(QuireStrings.REMINDERS_TITLE, onBack, modifier) {
        if (blocked) {
            // The way out, first, because nothing below it can do anything until this
            // is sorted and Quire cannot undo it itself.
            QuireCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(colors.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            QuireIcon(QuireIcons.Reminder, contentDescription = null, tint = colors.accent, size = 22.dp)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            GroupTitle(QuireStrings.REMINDERS_HELD)
                            Text(
                                QuireStrings.REMINDERS_HELD_BODY, color = colors.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    PrimaryButton(QuireStrings.OPEN_PHONE_SETTINGS, onOpenNotificationSettings)
                }
            }
        }

        QuireCard {
            QuireRow(
                QuireStrings.REMINDERS, subtitle = QuireStrings.REMINDERS_HINT,
                onClick = { onRemindersChange(!settings.remindersEnabled) }, chevron = false,
                trailing = {
                    QuireSwitch(settings.remindersEnabled, QuireStrings.REMINDERS, onRemindersChange)
                },
            )
        }

        // Everything below only exists while reminders do. Controls for something
        // switched off are clutter to read past.
        if (settings.remindersEnabled && !blocked) {
            QuireCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            Reminders.formatTime(settings.reminderMinuteOfDay, use24HourClock),
                            color = colors.ink, style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                            modifier = Modifier.weight(1f)
                                .semantics { contentDescription = "${QuireStrings.REMINDER_TIME} ${Reminders.formatTime(settings.reminderMinuteOfDay, use24HourClock)}" },
                        )
                        ChoicePill(QuireStrings.REMINDER_TIME_CHOOSE, selected = false, onClick = { picking = true })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QUICK_TIMES.forEach { minute ->
                            ChoicePill(
                                shortTime(minute, use24HourClock),
                                selected = minute == settings.reminderMinuteOfDay,
                                onClick = { onTimeChange(minute) }, modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            QuireCard {
                QuireRow(
                    QuireStrings.REMINDER_DAILY, subtitle = QuireStrings.REMINDER_DAILY_HINT,
                    onClick = { onKindsChange(!settings.dailyReminderEnabled, settings.streakReminderEnabled) },
                    trailing = {
                        QuireSwitch(settings.dailyReminderEnabled, QuireStrings.REMINDER_DAILY) {
                            onKindsChange(it, settings.streakReminderEnabled)
                        }
                    },
                )
                RowLine()
                QuireRow(
                    QuireStrings.REMINDER_STREAK, subtitle = QuireStrings.REMINDER_STREAK_HINT,
                    onClick = { onKindsChange(settings.dailyReminderEnabled, !settings.streakReminderEnabled) },
                    trailing = {
                        QuireSwitch(settings.streakReminderEnabled, QuireStrings.REMINDER_STREAK) {
                            onKindsChange(settings.dailyReminderEnabled, it)
                        }
                    },
                )
            }
        }

        Text(
            // The promise, where the switch is, rather than only in the invitation the
            // reader saw once weeks ago.
            QuireStrings.REMINDERS_PROMISE, color = colors.muted,
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 8.dp),
        )
    }

    if (picking) {
        TimeSheet(
            settings.reminderMinuteOfDay, use24HourClock, onDismiss = { picking = false },
            onConfirm = { picking = false; onTimeChange(it) },
        )
    }
}

/** A morning, a lunch break, an evening and a bedtime. The clock covers the rest. */
private val QUICK_TIMES = listOf(7 * 60, 12 * 60, 20 * 60, 22 * 60)

/** "8 pm" rather than "8:00 pm", so that four of them fit on the narrowest phone. */
internal fun shortTime(minuteOfDay: Int, use24Hour: Boolean): String {
    val whole = Reminders.formatTime(minuteOfDay, use24Hour)
    return if (use24Hour || minuteOfDay % 60 != 0) whole else whole.replace(":00", "")
}

// ------------------------------------------------------------------------ about

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenLicences: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    SettingsSubPage("About Quire", onBack, modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(88.dp).clip(RoundedCornerShape(26.dp)).background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                QuireIcon(R.drawable.quire_mark, contentDescription = null, tint = colors.buttonText, size = 56.dp)
            }
            Spacer(Modifier.height(14.dp))
            Text(QuireStrings.APP_NAME, color = colors.ink, style = MaterialTheme.typography.headlineMedium)
            Text(
                "Version ${QuireRelease.VERSION_NAME}", color = colors.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "A quire is a gathering of folded sheets, the thing every book is sewn from.",
                color = colors.muted, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 22.dp),
            )
        }

        // Only the addresses that exist. A row that opens a 404 looks like something
        // is being hidden behind it.
        val links = buildList {
            if (QuireLinks.isSet(QuireLinks.PRIVACY_POLICY)) add("Privacy policy" to QuireLinks.PRIVACY_POLICY)
            if (QuireLinks.isSet(QuireLinks.WEBSITE)) add("Website" to QuireLinks.WEBSITE)
            if (QuireLinks.isSet(QuireLinks.SOURCE)) add("Source code" to QuireLinks.SOURCE)
            if (QuireLinks.isSet(QuireLinks.CONTACT_EMAIL)) {
                add("Contact" to QuireLinks.mailto(QuireLinks.CONTACT_EMAIL, "Quire on Android"))
            }
        }
        QuireCard {
            links.forEach { (name, address) ->
                QuireRow(name, onClick = { onOpenLink(address) })
                RowLine()
            }
            QuireRow("Fonts and icons", onClick = onOpenLicences)
        }

        Box(
            Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)
                .pressable(QuireShapes.button) { onOpenLink(Author.SITE) }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Made with love by ${Author.NAME}", color = colors.accent,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/** One borrowed thing, what it looks like, and the licence it came with. */
private data class Borrowed(
    val name: String,
    val licence: String,
    @RawRes val text: Int,
    val face: FontFamily?,
)

/**
 * The fonts and icons, and their licences in full.
 *
 * Both licences ask for their text to travel with the work. It always has, in the app's
 * resources, where no reader could open it: the rows for it did nothing when tapped.
 */
@Composable
fun LicencesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Quire.colors
    var open by remember { mutableStateOf<Borrowed?>(null) }
    val borrowed = remember {
        listOf(
            Borrowed("Source Serif 4", "SIL Open Font License 1.1", R.raw.ofl_license, SourceSerif),
            Borrowed("Work Sans", "SIL Open Font License 1.1", R.raw.ofl_license, WorkSans),
            Borrowed("Lora", "SIL Open Font License 1.1", R.raw.ofl_license, Lora),
            Borrowed("Lucide icons", "ISC License", R.raw.lucide_license, null),
        )
    }
    SettingsSubPage("Fonts and icons", onBack, modifier) {
        QuireCard {
            borrowed.forEachIndexed { i, item ->
                if (i > 0) RowLine()
                QuireRow(
                    item.name, subtitle = item.licence, onClick = { open = item },
                    leading = {
                        Box(Modifier.width(40.dp)) {
                            if (item.face != null) {
                                Text("Aa", color = colors.ink, fontFamily = item.face, fontSize = 25.sp)
                            } else {
                                QuireIcon(QuireIcons.Milestone, contentDescription = null, tint = colors.ink, size = 25.dp)
                            }
                        }
                    },
                )
            }
        }
    }

    open?.let { item ->
        val resources = LocalContext.current.resources
        val text = remember(item) {
            resources.openRawResource(item.text).bufferedReader().use { it.readText() }
        }
        QuireSheet({ open = null }) {
            SheetTitle(item.name)
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                Text(text, color = colors.muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SettingsSubPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxSize().background(Quire.colors.bg)
            .verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHead(title, onBack, Modifier.offset(x = (-8).dp))
        content()
    }
}

// ------------------------------------------------------------------------ clock

/**
 * The fourteen colours Material's clock is painted with.
 *
 * A plain data class rather than Material's own `TimePickerColors` because that one
 * can only be built inside a composition, and the rule it carries — that not one of
 * these fourteen comes from Material's default scheme — is only checkable as an
 * assertion. `ClockColorsTest` holds it against all five palettes.
 */
data class QuireClockColors(
    val clockDial: Color,
    val selector: Color,
    val container: Color,
    val periodSelectorBorder: Color,
    val clockDialSelectedContent: Color,
    val clockDialUnselectedContent: Color,
    val periodSelectorSelectedContainer: Color,
    val periodSelectorUnselectedContainer: Color,
    val periodSelectorSelectedContent: Color,
    val periodSelectorUnselectedContent: Color,
    val timeSelectorSelectedContainer: Color,
    val timeSelectorUnselectedContainer: Color,
    val timeSelectorSelectedContent: Color,
    val timeSelectorUnselectedContent: Color,
) {
    /** Every colour, for a test that wants to walk them without naming each one. */
    fun all(): List<Color> = listOf(
        clockDial, selector, container, periodSelectorBorder,
        clockDialSelectedContent, clockDialUnselectedContent,
        periodSelectorSelectedContainer, periodSelectorUnselectedContainer,
        periodSelectorSelectedContent, periodSelectorUnselectedContent,
        timeSelectorSelectedContainer, timeSelectorUnselectedContainer,
        timeSelectorSelectedContent, timeSelectorUnselectedContent,
    )
}

/**
 * Quire's palette, mapped onto the clock.
 *
 * Every value is a token from [QuireColors]. Left to itself Material paints this
 * control from its own scheme — the exit dialog arrived in lavender for exactly that
 * reason — and a clock in Material purple on the E-ink page would be the one surface
 * in Quire that ignores the theme the reader picked.
 *
 * The selected number sits on the accent and the unselected on the dial, which is
 * what the contrast test measures: on E-ink and Sepia these pairs are the ones that
 * get close, and a dial nobody can read is not a picker.
 */
fun quireClockColors(colors: QuireColors) = QuireClockColors(
    clockDial = colors.bgAlt,
    selector = colors.accent,
    container = colors.card,
    periodSelectorBorder = colors.border,
    clockDialSelectedContent = colors.buttonText,
    clockDialUnselectedContent = colors.ink,
    periodSelectorSelectedContainer = colors.accentSoft,
    periodSelectorUnselectedContainer = colors.card,
    periodSelectorSelectedContent = colors.accent,
    periodSelectorUnselectedContent = colors.muted,
    timeSelectorSelectedContainer = colors.accentSoft,
    timeSelectorUnselectedContainer = colors.bgAlt,
    timeSelectorSelectedContent = colors.accent,
    timeSelectorUnselectedContent = colors.ink,
)

/**
 * A clock face for any minute of the day.
 *
 * Material3's own `TimePickerDialog` is not used: it draws its own title, its own mode
 * toggle and its own buttons, so the frame around the dial would arrive in the
 * platform's colours even with the dial itself corrected. This is the dial, in the same
 * sheet as everything else in Quire.
 *
 * [use24Hour] comes from the system setting rather than a locale guess, so a phone that
 * shows 20:00 is handed a twenty-four hour dial with no am/pm toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSheet(
    minuteOfDay: Int,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = Reminders.hourOf(minuteOfDay),
        initialMinute = Reminders.minuteOf(minuteOfDay),
        is24Hour = use24Hour,
    )
    val clock = quireClockColors(Quire.colors)
    QuireSheet(onDismiss) {
        SheetTitle(QuireStrings.REMINDER_TIME)
        TimePicker(
            state = state,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            colors = TimePickerDefaults.colors(
                clockDialColor = clock.clockDial,
                selectorColor = clock.selector,
                containerColor = clock.container,
                periodSelectorBorderColor = clock.periodSelectorBorder,
                clockDialSelectedContentColor = clock.clockDialSelectedContent,
                clockDialUnselectedContentColor = clock.clockDialUnselectedContent,
                periodSelectorSelectedContainerColor = clock.periodSelectorSelectedContainer,
                periodSelectorUnselectedContainerColor = clock.periodSelectorUnselectedContainer,
                periodSelectorSelectedContentColor = clock.periodSelectorSelectedContent,
                periodSelectorUnselectedContentColor = clock.periodSelectorUnselectedContent,
                timeSelectorSelectedContainerColor = clock.timeSelectorSelectedContainer,
                timeSelectorUnselectedContainerColor = clock.timeSelectorUnselectedContainer,
                timeSelectorSelectedContentColor = clock.timeSelectorSelectedContent,
                timeSelectorUnselectedContentColor = clock.timeSelectorUnselectedContent,
            ),
        )
        val chosen = Reminders.minuteOfDay(state.hour, state.minute)
        // The button says the time it will set, so a dial left on "am" is caught here
        // rather than at eight the next morning.
        PrimaryButton("Set ${Reminders.formatTime(chosen, use24Hour)}", { onConfirm(chosen) })
    }
}
