package app.quire.android.ui.note

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.IconAction
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.QuireSheet
import app.quire.android.ui.common.SheetTitle
import app.quire.android.ui.theme.HighlightColour
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireHighlights
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes

/**
 * Where a reader writes, reads and changes their own words about a passage.
 *
 * One sheet for all three, and for both the routes in: a passage chosen in the Reader
 * and a mark opened from the Bookmarks list. Two sheets would be two places to get
 * the saving rules wrong, and those rules are the whole of not losing what somebody
 * wrote.
 *
 * The passage sits above the field, in muted, because a note needs something to be
 * about — and because the Bookmarks route arrives with no page on screen to look at.
 *
 * Every decision here is [NoteEdit]'s rather than this file's: whether Save does
 * anything, whether saving writes or clears, and whether Delete exists at all. There
 * is no Compose test dependency in this project, so a branch written inside a
 * composable is a branch nothing checks.
 */
@Composable
fun NoteSheet(
    draft: NoteDraft,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    colour: HighlightColour = HighlightColour.DEFAULT,
) {
    QuireSheet(onDismiss, gap = 16.dp) {
        NoteBody(draft, onTextChange, onSave, onDelete, colour)
    }
}

@Composable
internal fun NoteBody(
    draft: NoteDraft,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    colour: HighlightColour,
) {
    val colors = Quire.colors
    SheetTitle(QuireStrings.NOTE_TITLE) {
        // Only ever offered on a note that exists. A Delete on a blank sheet is a
        // control that cannot do anything.
        if (NoteEdit.canDelete(draft)) {
            IconAction(
                QuireIcons.Remove, QuireStrings.NOTE_DELETE, onDelete, tint = colors.errorText,
            )
        }
    }

    // The passage, in the colour it wears on the page. Three lines at most: it is here
    // to say what the note is about, and the room belongs to the reader's own words.
    if (draft.snippet.isNotBlank()) {
        Text(
            buildAnnotatedString {
                withStyle(
                    SpanStyle(background = QuireHighlights.over(Quire.theme, colour), color = colors.ink),
                ) { append(draft.snippet.trim()) }
            },
            maxLines = 3, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.headlineSmall,
        )
    }

    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp, max = 260.dp)
            .clip(QuireShapes.option)
            .background(colors.bgAlt)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        BasicTextField(
            value = draft.text,
            onValueChange = onTextChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
                .semantics { contentDescription = QuireStrings.NOTE_TITLE },
            decorationBox = { field ->
                if (draft.text.isEmpty()) {
                    Text(
                        QuireStrings.NOTE_HINT, color = colors.muted,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                field()
            },
        )
    }

    // Live exactly when saving would do something. Dismissing the sheet is the way to
    // cancel, by the swipe or the tap outside every other sheet here closes with.
    Column(Modifier.imePadding()) {
        PrimaryButton(QuireStrings.NOTE_SAVE, onSave, enabled = NoteEdit.canSave(draft))
    }
}
