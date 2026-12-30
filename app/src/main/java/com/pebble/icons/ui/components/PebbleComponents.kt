package com.pebble.icons.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pebble.icons.ui.theme.DisplayLgMobileStyle
import com.pebble.icons.ui.theme.HeadlineLgMobileStyle
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme

val FullPillShape = RoundedCornerShape(50)
val SoftCardShape = RoundedCornerShape(28.dp)
val MediumCardShape = RoundedCornerShape(24.dp)

@Composable
fun Modifier.pebbleShadow(
    elevation: Dp = 14.dp,
    shape: RoundedCornerShape = FullPillShape,
): Modifier {
    val primary = PebbleTheme.colors.primary
    val shadowAlpha = if (PebbleTheme.colors.isDark) 0.28f else 0.14f
    val spot = primary.copy(alpha = shadowAlpha)
    val ambient = primary.copy(alpha = shadowAlpha * 0.7f)
    return this.shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = ambient,
        spotColor = spot,
        clip = false,
    )
}

@Composable
fun rememberPebbleHaptics(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val enabled = PebbleTheme.motion.hapticsEnabled
    return remember(haptic, enabled) {
        {
            if (enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
}

@Composable
fun AmbientPebbleBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = PebbleTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Dedicated blurred gradient layer (never blurs foreground text).
        val bgModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.fillMaxSize().blur(48.dp)
        } else {
            Modifier.fillMaxSize()
        }
        Canvas(modifier = bgModifier) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.primary.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.12f, h * 0.08f),
                    radius = w * 0.9f,
                ),
                radius = w * 0.9f,
                center = Offset(w * 0.12f, h * 0.08f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.tertiaryContainer.copy(alpha = if (colors.isDark) 0.18f else 0.11f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.92f, h * 0.28f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.92f, h * 0.28f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.secondaryContainer.copy(alpha = if (colors.isDark) 0.14f else 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.2f, h * 0.85f),
                    radius = w * 0.8f,
                ),
                radius = w * 0.8f,
                center = Offset(w * 0.2f, h * 0.85f),
            )
        }
        content()
    }
}

@Composable
fun PebbleCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = SoftCardShape,
    containerColor: Color = PebbleTheme.colors.surfaceContainerLowest.copy(
        alpha = if (PebbleTheme.colors.isDark) 0.92f else 0.96f,
    ),
    elevation: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(PebbleSpacing.GutterLg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val tapHaptic = rememberPebbleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = PebbleTheme.motion.reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reduceMotion) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardScale",
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .pebbleShadow(elevation = elevation, shape = shape)
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                    ) {
                        tapHaptic()
                        onClick()
                    }
                } else Modifier,
            ),
        shape = shape,
        color = containerColor,
        contentColor = PebbleTheme.colors.onSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, PebbleTheme.colors.glassBorder),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = PebbleTheme.colors.primary,
    contentColor: Color = PebbleTheme.colors.onPrimary,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
) {
    val tapHaptic = rememberPebbleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = PebbleTheme.motion.reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed && !reduceMotion) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.65f),
        label = "pillBtnScale",
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .then(if (elevation > 0.dp && enabled) Modifier.pebbleShadow(elevation, FullPillShape) else Modifier)
            .clip(FullPillShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
            ) {
                tapHaptic()
                onClick()
            },
        shape = FullPillShape,
        color = if (enabled) containerColor else PebbleTheme.colors.disabledContainer,
        contentColor = if (enabled) contentColor else PebbleTheme.colors.disabledContent,
        border = if (!enabled || containerColor == PebbleTheme.colors.surfaceContainerLowest) {
            androidx.compose.foundation.BorderStroke(1.dp, PebbleTheme.colors.glassBorder)
        } else null,
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PillIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    enabled: Boolean = true,
    containerColor: Color = PebbleTheme.colors.surfaceContainerLow,
    contentColor: Color = PebbleTheme.colors.onSurface,
) {
    val tapHaptic = rememberPebbleHaptics()
    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button) {
                tapHaptic()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = if (enabled) containerColor else PebbleTheme.colors.disabledContainer,
        contentColor = if (enabled) contentColor else PebbleTheme.colors.disabledContent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = PebbleTheme.colors
    val tapHaptic = rememberPebbleHaptics()
    Surface(
        modifier = modifier
            .then(if (selected) Modifier.pebbleShadow(8.dp, FullPillShape) else Modifier.pebbleShadow(4.dp, FullPillShape))
            .clip(FullPillShape)
            .clickable(role = Role.Tab) {
                tapHaptic()
                onClick()
            }
            .semantics { this.selected = selected },
        shape = FullPillShape,
        color = if (selected) colors.primary else colors.surfaceContainerLowest,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = if (!selected) androidx.compose.foundation.BorderStroke(1.dp, colors.glassBorder) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun PillSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
) {
    val colors = PebbleTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pebbleShadow(10.dp, FullPillShape),
        shape = FullPillShape,
        color = colors.surfaceContainerLowest.copy(alpha = if (colors.isDark) 0.96f else 0.98f),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.glassBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(8.dp))
            if (query.isNotEmpty()) {
                PillIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    onClick = { onQueryChange("") },
                    size = 36.dp,
                )
            } else {
                PillIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search",
                    onClick = onSearch,
                    size = 36.dp,
                )
            }
        }
    }
}

