package com.pebble.icons.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.cos
import kotlin.math.sin

enum class PebbState {
    BOOT,
    IDLE,
    WAVE,
    CREATE,
    HAPPY,
    CHEER,
    SAD,
    THINK,
    SLEEP,
    BYE,
}

typealias MuseState = PebbState

val MuseTips = listOf(
    "Export a real standalone, v2-signed icon pack APK right from Apply or Icons!",
    "Tap the Icons tile in Settings to rename, duplicate, favorite, or bulk-export icons.",
    "Try the new Wallpaper Studio — crop, position, and set Home or Lock Screen directly.",
    "Tap Unapply All anytime inside Apply to revert status and restore original icons.",
    "Drag or tilt near MUSE — she softly breathes, blinks, and tracks your touch!",
    "Switch between Light and Dark mode in Settings — every surface adapts cleanly.",
)

val PebbTips = MuseTips

@Composable
fun MuseMascot(
    state: MuseState,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = PebbleTheme.colors
    val motion = PebbleTheme.motion
    val tapHaptic = rememberPebbleHaptics()

    if (!enabled) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.30f))
                .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.tertiaryContainer)))
                .border(1.dp, colors.glassBorder, RoundedCornerShape(size * 0.30f))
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
        PebbState.BOOT, PebbState.WAVE, PebbState.BYE -> R.drawable.muse_wave
        PebbState.THINK -> R.drawable.muse_think
        PebbState.HAPPY, PebbState.CREATE -> R.drawable.muse_happy
        PebbState.CHEER -> R.drawable.muse_celebrate
        PebbState.SAD -> R.drawable.muse_error
        PebbState.IDLE, PebbState.SLEEP -> R.drawable.muse_idle
    }

    // Subtle 60Hz/120Hz hardware-layer ambient animations (float + breathe + drift)
    val infinite = rememberInfiniteTransition(label = "museAmbient")
    val floatY by infinite.animateFloat(
        initialValue = if (state == PebbState.SLEEP) 0f else -3.5f,
        targetValue = if (state == PebbState.SLEEP) 2.5f else 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(motion.duration(if (state == PebbState.SLEEP) 2600 else 1850), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "museFloat",
    )
    val breatheScale by infinite.animateFloat(
        initialValue = 0.99f,
        targetValue = if (state == PebbState.SLEEP) 1.01f else 1.032f,
        animationSpec = infiniteRepeatable(
            animation = tween(motion.duration(2200), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "museBreathe",
    )
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(motion.duration(6400), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "museDrift",
    )

    // Natural eye-tracking offset nudged gently by touch drag
    var touchOffsetX by remember { mutableFloatStateOf(0f) }
    var touchOffsetY by remember { mutableFloatStateOf(0f) }

    // Natural blink pulse (smooth scale/tint flash synced cleanly without distorted geometry)
    val blinkPulse = remember { Animatable(0f) }
    LaunchedEffect(motion.museBlink, motion.reduceMotion, state) {
        if (!motion.museBlink || motion.reduceMotion || state == PebbState.HAPPY || state == PebbState.CHEER || state == PebbState.BYE) {
            blinkPulse.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            delay(3600L + (driftPhase * 180f).toLong())
            blinkPulse.animateTo(1f, tween(85, easing = FastOutSlowInEasing))
            blinkPulse.animateTo(0f, tween(115, easing = FastOutSlowInEasing))
        }
    }

    // One-shot reactive spring transitions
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
            alpha.snapTo(if (state == PebbState.SLEEP) 0.72f else 1f)
            return@LaunchedEffect
        }
        when (state) {
            PebbState.BOOT -> {
                jumpY.snapTo(-90f)
                scaleX.snapTo(0.88f)
                scaleY.snapTo(1.12f)
                rotationZ.snapTo(-4f)
                alpha.snapTo(0f)
                launch { alpha.animateTo(1f, tween(motion.duration(260))) }
                jumpY.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 240f))
                launch { scaleX.animateTo(1.10f, tween(motion.duration(110))) }
                scaleY.animateTo(0.90f, tween(motion.duration(110)))
                launch { scaleX.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 320f)) }
                scaleY.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 320f))
                rotationZ.animateTo(5f, tween(motion.duration(160)))
                rotationZ.animateTo(-5f, tween(motion.duration(160)))
                rotationZ.animateTo(0f, spring(dampingRatio = 0.62f))
            }
            PebbState.WAVE -> {
                alpha.animateTo(1f, tween(140))
                rotationZ.animateTo(6f, tween(motion.duration(160)))
                rotationZ.animateTo(-6f, tween(motion.duration(160)))
                rotationZ.animateTo(4f, tween(motion.duration(140)))
                rotationZ.animateTo(0f, spring(dampingRatio = 0.65f))
            }
            PebbState.CREATE, PebbState.HAPPY -> {
                alpha.animateTo(1f, tween(120))
                launch { jumpY.animateTo(-10f, tween(motion.duration(140))) }
                launch { scaleX.animateTo(1.06f, tween(motion.duration(140))) }
                scaleY.animateTo(1.06f, tween(motion.duration(140)))
                launch { jumpY.animateTo(0f, spring(dampingRatio = 0.55f)) }
                launch { scaleX.animateTo(1f, spring(dampingRatio = 0.6f)) }
                scaleY.animateTo(1f, spring(dampingRatio = 0.6f))
            }
            PebbState.CHEER -> {
                alpha.animateTo(1f, tween(120))
                repeat(2) {
                    launch { jumpY.animateTo(-14f, tween(motion.duration(140))) }
                    launch { rotationZ.animateTo(if (it % 2 == 0) 6f else -6f, tween(motion.duration(140))) }
                    scaleY.animateTo(1.07f, tween(motion.duration(140)))
                    launch { jumpY.animateTo(0f, spring(dampingRatio = 0.52f)) }
                    scaleY.animateTo(0.95f, tween(motion.duration(110)))
                    delay(70)
                }
                launch { scaleY.animateTo(1f, spring(dampingRatio = 0.65f)) }
                rotationZ.animateTo(0f, spring(dampingRatio = 0.65f))
            }
            PebbState.SAD -> {
                alpha.animateTo(0.96f, tween(140))
                repeat(2) {
                    rotationZ.animateTo(-5f, tween(motion.duration(85)))
                    rotationZ.animateTo(5f, tween(motion.duration(85)))
                }
                rotationZ.animateTo(0f, spring(dampingRatio = 0.7f))
            }
            PebbState.THINK -> {
                alpha.animateTo(1f, tween(140))
                rotationZ.animateTo(4.5f, spring(dampingRatio = 0.65f, stiffness = 200f))
            }
            PebbState.SLEEP -> {
                rotationZ.animateTo(-3f, tween(motion.duration(500)))
                alpha.animateTo(0.70f, tween(motion.duration(500)))
            }
            PebbState.BYE -> {
                alpha.animateTo(1f, tween(90))
                rotationZ.animateTo(8f, tween(motion.duration(130)))
                rotationZ.animateTo(-8f, tween(motion.duration(130)))
                rotationZ.animateTo(0f, tween(motion.duration(110)))
                launch { jumpY.animateTo(120f, tween(motion.duration(360))) }
                launch { scaleX.animateTo(0.32f, tween(motion.duration(360))) }
                launch { scaleY.animateTo(0.32f, tween(motion.duration(360))) }
                alpha.animateTo(0f, tween(motion.duration(320)))
            }
            PebbState.IDLE -> {
                launch { alpha.animateTo(1f, tween(180)) }
                launch { rotationZ.animateTo(0f, spring(dampingRatio = 0.7f)) }
                launch { scaleX.animateTo(1f, spring(dampingRatio = 0.7f)) }
                launch { scaleY.animateTo(1f, spring(dampingRatio = 0.7f)) }
                jumpY.animateTo(0f, spring(dampingRatio = 0.7f))
            }
        }
    }

    val frameShape = RoundedCornerShape(size * 0.30f)
    val trackX = if (motion.museEyeTracking && !motion.reduceMotion) (sin(driftPhase) * 3f + touchOffsetX).coerceIn(-6f, 6f) else 0f
    val trackY = if (motion.museEyeTracking && !motion.reduceMotion) (cos(driftPhase * 1.4f) * 2f + touchOffsetY).coerceIn(-5f, 5f) else 0f
    val haloGlow = if (colors.isDark) colors.primary.copy(alpha = 0.24f) else colors.primary.copy(alpha = 0.14f)

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = if (motion.reduceMotion) 0f else (jumpY.value + floatY)
                this.scaleX = if (motion.reduceMotion) 1f else scaleX.value * breatheScale
                this.scaleY = if (motion.reduceMotion) 1f else scaleY.value * breatheScale
                this.rotationZ = if (motion.reduceMotion) 0f else rotationZ.value
                this.alpha = alpha.value
                transformOrigin = TransformOrigin(0.5f, 0.85f)
            }
            .clip(frameShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFF1F2FF), if (colors.isDark) Color(0xFF282E47) else Color(0xFFE7E9FA)),
                ),
            )
            .border(1.dp, if (colors.isDark) colors.primary.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.85f), frameShape)
            .pointerInput(motion.museEyeTracking) {
                if (motion.museEyeTracking) {
                    detectDragGestures(
                        onDragEnd = { touchOffsetX = 0f; touchOffsetY = 0f },
                        onDragCancel = { touchOffsetX = 0f; touchOffsetY = 0f },
                    ) { _, dragAmount ->
                        touchOffsetX = (touchOffsetX + dragAmount.x * 0.18f).coerceIn(-5f, 5f)
                        touchOffsetY = (touchOffsetY + dragAmount.y * 0.18f).coerceIn(-4f, 4f)
                    }
                }
            }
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
                contentDescription = "MUSE 3D companion (${state.name.lowercase()})"
            },
        contentAlignment = Alignment.Center,
    ) {
        // Soft ambient studio glow ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(haloGlow, Color.Transparent),
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.38f),
                    radius = this.size.width * 0.58f,
                ),
                radius = this.size.width * 0.58f,
                center = Offset(this.size.width * 0.5f, this.size.height * 0.38f),
            )
        }
        Image(
            painter = painterResource(drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.scaleX = 1.07f
                    this.scaleY = 1.07f
                    translationX = trackX
                    translationY = trackY
                },
        )
        // Subtle natural blink sweep overlay aligned over MUSE's glossy eyes
        if (blinkPulse.value > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val eyeY = this.size.height * 0.49f + trackY * 0.4f
                val lidColor = Color(0xFFEBEAF7).copy(alpha = blinkPulse.value * 0.92f)
                val rx = this.size.width * 0.088f
                val ry = this.size.height * 0.072f * blinkPulse.value
                drawOval(
                    color = lidColor,
                    topLeft = Offset(this.size.width * 0.335f - rx + trackX * 0.4f, eyeY - ry),
                    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                )
                drawOval(
                    color = lidColor,
                    topLeft = Offset(this.size.width * 0.655f - rx + trackX * 0.4f, eyeY - ry),
                    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                )
            }
        }
        // Soft edge vignette so the frame integrates seamlessly in Dark Mode
        if (colors.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.62f to Color.Transparent,
                            1.0f to Color(0x55121626),
                        ),
                    ),
            )
        }
    }
}

