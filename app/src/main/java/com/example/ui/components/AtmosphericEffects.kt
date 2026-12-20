package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.sin
import kotlin.random.Random

private data class EmberSpec(
    val xRatio: Float,
    val startY: Float,
    val speed: Float,
    val radius: Float,
    val driftAmp: Float,
    val phase: Float,
    val isCrimson: Boolean
)

/**
 * Animated drifting crimson embers, floating ash motes, and subtle dark mist overlay
 * that gives Dread Haven menus an eerie AAA survival-horror atmosphere.
 */
@Composable
fun EmberMistOverlay(
    modifier: Modifier = Modifier,
    emberCount: Int = 26,
    tint: Color = Color(0xFFE63946)
) {
    val embers = remember(emberCount) {
        val rng = Random(4209)
        List(emberCount) { i ->
            EmberSpec(
                xRatio = rng.nextFloat(),
                startY = rng.nextFloat(),
                speed = 0.08f + rng.nextFloat() * 0.16f,
                radius = 1.6f + rng.nextFloat() * 3.0f,
                driftAmp = 0.015f + rng.nextFloat() * 0.03f,
                phase = rng.nextFloat() * 6.28f,
                isCrimson = i % 3 != 0
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "ember_loop")
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_tick"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Subtle atmospheric corner vignette
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.65f to Color(0xFF050608).copy(alpha = 0.18f),
                    1.0f to Color(0xFF050608).copy(alpha = 0.65f)
                ),
                center = Offset(w / 2f, h * 0.4f),
                radius = maxOf(w, h) * 0.72f
            )
        )

        embers.forEach { e ->
            val progress = (e.startY - tick * e.speed * 6f).mod(1f)
            val y = progress * h
            val x = (e.xRatio + sin((tick * 12.56f) + e.phase) * e.driftAmp) * w
            val fade = sin(progress * Math.PI).toFloat().coerceIn(0f, 1f)
            val color = if (e.isCrimson) tint else Color(0xFFD4A14B)

            // Soft glow halo
            drawCircle(
                color = color.copy(alpha = fade * 0.25f),
                radius = e.radius * 3.4f,
                center = Offset(x, y)
            )
            // Bright ember core
            drawCircle(
                color = color.copy(alpha = fade * 0.85f),
                radius = e.radius,
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Subtle horror CRT / film scanline texture layer for ultra-crisp AAA dark polish.
 */
@Composable
fun ScanlineOverlay(modifier: Modifier = Modifier, alpha: Float = 0.045f) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val step = 6f
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = Color.Black.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.4f
            )
            y += step
        }
    }
}
