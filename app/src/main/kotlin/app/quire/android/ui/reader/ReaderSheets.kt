package app.quire.android.ui.reader

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.quire.android.share.TextHandoff
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.QuireRow
import app.quire.android.ui.common.QuireSheet
import app.quire.android.ui.common.QuireSwitch
import app.quire.android.ui.common.RowLine
import app.quire.android.ui.common.SheetTitle
import app.quire.android.ui.common.pressable
import app.quire.android.ui.common.sheetRows
import app.quire.android.ui.settings.ThemePicker
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.theme.QuireThemeName
import app.quire.android.ui.theme.ReaderFont
import app.quire.android.ui.theme.SourceSerif
import app.quire.core.model.ChapterRef
import kotlin.math.roundToInt

/**
 * Type and theme.
 *
 * Everything here changes the page immediately, and the page stays bright enough above
 * the sheet to watch it happen. Size comes first, because a reader who opens this is
 * nearly always here because the current size is uncomfortable right now.
 */
@Composable
fun TypographySheet(
    preferences: ReaderPreferences,
    theme: QuireThemeName,
    onFontChange: (ReaderFont) -> Unit,
    onSizeChange: (Float) -> Unit,
    onJustifyChange: (Boolean) -> Unit,
    onThemeChange: (QuireThemeName) -> Unit,
    onDismiss: () -> Unit,
) {
    QuireSheet(onDismiss, dim = 0.16f) {
        TypographyBody(preferences, theme, onFontChange, onSizeChange, onJustifyChange, onThemeChange)
    }
}

@Composable
internal fun TypographyBody(
    preferences: ReaderPreferences,
    theme: QuireThemeName,
    onFontChange: (ReaderFont) -> Unit,
    onSizeChange: (Float) -> Unit,
    onJustifyChange: (Boolean) -> Unit,
    onThemeChange: (QuireThemeName) -> Unit,
) {
    val colors = Quire.colors
    Row(
        Modifier.fillMaxWidth().clip(QuireShapes.button).background(colors.bgAlt).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SizeStep(16, "Smaller text", enabled = preferences.fontSizeSp > ReaderPreferences.MIN_SIZE) {
            onSizeChange(-ReaderPreferences.STEP)
        }
        Text(
            "Text size ${preferences.fontSizeSp.roundToInt()}", color = colors.ink,
            textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f),
        )
        SizeStep(26, "Larger text", enabled = preferences.fontSizeSp < ReaderPreferences.MAX_SIZE) {
            onSizeChange(ReaderPreferences.STEP)
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReaderFont.entries.forEach { font ->
            FontTile(font, font == preferences.font, Modifier.weight(1f)) { onFontChange(font) }
        }
    }

    ThemePicker(theme, onThemeChange)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            JUSTIFY, color = colors.ink, style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        QuireSwitch(preferences.justify, JUSTIFY, onJustifyChange)
    }
}

/** What "justified" means to somebody who has never set type. */
private const val JUSTIFY = "Straight right edge"

@Composable
private fun SizeStep(letterSp: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = Quire.colors
    Box(
        Modifier
            .size(width = 76.dp, height = 48.dp)
            .pressable(QuireShapes.button, enabled = enabled, onClick = onClick)
            .background(colors.card)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "A", fontFamily = SourceSerif, fontSize = letterSp.sp,
            // A disabled step is shown, not hidden: the bounds are part of the control.
            color = if (enabled) colors.ink else colors.muted.copy(alpha = 0.4f),
        )
    }
}

