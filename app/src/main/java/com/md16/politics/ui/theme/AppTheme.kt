package com.md16.politics.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.model.AppThemePreference
import com.md16.politics.model.MasteryLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full Material 3 tonal palette powering Paper, Light, Dark, and Android 12+ Material You Dynamic Color.
 */
@Immutable
data class AppPalette(
    val background: Color,
    val surface: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val elevatedSurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentContainer: Color,
    val gold: Color,
    val goldSoft: Color,
    val border: Color,
    val clozeHiddenBg: Color,
    val clozeRevealedBg: Color,
    val keyRed: Color,
    val keyRedSoft: Color,
    val emerald: Color,
    val onEmerald: Color,
    val emeraldSoft: Color,
    val terracotta: Color,
    val terracottaSoft: Color,
    val infoBlue: Color,
    val danger: Color,
    val success: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val bookMd16Accent: Color,
    val bookXiao4Accent: Color,
    val bookHandbookAccent: Color,
    val bookXiFocusAccent: Color,
    val isDark: Boolean,
    val isDynamic: Boolean = false
) {
    companion object {
        fun forPreference(
            pref: AppThemePreference,
            systemDark: Boolean = false,
            dynamicScheme: ColorScheme? = null
        ): AppPalette = when (pref) {
            AppThemePreference.PAPER -> AppPalette(
                background = Color(0xFFF3EEE4),
                surface = Color(0xFFFFFDF9),
                surfaceLow = Color(0xFFF8F4EC),
                surfaceContainer = Color(0xFFECE5D8),
                elevatedSurface = Color(0xFFE6DEC9),
                primaryText = Color(0xFF211B17),
                secondaryText = Color(0xFF6B5F54),
                accent = Color(0xFFA6222B),
                onAccent = Color.White,
                accentSoft = Color(0xFFF8DBDD),
                onAccentContainer = Color(0xFF5F0E16),
                gold = Color(0xFFB57713),
                goldSoft = Color(0xFFF8E7C2),
                border = Color(0xFFDFD5C3),
                clozeHiddenBg = Color(0xFFE7DFCE),
                clozeRevealedBg = Color(0xFFFCE7BC),
                keyRed = Color(0xFFC22727),
                keyRedSoft = Color(0xFFFBDCDD),
                emerald = Color(0xFF146B4E),
                onEmerald = Color.White,
                emeraldSoft = Color(0xFFD2EFE2),
                terracotta = Color(0xFFB64128),
                terracottaSoft = Color(0xFFF7DFD8),
                infoBlue = Color(0xFF1F5D95),
                danger = Color(0xFFCC3333),
                success = Color(0xFF1F7F4D),
                inverseSurface = Color(0xFF2D2723),
                inverseOnSurface = Color(0xFFF7F2EA),
                bookMd16Accent = Color(0xFFA6222B),
                bookXiao4Accent = Color(0xFF146B4E),
                bookHandbookAccent = Color(0xFF1D5280),
                bookXiFocusAccent = Color(0xFF9C421A),
                isDark = false
            )

            AppThemePreference.LIGHT -> AppPalette(
                background = Color(0xFFF4F6FA),
                surface = Color(0xFFFFFFFF),
                surfaceLow = Color(0xFFF8F9FD),
                surfaceContainer = Color(0xFFEAEEF6),
                elevatedSurface = Color(0xFFE2E7F2),
                primaryText = Color(0xFF181B22),
                secondaryText = Color(0xFF5D6573),
                accent = Color(0xFFB3232E),
                onAccent = Color.White,
                accentSoft = Color(0xFFFFDADE),
                onAccentContainer = Color(0xFF5F0C15),
                gold = Color(0xFFB87812),
                goldSoft = Color(0xFFFEECC8),
                border = Color(0xFFDCE1EC),
                clozeHiddenBg = Color(0xFFE2E7F2),
                clozeRevealedBg = Color(0xFFFDECC8),
                keyRed = Color(0xFFC42626),
                keyRedSoft = Color(0xFFFFDADB),
                emerald = Color(0xFF126E51),
                onEmerald = Color.White,
                emeraldSoft = Color(0xFFCCF0E2),
                terracotta = Color(0xFFB94329),
                terracottaSoft = Color(0xFFFBE0D8),
                infoBlue = Color(0xFF1F5E96),
                danger = Color(0xFFD13438),
                success = Color(0xFF1D804E),
                inverseSurface = Color(0xFF242833),
                inverseOnSurface = Color(0xFFF4F6FA),
                bookMd16Accent = Color(0xFFB3232E),
                bookXiao4Accent = Color(0xFF126E51),
                bookHandbookAccent = Color(0xFF1F5888),
                bookXiFocusAccent = Color(0xFFA3451A),
                isDark = false
            )

            AppThemePreference.DARK -> AppPalette(
                background = Color(0xFF0F1116),
                surface = Color(0xFF171A22),
                surfaceLow = Color(0xFF14171E),
                surfaceContainer = Color(0xFF20242F),
                elevatedSurface = Color(0xFF292E3B),
                primaryText = Color(0xFFEEECE7),
                secondaryText = Color(0xFF9EA4B2),
                accent = Color(0xFFF07B82),
                onAccent = Color(0xFF470810),
                accentSoft = Color(0xFF4C1C23),
                onAccentContainer = Color(0xFFFFD9DB),
                gold = Color(0xFFF0BA58),
                goldSoft = Color(0xFF433214),
                border = Color(0xFF2C313F),
                clozeHiddenBg = Color(0xFF2D3342),
                clozeRevealedBg = Color(0xFF4C3A1A),
                keyRed = Color(0xFFFF8282),
                keyRedSoft = Color(0xFF4F1D20),
                emerald = Color(0xFF58D4A4),
                onEmerald = Color(0xFF043826),
                emeraldSoft = Color(0xFF143C2E),
                terracotta = Color(0xFFF4896B),
                terracottaSoft = Color(0xFF4A251B),
                infoBlue = Color(0xFF6FB4F2),
                danger = Color(0xFFFF7A7A),
                success = Color(0xFF5CD691),
                inverseSurface = Color(0xFFECEAE4),
                inverseOnSurface = Color(0xFF191B22),
                bookMd16Accent = Color(0xFFF07B82),
                bookXiao4Accent = Color(0xFF58D4A4),
                bookHandbookAccent = Color(0xFF6FB4F2),
                bookXiFocusAccent = Color(0xFFF49562),
                isDark = true
            )

            AppThemePreference.DYNAMIC -> {
                val base = forPreference(if (systemDark) AppThemePreference.DARK else AppThemePreference.LIGHT)
                if (dynamicScheme == null) {
                    base
                } else {
                    base.copy(
                        background = dynamicScheme.surfaceContainerLow,
                        surface = if (systemDark) dynamicScheme.surfaceContainer else dynamicScheme.surfaceContainerLowest,
                        surfaceLow = dynamicScheme.surfaceContainerLow,
                        surfaceContainer = if (systemDark) dynamicScheme.surfaceContainerHigh else dynamicScheme.surfaceContainer,
                        elevatedSurface = dynamicScheme.surfaceContainerHighest,
                        primaryText = dynamicScheme.onSurface,
                        secondaryText = dynamicScheme.onSurfaceVariant,
                        accent = dynamicScheme.primary,
                        onAccent = dynamicScheme.onPrimary,
                        accentSoft = dynamicScheme.primaryContainer,
                        onAccentContainer = dynamicScheme.onPrimaryContainer,
                        border = dynamicScheme.outlineVariant,
                        clozeHiddenBg = dynamicScheme.surfaceContainerHighest,
                        inverseSurface = dynamicScheme.inverseSurface,
                        inverseOnSurface = dynamicScheme.inverseOnSurface,
                        isDark = systemDark,
                        isDynamic = true
                    )
                }
            }
        }
    }
}

