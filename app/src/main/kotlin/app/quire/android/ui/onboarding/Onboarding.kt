package app.quire.android.ui.onboarding

import app.quire.android.ui.common.ColourBehindClock
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.quire.android.data.AppSettingsEntity
import app.quire.android.ui.common.Foot
import app.quire.android.ui.common.Gathering
import app.quire.android.ui.common.PrimaryButton
import app.quire.android.ui.common.areaBrush
import app.quire.android.ui.common.pressable
import app.quire.android.ui.library.BookCover
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes


/** One page of the opening guide: a headline and a couple of short lines. */
data class GuidePage(val headline: String, val lines: List<String>)

/**
 * The guide shown once, on the first launch after an install.
 *
 * Three pages, and then the goal picker that was already here. Three rather than
 * five because this app's voice is restraint and a tour is not a product: a reader
 * who wanted a carousel would not have installed an offline reading app. Every page
 * is skippable from the first, and the whole thing is shown once and never again.
 *
 * The content lives here as data rather than inside the composable so that the rules
 * about it can be asserted — that it stays short, that no page promises something
 * Quire does not do, that nothing in it is a number nobody can check. There is no
 * Compose UI test dependency in this project and this file does not add one.
 */
object OnboardingGuide {

    /** More than this stops being an introduction and starts being an advert. */
    const val MAX_PAGES = 3

    val pages: List<GuidePage> = listOf(
        GuidePage(
            "A quiet place to read.",
            listOf(
                // "nothing to subscribe to" was the first draft and the test caught
                // it, which turned out to be the right answer for a second reason:
                // denying a feature in its own marketing vocabulary still puts the
                // feature in the reader's head. Plain words say more and promise
                // less.
                "Quire opens your own books and then gets out of the way. No feed, no " +
                    "account, nothing to join.",
            ),
        ),
        GuidePage(
            "Your books stay yours.",
            listOf(
                "Add an EPUB, PDF or TXT from your phone's own files. Quire keeps its own " +
                    "copy.",
                // Said plainly and early, because it is the reason to trust the rest
                // of the app and it is checkable: Quire's manifest declares no
                // INTERNET permission, which NoNetworkPermissionTest holds it to.
                "Nothing leaves this device. Quire cannot reach the internet at all.",
            ),
        ),
        GuidePage(
            "Tap, and settle in.",
            listOf(
                "Tap the right side to go on and the left to go back, or swipe.",
                "Tap the middle for type size, typefaces, themes and chapters.",
            ),
        ),
    )

    /** True when [index] is the last page, so the button says Continue rather than Next. */
    fun isLast(index: Int): Boolean = index >= pages.lastIndex

    /**
     * The page after [index], or null when the guide is finished.
     *
     * Null rather than a clamped index: "there is no next page" and "stay where you
     * are" are different answers, and returning the last index for both would leave
     * a reader on a final page whose button did nothing.
     */
    fun next(index: Int): Int? = if (isLast(index)) null else index + 1

    /**
     * Whether the guide is the screen in front of the reader.
     *
     * The null check is the whole point and is not defensive coding. `AppSettingsEntity()`
     * defaults to an un-onboarded reader, so treating "the row has not arrived yet"
     * as "this is a new install" rendered the welcome screen for a frame on every
     * cold start — someone who had used Quire for months was greeted with it each
     * time they opened the app. The honest state before the database answers is
     * "not known", and the screen for that is a blank page, not a guess.
     *
     * [finishedThisSession] covers the gap between finishing the guide and the write
     * landing: without it, the last tap would leave the guide on screen until the
     * flow re-emitted.
     */
    fun guideVisible(settings: AppSettingsEntity?, finishedThisSession: Boolean): Boolean =
        settings != null && !settings.guideSeen && !finishedThisSession

    /**
     * Whether the goal picker follows.
     *
     * Gated on `onboarded`, which only the goal picker sets — so a reader who read
     * the guide and closed Quire before choosing a goal comes back to the goal
     * picker rather than to the guide again. That split is why `guideSeen` exists as
     * its own column.
     */
    fun goalVisible(settings: AppSettingsEntity?, finishedThisSession: Boolean): Boolean =
        settings != null &&
            !settings.onboarded &&
            !guideVisible(settings, finishedThisSession)
}