/** A typeface, shown in itself. "Lora" as a word tells nobody what Lora looks like. */
@Composable
private fun FontTile(font: ReaderFont, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = Quire.colors
    Column(
        modifier
            .pressable(QuireShapes.option, onClick = onClick)
            .background(if (chosen) colors.accentSoft else colors.bgAlt)
            // Selection cannot rest on a tint alone. On E-ink the two fills are two
            // near greys, and a border reads at any chroma.
            .border(2.dp, if (chosen) colors.accent else Color.Transparent, QuireShapes.option)
            .semantics(mergeDescendants = true) { selected = chosen }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Aa", fontFamily = font.family(), fontSize = 25.sp, lineHeight = 32.sp,
            color = if (chosen) colors.accent else colors.ink,
        )
        Text(
            font.label, color = if (chosen) colors.accent else colors.ink, maxLines = 1,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/**
 * The table of contents.
 *
 * Flat, even for books whose outline has levels: a reader looking for a chapter wants a
 * list they can scan. It opens at the chapter they are in, because in a book of ninety
 * chapters the top of the list is nowhere near them.
 */
@Composable
fun ContentsSheet(
    chapters: List<ChapterRef>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    QuireSheet(onDismiss, gap = 12.dp) { ContentsBody(chapters, currentIndex, onSelect) }
}

@Composable
internal fun ContentsBody(
    chapters: List<ChapterRef>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = Quire.colors
    SheetTitle(QuireStrings.CONTENTS) {
        if (chapters.isNotEmpty()) {
            Text(
                if (chapters.size == 1) "1 chapter" else "${chapters.size} chapters",
                color = colors.muted, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    if (chapters.isEmpty()) {
        Text(
            "This book has no chapters to jump between.", color = colors.muted,
            style = MaterialTheme.typography.bodyLarge,
        )
        return
    }

    val at = chapters.indexOfFirst { it.index == currentIndex }.coerceAtLeast(0)
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (at - 2).coerceAtLeast(0))
    LazyColumn(
        Modifier.sheetRows(8.dp).heightIn(max = 520.dp), state = list,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(chapters, key = { it.index }) { ref ->
            val current = ref.index == currentIndex
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable(QuireShapes.option) { onSelect(ref.index) }
                    .background(if (current) colors.accentSoft else Color.Transparent)
                    .heightIn(min = 54.dp)
                    .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "${ref.index + 1}", textAlign = TextAlign.Center,
                    color = if (current) colors.accent else colors.muted,
                    style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(30.dp),
                )
                Text(
                    ref.title ?: "Chapter ${ref.index + 1}", color = colors.ink,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 17.sp, lineHeight = 22.sp),
                    modifier = Modifier.weight(1f),
                )
                if (current) {
                    Text(
                        "You are here", color = colors.accent,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

/**
 * Everything that hands the chosen passage to another app.
 *
 * [SelectionMenu] holds the rule; this draws it.
 *
 * **Quire does none of these itself.** It has no `INTERNET` permission — the manifest
 * removes it and `NoNetworkPermissionTest` fails the build the day one returns — so
 * the passage goes to an app the reader already has, and that is the whole feature.
 *
 * An action nothing on the phone answers is shown quiet rather than hidden, says so
 * under its name, and a tap on it says why. Hiding would be tidier and silent: the
 * sheet would be a different sheet on every phone, and nobody could be told where
 * anything is.
 */
@Composable
fun SelectionMoreSheet(
    passage: String,
    available: Set<TextHandoff>,
    onShare: () -> Unit,
    onHandoff: (TextHandoff) -> Unit,
    onDismiss: () -> Unit,
) {
    QuireSheet(onDismiss, gap = 12.dp) { SelectionMoreBody(passage, available, onShare, onHandoff) }
}

@Composable
internal fun SelectionMoreBody(
    passage: String,
    available: Set<TextHandoff>,
    onShare: () -> Unit,
    onHandoff: (TextHandoff) -> Unit,
) {
    val colors = Quire.colors
    var explaining by remember { mutableStateOf<SelectionAction?>(null) }
    if (passage.isNotBlank()) {
        Text(
            "\u201C${passage.trim()}\u201D", color = colors.muted, maxLines = 3,
            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.headlineSmall,
        )
    }
    Column(Modifier.sheetRows().animateContentSize()) {
        SelectionMenu.overflow(available).forEachIndexed { i, item ->
            if (i > 0) RowLine()
            QuireRow(
                if (item.action == SelectionAction.SHARE) QuireStrings.SHARE_AS_CARD
                else SelectionMenu.label(item.action),
                subtitle = when {
                    explaining == item.action -> SelectionMenu.unavailable(item.action)
                    !item.enabled -> "No app for this on your phone yet"
                    item.action == SelectionAction.TRANSLATE -> QuireStrings.TRANSLATE_HINT
                    item.action == SelectionAction.DICTIONARY -> QuireStrings.DICTIONARY_HINT
                    else -> null
                },
                icon = when (item.action) {
                    SelectionAction.TRANSLATE -> QuireIcons.Translate
                    SelectionAction.DICTIONARY -> QuireIcons.Dictionary
                    else -> QuireIcons.Share
                },
                tint = if (item.enabled) null else colors.muted,
                chevron = false,
                // Still pressable when nothing would answer it. A row that refuses the
                // tap has nothing to say, and "nothing happened" reads as a broken app.
                onClick = {
                    val handoff = SelectionMenu.handoff(item.action)
                    when {
                        !item.enabled -> explaining = item.action
                        handoff == null -> onShare()
                        else -> onHandoff(handoff)
                    }
                },
            )
        }
    }
}