/**
 * Lifts deep light-mode category colors into luminous Tone-80 tints on dark surfaces for crisp readability.
 */
fun Color.adaptiveTint(isDark: Boolean): Color =
    if (!isDark) this else lerp(this, Color.White, 0.36f)

/**
 * Whether the given preference resolves to a dark window (for edge-to-edge system bars).
 */
fun AppThemePreference.resolvesDark(systemDark: Boolean): Boolean = when (this) {
    AppThemePreference.DARK -> true
    AppThemePreference.DYNAMIC -> systemDark
    AppThemePreference.PAPER, AppThemePreference.LIGHT -> false
}

fun supportsDynamicColor(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

val LocalAppPalette = staticCompositionLocalOf { AppPalette.forPreference(AppThemePreference.PAPER) }

private val NoFontPadding = PlatformTextStyle(includeFontPadding = false)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.4).sp,
        platformStyle = NoFontPadding
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.25).sp,
        platformStyle = NoFontPadding
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        platformStyle = NoFontPadding
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Bold,
        platformStyle = NoFontPadding
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        platformStyle = NoFontPadding
    ),
    // Keep bodyLarge lineHeight Unspecified so smaller Text(fontSize = 10..13.sp)
    // components inherit natural proportional line metrics instead of 26.sp overflow.
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = TextUnit.Unspecified,
        fontWeight = FontWeight.Normal,
        platformStyle = NoFontPadding
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
        platformStyle = NoFontPadding
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        platformStyle = NoFontPadding
    ),
    labelMedium = TextStyle(
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        platformStyle = NoFontPadding
    )
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KaoyanPoliticsTheme(
    preference: AppThemePreference,
    content: @Composable () -> Unit
) {
    val context: Context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dynamicScheme = remember(preference, systemDark) {
        if (preference == AppThemePreference.DYNAMIC && supportsDynamicColor()) {
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            null
        }
    }

    val palette = remember(preference, systemDark, dynamicScheme) {
        AppPalette.forPreference(preference, systemDark = systemDark, dynamicScheme = dynamicScheme)
    }

    val colorScheme = dynamicScheme ?: if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.onAccentContainer,
            secondary = palette.gold,
            secondaryContainer = palette.goldSoft,
            tertiary = palette.emerald,
            tertiaryContainer = palette.emeraldSoft,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.surface,
            onSurface = palette.primaryText,
            surfaceVariant = palette.surfaceContainer,
            onSurfaceVariant = palette.secondaryText,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.surfaceLow,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surfaceContainer,
            surfaceContainerHighest = palette.elevatedSurface,
            outline = palette.border,
            outlineVariant = palette.border.copy(alpha = 0.65f),
            inverseSurface = palette.inverseSurface,
            inverseOnSurface = palette.inverseOnSurface
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.onAccentContainer,
            secondary = palette.gold,
            secondaryContainer = palette.goldSoft,
            tertiary = palette.emerald,
            tertiaryContainer = palette.emeraldSoft,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.surface,
            onSurface = palette.primaryText,
            surfaceVariant = palette.surfaceContainer,
            onSurfaceVariant = palette.secondaryText,
            surfaceContainerLowest = palette.surface,
            surfaceContainerLow = palette.surfaceLow,
            surfaceContainer = palette.surfaceContainer,
            surfaceContainerHigh = palette.elevatedSurface,
            surfaceContainerHighest = palette.elevatedSurface,
            outline = palette.border,
            outlineVariant = palette.border.copy(alpha = 0.6f),
            inverseSurface = palette.inverseSurface,
            inverseOnSurface = palette.inverseOnSurface
        )
    }

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

