package com.example.ui.theme

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

// Fluid gradient colors
val FluidIndigo = Color(0xFF312E81) // Indigo 900
val FluidTurquoise = Color(0xFF2563EB) // Blue 600
val FluidMagenta = Color(0xFF7C3AED) // Purple 600
val FluidDarkObsidian = Color(0xFF050505) // Immersive deep black
val FluidSlate = Color(0xFF0E0E14)

@Composable
fun LiquidGradientBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "LiquidGradients")

    // Animate phase offsets for 3 distinct fluid centers
    val animationPhase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase1"
    )

    val animationPhase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase2"
    )

    val animationPhase3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase3"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FluidDarkObsidian) // Base deep black
            .drawBehind {
                val width = size.width
                val height = size.height

                // Fluid circle 1 (Top Left Blur: Blue 600 at 10% opacity)
                val x1 = width * 0.1f + width * 0.15f * sin(animationPhase1)
                val y1 = height * 0.1f + height * 0.1f * cos(animationPhase1)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(FluidTurquoise.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(x1, y1),
                        radius = width * 0.8f
                    ),
                    radius = width * 0.8f,
                    center = Offset(x1, y1)
                )

                // Fluid circle 2 (Bottom Right Blur: Indigo 900 at 20% opacity)
                val x2 = width * 0.8f + width * 0.2f * cos(animationPhase2)
                val y2 = height * 0.8f + height * 0.15f * sin(animationPhase2)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(FluidIndigo.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(x2, y2),
                        radius = width * 0.8f
                    ),
                    radius = width * 0.8f,
                    center = Offset(x2, y2)
                )

                // Fluid circle 3 (Top/Middle Right Blur: Purple 600 at 5% opacity)
                val x3 = width * 0.7f + width * 0.12f * sin(animationPhase3)
                val y3 = height * 0.3f + height * 0.12f * cos(animationPhase3)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(FluidMagenta.copy(alpha = 0.05f), Color.Transparent),
                        center = Offset(x3, y3),
                        radius = width * 0.7f
                    ),
                    radius = width * 0.7f,
                    center = Offset(x3, y3)
                )
            }
    ) {
        // Overlay a very fine grid or frosted overlay to emulate physical glass
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            FluidDarkObsidian.copy(alpha = 0.4f),
                            FluidDarkObsidian.copy(alpha = 0.95f)
                        )
                    )
                )
        ) {
            content()
        }
    }
}

/**
 * Applies a gorgeous Liquid Glassmorphism style with fine glowing borders,
 * subtle inner reflections, and a translucent background.
 */
fun Modifier.glassyBackground(
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    borderWidth: Dp = 1.dp,
    glowColor: Color = Color.White.copy(alpha = 0.15f),
    backgroundColor: Color = Color.White.copy(alpha = 0.05f)
): Modifier = this
    .clip(shape)
    .background(backgroundColor)
    .border(
        width = borderWidth,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.02f),
                glowColor.copy(alpha = 0.35f),
                Color.White.copy(alpha = 0.05f)
            ),
            start = Offset(0f, 0f),
            end = Offset(400f, 400f)
        ),
        shape = shape
    )
