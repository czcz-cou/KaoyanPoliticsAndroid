package com.md16.politics.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Material 3 Emphasized Motion & Expressive Spring tokens tailored for Android Jetpack Compose.
 */
object AppMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val Standard = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = 0.74f,
        stiffness = 440f
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = 0.84f,
        stiffness = 320f
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = 560f
    )

    fun <T> colorTween(durationMs: Int = 200) = tween<T>(
        durationMillis = durationMs,
        easing = Standard
    )

    fun sizeSpring() = spring<IntSize>(
        dampingRatio = 0.85f,
        stiffness = 360f
    )

    fun slideInTween() = tween<IntOffset>(
        durationMillis = 270,
        easing = EmphasizedDecelerate
    )

    fun slideOutTween() = tween<IntOffset>(
        durationMillis = 210,
        easing = EmphasizedAccelerate
    )
}

/**
 * Item descriptor for [AnimatedSegmentedControl].
 */
data class SegmentItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val badge: String? = null,
    val dotColor: Color? = null
)

/**
 * Idiomatic Android Material 3 sliding-thumb segmented control with spring physics.
 * The active pill glides smoothly across segments instead of hard-snapping colors.
 */
@Composable
fun <T> AnimatedSegmentedControl(
    items: List<SegmentItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = LocalAppPalette.current.surfaceContainer,
    activeThumbColor: Color = LocalAppPalette.current.surface,
    activeContentColor: Color = LocalAppPalette.current.primaryText,
    inactiveContentColor: Color = LocalAppPalette.current.secondaryText,
    cornerRadius: Dp = 14.dp,
    height: Dp = 40.dp
) {
    if (items.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val selectedIndex = items.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val trackPadding = 3.dp
    val thumbRadius = (cornerRadius - 2.5.dp).coerceAtLeast(8.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(trackColor)
            .padding(trackPadding)
    ) {
        val segmentWidth = maxWidth / items.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = AppMotion.expressiveSpring(),
            label = "segmentThumbOffset"
        )
        val animatedThumbColor by animateColorAsState(
            targetValue = activeThumbColor,
            animationSpec = AppMotion.colorTween(220),
            label = "segmentThumbColor"
        )

        // Sliding elevated thumb (lambda offset defers state read to placement phase)
        Surface(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight(),
            shape = RoundedCornerShape(thumbRadius),
            color = animatedThumbColor,
            shadowElevation = 1.5.dp
        ) {}

        // Foreground labels
        Row(modifier = Modifier.fillMaxSize()) {
            items.forEach { item ->
                val isSelected = item.value == selected
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) activeContentColor else inactiveContentColor,
                    animationSpec = AppMotion.colorTween(180),
                    label = "segmentTextColor"
                )
                val interactionSource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(thumbRadius))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item.value)
                            }
                        }
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.dotColor != null) {
                        Box(
                            modifier = Modifier
                                .size(6.5.dp)
                                .clip(CircleShape)
                                .background(item.dotColor)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    if (item.icon != null) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = item.label,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!item.badge.isNullOrEmpty()) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = item.badge,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor.copy(alpha = if (isSelected) 0.85f else 0.65f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Smooth spring-animated Material 3 linear progress bar with rounded pill ends.
 */
@Composable
fun AnimatedLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color = LocalAppPalette.current.surfaceContainer,
    fillColor: Color = LocalAppPalette.current.accent,
    fillBrush: Brush? = null
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 520, easing = AppMotion.EmphasizedDecelerate),
        label = "linearProgress"
    )
    val shape = CircleShape
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
    ) {
        if (animatedProgress > 0.002f) {
            val fillModifier = Modifier
                .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                .fillMaxHeight()
                .clip(shape)
            Box(
                modifier = if (fillBrush != null) {
                    fillModifier.background(fillBrush)
                } else {
                    fillModifier.background(fillColor)
                }
            )
        }
    }
}

/**
 * Smooth animated Material 3 circular progress ring with rounded caps.
 */
@Composable
fun AnimatedCircularProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 8.dp,
    trackColor: Color = Color.White.copy(alpha = 0.22f),
    indicatorColor: Color = Color(0xFFFAD782)
) {
    val animatedSweep by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f) * 360f,
        animationSpec = tween(durationMillis = 640, easing = AppMotion.EmphasizedDecelerate),
        label = "circularProgressSweep"
    )
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke
        )
        if (animatedSweep > 0.5f) {
            drawArc(
                color = indicatorColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = stroke
            )
        }
    }
}

/**
 * Animated 4-bar equalizer wave that smoothly dances while audio plays and rests gently when paused.
 */
@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    barWidth: Dp = 3.dp,
    maxHeight: Dp = 14.dp
) {
    val infinite = rememberInfiniteTransition(label = "eqTransition")
    val p1 by infinite.animateFloat(
        initialValue = 0.28f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq1"
    )
    val p2 by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(540, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq2"
    )
    val p3 by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(370, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq3"
    )
    val p4 by infinite.animateFloat(
        initialValue = 0.78f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq4"
    )

    val targets = if (isPlaying) listOf(p1, p2, p3, p4) else listOf(0.32f, 0.52f, 0.38f, 0.28f)
    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        targets.forEach { frac ->
            val h by animateDpAsState(
                targetValue = (maxHeight.value * frac).dp.coerceAtLeast(3.dp),
                animationSpec = tween(durationMillis = if (isPlaying) 90 else 240),
                label = "eqBarH"
            )
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(h)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
    }
}

/**
 * Spring-popping bookmark star button for Material 3 TopAppBars.
 */
@Composable
fun AnimatedBookmarkButton(
    isBookmarked: Boolean,
    onToggle: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    var pulse by remember { mutableStateOf(false) }

    LaunchedEffect(pulse) {
        if (pulse) {
            delay(150L)
            pulse = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (pulse) 1.28f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bookmarkPopScale"
    )
    val tint by animateColorAsState(
        targetValue = if (isBookmarked) palette.gold else palette.secondaryText,
        animationSpec = AppMotion.colorTween(200),
        label = "bookmarkTint"
    )

    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            pulse = true
            onToggle()
        }
    ) {
        Icon(
            imageVector = if (isBookmarked) Icons.Filled.Star else Icons.Outlined.StarOutline,
            contentDescription = if (isBookmarked) "取消收藏" else "收藏",
            tint = tint,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

/**
 * Sleek Android Material 3 pill-shaped tonal SearchBar (46dp height, borderless, animated clear button).
 */
@Composable
fun MaterialSearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) palette.accent.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = AppMotion.colorTween(180),
        label = "searchBorder"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isFocused) palette.surface else palette.surfaceContainer,
        animationSpec = AppMotion.colorTween(180),
        label = "searchBg"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.2.dp, borderColor, CircleShape)
            .padding(start = 15.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = if (isFocused) palette.accent else palette.secondaryText,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 13.5.sp,
                    color = palette.secondaryText.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                interactionSource = interactionSource,
                cursorBrush = SolidColor(palette.accent),
                textStyle = TextStyle(
                    color = palette.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        AnimatedVisibility(
            visible = value.isNotEmpty(),
            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.75f, animationSpec = AppMotion.snappySpring()),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.75f)
        ) {
            IconButton(
                onClick = { onValueChange("") },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "清除搜索",
                    tint = palette.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Formats integer percentage cleanly with tabular alignment.
 */
fun formatPercent(ratio: Float): String = "${(ratio.coerceIn(0f, 1f) * 100f).roundToInt()}%"
