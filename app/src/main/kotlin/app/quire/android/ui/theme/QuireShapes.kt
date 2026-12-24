package app.quire.android.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/**
 * Every corner in the app.
 *
 * Rounder than the handoff's set, and fewer: a control you press is a full pill, a
 * thing you read is a card, and nothing else gets a radius of its own.
 */
@Immutable
object QuireShapes {
    /** Bars, small marks, and a cover drawn as a thumbnail. */
    val chip = RoundedCornerShape(6.dp)

    /** A book's cover. */
    val cover = RoundedCornerShape(8.dp)

    /** A choice inside a sheet, a note under a passage. */
    val option = RoundedCornerShape(18.dp)

    /** Anything pressed: buttons, the navigation pill, a chip that filters. */
    val button = CircleShape

    /** Cards. */
    val card = RoundedCornerShape(24.dp)

    /** Bottom sheets: top corners only. */
    val sheet = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

    /** The coloured area at the head of a screen: bottom corners only. */
    val head = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)

    /** The navigation pill. */
    val pill = CircleShape
}
