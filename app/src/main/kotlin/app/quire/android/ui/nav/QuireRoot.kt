package app.quire.android.ui.nav

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.quire.android.data.AppSettingsEntity
import app.quire.android.data.BookRepository
import app.quire.android.data.BookmarkWithBook
import app.quire.android.data.HabitRepository
import app.quire.android.data.HabitSummary
import app.quire.android.data.LibraryBook
import app.quire.android.notify.BookInProgress
import app.quire.android.notify.ReminderCopy
import app.quire.android.notify.ReminderFacts
import app.quire.android.notify.ReminderKind
import app.quire.android.notify.ReminderPermission
import app.quire.android.notify.ReminderWords
import app.quire.android.notify.Reminders
import app.quire.android.share.Author
import app.quire.android.share.ShareIntents
import app.quire.android.share.Sharing
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.bookmarks.BookmarksScreen
import app.quire.android.ui.bookmarks.noteDraftOf
import app.quire.android.ui.common.BehindTheClock
import app.quire.android.ui.common.ClockStrip
import app.quire.android.ui.common.DangerButton
import app.quire.android.ui.common.ErrorState
import app.quire.android.ui.common.LocalBehindTheClock
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.QuireAsk
import app.quire.android.ui.common.SystemBarInk
import app.quire.android.ui.common.TextAction
import app.quire.android.ui.common.Toast
import app.quire.android.ui.details.BookDetailsScreen
import app.quire.android.ui.details.BookDetailsState
import app.quire.android.ui.habit.BookCompleteScreen
import app.quire.android.ui.habit.GoalCompleteScreen
import app.quire.android.ui.habit.GoalScreen
import app.quire.android.ui.habit.LevelScreen
import app.quire.android.ui.habit.MilestonesScreen
import app.quire.android.ui.habit.StreakScreen
import app.quire.android.ui.importing.AddBookSheet
import app.quire.android.ui.importing.BookReadyScreen
import app.quire.android.ui.importing.ImportProgressScreen
import app.quire.android.ui.library.LibraryScreen
import app.quire.android.ui.library.LibraryState
import app.quire.android.ui.note.NoteDraft
import app.quire.android.ui.note.NoteEdit
import app.quire.android.ui.note.NoteOutcome
import app.quire.android.ui.note.NoteSheet
import app.quire.android.ui.notify.ReminderInviteScreen
import app.quire.android.ui.onboarding.OnboardingGuide
import app.quire.android.ui.onboarding.OnboardingGuideScreen
import app.quire.android.ui.reader.ContentsSheet
import app.quire.android.ui.reader.PdfFallbackScreen
import app.quire.android.ui.reader.ReaderHost
import app.quire.android.ui.settings.AboutScreen
import app.quire.android.ui.settings.LicencesScreen
import app.quire.android.ui.settings.RemindersScreen
import app.quire.android.ui.settings.SettingsPage
import app.quire.android.ui.settings.SettingsScreen
import app.quire.android.ui.share.ShareCard
import app.quire.android.ui.share.ShareSheet
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireTheme
import app.quire.android.ui.theme.QuireThemeName
import app.quire.android.ui.theme.highlightColourNamed
import app.quire.android.work.ImportProgress
import app.quire.core.model.ChapterRef
import app.quire.core.model.FailureReason
import app.quire.core.model.PagePosition
import app.quire.core.model.ReadingPosition
import app.quire.core.reading.ReadingEstimates
import java.io.File
import java.util.Calendar
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The top-level screen switch.
 *
 * A `when` over a small enum rather than a navigation library: three destinations,
 * no deep links yet, and a graph would be more machinery than the problem has.
 */
