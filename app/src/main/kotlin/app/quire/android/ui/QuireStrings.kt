package app.quire.android.ui

import app.quire.core.habit.Quires
import app.quire.core.model.FailureReason

/**
 * Every user-facing string.
 *
 * Gathered in one place so the app says one thing one way, and so no
 * enum name or technical term can leak into the interface by accident — the brief
 * is explicit that the user should never see the machinery.
 */
object QuireStrings {

    // Controls that are an icon on screen. A screen reader has nothing else to
    // announce for these, so the description is the only name they have.
    const val BACK = "Back"
    const val SHARE = "Share"
    const val BOOKMARK = "Bookmark"
    const val CONTENTS = "Contents"
    const val TYPOGRAPHY = "Type"
    const val FINISH = "Finish"

    // Library
    const val CONTINUE_READING = "Continue reading"
    const val START_READING = "Start reading"
    const val YOUR_BOOKS = "Your books"
    const val LIBRARY_EMPTY = "Your shelf is empty"
    const val LIBRARY_EMPTY_HINT =
        "Add an EPUB, PDF or TXT from your phone and it opens here."
    // The leading "+" is drawn by QuireIcons.Add now, not spelled in the copy.
    const val ADD_BOOK = "Add a book"
    const val KEPT_LINE = "A line you kept"
    const val ANOTHER_LINE = "Show another line"
    const val PICK_FOR_ME = "Pick one for me"

    // Import
    const val ADD_BOOK_TITLE = "Add a book"
    const val CHOOSE_A_FILE = "Choose a file"
    const val ADD_BOOK_BODY =
        "EPUB, PDF or TXT. Quire keeps its own copy, so you can move or delete the " +
            "file afterwards."
    const val SUPPORTED_EXPLAINER = "Quire supports EPUB, PDF, and TXT files."
    const val PREPARING = "Folding your book"
    const val EXTRACTING_TEXT = "Extracting text"
    const val DETECTING_CHAPTERS = "Detecting chapters"
    const val BOOK_READY = "Your book is ready"
    const val IMPORT_CARRIES_ON = "You can leave, this carries on."
    const val BACK_TO_LIBRARY = "Back to library"
    const val READ_NOW = "Read now"

    // Errors
    const val ERROR_TITLE = "This file won't open"
    const val ERROR_LOCKED = "This file is locked"
    const val ERROR_SPACE = "Not enough space"
    const val TRY_AGAIN = "Try again"
    const val TRY_ANOTHER_FILE = "Try another file"
    const val READ_ORIGINAL_PDF = "Read original PDF"

    // A scanned book is pictures of pages, not text. Said plainly, and said as a
    // fact about the file rather than as an apology or an error: nothing has gone
    // wrong, and the reader has not lost anything they ever had.
    const val ORIGINAL_PAGES = "Original pages"
    const val SCANNED_TITLE = "This book is a scan"
    const val SCANNED_EXPLAINER =
        "Its pages are pictures, so Quire shows them as they were printed. Type size, " +
            "themes and chapters don't apply here."
    const val READ_SCANNED_PAGES = "Read the pages"

    // Bookmarks
    //
    // The tab is called Highlights, because that is what nearly everything in it is.
    // A saved page still lands there: it is a mark of no width.
    const val BOOKMARKS = "Highlights"
    const val NO_BOOKMARKS = "Nothing marked yet"
    const val NO_BOOKMARKS_HINT =
        "Press and hold a word while you read, then drag to choose a line. It lands here."
    const val NONE_IN_COLOUR = "Nothing marked in this colour yet."
    const val ALL = "All"
    const val SAVED_PAGE = "Saved page"
    const val MARK_OPTIONS = "Options"
    const val MARK_REMOVED = "Removed"
    const val UNDO = "Undo"
    const val SHARE_AS_CARD = "Share as a card"

    // Reminders. The lines a *delivered* reminder carries are not here: they vary
    // by kind and by day and are chosen by a rule, so they live beside that rule in
    // notify/ReminderWords.kt where the tests that police them can reach them.
    // These are the fixed strings — what the channel is called in system settings,
    // and what the reader is asked and shown in Quire itself.
    const val REMINDER_CHANNEL = "Reading reminders"
    const val REMINDER_CHANNEL_EXPLAINER =
        "One gentle reminder a day, and none at all on a day you've already read."

    // The offer, made once, after a reading session that recorded real minutes.
    // It states the two things a reader needs to decide: how often, and that a day
    // they have already read is a day Quire says nothing.
    const val REMINDER_INVITE_TITLE = "Want a nudge at reading time?"
    const val REMINDER_INVITE_BODY =
        "One quiet reminder a day, at a time you pick. Never on a day you've " +
            "already read, and you can turn it off whenever you like."
    const val REMINDER_INVITE_YES = "Yes, remind me"
    const val REMINDER_INVITE_NO = "No thanks"

