package de.logoapp.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Feedback state of a picture card. */
enum class CardState { NORMAL, CORRECT, WRONG, DIMMED }

/**
 * A large, tappable picture. Shows a green frame when [state] is CORRECT and
 * shakes gently when it becomes WRONG.
 */
@Composable
fun PictureCard(
    image: ImageBitmap,
    contentDescription: String,
    modifier: Modifier = Modifier,
    state: CardState = CardState.NORMAL,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state) {
        if (state == CardState.WRONG) {
            for (offset in listOf(18f, -18f, 12f, -12f, 6f, 0f)) shake.animateTo(offset, tween(55))
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (state == CardState.CORRECT) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.4f),
        label = "cardScale",
    )
    val borderColor = when (state) {
        CardState.CORRECT -> LogoColors.Correct
        CardState.WRONG -> LogoColors.Retry
        else -> Color.Transparent
    }
    Surface(
        modifier = modifier
            .graphicsLayer { translationX = shake.value }
            .scale(scale)
            .alpha(if (state == CardState.DIMMED) 0.35f else 1f)
            .semantics { this.contentDescription = contentDescription },
        shape = MaterialTheme.shapes.large,
        color = LogoColors.Surface,
        shadowElevation = 6.dp,
        border = BorderStroke(8.dp, borderColor),
        onClick = onClick,
        enabled = enabled,
    ) {
        Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
            Image(bitmap = image, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
}

/** A round button showing one of the emoji icons in this module. */
@Composable
fun EmojiButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    enabled: Boolean = true,
    background: Color = LogoColors.Surface,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = background,
        shadowElevation = 4.dp,
        modifier = modifier.size(size).semantics { this.contentDescription = contentDescription },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(size * 0.6f).alpha(if (enabled) 1f else 0.4f),
            )
        }
    }
}

/** Row of stars: [earned] filled out of [total]. */
@Composable
fun StarBar(earned: Int, total: Int, modifier: Modifier = Modifier, starSize: Dp = 40.dp) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            val filled = index < earned
            val scale by animateFloatAsState(
                targetValue = if (filled) 1f else 0.7f,
                animationSpec = spring(dampingRatio = 0.35f),
                label = "star$index",
            )
            Image(
                painter = painterResource(R.drawable.emoji_star),
                contentDescription = null,
                modifier = Modifier.size(starSize).scale(scale).alpha(if (filled) 1f else 0.25f),
            )
        }
    }
}

/** Pulses its content while [active], e.g. an ear or speaker icon while the app talks. */
@Composable
fun Pulsing(active: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "pulseScale",
    )
    Box(modifier.scale(if (active) pulse else 1f)) { content() }
}

/**
 * Parent gate: opens only after being held down for [holdMillis]. Young children rarely
 * hold a small button that long; adults are told how in the app's instructions.
 */
@Composable
fun HoldToOpenButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 3_000,
    size: Dp = 64.dp,
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    val job = scope.launch {
                        progress.snapTo(0f)
                        progress.animateTo(1f, tween(holdMillis, easing = LinearEasing))
                        progress.snapTo(0f)
                        onOpen()
                    }
                    waitForUpOrCancellation()
                    job.cancel()
                    scope.launch { progress.animateTo(0f, tween(150)) }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = { progress.value },
            modifier = Modifier.fillMaxSize(),
            color = LogoColors.Primary,
            trackColor = Color.Transparent,
            strokeWidth = 5.dp,
        )
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(size * 0.55f).alpha(0.6f),
        )
    }
}

/** Invisible full-screen layer that swallows taps, e.g. while the app is talking. */
@Composable
fun TapBlocker(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    )
}
