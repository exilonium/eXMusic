package app.exmusic.exilonium.ui.components.themed

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.surface
import app.exmusic.exilonium.utils.center
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.performDragStartHaptic
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import kotlinx.collections.immutable.ImmutableList

@Composable
inline fun Menu(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
    content: @Composable ColumnScope.() -> Unit
) = Column(
    modifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .verticalScroll(rememberScrollState())
        .background(LocalAppearance.current.colorPalette.background1)
        .padding(top = 2.dp)
        .padding(vertical = 8.dp)
        .navigationBarsPadding(),
    content = content
)

@Composable
fun MenuEntry(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val (colorPalette, typography) = LocalAppearance.current
    val haptic = rememberHapticFeedback()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        modifier = modifier
            .combinedClickable(
                enabled = enabled,
                onClick = {
                    haptic.performTickHaptic()
                    onClick()
                },
                onLongClick = onLongClick?.let { longClick ->
                    {
                        haptic.performDragStartHaptic()
                        longClick()
                    }
                }
            )
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 24.dp)
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colorPalette.text),
            modifier = Modifier.size(15.dp)
        )

        Column(
            modifier = Modifier
                .padding(vertical = 16.dp)
                .weight(1f)
        ) {
            BasicText(
                text = text,
                style = typography.xs.medium
            )

            secondaryText?.let { secondaryText ->
                BasicText(
                    text = secondaryText,
                    style = typography.xxs.medium.secondary
                )
            }
        }

        trailingContent?.invoke()
    }
}

data class MenuGroupedItem(
    @param:DrawableRes val icon: Int,
    val text: String,
    val secondaryText: String? = null,
    val enabled: Boolean = true,
    val onLongClick: (() -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val onClick: () -> Unit
)

@Composable
fun MenuActionCard(
    @DrawableRes icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val haptic = rememberHapticFeedback()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(thumbnailShape)
            .background(colorPalette.surface, thumbnailShape)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled) {
                haptic.performTickHaptic()
                onClick()
            }
            .padding(14.dp)
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colorPalette.text),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BasicText(
                text = title,
                style = typography.xs.semiBold.center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                BasicText(
                    text = subtitle,
                    style = typography.xxs.medium.secondary.center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MenuGroupedList(
    items: ImmutableList<MenuGroupedItem>,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val (colorPalette, typography) = LocalAppearance.current
    val haptic = rememberHapticFeedback()
    val outerCorner = 16.dp
    val innerCorner = 4.dp

    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        items.forEachIndexed { index, item ->
            val isFirst = index == 0
            val isLast = index == items.lastIndex
            val shape = RoundedCornerShape(
                topStart = if (isFirst) outerCorner else innerCorner,
                topEnd = if (isFirst) outerCorner else innerCorner,
                bottomStart = if (isLast) outerCorner else innerCorner,
                bottomEnd = if (isLast) outerCorner else innerCorner
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colorPalette.surface, shape)
                    .alpha(if (item.enabled) 1f else 0.4f)
                    .combinedClickable(
                        enabled = item.enabled,
                        onClick = {
                            haptic.performTickHaptic()
                            item.onClick()
                        },
                        onLongClick = item.onLongClick?.let { longClick ->
                            {
                                haptic.performDragStartHaptic()
                                longClick()
                            }
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                Image(
                    painter = painterResource(item.icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.text),
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = item.text,
                        style = typography.xs.medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.secondaryText?.let { secondary ->
                        BasicText(
                            text = secondary,
                            style = typography.xxs.medium.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                item.trailingContent?.invoke()
            }
        }
    }
}
