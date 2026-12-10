package com.md16.politics.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.model.MasteryLevel
import com.md16.politics.ui.theme.AppMotion
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.adaptiveTint

data class QuickJumpItem(
    val id: String,
    val group: String,
    val badgeText: String,
    val badgeSubText: String? = null,
    val badgeColor: Color,
    val title: String,
    val subtitle: String? = null,
    val masteryDots: List<MasteryLevel>,
    val isBookmarked: Boolean = false,
    val isKeyHighlighted: Boolean = false
) {
    val isFullyMastered: Boolean
        get() = masteryDots.isNotEmpty() && masteryDots.all { it == MasteryLevel.MASTERED }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickJumpBottomSheet(
    sheetTitle: String,
    items: List<QuickJumpItem>,
    groups: List<String>,
    currentId: String,
    accentColor: Color,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val listState = rememberLazyListState()

    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var onlyUnmastered by remember { mutableStateOf(false) }

    val currentIndex = remember(items, currentId) {
        items.indexOfFirst { it.id == currentId }
    }

    val filteredItems = remember(items, selectedGroup, onlyUnmastered) {
        items.filter { item ->
            val matchGroup = selectedGroup == null || item.group == selectedGroup
            val matchMastery = !onlyUnmastered || !item.isFullyMastered
            matchGroup && matchMastery
        }
    }

    LaunchedEffect(Unit) {
        if (currentIndex > 0) {
            listState.scrollToItem((currentIndex - 2).coerceAtLeast(0))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.surfaceLow,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = palette.border)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Sheet Title + Position Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sheetTitle,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.primaryText,
                    modifier = Modifier.weight(1f)
                )
                val posLabel = if (currentIndex >= 0) {
                    "第 ${currentIndex + 1} / ${items.size}"
                } else {
                    "共 ${items.size} 题"
                }
                Text(
                    text = posLabel,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (palette.isDark) 0.22f else 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Horizontal group filter chips
            if (groups.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item(key = "group_all") {
                        QuickJumpFilterChip(
                            label = "全部 (${items.size})",
                            selected = selectedGroup == null,
                            accentColor = accentColor,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedGroup = null
                            }
                        )
                    }
                    items(groups, key = { "group_$it" }) { grp ->
                        val count = items.count { it.group == grp }
                        QuickJumpFilterChip(
                            label = "$grp ($count)",
                            selected = selectedGroup == grp,
                            accentColor = accentColor,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedGroup = grp
                            }
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
            }

            // Secondary row: hint + unmastered toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "轻点任意题目直接跳转",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.secondaryText
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onlyUnmastered = !onlyUnmastered
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (onlyUnmastered) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (onlyUnmastered) accentColor else palette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "仅看未熟记",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (onlyUnmastered) FontWeight.Bold else FontWeight.Medium,
                        color = if (onlyUnmastered) accentColor else palette.secondaryText
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = palette.border.copy(alpha = 0.55f), thickness = 0.6.dp)

            if (filteredItems.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = MasteryLevel.MASTERED.displayColor(palette.isDark),
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "当前筛选下已全部熟记",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.secondaryText
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val isCurrent = item.id == currentId
                        QuickJumpRow(
                            item = item,
                            isCurrent = isCurrent,
                            accentColor = accentColor,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item.id)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickJumpFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val bg by animateColorAsState(
        targetValue = if (selected) accentColor else palette.surface,
        animationSpec = AppMotion.colorTween(180),
        label = "qjChipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) {
            if (palette.isDark) Color(0xFF0E1114) else Color.White
        } else {
            palette.secondaryText
        },
        animationSpec = AppMotion.colorTween(180),
        label = "qjChipFg"
    )

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.7.dp,
                color = if (selected) accentColor else palette.border.copy(alpha = 0.7f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickJumpRow(
    item: QuickJumpItem,
    isCurrent: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = AppMotion.snappySpring(),
        label = "qjRowScale"
    )
    val shape = RoundedCornerShape(16.dp)
    val bg = if (isCurrent) {
        accentColor.copy(alpha = if (palette.isDark) 0.16f else 0.09f)
    } else {
        palette.surface
    }
    val border = if (isCurrent) {
        BorderStroke(1.3.dp, accentColor)
    } else {
        BorderStroke(0.5.dp, palette.border.copy(alpha = 0.55f))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        shape = shape,
        color = bg,
        border = border,
        shadowElevation = if (palette.isDark || isCurrent) 0.dp else 0.8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact color badge with explicit tight lineHeight to prevent clipping
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (item.badgeSubText != null) {
                        Text(
                            text = item.badgeSubText,
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = item.badgeText,
                        fontSize = if (item.badgeSubText == null) 15.sp else 14.sp,
                        lineHeight = if (item.badgeSubText == null) 17.sp else 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.subtitle != null) {
                        Text(
                            text = item.subtitle,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = item.badgeColor.adaptiveTint(palette.isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (item.isKeyHighlighted) {
                        Text(
                            text = "必背",
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.keyRed,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.keyRedSoft)
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                    if (isCurrent) {
                        Text(
                            text = "当前",
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (palette.isDark) Color(0xFF0E1114) else Color.White,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accentColor)
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    color = palette.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (item.isBookmarked) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "已收藏",
                        tint = palette.gold,
                        modifier = Modifier.size(14.dp)
                    )
                }

                if (item.masteryDots.size == 1) {
                    val level = item.masteryDots.first()
                    val dotColor = level.displayColor(palette.isDark)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = if (level == MasteryLevel.UNSTARTED) "未标" else level.buttonTitle,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (level == MasteryLevel.UNSTARTED) palette.secondaryText else dotColor
                        )
                    }
                } else if (item.masteryDots.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        item.masteryDots.forEachIndexed { idx, level ->
                            val dotColor = level.displayColor(palette.isDark)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                            ) {
                                Text(
                                    text = "(${idx + 1})",
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.secondaryText
                                )
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
