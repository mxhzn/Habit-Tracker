package dev.irisui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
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
import dev.irisui.effects.touchGlow
import dev.irisui.effects.touchMotion
import dev.irisui.effects.glass
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt

/** One tab of [IrisBottomNavPill]. */
@Immutable
class NavItem(
    val label: String,
    val icon: ImageVector,
    /** Icon shown while selected (ColorOS fills the icon of the active tab). */
    val selectedIcon: ImageVector = icon,
)

private fun pillEdgeSpring(response: Float) = spring<Float>(
    dampingRatio = 0.85f,
    stiffness = (2.0 * PI / response).let { (it * it).toFloat() },
)

private val PillLeadingEdge = pillEdgeSpring(0.32f)
private val PillTrailingEdge = pillEdgeSpring(0.41f)

/**
 * The floating glass pill at the bottom of ColorOS apps.
 *
 * Supports three ColorOS Clock-style interactions:
 * - Tapping a tab stretches and glides the active glass pill bubble to the target tab.
 * - Dragging horizontally inside the pill glides and stretches the bubble continuously under the finger
 *   with haptic ticks on tab crossings while emitting [onDragProgress].
 * - Swiping the pager content above moves [pageOffset] 1:1 with the finger.
 */
@Composable
fun IrisBottomNavPill(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
    pageOffset: Float = selectedIndex.toFloat(),
    onDragProgress: ((Float?) -> Unit)? = null,
    onTabTap: ((Int) -> Unit)? = null,
) {
    val colors = IrisTheme.colors
    val motion = IrisTheme.motion
    val haptics = LocalColorOSHaptics.current
    val shape = IrisTheme.shapes.pill
    val scope = rememberCoroutineScope()

    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnChange by rememberUpdatedState(onSelectedChange)
    val currentOnDragProgress by rememberUpdatedState(onDragProgress)
    val currentOnTabTap by rememberUpdatedState(onTabTap)

    var isDraggingInside by remember { mutableStateOf(false) }
    var lastDragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    val bubbleLeft = remember { Animatable(selectedIndex.toFloat()) }
    val bubbleRight = remember { Animatable(selectedIndex + 1f) }
    val bubbleLift by animateFloatAsState(
        targetValue = if (isDraggingInside) 1.06f else 1f,
        animationSpec = motion.press,
        label = "pillBubbleLift",
    )

    // Follow pager 1:1 when user swipes screen content outside the pill.
    LaunchedEffect(pageOffset, isDraggingInside) {
        if (!isDraggingInside && abs(pageOffset - selectedIndex.toFloat()) > 0.002f) {
            bubbleLeft.snapTo(pageOffset.coerceIn(0f, items.lastIndex.toFloat()))
            bubbleRight.snapTo((pageOffset + 1f).coerceIn(1f, items.size.toFloat()))
        }
    }

    // Spring-stretch the active bubble on discrete tab selection changes (taps or external changes).
    LaunchedEffect(selectedIndex, isDraggingInside) {
        if (!isDraggingInside && abs(pageOffset - selectedIndex.toFloat()) <= 0.002f) {
            val towardsEnd = selectedIndex + 1f > bubbleRight.targetValue
            launch {
                bubbleLeft.animateTo(
                    selectedIndex.toFloat(),
                    if (towardsEnd) PillTrailingEdge else PillLeadingEdge,
                )
            }
            launch {
                bubbleRight.animateTo(
                    selectedIndex + 1f,
                    if (towardsEnd) PillLeadingEdge else PillTrailingEdge,
                )
            }
        }
    }

    val bubbleFill = colors.content.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
    val bubbleRim = colors.rimHighlight.copy(alpha = if (colors.isDark) 0.24f else 0.45f)

    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .touchMotion(shape = shape, yieldToConsumers = false, highlightAlpha = 0f)
            .glass(shape, GlassDefaults.bottomBar(), backdrop)
            .clip(shape)
            .touchGlow(color = colors.content.copy(alpha = 0.135f), radius = 140.dp)
            .drawBehind {
                val inset = 5.dp.toPx()
                val innerH = (size.height - 2f * inset).coerceAtLeast(1f)
                val segW = ((size.width - 2f * inset) / items.size).coerceAtLeast(1f)
                val x0 = inset + bubbleLeft.value * segW
                val x1 = inset + bubbleRight.value * segW
                val rawW = (x1 - x0).coerceAtLeast(segW * 0.7f)
                val liftH = innerH * bubbleLift
                val centerY = size.height / 2f
                val top = centerY - liftH / 2f
                val corner = CornerRadius(liftH / 2f)
                drawRoundRect(
                    color = bubbleFill,
                    topLeft = Offset(x0, top),
                    size = Size(rawW, liftH),
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = bubbleRim,
                    topLeft = Offset(x0, top),
                    size = Size(rawW, liftH),
                    cornerRadius = corner,
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }
            .pointerInput(items.size) {
                awaitEachGesture {
                    val inset = 8.dp.toPx()
                    val segW = ((size.width - 2f * inset) / items.size).coerceAtLeast(1f)
                    fun indexAt(x: Float): Int =
                        ((x - inset) / segW).toInt().coerceIn(0, items.lastIndex)

                    fun fractionAt(x: Float): Float =
                        ((x - inset - segW / 2f) / segW).coerceIn(0f, items.lastIndex.toFloat())

                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    var moved = false
                    var lastCrossed = currentSelected
                    var prevFrac = currentSelected.toFloat()
                    val slop = viewConfiguration.touchSlop

                    drag(down.id) { change ->
                        val dx = abs(change.position.x - downX)
                        if (!moved && dx > slop) {
                            moved = true
                            isDraggingInside = true
                            prevFrac = fractionAt(change.position.x)
                            lastDragFraction = prevFrac
                            lastCrossed = prevFrac.roundToInt().coerceIn(0, items.lastIndex)
                        }
                        if (moved) {
                            val frac = fractionAt(change.position.x)
                            val towardsEnd = frac >= prevFrac
                            prevFrac = frac
                            lastDragFraction = frac
                            scope.launch {
                                bubbleLeft.animateTo(
                                    frac,
                                    if (towardsEnd) PillTrailingEdge else PillLeadingEdge,
                                )
                            }
                            scope.launch {
                                bubbleRight.animateTo(
                                    frac + 1f,
                                    if (towardsEnd) PillLeadingEdge else PillTrailingEdge,
                                )
                            }
                            val crossed = frac.roundToInt().coerceIn(0, items.lastIndex)
                            if (crossed != lastCrossed) {
                                lastCrossed = crossed
                                haptics.perform(IrisHaptic.Selection)
                                if (crossed != currentSelected) {
                                    currentOnChange(crossed)
                                }
                            }
                            currentOnDragProgress?.invoke(frac)
                            change.consume()
                        }
                    }

                    if (moved) {
                        val finalIdx = lastDragFraction.roundToInt().coerceIn(0, items.lastIndex)
                        isDraggingInside = false
                        currentOnDragProgress?.invoke(null)
                        if (finalIdx != currentSelected) {
                            currentOnChange(finalIdx)
                        }
                    } else {
                        val tapped = indexAt(downX)
                        if (tapped != currentSelected) {
                            currentOnTabTap?.invoke(tapped)
                            currentOnChange(tapped)
                        }
                    }
                }
            },
    ) {
        val activeVisualPos = if (isDraggingInside) {
            lastDragFraction
        } else {
            pageOffset
        }
        Row(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 8.dp)) {
            items.forEachIndexed { index, item ->
                val selected = abs(activeVisualPos - index) < 0.5f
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