@Composable
fun FloatingTopBar(
    title: String,
    leadingIcon: ImageVector,
    leadingContainerColor: Color,
    leadingContentColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = PebbleTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = PebbleSpacing.PageMargin, vertical = 12.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .pebbleShadow(14.dp, FullPillShape),
            shape = FullPillShape,
            color = colors.surfaceContainerLowest.copy(alpha = if (colors.isDark) 0.90f else 0.92f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(leadingContainerColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = leadingContentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MonoSmStyle,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    content = trailing,
                )
            }
        }
    }
}

@Composable
fun StatPillCard(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    compactValue: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = PebbleTheme.colors
    PebbleCard(
        modifier = modifier,
        shape = SoftCardShape,
        elevation = 8.dp,
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = if (compactValue) HeadlineLgMobileStyle else DisplayLgMobileStyle,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PillSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    activeColor: Color = PebbleTheme.colors.primary,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = PebbleTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
            )
            Surface(
                shape = FullPillShape,
                color = colors.surfaceContainerLow,
            ) {
                Text(
                    text = valueText,
                    style = MonoSmStyle,
                    color = activeColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                )
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor,
                inactiveTrackColor = colors.surfaceContainer,
            ),
        )
    }
}

enum class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    PACKS("packs", "Packs", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    CREATE("editor", "Create", Icons.Rounded.Add, Icons.Rounded.Add),
    APPLY("apply", "Apply", Icons.Rounded.RocketLaunch, Icons.Outlined.RocketLaunch),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

@Composable
fun FloatingPillNavBar(
    currentRoute: String?,
    onSelect: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PebbleTheme.colors
    val tapHaptic = rememberPebbleHaptics()
    val reduceMotion = PebbleTheme.motion.reduceMotion

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = PebbleSpacing.PageMargin, vertical = 14.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .pebbleShadow(18.dp, FullPillShape),
            shape = FullPillShape,
            color = colors.surfaceContainerLowest.copy(alpha = if (colors.isDark) 0.94f else 0.96f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                NavTab.entries.forEach { tab ->
                    if (tab == NavTab.CREATE) {
                        // Raised center pill button.
                        val createScale by animateFloatAsState(
                            targetValue = if (currentRoute?.startsWith(tab.route) == true && !reduceMotion) 1.05f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                            label = "createScale",
                        )
                        Surface(
                            modifier = Modifier
                                .offset(y = (-12).dp)
                                .scale(createScale)
                                .pebbleShadow(16.dp, FullPillShape)
                                .clip(FullPillShape)
                                .clickable(role = Role.Tab) {
                                    tapHaptic()
                                    onSelect(tab)
                                },
                            shape = FullPillShape,
                            color = colors.primary,
                            contentColor = colors.onPrimary,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Create icon",
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    } else {
                        val isSelected = currentRoute == tab.route
                        val tabScale by animateFloatAsState(
                            targetValue = if (isSelected && !reduceMotion) 1.08f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                            label = "navScale_${tab.route}",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .scale(tabScale)
                                .clip(FullPillShape)
                                .clickable(role = Role.Tab) {
                                    tapHaptic()
                                    onSelect(tab)
                                }
                                .padding(vertical = 6.dp)
                                .semantics {
                                    selected = isSelected
                                    contentDescription = tab.label
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = null,
                                tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.primary),
                                )
                            } else {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = PebbleTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onSurface,
        )
        if (actionText != null && onAction != null) {
            Surface(
                modifier = Modifier
                    .clip(FullPillShape)
                    .clickable(role = Role.Button, onClick = onAction),
                shape = FullPillShape,
                color = colors.surfaceContainer,
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
