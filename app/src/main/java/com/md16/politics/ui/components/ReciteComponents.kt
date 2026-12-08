package com.md16.politics.ui.components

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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette

@Composable
fun ReciteModeToolbar(
    mode: ReciteMode,
    onModeChange: (ReciteMode) -> Unit,
    onRevealAll: () -> Unit,
    onHideAll: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            ReciteMode.entries.forEach { item ->
                val active = mode == item
                val shape = RoundedCornerShape(10.dp)
                val icon = when (item) {
                    ReciteMode.FULL -> Icons.Filled.Description
                    ReciteMode.CLOZE -> Icons.Filled.VisibilityOff
                    ReciteMode.OUTLINE -> Icons.AutoMirrored.Filled.FormatListBulleted
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (active) palette.accent else palette.surface)
                        .border(0.8.dp, if (active) palette.accent else palette.border, shape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onModeChange(item)
                        }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) Color.White else palette.secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = item.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) Color.White else palette.secondaryText
                    )
                }
            }
        }

        if (mode != ReciteMode.FULL) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.accentSoft)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRevealAll()
                        }
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("全部揭晓", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.surface)
                        .border(0.8.dp, palette.border, RoundedCornerShape(9.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onHideAll()
                        }
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("全部遮住", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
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

    EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.goldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountTree,
                        contentDescription = null,
                        tint = palette.gold,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "速记脑图 · ${subQuestion.shortCode}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.gold
                    )
                    Text(
                        text = subQuestion.mindMapTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (isExpanded) {
                Spacer(Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (maskDetails) palette.gold else palette.goldSoft)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            maskDetails = !maskDetails
                            revealedIds = emptySet()
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (maskDetails) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = if (maskDetails) Color.White else palette.gold,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (maskDetails) "显示" else "考脑图",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (maskDetails) Color.White else palette.gold
                    )
                }
            }
        }

        if (isExpanded && subQuestion.mindMap.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = palette.border, thickness = 0.8.dp)
            Spacer(Modifier.height(6.dp))

            subQuestion.mindMap.forEachIndexed { index, node ->
                val isFirst = index == 0
                val isLast = index == subQuestion.mindMap.lastIndex
                val isHidden = maskDetails && node.stableId !in revealedIds

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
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
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = lineColor,
                            start = Offset(midX, branchY),
                            end = Offset(size.width, branchY),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = lineColor,
                            radius = 2.6.dp.toPx(),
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
                            color = palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.accentSoft)
                                .padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        if (isHidden) {
                            Text(
                                text = "点击揭晓要点…",
                                fontSize = 13.sp,
                                color = palette.secondaryText,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.clozeHiddenBg)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        } else {
                            Text(
                                text = node.detail,
                                fontSize = 13.5.sp,
                                color = palette.primaryText,
                                lineHeight = 20.sp,
                                modifier = Modifier.weight(1f)
                            )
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
    onSpeakParagraph: (() -> Unit)? = null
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
    val bodyLineHeight = (27f * fontSizeScale).sp
    val keyRed = palette.keyRed

    EditorialCard(
        cornerRadius = 15.dp,
        padding = 14.dp,
        borderColor = if (isCurrentlySpoken) palette.accent else palette.border,
        borderWidth = if (isCurrentlySpoken) 1.6.dp else 0.8.dp
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = paragraph.pointLabel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrentlySpoken || isRedKeyPoint) Color.White else palette.accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        when {
                            isCurrentlySpoken -> palette.accent
                            isRedKeyPoint -> Color(0xFFC62828)
                            else -> palette.accentSoft
                        }
                    )
                    .padding(horizontal = 9.dp, vertical = 3.5.dp)
            )

            if (isRedKeyPoint && !isCurrentlySpoken) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "必背",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = keyRed,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.keyRedSoft)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (isCurrentlySpoken) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "正在朗读",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent
                )
            }

            Spacer(Modifier.weight(1f))

            if (mode == ReciteMode.CLOZE && matches.isNotEmpty()) {
                val allRevealed = revealedIndices.size >= matches.size
                Text(
                    text = if (allRevealed) "重新遮住" else "揭晓(${revealedIndices.size}/${matches.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.secondaryText,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.elevatedSurface)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            revealedIndices = if (allRevealed) {
                                emptySet()
                            } else {
                                matches.indices.toSet()
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (onEditCloze != null) {
                Spacer(Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isCustomizedCloze) palette.goldSoft else palette.accentSoft)
                        .clickable(onClick = onEditCloze)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.BorderColor,
                        contentDescription = "自定义挖空",
                        tint = if (isCustomizedCloze) palette.gold else palette.accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (isCustomizedCloze) "已自定义" else "设挖空",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCustomizedCloze) palette.gold else palette.accent
                    )
                }
            }

            if (onSpeakParagraph != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isCurrentlySpoken) palette.accentSoft else palette.elevatedSurface)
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

        Spacer(Modifier.height(10.dp))

        when (mode) {
            ReciteMode.FULL -> {
                val fullAnnotated = remember(paragraph.stableId, highlightKeywordsInFullMode, palette, matches) {
                    buildFullAnnotatedText(paragraph.text, if (highlightKeywordsInFullMode) matches else emptyList(), palette)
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
                                        fontWeight = FontWeight.SemiBold,
                                        background = palette.clozeRevealedBg
                                    )
                                } else {
                                    SpanStyle(
                                        color = palette.secondaryText,
                                        fontWeight = FontWeight.Medium,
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
                    lineHeight = (29f * fontSizeScale).sp
                )
                Spacer(Modifier.height(6.dp))
                if (matches.isEmpty()) {
                    if (onEditCloze != null) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.accentSoft)
                                .clickable(onClick = onEditCloze)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.BorderColor, contentDescription = null, tint = palette.accent, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "本段尚未设置挖空 · 点此自行划选挖空词",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }
                    }
                } else {
                    Text(
                        text = "轻点任意遮罩词块即可单独显隐，点击右上角「设挖空」可自由修改",
                        fontSize = 11.sp,
                        color = palette.secondaryText.copy(alpha = 0.8f)
                    )
                }
            }

            ReciteMode.OUTLINE -> {
                if (isOutlineExpanded) {
                    val fullAnnotated = remember(paragraph.stableId, highlightKeywordsInFullMode, palette, matches) {
                        buildFullAnnotatedText(paragraph.text, if (highlightKeywordsInFullMode) matches else emptyList(), palette)
                    }
                    SelectionContainer {
                        Text(
                            text = fullAnnotated,
                            fontSize = bodyFontSize,
                            lineHeight = bodyLineHeight,
                            color = palette.primaryText
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isOutlineExpanded = false }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("收起正文继续默背", fontSize = 12.sp, color = palette.secondaryText)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.elevatedSurface.copy(alpha = 0.75f))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isOutlineExpanded = true
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QuestionAnswer,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "尝试先根据提纲口述本段要点",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.primaryText
                            )
                            Text(
                                text = "共 ${paragraph.text.length} 字 · 含 ${matches.size} 处挖空词，轻点核对原文",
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
                background = palette.goldSoft.copy(alpha = 0.65f)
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
    if (!audioState.hasActiveSession) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface.copy(alpha = 0.98f),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenPlayer),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Filled.GraphicEq else Icons.Filled.Headphones,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = audioState.activeMiniTitle,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = audioState.activeMiniSubtitle,
                        fontSize = 11.sp,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "播放/暂停",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(palette.elevatedSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "下一问",
                        tint = palette.primaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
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
    }
}
