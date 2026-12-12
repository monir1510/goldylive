package com.example.ui.theme

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ContainedLoadingIndicator
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * M3 Expressive motion. Springs only on key moments; everything here turns off when the
 * user sets "Remove animations" (animator duration scale 0).
 */
object GoldMotion {
    fun <T> expressiveFast(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> expressiveDefault(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> standardFast(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.9f, stiffness = 1400f)
    fun <T> standardDefault(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.9f, stiffness = 700f)
    fun <T> effects(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f)
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * One-time entrance: rise 14dp + fade, staggered by [index]. Runs once per [key]
 * (e.g. once per screen visit), never again on recomposition.
 */
@Composable
fun Modifier.enterRise(index: Int = 0, key: Any = Unit, expressive: Boolean = false): Modifier {
    val reduce = rememberReduceMotion()
    val rise = with(LocalDensity.current) { 14.dp.toPx() }
    val progress = remember(key) { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(key) {
        if (progress.value < 1f) {
            delay(60L * index.coerceAtMost(8))
            progress.animateTo(1f, if (expressive) GoldMotion.expressiveDefault() else GoldMotion.standardDefault())
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * rise
    }
}

/** One-time pop-in (scale 0.6 → 1 with a small bounce), for badges and trend chips. */
@Composable
fun Modifier.popIn(delayMillis: Long = 0, key: Any = Unit): Modifier {
    val reduce = rememberReduceMotion()
    val scale = remember(key) { Animatable(if (reduce) 1f else 0.6f) }
    val alpha = remember(key) { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(key) {
        if (alpha.value < 1f) {
            delay(delayMillis)
            launch { alpha.animateTo(1f, tween(150)) }
            scale.animateTo(1f, GoldMotion.expressiveFast())
        }
    }
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        this.alpha = alpha.value
    }
}


/** Status dot with a soft ring that pulses every 2.4s (only when [pulse]). */
@Composable
fun PulsingDot(color: Color, pulse: Boolean, modifier: Modifier = Modifier) {
    val reduce = rememberReduceMotion()
    val animate = pulse && !reduce
    val ring = if (animate) {
        val t = rememberInfiniteTransition(label = "pulse")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "ring").value
    } else 1f
    Box(
        modifier = modifier
            .size(8.dp)
            .drawBehind {
                if (animate) {
                    val p = (ring / 0.7f).coerceAtMost(1f)
                    drawCircle(color.copy(alpha = 0.55f * (1f - p)), radius = size.minDimension / 2 + 7.dp.toPx() * p)
                }
                drawCircle(color, radius = size.minDimension / 2)
            }
    )
}

/**
 * Price text whose characters roll up one by one on first show (35ms apart), and roll
 * again when a digit changes. TalkBack reads the whole price once.
 */
@Composable
fun RollingPriceText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val reduce = rememberReduceMotion()
    Row(modifier.clearAndSetSemantics { contentDescription = text }) {
        text.forEachIndexed { i, ch ->
            // Keyed from the right so a longer price does not re-animate every digit.
            key(text.length - i) {
                val p = remember { Animatable(if (reduce) 1f else 0f) }
                LaunchedEffect(Unit) {
                    if (p.value < 1f) {
                        delay(180L + i * 35L)
                        p.animateTo(1f, GoldMotion.standardDefault())
                    }
                }
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        if (reduce) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        else (slideInVertically(GoldMotion.standardDefault()) { it } + fadeIn(tween(120)))
                            .togetherWith(slideOutVertically(GoldMotion.standardDefault()) { -it } + fadeOut(tween(90)))
                    },
                    modifier = Modifier.clipToBounds(),
                    label = "digit"
                ) { c ->
                    Text(
                        text = c.toString(),
                        style = style,
                        color = color,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.graphicsLayer {
                            translationY = (1f - p.value) * size.height
                            alpha = p.value.coerceIn(0f, 1f)
                        }
                    )
                }
            }
        }
    }
}

/** Rounded n-point star (the hero "sun" motif), as a path centered in a square of [size]. */
fun starPath(points: Int, outer: Float, inner: Float, cx: Float, cy: Float): Path = Path().apply {
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = PI * i / points - PI / 2
        val x = cx + (r * cos(a)).toFloat()
        val y = cy + (r * sin(a)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** The hero sun-star: the official MaterialShapes burst, turning once every two minutes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HeroBurst(color: Color, modifier: Modifier = Modifier) {
    val reduce = rememberReduceMotion()
    val angle = if (reduce) 0f else {
        val t = rememberInfiniteTransition(label = "burst")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(120_000, easing = LinearEasing)), label = "turn").value
    }
    val shape = MaterialShapes.SoftBurst.toShape()
    Box(modifier.graphicsLayer { rotationZ = angle }.clip(shape).background(color))
}

/** Official M3 Expressive loading indicator (morphing shapes), contained in a tonal disc. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GoldLoadingIndicator(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, container: Color = MaterialTheme.colorScheme.secondaryContainer) {
    ContainedLoadingIndicator(modifier = modifier, containerColor = container, indicatorColor = color)
}

