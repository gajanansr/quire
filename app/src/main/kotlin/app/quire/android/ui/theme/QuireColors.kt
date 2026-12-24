package app.quire.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The five themes, ordered light to dark as the picker shows them.
 *
 * Each occupies a band no other one covers. The set the handoff shipped had Light
 * at L=0.985 and Pale at L=0.965 — two percent apart, which is why they read as the
 * same theme — so Pale is gone and Sepia takes the warm slot it was reaching for.
 */
enum class QuireThemeName { PAPER, SEPIA, EINK, NIGHT, BLACK }

/**
 * The handoff's colour tokens, named exactly as the handoff names them so the two
 * can be read side by side.
 */
@Immutable
data class QuireColors(
    /** The page every screen is laid on. */
    val bg: Color,
    /**
     * A card on that page, and a sheet over it.
     *
     * Added for the calm redesign. Cards used to be `bgAlt` on `bg`, darker than the
     * page they sat on, while Settings drew them the other way round, so the app had
     * two answers to "what is raised". Now there is one: a card is always lighter.
     */
    val card: Color,
    /** A quiet fill inside a card: a text field, an unchosen option, an empty day. */
    val bgAlt: Color,
    val ink: Color,
    val muted: Color,
    val border: Color,
    val accent: Color,
    val accentSoft: Color,
    val buttonBg: Color,
    val buttonText: Color,
    val readerBg: Color,
    val errorBg: Color,
    val errorText: Color,
)

/**
 * Palettes written in OKLCH, exactly as the handoff specifies them, and converted at
 * construction. Nothing here is a pasted hex value: the handoff stays the source of
 * truth and [oklch] does the arithmetic.
 */
object QuirePalettes {

    /**
     * Paper: the handoff's Light palette, with the page and its quiet text moved.
     *
     * The ink, the accent and the reading page are exactly as the handoff specifies
     * them, 16:1 on the reading page. Two tokens moved in the calm redesign and both
     * were measured first. The page went from L=0.985 to 0.968, because a card cannot
     * be lighter than a page that is already almost white. And the muted tone went
     * from 0.55 to 0.52: on the old cards it read at 4.28:1, under the 4.5:1 floor.
     */
    val Paper = QuireColors(
        bg = oklch(0.968, 0.009, 70.0),
        card = oklch(0.996, 0.003, 75.0),
        bgAlt = oklch(0.945, 0.012, 68.0),
        ink = oklch(0.22, 0.03, 255.0),
        muted = oklch(0.52, 0.02, 255.0),
        border = oklch(0.915, 0.010, 68.0),
        accent = oklch(0.42, 0.09, 250.0),
        accentSoft = oklch(0.95, 0.02, 250.0),
        buttonBg = oklch(0.42, 0.09, 250.0),
        buttonText = Color.White,
        readerBg = oklch(0.975, 0.012, 60.0),
        errorBg = oklch(0.94, 0.03, 25.0),
        errorText = oklch(0.45, 0.14, 25.0),
    )

    /**
     * Sepia: the warm tan page every e-reader ships and most readers settle on.
     *
     * Warmth carries all the way through, accent included — a blue accent on a tan
     * page is the tell that a theme is a background swap rather than a palette. The
     * muted tone sits at 5.3:1 on the page, which is the floor this theme is allowed
     * to reach: warm greys lose contrast faster than neutral ones as they lighten.
     */
    val Sepia = QuireColors(
        bg = oklch(0.930, 0.028, 80.0),
        card = oklch(0.960, 0.020, 82.0),
        bgAlt = oklch(0.905, 0.032, 78.0),
        ink = oklch(0.30, 0.035, 60.0),
        muted = oklch(0.48, 0.028, 65.0),
        border = oklch(0.880, 0.030, 78.0),
        accent = oklch(0.45, 0.08, 55.0),
        accentSoft = oklch(0.905, 0.040, 70.0),
        buttonBg = oklch(0.45, 0.08, 55.0),
        buttonText = oklch(0.98, 0.015, 82.0),
        readerBg = oklch(0.925, 0.030, 80.0),
        errorBg = oklch(0.88, 0.030, 30.0),
        errorText = oklch(0.44, 0.13, 28.0),
    )

    /**
     * E-ink: an actual electrophoretic panel, not a desaturated screen.
     *
     * Every token has chroma exactly zero. That is the defining property — a Kindle
     * Paperwhite cannot render sepia or green at all, because the panel is greyscale
     * hardware — and it is asserted in a test rather than eyeballed, since a single
     * tinted token would undo the whole theme.
     *
     * Not pure black on pure white either. E Ink Carta 1200 measures around 15:1 to
     * 17:1, and its white is a reflective off-white rather than an emitted #FFFFFF.
     * #E8E8E8 against #141414 lands at 15.0:1, inside that range. Pure #000 on #FFF
     * would be 21:1 — brighter and harsher than the thing it is imitating.
     *
     * The accent is near-black with no hue, so emphasis comes from weight and
     * contrast the way it does in print.
     */
    val Eink = QuireColors(
        bg = oklch(0.935, 0.0, 0.0),
        card = oklch(0.970, 0.0, 0.0),
        bgAlt = oklch(0.900, 0.0, 0.0),
        ink = oklch(0.19, 0.0, 0.0),
        muted = oklch(0.48, 0.0, 0.0),
        border = oklch(0.850, 0.0, 0.0),
        accent = oklch(0.25, 0.0, 0.0),
        accentSoft = oklch(0.880, 0.0, 0.0),
        buttonBg = oklch(0.25, 0.0, 0.0),
        buttonText = oklch(0.970, 0.0, 0.0),
        readerBg = oklch(0.930, 0.0, 0.0),
        errorBg = oklch(0.860, 0.0, 0.0),
        errorText = oklch(0.30, 0.0, 0.0),
    )