    // Settings.
    const val REMINDERS = "Remind me to read"
    const val REMINDERS_TITLE = "Reminders"
    const val REMINDERS_HINT = "At most once a day"
    const val REMINDERS_HELD = "Android is holding them back"
    const val REMINDERS_HELD_BODY =
        "Notifications for Quire are off in your phone's settings, so nothing can arrive."
    const val OPEN_PHONE_SETTINGS = "Open phone settings"
    const val REMINDERS_PROMISE = "Nothing arrives on a day you've already read."
    const val REMINDER_TIME = "Remind me at"
    /** Opens the clock. Named for what it does, not for the control it opens. */
    const val REMINDER_TIME_CHOOSE = "Change"
    const val CANCEL = "Cancel"
    const val SET = "Set"

    // The daily goal. Any number of minutes between Goals.MIN and Goals.MAX, with
    // the handoff's four still one tap away — "10 min" is what most people want and
    // counting to it would be a worse answer than a chip.
    const val DAILY_GOAL = "Daily goal"
    const val GOAL_LESS = "Less"
    const val GOAL_MORE = "More"
    const val REMINDER_DAILY = "Where I left off"
    const val REMINDER_DAILY_HINT = "Names the book and your place"
    const val REMINDER_STREAK = "My streak"
    const val REMINDER_STREAK_HINT = "How many days so far"
    const val REMINDERS_BLOCKED = "Turned off in system settings"
    const val REMINDERS_ON = "On"
    const val REMINDERS_OFF = "Off"

    // Navigation
    const val NAV_LIBRARY = "Library"
    const val NAV_BOOKMARKS = "Highlights"
    const val NAV_SETTINGS = "Settings"

    // Leaving. Back means "out of this"; only the last one out means "done", and
    // that one asks — closing a reading app by accident loses the thread, not data.
    const val CLOSE_QUIRE = "Close Quire?"
    const val CLOSE_QUIRE_HINT = "Your place is saved. Pick it up whenever."
    const val CLOSE = "Close"
    const val KEEP_READING = "Stay"

    // Sharing. The destinations name what happens, not which app it happens in —
    // the system chooser is where an app gets picked. SHARE is declared above, with
    // the other icon labels.
    const val SHARE_IMAGE = "Share the picture"
    const val SHARE_TEXT = "As text"
    const val COPY = "Copy"
    const val COPY_TEXT = "Copy text"
    const val SAVE = "Save picture"
    const val SAVED_PICTURE = "Saved to your pictures"
    const val COPIED = "Copied"

    /**
     * The caption field's placeholder, which now says where a caption goes.
     *
     * It used to say only "Add a caption\u2026", and for an image share that was a
     * promise Quire could not keep. The caption rode on the intent's `ClipData`
     * item, which is the field that makes a receiver treat a picture as a piece of
     * text \u2014 and which a device check found Google Messages throwing away anyway.
     * An image share is now only a picture, so the placeholder names the two
     * destinations that actually carry the reader's line.
     */
    const val ADD_A_CAPTION = "Add a caption for text"

    /**
     * What a shared card says at the bottom, and the last line of a shared passage.
     *
     * One constant for both, so a passage posted as a picture and the same passage
     * posted as words never disagree. It becomes a store link the day there is one.
     */
    const val APP_NAME = "Quire"
    const val SHARE_FOOTER = "Free, offline reading for Android."
    const val HIGHLIGHT = "Highlight"
    const val REMOVE = "Remove"

    // ------------------------------------------- what a chosen passage offers

    const val MORE = "More"
    const val NOTE = "Note"
    const val EDIT_NOTE = "Edit note"
    const val TRANSLATE = "Translate"
    const val DICTIONARY = "Look up"
    const val TRANSLATE_HINT = "Opens your translation app"
    const val DICTIONARY_HINT = "Opens your dictionary app"

    /**
     * What a tap on an action nothing can answer says.
     *
     * Quire cannot translate or define anything. It has no network permission, which
     * is the point of it, so these actions hand the reader's chosen words to an app
     * the reader already has and stop there. When there is no such app the honest
     * sentence says both halves: what Quire does, and what is missing.
     *
     * No product is named and nobody is sent shopping. Quire ships no brand marks and
     * recommends nothing — the same rule the share destinations follow — and "install
     * X" would be an advert in a reading app.
     */
    const val NO_TRANSLATOR =
        "Quire hands the words to a translation app on your phone, and can't find " +
            "one. It has no connection of its own to use instead."
    const val NO_DICTIONARY =
        "Quire hands the words to a dictionary app on your phone, and can't find " +
            "one. It has no connection of its own to use instead."
    const val NO_HANDLER = "No app on your phone offers to do this."

    // The note sheet.
    const val NOTE_TITLE = "Your note"
    const val NOTE_HINT = "What do you want to remember about this?"
    const val NOTE_SAVE = "Save note"
    const val NOTE_CANCEL = "Cancel"
    const val NOTE_DELETE = "Delete note"
    const val NOTE_SAVED = "Note saved"

