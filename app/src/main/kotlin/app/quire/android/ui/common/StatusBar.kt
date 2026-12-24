package app.quire.android.ui.common

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.activity.compose.LocalActivity
import androidx.core.view.WindowCompat
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireThemeName

/**
 * What is behind the clock and the battery, so that they can be read.
 *
 * Android draws them over the app in black or white and has to be told which. Quire
 * never said, so they followed the phone's own light or dark setting: a reader using
 * the Night theme on a light phone had a black clock on a black page.
 *
 * A count rather than a flag, because one screen leaves as the next arrives and the two
 * overlap for a frame. A flag cleared by the leaving screen would undo the arriving one.
 */
@Stable
class BehindTheClock {
    internal var coloured by mutableIntStateOf(0)
    internal var wholly by mutableIntStateOf(0)
    val onColour: Boolean get() = coloured > 0
}

val LocalBehindTheClock = compositionLocalOf { BehindTheClock() }

/** Said by a screen whose top, or all of it if [whole], is a coloured area. */
@Composable
fun ColourBehindClock(whole: Boolean = false, active: Boolean = true) {
    val behind = LocalBehindTheClock.current
    DisposableEffect(active, whole) {
        if (active) behind.coloured++
        if (active && whole) behind.wholly++
        onDispose {
            if (active) behind.coloured--
            if (active && whole) behind.wholly--
        }
    }
}

/** The same for a page whose coloured head scrolls away from under the clock. */
@Composable
fun ColourBehindClock(scroll: ScrollState, headHeight: Dp) {
    val limit = with(LocalDensity.current) { headHeight.roundToPx() }
    val under by remember(scroll, limit) { derivedStateOf { scroll.value < limit } }
    ColourBehindClock(active = under)
}

/** Tells the window which way round to draw its icons. Called once, at the root. */
@Composable
fun SystemBarInk(behind: BehindTheClock) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val dark = Quire.theme == QuireThemeName.NIGHT || Quire.theme == QuireThemeName.BLACK
    val onColour = behind.onColour
    val wholly = behind.wholly > 0
    LaunchedEffect(dark, onColour, wholly) {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark && !onColour
            isAppearanceLightNavigationBars = !dark && !wholly
        }
    }
}

/**
 * The page's own colour behind the clock, so that a list scrolled up under it does not
 * run its words through the time.
 */
@Composable
fun ClockStrip(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(Quire.colors.bg),
    )
}
