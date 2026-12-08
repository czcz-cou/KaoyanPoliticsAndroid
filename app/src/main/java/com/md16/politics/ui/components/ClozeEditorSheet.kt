package com.md16.politics.ui.components

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.md16.politics.data.StudyStore
import com.md16.politics.ui.theme.AppMotion
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette

data class ClozeEditorTarget(
    val key: String,
    val title: String,
    val pointLabel: String,
    val text: String,
    val defaultKeywords: List<String>
)

private data class ClozeRenderSignature(
    val text: String,
    val keywords: List<String>,
    val primaryArgb: Int,
    val accentArgb: Int,
    val highlightBgArgb: Int,
    val fontSizeSp: Float
)

private class SelectableClozeTextView(context: Context) : TextView(context) {
    var onSelectionChangedListener: ((Int, Int) -> Unit)? = null

    init {
        setTextIsSelectable(true)
        setLineSpacing(10f, 1.15f)
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        onSelectionChangedListener?.invoke(selStart, selEnd)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClozeEditorSheet(
    target: ClozeEditorTarget,
    initialKeywords: List<String>,
    store: StudyStore,
    onSave: (List<String>) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val studyState by store.state.collectAsState()

    var keywords by remember(target.key) { mutableStateOf(initialKeywords) }
    var didResetToDefault by remember(target.key) { mutableStateOf(false) }
    var selectedSubstring by remember(target.key) { mutableStateOf("") }
    var manualInput by remember(target.key) { mutableStateOf("") }
    var feedbackMessage by remember(target.key) { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember(target.key) { mutableStateOf(false) }

    val trimmedSelected = selectedSubstring.trim()
    val isSelectedAlreadyClozed = trimmedSelected.isNotEmpty() && keywords.contains(trimmedSelected)

    fun addKeyword(candidate: String) {
        val trimmed = candidate.trim()
        if (trimmed.isEmpty()) return
        if (!target.text.contains(trimmed)) {
            feedbackMessage = "「$trimmed」未出现在本段原文中，请直接从原文选取或核对字词。"
            isErrorFeedback = true
            return
        }
        if (keywords.contains(trimmed)) {
            feedbackMessage = "「$trimmed」已经在挖空列表中了。"
            isErrorFeedback = false
            return
        }
        keywords = keywords + trimmed
        didResetToDefault = false
        feedbackMessage = "已添加挖空「$trimmed」"
        isErrorFeedback = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surfaceLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sheet Header
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "自定义挖空",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.primaryText,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "保存",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onAccent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable {
                            if (didResetToDefault) {
                                onResetDefault()
                            } else {
                                onSave(keywords)
                            }
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }

            // Instruction Card
            EditorialCard(cornerRadius = 14.dp, padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.goldSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.BorderColor, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${target.title} · ${target.pointLabel}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "长按下方原文拖动选中任意文字即可设为挖空；也可点击下方词块 × 删除挖空。",
                            fontSize = 11.5.sp,
                            color = palette.secondaryText,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Selectable Original Text Card
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "原文划选区（高亮部分为当前挖空）",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    Spacer(Modifier.weight(1f))
                    Text("${target.text.length} 字", fontSize = 11.sp, color = palette.secondaryText)
                }

                Spacer(Modifier.height(8.dp))

                val primaryArgb = palette.primaryText.toArgb()
                val accentArgb = palette.accent.toArgb()
                val highlightBgArgb = palette.clozeRevealedBg.toArgb()
                val fontSizeSp = 16.5f * studyState.settings.fontSizeScale

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.elevatedSurface.copy(alpha = 0.55f))
                        .border(0.8.dp, palette.border, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxWidth(),
                        factory = { ctx ->
                            SelectableClozeTextView(ctx).apply {
                                setTextColor(primaryArgb)
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                                onSelectionChangedListener = { start, end ->
                                    val lo = minOf(start, end)
                                    val hi = maxOf(start, end)
                                    selectedSubstring = if (lo >= 0 && hi > lo && hi <= target.text.length) {
                                        target.text.substring(lo, hi).trim()
                                    } else {
                                        ""
                                    }
                                }
                            }
                        },
                        update = { tv ->
                            val sig = ClozeRenderSignature(
                                text = target.text,
                                keywords = keywords,
                                primaryArgb = primaryArgb,
                                accentArgb = accentArgb,
                                highlightBgArgb = highlightBgArgb,
                                fontSizeSp = fontSizeSp
                            )
                            if (tv.tag == sig) return@AndroidView
                            tv.tag = sig
                            tv.setTextColor(primaryArgb)
                            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                            val spannable = SpannableString(target.text)
                            val matches = ClozeMatcher.findMatches(target.text, keywords)
                            for (m in matches) {
                                spannable.setSpan(ForegroundColorSpan(accentArgb), m.start, m.endExclusive, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                spannable.setSpan(BackgroundColorSpan(highlightBgArgb), m.start, m.endExclusive, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                spannable.setSpan(StyleSpan(Typeface.BOLD), m.start, m.endExclusive, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            tv.setText(spannable, TextView.BufferType.SPANNABLE)
                        }
                    )
                }
            }

            // Selection Action Button
            val actionBg by animateColorAsState(
                targetValue = when {
                    trimmedSelected.isEmpty() -> palette.surfaceContainer
                    isSelectedAlreadyClozed -> palette.danger
                    else -> palette.accent
                },
                animationSpec = AppMotion.colorTween(),
                label = "clozeActionBg"
            )
            val actionFg by animateColorAsState(
                targetValue = when {
                    trimmedSelected.isEmpty() -> palette.secondaryText
                    isSelectedAlreadyClozed -> Color.White
                    else -> palette.onAccent
                },
                animationSpec = AppMotion.colorTween(),
                label = "clozeActionFg"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(actionBg)
                    .clickable(enabled = trimmedSelected.isNotEmpty()) {
                        if (isSelectedAlreadyClozed) {
                            keywords = keywords.filterNot { it == trimmedSelected }
                            didResetToDefault = false
                            feedbackMessage = "已取消挖空「$trimmedSelected」"
                            isErrorFeedback = false
                        } else {
                            addKeyword(trimmedSelected)
                        }
                    }
                    .padding(vertical = 12.dp, horizontal = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when {
                        trimmedSelected.isEmpty() -> Icons.Filled.TouchApp
                        isSelectedAlreadyClozed -> Icons.Filled.RemoveCircle
                        else -> Icons.Filled.AddCircle
                    },
                    contentDescription = null,
                    tint = actionFg,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        trimmedSelected.isEmpty() -> "请先在上方长按划选要挖空的文字"
                        isSelectedAlreadyClozed -> "取消挖空「${trimmedSelected.take(16)}」"
                        else -> "设为挖空「${trimmedSelected.take(16)}」"
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = actionFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(
                visible = feedbackMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                feedbackMessage?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isErrorFeedback) palette.danger else palette.success
                    )
                }
            }

            // Manual Add Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = { manualInput = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("也可手动输入本段中的词组…", fontSize = 12.5.sp, color = palette.secondaryText) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.primaryText,
                        unfocusedTextColor = palette.primaryText,
                        cursorColor = palette.accent
                    )
                )
                val canAdd = manualInput.trim().isNotEmpty()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (canAdd) palette.accent else palette.secondaryText.copy(alpha = 0.4f))
                        .clickable(enabled = canAdd) {
                            addKeyword(manualInput)
                            manualInput = ""
                        }
                        .padding(horizontal = 15.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("添加", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            // Active Keywords Chip Card
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "本段已设挖空（${keywords.size} 个）",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    Spacer(Modifier.weight(1f))
                    if (keywords.isNotEmpty()) {
                        Text(
                            text = "清空本段",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.danger,
                            modifier = Modifier
                                .clickable {
                                    keywords = emptyList()
                                    didResetToDefault = false
                                    feedbackMessage = "已清空本段挖空（点右上角保存生效）"
                                    isErrorFeedback = false
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    if (target.defaultKeywords.isNotEmpty()) {
                        Text(
                            text = "恢复默认",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            modifier = Modifier
                                .clickable {
                                    keywords = target.defaultKeywords
                                    didResetToDefault = true
                                    feedbackMessage = "已恢复本段系统默认挖空（点右上角保存生效）"
                                    isErrorFeedback = false
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (keywords.isEmpty()) {
                    Text(
                        text = "本段当前未设置任何挖空词，背诵时将显示完整原文。",
                        fontSize = 12.sp,
                        color = palette.secondaryText
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        keywords.forEach { kw ->
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = kw,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent
                                )
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.Filled.Cancel,
                                    contentDescription = "移除",
                                    tint = palette.accent.copy(alpha = 0.75f),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable {
                                            keywords = keywords.filterNot { it == kw }
                                            didResetToDefault = false
                                        }
                                )
                            }
                        }
                    }
                }
            }

            // Global Custom-Only Toggle Card
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "全局仅用我的自定义挖空",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText
                        )
                        Text(
                            text = "开启后关闭系统默认高亮与默认挖空，仅遮罩你自己亲手设定的词。",
                            fontSize = 11.5.sp,
                            color = palette.secondaryText,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = studyState.settings.useOnlyCustomCloze,
                        onCheckedChange = { checked ->
                            store.updateSettings { it.copy(useOnlyCustomCloze = checked) }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
                    )
                }
            }
        }
    }
}
