package app.quire.android.ui.library

import androidx.compose.ui.platform.LocalDensity
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.theme.QuireThemeName
import app.quire.android.ui.theme.LocalQuireTheme
import java.io.File

/**
 * A book's cover.
 *
 * Real cover art when the book has it. Otherwise one is drawn: the book's own two
 * colours, one of seven small scenes, and the title set over it. A library of files is
 * mostly books that came with no art, and seven plain gradients in a grid was the
 * dullest thing in the app.
 *
 * @param lettered whether the drawn cover carries its title. Off where the title is
 *   already set beside it, because the same words twice is one time too many.
 */
@Composable
fun BookCover(
    bookId: String,
    title: String,
    coverPath: String?,
    modifier: Modifier = Modifier,
    author: String? = null,
    lettered: Boolean = true,
) {
    val bitmap = rememberCover(coverPath)

    Box(modifier = modifier.clip(QuireShapes.cover), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CoverGradient.brush(bookId))
                    .coverScene(CoverScene.of(bookId), CoverGradient.accent(bookId)),
                contentAlignment = Alignment.TopStart,
            ) {
                // The same drawing serves a thumbnail and a full cover. Below this
                // width no title is legible, so none is set.
                if (lettered && maxWidth >= 72.dp) {
                    val k = maxWidth.value / 110f
                    // Sized by the cover and not by the reader's text setting. The cover
                    // is a picture of fixed proportions, and larger letters in it run
                    // over the drawing; the title is said again beside it at full size.
                    val density = LocalDensity.current
                    fun size(dp: Float) = with(density) { dp.dp.toSp() }
                    Column(Modifier.padding((10 * k).dp)) {
                        Text(
                            text = title,
                            color = Color.White,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = size((15.5f * k).coerceIn(12f, 27f)),
                                lineHeight = size((18.5f * k).coerceIn(14f, 32f)),
                                hyphens = Hyphens.Auto,
                                lineBreak = LineBreak.Paragraph,
                            ),
                        )
                        if (!author.isNullOrBlank()) {
                            Text(
                                text = author,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = size((11f * k).coerceIn(10f, 15f)),
                                    lineHeight = size((15f * k).coerceIn(13f, 20f)),
                                    fontWeight = FontWeight.Normal,
                                ),
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The cover file as a bitmap, or null when there is none or it cannot be read. */
@Composable
private fun rememberCover(coverPath: String?): ImageBitmap? = remember(coverPath) {
    coverPath?.let { path ->
        runCatching {
            val file = File(path)
            if (!file.exists()) null else BitmapFactory.decodeFile(path)?.asImageBitmap()
        }.getOrNull()
    }
}

/**
 * The deep colour of one book, for the coloured area it lends to a screen.
 *
 * From the real cover when there is one, so the area and the art beside it agree, and
 * from the drawn cover's own colours when there is not. Greyscale on E-ink, like every
 * other colour in the app.
 */
@Composable
fun bookTone(bookId: String, coverPath: String?): Color {
    val eink = LocalQuireTheme.current == QuireThemeName.EINK
    val fromArt = remember(coverPath) {
        coverPath?.let { path ->
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                val sample = (maxOf(bounds.outWidth, bounds.outHeight) / 48).coerceAtLeast(1)
                BitmapFactory.decodeFile(
                    path, BitmapFactory.Options().apply { inSampleSize = sample },
                )?.let { small ->
                    val pixels = IntArray(small.width * small.height)
                    small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
                    CoverTone.of(pixels)
                }
            }.getOrNull()
        }
    }
    return if (eink) CoverGradient.plate(bookId).first
    else fromArt ?: CoverGradient.deep(bookId)
}

/** [bookTone] as the brush a screen's coloured area is painted with. */
@Composable
fun bookBrush(bookId: String, coverPath: String?): Brush {
    val tone = bookTone(bookId, coverPath)
    return Brush.linearGradient(listOf(lerp(tone, Color.White, 0.10f), tone))
}

/**
 * Picks a book's swatch from its id.
 *
 * Derived rather than stored, so it must be stable: a cover that changed between
 * launches would read as a rendering glitch. Swatches are also not theme-bound —
 * per the handoff they belong to the book, not the palette.
 */
object CoverGradient {

    private val palette = listOf(
        Color(0xFF2B3350) to Color(0xFF4A5578),
        Color(0xFF6B4A3A) to Color(0xFF9A7355),
        Color(0xFF2F4739) to Color(0xFF4F6E56),
        Color(0xFF4A2F42) to Color(0xFF74506A),
        Color(0xFF3A3F4A) to Color(0xFF5E6675),
        Color(0xFF5A3A3A) to Color(0xFF8A5C5C),
    )

    val size: Int get() = palette.size

    /**
     * String.hashCode is frequently negative, and a plain remainder would then give
     * a negative index and crash the first time such a book appeared. Masking to
     * unsigned before the remainder keeps it in range.
     */
    fun indexOf(bookId: String): Int {
        val unsigned = bookId.hashCode().toLong() and 0xFFFFFFFFL
        return (unsigned % palette.size).toInt()
    }

    /**
     * The swatch for the active theme. The only way to draw one.
     *
     * Public where [of] and [greyscale] are not, because this was got wrong three
     * times: the library cover, the details header the title sits on, and the share
     * card each reached for the raw gradient, and two of them kept rendering in full
     * colour after E-ink became a greyscale theme. A rule that has to be remembered
     * at every call site is a rule that will be missed at one of them, so the raw
     * swatch is now unreachable from outside.
     */
    @Composable
    fun brush(bookId: String): Brush =
        if (LocalQuireTheme.current == QuireThemeName.EINK) greyscale(bookId)
        else of(bookId)

    /**
     * The book's two colours, for a picture that leaves the app.
     *
     * The one sanctioned exception to [brush]'s rule, and named so it reads as a
     * decision rather than a call site that forgot. A share card is not shown in
     * Quire's palette — it is shown in somebody else's feed — and a reader who
     * picked "Cover" over the five theme styles asked for the book's colours, not
     * their own theme's. Everything drawn *inside* the app still has to go through
     * [brush], which is why [of] stays private.
     */
    fun colorsFor(bookId: String): Pair<Color, Color> = palette[indexOf(bookId)]

    private fun of(bookId: String): Brush {
        val (start, end) = palette[indexOf(bookId)]
        // Taken down a little before type is set on it. White on the palest of the
        // six ends measures 4.24:1 raw, and a cover's author line is small type.
        return Brush.linearGradient(
            listOf(lerp(start, Color.Black, SCRIM), lerp(end, Color.Black, SCRIM)),
        )
    }

    private const val SCRIM = 0.12f

    /** The book's darker colour, deep enough to fill a third of a screen. */
    internal fun deep(bookId: String): Color =
        lerp(palette[indexOf(bookId)].first, Color.Black, 0.08f)

    /** One light colour per swatch, for the scene drawn on it. */
    private val accents = listOf(
        Color(0xFFE9B872), Color(0xFFF2C89B), Color(0xFFE6CF7A),
        Color(0xFFEFA9A0), Color(0xFFA5CBE0), Color(0xFFF4C1A4),
    )

    /** What the scene on a cover is drawn in. Grey on E-ink, where nothing is tinted. */
    @Composable
    fun accent(bookId: String): Color =
        if (LocalQuireTheme.current == QuireThemeName.EINK) Color(0xFFE4E4E4)
        else accents[indexOf(bookId)]

    /** The same colour for a picture that leaves the app. See [colorsFor]. */
    fun accentFor(bookId: String): Color = accents[indexOf(bookId)]

    /**
     * The same swatch as a greyscale plate.
     *
     * Covers are most of what the library shows, and six saturated gradients would
     * undo E-ink on its most visible screen — a greyscale panel cannot show them,
     * which is the whole point of the theme. Luminance is kept so the six swatches
     * stay distinguishable from one another; hue is discarded entirely, and the ramp
     * stops short of both ends so a plate never out-blacks the text or out-whites
     * the page.
     */
    /** Internal rather than private only so CoverGradientTest can reach it. */
    internal fun greyscale(bookId: String): Brush {
        val (start, end) = palette[indexOf(bookId)]
        return Brush.linearGradient(listOf(start.asGrey(), end.asGrey()))
    }

    /** The two greys a swatch prints as. Internal so the properties can be tested. */
    internal fun plate(bookId: String): Pair<Color, Color> {
        val (start, end) = palette[indexOf(bookId)]
        return start.asGrey() to end.asGrey()
    }

    /** Rec. 709 luminance, with the hue dropped. */
    private fun Color.asGrey(): Color {
        val grey = 0.090f + (0.2126f * red + 0.7152f * green + 0.0722f * blue) * 0.780f
        return Color(red = grey, green = grey, blue = grey)
    }
}
