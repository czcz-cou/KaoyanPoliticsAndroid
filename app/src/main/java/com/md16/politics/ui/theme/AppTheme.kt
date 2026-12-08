package com.md16.politics.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.model.AppThemePreference
import com.md16.politics.model.MasteryLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class AppPalette(
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val accentSoft: Color,
    val gold: Color,
    val goldSoft: Color,
    val border: Color,
    val clozeHiddenBg: Color,
    val clozeRevealedBg: Color,
    val keyRed: Color,
    val keyRedSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val terracotta: Color,
    val terracottaSoft: Color,
    val infoBlue: Color,
    val danger: Color,
    val success: Color,
    val bookMd16Accent: Color,
    val bookXiao4Accent: Color,
    val bookHandbookAccent: Color,
    val bookXiFocusAccent: Color,
    val isDark: Boolean
) {
    companion object {
        fun forPreference(pref: AppThemePreference): AppPalette = when (pref) {
            AppThemePreference.PAPER -> AppPalette(
                background = Color(0xFFF5F0E6),
                surface = Color(0xFFFFFDF8),
                elevatedSurface = Color(0xFFEFE8DA),
                primaryText = Color(0xFF241E1A),
                secondaryText = Color(0xFF6E6257),
                accent = Color(0xFFA8242C),
                accentSoft = Color(0xFFA8242C).copy(alpha = 0.11f),
                gold = Color(0xFFC2841B),
                goldSoft = Color(0xFFC2841B).copy(alpha = 0.14f),
                border = Color(0xFFE2D8C8),
                clozeHiddenBg = Color(0xFFE7DEC9),
                clozeRevealedBg = Color(0xFFFBE8C2),
                keyRed = Color(0xFFC62828),
                keyRedSoft = Color(0xFFC62828).copy(alpha = 0.12f),
                emerald = Color(0xFF1B6B50),
                emeraldSoft = Color(0xFF1B6B50).copy(alpha = 0.12f),
                terracotta = Color(0xFFB8422A),
                terracottaSoft = Color(0xFFB8422A).copy(alpha = 0.12f),
                infoBlue = Color(0xFF24639C),
                danger = Color(0xFFD94141),
                success = Color(0xFF2E8B57),
                bookMd16Accent = Color(0xFF9C1F27),
                bookXiao4Accent = Color(0xFF1B6B50),
                bookHandbookAccent = Color(0xFF1E517B),
                bookXiFocusAccent = Color(0xFF8A3B12),
                isDark = false
            )
            AppThemePreference.LIGHT -> AppPalette(
                background = Color(0xFFF3F4F6),
                surface = Color(0xFFFFFFFF),
                elevatedSurface = Color(0xFFECEEF2),
                primaryText = Color(0xFF1A1C1E),
                secondaryText = Color(0xFF636973),
                accent = Color(0xFFB8262E),
                accentSoft = Color(0xFFB8262E).copy(alpha = 0.10f),
                gold = Color(0xFFC68619),
                goldSoft = Color(0xFFC68619).copy(alpha = 0.13f),
                border = Color(0xFFE2E5EC),
                clozeHiddenBg = Color(0xFFE3E7EF),
                clozeRevealedBg = Color(0xFFFDECC8),
                keyRed = Color(0xFFC62828),
                keyRedSoft = Color(0xFFC62828).copy(alpha = 0.12f),
                emerald = Color(0xFF1B6B50),
                emeraldSoft = Color(0xFF1B6B50).copy(alpha = 0.12f),
                terracotta = Color(0xFFB8422A),
                terracottaSoft = Color(0xFFB8422A).copy(alpha = 0.12f),
                infoBlue = Color(0xFF24639C),
                danger = Color(0xFFD94141),
                success = Color(0xFF2E8B57),
                bookMd16Accent = Color(0xFF9C1F27),
                bookXiao4Accent = Color(0xFF1B6B50),
                bookHandbookAccent = Color(0xFF1E517B),
                bookXiFocusAccent = Color(0xFF8A3B12),
                isDark = false
            )
            AppThemePreference.DARK -> AppPalette(
                background = Color(0xFF121316),
                surface = Color(0xFF1B1D22),
                elevatedSurface = Color(0xFF252830),
                primaryText = Color(0xFFEDEAE4),
                secondaryText = Color(0xFF9B9EA6),
                accent = Color(0xFFE05A62),
                accentSoft = Color(0xFFE05A62).copy(alpha = 0.18f),
                gold = Color(0xFFE3A94B),
                goldSoft = Color(0xFFE3A94B).copy(alpha = 0.18f),
                border = Color(0xFF2E323B),
                clozeHiddenBg = Color(0xFF313540),
                clozeRevealedBg = Color(0xFF4A3A1E),
                keyRed = Color(0xFFFF7575),
                keyRedSoft = Color(0xFFFF7575).copy(alpha = 0.19f),
                emerald = Color(0xFF45C496),
                emeraldSoft = Color(0xFF45C496).copy(alpha = 0.19f),
                terracotta = Color(0xFFF07C5E),
                terracottaSoft = Color(0xFFF07C5E).copy(alpha = 0.19f),
                infoBlue = Color(0xFF5CA6E8),
                danger = Color(0xFFFF7070),
                success = Color(0xFF4ECB82),
                bookMd16Accent = Color(0xFFE05A62),
                bookXiao4Accent = Color(0xFF45C496),
                bookHandbookAccent = Color(0xFF5CA6E8),
                bookXiFocusAccent = Color(0xFFF08A52),
                isDark = true
            )
        }
    }
}

