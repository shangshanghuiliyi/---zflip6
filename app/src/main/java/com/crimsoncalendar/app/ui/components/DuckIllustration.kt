package com.crimsoncalendar.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.crimsoncalendar.app.ui.theme.CrimsonPalette

/**
 * Minimalist warm-yellow picture-book duck illustration (subtle Easter egg)
 * displayed in the "当日无日程" empty state and minor decorative spots.
 */
@Composable
fun DuckIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Soft warm candlelight halo behind the little duck
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CrimsonPalette.DuckYellow.copy(alpha = 0.20f),
                    CrimsonPalette.ChampagneGold.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(w * 0.50f, h * 0.52f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.50f, h * 0.52f)
        )

        // Subtle golden water ripples underneath
        drawArc(
            color = CrimsonPalette.ChampagneGold.copy(alpha = 0.35f),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.72f),
            size = Size(w * 0.72f, h * 0.14f),
            style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
        )
        drawArc(
            color = CrimsonPalette.ChampagneGold.copy(alpha = 0.22f),
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.80f),
            size = Size(w * 0.52f, h * 0.10f),
            style = Stroke(width = w * 0.018f, cap = StrokeCap.Round)
        )

        // Duck body silhouette (soft storybook curve with upturned tail)
        val bodyPath = Path().apply {
            moveTo(w * 0.24f, h * 0.58f)
            cubicTo(w * 0.20f, h * 0.49f, w * 0.26f, h * 0.44f, w * 0.31f, h * 0.50f)
            cubicTo(w * 0.38f, h * 0.48f, w * 0.56f, h * 0.47f, w * 0.68f, h * 0.53f)
            cubicTo(w * 0.78f, h * 0.58f, w * 0.76f, h * 0.74f, w * 0.54f, h * 0.76f)
            cubicTo(w * 0.33f, h * 0.77f, w * 0.26f, h * 0.69f, w * 0.24f, h * 0.58f)
            close()
        }
        drawPath(
            path = bodyPath,
            color = CrimsonPalette.DuckYellow.copy(alpha = 0.92f)
        )

        // Duck head
        drawCircle(
            color = CrimsonPalette.DuckYellow.copy(alpha = 0.96f),
            radius = w * 0.145f,
            center = Offset(w * 0.61f, h * 0.41f)
        )

        // Tiny warm-amber beak
        val beakPath = Path().apply {
            moveTo(w * 0.73f, h * 0.39f)
            cubicTo(w * 0.81f, h * 0.405f, w * 0.85f, h * 0.43f, w * 0.83f, h * 0.455f)
            cubicTo(w * 0.80f, h * 0.472f, w * 0.75f, h * 0.47f, w * 0.72f, h * 0.455f)
            close()
        }
        drawPath(path = beakPath, color = CrimsonPalette.DuckBeak)

        // Cute gentle eye dot
        drawCircle(
            color = CrimsonPalette.VelvetDeep,
            radius = w * 0.024f,
            center = Offset(w * 0.65f, h * 0.385f)
        )

        // Minimalist wing line-art curve
        val wingPath = Path().apply {
            moveTo(w * 0.40f, h * 0.58f)
            cubicTo(w * 0.46f, h * 0.64f, w * 0.54f, h * 0.64f, w * 0.60f, h * 0.59f)
        }
        drawPath(
            path = wingPath,
            color = CrimsonPalette.VelvetWine.copy(alpha = 0.45f),
            style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
        )

        // Tiny golden sparkle near the duck
        val sx = w * 0.28f
        val sy = h * 0.28f
        val sr = w * 0.045f
        val sparkle = Path().apply {
            moveTo(sx, sy - sr)
            lineTo(sx + sr * 0.28f, sy - sr * 0.28f)
            lineTo(sx + sr, sy)
            lineTo(sx + sr * 0.28f, sy + sr * 0.28f)
            lineTo(sx, sy + sr)
            lineTo(sx - sr * 0.28f, sy + sr * 0.28f)
            lineTo(sx - sr, sy)
            lineTo(sx - sr * 0.28f, sy - sr * 0.28f)
            close()
        }
        drawPath(path = sparkle, color = CrimsonPalette.ChampagneGold.copy(alpha = 0.80f))
    }
}
