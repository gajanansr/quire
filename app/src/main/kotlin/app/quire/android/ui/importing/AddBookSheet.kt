package app.quire.android.ui.importing

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.QuireSheet
import app.quire.android.ui.common.SheetTitle
import app.quire.android.ui.theme.Quire

/**
 * The Add a book sheet.
 *
 * One action. Resisting the urge to add a second source is the point: what the sheet
 * is for is the sentence above the button, which is the only place a reader learns
 * that the file they pick is copied and can go afterwards.
 */
@Composable
fun AddBookSheet(
    onChooseFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    QuireSheet(onDismiss) {
        SheetTitle(QuireStrings.ADD_BOOK_TITLE)
        Text(
            QuireStrings.ADD_BOOK_BODY,
            color = Quire.colors.muted,
            style = MaterialTheme.typography.bodyLarge,
        )
        PrimaryButton(QuireStrings.CHOOSE_A_FILE, onChooseFile)
    }
}
