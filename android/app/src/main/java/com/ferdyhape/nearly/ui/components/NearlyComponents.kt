package com.ferdyhape.nearly.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly

/** Which colour pair a [StatusChip] uses. Status is always also written as text, never colour alone. */
enum class ChipKind {
    Neutral,
    Ok,
    Warn,
    Error,
    Primary,
}

/** A small status label: a dot and one short word or phrase. */
@Composable
fun StatusChip(
    text: String,
    kind: ChipKind,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val status = MaterialTheme.nearly
    val container =
        when (kind) {
            ChipKind.Neutral -> scheme.surfaceVariant
            ChipKind.Ok -> status.okContainer
            ChipKind.Warn -> status.warnContainer
            ChipKind.Error -> scheme.errorContainer
            ChipKind.Primary -> scheme.primaryContainer
        }
    val content =
        when (kind) {
            ChipKind.Neutral -> scheme.onSurface
            ChipKind.Ok -> status.ok
            ChipKind.Warn -> status.warn
            ChipKind.Error -> scheme.error
            ChipKind.Primary -> scheme.onPrimaryContainer
        }
    Surface(color = container, contentColor = content, shape = CircleShape, modifier = modifier) {
        Row(
            modifier = Modifier.heightIn(min = Dimens.BadgeHeight).padding(horizontal = Dimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            Box(Modifier.size(Dimens.GapTight).background(content, CircleShape))
            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A person as a coloured disc with their initial: my partner uses the primary colour, I use the "self" colour. */
@Composable
fun PersonDot(
    initial: String,
    size: Dp,
    partner: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val status = MaterialTheme.nearly
    Box(
        modifier = modifier.size(size).background(if (partner) scheme.primary else status.self, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initial,
            style = MaterialTheme.typography.titleMedium,
            color = if (partner) scheme.onPrimary else status.onSelf,
        )
    }
}

/** The top of a content page: a small icon in a circle, the title, and an optional line under it (centred). */
@Composable
fun PageHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        Box(
            modifier = Modifier.size(Dimens.Hero64).background(scheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(Dimens.Icon32))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.GapTight).semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** One choice out of a few, as a pill with a sliding-colour selection (range, who). */
@Composable
fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(scheme.surfaceVariant)
                .padding(Dimens.Space4)
                .selectableGroup(),
    ) {
        options.forEach { (key, label) ->
            val on = key == selected
            val fill by animateColorAsState(
                targetValue = if (on) scheme.surface else Color.Transparent,
                animationSpec = tween(Motion.BASE),
                label = "segment",
            )
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.MinTouch)
                        .clip(CircleShape)
                        .background(fill)
                        .selectable(selected = on, onClick = { onSelect(key) }, role = Role.RadioButton),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) scheme.onSurface else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A short note on a soft background; [warn] uses the amber pair. */
@Composable
fun InfoNote(
    text: String,
    warn: Boolean,
    modifier: Modifier = Modifier,
) {
    val status = MaterialTheme.nearly
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusSmall),
        color = if (warn) status.warnContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (warn) status.warn else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = Dimens.GapField, vertical = Dimens.Space12),
        )
    }
}

/** An empty or failed state: icon, one line saying what happened, optional help text, optional action. */
@Composable
fun StatePanel(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    isError: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = Dimens.GapSection),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        Box(
            modifier =
                Modifier
                    .size(Dimens.Hero64)
                    .background(if (isError) scheme.errorContainer else scheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isError) scheme.error else scheme.primary,
                modifier = Modifier.size(Dimens.Icon32),
            )
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (body != null) {
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        action?.let { Box(Modifier.padding(top = Dimens.GapTight)) { it() } }
    }
}

/** Two people and the line between them: dashed while not linked, solid in the primary colour once linked. */
@Composable
fun LinkThread(
    linked: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val status = MaterialTheme.nearly
    val line by animateColorAsState(
        targetValue = if (linked) scheme.primary else status.controlBorder,
        animationSpec = tween(Motion.SLOW),
        label = "thread",
    )
    Row(
        modifier = modifier.width(Dimens.ThreadWidth).semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        Box(Modifier.size(Dimens.Avatar24).background(status.self, CircleShape))
        Canvas(Modifier.weight(1f).height(Dimens.Stroke)) {
            val dash = Dimens.GapTight.toPx()
            drawLine(
                color = line,
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = Dimens.Stroke.toPx(),
                pathEffect = if (linked) null else PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
            )
        }
        val partner = Modifier.size(Dimens.Avatar24)
        if (linked) {
            Box(partner.background(scheme.primary, CircleShape))
        } else {
            Box(partner.border(Dimens.Stroke, status.controlBorder, CircleShape))
        }
    }
}

/** One setting as a card: an icon tile, a title and one line under it, and something on the right. */
@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = scheme.surface,
        shadowElevation = Dimens.ElevationCard,
        border = BorderStroke(Dimens.Hairline, scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.heightIn(min = Dimens.RowHeightLarge).padding(Dimens.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapField),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(Dimens.Avatar40)
                        .background(scheme.primaryContainer, RoundedCornerShape(Dimens.RadiusSmall)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = scheme.onPrimaryContainer)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            trailing?.invoke()
        }
    }
}

/** The three main areas, reached from the bottom bar (spec Decision #54). */
enum class NearlyTab(
    @param:StringRes val label: Int,
    val icon: ImageVector,
) {
    Map(R.string.nav_map, Icons.Default.Map),
    Places(R.string.places_action, Icons.Default.Place),
    History(R.string.history_action, Icons.Default.History),
}

@Composable
fun NearlyNavigationBar(
    selected: NearlyTab,
    onSelect: (NearlyTab) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(thickness = Dimens.Hairline, color = scheme.outlineVariant)
        NavigationBar(containerColor = scheme.surface, tonalElevation = Dimens.ElevationNone) {
            NearlyTab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                    icon = { Icon(tab.icon, contentDescription = null) },
                    label = { Text(stringResource(tab.label)) },
                    colors =
                        NavigationBarItemDefaults.colors(
                            indicatorColor = scheme.primaryContainer,
                            selectedIconColor = scheme.onPrimaryContainer,
                            selectedTextColor = scheme.onPrimaryContainer,
                            unselectedIconColor = scheme.onSurfaceVariant,
                            unselectedTextColor = scheme.onSurfaceVariant,
                        ),
                )
            }
        }
    }
}
