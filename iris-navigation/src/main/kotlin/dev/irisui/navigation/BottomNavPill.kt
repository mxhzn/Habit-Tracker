package dev.irisui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.Backdrop
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalBackdrop
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.glass
import dev.irisui.effects.touchGlow
import dev.irisui.effects.touchMotion
import kotlin.math.abs

/** One tab of [IrisBottomNavPill]. */
@Immutable
class NavItem(
    val label: String,
    val icon: ImageVector,
    /** Icon shown while selected (ColorOS fills the icon of the active tab). */
    val selectedIcon: ImageVector = icon,
)

/**
 * Stock ColorOS 17 floating glass bottom navigation pill.
 *
 * - Tapping a tab calls [onSelectedChange] directly.
 * - Dragging horizontally inside the pill moves only the active icon/label highlight under the
 *   finger (with subtle selection haptics) without switching screens until the finger lifts.
 */
@Composable
fun IrisBottomNavPill(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
) {
    val colors = IrisTheme.colors
    val haptics = LocalColorOSHaptics.current
    val shape = IrisTheme.shapes.pill
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnChange by rememberUpdatedState(onSelectedChange)

    var isDraggingInside by remember { mutableStateOf(false) }
    var dragHoverIndex by remember { mutableIntStateOf(selectedIndex) }

    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .touchMotion(shape = shape, yieldToConsumers = false, highlightAlpha = 0f)
            .glass(shape, GlassDefaults.bottomBar(), backdrop)
            .clip(shape)
            .touchGlow(color = colors.content.copy(alpha = 0.135f), radius = 140.dp)
            .pointerInput(items.size) {
                awaitEachGesture {
                    val inset = 8.dp.toPx()
                    val segW = ((size.width - 2f * inset) / items.size).coerceAtLeast(1f)
                    fun indexAt(x: Float): Int =
                        ((x - inset) / segW).toInt().coerceIn(0, items.lastIndex)

                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    val slop = viewConfiguration.touchSlop
                    var moved = false
                    var hover = indexAt(downX)
                    dragHoverIndex = hover

                    val completed = drag(down.id) { change ->
                        if (!moved && abs(change.position.x - downX) > slop) {
                            moved = true
                            isDraggingInside = true
                        }
                        if (moved) {
                            val nextHover = indexAt(change.position.x)
                            if (nextHover != hover) {
                                hover = nextHover
                                dragHoverIndex = nextHover
                                haptics.perform(IrisHaptic.Selection)
                            }
                            change.consume()
                        }
                    }

                    isDraggingInside = false
                    val finalIndex = if (moved) hover else indexAt(downX)
                    if (completed && finalIndex != currentSelected) {
                        currentOnChange(finalIndex)
                    }
                }
            },
    ) {
        val displayedIndex = if (isDraggingInside) dragHoverIndex else selectedIndex
        Row(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 8.dp)) {
            items.forEachIndexed { index, item ->
                val selected = index == displayedIndex
                val tint by animateColorAsState(
                    targetValue = if (selected) colors.content else colors.contentVariant,
                    label = "navTint",
                )
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IrisIcon(if (selected) item.selectedIcon else item.icon, item.label, tint = tint, size = 24.dp)
                    IrisText(item.label, style = IrisTheme.typography.tabLabel, color = tint, maxLines = 1)
                }
            }
        }
    }
}