/**
 * Material 3 tonal surface card with tactile spring press-scale feedback, native ripple,
 * and soft tonal separation (no heavy wireframe borders!).
 */
@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    padding: Dp = 16.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 0.5.dp,
    shadowElevation: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.982f else 1f,
        animationSpec = AppMotion.snappySpring(),
        label = "cardPressScale"
    )

    val resolvedBg = containerColor ?: palette.surface
    val resolvedShadow = shadowElevation ?: if (palette.isDark) 0.dp else 1.2.dp
    val resolvedBorder = when {
        borderColor != null -> BorderStroke(borderWidth, borderColor)
        palette.isDark -> BorderStroke(0.5.dp, palette.border.copy(alpha = 0.55f))
        else -> BorderStroke(0.5.dp, palette.border.copy(alpha = 0.42f))
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = resolvedBg,
        shadowElevation = resolvedShadow,
        border = resolvedBorder
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

fun MasteryLevel.iconVector(): ImageVector = when (this) {
    MasteryLevel.UNSTARTED -> Icons.Filled.RadioButtonUnchecked
    MasteryLevel.LEARNING -> Icons.Filled.Error
    MasteryLevel.FAMILIAR -> Icons.Filled.AutoAwesome
    MasteryLevel.MASTERED -> Icons.Filled.Verified
}

@Composable
fun MasteryPill(mastery: MasteryLevel) {
    val palette = LocalAppPalette.current
    val color = mastery.displayColor(palette.isDark)
    val bg by animateColorAsState(
        targetValue = color.copy(alpha = if (palette.isDark) 0.22f else 0.13f),
        animationSpec = AppMotion.colorTween(),
        label = "masteryPillBg"
    )
    Text(
        text = mastery.title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 8.5.dp, vertical = 2.5.dp)
    )
}

