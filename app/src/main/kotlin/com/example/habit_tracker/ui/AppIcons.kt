package com.example.habit_tracker.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun strokeIcon(
    name: String,
    filled: Boolean = false,
    strokeWidth: Float = 2f,
    block: PathBuilder.() -> Unit,
): ImageVector = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).path(
    fill = if (filled) SolidColor(Color.Black) else null,
    stroke = SolidColor(Color.Black),
    strokeLineWidth = strokeWidth,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
    pathBuilder = block,
).build()

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx + r, cy)
    arcTo(r, r, 0f, true, true, cx - r, cy)
    arcTo(r, r, 0f, true, true, cx + r, cy)
    close()
}

object AppIcons {
    val Insights: ImageVector by lazy {
        strokeIcon("Insights") {
            moveTo(4f, 19f); lineTo(20f, 19f)
            moveTo(7f, 16f); lineTo(7f, 11f)
            moveTo(12f, 16f); lineTo(12f, 6f)
            moveTo(17f, 16f); lineTo(17f, 9f)
        }
    }

    val InsightsFilled: ImageVector by lazy {
        strokeIcon("InsightsFilled", strokeWidth = 2.6f) {
            moveTo(4f, 19f); lineTo(20f, 19f)
            moveTo(7f, 16f); lineTo(7f, 11f)
            moveTo(12f, 16f); lineTo(12f, 6f)
            moveTo(17f, 16f); lineTo(17f, 9f)
        }
    }

    val CheckCircle: ImageVector by lazy {
        strokeIcon("CheckCircle") {
            circle(12f, 12f, 8.5f)
            moveTo(8.5f, 12.5f); lineTo(11f, 15f); lineTo(15.8f, 9.5f)
        }
    }

    val CheckCircleFilled: ImageVector by lazy {
        strokeIcon("CheckCircleFilled", filled = true) {
            circle(12f, 12f, 8.5f)
        }
    }

    val RadioUnchecked: ImageVector by lazy {
        strokeIcon("RadioUnchecked", strokeWidth = 1.8f) {
            circle(12f, 12f, 8.5f)
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon("Edit", strokeWidth = 1.8f) {
            moveTo(4f, 20f); lineTo(7.5f, 19.2f); lineTo(18.5f, 8.2f)
            lineTo(15.8f, 5.5f); lineTo(4.8f, 16.5f); close()
            moveTo(13.8f, 7.5f); lineTo(16.5f, 10.2f)
        }
    }

    val Flame: ImageVector by lazy {
        strokeIcon("Flame", strokeWidth = 1.9f) {
            moveTo(12f, 3.5f)
            curveTo(14.5f, 6.8f, 18f, 9.5f, 18f, 14f)
            arcTo(6f, 6f, 0f, true, true, 6f, 14f)
            curveTo(6f, 11f, 8f, 8.8f, 9.2f, 7.5f)
            curveTo(9.4f, 9.6f, 10.8f, 10.4f, 11.4f, 10.6f)
            curveTo(11f, 8.4f, 11.5f, 5.5f, 12f, 3.5f)
            close()
        }
    }

    val Trophy: ImageVector by lazy {
        strokeIcon("Trophy", strokeWidth = 1.8f) {
            moveTo(7f, 4.5f); lineTo(17f, 4.5f)
            lineTo(16f, 11.5f)
            arcTo(4f, 4f, 0f, false, true, 8f, 11.5f)
            close()
            moveTo(7f, 6f); lineTo(4.5f, 6f); lineTo(4.5f, 8.5f)
            arcTo(2.5f, 2.5f, 0f, false, false, 7.3f, 10.8f)
            moveTo(17f, 6f); lineTo(19.5f, 6f); lineTo(19.5f, 8.5f)
            arcTo(2.5f, 2.5f, 0f, false, true, 16.7f, 10.8f)
            moveTo(12f, 15.5f); lineTo(12f, 19.5f)
            moveTo(8.5f, 19.5f); lineTo(15.5f, 19.5f)
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("ChevronLeft", strokeWidth = 1.8f) {
            moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown", strokeWidth = 1.8f) {
            moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
        }
    }

    val Palette: ImageVector by lazy {
        strokeIcon("Palette", strokeWidth = 1.8f) {
            circle(12f, 12f, 9f)
            circle(9f, 10f, 1f)
            circle(14f, 9f, 1f)
            circle(15.5f, 13.5f, 1f)
            circle(10f, 15f, 1f)
        }
    }

    val Database: ImageVector by lazy {
        strokeIcon("Database", strokeWidth = 1.8f) {
            moveTo(5f, 7f)
            arcTo(7f, 2.5f, 0f, true, true, 19f, 7f)
            arcTo(7f, 2.5f, 0f, true, true, 5f, 7f)
            moveTo(5f, 7f); lineTo(5f, 17f)
            arcTo(7f, 2.5f, 0f, false, false, 19f, 17f)
            lineTo(19f, 7f)
            moveTo(5f, 12f)
            arcTo(7f, 2.5f, 0f, false, false, 19f, 12f)
        }
    }

    val Upload: ImageVector by lazy {
        strokeIcon("Upload", strokeWidth = 1.8f) {
            moveTo(12f, 15f); lineTo(12f, 5f)
            moveTo(8f, 9f); lineTo(12f, 5f); lineTo(16f, 9f)
            moveTo(5f, 19f); lineTo(19f, 19f)
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download", strokeWidth = 1.8f) {
            moveTo(12f, 5f); lineTo(12f, 15f)
            moveTo(8f, 11f); lineTo(12f, 15f); lineTo(16f, 11f)
            moveTo(5f, 19f); lineTo(19f, 19f)
        }
    }

    val Cloud: ImageVector by lazy {
        strokeIcon("Cloud", strokeWidth = 1.8f) {
            moveTo(6.5f, 18.5f)
            lineTo(17.5f, 18.5f)
            arcTo(3.5f, 3.5f, 0f, false, false, 18f, 11.6f)
            arcTo(5.5f, 5.5f, 0f, false, false, 7.5f, 10.2f)
            arcTo(4f, 4f, 0f, false, false, 6.5f, 18.5f)
            close()
        }
    }

    val Archive: ImageVector by lazy {
        strokeIcon("Archive", strokeWidth = 1.8f) {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 8.5f); lineTo(4f, 8.5f); close()
            moveTo(5.5f, 8.5f); lineTo(5.5f, 18.5f); lineTo(18.5f, 18.5f); lineTo(18.5f, 8.5f)
            moveTo(10f, 12.5f); lineTo(14f, 12.5f)
        }
    }

    val DragHandle: ImageVector by lazy {
        strokeIcon("DragHandle", strokeWidth = 2.6f) {
            moveTo(9f, 7f); lineTo(9f, 7f)
            moveTo(15f, 7f); lineTo(15f, 7f)
            moveTo(9f, 12f); lineTo(9f, 12f)
            moveTo(15f, 12f); lineTo(15f, 12f)
            moveTo(9f, 17f); lineTo(9f, 17f)
            moveTo(15f, 17f); lineTo(15f, 17f)
        }
    }

    val Info: ImageVector by lazy {
        strokeIcon("Info", strokeWidth = 1.8f) {
            circle(12f, 12f, 9f)
            moveTo(12f, 11f); lineTo(12f, 16f)
            moveTo(12f, 8f); lineTo(12f, 8f)
        }
    }
}