@Composable
fun QuireRoot(
    repository: BookRepository,
    habitRepository: HabitRepository,
    importProgress: ImportProgress?,
    theme: QuireThemeName = QuireThemeName.PAPER,
    onThemeChange: (QuireThemeName) -> Unit = {},
    onChooseFile: () -> Unit,
    onDismissImport: () -> Unit,
    /** A destination a home-screen widget asked for, not yet taken. */
    pendingHabitScreen: HabitScreen? = null,
    onHabitScreenOpened: () -> Unit = {},
    /**
     * Turns reminders on, raising the system prompt if that is what is needed.
     *
     * Supplied by the Activity because a runtime permission needs an
     * `ActivityResultLauncher`, which only an Activity can register.
     */
    onEnableReminders: () -> Unit = {},
    onDisableReminders: () -> Unit = {},
    /** Re-enqueues the pending job so a changed time takes effect tonight. */
    onRescheduleReminders: () -> Unit = {},
    /** Opens Quire's own page in system notification settings. */
    onOpenNotificationSettings: () -> Unit = {},
    /** Whether the OS will currently deliver anything Quire posts. */
    canPostNotifications: Boolean = true,
) {
    var destination by remember { mutableStateOf(QuireDestination.LIBRARY) }
    var settingsPage by remember { mutableStateOf<SettingsPage?>(null) }
    var marksOf by remember { mutableStateOf<String?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var openBookId by remember { mutableStateOf<String?>(null) }
    var readingBookId by remember { mutableStateOf<String?>(null) }
    // Where the Reader should open, when somewhere in particular was asked for.
    var openAt by remember { mutableStateOf<ReadingPosition?>(null) }
    var scan by remember { mutableStateOf<OpenScan?>(null) }
    var details by remember { mutableStateOf(BookDetailsState()) }
    // Bumped when a book's place is changed from its own page, which nothing else on
    // this screen would notice.
    var detailsVersion by remember { mutableStateOf(0) }
    var contentsOf by remember { mutableStateOf<List<ChapterRef>?>(null) }

    val library by remember(repository) {
        repository.observeLibrary().map { LibraryState(books = it, loading = false) }
    }.collectAsState(initial = LibraryState())

    val bookmarks by remember(repository) { repository.observeAllBookmarks() }
        .collectAsState(initial = emptyList())

    val habits by remember(habitRepository) { habitRepository.observeSummary() }
        .collectAsState(initial = HabitSummary())

    // Read again when the reader comes back from the book. It used to be read once, on
    // the way in, so an hour's reading came back to a page still saying 0%.
    LaunchedEffect(openBookId, readingBookId, scan, detailsVersion, habits.goalMinutes) {
        val id = openBookId
        when {
            id == null -> details = BookDetailsState()
            readingBookId == null && scan == null ->
                details = loadDetails(repository, id, habits.goalMinutes)
        }
    }

    var habitScreen by remember { mutableStateOf<HabitScreen?>(null) }

    // A widget tap. Taken once and handed back, rather than treated as a start
    // destination: the reader can leave the streak screen and tap the widget again,
    // and a value that never changed would not bring them back the second time.
    LaunchedEffect(pendingHabitScreen) {
        pendingHabitScreen?.let {
            destination = QuireDestination.LIBRARY
            settingsPage = null
            marksOf = null
            openBookId = null
            readingBookId = null
            scan = null
            habitScreen = it
            onHabitScreenOpened()
        }
    }

    var shareCard by remember { mutableStateOf<ShareCard?>(null) }

    /** The note the reader has open from the Bookmarks list, or null. */
    var editingNote by remember { mutableStateOf<NoteDraft?>(null) }
    /** The mark just taken off, for as long as it can still be put back. */
    var removedMark by remember { mutableStateOf<BookmarkWithBook?>(null) }
    var goalJustReached by remember { mutableStateOf(false) }
    var justFinishedId by remember { mutableStateOf<String?>(null) }
    var lastReadId by remember { mutableStateOf<String?>(null) }
    var offerReminders by remember { mutableStateOf(false) }
    // Set the moment the reader leaves the guide, so the last tap does not leave it
    // on screen for the frame or two before the stored flag comes back.
    var onboardingSeen by remember { mutableStateOf(false) }
    var guidePage by remember { mutableStateOf(0) }
    var pendingGoal by remember { mutableStateOf(HabitRepository.RECOMMENDED_GOAL) }

    // Null until the database answers, deliberately. A default `AppSettingsEntity()`
    // has `onboarded = false`, so every cold start rendered the onboarding screen for
    // the frame or two before the real row arrived — a reader who has used Quire for
    // months was greeted with "A quiet place to read / Get Started" each time they
    // opened it. The honest state before the answer is "not known yet", and the
    // screen for that is the empty page below rather than a guess.
    val storedSettings by remember(habitRepository) { habitRepository.observeSettings() }
        .collectAsState(initial = null)
    val settings = storedSettings ?: AppSettingsEntity()

    var confirmExit by remember { mutableStateOf(false) }
    var confirmRemoveBook by remember { mutableStateOf<String?>(null) }
    val activity = LocalActivity.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val use24Hour = DateFormat.is24HourFormat(context)

    /**
     * Opens a book the way that book can be read: laid out, or page by page for a scan
     * whose words could not be got at.
     */
    fun read(book: LibraryBook, at: ReadingPosition? = null) {
        if (!book.reflowFailed) {
            openAt = at
            readingBookId = book.id
            lastReadId = book.id
            return
        }
        scope.launch {
            val file = repository.originalFileOf(book.id) ?: return@launch
            val from = repository.progressOf(book.id)
            repository.markOpened(book.id)
            scan = OpenScan(book.id, book.title, file, PagePosition.pageOf(from))
            lastReadId = book.id
        }
    }

    fun read(bookId: String, at: ReadingPosition? = null) {
        library.books.firstOrNull { it.id == bookId }?.let { read(it, at) }
    }

    fun openMark(entry: BookmarkWithBook) {
        val mark = entry.bookmark
        // The mark, not the last place read. Tapping a passage used to open the book
        // wherever it had been left, which is the one place the reader was not asking
        // to go.
        read(mark.bookId, ReadingPosition(mark.chapterIndex, mark.blockIndex, mark.charOffset))
    }

    // Whether the invitation is the screen in front of the reader, rather than
    // merely pending. The rule is in [invitationVisible] where a test can read it,
    // and it is used by both the screen switch below and the Back handler.
    val invitePending = invitationVisible(
        offered = offerReminders,
        onboarded = settings.onboarded,
        readingBookId = readingBookId,
        readingOriginal = scan != null,
        importing = importProgress != null,
        importFailed = importProgress?.failureReason != null,
        goalJustReached = goalJustReached,
        bookJustFinished = justFinishedId != null,
    )

    // One Back rule for the whole app, and it lives in [back] where a test can read
    // it. Every screen below is a `when` branch over these same variables, so Back
    // is that `when` in reverse rather than a second opinion about it.
    BackHandler(enabled = !confirmExit) {
        // The full-screen moments sit over everything, so Back answers them first. It
        // used to reach past them and close whatever was underneath.
        if (justFinishedId != null && scan == null) {
            justFinishedId = null
            return@BackHandler
        }
        if (goalJustReached) {
            goalJustReached = false
            return@BackHandler
        }
        if (importProgress != null) {
            onDismissImport()
            return@BackHandler
        }
        if (invitePending) {
            // Backing out of the offer is a "no thanks" like any other, and it is
            // recorded as one. Leaving the flag unset would bring the question back
            // the next time a session recorded minutes, which is the definition of
            // nagging about not being allowed to nag.
            offerReminders = false
            scope.launch { habitRepository.markRemindersAsked() }
            return@BackHandler
        }
        val here = NavSnapshot(
            readingOriginal = scan != null,
            readingBookId = readingBookId,
            openBookId = openBookId,
            habitScreen = habitScreen,
            destination = destination,
            settingsPage = settingsPage,
            marksOf = marksOf,
        )
        when (val action = back(here)) {
            is BackAction.Pop -> {
                val next = action.next
                if (!next.readingOriginal) scan = null
                readingBookId = next.readingBookId
                openBookId = next.openBookId
                habitScreen = next.habitScreen
                destination = next.destination
                settingsPage = next.settingsPage
                marksOf = next.marksOf
            }

            BackAction.ConfirmExit -> confirmExit = true
        }
    }

    // Read again on every return to a tab rather than once for the life of the app, or
    // a phone left open overnight says good evening to somebody eating breakfast.
    val hour = remember(destination, readingBookId, habitScreen) {
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }

    val behindTheClock = remember { BehindTheClock() }

    QuireTheme(theme) {
        CompositionLocalProvider(LocalBehindTheClock provides behindTheClock) {
        SystemBarInk(behindTheClock)
        // No status-bar padding here. Each screen keeps its own words clear of the
        // clock, because on half of them the colour is meant to run up behind it.
        Box(Modifier.fillMaxSize()) {

            val failure = importProgress?.failureReason?.let(::failureReasonOf)
            // Held back while a scan is still open: its last page has only just come
            // into view, and the reader has not read it yet.
            val justFinished = library.books
                .firstOrNull { it.id == justFinishedId }?.takeIf { scan == null }
            val imported = importProgress?.takeIf { it.finished }?.bookId
                ?.let { id -> library.books.firstOrNull { it.id == id } }

            when {
                // Nothing at all until the settings row has been read. One blank
                // frame on the theme's own ground is invisible; guessing wrong and
                // showing onboarding to an existing reader is not. The rule lives in
                // [OnboardingGuide.guideVisible] where a test can reach it, and the
                // null check below is the same one stated twice on purpose.
                storedSettings == null -> Unit

                // The opening guide, once, on the first launch after an install.
                // `guideSeen` is written the moment the reader leaves it — read or
                // skipped — so closing Quire between here and the goal picker does
                // not bring it back.
                OnboardingGuide.guideVisible(storedSettings, onboardingSeen) ->
                    OnboardingGuideScreen(
                        index = guidePage,
                        onNext = {
                            when (val next = OnboardingGuide.next(guidePage)) {
                                null -> {
                                    onboardingSeen = true
                                    scope.launch { habitRepository.markGuideSeen() }
                                }

                                else -> guidePage = next
                            }
                        },
                        onSkip = {
                            onboardingSeen = true
                            scope.launch { habitRepository.markGuideSeen() }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )

                OnboardingGuide.goalVisible(storedSettings, onboardingSeen) -> GoalScreen(
                    selected = pendingGoal,
                    onSelect = { pendingGoal = it },
                    onContinue = { scope.launch { habitRepository.setDailyGoal(pendingGoal) } },
                    modifier = Modifier.fillMaxSize(),
                )

                // Ahead of the goal, which the same sitting may well have met too. The
                // book is the bigger of the two, and the goal is still there after it.
                justFinished != null -> BookCompleteScreen(
                    bookId = justFinished.id,
                    title = justFinished.title,
                    author = justFinished.author,
                    coverPath = justFinished.coverPath,
                    pages = ReadingEstimates.pageCount(justFinished.totalChars),
                    onDone = { justFinishedId = null },
                    onShare = {
                        shareCard = aboutTheBook(justFinished, occasion = "Just finished")
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                goalJustReached -> GoalCompleteScreen(
                    goalMinutes = habits.goalMinutes,
                    daysRead = habits.daysRead,
                    // Only while there is something to go back to. A reader who met the
                    // goal on the last page of a book has nothing left in it to keep
                    // reading.
                    onKeepReading = library.books
                        .firstOrNull { it.id == lastReadId && !it.finished }
                        ?.let { book -> { goalJustReached = false; read(book) } },
                    onDone = { goalJustReached = false },
                    modifier = Modifier.fillMaxSize(),
                )

                // An import in flight owns the screen: the handoff shows it as a
                // full view, not a banner over the Library.
                failure != null -> ErrorState(
                    reason = failure,
                    onTryAnother = { onDismissImport(); showAddSheet = true },
                    onLeave = onDismissImport,
                    modifier = Modifier.fillMaxSize(),
                )

                imported != null -> BookReadyScreen(
                    bookId = imported.id,
                    title = imported.title,
                    author = imported.author,
                    coverPath = imported.coverPath,
                    // Opens it. "Read now" used to put the reader back in the Library
                    // to find the book for themselves.
                    onReadNow = { onDismissImport(); read(imported) },
                    onLeave = onDismissImport,
                    modifier = Modifier.fillMaxSize(),
                )

                importProgress != null -> ImportProgressScreen(
                    stage = importProgress.stage,
                    pagesDone = importProgress.pagesDone,
                    pagesTotal = importProgress.pagesTotal,
                    onLeave = onDismissImport,
                    modifier = Modifier.fillMaxSize(),
                )

                scan != null -> {
                    val open = scan!!
                    PdfFallbackScreen(
                        file = open.file,
                        title = open.title,
                        onBack = { scan = null },
                        modifier = Modifier.fillMaxSize(),
                        initialPage = open.page,
                        onPageCount = { open.pages = it },
                        // A scan is read by page, so that is what its position is. The
                        // same storage as every other book, holding the one unit this
                        // one divides into.
                        onPageChanged = { page ->
                            scope.launch {
                                repository.saveProgress(
                                    open.bookId, PagePosition.of(page), open.progressAt(page),
                                )
                            }
                        },
                        onEndSeen = {
                            scope.launch {
                                if (repository.finish(open.bookId)) {
                                    habitRepository.recordBookFinished()
                                    justFinishedId = open.bookId
                                }
                            }
                        },
                    )
                }

                readingBookId != null -> ReaderHost(
                    repository = repository,
                    habitRepository = habitRepository,
                    bookId = readingBookId!!,
                    onGoalReached = { goalJustReached = true },
                    onSessionRecorded = { minutes ->
                        if (ReminderPermission.shouldInvite(settings, minutes)) {
                            offerReminders = true
                        }
                    },
                    theme = theme,
                    onThemeChange = onThemeChange,
                    onExit = { readingBookId = null },
                    onShareQuote = { shareCard = it },
                    openAt = openAt,
                    onFinished = { firstTime ->
                        if (firstTime) justFinishedId = readingBookId
                        readingBookId = null
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                // Below the Reader, deliberately. A session is also flushed when the
                // app goes to the background, so a reader who locks their phone
                // mid-chapter would otherwise come back to this question instead of
                // to their book. Here it waits until they have actually left.
                invitePending -> ReminderInviteScreen(
                    time = Reminders.formatTime(settings.reminderMinuteOfDay, use24Hour),
                    minuteOfDay = settings.reminderMinuteOfDay,
                    use24Hour = use24Hour,
                    sample = sampleReminder(settings, habits, library.inHand),
                    onTimeChange = { minute ->
                        scope.launch { habitRepository.setReminderTime(minute) }
                    },
                    onAccept = { offerReminders = false; onEnableReminders() },
                    onDecline = {
                        offerReminders = false
                        // Asked, and answered. The flag is set on a "no" exactly as
                        // it is on a yes, so declining is something the reader does
                        // once rather than something they keep having to do.
                        scope.launch { habitRepository.markRemindersAsked() }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                openBookId != null && !details.loading -> BookDetailsScreen(
                    state = details,
                    markCount = bookmarks.count { it.bookmark.bookId == details.id },
                    onBack = { openBookId = null },
                    onContinue = { read(details.id) },
                    onReadOriginal = { read(details.id) },
                    onOpenContents = {
                        val id = details.id
                        scope.launch { contentsOf = repository.chapterIndex(id) }
                    },
                    onOpenBookmarks = {
                        marksOf = details.id
                        openBookId = null
                        destination = QuireDestination.BOOKMARKS
                    },
                    onShare = {
                        shareCard = library.books.firstOrNull { it.id == details.id }
                            ?.let { aboutTheBook(it) }
                    },
                    onFinish = {
                        val id = details.id
                        scope.launch {
                            if (repository.finish(id)) {
                                habitRepository.recordBookFinished()
                                justFinishedId = id
                            }
                            detailsVersion++
                        }
                    },
                    onStartOver = {
                        val id = details.id
                        scope.launch {
                            repository.startOver(id)
                            detailsVersion++
                            read(id, ReadingPosition.START)
                        }
                    },
                    onRemove = { confirmRemoveBook = details.id },
                    modifier = Modifier.fillMaxSize(),
                )

                habitScreen == HabitScreen.STREAK -> StreakScreen(
                    summary = habits,
                    onBack = { habitScreen = null },
                    onRead = {
                        habitScreen = null
                        val next = library.inHand
                        if (next != null) read(next) else showAddSheet = true
                    },
                    onOpenMilestones = { habitScreen = HabitScreen.MILESTONES },
                    onOpenLevel = { habitScreen = HabitScreen.LEVEL },
                    onShare = {
                        shareCard = ShareCard.Streak(
                            days = habits.currentStreak,
                            week = habits.week(),
                            goalMinutes = habits.goalMinutes,
                            daysRead = habits.daysRead,
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                habitScreen == HabitScreen.MILESTONES -> MilestonesScreen(
                    summary = habits,
                    onBack = { habitScreen = HabitScreen.STREAK },
                    modifier = Modifier.fillMaxSize(),
                )

                habitScreen == HabitScreen.LEVEL -> LevelScreen(
                    summary = habits,
                    onBack = { habitScreen = HabitScreen.STREAK },
                    modifier = Modifier.fillMaxSize(),
                )

                destination == QuireDestination.LIBRARY -> LibraryScreen(
                    state = library,
                    habits = habits,
                    hourOfDay = hour,
                    onOpenBook = { openBookId = it },
                    onRead = { read(it) },
                    onAddBook = { showAddSheet = true },
                    onOpenStreak = { habitScreen = HabitScreen.STREAK },
                    kept = bookmarks,
                    onOpenMark = ::openMark,
                    modifier = Modifier.fillMaxSize(),
                )

                destination == QuireDestination.BOOKMARKS -> BookmarksScreen(
                    bookmarks = bookmarks,
                    covers = library.books.associate { it.id to it.coverPath },
                    onlyBookId = marksOf,
                    onShowAllBooks = { marksOf = null },
                    onOpen = ::openMark,
                    onShare = { entry ->
                        shareCard = ShareCard.Quote(
                            bookId = entry.bookmark.bookId,
                            bookTitle = entry.bookTitle,
                            author = library.books
                                .firstOrNull { it.id == entry.bookmark.bookId }?.author,
                            text = entry.bookmark.snippet,
                            chapterLabel = "Chapter ${entry.bookmark.chapterIndex + 1}",
                        )
                    },
                    onNote = { entry -> editingNote = noteDraftOf(entry) },
                    onRecolour = { id, colour ->
                        scope.launch { repository.recolourHighlight(id, colour) }
                    },
                    onRemove = { entry ->
                        scope.launch {
                            repository.removeBookmark(entry.bookmark.id)
                            removedMark = entry
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                settingsPage == SettingsPage.REMINDERS -> RemindersScreen(
                    settings = settings,
                    canPostNotifications = canPostNotifications,
                    use24HourClock = use24Hour,
                    onBack = { settingsPage = null },
                    // Enabling routes through the Activity because it may need the
                    // system prompt; disabling cancels the pending job as well as
                    // clearing the flag, so off is off now rather than at the next
                    // scheduled wake-up.
                    onRemindersChange = { wanted ->
                        if (wanted) onEnableReminders() else onDisableReminders()
                    },
                    onTimeChange = { minute ->
                        scope.launch {
                            habitRepository.setReminderTime(minute)
                            // The pending job carries the old delay, so the new time
                            // only means anything once the job is replaced. Without
                            // this the change would take effect a day late.
                            onRescheduleReminders()
                        }
                    },
                    onKindsChange = { daily, streak ->
                        scope.launch { habitRepository.setReminderKinds(daily, streak) }
                    },
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    modifier = Modifier.fillMaxSize(),
                )

                settingsPage == SettingsPage.ABOUT -> AboutScreen(
                    onBack = { settingsPage = null },
                    // Every external address goes out the same door: an ACTION_VIEW
                    // handed to whatever the reader uses. Quire has no INTERNET
                    // permission and fetches none of these itself.
                    onOpenLink = { url -> Sharing.start(context, ShareIntents.view(url)) },
                    onOpenLicences = { settingsPage = SettingsPage.LICENCES },
                    modifier = Modifier.fillMaxSize(),
                )

                settingsPage == SettingsPage.LICENCES -> LicencesScreen(
                    onBack = { settingsPage = SettingsPage.ABOUT },
                    modifier = Modifier.fillMaxSize(),
                )

                else -> SettingsScreen(
                    settings = settings,
                    theme = theme,
                    bookCount = library.books.size,
                    onGoalChange = { scope.launch { habitRepository.setDailyGoal(it) } },
                    onThemeChange = onThemeChange,
                    onOpenPage = { settingsPage = it },
                    canPostNotifications = canPostNotifications,
                    use24HourClock = use24Hour,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            val inTheReader = readingBookId != null || scan != null
            if (!behindTheClock.onColour && !inTheReader) ClockStrip()

            // On the three tabs and nowhere else. Anything opened from one has its own
            // way back, and a pill over it would offer to leave by a second door.
            val onATab = importProgress == null && openBookId == null && !inTheReader &&
                habitScreen == null && settingsPage == null && settings.onboarded &&
                !goalJustReached && justFinished == null && !invitePending
            Column(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RemovedMark(
                    removedMark.takeIf { onATab },
                    onUndo = { mark ->
                        removedMark = null
                        scope.launch { repository.restoreBookmark(mark.bookmark) }
                    },
                    onGone = { removedMark = null },
                )
                if (onATab) {
                    QuirePillNav(
                        current = destination,
                        onSelect = { destination = it; marksOf = null },
                        modifier = Modifier.padding(bottom = 18.dp),
                    )
                }
            }

            contentsOf?.let { chapters ->
                ContentsSheet(
                    chapters = chapters,
                    currentIndex = details.chapterIndex,
                    onSelect = { index ->
                        contentsOf = null
                        read(details.id, ReadingPosition(index, 0, 0))
                    },
                    onDismiss = { contentsOf = null },
                )
            }

            shareCard?.let { card ->
                ShareSheet(card = card, onDismiss = { shareCard = null })
            }

            // The same sheet the Reader opens, reached from the list instead of from
            // the page. Two routes into one sheet rather than two sheets: the rules
            // about what saving does are where notes are lost, and one set of them is
            // the only way both places obey the same ones.
            editingNote?.let { draft ->
                NoteSheet(
                    draft = draft,
                    colour = highlightColourNamed(
                        bookmarks.firstOrNull { it.bookmark.id == draft.bookmarkId }
                            ?.bookmark?.highlightColour.orEmpty(),
                    ),
                    onTextChange = { editingNote = draft.copy(text = it) },
                    onDismiss = { editingNote = null },
                    onDelete = {
                        val id = draft.bookmarkId
                        editingNote = null
                        if (id != null) scope.launch { repository.setNote(id, "") }
                    },
                    onSave = {
                        val id = draft.bookmarkId
                        val outcome = NoteEdit.outcome(draft)
                        val text = draft.text
                        editingNote = null
                        // Every row reached from this screen already exists, so both
                        // outcomes are the same call — unlike the Reader, which may
                        // have to create the mark the note hangs on.
                        if (id != null && outcome != NoteOutcome.NOTHING) {
                            scope.launch { repository.setNote(id, text) }
                        }
                    },
                )
            }

            confirmRemoveBook?.let { removingId ->
                // Asked, because it cannot be undone. The title names the book and the
                // body says what goes and what does not; "are you sure?" would tell the
                // reader nothing they did not already know.
                QuireAsk(
                    title = QuireStrings.removeBookTitle(details.title),
                    body = QuireStrings.REMOVE_BOOK_BODY,
                    onDismiss = { confirmRemoveBook = null },
                ) {
                    DangerButton(QuireStrings.REMOVE, {
                        confirmRemoveBook = null
                        // Leave the book's own page first: it is about to stop
                        // existing, and its details would be read from a row that
                        // is no longer there.
                        openBookId = null
                        scope.launch { repository.delete(removingId) }
                    })
                    TextAction(QuireStrings.KEEP_IT, { confirmRemoveBook = null })
                }
            }

            if (confirmExit) {
                QuireAsk(
                    title = QuireStrings.CLOSE_QUIRE,
                    body = QuireStrings.CLOSE_QUIRE_HINT,
                    onDismiss = { confirmExit = false },
                ) {
                    PrimaryButton(QuireStrings.KEEP_READING, { confirmExit = false })
                    TextAction(
                        QuireStrings.CLOSE, { activity?.finish() }, color = Quire.colors.accent,
                    )
                }
            }

            if (showAddSheet) {
                AddBookSheet(
                    onChooseFile = { showAddSheet = false; onChooseFile() },
                    onDismiss = { showAddSheet = false },
                )
            }
        }
        }
    }
}

/** A scanned book open in the page-by-page viewer. */
private class OpenScan(
    val bookId: String,
    val title: String,
    val file: File,
    /** The page to open at. Not updated: the viewer keeps its own place after that. */
    val page: Int,
) {
    /** Known once the file has been read. */
    var pages: Int = 0

    fun progressAt(page: Int): Double = scanProgress(page, pages)
}

/**
 * How far through a scan a page is.
 *
 * Never 1.0. Finished is something the viewer says when the last page is seen, and a
 * book that finished itself by rounding would skip the moment that comes with it.
 */
internal fun scanProgress(page: Int, pages: Int): Double =
    if (pages <= 1) 0.0 else (page.toDouble() / pages).coerceIn(0.0, 0.99)

/** A card about a book, rather than about words the reader chose from it. */
private fun aboutTheBook(book: LibraryBook, occasion: String = "") = ShareCard.Quote(
    bookId = book.id,
    bookTitle = book.title,
    author = book.author,
    // No passage. Quoting the first paragraph, or the publisher's blurb, would be Quire
    // choosing words the reader did not.
    text = "",
    chapterLabel = "",
    coverPath = book.coverPath,
    occasion = occasion,
)

/**
 * The reminder this reader would get, for the screen that offers it.
 *
 * Written by the same code that writes the real one, about the book they are really
 * reading. An invented example would be promising something else.
 */
private fun sampleReminder(
    settings: AppSettingsEntity,
    habits: HabitSummary,
    book: LibraryBook?,
): ReminderCopy = ReminderWords.pick(
    ReminderKind.DAILY,
    ReminderFacts(
        remindersEnabled = true,
        dailyEnabled = true,
        streakEnabled = true,
        canPost = true,
        today = habits.today,
        minutesToday = 0,
        goalMinutes = habits.goalMinutes,
        currentStreak = habits.currentStreak,
        lastReminderDay = 0,
        minuteOfDay = settings.reminderMinuteOfDay,
        reminderMinuteOfDay = settings.reminderMinuteOfDay,
        minutesSinceLastPageTurn = null,
        book = book?.takeIf { it.started && !it.finished }?.let {
            BookInProgress(it.title, chapterLabel = null, (it.progress * 100).roundToInt())
        },
    ),
)

/** "Removed", and the few seconds in which it need not have been. */
@Composable
private fun RemovedMark(
    mark: BookmarkWithBook?,
    onUndo: (BookmarkWithBook) -> Unit,
    onGone: () -> Unit,
) {
    var shown by remember { mutableStateOf(mark) }
    LaunchedEffect(mark) {
        if (mark != null) {
            shown = mark
            delay(5_000)
            onGone()
        }
    }
    AnimatedVisibility(
        visible = mark != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        Toast(
            QuireStrings.MARK_REMOVED, Modifier.padding(bottom = 14.dp),
            action = QuireStrings.UNDO, onAction = { (mark ?: shown)?.let(onUndo) },
        )
    }
}

/**
 * Reads what Book Details needs for one book.
 *
 * Only the current chapter is loaded from disk. Reading every chapter to fill in a
 * subtitle would defeat the point of storing them separately.
 */
private suspend fun loadDetails(
    repository: BookRepository,
    bookId: String,
    dailyGoalMinutes: Int,
): BookDetailsState {
    val entity = repository.find(bookId) ?: return BookDetailsState(loading = false)
    val position = repository.progressOf(bookId)
    val chapterTitle = repository.loadChapter(bookId, position.chapterIndex)?.title
    return BookDetailsState.from(
        entity = entity,
        progress = repository.storedProgress(bookId) ?: 0.0,
        chapterIndex = position.chapterIndex,
        chapterTitle = chapterTitle,
        dailyGoalMinutes = dailyGoalMinutes,
    )
}

/**
 * Turns the worker's failure string back into a reason.
 *
 * WorkManager output data is strings, so this crosses a stringly-typed boundary.
 * An unrecognised value maps to a generic failure rather than crashing — a reason
 * added later should degrade to a vague message, not an exception.
 */
private fun failureReasonOf(name: String): FailureReason =
    FailureReason.entries.firstOrNull { it.name == name } ?: FailureReason.EXTRACTION_FAILED

/** The habit screens, which sit above the tab destinations rather than beside them. */
enum class HabitScreen { STREAK, MILESTONES, LEVEL }
