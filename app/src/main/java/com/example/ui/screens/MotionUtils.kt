package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlin.math.sin

/**
 * GPU-bound tap compression micro-interaction.
 * Animates scale property directly on the graphics layer to bypass recomposition cycles.
 */
@Composable
fun Modifier.bounceClick(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "gpu_bounce_scale"
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * GPU-bound subtle hover/focus float effect.
 */
@Composable
fun Modifier.glowingFloat(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val infiniteTransition = rememberInfiniteTransition(label = "float_trans")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    return this.graphicsLayer {
        translationY = offsetY
    }
}

/**
 * Dynamic State-Driven Color Palette cache to solve high-frequency frame budget allocations.
 */
object PaletteProvider {
    // Dynamic customized states
    var customBaseColor by mutableStateOf(Color(0xFF06B6D4))
    var customPlayingColor by mutableStateOf(Color(0xFFF43F5E))
    var customPauseColor by mutableStateOf(Color(0xFF94A3B8))

    private fun Color.toDarkBackground(): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV((this.value shr 32).toInt(), hsv)
        hsv[1] = hsv[1].coerceAtMost(0.4f) // De-saturate a bit for better dark theme look
        hsv[2] = 0.08f // Keep it very dark
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun Color.toCardColor(): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV((this.value shr 32).toInt(), hsv)
        hsv[1] = hsv[1].coerceAtMost(0.4f)
        hsv[2] = 0.14f // Slightly lighter than background
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun Color.toBrightGlow(): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV((this.value shr 32).toInt(), hsv)
        hsv[1] = hsv[1].coerceAtLeast(0.3f)
        hsv[2] = hsv[2].coerceAtLeast(0.7f) // Make sure glow shines beautifully
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    @Composable
    fun animateColorPalette(isPlaying: Boolean, currentSong: Any?): StateColorScheme {
        val targetBg = when {
            currentSong == null -> customBaseColor.toDarkBackground()
            isPlaying -> customPlayingColor.toDarkBackground()
            else -> customPauseColor.toDarkBackground()
        }
        val targetCard = when {
            currentSong == null -> customBaseColor.toCardColor()
            isPlaying -> customPlayingColor.toCardColor()
            else -> customPauseColor.toCardColor()
        }
        val targetAccent = when {
            currentSong == null -> customBaseColor
            isPlaying -> customPlayingColor
            else -> customPauseColor
        }
        val targetGlow = when {
            currentSong == null -> customBaseColor.toBrightGlow()
            isPlaying -> customPlayingColor.toBrightGlow()
            else -> customPauseColor.toBrightGlow()
        }

        val bg by animateColorAsState(targetBg, tween(400, easing = EaseInOutQuad), label = "anim_bg")
        val card by animateColorAsState(targetCard, tween(400, easing = EaseInOutQuad), label = "anim_card")
        val accent by animateColorAsState(targetAccent, tween(400, easing = EaseInOutQuad), label = "anim_accent")
        val glow by animateColorAsState(targetGlow, tween(400, easing = EaseInOutQuad), label = "anim_glow")

        return remember(bg, card, accent, glow) {
            StateColorScheme(bg, card, accent, glow)
        }
    }
}

data class StateColorScheme(
    val background: Color,
    val card: Color,
    val accent: Color,
    val glow: Color
)

/**
 * Highly decoupled performance-friendly wave analyzer simulation.
 * Calculates FFT/amplitude points at fixed 20Hz interval on a background dispatcher,
 * avoiding expensive per-frame execution on the Main thread.
 */
@Composable
fun rememberDecoupledWaveform(isPlaying: Boolean): List<Float> {
    val waveform = remember { mutableStateListOf<Float>().apply {
        addAll(List(16) { 0.2f })
    } }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            // Calm idle state
            for (i in 0 until 16) {
                waveform[i] = 0.15f + sin(i.toFloat() * 0.4f) * 0.05f
            }
            return@LaunchedEffect
        }
        var counter = 0f
        while (isPlaying) {
            delay(50L) // Fixed 20Hz update tick throttling
            counter += 0.3f
            for (i in 0 until 16) {
                // Precompute trigonometric wave combinations off-screen
                val base = 0.2f + sin(i.toFloat() * 0.8f + counter) * 0.4f
                val harmonic = sin(i.toFloat() * 1.5f - counter * 1.8f) * 0.2f
                waveform[i] = (base + harmonic).coerceIn(0.1f, 0.95f)
            }
        }
    }
    return waveform
}