    /**
     * Night: dark grey, deliberately not black.
     *
     * Pure white on pure black produces the strongest halation — the glow that makes
     * text look blurred and leaves a trailing afterimage while scrolling. Roughly
     * half of all people have some degree of astigmatism, for whom it is not a
     * preference but a wall. The guidance is a dark grey ground near #1C1C1E with
     * text muted to around #D4D4D4 rather than #FFFFFF, which is what these are.
     * True black lives in its own theme, for people who want it.
     */
    val Night = QuireColors(
        bg = oklch(0.225, 0.004, 260.0),
        card = oklch(0.275, 0.005, 260.0),
        bgAlt = oklch(0.32, 0.006, 260.0),
        ink = oklch(0.86, 0.003, 260.0),
        muted = oklch(0.70, 0.005, 260.0),
        border = oklch(0.35, 0.006, 260.0),
        accent = oklch(0.72, 0.09, 250.0),
        accentSoft = oklch(0.34, 0.05, 250.0),
        buttonBg = oklch(0.72, 0.09, 250.0),
        buttonText = oklch(0.16, 0.01, 260.0),
        readerBg = oklch(0.235, 0.004, 260.0),
        errorBg = oklch(0.32, 0.06, 25.0),
        errorText = oklch(0.76, 0.12, 25.0),
    )

    /**
     * Black: true #000000, for OLED and for reading in the dark.
     *
     * An OLED panel switches black pixels off entirely, so this is the only theme
     * that actually saves battery, and the only one that disappears completely in a
     * dark room. Its ink is muted further than Night's — #C4C4C4 rather than
     * #D0D1D3 — because the halation this theme invites is worst at the extremes,
     * and dimming the text is the part that helps most.
     */
    val Black = QuireColors(
        bg = Color.Black,
        card = oklch(0.16, 0.0, 0.0),
        bgAlt = oklch(0.22, 0.0, 0.0),
        ink = oklch(0.82, 0.0, 0.0),
        muted = oklch(0.62, 0.0, 0.0),
        border = oklch(0.27, 0.0, 0.0),
        accent = oklch(0.70, 0.08, 250.0),
        accentSoft = oklch(0.27, 0.04, 250.0),
        buttonBg = oklch(0.70, 0.08, 250.0),
        buttonText = Color.Black,
        readerBg = Color.Black,
        errorBg = oklch(0.28, 0.06, 25.0),
        errorText = oklch(0.74, 0.12, 25.0),
    )

    fun of(theme: QuireThemeName): QuireColors = when (theme) {
        QuireThemeName.PAPER -> Paper
        QuireThemeName.SEPIA -> Sepia
        QuireThemeName.EINK -> Eink
        QuireThemeName.NIGHT -> Night
        QuireThemeName.BLACK -> Black
    }
}

/**
 * What a theme is called on screen.
 *
 * Here rather than in either screen that shows it: Settings cycles through these
 * names and the reader's picker labels its previews with them, and two copies would
 * eventually disagree about whether the fourth one is "E-ink" or "Eink".
 */
fun QuireThemeName.label(): String = when (this) {
    QuireThemeName.PAPER -> "Paper"
    QuireThemeName.SEPIA -> "Sepia"
    QuireThemeName.EINK -> "E-ink"
    QuireThemeName.NIGHT -> "Night"
    QuireThemeName.BLACK -> "Black"
}

/**
 * Resolves a theme name read back from the database.
 *
 * The stored value is a plain string, and the set it can hold changed: the handoff's
 * LIGHT / PALE / DARK / EINK became PAPER / SEPIA / EINK / NIGHT / BLACK. Anyone
 * upgrading has one of the old names saved, and matching on the enum alone would
 * silently reset them to the default — a small thing, but the reader chose it once
 * and would have to choose again for no reason they could see.
 *
 * PALE maps to SEPIA rather than PAPER because Pale was the warm-alternative slot;
 * Sepia is what it was reaching for.
 */
fun themeNamed(stored: String?): QuireThemeName = when (stored) {
    null -> QuireThemeName.PAPER
    "LIGHT" -> QuireThemeName.PAPER
    "PALE" -> QuireThemeName.SEPIA
    "DARK" -> QuireThemeName.NIGHT
    else -> QuireThemeName.entries.firstOrNull { it.name == stored } ?: QuireThemeName.PAPER
}

/**
 * The one coloured area a screen is allowed, as two stops.
 *
 * Accent at the foot and a step lighter at the head, so it reads as light falling on
 * one surface. Not a token pair of its own: it is derived from the accent, so a theme
 * cannot end up with an area that does not belong to it. Night and Black take it well
 * below their accent, because their accent is a pale blue made for text and a third of
 * a screen filled with it in a dark room is a torch.
 */
fun coloured(theme: QuireThemeName): Pair<Color, Color> = when (theme) {
    QuireThemeName.PAPER -> oklch(0.48, 0.095, 250.0) to oklch(0.39, 0.085, 250.0)
    QuireThemeName.SEPIA -> oklch(0.50, 0.08, 55.0) to oklch(0.41, 0.075, 55.0)
    QuireThemeName.EINK -> oklch(0.34, 0.0, 0.0) to oklch(0.25, 0.0, 0.0)
    QuireThemeName.NIGHT -> oklch(0.42, 0.07, 250.0) to oklch(0.32, 0.055, 250.0)
    QuireThemeName.BLACK -> oklch(0.34, 0.06, 250.0) to oklch(0.24, 0.045, 250.0)
}
