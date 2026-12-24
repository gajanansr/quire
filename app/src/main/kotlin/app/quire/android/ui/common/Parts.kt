package app.quire.android.ui.common

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.theme.Quire
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.theme.QuireThemeName
import app.quire.android.ui.theme.coloured

/*
 * The parts every screen is built from.
 *
 * The rules they carry, so that no screen has to remember them:
 *
 * - One coloured area on a screen, at most. Everything else is a card on the page.
 * - One solid button, in the accent. Anything else you can press is quiet.
 * - A list is one card with thin lines, never a stack of cards.
 * - A row has at most one thing on its right.
 */

/**
 * A press that answers the finger.
 *
 * The thing pressed gives a little and springs back. It is the cheapest way there is
 * to make an app feel made of something, and because it is a spring on `scale` it
 * costs no layout. Android's own "remove animations" setting switches it off with
 * every other animation in the app.
 */
fun Modifier.pressable(
    shape: Shape,
    enabled: Boolean = true,
    label: String? = null,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val touches = remember { MutableInteractionSource() }
    val pressed by touches.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "press",
    )
    this
        .scale(scale)
        .clip(shape)
        .clickable(
            interactionSource = touches,
            indication = androidx.compose.material3.ripple(),
            enabled = enabled,
            onClickLabel = label,
            role = role,
            onClick = onClick,
        )
}

// ---------------------------------------------------------------------- buttons

/** The one solid button on a screen. */
@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    val colors = Quire.colors
    ButtonBody(
        label = label,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        enabled = enabled,
        height = 56.dp,
        // Switched off it is a quiet shape rather than a faded one: a faded accent
        // still reads as the thing to press.
        background = if (enabled) colors.buttonBg else colors.bgAlt,
        ink = if (enabled) colors.buttonText else colors.muted,
    )
}

/** A second thing to do, which does not compete with the first. */
@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    val colors = Quire.colors
    ButtonBody(
        label = label, onClick = onClick, modifier = modifier, icon = icon,
        height = 52.dp, background = colors.bgAlt, ink = colors.ink,
    )
}

/** The main button when it sits on a coloured area: white, or the accent at night. */
@Composable
fun AreaButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    ink: Color = coloured(Quire.theme).second,
) {
    ButtonBody(
        label = label, onClick = onClick, modifier = modifier,
        height = height, background = Color.White, ink = ink,
    )
}

/** The way out that sits under a button: "No thanks", "Back to library". */
@Composable
fun TextAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Quire.colors.muted,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pressable(QuireShapes.button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = color, style = MaterialTheme.typography.titleMedium)
    }
}

/** A button that removes something. The only place red is a fill. */
@Composable
fun DangerButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Quire.colors
    val dark = Quire.theme == QuireThemeName.NIGHT || Quire.theme == QuireThemeName.BLACK
    ButtonBody(
        label = label, onClick = onClick, modifier = modifier, height = 52.dp,
        background = colors.errorText,
        ink = if (dark) colors.bg else Color.White,
    )
}

@Composable
private fun ButtonBody(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    height: Dp,
    background: Color,
    ink: Color,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            // At least, not exactly: at a large system font size a two-line label
            // makes the button taller instead of losing its second line.
            .heightIn(min = height)
            .pressable(QuireShapes.button, enabled = enabled, onClick = onClick)
            .background(background)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                QuireIcon(icon, contentDescription = null, tint = ink)
            }
            Text(
                label, color = ink, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** An icon that is a control on its own. Always 44dp or more, whatever it draws. */
@Composable
fun IconAction(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Quire.colors.ink,
    background: Color = Color.Transparent,
    size: Dp = 44.dp,
    iconSize: Dp = QuireIcons.Size.Large,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(size)
            .pressable(CircleShape, enabled = enabled, onClick = onClick)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        QuireIcon(
            icon, contentDescription = description, tint = tint, size = iconSize,
        )
    }
}

// ---------------------------------------------------------------- cards and rows

/**
 * A card.
 *
 * E-ink and Black get a hairline as well: on a greyscale panel and on true black the
 * step between page and card is too small to be the only thing holding the shape.
 */
