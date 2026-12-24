package app.quire.android.ui

import app.quire.android.data.BookmarkEntity
import app.quire.android.data.BookmarkWithBook
import app.quire.android.data.HabitSummary
import app.quire.android.data.LibraryBook
import app.quire.android.ui.bookmarks.MarkFilter
import app.quire.android.ui.habit.StreakWords
import app.quire.android.ui.importing.ImportStep
import app.quire.android.ui.library.LibraryWords
import app.quire.android.ui.nav.scanProgress
import app.quire.android.ui.share.ShareCard
import app.quire.android.ui.share.asText
import app.quire.android.ui.share.exportScale
import app.quire.android.work.ImportProgressStore
import app.quire.core.habit.Quires
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The sentences the redesign added, each only ever said when it is true.
 *
 * Pure functions on purpose. A wrong sentence renders perfectly, so nothing but reading
 * it back will find one.
 */
class WordsTest {

    private fun book(progress: Double, scan: Boolean = false, chars: Int = 0) = LibraryBook(
        id = "a", title = "Walden", author = null, coverPath = null, progress = progress,
        chapterCount = 3, lastOpenedAt = null, reflowFailed = scan, totalChars = chars,
    )

    @Test
    fun `a book just begun is never at nought percent`() {
        assertEquals("Not started", LibraryWords.state(book(0.0)))
        assertEquals("1%", LibraryWords.state(book(0.001)))
        assertEquals("Finished", LibraryWords.state(book(1.0)))
        assertEquals("Scan, not started", LibraryWords.state(book(0.0, scan = true)))
    }

    @Test
    fun `no hours are promised for a scan, whose length nobody knows`() {
        assertEquals("50% read", LibraryWords.howFar(book(0.5, scan = true, chars = 300_000)))
        assertTrue(LibraryWords.howFar(book(0.5, chars = 300_000)).endsWith("left"))
        assertEquals("Ready when you are", LibraryWords.howFar(book(0.0)))
    }

    @Test
    fun `a run that has ended is stated, not mourned`() {
        assertEquals("Fold the first sheet", StreakWords.headline(HabitSummary()))
        assertEquals("Start a new run", StreakWords.headline(HabitSummary(daysRead = 12)))
        assertEquals("1 day", StreakWords.headline(HabitSummary(currentStreak = 1, daysRead = 1)))
    }

    @Test
    fun `the streak button asks for exactly what is left of today`() {
        fun button(read: Int) =
            StreakWords.button(HabitSummary(goalMinutes = 10, minutesToday = read, daysRead = 3))
        assertEquals("Read for 10 minutes", button(0))
        assertEquals("Read today's last 4 minutes", button(6))
        assertEquals("Read today's last minute", button(9))
        assertEquals("Keep reading", button(10))
    }

    @Test
    fun `the quire's sentence counts the way the drawing does`() {
        assertEquals(
            "Two sheets into your third quire. Five more days bind it.",
            QuireStrings.quireSentence(Quires.of(16)),
        )
        assertEquals(
            "Six sheets into your first quire. One more day binds it.",
            QuireStrings.quireSentence(Quires.of(6)),
        )
        assertEquals(
            "Your 21st quire is bound. The next day starts another.",
            QuireStrings.quireSentence(Quires.of(147)),
        )
    }

    @Test
    fun `a saved page is not a Keep highlight`() {
        // The colour column defaults to KEEP, so a page saved without choosing words
        // would otherwise turn up under a colour nobody gave it.
        val page = BookmarkWithBook(BookmarkEntity(1, "a", 0, 0, 0, snippet = "x", createdAt = 0), "Walden")
        val words = BookmarkWithBook(
            BookmarkEntity(2, "a", 1, 0, 0, 0, 9, snippet = "y", createdAt = 0), "Walden",
        )
        assertEquals(listOf(page, words), MarkFilter.of(listOf(page, words), null))
        assertEquals(listOf(words), MarkFilter.of(listOf(page, words), "KEEP"))
        assertEquals("Chapter 1, saved page", MarkFilter.caption(page.bookmark))
        assertEquals("Chapter 2, Keep", MarkFilter.caption(words.bookmark))
    }

    @Test
    fun `the sheets fold with the work and never back`() {
        val stages = listOf(
            ImportStep.sheetsAt(ImportProgressStore.STAGE_IMPORTING, 0, 0),
            ImportStep.sheetsAt(ImportProgressStore.STAGE_DETECTING_FORMAT, 0, 0),
            ImportStep.sheetsAt(ImportProgressStore.STAGE_EXTRACTING, 0, 90),
            ImportStep.sheetsAt(ImportProgressStore.STAGE_EXTRACTING, 60, 90),
            ImportStep.sheetsAt(ImportProgressStore.STAGE_EXTRACTING, 90, 90),
            ImportStep.sheetsAt(ImportProgressStore.STAGE_DETECTING_STRUCTURE, 0, 0),
            ImportStep.sheetsAt(ImportProgressStore.STAGE_READY, 0, 0),
        )
        assertEquals(stages.sorted(), stages)
        assertEquals(Quires.SHEETS, stages.last())
    }

    @Test
    fun `sharing a book with nothing to quote does not share empty quotation marks`() {
        val card = ShareCard.Quote("a", "Walden", "Thoreau", "", "", occasion = "Just finished")
        assertFalse(card.isPassage)
        assertEquals("Just finished: Walden, Thoreau", card.asText())
        assertEquals("Walden, Thoreau", card.copy(occasion = "").asText())
        assertTrue(card.copy(text = "I went to the woods").asText().startsWith("\u201CI went"))
    }

    @Test
    fun `the shared picture is about a story's width whatever the phone`() {
        assertEquals(1080f, 540f * exportScale(540f), 0.5f)
        assertEquals("never blown up past four times", 4f, exportScale(100f))
        assertEquals("never shrunk", 1f, exportScale(2000f))
        assertEquals(1f, exportScale(0f))
    }

    @Test
    fun `a scan does not finish itself by rounding`() {
        assertEquals(0.0, scanProgress(0, 0), 1e-9)
        assertTrue(scanProgress(9, 10) < 1.0)
        assertTrue(scanProgress(500, 501) < 1.0)
    }

    @Test
    fun `a rest day is mentioned only when one was used`() {
        assertNull(StreakWords.rest(HabitSummary()))
        assertTrue(StreakWords.rest(HabitSummary(restDays = listOf(4L)))!!.contains("rest"))
    }
}
