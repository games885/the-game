package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.SkinDef

/**
 * Custom Canvas survivor portrait rendering each skin's distinctive mask, armor, visor glow, and rarity backdrop.
 */
@Composable
fun SkinPortrait(
    skin: SkinDef,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val rarityColor = Color(skin.rarity.accentHex)

        // Moody backlit radial aura
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(rarityColor.copy(alpha = 0.28f), Color(0xFF0A0C10)),
                center = Offset(cx, h * 0.42f),
                radius = maxOf(w, h) * 0.65f
            )
        )

        // Shoulders / Tactical Coat
        val shoulderPath = Path().apply {
            moveTo(w * 0.14f, h * 1.0f)
            quadraticTo(w * 0.18f, h * 0.62f, cx, h * 0.58f)
            quadraticTo(w * 0.82f, h * 0.62f, w * 0.86f, h * 1.0f)
            close()
        }
        drawPath(shoulderPath, color = skin.suitPrimary)
        drawPath(shoulderPath, color = Color.Black.copy(alpha = 0.35f), style = Stroke(width = 2.5f))

        // Chest harness / cloak trim
        drawRoundRect(
            color = skin.suitSecondary,
            topLeft = Offset(w * 0.36f, h * 0.64f),
            size = Size(w * 0.28f, h * 0.36f),
            cornerRadius = CornerRadius(8f)
        )
        drawLine(
            color = skin.visorColor.copy(alpha = 0.55f),
            start = Offset(cx, h * 0.66f),
            end = Offset(cx, h * 0.96f),
            strokeWidth = 2.5f
        )

        // Head / Helmet
        val headY = h * 0.37f
        val headR = minOf(w, h) * 0.21f
        drawCircle(color = skin.suitPrimary, radius = headR, center = Offset(cx, headY))
        drawCircle(color = skin.suitSecondary, radius = headR * 0.84f, center = Offset(cx, headY + headR * 0.08f))

        // Distinctive mask/visor style per skin
        when (skin.maskStyle) {
            "hood" -> {
                drawArc(
                    color = skin.suitPrimary,
                    startAngle = 175f,
                    sweepAngle = 190f,
                    useCenter = true,
                    topLeft = Offset(cx - headR * 1.12f, headY - headR * 1.15f),
                    size = Size(headR * 2.24f, headR * 2.24f)
                )
                drawRoundRect(
                    color = skin.visorColor.copy(alpha = 0.9f),
                    topLeft = Offset(cx - headR * 0.56f, headY - headR * 0.12f),
                    size = Size(headR * 1.12f, headR * 0.24f),
                    cornerRadius = CornerRadius(6f)
                )
            }
            "hazmat" -> {
                drawRoundRect(
                    color = skin.visorColor.copy(alpha = 0.9f),
                    topLeft = Offset(cx - headR * 0.68f, headY - headR * 0.34f),
                    size = Size(headR * 1.36f, headR * 0.62f),
                    cornerRadius = CornerRadius(14f)
                )
                drawCircle(color = Color(0xFF1A1E24), radius = headR * 0.26f, center = Offset(cx, headY + headR * 0.56f))
            }
            "nvg" -> {
                // Triple glowing NVG optics
                for (ox in listOf(-0.42f, 0f, 0.42f)) {
                    drawCircle(
                        color = skin.visorColor,
                        radius = headR * 0.20f,
                        center = Offset(cx + headR * ox, headY - headR * (if (ox == 0f) 0.12f else -0.04f))
                    )
                    drawCircle(
                        color = Color.White,
                        radius = headR * 0.08f,
                        center = Offset(cx + headR * ox, headY - headR * (if (ox == 0f) 0.12f else -0.04f))
                    )
                }
            }
            "plague" -> {
                val beak = Path().apply {
                    moveTo(cx - headR * 0.3f, headY + headR * 0.05f)
                    lineTo(cx + headR * 0.3f, headY + headR * 0.05f)
                    lineTo(cx, headY + headR * 0.92f)
                    close()
                }
                drawPath(beak, color = Color(0xFFCEC4B0))
                drawCircle(color = skin.visorColor, radius = headR * 0.2f, center = Offset(cx - headR * 0.36f, headY - headR * 0.1f))
                drawCircle(color = skin.visorColor, radius = headR * 0.2f, center = Offset(cx + headR * 0.36f, headY - headR * 0.1f))
            }
            "phantom" -> {
                val mask = Path().apply {
                    moveTo(cx, headY - headR * 0.9f)
                    lineTo(cx + headR * 0.85f, headY)
                    lineTo(cx, headY + headR * 0.95f)
                    lineTo(cx - headR * 0.85f, headY)
                    close()
                }
                drawPath(mask, color = Color(0xFFF0F4F8))
                drawLine(
                    color = skin.visorColor,
                    start = Offset(cx - headR * 0.52f, headY - headR * 0.06f),
                    end = Offset(cx - headR * 0.12f, headY + headR * 0.06f),
                    strokeWidth = 5f
                )
                drawLine(
                    color = skin.visorColor,
                    start = Offset(cx + headR * 0.52f, headY - headR * 0.06f),
                    end = Offset(cx + headR * 0.12f, headY + headR * 0.06f),
                    strokeWidth = 5f
                )
            }
            "crown" -> {
                // Mythic gold crown + blood visor
                val crown = Path().apply {
                    moveTo(cx - headR * 0.85f, headY - headR * 0.55f)
                    lineTo(cx - headR * 0.58f, headY - headR * 1.18f)
                    lineTo(cx - headR * 0.22f, headY - headR * 0.78f)
                    lineTo(cx, headY - headR * 1.32f)
                    lineTo(cx + headR * 0.22f, headY - headR * 0.78f)
                    lineTo(cx + headR * 0.58f, headY - headR * 1.18f)
                    lineTo(cx + headR * 0.85f, headY - headR * 0.55f)
                    close()
                }
                drawPath(crown, color = skin.suitSecondary)
                drawRoundRect(
                    color = skin.visorColor,
                    topLeft = Offset(cx - headR * 0.62f, headY - headR * 0.14f),
                    size = Size(headR * 1.24f, headR * 0.26f),
                    cornerRadius = CornerRadius(6f)
                )
            }
        }

        // Subtle flashlight beam sweep hint across portrait corner
        drawRect(
            color = rarityColor.copy(alpha = 0.25f),
            topLeft = Offset(1f, 1f),
            size = Size(w - 2f, h - 2f),
            style = Stroke(width = 2.5f)
        )
    }
}