    // Removing a book. The second line is the one that matters: Quire keeps its own
    // copy, so a reader deleting a book here is not deleting the file they imported,
    // and nothing else on this screen tells them that.
    const val REMOVE_BOOK = "Remove from library"
    const val REMOVE_BOOK_BODY =
        "Your place, highlights and notes for it go too. The file you added is not " +
            "touched, so you can add it again."
    fun removeBookTitle(title: String) = "Remove \u201C$title\u201D?"
    const val KEEP_IT = "Keep it"
    const val MARK_FINISHED = "Mark as finished"
    const val FROM_THE_START = "Start from the beginning"
    const val SHARE_BOOK = "Share this book"
    const val BOOK_OPTIONS = "Book options"
    const val ABOUT_BOOK = "About this book"
    const val MARKS_AND_NOTES = "Highlights and notes"
    const val FINISH_BOOK = "Finish the book"
    const val PAGE_SAVED = "Page saved"

    /**
     * What the reminders row says.
     *
     * A function rather than a value at the call site because there are three
     * states and only two of them are obvious. The one that matters is the third:
     * the reader has reminders switched on in Quire and Android will not deliver
     * them. A row reading "On" there is the only thing standing between them and
     * quietly wondering why Quire stopped reminding them.
     */
    fun reminderStatus(remindersEnabled: Boolean, canPost: Boolean): String = when {
        !remindersEnabled -> REMINDERS_OFF
        !canPost -> REMINDERS_BLOCKED
        else -> REMINDERS_ON
    }

    /**
     * Greeting by time of day. The handoff shows "Good evening"; the others follow
     * the same voice.
     */
    fun greeting(hourOfDay: Int): String = when (hourOfDay) {
        in 0..4 -> "Good evening"
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }

    /**
     * A failure the user can act on. Deliberately never exposes the reason's name:
     * "EXTRACTION_FAILED" is machinery, not an explanation.
     */
    fun explain(reason: FailureReason): String = when (reason) {
        FailureReason.CORRUPT_FILE ->
            "It seems to be damaged. A fresh copy of the same book usually works."
        FailureReason.UNSUPPORTED_FORMAT -> SUPPORTED_EXPLAINER
        FailureReason.ENCRYPTED ->
            "It needs a password. Save a copy without one, then add it again."
        FailureReason.EMPTY_DOCUMENT -> "This file doesn't contain any text."
        FailureReason.EXTRACTION_FAILED -> "Something went wrong reading this file."
        FailureReason.OCR_FAILED -> "The text in this file was too unclear to read."
        FailureReason.INSUFFICIENT_STORAGE ->
            "Free up some space on your phone, then add the book again."
        FailureReason.INTERRUPTED -> "Importing stopped before it finished. Adding it again is safe."
    }

    /** What went wrong, in three or four words, above [explain]. */
    fun failureTitle(reason: FailureReason): String = when (reason) {
        FailureReason.ENCRYPTED -> ERROR_LOCKED
        FailureReason.INSUFFICIENT_STORAGE -> ERROR_SPACE
        else -> ERROR_TITLE
    }

    /** What the seven sheets on the streak screen say, in words. */
    fun quireSentence(quires: Quires): String = when {
        quires.sheets == 0 ->
            "Every day you read folds one sheet. Seven sheets make a quire."
        quires.justBound ->
            "Your ${ordinal(quires.bound)} quire is bound. The next day starts another."
        else -> {
            val sheets = if (quires.sheets == 1) "One sheet" else "${number(quires.sheets)} sheets"
            val days = if (quires.left == 1) "One more day binds it."
            else "${number(quires.left)} more days bind it."
            "$sheets into your ${ordinal(quires.bound + 1)} quire. $days"
        }
    }

    private fun number(n: Int): String =
        listOf("No", "One", "Two", "Three", "Four", "Five", "Six", "Seven").getOrElse(n) { "$n" }

    private fun ordinal(n: Int): String = when (n) {
        1 -> "first"
        2 -> "second"
        3 -> "third"
        4 -> "fourth"
        5 -> "fifth"
        6 -> "sixth"
        7 -> "seventh"
        8 -> "eighth"
        9 -> "ninth"
        else -> when {
            n % 100 in 11..13 -> "${n}th"
            n % 10 == 1 -> "${n}st"
            n % 10 == 2 -> "${n}nd"
            n % 10 == 3 -> "${n}rd"
            else -> "${n}th"
        }
    }

    /** How long a stretch of reading is: "6h 3m", "3h", "12m". */
    fun duration(minutes: Int): String {
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            hours == 0 -> "${rest}m"
            rest == 0 -> "${hours}h"
            else -> "${hours}h ${rest}m"
        }
    }

    /** The import stage, in the handoff's words rather than the pipeline's. */
    fun importStage(stage: String): String = when (stage) {
        "importing", "detectingFormat" -> PREPARING
        "extracting", "ocr" -> EXTRACTING_TEXT
        "detectingStructure" -> DETECTING_CHAPTERS
        "normalizing" -> PREPARING
        "ready" -> BOOK_READY
        else -> PREPARING
    }
}