@Composable
fun CapsuleBadge(
    text: String,
    backgroundColor: Color,
    textColor: Color = Color.White
) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = textColor,
        modifier = Modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .padding(horizontal = 8.5.dp, vertical = 3.dp)
    )
}

/**
 * Material 3 TopAppBar clickable title trigger that opens the quick-jump directory sheet.
 */
@Composable
fun DetailTitleJumpTrigger(
    title: String,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = AppMotion.snappySpring(),
        label = "titleJumpScale"
    )
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(palette.surfaceContainer.copy(alpha = if (palette.isDark) 0.85f else 0.78f))
            .border(0.6.dp, palette.border.copy(alpha = 0.65f), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(start = 11.dp, end = 7.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
            lineHeight = 19.sp,
            color = palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(3.dp))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "快速选目录切题",
            tint = palette.secondaryText,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Material 3 floating-style bottom mastery dock with optional prev/next topic buttons,
 * spring-animated color transitions, icon morphing, and edge-to-edge navigation bar padding.
 */
@Composable
fun MasterySelectorDock(
    currentMastery: MasteryLevel,
    hasPrev: Boolean = false,
    hasNext: Boolean = false,
    onPrev: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onSelect: (MasteryLevel) -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val showNavButtons = onPrev != null || onNext != null

    Surface(
        color = palette.surface,
        shadowElevation = if (palette.isDark) 0.dp else 6.dp,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 0.5.dp,
                    color = palette.border.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(0.dp)
                )
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (showNavButtons) 10.dp else 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(if (showNavButtons) 7.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showNavButtons) {
                    DockNavStepButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "上一题",
                        enabled = hasPrev,
                        onClick = { onPrev?.invoke() }
                    )
                }

                MasteryLevel.selectableLevels.forEach { level ->
                    val isSelected = currentMastery == level
                    val levelColor = level.displayColor(palette.isDark)
                    val activeFill = if (palette.isDark) levelColor else level.tintColor
                    val activeContent = if (palette.isDark) Color(0xFF0E1114) else Color.White

                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            activeFill
                        } else {
                            levelColor.copy(alpha = if (palette.isDark) 0.14f else 0.09f)
                        },
                        animationSpec = AppMotion.colorTween(220),
                        label = "masteryBg_${level.name}"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) activeContent else levelColor,
                        animationSpec = AppMotion.colorTween(200),
                        label = "masteryFg_${level.name}"
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.95f
                            isSelected -> 1.02f
                            else -> 1f
                        },
                        animationSpec = AppMotion.expressiveSpring(),
                        label = "masteryScale_${level.name}"
                    )

                    val animatedWeight by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1f,
                        animationSpec = AppMotion.expressiveSpring(),
                        label = "masteryWeight_${level.name}"
                    )

                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .weight(animatedWeight)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(shape)
                            .background(bgColor)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(level)
                            }
                            .padding(vertical = 10.5.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedContent(
                            targetState = isSelected,
                            transitionSpec = {
                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f, animationSpec = AppMotion.expressiveSpring()))
                                    .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.7f))
                            },
                            label = "masteryIcon_${level.name}"
                        ) { selectedNow ->
                            Icon(
                                imageVector = if (selectedNow) Icons.Filled.CheckCircle else level.iconVector(),
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(15.5.dp)
                            )
                        }
                        Spacer(Modifier.width(if (showNavButtons) 3.5.dp else 5.dp))
                        Text(
                            text = level.buttonTitle,
                            fontSize = if (showNavButtons) 13.5.sp else 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (showNavButtons) {
                    DockNavStepButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "下一题",
                        enabled = hasNext,
                        onClick = { onNext?.invoke() }
                    )
                }
            }
        }
    }
}

