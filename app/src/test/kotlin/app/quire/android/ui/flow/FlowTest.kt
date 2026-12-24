package app.quire.android.ui.flow

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.quire.android.data.BookRepository
import app.quire.android.data.BookStore
import app.quire.android.data.HabitRepository
import app.quire.android.data.QuireDatabase
import app.quire.android.ui.nav.QuireRoot
import app.quire.android.ui.theme.HighlightColour
import app.quire.android.work.ImportProgress
import app.quire.android.work.ImportProgressStore
import app.quire.core.model.Book
import app.quire.core.model.BookMetadata
import app.quire.core.model.Chapter
import app.quire.core.model.ContentBlock
import app.quire.core.model.InlineSpan
import app.quire.core.model.ProcessingStatus
import app.quire.core.model.SourceFormat
import app.quire.core.reading.TextAnchor
import app.quire.core.reading.TextSpan
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The whole app, pressed. See [Phone] for what these are for. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-mdpi")
class FlowTest {

    @get:Rule val temp = TemporaryFolder()

    private lateinit var db: QuireDatabase
    private lateinit var books: BookRepository
    private lateinit var habits: HabitRepository
    private lateinit var phone: Phone
    private var importing by mutableStateOf<ImportProgress?>(null)

    private val line = "The river ran on past the mill and nobody in the village thought to ask it why. "

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), QuireDatabase::class.java,
        ).allowMainThreadQueries().build()
        books = BookRepository(db, BookStore(temp.root))
        habits = HabitRepository(db)
        runBlocking {
            habits.markGuideSeen()
            habits.setDailyGoal(10)
            books.save(book("river", "The River", chapters = 2, paragraphs = 8))
        }
    }

    @After
    fun tearDown() {
        phone.close()
        db.close()
    }

    private fun book(id: String, title: String, chapters: Int, paragraphs: Int): Book {
        var at = 0
        return Book(
            id = id, title = title, author = "Ada Marlowe", coverPath = null,
            metadata = BookMetadata(), sourceFormat = SourceFormat.EPUB,
            status = ProcessingStatus.Ready,
            chapters = (0 until chapters).map { c ->
                val text = "Part ${c + 1}. " + line.repeat(4)
                val blocks = List(paragraphs) {
                    ContentBlock.Paragraph(listOf(InlineSpan(text)))
                }
                Chapter(c, "Part ${c + 1}", blocks, at, text.length * paragraphs)
                    .also { at += it.charCount }
            },
        )
    }

    private fun open() {
        phone = Phone {
            QuireRoot(
                repository = books, habitRepository = habits, importProgress = importing,
                onChooseFile = {}, onDismissImport = { importing = null },
            )
        }
    }

    @Test
    fun `turning past the last page finishes the book, and says so`() {
        // The last page used to do nothing when it was turned. No book was ever counted,
        // and two of the milestones could not be earned by anybody.
        open()
        phone.press("The River")
        phone.press("Start reading")
        phone.expect("Part 1")
        var turns = 0
        while (!phone.shows("You finished it") && turns++ < 60) phone.touch(0.95f, 0.5f)
        phone.expect("You finished it")

        val counted = runBlocking { habits.settings() }
        assertEquals("the book was not counted", 1, counted.booksFinished)
        assertEquals("both chapters are longer than a page", 2, counted.chaptersFinished)

        phone.press("Pick the next one")
        phone.expect("Read it again")
        phone.expect("100%")
    }

    @Test
    fun `the book being read is the one the Library offers`() {
        // `markOpened` existed, was tested, and was called by nothing.
        runBlocking { books.save(book("hill", "The Hill", chapters = 2, paragraphs = 8)) }
        open()
        phone.press("The River")
        phone.press("Start reading")
        phone.expect("Part 1")
        repeat(2) { phone.touch(0.95f, 0.5f) }
        phone.back()
        phone.back()
        phone.press("Continue reading")
        phone.touch(0.5f, 0.5f)
        phone.expect("The River")
        assertFalse(phone.shows("The Hill"))
    }

    @Test
    fun `reading now opens the book that was just added`() {
        open()
        importing = ImportProgress(ImportProgressStore.STAGE_READY, 1, 1, true, null, "river")
        phone.press("Read now")
        phone.expect("The river ran on past the mill")
        assertFalse("still in the Library", phone.shows("Your books"))
    }

    @Test
    fun `a highlight opens at the highlight, and one removed by mistake comes back`() {
        val words = "Part 2. The river ran on"
        runBlocking {
            books.addHighlight(
                "river", 1, TextSpan(TextAnchor(0, 0), TextAnchor(0, words.length)),
                words, HighlightColour.KEEP,
            )
        }
        open()
        phone.press("Highlights")
        phone.press("Options")
        phone.press("Remove")
        phone.expect("Nothing marked yet")
        phone.press("Undo")
        phone.press(words)
        phone.touch(0.5f, 0.5f)
        // Chapter two, though the book has never been opened and would begin at one.
        phone.expect("Chapter 2")
    }

    @Test
    fun `contents can be opened from the book's own page`() {
        open()
        phone.press("The River")
        phone.press("Contents")
        phone.press("Part 2")
        phone.touch(0.5f, 0.5f)
        phone.expect("Chapter 2")
    }

    @Test
    fun `back from one book's marks is that book, and then home`() {
        runBlocking {
            books.addHighlight(
                "river", 0, TextSpan(TextAnchor(0, 0), TextAnchor(0, 6)), "Part 1",
                HighlightColour.FACT,
            )
        }
        open()
        phone.press("The River")
        phone.press("Highlights and notes")
        phone.expect("All books")
        phone.back()
        phone.expect("Start reading")
        phone.back()
        phone.expect("Your books")
        phone.back()
        phone.expect("Close Quire?")
        assertTrue(phone.shows("Stay"))
    }
}
