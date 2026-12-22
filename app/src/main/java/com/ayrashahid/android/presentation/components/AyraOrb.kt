package com.ayrashahid.android.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.domain.model.OrbState
import com.ayrashahid.android.presentation.theme.AyraAmber
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraRose
import com.ayrashahid.android.presentation.theme.AyraTextMuted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Audio-reactive Compose Canvas Orb directly bound to genuine voice/engine state & RMS amplitude.
 */
@Composable
fun AyraOrb(
    state: OrbState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    onClick: () -> Unit = {}
) {
    val smoothedAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80),
        label = "orbAmplitude"
    )

    val transition = rememberInfiniteTransition(label = "orbTransition")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbBreath"
    )
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbState.THINKING, OrbState.PROCESSING -> 1800
                    OrbState.CONNECTING -> 2200
                    OrbState.LISTENING, OrbState.SPEAKING -> 3200
                    else -> 8000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbPhase"
    )

    val (coreA, coreB, glow) = when (state) {
        OrbState.IDLE -> Triple(AyraIris, AyraAqua, AyraIris)
        OrbState.LISTENING -> Triple(AyraAqua, AyraIris, AyraAqua)
        OrbState.THINKING -> Triple(AyraIris, AyraRose, AyraIris)
        OrbState.PROCESSING -> Triple(AyraAmber, AyraIris, AyraAmber)
        OrbState.SPEAKING -> Triple(AyraRose, AyraAqua, AyraRose)
        OrbState.CONNECTING -> Triple(AyraAqua, AyraAmber, AyraAqua)
        OrbState.DISCONNECTED -> Triple(AyraTextMuted, Color(0xFF334155), AyraTextMuted)
        OrbState.ERROR -> Triple(AyraDanger, AyraRose, AyraDanger)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "AYRA AI Orb: ${state.label}" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.28f

            val reactiveBoost = when (state) {
                OrbState.LISTENING, OrbState.SPEAKING -> smoothedAmp * baseRadius * 0.42f
                OrbState.THINKING, OrbState.PROCESSING -> breath * baseRadius * 0.14f
                OrbState.CONNECTING -> breath * baseRadius * 0.10f
                else -> breath * baseRadius * 0.06f
            }

            // Outer soft atmospheric glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.32f + smoothedAmp * 0.2f), Color.Transparent),
                    center = center,
                    radius = baseRadius * 1.95f + reactiveBoost
                ),
                radius = baseRadius * 1.95f + reactiveBoost,
                center = center
            )

            // Orbital resonance rings (reactive to state)
            val ringCount = if (state == OrbState.IDLE || state == OrbState.DISCONNECTED) 1 else 2
            for (r in 0 until ringCount) {
                val offsetAngle = phase + r * 1.6f
                val orbitCenter = Offset(
                    x = center.x + cos(offsetAngle) * (4f + r * 4f),
                    y = center.y + sin(offsetAngle) * (4f + r * 4f)
                )
                drawCircle(
                    color = (if (r == 0) coreA else coreB).copy(
                        alpha = if (state == OrbState.DISCONNECTED) 0.22f else 0.42f
                    ),
                    radius = baseRadius * (1.28f + r * 0.16f) + reactiveBoost * 0.65f,
                    center = orbitCenter,
                    style = Stroke(width = if (state == OrbState.PROCESSING || state == OrbState.THINKING) 3.5f else 2f)
                )
            }

            // Core luminous sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.9f), coreA, coreB.copy(alpha = 0.85f)),
                    center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.28f),
                    radius = (baseRadius + reactiveBoost) * 1.55f
                ),
                radius = baseRadius + reactiveBoost,
                center = center
            )

            // Small orbiting pulse dot when actively thinking/connecting/processing
            if (state in listOf(OrbState.THINKING, OrbState.PROCESSING, OrbState.CONNECTING)) {
                val dotRadius = baseRadius * 1.32f
                val dx = center.x + cos(phase) * dotRadius
                val dy = center.y + sin(phase) * dotRadius
                drawCircle(color = Color.White, radius = 6f, center = Offset(dx, dy))
            }
        }
    }
}