/**
 * The guide itself.
 *
 * One page at a time, Skip always in reach. This is the one place in Quire a reader
 * looks at once and never again, so it is where the drawing goes: each page shows the
 * thing its sentence is about.
 */
@Composable
fun OnboardingGuideScreen(
    index: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Quire.colors
    val at = index.coerceIn(0, OnboardingGuide.pages.lastIndex)

    ColourBehindClock()
    Column(modifier.fillMaxSize().background(colors.bg)) {
        Box(
            Modifier.fillMaxWidth().weight(1.1f).clip(QuireShapes.head).background(areaBrush()),
        ) {
            AnimatedContent(
                targetState = at,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 5 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 5 })
                },
                label = "guide",
            ) { page ->
                Box(Modifier.fillMaxSize()) {
                    when (page) {
                        0 -> Gathering(7, Modifier.align(Alignment.Center).padding(top = 30.dp).width(292.dp))
                        1 -> ThreeBooks(Modifier.align(Alignment.BottomCenter))
                        else -> WhereToTap(Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
            // On every page, including the last. Skipping is something a reader should
            // be able to do the moment they decide to.
            Box(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(6.dp)
                    .height(48.dp).pressable(CircleShape, onClick = onSkip)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Skip", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        }

        val page = OnboardingGuide.pages[at]
        Column(
            Modifier.fillMaxWidth().weight(0.85f).verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp).padding(top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                page.headline, color = colors.ink,
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.semantics { heading() },
            )
            page.lines.forEach {
                Text(it, color = colors.muted, style = MaterialTheme.typography.bodyLarge)
            }
        }

        Foot {
            Row(
                Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OnboardingGuide.pages.indices.forEach { dot ->
                    Box(
                        Modifier
                            .animateContentSize()
                            .size(width = if (dot == at) 22.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (dot == at) colors.accent else colors.muted.copy(alpha = 0.35f),
                            ),
                    )
                }
            }
            PrimaryButton(if (OnboardingGuide.isLast(at)) "Set a reading goal" else "Next", onNext)
        }
    }
}

/**
 * Three drawn covers rising out of the foot of the picture.
 *
 * Books anyone may print, not the reader's. They are a drawing, and nothing here puts
 * them in the library.
 */
@Composable
private fun ThreeBooks(modifier: Modifier) {
    Row(
        modifier.offset(y = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        BookCover(
            "g20", "Middlemarch", null, author = "George Eliot",
            modifier = Modifier.offset(y = 18.dp).rotate(-7f).size(width = 104.dp, height = 153.dp),
        )
        BookCover(
            "g29", "Walden", null, author = "Henry David Thoreau",
            modifier = Modifier.offset(y = (-26).dp).shadow(16.dp, QuireShapes.cover)
                .size(width = 122.dp, height = 180.dp),
        )
        BookCover(
            "g36", "The Moonstone", null, author = "Wilkie Collins",
            modifier = Modifier.offset(y = 18.dp).rotate(7f).size(width = 104.dp, height = 153.dp),
        )
    }
}

/** A page with its three tap zones marked, in the proportions the reader really uses. */
@Composable
private fun WhereToTap(modifier: Modifier) {
    val colors = Quire.colors
    Row(
        modifier
            .fillMaxHeight(0.74f)
            .width(240.dp)
            .shadow(18.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .background(colors.readerBg),
    ) {
        Zone("Back", QuireIcons.Back, 1f, shaded = true)
        Zone("Tools", QuireIcons.Typography, 2f, shaded = false)
        Zone("Next", QuireIcons.Forward, 1f, shaded = true)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Zone(
    label: String,
    @DrawableRes icon: Int,
    share: Float,
    shaded: Boolean,
) {
    val colors = Quire.colors
    Column(
        Modifier.weight(share).fillMaxHeight()
            .background(if (shaded) colors.accent.copy(alpha = 0.12f) else Color.Transparent),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        QuireIcon(icon, contentDescription = null, tint = colors.accent, size = QuireIcons.Size.Large)
        Text(label, color = colors.ink, style = MaterialTheme.typography.labelSmall)
    }
}
