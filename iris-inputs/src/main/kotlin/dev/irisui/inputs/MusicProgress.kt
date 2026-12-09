package dev.irisui.inputs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalColorOSHaptics
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor

/**
 * Progress bar of a player. The bar swells while it is touched, a tap slides it to the spot, a drag follows the finger (with a tick
 * every 5 %), and while [playing] a conic light circles around its head. It uses nothing newer than Android 8: the light is a
 * rotating sweep gradient that a soft round mask cuts out, drawn on the canvas.
 *
 * [progress] is the played part (0..1), [onSeek] is called with the wanted position while the user touches the bar,
 * [onSeekFinished] when the finger is lifted. The texts under the bar are optional; give them in the form you want ("1:24", "-2:11").
 */
@Composable
fun IrisMusicProgress(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onSeekFinished: () -> Unit = {},
    playing: Boolean = true,
    enabled: Boolean = true,
    elapsed: String? = null,
    remaining: String? = null,
    color: Color = IrisTheme.colors.accent,
) {
    val haptics = LocalColorOSHaptics.current
    val scope = rememberCoroutineScope()
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentFinished by rememberUpdatedState(onSeekFinished)
    val shown = remember { Animatable(progress.coerceIn(0f, 1f)) }
    var pressed by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var lastTick by remember { mutableFloatStateOf(-1f) }
    val density = LocalDensity.current

    // Normal playback moves the bar by tiny steps: it just follows. A jump (a tap, another song) slides there.
    LaunchedEffect(progress, dragging) {
        if (dragging) return@LaunchedEffect
        val target = progress.coerceIn(0f, 1f)
        if (abs(target - shown.value) > 0.02f) shown.animateTo(target, spring(dampingRatio = 1f, stiffness = 440f, visibilityThreshold = 0.0005f))
        else shown.snapTo(target)
    }

    val swell by animateFloatAsState(
        if (pressed && enabled) 1f else 0f,
        if (pressed) spring(dampingRatio = 1f, stiffness = 632f) else spring(dampingRatio = 1f, stiffness = 195f),
        label = "musicSwell",
    )
    val light by animateFloatAsState(
        if (!enabled) 0f else if (pressed) 1f else if (playing) 0.8f else 0.25f,
        spring(dampingRatio = 1f, stiffness = 120f),
        label = "musicLight",
    )
    var spin by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing, enabled) {
        if (!enabled) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            // 3 s per turn when playing, a lazy 12 s when paused: the light never quite stops.
            val turnSeconds = if (playing) 3f else 12f
            spin = (spin + (now - last) / 1_000_000_000f * 360f / turnSeconds) % 360f
            last = now
        }
    }

    val track = IrisTheme.colors.content.copy(alpha = 0.14f)
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(shown.value, 0f..1f)
                    setProgress { value ->
                        if (!enabled) false else {
                            currentOnSeek(value.coerceIn(0f, 1f))
                            true
                        }
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val inset = 8.dp.toPx()
                        fun valueAt(x: Float) = ((x - inset) / (size.width - 2 * inset).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        pressed = true
                        lastTick = -1f
                        val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                            change.consume()
                        }
                        if (slop == null) {
                            // No horizontal drag: a tap, or a vertical scroll that took the gesture away (then the finger is still down).
                            val last = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (last != null && !last.pressed && !last.isConsumed) {
                                haptics.perform(IrisHaptic.Tap)
                                currentOnSeek(valueAt(down.position.x))
                                currentFinished()
                            }
                        } else {
                            dragging = true
                            currentOnSeek(valueAt(slop.position.x))
                            horizontalDrag(slop.id) { change ->
                                change.consume()
                                val v = valueAt(change.position.x)
                                val tick = floor(v * 20f)
                                if (tick != lastTick) {
                                    if (lastTick >= 0f) haptics.perform(IrisHaptic.SliderStep)
                                    lastTick = tick
                                }
                                scope.launch { shown.snapTo(v) }
                                currentOnSeek(v)
                            }
                            dragging = false
                            currentFinished()
                        }
                        pressed = false
                    }
                },
        ) {
            // The bar itself.
            Canvas(Modifier.fillMaxWidth().height(36.dp)) {
                val h = (5.dp.toPx() + 6.dp.toPx() * swell)
                val cy = size.height / 2f
                val p = shown.value.coerceIn(0f, 1f)
                drawRoundRect(track, Offset(0f, cy - h / 2f), Size(size.width, h), CornerRadius(h / 2f))
                val w = (size.width * p).coerceAtLeast(h)
                drawRoundRect(
                    Brush.horizontalGradient(listOf(color.copy(alpha = 0.55f), color), 0f, w.coerceAtLeast(1f)),
                    Offset(0f, cy - h / 2f),
                    Size(w, h),
                    CornerRadius(h / 2f),
                )
            }
            // The conic light around the head. It lives on its own layer so that a round mask can soften the edge of the gradient.
            Canvas(Modifier.fillMaxWidth().height(36.dp).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                val h = (5.dp.toPx() + 6.dp.toPx() * swell)
                val cy = size.height / 2f
                val p = shown.value.coerceIn(0f, 1f)
                val head = Offset((size.width * p).coerceIn(h / 2f, size.width - h / 2f), cy)
                val radius = h * 2.3f
                rotate(spin, head) {
                    drawCircle(
                        Brush.sweepGradient(
                            0f to Color.Transparent,
                            0.18f to color.copy(alpha = 0.95f),
                            0.34f to Color.Transparent,
                            0.62f to Color.Transparent,
                            0.80f to Color.White.copy(alpha = 0.85f),
                            1f to Color.Transparent,
                            center = head,
                        ),
                        radius,
                        head,
                        alpha = light,
                    )
                }
                // Soft mask: full in the middle, nothing at the rim.
                drawCircle(
                    Brush.radialGradient(
                        0f to Color.Black,
                        0.45f to Color.Black.copy(alpha = 0.7f),
                        1f to Color.Transparent,
                        center = head,
                        radius = radius,
                    ),
                    radius,
                    head,
                    blendMode = BlendMode.DstIn,
                )
                // The head itself, clearly above the light.
                drawCircle(Color.White, h / 2f + 0.5f.dp.toPx(), head)
            }
        }
        if (elapsed != null || remaining != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IrisText(elapsed ?: "", style = IrisTheme.typography.bodySmall, color = IrisTheme.colors.contentSecondary)
                IrisText(remaining ?: "", style = IrisTheme.typography.bodySmall, color = IrisTheme.colors.contentSecondary)
            }
        }
    }
}
