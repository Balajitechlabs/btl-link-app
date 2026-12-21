package com.balajitechlabs.btllink.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Ambient hero dot-wave + subtle radial spotlight matching btl.dpdns.org.
 */
@Composable
fun HeroDotWaveBackdrop(
    modifier: Modifier = Modifier,
) {
    val dotColor = MaterialTheme.colorScheme.onSurface
    val glowColor = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "heroDotWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Soft radial spotlight at top center
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.5f, h * 0.2f),
                radius = w * 0.65f,
            ),
        )

        // Diagonal pulsing dot wave (8-band rhythm matching es-dot-wave)
        val spacing = 22.dp.toPx()
        val maxRadius = 1.9.dp.toPx()
        val cols = (w / spacing).toInt() + 1
        val rows = (h / spacing).toInt() + 1
        for (row in 0..rows) {
            val y = row * spacing + spacing * 0.4f
            val verticalFade = (1f - (y / h)).coerceIn(0f, 1f)
            if (verticalFade <= 0.04f) continue
            for (col in 0..cols) {
                val x = col * spacing + spacing * 0.5f
                val bandOffset = ((col + row) % 8) * (PI / 4.0)
                val wave = ((sin(phase - bandOffset) + 1.0) / 2.0).toFloat()
                val alpha = (0.04f + 0.14f * wave) * verticalFade
                val radius = maxRadius * (0.55f + 0.45f * wave)
                drawCircle(
                    color = dotColor.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(x, y),
                )
            }
        }
    }
}
