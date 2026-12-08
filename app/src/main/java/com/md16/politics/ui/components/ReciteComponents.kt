package com.md16.politics.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.audio.AudioUiState
import com.md16.politics.model.AnswerParagraph
import com.md16.politics.model.ReciteMode
import com.md16.politics.model.SubQuestion
import com.md16.politics.ui.theme.AnimatedEqualizerBars
import com.md16.politics.ui.theme.AnimatedLinearProgress
import com.md16.politics.ui.theme.AnimatedSegmentedControl
import com.md16.politics.ui.theme.AppMotion
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.SegmentItem

@Composable
fun ReciteModeToolbar(
    mode: ReciteMode,
    onModeChange: (ReciteMode) -> Unit,
    onRevealAll: () -> Unit,
    onHideAll: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current

    val segments = remember {
        listOf(
            SegmentItem(ReciteMode.FULL, "全文", icon = Icons.Filled.Description),
            SegmentItem(ReciteMode.CLOZE, "挖空", icon = Icons.Filled.VisibilityOff),
            SegmentItem(ReciteMode.OUTLINE, "默背", icon = Icons.AutoMirrored.Filled.FormatListBulleted)
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedSegmentedControl(
            items = segments,
            selected = mode,
            onSelect = onModeChange,
            modifier = Modifier.weight(1f),
            trackColor = palette.surfaceContainer,
            activeThumbColor = palette.surface,
            activeContentColor = palette.primaryText,
            inactiveContentColor = palette.secondaryText,
            cornerRadius = 14.dp,
            height = 40.dp
        )

        AnimatedVisibility(
            visible = mode != ReciteMode.FULL,
            enter = fadeIn(tween(180)) + expandHorizontally(animationSpec = AppMotion.expressiveSpring()),
            exit = fadeOut(tween(140)) + shrinkHorizontally(animationSpec = tween(160))
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRevealAll()
                        }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "全显",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onAccentContainer
                    )
                }

                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                        .border(0.6.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onHideAll()
                        }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "全遮",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
fun MindMapCard(
    subQuestion: SubQuestion,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    var maskDetails by remember(subQuestion.id) { mutableStateOf(false) }
    var revealedIds by remember(subQuestion.id) { mutableStateOf(setOf<String>()) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = AppMotion.expressiveSpring(),
        label = "mindMapChevron"
    )

    EditorialCard(cornerRadius = 20.dp, padding = 15.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.goldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountTree,
                        contentDescription = null,
                        tint = palette.gold,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "速记脑图 · ${subQuestion.shortCode}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.gold
                    )
                    Text(
                        text = subQuestion.mindMapTitle,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "收起脑图" else "展开脑图",
                    tint = palette.secondaryText,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandHorizontally(),
                exit = fadeOut(tween(120)) + shrinkHorizontally()
            ) {
                val maskBg by animateColorAsState(
                    targetValue = if (maskDetails) palette.gold else palette.goldSoft,
                    animationSpec = AppMotion.colorTween(),
                    label = "mindMapMaskBg"
                )
                val maskFg by animateColorAsState(
                    targetValue = if (maskDetails) {
                        if (palette.isDark) Color(0xFF1A1200) else Color.White
                    } else {
                        palette.gold
                    },
                    animationSpec = AppMotion.colorTween(),
                    label = "mindMapMaskFg"
                )
                Row(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(CircleShape)
                        .background(maskBg)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            maskDetails = !maskDetails
                            revealedIds = emptySet()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (maskDetails) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = maskFg,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (maskDetails) "显示" else "考脑图",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = maskFg
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded && subQuestion.mindMap.isNotEmpty(),
            enter = expandVertically(animationSpec = AppMotion.gentleSpring()) + fadeIn(tween(220)),
            exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(140))
        ) {
            Column {
                Spacer(Modifier.height(11.dp))
                HorizontalDivider(color = palette.border.copy(alpha = 0.6f), thickness = 0.6.dp)
                Spacer(Modifier.height(7.dp))

                subQuestion.mindMap.forEachIndexed { index, node ->
                    val isFirst = index == 0
                    val isLast = index == subQuestion.mindMap.lastIndex
                    val isHidden = maskDetails && node.stableId !in revealedIds

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = maskDetails) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                revealedIds = if (node.stableId in revealedIds) {
                                    revealedIds - node.stableId
                                } else {
                                    revealedIds + node.stableId
                                }
                            },
                        verticalAlignment = Alignment.Top
                    ) {
                        val lineColor = palette.gold.copy(alpha = 0.55f)
                        Canvas(
                            modifier = Modifier
                                .width(16.dp)
                                .fillMaxHeight()
                        ) {
                            val midX = 5.dp.toPx()
                            val branchY = 16.dp.toPx()
                            drawLine(
                                color = lineColor,
                                start = Offset(midX, if (isFirst) 8.dp.toPx() else 0f),
                                end = Offset(midX, if (isLast) branchY else size.height),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = lineColor,
                                start = Offset(midX, branchY),
                                end = Offset(size.width, branchY),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = lineColor,
                                radius = 2.8.dp.toPx(),
                                center = Offset(midX, branchY)
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = node.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onAccentContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            AnimatedContent(
                                targetState = isHidden,
                                transitionSpec = {
                                    fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
                                },
                                modifier = Modifier.weight(1f),
                                label = "mindMapNode_${node.stableId}"
                            ) { hiddenNow ->
                                if (hiddenNow) {
                                    Text(
                                        text = "轻点揭晓要点…",
                                        fontSize = 13.sp,
                                        color = palette.secondaryText,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(palette.clozeHiddenBg)
                                            .padding(horizontal = 9.dp, vertical = 2.5.dp)
                                    )
                                } else {
                                    Text(
                                        text = node.detail,
                                        fontSize = 13.5.sp,
                                        color = palette.primaryText,
                                        lineHeight = 20.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class KeywordMatch(
    val start: Int,
    val endExclusive: Int,
    val matchIndex: Int,
    val keyword: String
)

/**
 * Pure cloze-keyword matcher supporting:
 * - Multi-occurrence matching across the full paragraph
 * - Longest-match tie-breaking when two keywords share a start offset
 * - Non-overlapping greedy selection with stable sequential match indices
 */
object ClozeMatcher {
    fun findMatches(text: String, keywords: List<String>): List<KeywordMatch> {
        if (text.isEmpty() || keywords.isEmpty()) return emptyList()
        val raw = mutableListOf<Triple<Int, Int, String>>()
        val uniqueKeywords = keywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        for (kw in uniqueKeywords) {
            var searchFrom = 0
            while (searchFrom < text.length) {
                val found = text.indexOf(kw, startIndex = searchFrom)
                if (found < 0) break
                raw.add(Triple(found, found + kw.length, kw))
                searchFrom = found + kw.length
            }
        }
        raw.sortWith(compareBy<Triple<Int, Int, String>> { it.first }.thenByDescending { it.second - it.first })
        val clean = mutableListOf<KeywordMatch>()
        var lastEnd = 0
        for ((start, end, kw) in raw) {
            if (start >= lastEnd) {
                clean.add(KeywordMatch(start = start, endExclusive = end, matchIndex = clean.size, keyword = kw))
                lastEnd = end
            }
        }
        return clean
    }
}

@Composable
fun ClozeParagraphCard(
    paragraph: AnswerParagraph,
    mode: ReciteMode,
    fontSizeScale: Float,
    highlightKeywordsInFullMode: Boolean,
    isCurrentlySpoken: Boolean,
    isRedKeyPoint: Boolean = false,
    activeKeywordsOverride: List<String>? = null,
    isCustomizedCloze: Boolean = false,
    revealSignal: Int,
    hideSignal: Int,
    onEditCloze: (() -> Unit)? = null,
    onSpeakParagraph: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val effectiveKeywords = activeKeywordsOverride ?: paragraph.clozeKeywords
    val matches = remember(paragraph.stableId, paragraph.text, effectiveKeywords) {
        ClozeMatcher.findMatches(paragraph.text, effectiveKeywords)
    }
    var revealedIndices by remember(paragraph.stableId, mode, matches) { mutableStateOf(setOf<Int>()) }
    var isOutlineExpanded by remember(paragraph.stableId, mode) { mutableStateOf(false) }

    LaunchedEffect(revealSignal) {
        if (revealSignal > 0) {
            revealedIndices = matches.indices.toSet()
            isOutlineExpanded = true
        }
    }
    LaunchedEffect(hideSignal) {
        if (hideSignal > 0) {
            revealedIndices = emptySet()
            isOutlineExpanded = false
        }
    }

    val bodyFontSize = (16.5f * fontSizeScale).sp
    val bodyLineHeight = (27.5f * fontSizeScale).sp
    val keyRed = palette.keyRed

    val animatedBorderColor by animateColorAsState(
        targetValue = if (isCurrentlySpoken) palette.accent else palette.border.copy(alpha = if (palette.isDark) 0.5f else 0.42f),
        animationSpec = AppMotion.colorTween(220),
        label = "paraBorderColor"
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = if (isCurrentlySpoken) 1.6.dp else 0.5.dp,
        animationSpec = AppMotion.snappySpring(),
        label = "paraBorderWidth"
    )

    EditorialCard(
        modifier = modifier.animateContentSize(animationSpec = AppMotion.sizeSpring()),
        cornerRadius = 18.dp,
        padding = 16.dp,
        borderColor = animatedBorderColor,
        borderWidth = animatedBorderWidth
    ) {
        // Minimalist Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isRedKeyPoint && !isCurrentlySpoken) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .clip(CircleShape)
                        .background(keyRed)
                )
                Spacer(Modifier.width(6.dp))
            }

            Text(
                text = paragraph.pointLabel,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    isCurrentlySpoken -> palette.accent
                    isRedKeyPoint -> keyRed
                    else -> palette.secondaryText
                }
            )

            if (isRedKeyPoint && !isCurrentlySpoken) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "必背",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = keyRed,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.keyRedSoft)
                        .padding(horizontal = 6.dp, vertical = 1.5.dp)
                )
            }

            AnimatedVisibility(
                visible = isCurrentlySpoken,
                enter = fadeIn(tween(180)) + expandHorizontally(),
                exit = fadeOut(tween(140)) + shrinkHorizontally()
            ) {
                Row(
                    modifier = Modifier.padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedEqualizerBars(
                        isPlaying = true,
                        tint = palette.accent,
                        barWidth = 2.5.dp,
                        maxHeight = 12.dp
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "朗读中",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            if (mode == ReciteMode.CLOZE && matches.isNotEmpty()) {
                val allRevealed = revealedIndices.size >= matches.size
                val chipBg by animateColorAsState(
                    targetValue = if (allRevealed) palette.accentSoft else palette.surfaceContainer,
                    animationSpec = AppMotion.colorTween(),
                    label = "clozeCountBg"
                )
                val chipFg by animateColorAsState(
                    targetValue = if (allRevealed) palette.onAccentContainer else palette.secondaryText,
                    animationSpec = AppMotion.colorTween(),
                    label = "clozeCountFg"
                )
                Text(
                    text = if (allRevealed) "遮住" else "${revealedIndices.size}/${matches.size}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = chipFg,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(chipBg)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            revealedIndices = if (allRevealed) {
                                emptySet()
                            } else {
                                matches.indices.toSet()
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 4.5.dp)
                )
            }

            if (onEditCloze != null) {
                Spacer(Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isCustomizedCloze) palette.goldSoft else palette.surfaceContainer)
                        .clickable(onClick = onEditCloze)
                        .padding(horizontal = 9.dp, vertical = 4.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.BorderColor,
                        contentDescription = "自定义挖空",
                        tint = if (isCustomizedCloze) palette.gold else palette.secondaryText,
                        modifier = Modifier.size(11.5.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (isCustomizedCloze) "已自定义" else "挖空",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCustomizedCloze) palette.gold else palette.secondaryText
                    )
                }
            }

            if (onSpeakParagraph != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isCurrentlySpoken) palette.accentSoft else palette.surfaceContainer)
                        .clickable(onClick = onSpeakParagraph),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "朗读本段",
                        tint = if (isCurrentlySpoken) palette.accent else palette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(11.dp))

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                fadeIn(tween(190, easing = AppMotion.Standard))
                    .togetherWith(fadeOut(tween(130, easing = AppMotion.Standard)))
            },
            label = "paraMode_${paragraph.stableId}"
        ) { activeMode ->
            when (activeMode) {
                ReciteMode.FULL -> {
                    val fullAnnotated = remember(paragraph.stableId, highlightKeywordsInFullMode, palette, matches) {
                        buildFullAnnotatedText(
                            paragraph.text,
                            if (highlightKeywordsInFullMode) matches else emptyList(),
                            palette
                        )
                    }
                    SelectionContainer {
                        Text(
                            text = fullAnnotated,
                            fontSize = bodyFontSize,
                            lineHeight = bodyLineHeight,
                            color = palette.primaryText
                        )
                    }
                }

                ReciteMode.CLOZE -> {
                    Column {
                        val clozeAnnotated = buildAnnotatedString {
                            val text = paragraph.text
                            var cursor = 0
                            for (m in matches) {
                                if (cursor < m.start) {
                                    withStyle(SpanStyle(color = palette.primaryText)) {
                                        append(text.substring(cursor, m.start))
                                    }
                                }
                                val isRevealed = m.matchIndex in revealedIndices
                                val link = LinkAnnotation.Clickable(
                                    tag = "cloze_${m.matchIndex}",
                                    styles = TextLinkStyles(
                                        style = if (isRevealed) {
                                            SpanStyle(
                                                color = palette.accent,
                                                fontWeight = FontWeight.Bold,
                                                background = palette.clozeRevealedBg
                                            )
                                        } else {
                                            SpanStyle(
                                                color = palette.secondaryText,
                                                fontWeight = FontWeight.SemiBold,
                                                background = palette.clozeHiddenBg
                                            )
                                        }
                                    )
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    revealedIndices = if (m.matchIndex in revealedIndices) {
                                        revealedIndices - m.matchIndex
                                    } else {
                                        revealedIndices + m.matchIndex
                                    }
                                }
                                withLink(link) {
                                    if (isRevealed) {
                                        append(" ${m.keyword} ")
                                    } else {
                                        val blankLen = m.keyword.length.coerceIn(3, 8)
                                        append("〔${"＿".repeat(blankLen)}〕")
                                    }
                                }
                                cursor = m.endExclusive
                            }
                            if (cursor < text.length) {
                                withStyle(SpanStyle(color = palette.primaryText)) {
                                    append(text.substring(cursor))
                                }
                            }
                        }
                        Text(
                            text = clozeAnnotated,
                            fontSize = bodyFontSize,
                            lineHeight = (30f * fontSizeScale).sp
                        )
                        if (matches.isEmpty() && onEditCloze != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .clickable(onClick = onEditCloze)
                                    .padding(horizontal = 11.dp, vertical = 5.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.BorderColor,
                                    contentDescription = null,
                                    tint = palette.onAccentContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "本段未设挖空 · 点此自行划选",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onAccentContainer
                                )
                            }
                        }
                    }
                }

                ReciteMode.OUTLINE -> {
                    AnimatedContent(
                        targetState = isOutlineExpanded,
                        transitionSpec = {
                            fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
                        },
                        label = "outlineExpand_${paragraph.stableId}"
                    ) { expandedNow ->
                        if (expandedNow) {
                            Column {
                                val fullAnnotated = remember(paragraph.stableId, highlightKeywordsInFullMode, palette, matches) {
                                    buildFullAnnotatedText(
                                        paragraph.text,
                                        if (highlightKeywordsInFullMode) matches else emptyList(),
                                        palette
                                    )
                                }
                                SelectionContainer {
                                    Text(
                                        text = fullAnnotated,
                                        fontSize = bodyFontSize,
                                        lineHeight = bodyLineHeight,
                                        color = palette.primaryText
                                    )
                                }
                                Spacer(Modifier.height(9.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.surfaceContainer)
                                        .clickable { isOutlineExpanded = false }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VisibilityOff,
                                        contentDescription = null,
                                        tint = palette.secondaryText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("收起正文继续默背", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.secondaryText)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surfaceContainer)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isOutlineExpanded = true
                                    }
                                    .padding(13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.goldSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QuestionAnswer,
                                        contentDescription = null,
                                        tint = palette.gold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "先凭提纲口述本段要点",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.primaryText
                                    )
                                    Text(
                                        text = "共 ${paragraph.text.length} 字 · 含 ${matches.size} 处挖空词 · 轻点核对",
                                        fontSize = 11.5.sp,
                                        color = palette.secondaryText
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = palette.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildFullAnnotatedText(
    text: String,
    matches: List<KeywordMatch>,
    palette: com.md16.politics.ui.theme.AppPalette
) = buildAnnotatedString {
    var cursor = 0
    for (m in matches) {
        if (cursor < m.start) {
            withStyle(SpanStyle(color = palette.primaryText)) {
                append(text.substring(cursor, m.start))
            }
        }
        withStyle(
            SpanStyle(
                color = palette.accent,
                fontWeight = FontWeight.SemiBold,
                background = palette.goldSoft.copy(alpha = if (palette.isDark) 0.72f else 0.68f)
            )
        ) {
            append(m.keyword)
        }
        cursor = m.endExclusive
    }
    if (cursor < text.length) {
        withStyle(SpanStyle(color = palette.primaryText)) {
            append(text.substring(cursor))
        }
    }
}

/**
 * Material 3 Expressive Floating Media Pill with live equalizer wave,
 * morphing play/pause button, and integrated bottom progress track.
 */
@Composable
fun MiniPlayerBar(
    audioState: AudioUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    if (!audioState.hasActiveSession) return

    val playCorner by animateDpAsState(
        targetValue = if (audioState.isPlaying) 11.dp else 18.dp,
        animationSpec = AppMotion.expressiveSpring(),
        label = "miniPlayCorner"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        shadowElevation = if (palette.isDark) 2.dp else 8.dp,
        border = BorderStroke(0.6.dp, palette.border.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPlayer)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqualizerBars(
                        isPlaying = audioState.isPlaying,
                        tint = palette.accent,
                        barWidth = 3.dp,
                        maxHeight = 15.dp
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = audioState.activeMiniTitle,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = audioState.activeMiniSubtitle.ifEmpty {
                            audioState.activeVoice?.displayName ?: "离线女声"
                        },
                        fontSize = 11.5.sp,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(playCorner))
                        .background(palette.accent)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (audioState.isPlaying) "暂停" else "播放",
                        tint = palette.onAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.width(4.dp))

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "下一问",
                        tint = palette.primaryText,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onStop),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "关闭",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            AnimatedLinearProgress(
                progress = audioState.progressFraction,
                height = 2.8.dp,
                trackColor = palette.surfaceContainer,
                fillColor = palette.accent,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            Spacer(Modifier.height(3.dp))
        }
    }
}
