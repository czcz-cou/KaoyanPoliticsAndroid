package com.md16.politics.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.StudyStore
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.ReciteMode
import com.md16.politics.model.Xiao4Question
import com.md16.politics.ui.components.ClozeEditorSheet
import com.md16.politics.ui.components.ClozeEditorTarget
import com.md16.politics.ui.components.ClozeParagraphCard
import com.md16.politics.ui.components.ReciteModeToolbar
import com.md16.politics.ui.theme.CapsuleBadge
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.FloatingToast
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.MasterySelectorDock
import com.md16.politics.ui.theme.NoteEditorDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Xiao4DetailScreen(
    initialQuestion: Xiao4Question,
    initialSubIndex: Int,
    studyStore: StudyStore,
    xiao4Store: Xiao4Store,
    onBack: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val studyState by studyStore.state.collectAsState()
    val xiao4State by xiao4Store.state.collectAsState()

    var currentQuestion by remember(initialQuestion.id) { mutableStateOf(initialQuestion) }
    var selectedSubIndex by remember(initialQuestion.id, initialSubIndex) { mutableIntStateOf(initialSubIndex) }
    var reciteMode by remember { mutableStateOf(ReciteMode.CLOZE) }
    var showOutlineCard by remember { mutableStateOf(true) }
    var revealSignal by remember { mutableIntStateOf(0) }
    var hideSignal by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var clozeEditorTarget by remember { mutableStateOf<ClozeEditorTarget?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val currentSub = currentQuestion.subQuestions.firstOrNull { it.index == selectedSubIndex }
        ?: currentQuestion.subQuestions.first()
    val currentProgress = xiao4Store.progress(currentSub.id, xiao4State)
    val emerald = Color(0xFF1B6B50)

    fun showToast(msg: String) {
        toastMessage = msg
        scope.launch {
            delay(1800)
            if (toastMessage == msg) toastMessage = null
        }
    }

    LaunchedEffect(currentSub.id) {
        xiao4Store.markVisited(currentSub.id)
    }

    Scaffold(
        containerColor = palette.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "${currentQuestion.shortCode}(${currentSub.index})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = palette.primaryText
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = palette.primaryText
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val saved = xiao4Store.toggleBookmark(currentSub.id)
                        showToast(if (saved) "已加入收藏夹" else "已取消收藏")
                    }) {
                        Icon(
                            imageVector = if (currentProgress.isBookmarked) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "收藏",
                            tint = if (currentProgress.isBookmarked) palette.gold else palette.secondaryText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = palette.surface)
            )
        },
        bottomBar = {
            MasterySelectorDock(
                currentMastery = currentProgress.mastery,
                onSelect = { level ->
                    val next = xiao4Store.toggleMastery(currentSub.id, level)
                    showToast(if (next == MasteryLevel.UNSTARTED) "已取消掌握标记" else "已标记为「${next.title}」")
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header card
                item {
                    EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CapsuleBadge(
                                text = currentQuestion.setCategory.shortName,
                                backgroundColor = currentQuestion.setCategory.badgeColor
                            )
                            CapsuleBadge(
                                text = currentQuestion.subjectCategory.chipTitle,
                                backgroundColor = currentQuestion.subjectCategory.badgeColor
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = currentQuestion.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Sub-question switcher (1) | (2)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currentQuestion.subQuestions.forEach { sq ->
                            val active = selectedSubIndex == sq.index
                            val prog = xiao4Store.progress(sq.id, xiao4State)
                            val shape = RoundedCornerShape(11.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(if (active) currentQuestion.setCategory.badgeColor else palette.surface)
                                    .border(
                                        0.9.dp,
                                        if (active) currentQuestion.setCategory.badgeColor else palette.border,
                                        shape
                                    )
                                    .clickable { selectedSubIndex = sq.index }
                                    .padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "第 (${sq.index}) 问",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else palette.primaryText
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (active) Color.White else prog.mastery.tintColor)
                                )
                            }
                        }
                    }
                }

                // Question stem card (no reading material)
                item {
                    EditorialCard(cornerRadius = 15.dp, padding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.HelpOutline,
                                contentDescription = null,
                                tint = currentQuestion.setCategory.badgeColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "设问（已去除冗长材料）",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = currentQuestion.setCategory.badgeColor
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = currentSub.question,
                            fontSize = (15.5f * studyState.settings.fontSizeScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                            lineHeight = (23f * studyState.settings.fontSizeScale).sp
                        )
                    }
                }

                // Collapsible Appendix Recitation Outline card
                if (currentSub.outlinePoints.isNotEmpty()) {
                    item {
                        EditorialCard(cornerRadius = 15.dp, padding = 14.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showOutlineCard = !showOutlineCard },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FormatListBulleted,
                                    contentDescription = null,
                                    tint = emerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "附录 · 分析题背诵提纲",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (showOutlineCard) "收起" else "展开",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = emerald
                                )
                                Icon(
                                    imageVector = if (showOutlineCard) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (showOutlineCard) {
                                if (currentSub.outlineTitle.isNotEmpty()) {
                                    Spacer(Modifier.height(9.dp))
                                    Text(
                                        text = currentSub.outlineTitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = emerald,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(emerald.copy(alpha = 0.11f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }

                                Spacer(Modifier.height(9.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    currentSub.outlinePoints.forEachIndexed { idx, bullet ->
                                        Row(verticalAlignment = Alignment.Top) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(emerald),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = bullet,
                                                fontSize = (14.5f * studyState.settings.fontSizeScale).sp,
                                                color = palette.primaryText,
                                                lineHeight = (21.5f * studyState.settings.fontSizeScale).sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Answer note banner
                if (currentSub.answerNote.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(palette.goldSoft.copy(alpha = 0.65f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = palette.gold,
                                modifier = Modifier.padding(top = 2.dp).size(15.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = currentSub.answerNote,
                                fontSize = 12.sp,
                                color = palette.secondaryText,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                // Mode toolbar
                item {
                    ReciteModeToolbar(
                        mode = reciteMode,
                        onModeChange = { reciteMode = it },
                        onRevealAll = { revealSignal += 1 },
                        onHideAll = { hideSignal += 1 }
                    )
                }

                // Section header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "参考答案精背",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${currentSub.paragraphs.size} 段 · ${currentSub.characterCount} 字",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                }

                // Reference answer paragraphs (silent, custom cloze supported)
                itemsIndexed(
                    currentSub.paragraphs,
                    key = { idx, para -> "${currentSub.id}_${idx}_${para.stableId}" }
                ) { idx, para ->
                    val clozeKey = Xiao4Store.clozeKey(currentSub.id, idx)
                    val effectiveKws = xiao4Store.effectiveClozeKeywords(
                        key = clozeKey,
                        defaults = para.clozeKeywords,
                        useOnlyCustom = studyState.settings.useOnlyCustomCloze,
                        snapshot = xiao4State
                    )
                    val isCustom = xiao4Store.hasCustomCloze(clozeKey, xiao4State)

                    ClozeParagraphCard(
                        paragraph = para,
                        mode = reciteMode,
                        fontSizeScale = studyState.settings.fontSizeScale,
                        highlightKeywordsInFullMode = studyState.settings.highlightKeywordsInFullMode,
                        isCurrentlySpoken = false,
                        isRedKeyPoint = false,
                        activeKeywordsOverride = effectiveKws,
                        isCustomizedCloze = isCustom,
                        revealSignal = revealSignal,
                        hideSignal = hideSignal,
                        onEditCloze = {
                            clozeEditorTarget = ClozeEditorTarget(
                                key = clozeKey,
                                title = "${currentQuestion.shortCode}(${currentSub.index})",
                                pointLabel = para.pointLabel,
                                text = para.text,
                                defaultKeywords = para.clozeKeywords
                            )
                        },
                        onSpeakParagraph = null
                    )
                }

                // Personal note card
                item {
                    EditorialCard(
                        cornerRadius = 15.dp,
                        padding = 14.dp,
                        onClick = {
                            noteDraft = currentProgress.personalNote
                            showNoteDialog = true
                        }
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
                                text = if (currentProgress.personalNote.isEmpty()) "点击添加" else "编辑",
                                fontSize = 12.sp,
                                color = palette.secondaryText
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = currentProgress.personalNote.ifEmpty { "记录自己的口诀、万能答题模板或串联关键词…" },
                            fontSize = if (currentProgress.personalNote.isEmpty()) 12.5.sp else 14.sp,
                            color = if (currentProgress.personalNote.isEmpty()) palette.secondaryText.copy(alpha = 0.8f) else palette.primaryText,
                            lineHeight = 20.sp
                        )
                    }
                }

                // Prev / Next question bar
                item {
                    val prev = xiao4Store.repository.previousQuestion(currentQuestion.id)
                    val next = xiao4Store.repository.nextQuestion(currentQuestion.id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (prev != null) {
                            EditorialCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 13.dp,
                                padding = 11.dp,
                                onClick = {
                                    currentQuestion = prev
                                    selectedSubIndex = 1
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = null,
                                        tint = palette.secondaryText
                                    )
                                    Column {
                                        Text("上一大题", fontSize = 10.5.sp, color = palette.secondaryText)
                                        Text(
                                            prev.shortCode,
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

                        if (next != null) {
                            EditorialCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 13.dp,
                                padding = 11.dp,
                                onClick = {
                                    currentQuestion = next
                                    selectedSubIndex = 1
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("下一大题", fontSize = 10.5.sp, color = palette.secondaryText)
                                        Text(
                                            next.shortCode,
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
            }

            FloatingToast(
                message = toastMessage,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (showNoteDialog) {
        NoteEditorDialog(
            title = "助记口诀",
            subtitle = "${currentQuestion.shortCode}(${currentSub.index}) · ${currentQuestion.title}",
            value = noteDraft,
            onValueChange = { noteDraft = it },
            onDismiss = { showNoteDialog = false },
            onSave = {
                xiao4Store.updateNote(currentSub.id, noteDraft.trim())
                showNoteDialog = false
            }
        )
    }

    val activeEditor = clozeEditorTarget
    if (activeEditor != null) {
        ClozeEditorSheet(
            target = activeEditor,
            initialKeywords = xiao4Store.effectiveClozeKeywords(
                key = activeEditor.key,
                defaults = activeEditor.defaultKeywords,
                useOnlyCustom = studyState.settings.useOnlyCustomCloze,
                snapshot = xiao4State
            ),
            store = studyStore,
            onSave = { newKws ->
                xiao4Store.setCustomClozeKeywords(activeEditor.key, newKws)
                showToast("已保存本段挖空（${newKws.size} 个词）")
            },
            onResetDefault = {
                xiao4Store.resetCustomCloze(activeEditor.key)
                showToast("已恢复本段默认挖空")
            },
            onDismiss = { clozeEditorTarget = null }
        )
    }
}