/** Backwards-compatible alias delegating directly to the new 3D MUSE mascot. */
@Composable
fun PebbMascot(
    state: PebbState,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) = MuseMascot(state = state, modifier = modifier, size = size, enabled = enabled, onClick = onClick)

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
        exit = fadeOut(tween(260)),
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
                    MuseMascot(
                        state = MuseState.BOOT,
                        size = 172.dp,
                        enabled = mascotEnabled,
                        modifier = Modifier.pebbleShadow(24.dp, RoundedCornerShape(52.dp)),
                    )
                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = "Pebble Icons",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Icon Studio · Guided by MUSE",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(28.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .pebbleShadow(8.dp, FullPillShape),
                        shape = FullPillShape,
                        color = colors.surfaceContainerHigh,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceIn(0.08f, 1f))
                                    .height(12.dp)
                                    .clip(FullPillShape)
                                    .background(Brush.horizontalGradient(listOf(colors.primaryContainer, colors.tertiaryContainer))),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(statusText, style = MonoSmStyle, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(20.dp))
                    Surface(shape = FullPillShape, color = colors.surfaceContainerLow) {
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
                .background(colors.background.copy(alpha = 0.94f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MuseMascot(
                    state = MuseState.BYE,
                    size = 144.dp,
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
                        text = "Saving your studio… see you soon!",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}
