package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.viewmodel.VoicePhase

@Composable
fun VoiceOrb(
    voicePhase: VoicePhase,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    val cyanColor = MaterialTheme.colorScheme.primary
    val electricBlue = MaterialTheme.colorScheme.secondary
    val violetColor = MaterialTheme.colorScheme.tertiary

    val infiniteTransition = rememberInfiniteTransition(label = "hologram_orb")

    val breathing by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    val speakingPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speaking_pulse"
    )

    val outerRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voicePhase) {
                    VoicePhase.IDLE, VoicePhase.READY -> 14000
                    VoicePhase.LISTENING -> 4200
                    VoicePhase.THINKING -> 2000
                    VoicePhase.SPEAKING -> 3400
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rotation"
    )

    val innerRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voicePhase) {
                    VoicePhase.IDLE, VoicePhase.READY -> 9000
                    VoicePhase.LISTENING -> 2800
                    VoicePhase.THINKING -> 1600
                    VoicePhase.SPEAKING -> 2400
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rotation"
    )

    val animatedRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.6f),
        label = "rms_spring"
    )

    val energyScale = when (voicePhase) {
        VoicePhase.IDLE, VoicePhase.READY -> breathing
        VoicePhase.LISTENING -> 1.0f + (animatedRms * 0.34f)
        VoicePhase.THINKING -> speakingPulse
        VoicePhase.SPEAKING -> speakingPulse
    }

    val corePadding = size * 0.19f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val maxRadius = minDim / 2f
            val glowRadius = (maxRadius * 0.96f * energyScale).coerceAtMost(maxRadius)

            // Multi-layered plasma aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = when (voicePhase) {
                        VoicePhase.LISTENING -> listOf(
                            violetColor.copy(alpha = 0.42f),
                            cyanColor.copy(alpha = 0.28f),
                            electricBlue.copy(alpha = 0.12f),
                            cyanColor.copy(alpha = 0f)
                        )
                        VoicePhase.SPEAKING -> listOf(
                            cyanColor.copy(alpha = 0.46f),
                            electricBlue.copy(alpha = 0.24f),
                            cyanColor.copy(alpha = 0f)
                        )
                        else -> listOf(
                            cyanColor.copy(alpha = 0.24f),
                            electricBlue.copy(alpha = 0.14f),
                            cyanColor.copy(alpha = 0f)
                        )
                    }
                ),
                radius = glowRadius
            )

            // Outer concentric HUD ring
            val outerRingRadius = maxRadius * 0.90f * (0.94f + (energyScale - 1f) * 0.35f)
            rotate(degrees = outerRotation) {
                val arcRectSize = Size(outerRingRadius * 2f, outerRingRadius * 2f)
                val topLeft = Offset(
                    center.x - outerRingRadius,
                    center.y - outerRingRadius
                )
                val ringColor = if (voicePhase == VoicePhase.LISTENING) violetColor else cyanColor
                drawArc(
                    color = ringColor.copy(alpha = 0.65f),
                    startAngle = 0f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRectSize,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = electricBlue.copy(alpha = 0.7f),
                    startAngle = 120f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRectSize,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor.copy(alpha = 0.55f),
                    startAngle = 250f,
                    sweepAngle = 68f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRectSize,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating inner plasma ring
            val innerRingRadius = maxRadius * 0.77f * (0.96f + (energyScale - 1f) * 0.25f)
            rotate(degrees = innerRotation) {
                val arcRectSize = Size(innerRingRadius * 2f, innerRingRadius * 2f)
                val topLeft = Offset(
                    center.x - innerRingRadius,
                    center.y - innerRingRadius
                )
                drawArc(
                    color = cyanColor.copy(alpha = 0.8f),
                    startAngle = 20f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRectSize,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (voicePhase == VoicePhase.LISTENING) violetColor else electricBlue,
                    startAngle = 200f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRectSize,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Extra listening energy wave ring
            if (voicePhase == VoicePhase.LISTENING || voicePhase == VoicePhase.SPEAKING) {
                val rippleRadius = (maxRadius * 0.83f * energyScale).coerceAtMost(maxRadius * 0.98f)
                drawCircle(
                    color = (if (voicePhase == VoicePhase.LISTENING) violetColor else cyanColor)
                        .copy(alpha = 0.40f),
                    radius = rippleRadius,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        Image(
            painter = painterResource(id = R.drawable.img_vaani_aura),
            contentDescription = stringResource(id = R.string.cd_assistant_orb),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(corePadding)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = if (voicePhase == VoicePhase.LISTENING) {
                            listOf(cyanColor, violetColor, electricBlue)
                        } else {
                            listOf(cyanColor, electricBlue)
                        }
                    ),
                    shape = CircleShape
                )
        )
    }
}
