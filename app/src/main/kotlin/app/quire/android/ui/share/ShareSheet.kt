package app.quire.android.ui.share

import app.quire.android.ui.theme.coloured
import app.quire.core.habit.Quires
import app.quire.android.ui.library.coverScene
import app.quire.android.ui.library.CoverScene
import app.quire.android.ui.library.CoverGradient
import app.quire.android.ui.library.BookCover
import app.quire.android.ui.common.pressable
import app.quire.android.ui.common.QuireSheet
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.Gathering
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import app.quire.android.share.ShareIntents
import app.quire.android.share.Sharing
import app.quire.android.ui.QuireStrings
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.theme.ReaderFont
import app.quire.android.ui.theme.SourceSerif
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.quire.core.habit.ReadingDay

/** What is being shared. */
sealed interface ShareCard {
    data class Quote(
        val bookId: String,
        val bookTitle: String,
        val author: String?,
        val text: String,
        val chapterLabel: String,
        /**
         * The face the reader was reading this passage in.
         *
         * A quote card is *their* passage, so it is set in the face they chose in the
         * typography sheet rather than in whatever the card was hardcoded to. It
         * travels on the card rather than as a parameter of the sheet because the
         * sheet is hosted in `QuireRoot`, which has no reader and no business knowing
         * about reading preferences — and because the only route that has an answer is
         * the Reader, which is also the only route that builds this.
         *
         * [ReaderFont.SERIF] for the routes with no reader at all: a book's
         * description from Book Details, and a saved bookmark.
         */
        val font: ReaderFont = ReaderFont.SERIF,
        /** The cover file, for a card about the book itself. */
        val coverPath: String? = null,
        /** A few words over a card that is about the book itself: "Just finished". */
        val occasion: String = "",
    ) : ShareCard {
        /**
         * Whether there are words to quote.
         *
         * Most files carry no description, and sharing a book from its own page used to
         * hand over a pair of quotation marks with nothing between them.
         */
        val isPassage: Boolean get() = text.isNotBlank()
    }

    data class Streak(
        val days: Int,
        val week: List<ReadingDay>,
        val goalMinutes: Int,
        /** Every day read, for the gathering drawn above the number. */
        val daysRead: Int = 0,
    ) : ShareCard
}

/**
 * A card as plain text.
 *
 * The same thing the picture says, for the destinations that take words. Written
 * once so the image and the text can never disagree about what was shared.
 */
fun ShareCard.asText(): String = when (this) {
    is ShareCard.Quote -> buildString {
        if (isPassage) {
            append('\u201C').append(text.trim()).append('\u201D').append("\n\n\u2014 ")
        } else if (occasion.isNotBlank()) {
            append(occasion).append(": ")
        }
        append(bookTitle)
        author?.takeIf { it.isNotBlank() }?.let { append(", ").append(it) }
        if (chapterLabel.isNotBlank()) append(" (").append(chapterLabel).append(')')
    }

    is ShareCard.Streak ->
        if (days == 1) "1 day reading streak on Quire."
        else "$days day reading streak on Quire."
}

/**
 * The share sheet.
 *
 * The card, the colours it can come in, a caption, and one button. Sharing the picture
 * is what this sheet is for, so it is the button; the other three things that can
 * happen to a card are named quietly under it.
 *
 * They are the things that actually happen, not apps. A recognisable mark without the
 * SDK and the brand guidelines is a trademark problem, and the system chooser is where
 * the reader picks the app anyway.
 *
 * Nothing here runs without a tap. Quire declares no `INTERNET` permission; the
 * chooser is the only route off this device and the reader opens it themselves.
 */
