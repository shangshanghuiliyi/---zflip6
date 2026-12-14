package com.crimsoncalendar.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.crimsoncalendar.app.ui.theme.CrimsonPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Renders either:
 * 1. The default hand-drawn Crimson-Gilded Candlelight Bokeh atmospheric canvas, or
 * 2. The user's custom gallery photo with Android 12+ RenderEffect Gaussian blur,
 *    adjustable dark-crimson scrim overlay (30%-85%), and soft radial edge vignette.
 */
@Composable
fun AtmosphericBackground(
    customBackgroundPath: String?,
    backgroundVersion: Long,
    scrimOpacity: Float,
    blurRadiusDp: Float,
    modifier: Modifier = Modifier
) {
    val customBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = customBackgroundPath,
        key2 = backgroundVersion
    ) {
        value = if (!customBackgroundPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(customBackgroundPath)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else {
                        null
                    }
                }.getOrNull()
            }
        } else {
            null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (customBitmap != null) {
            val blurModifier = if (blurRadiusDp > 0.5f) {
                Modifier.blur(
                    radius = blurRadiusDp.dp,
                    edgeTreatment = BlurredEdgeTreatment.Rectangle
                )
            } else {
                Modifier
            }
            Image(
                bitmap = customBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
            // Readability protection layer: dark crimson gradient scrim + radial edge vignette
            CustomPhotoReadabilityOverlay(scrimOpacity = scrimOpacity.coerceIn(0.30f, 0.85f))
        } else {
            DefaultCrimsonBokehCanvas()
        }
    }
}

@Composable
private fun CustomPhotoReadabilityOverlay(scrimOpacity: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Dark-crimson vertical scrim scaled by user opacity
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to CrimsonPalette.VelvetDeep.copy(alpha = (scrimOpacity * 0.88f).coerceIn(0.25f, 0.92f)),
                    0.35f to CrimsonPalette.VelvetWine.copy(alpha = (scrimOpacity * 0.78f).coerceIn(0.22f, 0.88f)),
                    0.75f to CrimsonPalette.VelvetDeep.copy(alpha = (scrimOpacity * 0.95f).coerceIn(0.30f, 0.94f)),
                    1.0f to CrimsonPalette.VelvetDeep.copy(alpha = (scrimOpacity + 0.08f).coerceIn(0.38f, 0.96f))
                )
            )
        )
        // Soft radial vignette along screen edges for storybook framing
        val maxRadius = size.maxDimension * 0.78f
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    CrimsonPalette.VelvetDeep.copy(alpha = 0.42f)
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = maxRadius
            )
        )
    }
}

@Composable
private fun DefaultCrimsonBokehCanvas() {
    val infiniteTransition = rememberInfiniteTransition(label = "candlelight_bokeh")
    val breathPrimary by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_primary"
    )
    val breathSecondary by infiniteTransition.animateFloat(
        initialValue = 1.06f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_secondary"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Base velvet black-crimson to dark wine-red vertical gradient (#120608 -> #1F0A0F)
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to CrimsonPalette.VelvetDeep,
                    0.38f to CrimsonPalette.VelvetWine,
                    0.76f to Color(0xFF19070C),
                    1.0f to CrimsonPalette.VelvetDeep
                )
            )
        )

        // Subtle crimson lantern aura behind top-right hero area
        drawBokehOrb(
            center = Offset(w * 0.82f, h * 0.12f),
            radius = w * 0.56f * breathPrimary,
            coreColor = Color(0x36C4252C),
            midColor = Color(0x18E39D49)
        )

        // Warm amber candlelight halo top-left
        drawBokehOrb(
            center = Offset(w * 0.16f, h * 0.18f),
            radius = w * 0.42f * breathSecondary,
            coreColor = Color(0x2AE6C27A),
            midColor = Color(0x12D9822B)
        )

        // Mid-canvas warm diffused bokeh accents (low saturation so calendar text remains crisp)
        drawBokehOrb(
            center = Offset(w * 0.88f, h * 0.52f),
            radius = w * 0.34f * breathSecondary,
            coreColor = Color(0x1EE6C27A),
            midColor = Color(0x0EC4252C)
        )

        drawBokehOrb(
            center = Offset(w * 0.12f, h * 0.78f),
            radius = w * 0.48f * breathPrimary,
            coreColor = Color(0x22D47E35),
            midColor = Color(0x10B88A44)
        )

        // Soft small out-of-focus bokeh discs (lantern bokeh circles)
        val bokehDiscs = listOf(
            Triple(Offset(w * 0.24f, h * 0.08f), w * 0.065f, Color(0x1BE6C27A)),
            Triple(Offset(w * 0.72f, h * 0.21f), w * 0.048f, Color(0x22F2B263)),
            Triple(Offset(w * 0.62f, h * 0.07f), w * 0.032f, Color(0x1CF4C95D)),
            Triple(Offset(w * 0.86f, h * 0.30f), w * 0.055f, Color(0x16E6C27A)),
            Triple(Offset(w * 0.10f, h * 0.42f), w * 0.040f, Color(0x14E39D49)),
            Triple(Offset(w * 0.78f, h * 0.84f), w * 0.072f, Color(0x18E6C27A)),
            Triple(Offset(w * 0.32f, h * 0.90f), w * 0.045f, Color(0x16C4252C))
        )
        for ((pos, r, tint) in bokehDiscs) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tint, tint.copy(alpha = tint.alpha * 0.35f), Color.Transparent),
                    center = pos,
                    radius = r * breathPrimary
                ),
                radius = r * breathPrimary,
                center = pos
            )
        }

        // Delicate floating golden stardust motes
        val motes = listOf(
            Offset(w * 0.18f, h * 0.13f),
            Offset(w * 0.45f, h * 0.06f),
            Offset(w * 0.79f, h * 0.15f),
            Offset(w * 0.91f, h * 0.24f),
            Offset(w * 0.08f, h * 0.29f),
            Offset(w * 0.68f, h * 0.88f),
            Offset(w * 0.22f, h * 0.83f)
        )
        motes.forEachIndexed { idx, pt ->
            val alpha = if (idx % 2 == 0) 0.32f * breathPrimary else 0.24f * breathSecondary
            drawCircle(
                color = CrimsonPalette.ChampagneGold.copy(alpha = alpha.coerceIn(0.1f, 0.5f)),
                radius = if (idx % 3 == 0) 2.6f else 1.8f,
                center = pt
            )
        }

        // Subtle vignette framing
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0x4A090204)),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = size.maxDimension * 0.75f
            )
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBokehOrb(
    center: Offset,
    radius: Float,
    coreColor: Color,
    midColor: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to coreColor,
                0.48f to midColor,
                1.0f to Color.Transparent
            ),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}