val LocalAppPalette = staticCompositionLocalOf { AppPalette.forPreference(AppThemePreference.PAPER) }

@Composable
fun KaoyanPoliticsTheme(
    preference: AppThemePreference,
    content: @Composable () -> Unit
) {
    val palette = AppPalette.forPreference(preference)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.gold,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.surface,
            onSurface = palette.primaryText,
            surfaceVariant = palette.elevatedSurface,
            onSurfaceVariant = palette.secondaryText,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.gold,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.surface,
            onSurface = palette.primaryText,
            surfaceVariant = palette.elevatedSurface,
            onSurfaceVariant = palette.secondaryText,
            outline = palette.border
        )
    }

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    padding: Dp = 14.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 0.8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = palette.surface,
        border = BorderStroke(borderWidth, borderColor ?: palette.border)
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
    Text(
        text = mastery.title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = if (palette.isDark) 0.20f else 0.13f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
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
            .padding(horizontal = 8.dp, vertical = 2.5.dp)
    )
}

@Composable
fun MasterySelectorDock(
    currentMastery: MasteryLevel,
    onSelect: (MasteryLevel) -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val currentColor = currentMastery.displayColor(palette.isDark)

    Surface(
        color = palette.surface.copy(alpha = 0.98f),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = palette.border, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = currentMastery.iconVector(),
                    contentDescription = null,
                    tint = currentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "掌握状态：${currentMastery.title}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primaryText
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "单选标记 · 再点取消",
                    fontSize = 11.sp,
                    color = palette.secondaryText
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MasteryLevel.selectableLevels.forEach { level ->
                    val isSelected = currentMastery == level
                    val levelColor = level.displayColor(palette.isDark)
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(
                                if (isSelected) level.tintColor
                                else levelColor.copy(alpha = if (palette.isDark) 0.16f else 0.10f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) level.tintColor else levelColor.copy(alpha = 0.40f),
                                shape = shape
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(level)
                            }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Filled.CheckCircle else level.iconVector(),
                            contentDescription = null,
                            tint = if (isSelected) Color.White else levelColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = level.buttonTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else levelColor
                        )
                    }
                }
            }
        }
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
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
    ) {
        if (message != null) {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.84f))
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = message,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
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
        cornerRadius = 15.dp,
        padding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.EditNote,
                contentDescription = null,
                tint = palette.gold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "我的助记口诀 / 批注",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.gold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (note.isEmpty()) "点击添加" else "编辑",
                fontSize = 12.sp,
                color = palette.secondaryText
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = note.ifEmpty { placeholder },
            fontSize = if (note.isEmpty()) 12.5.sp else 14.sp,
            color = if (note.isEmpty()) palette.secondaryText.copy(alpha = 0.8f) else palette.primaryText,
            lineHeight = 20.sp
        )
    }
}

@Composable
fun PrevNextTopicBar(
    prevLabel: String,
    prevTitle: String?,
    onPrevClick: (() -> Unit)?,
    nextLabel: String,
    nextTitle: String?,
    onNextClick: (() -> Unit)?
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (prevTitle != null && onPrevClick != null) {
            EditorialCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 13.dp,
                padding = 11.dp,
                onClick = onPrevClick
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.secondaryText
                    )
                    Column {
                        Text(prevLabel, fontSize = 10.5.sp, color = palette.secondaryText)
                        Text(
                            text = prevTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        if (nextTitle != null && onNextClick != null) {
            EditorialCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 13.dp,
                padding = 11.dp,
                onClick = onNextClick
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(nextLabel, fontSize = 10.5.sp, color = palette.secondaryText)
                        Text(
                            text = nextTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.secondaryText
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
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
        containerColor = palette.surface,
        titleContentColor = palette.primaryText,
        textContentColor = palette.primaryText,
        title = {
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, fontSize = 12.sp, color = palette.secondaryText)
            }
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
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
