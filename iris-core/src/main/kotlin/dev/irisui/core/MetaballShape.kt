package dev.irisui.core

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.pow

/**
 * Two bodies side by side that melt into each other: a long pill on the left (a search bar) and a circle on the right (the
 * button that leaves it), as high as the shape is high. [gap] is the free space between them: at 0 they are one pill; as it
 * grows the pill pinches in at the join and a neck stretches between the two bodies; at [reach] the neck tears and they are
 * two separate shapes. The neck is the rolling-ball fillet of the two ends (a circular arc that touches both bodies
 * smoothly), so it has no corner anywhere and the waist narrows evenly to nothing.
 *
 * The shape is laid out left to right; the circle always sits at the right edge of the area, the pill shrinks to make room.
 */
@Immutable
class MetaballShape(private val gap: Dp, private val reach: Dp = 24.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width.toDouble()
        val h = size.height.toDouble()
        val r = h / 2.0
        if (r <= 0.0 || w <= 0.0) return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        val reachPx = max(with(density) { reach.toPx() }.toDouble(), 1.0)
        // The left body needs room for its own round end.
        val gapPx = with(density) { gap.toPx() }.toDouble().coerceIn(0.0, max(0.0, w - 4.0 * r))
        val cRx = w - r
        val cLx = w - 3.0 * r - gapPx
        val d = cRx - cLx

        if (gapPx >= reachPx) {
            // Two separate bodies.
            val path = Path().apply {
                addRoundRect(RoundRect(0f, 0f, (cLx + r).toFloat(), h.toFloat(), CornerRadius(r.toFloat())))
                addOval(Rect((cRx - r).toFloat(), 0f, (cRx + r).toFloat(), h.toFloat()))
            }
            return Outline.Generic(path)
        }

        // Half the thickness of the neck at its thinnest: the radius of the bodies when they touch, nothing when it tears.
        val waist = r * (1.0 - gapPx / reachPx).pow(1.1)
        if (r - waist < 1e-3) {
            return Outline.Rounded(RoundRect(0f, 0f, w.toFloat(), h.toFloat(), CornerRadius(r.toFloat())))
        }
        // Radius of the fillet circle that touches both end circles from outside and has the waist as its lowest point.
        val rho = (waist * waist + d * d / 4.0 - r * r) / (2.0 * (r - waist))
        val fx = (cLx + cRx) / 2.0
        val fy = r - (waist + rho)

        fun touchAngle(cx: Double): Double = atan2(fy - r, fx - cx) // direction from the end circle to the fillet
        val aL = touchAngle(cLx)
        val aR = touchAngle(cRx)
        fun point(cx: Double, angle: Double) = doubleArrayOf(cx + r * kotlin.math.cos(angle), r + r * kotlin.math.sin(angle))
        val tl = point(cLx, aL)
        val tr = point(cRx, aR)
        val thL = atan2(tl[1] - fy, tl[0] - fx)
        val thR = atan2(tr[1] - fy, tr[0] - fx)
        fun deg(rad: Double) = (rad * 180.0 / PI).toFloat()
        fun rect(cx: Double, cy: Double, radius: Double) =
            Rect((cx - radius).toFloat(), (cy - radius).toFloat(), (cx + radius).toFloat(), (cy + radius).toFloat())

        val path = Path().apply {
            moveTo(r.toFloat(), h.toFloat())
            arcTo(rect(r, r, r), 90f, 180f, false) // the left end, bottom to top
            lineTo(cLx.toFloat(), 0f)
            arcTo(rect(cLx, r, r), -90f, deg(aL + PI / 2.0), false) // over the top of the left body to the neck
            arcTo(rect(fx, fy, rho), deg(thL), deg(thR - thL), false) // the neck above the waist
            arcTo(rect(cRx, r, r), deg(aR), deg(-2.0 * aR), false) // around the right body, top to bottom
            arcTo(rect(fx, 2.0 * r - fy, rho), deg(-thR), deg(thR - thL), false) // the neck under the waist
            arcTo(rect(cLx, r, r), deg(-aL), deg(PI / 2.0 + aL), false) // under the left body to its bottom
            close()
        }
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean = other is MetaballShape && gap == other.gap && reach == other.reach

    override fun hashCode(): Int = 31 * gap.hashCode() + reach.hashCode()
}
