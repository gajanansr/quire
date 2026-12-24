package app.quire.android.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireThemeName
import app.quire.core.habit.Quires
import kotlin.math.sin

/** The colours sheets are cut from, foot of the pile first. */
private val PAPERS = listOf(
    Color(0xFFFFFFFF), Color(0xFFF6D9A6), Color(0xFFF3B7A6), Color(0xFFBFDCEB),
    Color(0xFFCDE3C4), Color(0xFFDCCBEF), Color(0xFFF7E7C2),
)

/** The same pile on a panel that has no colour to print with. */
private val GREY_PAPERS = listOf(
    Color(0xFFFFFFFF), Color(0xFFF0F0F0), Color(0xFFDDDDDD), Color(0xFFCFCFCF),
    Color(0xFFC2C2C2), Color(0xFFB5B5B5), Color(0xFFA8A8A8),
)

@Composable
private fun papers(): List<Color> = papersOf(Quire.theme)

/** What the sheets are cut from, for something drawn outside the app's own tree. */
internal fun papersOf(theme: QuireThemeName): List<Color> =
    if (theme == QuireThemeName.EINK) GREY_PAPERS else PAPERS

/**
 * The quire being made: one open sheet for each day read, seven to a gathering.
 *
 * It is the mark on the app's icon, growing. A streak is a number that can only be
 * kept or lost. This is a thing that gets bigger, and no missed day ever takes a sheet
 * out of it, because [Quires] counts days read and nothing else.
 *
 * The newest sheet is drawn in as the screen opens. The ones still to come are dotted,
 * so what is left is visible without a sentence.
 *
 * Meant for the coloured area: the empty sheets are white and would vanish on a card.
 */
@Composable
fun Gathering(
    sheets: Int,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    val colours = papers()
    val filled = sheets.coerceIn(0, Quires.SHEETS)
    val fold = remember(filled) { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(filled) {
        if (animated) fold.animateTo(1f, tween(durationMillis = 700, delayMillis = 180))
    }
    Canvas(
        modifier
            .aspectRatio(GATHERING_WIDTH / GATHERING_HEIGHT)
            .semantics { contentDescription = "$filled of ${Quires.SHEETS} sheets folded" },
    ) {
        drawGathering(filled, colours, newest = fold.value)
    }
}

/** Apart from the composable so that the home-screen widget can draw the same thing. */
internal fun DrawScope.drawGathering(
    filled: Int,
    colours: List<Color> = PAPERS,
    newest: Float = 1f,
    waiting: Color = Color.White.copy(alpha = 0.42f),
) {
    val k = size.width / GATHERING_WIDTH
    scale(k, pivot = Offset.Zero) {
        repeat(Quires.SHEETS) { i ->
            val sheet = sheetPath(i)
            if (i < filled) {
                val whole = i < filled - 1 || newest >= 1f
                val drawn = if (whole) sheet else sheet.upTo(newest)
                drawPath(
                    drawn, colours[i % colours.size],
                    style = Stroke(7.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            } else {
                drawPath(
                    sheet, waiting,
                    style = Stroke(
                        1.6f, cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 6f)),
                    ),
                )
            }
        }
    }
}

/** One open sheet: two leaves rising from a fold, each a little narrower than the last. */
private fun sheetPath(index: Int): Path {
    val y = 112f - index * 13f
    val half = 92f - index * 5f
    val mid = GATHERING_WIDTH / 2f
    return Path().apply {
        moveTo(mid - half, y - 14f)
        quadraticTo(mid - half * 0.48f, y - 30f, mid, y)
        quadraticTo(mid + half * 0.48f, y - 30f, mid + half, y - 14f)
    }
}

/** The first part of a path, for drawing it in. */
private fun Path.upTo(fraction: Float): Path {
    val measure = PathMeasure().also { it.setPath(this, false) }
    return Path().also {
        measure.getSegment(0f, measure.length * fraction.coerceIn(0f, 1f), it, true)
    }
}

private const val GATHERING_WIDTH = 200f
private const val GATHERING_HEIGHT = 124f

/** One loose sheet: where it falls, how far it turns, and what it is cut from. */
private data class Loose(
    val x: Float, val rest: Float, val start: Float,
    val turn: Float, val size: Float, val colour: Int, val alpha: Float,
)

/**
 * Loose sheets coming down, once, and settling.
 *
 * For the three moments worth marking: a day's goal, a finished book, a book just
 * added. Once and then still, because something that keeps moving behind a sentence is
 * something the reader has to read past. Nothing settles across the middle band, where
 * the words are.
 */
@Composable
fun PaperFall(modifier: Modifier = Modifier) {
    val colours = papers()
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fall.animateTo(1f, tween(durationMillis = 2_600, easing = LinearOutSlowInEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        LOOSE.forEach { sheet ->
            val from = -0.25f - sheet.start * 0.5f
            val y = (from + (sheet.rest - from) * fall.value) * size.height
            // A leaf does not drop straight. The sway dies away as it lands.
            val sway = sin((fall.value * 9f + sheet.start * 6f)) * (1f - fall.value) * 26f * density
            translate(sheet.x * size.width + sway, y) {
                rotate(sheet.turn + (1f - fall.value) * 160f * (if (sheet.colour % 2 == 0) 1 else -1), Offset.Zero) {
                    drawLeaf(sheet.size * density, colours[sheet.colour].copy(alpha = sheet.alpha))
                }
            }
        }
    }
}

private fun DrawScope.drawLeaf(w: Float, colour: Color) {
    drawPath(
        Path().apply {
            moveTo(-w, -w * 0.75f)
            quadraticTo(-w / 2, -w, 0f, -w * 0.6f)
            quadraticTo(w / 2, -w, w, -w * 0.75f)
            lineTo(w, w * 0.7f)
            quadraticTo(w / 2, w * 0.45f, 0f, w * 0.85f)
            quadraticTo(-w / 2, w * 0.45f, -w, w * 0.7f)
            close()
        },
        colour,
    )
}

/** Placed by hand rather than at random, so every reader gets a good arrangement. */
private val LOOSE = listOf(
    Loose(0.08f, 0.07f, 0.1f, -14f, 15f, 0, 0.90f), Loose(0.30f, 0.04f, 0.5f, 22f, 11f, 2, 0.75f),
    Loose(0.55f, 0.08f, 0.3f, -32f, 13f, 1, 0.90f), Loose(0.90f, 0.05f, 0.7f, 18f, 16f, 3, 0.70f),
    Loose(0.74f, 0.13f, 0.2f, 40f, 10f, 4, 0.90f), Loose(0.05f, 0.19f, 0.8f, 30f, 12f, 5, 0.75f),
    Loose(0.95f, 0.22f, 0.4f, -24f, 13f, 6, 0.90f), Loose(0.20f, 0.15f, 0.6f, -48f, 10f, 3, 0.80f),
    Loose(0.06f, 0.71f, 0.2f, 16f, 13f, 1, 0.80f), Loose(0.22f, 0.76f, 0.6f, -20f, 11f, 4, 0.90f),
    Loose(0.40f, 0.72f, 0.4f, 34f, 10f, 5, 0.75f), Loose(0.62f, 0.76f, 0.1f, -12f, 12f, 0, 0.85f),
    Loose(0.80f, 0.72f, 0.8f, 26f, 14f, 2, 0.75f), Loose(0.94f, 0.78f, 0.5f, -36f, 11f, 6, 0.90f),
)