@Composable
fun ShareSheet(
    card: ShareCard,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var caption by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(ShareCardStyle.COVER) }
    // What has been done so far, so that saving says it saved. The sheet used to close
    // in silence, which is also what it does when nothing happened.
    var done by remember { mutableStateOf<CardAction?>(null) }

    // The card is captured from the composable already on screen rather than drawn
    // a second time into a bitmap. Two descriptions of the same card would drift,
    // and the one nobody looks at would be the one that shipped.
    val cardLayer = rememberGraphicsLayer()

    fun withCard(use: (android.graphics.Bitmap) -> Unit) {
        scope.launch { use(cardLayer.toImageBitmap().asAndroidBitmap()) }
    }

    QuireSheet(onDismiss, gap = 14.dp) {
        ShareBody(
            card = card, style = style, caption = caption, done = done, layer = cardLayer,
            onStyle = { style = it },
            onCaption = { caption = it },
            onAction = { action ->
                when (action) {
                    CardAction.PICTURE -> withCard { bitmap ->
                        Sharing.start(
                            context,
                            ShareIntents.image(
                                Sharing.cacheCard(context, bitmap), QuireStrings.SHARE,
                            ),
                        )
                        onDismiss()
                    }

                    CardAction.TEXT -> {
                        Sharing.start(
                            context, ShareIntents.text(bodyOf(card, caption), QuireStrings.SHARE),
                        )
                        onDismiss()
                    }

                    CardAction.COPY -> {
                        Sharing.copy(context, QuireStrings.SHARE, bodyOf(card, caption))
                        done = CardAction.COPY
                    }

                    CardAction.SAVE -> withCard { bitmap ->
                        // Below API 29 writing to the picture library needs a
                        // permission Quire does not ask for, so the reader gets the
                        // chooser instead — which reaches the gallery anyway, by way
                        // of them picking it.
                        val saved = Sharing.saveToPictures(context, bitmap, cardFileName(card))
                        if (saved == null) {
                            Sharing.start(
                                context,
                                ShareIntents.image(
                                    Sharing.cacheCard(context, bitmap), QuireStrings.SAVE,
                                ),
                            )
                            onDismiss()
                        } else {
                            done = CardAction.SAVE
                        }
                    }
                }
            },
        )
    }
}

/** The four things that can happen to a card. */
internal enum class CardAction { PICTURE, TEXT, COPY, SAVE }

