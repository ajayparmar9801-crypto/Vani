package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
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
    size: Dp = 156.dp
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")
    val ambientPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_pulse"
    )

    val fastPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fast_pulse"
    )

    val animatedRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.65f),
        label = "rms_spring"
    )

    val ringScale = when (voicePhase) {
        VoicePhase.READY -> ambientPulse
        VoicePhase.LISTENING -> 1f + (animatedRms * 0.30f)
        VoicePhase.THINKING -> fastPulse
        VoicePhase.SPEAKING -> fastPulse
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = this.size.minDimension / 2f
            val outerRadius = (baseRadius * 0.94f * ringScale).coerceAtMost(baseRadius)
            val middleRadius = (baseRadius * 0.78f * ((ringScale + 1f) / 2f)).coerceAtMost(baseRadius)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (voicePhase == VoicePhase.LISTENING) 0.34f else 0.18f),
                        secondaryColor.copy(alpha = 0.08f),
                        primaryColor.copy(alpha = 0f)
                    )
                ),
                radius = outerRadius
            )

            drawCircle(
                color = primaryColor.copy(alpha = if (voicePhase == VoicePhase.READY) 0.28f else 0.55f),
                radius = middleRadius,
                style = Stroke(width = 2.dp.toPx())
            )

            if (voicePhase != VoicePhase.READY) {
                drawCircle(
                    color = tertiaryColor.copy(alpha = 0.32f),
                    radius = outerRadius * 0.96f,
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
                .padding(18.dp)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = primaryColor.copy(alpha = 0.55f),
                    shape = CircleShape
                )
        )
    }
}
