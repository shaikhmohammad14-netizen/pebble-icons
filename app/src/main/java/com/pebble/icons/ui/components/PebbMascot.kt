package com.pebble.icons.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pebble.icons.R
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PebbState {
    BOOT,
    IDLE,
    CHEER,
    SAD,
    THINK,
    SLEEP,
    BYE,
}

val PebbTips = listOf(
    "Tap Auto-Theme All to match installed packs in one go.",
    "Long-press a pack priority row or use arrows to reorder fallback order.",
    "Export a .zip pack from Apply to share with Lawnchair or Nova.",
    "No shape masks here — every icon keeps its original silhouette.",
    "Save your favorite edits as .pebble files for easy backup.",
    "Pin custom shortcuts right to OriginOS home screen with one tap.",
)

@Composable
fun PebbMascot(
    state: PebbState,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = PebbleTheme.colors
    val motion = PebbleTheme.motion
    val tapHaptic = rememberPebbleHaptics()

    if (!enabled) {
        // Static geometric logo pill when mascot is disabled in Settings.
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(colors.primaryContainer, colors.tertiaryContainer),
                    ),
                )
                .then(
                    if (onClick != null) {
                        Modifier.clickable {
                            tapHaptic()
                            onClick()
                        }
                    } else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = "Pebble Icons logo",
                tint = Color.White,
                modifier = Modifier.size(size * 0.48f),
            )
        }
        return
    }

    val drawableRes = when (state) {
        PebbState.CHEER -> R.drawable.pebb_apply
        else -> R.drawable.pebb_wave
    }

    val infinite = rememberInfiniteTransition(label = "pebbInfinite")
    val bobOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (state == PebbState.SLEEP) 3f else -4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = motion.duration(if (state == PebbState.SLEEP) 2200 else 1500),
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob",
    )
    val breatheScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (state == PebbState.SLEEP) 0.985f else 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = motion.duration(if (state == PebbState.SLEEP) 2400 else 1600),
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    val jumpY = remember { Animatable(0f) }
    val scaleX = remember { Animatable(1f) }
    val scaleY = remember { Animatable(1f) }
    val rotationZ = remember { Animatable(0f) }
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(state, motion.reduceMotion) {
        if (motion.reduceMotion) {
            jumpY.snapTo(0f)
            scaleX.snapTo(1f)
            scaleY.snapTo(1f)
            rotationZ.snapTo(0f)
            alpha.snapTo(if (state == PebbState.SLEEP) 0.68f else 1f)
            return@LaunchedEffect
        }
        when (state) {
            PebbState.BOOT -> {
                jumpY.snapTo(-180f)
                scaleX.snapTo(0.82f)
                scaleY.snapTo(1.22f)
                rotationZ.snapTo(-4f)
                alpha.snapTo(0f)
                launch { alpha.animateTo(1f, tween(motion.duration(240))) }
                jumpY.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 260f))
                // Squash & stretch bounce.
                launch { scaleX.animateTo(1.16f, tween(motion.duration(110))) }
                scaleY.animateTo(0.84f, tween(motion.duration(110)))
                launch { scaleX.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 320f)) }
                scaleY.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 320f))
                // Friendly wave tilt pivoted at lower left.
                rotationZ.animateTo(7f, tween(motion.duration(150)))
                rotationZ.animateTo(-7f, tween(motion.duration(150)))
                rotationZ.animateTo(6f, tween(motion.duration(140)))
                rotationZ.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 300f))
            }
            PebbState.CHEER -> {
                alpha.animateTo(1f, tween(120))
                repeat(2) {
                    launch { jumpY.animateTo(-16f, tween(motion.duration(140))) }
                    launch { rotationZ.animateTo(if (it % 2 == 0) 8f else -8f, tween(motion.duration(140))) }
                    launch { scaleX.animateTo(0.95f, tween(motion.duration(120))) }
                    scaleY.animateTo(1.08f, tween(motion.duration(120)))
                    launch { jumpY.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 320f)) }
                    launch { scaleX.animateTo(1.06f, tween(motion.duration(100))) }
                    scaleY.animateTo(0.94f, tween(motion.duration(100)))
                    delay(80)
                }
                launch { scaleX.animateTo(1f, spring(dampingRatio = 0.6f)) }
                launch { scaleY.animateTo(1f, spring(dampingRatio = 0.6f)) }
                rotationZ.animateTo(0f, spring(dampingRatio = 0.6f))
            }
            PebbState.SAD -> {
                alpha.animateTo(0.92f, tween(150))
                repeat(3) {
                    rotationZ.animateTo(if (it % 2 == 0) -6f else 6f, tween(motion.duration(80)))
                }
                rotationZ.animateTo(-3f, tween(motion.duration(160)))
                rotationZ.animateTo(0f, spring(dampingRatio = 0.7f))
            }
            PebbState.THINK -> {
                alpha.animateTo(1f, tween(150))
                rotationZ.animateTo(9f, spring(dampingRatio = 0.6f, stiffness = 200f))
            }
            PebbState.SLEEP -> {
                rotationZ.animateTo(-4f, tween(motion.duration(500)))
                alpha.animateTo(0.66f, tween(motion.duration(600)))
            }
            PebbState.BYE -> {
                alpha.animateTo(1f, tween(80))
                rotationZ.animateTo(10f, tween(motion.duration(130)))
                rotationZ.animateTo(-10f, tween(motion.duration(130)))
                rotationZ.animateTo(8f, tween(motion.duration(120)))
                rotationZ.animateTo(0f, tween(motion.duration(100)))
                launch { jumpY.animateTo(160f, tween(motion.duration(360))) }
                launch { scaleX.animateTo(0.25f, tween(motion.duration(360))) }
                launch { scaleY.animateTo(0.25f, tween(motion.duration(360))) }
                alpha.animateTo(0f, tween(motion.duration(320)))
            }
            PebbState.IDLE -> {
                launch { alpha.animateTo(1f, tween(200)) }
                launch { rotationZ.animateTo(0f, spring(dampingRatio = 0.7f)) }
                launch { scaleX.animateTo(1f, spring(dampingRatio = 0.7f)) }
                launch { scaleY.animateTo(1f, spring(dampingRatio = 0.7f)) }
                jumpY.animateTo(0f, spring(dampingRatio = 0.7f))
            }
        }
    }

    // Soft matching backdrop surface so Pebb's flat light PNG edge blends seamlessly.
    val frameBg = if (colors.isDark) Color(0xFFE8E8F4) else Color(0xFFF3F3FE)

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = if (motion.reduceMotion) 0f else (jumpY.value + bobOffset)
                this.scaleX = if (motion.reduceMotion) 1f else scaleX.value * breatheScale
                this.scaleY = if (motion.reduceMotion) 1f else scaleY.value * breatheScale
                this.rotationZ = if (motion.reduceMotion) 0f else rotationZ.value
                this.alpha = alpha.value
                transformOrigin = TransformOrigin(0.28f, 0.85f)
            }
            .clip(RoundedCornerShape(24.dp))
            .background(frameBg)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        tapHaptic()
                        onClick()
                    }
                } else Modifier,
            )
            .semantics {
                contentDescription = "Pebb mascot (${state.name.lowercase()})"
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun BootSplashOverlay(
    visible: Boolean,
    progress: Float,
    statusText: String,
    mascotEnabled: Boolean,
    onSkip: () -> Unit,
) {
    val colors = PebbleTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(280)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onSkip,
                ),
        ) {
            AmbientPebbleBackground {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 36.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PebbMascot(
                        state = PebbState.BOOT,
                        size = 168.dp,
                        enabled = mascotEnabled,
                        modifier = Modifier.pebbleShadow(24.dp, RoundedCornerShape(42.dp)),
                    )
                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = "Pebble Icons",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Floating Pill Studio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(28.dp))
                    // Progress pill
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .pebbleShadow(8.dp, FullPillShape),
                        shape = FullPillShape,
                        color = colors.surfaceContainer,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceIn(0.08f, 1f))
                                    .height(14.dp)
                                    .clip(FullPillShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(colors.primary, colors.tertiaryContainer),
                                        ),
                                    ),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = statusText,
                            style = MonoSmStyle,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Surface(
                        shape = FullPillShape,
                        color = colors.surfaceContainerLow,
                    ) {
                        Text(
                            text = "Tap anywhere to skip",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExitGoodbyeOverlay(
    visible: Boolean,
    mascotEnabled: Boolean,
) {
    val colors = PebbleTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(180)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PebbMascot(
                    state = PebbState.BYE,
                    size = 140.dp,
                    enabled = mascotEnabled,
                    modifier = Modifier.clip(CircleShape),
                )
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = FullPillShape,
                    color = colors.surfaceContainerLowest,
                    modifier = Modifier.pebbleShadow(12.dp, FullPillShape),
                ) {
                    Text(
                        text = "Saving state… see you soon!",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}