@Composable
private fun DockNavStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.92f else 1f,
        animationSpec = AppMotion.snappySpring(),
        label = "dockNavScale"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 41.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (enabled) palette.surfaceContainer else palette.surfaceContainer.copy(alpha = 0.45f)
            )
            .border(
                width = 0.6.dp,
                color = palette.border.copy(alpha = if (enabled) 0.75f else 0.30f),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) palette.primaryText else palette.secondaryText.copy(alpha = 0.34f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Stable
class ToastController(private val scope: CoroutineScope) {
    var message by mutableStateOf<String?>(null)
        private set
    private var dismissJob: Job? = null

    fun show(text: String, durationMs: Long = 1800L) {
        dismissJob?.cancel()
        message = text
        dismissJob = scope.launch {
            delay(durationMs)
            message = null
        }
    }
}

@Composable
fun rememberToastController(): ToastController {
    val scope = rememberCoroutineScope()
    return remember(scope) { ToastController(scope) }
}

@Composable
fun FloatingToast(message: String?, modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(180)) +
            scaleIn(initialScale = 0.90f, animationSpec = AppMotion.expressiveSpring()) +
            slideInVertically(animationSpec = AppMotion.expressiveSpring()) { -it / 2 },
        exit = fadeOut(tween(150)) +
            scaleOut(targetScale = 0.92f) +
            slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        if (message != null) {
            Surface(
                modifier = Modifier.padding(top = 12.dp, start = 20.dp, end = 20.dp),
                shape = CircleShape,
                color = palette.inverseSurface,
                shadowElevation = 6.dp
            ) {
                Text(
                    text = message,
                    color = palette.inverseOnSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun PersonalNoteCard(
    note: String,
    placeholder: String,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    EditorialCard(
        cornerRadius = 18.dp,
        padding = 15.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.goldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EditNote,
                    contentDescription = null,
                    tint = palette.gold,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "助记口诀 / 批注",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (note.isEmpty()) "添加" else "编辑",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.gold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.goldSoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = note.ifEmpty { placeholder },
            fontSize = if (note.isEmpty()) 13.sp else 14.sp,
            color = if (note.isEmpty()) palette.secondaryText.copy(alpha = 0.82f) else palette.primaryText,
            lineHeight = 21.sp
        )
    }
}

@Composable
fun NoteEditorDialog(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val palette = LocalAppPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = palette.surface,
        titleContentColor = palette.primaryText,
        textContentColor = palette.primaryText,
        title = {
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, fontSize = 12.sp, color = palette.secondaryText)
            }
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp),
                placeholder = {
                    Text(
                        "记录自己的谐音口诀、答题模板或易错词…",
                        fontSize = 13.sp,
                        color = palette.secondaryText
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.primaryText,
                    unfocusedTextColor = palette.primaryText,
                    cursorColor = palette.accent
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text("保存", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = palette.secondaryText)
            }
        }
    )
}
