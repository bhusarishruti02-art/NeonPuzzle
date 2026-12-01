package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberPink
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SolarGold
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    glowStart: Color = NeonPurple,
    glowEnd: Color = ElectricCyan,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.84f))
        .border(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(glowStart.copy(alpha = 0.65f), glowEnd.copy(alpha = 0.45f))
            ),
            shape = shape
        )
        .then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )

    Box(modifier = baseModifier, content = content)
}

@Composable
fun NeonGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: List<Color> = listOf(NeonPurple, NeonBlue, ElectricCyan),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = Color.White.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(colors)
                else Brush.horizontalGradient(colors.map { it.copy(alpha = 0.35f) })
            )
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun NeonStatPill(
    modifier: Modifier = Modifier,
    accent: Color = ElectricCyan,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            content = content
        )
    }
}

private data class ConfettiParticle(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val size: Float,
    val swayAmp: Float,
    val phase: Float,
    val color: Color,
    val rotSpeed: Float,
)

@Composable
fun ConfettiCelebrationOverlay(
    modifier: Modifier = Modifier,
) {
    val palette = remember {
        listOf(NeonPurple, ElectricCyan, NeonBlue, CyberPink, SolarGold, EmeraldNeon)
    }
    val particles = remember {
        val rng = Random(42)
        List(64) {
            ConfettiParticle(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.45f + rng.nextFloat() * 0.75f,
                size = 8f + rng.nextFloat() * 12f,
                swayAmp = 18f + rng.nextFloat() * 35f,
                phase = rng.nextFloat() * 6.28f,
                color = palette[it % palette.size],
                rotSpeed = (rng.nextFloat() - 0.5f) * 360f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_progress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { p ->
            val yFrac = (p.yOffset + progress * p.speed) % 1.15f - 0.1f
            val x = p.xFrac * size.width + sin((progress * 6.28f + p.phase).toDouble()).toFloat() * p.swayAmp
            val y = yFrac * size.height
            rotate(degrees = progress * p.rotSpeed, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color,
                    topLeft = Offset(x - p.size / 2f, y - p.size / 4f),
                    size = androidx.compose.ui.geometry.Size(p.size, p.size * 0.6f)
                )
            }
        }
    }
}
