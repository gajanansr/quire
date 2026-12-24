package app.quire.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.quire.android.R

/**
 * The handoff's three families, bundled as resources.
 *
 * Bundled rather than fetched with Downloadable Fonts, which needs Play Services and
 * a network connection — Quire must work with neither. All three are OFL-1.1, which
 * permits redistribution; the licence ships in `res/raw/ofl_license.txt`.
 */
val WorkSans = FontFamily(
    Font(R.font.work_sans_regular, FontWeight.Normal),
    Font(R.font.work_sans_medium, FontWeight.Medium),
    Font(R.font.work_sans_semibold, FontWeight.SemiBold),
)

val SourceSerif = FontFamily(
    Font(R.font.source_serif_regular, FontWeight.Normal),
    Font(R.font.source_serif_semibold, FontWeight.SemiBold),
    Font(R.font.source_serif_italic, FontWeight.Normal, FontStyle.Italic),
)

val Lora = FontFamily(
    Font(R.font.lora_regular, FontWeight.Normal),
    Font(R.font.lora_medium, FontWeight.Medium),
)

/** The four reading faces the typography sheet offers. */
enum class ReaderFont {
    SERIF, LORA, SANS, SYSTEM;

    fun family(): FontFamily = when (this) {
        SERIF -> SourceSerif
        LORA -> Lora
        SANS -> WorkSans
        SYSTEM -> FontFamily.Default
    }

    val label: String
        get() = when (this) {
            SERIF -> "Serif"
            LORA -> "Lora"
            SANS -> "Sans"
            SYSTEM -> "System"
        }
}

/**
 * Work Sans carries UI chrome; Source Serif 4 carries headlines, chapter titles and
 * quotes. That split is the handoff's, and it is what gives the app its editorial
 * feel rather than a generic material one.
 *
 * Nothing on screen is set below 13sp. The handoff's 11sp labels were the one part of
 * it that did not survive being held at arm's length.
 */
val QuireTypography = Typography(
    // The big number: a streak, a goal, a level.
    displayLarge = TextStyle(
        fontFamily = SourceSerif, fontWeight = FontWeight.Normal,
        fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = (-0.6).sp,
    ),
    // A question or a promise that has the screen to itself.
    displayMedium = TextStyle(
        fontFamily = SourceSerif, fontWeight = FontWeight.Normal,
        fontSize = 32.sp, lineHeight = 39.sp,
    ),
    // A screen's title.
    headlineLarge = TextStyle(
        fontFamily = SourceSerif, fontWeight = FontWeight.Normal,
        fontSize = 28.sp, lineHeight = 34.sp,
    ),
    // A sheet's title, and a book's on its own page.
    headlineMedium = TextStyle(
        fontFamily = SourceSerif, fontWeight = FontWeight.Normal,
        fontSize = 24.sp, lineHeight = 30.sp,
    ),
    // The book's own words, when they are shown outside the book.
    headlineSmall = TextStyle(
        fontFamily = SourceSerif, fontWeight = FontWeight.Normal,
        fontSize = 18.sp, lineHeight = 27.sp,
    ),
    // The name of a group on a screen.
    titleLarge = TextStyle(
        fontFamily = WorkSans, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp,
    ),
    // The name of one row.
    titleMedium = TextStyle(
        fontFamily = WorkSans, fontWeight = FontWeight.Medium,
        fontSize = 16.sp, lineHeight = 21.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = WorkSans, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp,
    ),
    // The one quiet line under a row.
    bodyMedium = TextStyle(
        fontFamily = WorkSans, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = WorkSans, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = WorkSans, fontWeight = FontWeight.Medium,
        fontSize = 15.sp, lineHeight = 20.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = WorkSans, fontWeight = FontWeight.Medium,
        fontSize = 13.sp, lineHeight = 17.sp,
    ),
)