@Composable
fun QuireCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Quire.colors
    val edged = Quire.theme == QuireThemeName.EINK || Quire.theme == QuireThemeName.BLACK
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.pressable(QuireShapes.card, onClick = onClick)
                else Modifier.clip(QuireShapes.card)
            )
            .background(colors.card)
            .then(
                if (edged) Modifier.border(1.dp, colors.border, QuireShapes.card)
                else Modifier
            ),
        content = content,
    )
}

/**
 * One line of a card: an icon, a name, one quiet line, and one thing on the right.
 *
 * [trailing] and the chevron are the same slot on purpose. A row that opens something
 * shows the chevron, a row that holds a control shows the control, and no row can end
 * up with both.
 */
@Composable
fun QuireRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    value: String? = null,
    tint: Color? = null,
    chevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = Quire.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 60.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            leading != null -> leading()
            icon != null -> QuireIcon(
                icon, contentDescription = null, tint = tint ?: colors.accent, size = 20.dp,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = tint ?: colors.ink, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = colors.muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (value != null) {
            Text(
                value, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        when {
            trailing != null -> trailing()
            onClick != null && chevron -> QuireIcon(
                QuireIcons.Forward, contentDescription = null, tint = colors.muted,
            )
        }
    }
}

/** The thin line between two rows, inset to where the words start and stop. */
@Composable
fun RowLine() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(1.dp)
            .background(Quire.colors.border),
    )
}

/** The name of a group, set above its card rather than inside it. */
@Composable
fun GroupTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = Quire.colors.ink,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.semantics { heading() },
    )
}

/** Back, and the name of the screen, for anything that is not a tab. */
@Composable
fun ScreenHead(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconAction(QuireIcons.Back, QuireStrings.BACK, onBack)
        Text(
            title,
            color = Quire.colors.ink,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** The title of a tab. */
@Composable
fun TabTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        color = Quire.colors.ink,
        style = MaterialTheme.typography.headlineLarge,
        modifier = modifier.semantics { heading() },
    )
}

// --------------------------------------------------------------------- controls

/**
 * A switch, drawn from the Quire palette.
 *
 * Material's own `Switch` is the obvious choice and is wrong here for the reason the
 * exit dialog was: it arrives wearing the platform's colours, and it would be the one
 * control in Settings that ignores the theme the reader picked.
 */
@Composable
fun QuireSwitch(checked: Boolean, label: String, onChange: (Boolean) -> Unit) {
    val colors = Quire.colors
    val shift by animateDpAsState(
        if (checked) 20.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "switch",
    )
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Switch) { onChange(!checked) }
            .semantics {
                contentDescription = label
                stateDescription = if (checked) QuireStrings.REMINDERS_ON else QuireStrings.REMINDERS_OFF
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(width = 52.dp, height = 32.dp)
                .clip(CircleShape)
                .background(if (checked) colors.accent else colors.border),
        )
        Box(
            Modifier
                .padding(start = 3.dp)
                .offset(x = shift)
                .size(26.dp)
                .clip(CircleShape)
                .background(if (checked) colors.buttonText else colors.card),
        )
    }
}

/** One of a few answers to a question, as a pill. */
@Composable
fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPage: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = Quire.colors
    Row(
        modifier = modifier
            .heightIn(min = 46.dp)
            .pressable(QuireShapes.button, role = Role.RadioButton, onClick = onClick)
            .background(
                when {
                    selected -> colors.accentSoft
                    onPage -> colors.card
                    else -> colors.bgAlt
                }
            )
            // The tint alone cannot carry this. On E-ink the chosen fill and the quiet
            // one are two near greys, so the chosen pill is also outlined.
            .then(
                if (selected) Modifier.border(1.5.dp, colors.accent, QuireShapes.button)
                else Modifier
            )
            .padding(horizontal = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Text(
            label, maxLines = 1,
            color = if (selected) colors.accent else colors.ink,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** How far through something is. The numbers beside it say the same thing in words. */
@Composable
fun ProgressLine(
    progress: Float,
    modifier: Modifier = Modifier,
    track: Color = Quire.colors.border,
    fill: Color = Quire.colors.accent,
    height: Dp = 5.dp,
) {
    val shown by animateFloatAsState(
        progress.coerceIn(0f, 1f), spring(stiffness = 200f), label = "progress",
    )
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(track)) {
        Box(
            Modifier
                .fillMaxWidth(shown.coerceIn(0f, 1f))
                .height(height)
                .clip(CircleShape)
                .background(fill),
        )
    }
}

// ----------------------------------------------------------------------- sheets

/**
 * A bottom sheet.
 *
 * Every sheet in the app goes through here, so they share one surface, one corner, one
 * grabber and one way of making room for the system bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuireSheet(
    onDismiss: () -> Unit,
    dim: Float = 0.42f,
    gap: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Quire.colors.card,
        scrimColor = Color.Black.copy(alpha = dim),
        shape = QuireShapes.sheet,
        dragHandle = null,
    ) {
        SheetBody(gap = gap, content = content)
    }
}

/** What is inside a [QuireSheet], apart from it so that it can be drawn on its own. */
@Composable
internal fun SheetBody(
    gap: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(Quire.colors.border),
        )
        content()
    }
}

