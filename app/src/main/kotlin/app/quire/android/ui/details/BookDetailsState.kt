package app.quire.android.ui.details

import app.quire.android.data.BookEntity
import app.quire.android.data.BookRepository
import app.quire.core.model.Chapter
import app.quire.core.reading.ReadingEstimates
import kotlin.math.roundToInt

/**
 * Everything Book Details shows, derived from persisted data.
 *
 * Kept as a plain value with no Android or Compose types so the derivation — which
 * is where the mistakes live — is testable on the JVM.
 */
data class BookDetailsState(
    val loading: Boolean = true,
    val id: String = "",
    val title: String = "",
    val author: String? = null,
    val coverPath: String? = null,
    val subjects: List<String> = emptyList(),
    val description: String? = null,
    val progress: Double = 0.0,
    val totalChars: Int = 0,
    val chapterIndex: Int = 0,
    val chapterCount: Int = 0,
    val chapterTitle: String? = null,
    val reflowFailed: Boolean = false,
    val dailyGoalMinutes: Int = 20,
    val format: String = "",
) {
    val percentComplete: Int get() = (progress.coerceIn(0.0, 1.0) * 100).roundToInt()

    /** "Ch. 4" — the handoff's abbreviation, 1-based for display. */
    val chapterLabel: String
        get() = if (chapterCount == 0) "—" else "Ch. ${chapterIndex + 1}"

    val pagesLabel: String
        get() = if (totalChars == 0) "—"
        else "${ReadingEstimates.currentPage(totalChars, progress)}/" +
            "${ReadingEstimates.pageCount(totalChars)}"

    val pageCount: Int get() = ReadingEstimates.pageCount(totalChars)

    val currentPage: Int get() = ReadingEstimates.currentPage(totalChars, progress)

    val finished: Boolean get() = progress >= 1.0

    /**
     * The three figures under the title, value first.
     *
     * Chosen by where the reader is, because the useful number changes: before a book
     * it is how much there is, during it is how much is left, and afterwards there is
     * nothing left to count down. A scan has pages it can only be read by.
     */
    val figures: List<Pair<String, String>>
        get() = when {
            reflowFailed -> listOf("$percentComplete%" to "read")
            finished -> listOf(
                "100%" to "read", "$pageCount" to "pages",
                "$chapterCount" to if (chapterCount == 1) "chapter" else "chapters",
            )
            started -> listOf(
                "${percentComplete.coerceAtLeast(1)}%" to "read",
                "$currentPage" to "of $pageCount pages",
                timeLeftLabel.removeSuffix(" left") to "left",
            )
            else -> listOf(
                "$chapterCount" to if (chapterCount == 1) "chapter" else "chapters",
                "$pageCount" to "pages",
                timeLeftLabel.removeSuffix(" left") to "to read",
            )
        }

    val timeLeftLabel: String
        get() = ReadingEstimates.timeLeftLabel(totalChars, progress) ?: "Done"

    val paceSentence: String?
        get() = ReadingEstimates.paceSentence(totalChars, progress, dailyGoalMinutes)

    /** The primary action: a book that failed reflow offers the original instead. */
    val started: Boolean get() = progress > 0.0

    /**
     * What the publisher says the book is about.
     *
     * Null when the book carries no description. Book Details would rather show an
     * honest absence than a synthesised summary of a book nobody has described.
     */
    val synopsis: String? get() = description?.takeIf { it.isNotBlank() }

    companion object {
        fun from(
            entity: BookEntity,
            progress: Double,
            chapterIndex: Int,
            chapterTitle: String?,
            dailyGoalMinutes: Int,
        ) = BookDetailsState(
            loading = false,
            id = entity.id,
            title = entity.title,
            author = entity.author,
            coverPath = entity.coverPath,
            subjects = BookRepository.subjectsOf(entity.subjects),
            description = entity.description,
            progress = progress,
            totalChars = entity.totalChars,
            chapterIndex = chapterIndex,
            chapterCount = entity.chapterCount,
            chapterTitle = chapterTitle,
            reflowFailed = entity.reflowFailed,
            dailyGoalMinutes = dailyGoalMinutes,
            format = formatLabel(entity.sourceFormat),
        )

        /**
         * The source format in the reader's terms.
         *
         * "PDF_OCR" is machinery. That a book needed recognising is Quire's
         * business, so both PDF paths read simply as "PDF".
         */
        fun formatLabel(sourceFormat: String): String = when (sourceFormat) {
            "EPUB" -> "EPUB"
            "TXT" -> "Text"
            "PDF_TEXT", "PDF_OCR" -> "PDF"
            else -> "Book"
        }
    }
}
