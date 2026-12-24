package app.quire.android.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.quire.android.R
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import app.quire.core.model.FailureReason

/**
 * An empty screen: a picture, a line, what to do about it, and one action at most.
 *
 * Centred in what is left of the screen, a little high, which is where the eye lands.
 */
@Composable
fun EmptyState(
    title: String,
    hint: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    @DrawableRes actionIcon: Int? = null,
    onAction: (() -> Unit)? = null,
    picture: @Composable () -> Unit = { ShelfPicture() },
) {
    val colors = Quire.colors
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(top = 24.dp, bottom = 130.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        picture()
        Spacer(Modifier.height(26.dp))
        Text(
            title,
            color = colors.ink,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            hint,
            color = colors.muted,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(26.dp))
            PrimaryButton(actionLabel, onAction, icon = actionIcon)
        }
    }
}

/** Three places on a shelf, with Quire's own mark in the middle one. */
@Composable
fun ShelfPicture() {
    val colors = Quire.colors
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GapOnShelf(-6f)
        Box(
            Modifier
                .size(width = 76.dp, height = 112.dp)
                .clip(QuireShapes.cover)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            QuireIcon(
                R.drawable.quire_mark, contentDescription = null,
                tint = colors.accent, size = 40.dp,
            )
        }
        GapOnShelf(6f)
    }
}

@Composable
private fun GapOnShelf(tilt: Float) {
    val line = Quire.colors.muted.copy(alpha = 0.45f)
    Canvas(Modifier.size(width = 62.dp, height = 92.dp).rotate(tilt)) {
        drawRoundRect(
            color = line,
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = Stroke(
                width = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())),
            ),
        )
    }
}

/**
 * An import that did not work.
 *
 * What went wrong in a few words, what to do about it, one way forward and one way
 * out. The way out matters: this screen owns the whole app while it is up, and before
 * it had one, the only thing a reader could do was try again.
 */
@Composable
fun ErrorState(
    reason: FailureReason,
    onTryAnother: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    Column(modifier.background(colors.bg).statusBarsPadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(colors.errorBg),
                contentAlignment = Alignment.Center,
            ) {
                if (reason == FailureReason.ENCRYPTED) {
                    QuireIcon(
                        QuireIcons.Private, contentDescription = null,
                        tint = colors.errorText, size = 34.dp,
                    )
                } else {
                    Text(
                        "!", color = colors.errorText,
                        style = MaterialTheme.typography.displayMedium,
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(
                QuireStrings.failureTitle(reason),
                color = colors.ink,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                QuireStrings.explain(reason),
                color = colors.muted,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Foot {
            PrimaryButton(
                if (reason == FailureReason.INSUFFICIENT_STORAGE) QuireStrings.TRY_AGAIN
                else QuireStrings.TRY_ANOTHER_FILE,
                onTryAnother,
            )
            TextAction(QuireStrings.BACK_TO_LIBRARY, onLeave)
        }
    }
}
