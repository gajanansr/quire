package app.quire.android.ui.nav

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.common.floating
import app.quire.android.ui.common.pressable
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes

enum class QuireDestination(val label: String, @DrawableRes val icon: Int) {
    LIBRARY(QuireStrings.NAV_LIBRARY, QuireIcons.Library),
    BOOKMARKS(QuireStrings.NAV_BOOKMARKS, QuireIcons.Bookmarks),
    SETTINGS(QuireStrings.NAV_SETTINGS, QuireIcons.Settings),
}

/**
 * The navigation: a floating pill whose active destination is named while the others
 * stay as icons.
 *
 * The named one is tinted rather than filled. A solid shape down here was a second
 * thing on every screen that looked like the button to press.
 */
@Composable
fun QuirePillNav(
    current: QuireDestination,
    onSelect: (QuireDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.floating(QuireShapes.pill).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuireDestination.entries.forEach { destination ->
            PillItem(destination, destination == current) { onSelect(destination) }
        }
    }
}

@Composable
private fun PillItem(destination: QuireDestination, active: Boolean, onClick: () -> Unit) {
    val colors = Quire.colors
    Row(
        modifier = Modifier
            .heightIn(min = 52.dp)
            .pressable(QuireShapes.pill, role = Role.Tab, onClick = onClick)
            .background(if (active) colors.accentSoft else Color.Transparent)
            .animateContentSize(spring(dampingRatio = 0.75f, stiffness = 500f))
            .padding(horizontal = 20.dp)
            .semantics { contentDescription = destination.label; selected = active },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuireIcon(
            icon = destination.icon,
            // The row already carries the destination's name as its semantics.
            contentDescription = null,
            tint = if (active) colors.accent else colors.muted,
            size = 20.dp,
        )
        // Only the active destination is labelled; that expansion is the pill's
        // whole idea.
        if (active) {
            Text(
                destination.label, color = colors.accent, maxLines = 1,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
            )
        }
    }
}
