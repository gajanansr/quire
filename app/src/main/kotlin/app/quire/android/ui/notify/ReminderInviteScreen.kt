package app.quire.android.ui.notify

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.quire.android.R
import app.quire.android.notify.ReminderCopy
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.ChoicePill
import app.quire.android.ui.common.Foot
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.QuireCard
import app.quire.android.ui.common.QuireRow
import app.quire.android.ui.common.TextAction
import app.quire.android.ui.settings.TimeSheet
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons

/**
 * The one time Quire asks about notifications.
 *
 * Shown after a reading session that recorded real minutes, which is the first
 * moment there is any evidence the reader wants to come back — not on first launch,
 * where the question arrives before there is anything for it to be about and gets
 * the refusal it deserves.
 *
 * Both answers are final. "No thanks" sets the same flag as yes, so the offer is
 * made once either way; anything else would make declining a thing the reader has
 * to keep doing.
 *
 * The reminder itself is on the screen, in the words that would arrive, with the time
 * beside it and changeable. "We'll remind you" without saying what or when is a blank
 * cheque.
 */
@Composable
fun ReminderInviteScreen(
    time: String,
    minuteOfDay: Int,
    use24Hour: Boolean,
    /** A reminder exactly as it would read tomorrow, for the reader's own book. */
    sample: ReminderCopy,
    onTimeChange: (Int) -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    var picking by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(top = 44.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                QuireStrings.REMINDER_INVITE_TITLE, color = colors.ink,
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.padding(horizontal = 10.dp).semantics { heading() },
            )
            Text(
                QuireStrings.REMINDER_INVITE_BODY, color = colors.muted,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
            Spacer(Modifier.height(8.dp))
            QuireCard {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(colors.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        QuireIcon(
                            R.drawable.quire_mark, contentDescription = null,
                            tint = colors.buttonText, size = 22.dp,
                        )
                    }
                    Column {
                        Text(QuireStrings.APP_NAME, color = colors.muted, style = MaterialTheme.typography.labelSmall)
                        Text(sample.title, color = colors.ink, style = MaterialTheme.typography.titleMedium)
                        Text(sample.body, color = colors.muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            QuireCard {
                QuireRow(
                    "Every day at", icon = QuireIcons.Reminder,
                    trailing = { ChoicePill(time, selected = true, onClick = { picking = true }) },
                )
            }
        }
        Foot {
            PrimaryButton(QuireStrings.REMINDER_INVITE_YES, onAccept)
            // Plain text rather than a second button: declining should be effortless,
            // but it should not compete with the offer for attention either way.
            TextAction(QuireStrings.REMINDER_INVITE_NO, onDecline)
        }
    }

    if (picking) {
        TimeSheet(
            minuteOfDay, use24Hour, onDismiss = { picking = false },
            onConfirm = { picking = false; onTimeChange(it) },
        )
    }
}