/**
 * Lets a list inside a sheet reach past the sheet's own margin.
 *
 * A row carries its own inset, so that a card can hold it edge to edge. Inside a sheet
 * that would indent it twice, and its words would not line up with the title's.
 */
fun Modifier.sheetRows(inset: Dp = 18.dp): Modifier = layout { measurable, constraints ->
    val extra = inset.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.minWidth + extra * 2,
            maxWidth = constraints.maxWidth + extra * 2,
        ),
    )
    layout(placeable.width - extra * 2, placeable.height) { placeable.place(-extra, 0) }
}

/** A sheet's title, with room for one thing on the right. */
@Composable
fun SheetTitle(
    text: String,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            color = Quire.colors.ink,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke(this)
    }
}

// ------------------------------------------------------------- the coloured area

/** The brush for this theme's one coloured area. */
@Composable
fun areaBrush(): Brush {
    val (head, foot) = coloured(Quire.theme)
    return Brush.linearGradient(listOf(head, foot))
}

/** Something that floats over the page: the navigation pill, the reader's tools. */
@Composable
fun Modifier.floating(shape: Shape): Modifier {
    val colors = Quire.colors
    val edged = Quire.theme != QuireThemeName.PAPER && Quire.theme != QuireThemeName.SEPIA
    return this
        .shadow(
            elevation = 14.dp, shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.35f),
            spotColor = Color.Black.copy(alpha = 0.45f),
        )
        .clip(shape)
        .background(colors.card)
        .then(if (edged) Modifier.border(1.dp, colors.border, shape) else Modifier)
}

/** Fixed to the foot of a screen, over whatever scrolls behind it. */
@Composable
fun Foot(
    modifier: Modifier = Modifier,
    background: Color = Quire.colors.bg,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

/** A short word that appears, says one thing and leaves. */
@Composable
fun Toast(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = Quire.colors
    Row(
        modifier = modifier
            .shadow(10.dp, QuireShapes.button)
            .clip(QuireShapes.button)
            .background(colors.ink)
            .heightIn(min = 48.dp)
            .padding(start = 20.dp, end = if (action == null) 20.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) QuireIcon(icon, contentDescription = null, tint = colors.card)
        Text(
            text, color = colors.card, style = MaterialTheme.typography.labelMedium,
            modifier = if (action != null) Modifier.weight(1f, fill = false) else Modifier,
        )
        if (action != null) {
            Spacer(Modifier.width(2.dp))
            Box(
                Modifier
                    .heightIn(min = 44.dp)
                    .pressable(QuireShapes.button, onClick = onAction)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(action, color = colors.accentSoft, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * One question, in the middle of the screen, with its two answers one above the other.
 *
 * The answer that changes nothing is always there and always quiet. Painted from
 * Quire's own palette: a dialog in the platform's lavender is the one surface in an app
 * that ignores the theme the reader chose, and it shows.
 */
@Composable
fun QuireAsk(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    buttons: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) { AskBody(title, body, buttons) }
}

@Composable
internal fun AskBody(title: String, body: String, buttons: @Composable ColumnScope.() -> Unit) {
    val colors = Quire.colors
    Column(
        Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .clip(QuireShapes.card)
            .background(colors.card)
            .padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            title, color = colors.ink, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            body, color = colors.muted, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(6.dp))
        buttons()
    }
}