@Composable
internal fun ColumnScope.ShareBody(
    card: ShareCard,
    style: ShareCardStyle,
    caption: String,
    done: CardAction?,
    layer: GraphicsLayer,
    onStyle: (ShareCardStyle) -> Unit,
    onCaption: (String) -> Unit,
    onAction: (CardAction) -> Unit,
) {
    val colors = Quire.colors
    val palette = paletteFor(card, style)

    // As large as the room allows and no larger: on a short phone the card gives up
    // height before the button under it is pushed off the screen.
    val screen = LocalConfiguration.current
    val cardHeight =
        (screen.screenHeightDp * 0.46f / screen.fontScale.coerceAtLeast(1f)).coerceIn(200f, 400f).dp
    Box(
        Modifier
            .align(Alignment.CenterHorizontally)
            .height(cardHeight)
            .aspectRatio(9f / 16f)
            .shadow(12.dp, QuireShapes.card)
            .clip(QuireShapes.card)
            .drawWithContent {
                // Recorded larger than it is shown, then drawn back down. The preview is
                // unchanged; the exported PNG is about 1080 wide. It matters because a
                // feed recompresses whatever it is given, which turns a serif quote to
                // mush. Scaling the recording re-rasterises the type at the larger size
                // rather than enlarging pixels, so the words stay sharp.
                val k = exportScale(size.width)
                val exported = IntSize((size.width * k).toInt(), (size.height * k).toInt())
                layer.record(size = exported) {
                    scale(k, pivot = Offset.Zero) { this@drawWithContent.drawContent() }
                }
                scale(1f / k, pivot = Offset.Zero) { drawLayer(layer) }
            },
    ) {
        when (card) {
            is ShareCard.Quote -> QuoteCard(card, palette, scenic = style == ShareCardStyle.COVER)
            is ShareCard.Streak -> StreakCard(card, palette)
        }
    }

    Row(Modifier.align(Alignment.CenterHorizontally)) {
        ShareCardStyle.entries.forEach { option ->
            Swatch(option.label, paletteFor(card, option), option == style) { onStyle(option) }
        }
    }

    // A real field, not a drawing of one. A caption box that cannot be typed in is
    // worse than none: it promises an edit and then sends the passage without it.
    BasicTextField(
        value = caption,
        onValueChange = onCaption,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.accent),
        maxLines = 3,
        modifier = Modifier
            .fillMaxWidth()
            .clip(QuireShapes.option)
            .background(colors.bgAlt)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        decorationBox = { field ->
            Box {
                if (caption.isEmpty()) {
                    Text(
                        QuireStrings.ADD_A_CAPTION, color = colors.muted,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                field()
            }
        },
    )

    PrimaryButton(QuireStrings.SHARE_IMAGE, { onAction(CardAction.PICTURE) }, icon = QuireIcons.Share)

    Row(Modifier.fillMaxWidth()) {
        // A "T", not the paper plane this used to wear. The plane is the universal send
        // mark, and it was sitting on the one destination that throws the picture away.
        // Reported twice as "the share still sends only text". The glyph now says
        // letters, which is what this button sends.
        Destination(QuireIcons.Words, QuireStrings.SHARE_TEXT) { onAction(CardAction.TEXT) }
        Destination(
            if (done == CardAction.COPY) QuireIcons.Done else QuireIcons.Copy,
            if (done == CardAction.COPY) QuireStrings.COPIED else QuireStrings.COPY_TEXT,
        ) { onAction(CardAction.COPY) }
        Destination(
            if (done == CardAction.SAVE) QuireIcons.Done else QuireIcons.Save,
            if (done == CardAction.SAVE) "Saved" else QuireStrings.SAVE,
        ) { onAction(CardAction.SAVE) }
    }
}

/**
 * How much larger the shared picture is than the preview.
 *
 * Aimed at 1080 wide, which is what a story is, and never more than four times: every
 * step up costs memory on the way to a PNG for a picture nobody zooms into.
 */
internal fun exportScale(previewWidthPx: Float): Float =
    if (previewWidthPx <= 0f) 1f else (EXPORT_WIDTH / previewWidthPx).coerceIn(1f, 4f)

private const val EXPORT_WIDTH = 1080f

/**
 * The card as words: the reader's caption, the passage, and the same footer the
 * picture carries. A passage shared as text and the same passage shared as an image
 * should not read differently.
 */
private fun bodyOf(card: ShareCard, caption: String): String {
    val note = caption.trim()
    val footer = "${QuireStrings.APP_NAME} \u00B7 ${QuireStrings.SHARE_FOOTER}"
    return listOf(note, card.asText(), footer)
        .filter { it.isNotBlank() }
        .joinToString("\n\n")
}

/** A filename a reader will recognise in their gallery months later. */
private fun cardFileName(card: ShareCard): String {
    val stem = when (card) {
        is ShareCard.Quote -> card.bookTitle
        is ShareCard.Streak -> "reading-streak"
    }
    val safe = stem.lowercase().map { if (it.isLetterOrDigit()) it else '-' }
        .joinToString("").trim('-').take(40).ifBlank { "quire" }
    return "quire-$safe-${System.currentTimeMillis()}.png"
}

@Composable
private fun RowScope.Destination(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    val colors = Quire.colors
    Column(
        Modifier.weight(1f).heightIn(min = 64.dp).pressable(QuireShapes.option, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        QuireIcon(icon, contentDescription = null, tint = colors.accent, size = QuireIcons.Size.Large)
        Text(
            label, color = colors.ink, maxLines = 1, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/**
 * One card's measurements, in the units Compose draws in.
 *
 * The type sizes come back pinned against the reader's system font scale —
 * `Dp.toSp()` divides by it, so what is rendered is the number of pixels the card's
 * proportions asked for. A share card is a picture with fixed proportions and no way
 * to re-flow once it is a PNG; if an accessibility font scale grew the passage but not
 * the card, the quote would run off the bottom of an export nobody can fix.
 */
private data class CardFrame(
    val margin: Dp,
    val gap: Dp,
    val label: TextUnit,
    val wordmark: TextUnit,
    val display: TextUnit,
)

@Composable
private fun cardFrameOf(widthDp: Float): CardFrame {
    val metrics = CardMetrics.of(widthDp)
    val density = LocalDensity.current
    return with(density) {
        CardFrame(
            margin = metrics.marginDp.dp,
            gap = metrics.gapDp.dp,
            label = metrics.labelSp.dp.toSp(),
            wordmark = metrics.wordmarkSp.dp.toSp(),
            display = metrics.displaySp.dp.toSp(),
        )
    }
}

@Composable
private fun QuoteCard(card: ShareCard.Quote, palette: CardPalette, scenic: Boolean) {
    // The card asks how wide it actually is rather than assuming the sheet's preview
    // width. Everything below is a fraction of that, which is what makes the preview
    // and the exported PNG the same design at two scales — see [CardMetrics].
    //
    // On the cover style the book's own picture stands behind the words, faint enough
    // that the passage keeps its contrast. Six colours of plain gradient all looked
    // like the same card.
    val scene = remember(card.bookId) { CoverScene.of(card.bookId) }
    val picture = if (scenic) {
        Modifier.coverScene(scene, CoverGradient.accentFor(card.bookId), SCENE_BEHIND_WORDS)
    } else Modifier
    BoxWithConstraints(Modifier.fillMaxSize().background(palette.brush).then(picture)) {
        if (!card.isPassage) {
            BookCard(card, palette, cardFrameOf(maxWidth.value))
            return@BoxWithConstraints
        }
        val frame = cardFrameOf(maxWidth.value)
        val density = LocalDensity.current
        Column(
            Modifier.fillMaxSize().padding(frame.margin),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    card.bookTitle,
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = frame.label,
                    lineHeight = frame.label * LABEL_LEADING,
                    style = MaterialTheme.typography.labelSmall,
                )
                card.author?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        it,
                        color = palette.muted,
                        fontSize = frame.label,
                        lineHeight = frame.label * LABEL_LEADING,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            // Centred in its own field rather than hung under the title. A six-word
            // passage and a six-hundred-character one get the same field; the short
            // one sits in the middle of it with air either side, the long one fills
            // it. Left to SpaceBetween alone the short passage clings to the title
            // with all the emptiness below it, which reads as a layout that gave up.
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = frame.gap),
                contentAlignment = Alignment.Center,
            ) {
                // The field asks how big it actually is, and the passage is fitted to
                // that. `CardMetrics` used to carry a QUOTE_HEIGHT fraction saying how
                // much of the card the passage might have — an estimate of a height
                // this weighted box already knows exactly, and a second description of
                // it. The two could disagree by a line, and when they did the line
                // went off the bottom of a PNG that cannot re-flow.
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val field = QuoteFit.Field(
                        widthDp = this@BoxWithConstraints.maxWidth.value,
                        heightDp = this@BoxWithConstraints.maxHeight.value,
                    )
                    // The reader's own face, not the card's. A quote card is their
                    // passage; setting it in a face they did not choose makes it a
                    // picture of Quire's opinion instead. The wordmark below stays
                    // Source Serif — that is Quire's mark, and a brand line that
                    // changes typeface with a preference is not a brand line.
                    //
                    // And the face is not only drawn in, it is *measured* in: the
                    // fitter lays the passage out with exactly the style below, so
                    // Lora's wider advance costs a size step and Work Sans's does not,
                    // which a single average character width could never express.
                    val measurer = rememberTextMeasurer()
                    val fit = remember(card.text, card.font, field, density, measurer) {
                        QuoteFit.of(card.text, field) { text, size ->
                            val layout = measurer.measure(
                                text = text,
                                style = quoteTextStyle(card.font, size, density),
                                constraints = Constraints(
                                    maxWidth = with(density) { field.widthDp.dp.roundToPx() },
                                ),
                            )
                            QuoteFit.Laid(
                                heightDp = with(density) { layout.size.height.toDp().value },
                                lines = layout.lineCount,
                            )
                        }
                    }
                    Text(
                        text = fit.text,
                        color = palette.ink,
                        style = quoteTextStyle(card.font, fit.size, density),
                        // The passage was measured to fit, so this never fires. It is
                        // here so that if it ever did, the reader would see an ellipsis
                        // rather than a sentence that stops.
                        maxLines = fit.maxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            Column {
                // No chapter line. "Chapter 1" tells a stranger scrolling past
                // nothing about the passage, and on a book whose chapters are bare
                // numbers it is a stray digit under someone's words. The card names
                // the book and its author, which is the attribution that matters;
                // the chapter still travels on the text share, where a reader is
                // looking something up rather than looking at it.
                Wordmark(palette, frame)
            }
        }
    }
}

/** A card about a book rather than a passage from it: its cover, its name, its author. */
@Composable
private fun BookCard(card: ShareCard.Quote, palette: CardPalette, frame: CardFrame) {
    Column(Modifier.fillMaxSize().padding(frame.margin)) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BookCover(
                bookId = card.bookId, title = card.bookTitle, coverPath = card.coverPath,
                lettered = false,
                modifier = Modifier.fillMaxWidth(0.56f).aspectRatio(0.68f)
                    .shadow(10.dp, QuireShapes.cover),
            )
            Spacer(Modifier.height(frame.gap * 1.6f))
            if (card.occasion.isNotBlank()) {
                Text(
                    card.occasion, color = palette.muted, fontSize = frame.label,
                    lineHeight = frame.label * LABEL_LEADING, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Text(
                card.bookTitle, color = palette.ink, fontFamily = SourceSerif,
                fontSize = frame.label * 1.7f, lineHeight = frame.label * 2.1f,
                maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            card.author?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it, color = palette.muted, fontSize = frame.label, maxLines = 1,
                    lineHeight = frame.label * LABEL_LEADING, overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Wordmark(palette, frame)
    }
}

/** How strongly the cover's picture shows behind a passage. */
private const val SCENE_BEHIND_WORDS = 0.2f

@Composable
private fun StreakCard(card: ShareCard.Streak, palette: CardPalette) {
    BoxWithConstraints(Modifier.fillMaxSize().background(palette.brush)) {
        val frame = cardFrameOf(maxWidth.value)
        Column(
            Modifier.fillMaxSize().padding(frame.margin),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Reading streak",
                color = palette.muted,
                fontSize = frame.label,
                lineHeight = frame.label * LABEL_LEADING,
                style = MaterialTheme.typography.labelSmall,
            )

            // The same proportional frame as the quote card. Two cards that share a
            // shape and not a set of measurements drift apart one edit at a time.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                val sheets = Quires.of(card.daysRead).sheets
                if (sheets > 0) {
                    Gathering(sheets, Modifier.fillMaxWidth(0.8f), animated = false)
                    Spacer(Modifier.height(frame.gap * 0.6f))
                }
                Text(
                    "${card.days}",
                    color = palette.ink,
                    fontFamily = SourceSerif,
                    fontSize = frame.display,
                    lineHeight = frame.display * 1.15f,
                    style = MaterialTheme.typography.displayLarge,
                )
                Text(
                    if (card.days == 1) "day" else "days",
                    color = palette.muted,
                    fontSize = frame.label,
                    lineHeight = frame.label * LABEL_LEADING,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(frame.gap * 1.5f))
                Row(horizontalArrangement = Arrangement.spacedBy(frame.gap / 2)) {
                    card.week.forEach { day ->
                        val met = card.goalMinutes > 0 && day.minutes >= card.goalMinutes
                        Box(
                            Modifier
                                .size(width = frame.gap, height = frame.gap * 2.5f)
                                .clip(QuireShapes.chip)
                                .background(
                                    if (met) palette.ink
                                    else palette.ink.copy(alpha = 0.22f)
                                ),
                        )
                    }
                }
            }

            Wordmark(palette, frame)
        }
    }
}

/** Leading for the card's small labels, as a multiple of their size. */
private const val LABEL_LEADING = 1.3f

/**
 * The card's footer: what this is, and how to get it.
 *
 * The tagline used to sit here, which is lovely and tells a stranger nothing they can
 * act on. A shared card is the only piece of Quire most people will ever see, so the
 * second line is an invitation instead. It lives in [QuireStrings.SHARE_FOOTER]
 * beside the text share's own footer, so a passage posted as words and the same
 * passage posted as a picture say the same thing — and so it becomes a store link the
 * day there is one to point at, in a single edit.
 */
@Composable
private fun Wordmark(palette: CardPalette, frame: CardFrame) {
    Column {
        Text(
            QuireStrings.APP_NAME,
            color = palette.ink,
            fontFamily = SourceSerif,
            fontSize = frame.wordmark,
            lineHeight = frame.wordmark * 1.25f,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            QuireStrings.SHARE_FOOTER,
            color = palette.muted,
            fontSize = frame.label,
            lineHeight = frame.label * LABEL_LEADING,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/**
 * A style's colours for this card.
 *
 * A streak belongs to no book, so there is no cover for its first style to use. It gets
 * the coloured area of the streak screen itself; falling through to Night, as it did,
 * put the same dark dot in the row twice.
 */
@Composable
private fun paletteFor(card: ShareCard, style: ShareCardStyle): CardPalette = when {
    card is ShareCard.Quote -> style.palette(card.bookId)
    style == ShareCardStyle.COVER -> coloured(Quire.theme).let { (head, foot) ->
        CardPalette(listOf(head, foot), Color.White, Color.White.copy(alpha = 0.86f))
    }
    else -> style.palette(null)
}

/**
 * One style to pick from.
 *
 * Drawn as the palette itself rather than labelled: the swatch is the answer to the
 * question being asked, and six words would crowd a sheet that is mostly picture. A
 * ring marks the chosen one, and the name travels in the semantics so a screen reader
 * hears "Sepia" rather than "button".
 */
@Composable
private fun Swatch(
    label: String,
    palette: CardPalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Quire.colors
    Box(
        modifier = Modifier
            // The dot is small and the thing a thumb has to hit is not.
            .size(46.dp)
            .clip(CircleShape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .border(
                    width = 2.dp, shape = CircleShape,
                    color = if (selected) colors.accent else Color.Transparent,
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(palette.brush)
                // The paper swatch is the colour of the sheet it sits on.
                .border(1.dp, colors.border, CircleShape),
        )
    }
}
