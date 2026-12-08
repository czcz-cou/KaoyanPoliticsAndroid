package com.md16.politics.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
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
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.FloatingToast
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.MasterySelectorDock
import com.md16.politics.ui.theme.NoteEditorDialog
import com.md16.politics.ui.theme.PersonalNoteCard
import com.md16.politics.ui.theme.PrevNextTopicBar
import com.md16.politics.ui.theme.rememberToastController

private enum class Xiao4ContentTab(val label: String) {
    APPENDIX("附录速背"),
    FULL_ANSWER("完整答案")
}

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
    val toast = rememberToastController()
    val listState = rememberLazyListState()

    val studyState by studyStore.state.collectAsState()
    val xiao4State by xiao4Store.state.collectAsState()

    var currentQuestion by remember(initialQuestion.id) { mutableStateOf(initialQuestion) }
    var selectedSubIndex by remember(initialQuestion.id, initialSubIndex) { mutableIntStateOf(initialSubIndex) }
    var contentTab by remember { mutableStateOf(Xiao4ContentTab.APPENDIX) }
    var reciteMode by remember { mutableStateOf(ReciteMode.CLOZE) }
    var revealSignal by remember { mutableIntStateOf(0) }
    var hideSignal by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var clozeEditorTarget by remember { mutableStateOf<ClozeEditorTarget?>(null) }

    val currentSub = currentQuestion.subQuestions.firstOrNull { it.index == selectedSubIndex }
        ?: currentQuestion.subQuestions.firstOrNull()
        ?: return
    val outlineParagraphs = remember(currentSub.id) { currentSub.outlineParagraphs }
    val hasAppendix = outlineParagraphs.isNotEmpty()
    val activeTab = if (hasAppendix) contentTab else Xiao4ContentTab.FULL_ANSWER
    val currentProgress = xiao4Store.progress(currentSub.id, xiao4State)
    val emerald = palette.emerald

    LaunchedEffect(currentSub.id) {
        xiao4Store.markVisited(currentSub.id)
    }

    LaunchedEffect(currentQuestion.id, selectedSubIndex) {
        listState.scrollToItem(0)
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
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
                        toast.show(if (saved) "已加入收藏夹" else "已取消收藏")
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
                    toast.show(if (next == MasteryLevel.UNSTARTED) "已取消掌握标记" else "已标记为「${next.title}」")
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
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Unified Question Hero Card (Replaces 3 stacked boxes)
                item {
                    EditorialCard(cornerRadius = 16.dp, padding = 15.dp) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentQuestion.setCategory.shortName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = emerald,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.emeraldSoft)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            Text(
                                text = currentQuestion.subjectCategory.chipTitle,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.secondaryText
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

                        if (currentQuestion.subQuestions.size > 1) {
                            Spacer(Modifier.height(11.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.elevatedSurface)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                currentQuestion.subQuestions.forEach { sq ->
                                    val active = selectedSubIndex == sq.index
                                    val prog = xiao4Store.progress(sq.id, xiao4State)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.5.dp))
                                            .background(if (active) palette.surface else Color.Transparent)
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedSubIndex = sq.index
                                            }
                                            .padding(vertical = 7.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.5.dp)
                                                .clip(CircleShape)
                                                .background(prog.mastery.displayColor(palette.isDark))
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "第 (${sq.index}) 问",
                                            fontSize = 12.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) palette.primaryText else palette.secondaryText
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(11.dp))
                        HorizontalDivider(color = palette.border.copy(alpha = 0.65f), thickness = 0.7.dp)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(emerald)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = currentSub.question,
                                fontSize = (15f * studyState.settings.fontSizeScale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primaryText,
                                lineHeight = (22.5f * studyState.settings.fontSizeScale).sp
                            )
                        }
                    }
                }

                // Content Source Switcher: Appendix Fast-Recite (Default) | Full Reference Answer
                if (hasAppendix) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Xiao4ContentTab.entries.forEach { tab ->
                                val active = activeTab == tab
                                val countLabel = if (tab == Xiao4ContentTab.APPENDIX) {
                                    "${outlineParagraphs.size}条"
                                } else {
                                    "${currentSub.paragraphs.size}段"
                                }
                                val shape = RoundedCornerShape(11.dp)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(shape)
                                        .background(if (active) Color(0xFF1B6B50) else palette.surface)
                                        .border(
                                            0.7.dp,
                                            if (active) Color(0xFF1B6B50) else palette.border.copy(alpha = 0.75f),
                                            shape
                                        )
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            contentTab = tab
                                        }
                                        .padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (tab == Xiao4ContentTab.APPENDIX) Icons.Filled.Bolt else Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = if (active) Color.White else palette.secondaryText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = tab.label,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else palette.secondaryText
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = countLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White.copy(alpha = 0.88f) else palette.secondaryText.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact Single-Row Mode Toolbar
                item {
                    ReciteModeToolbar(
                        mode = reciteMode,
                        onModeChange = { reciteMode = it },
                        onRevealAll = { revealSignal += 1 },
                        onHideAll = { hideSignal += 1 }
                    )
                }

                if (activeTab == Xiao4ContentTab.APPENDIX) {
                    // Compact outline theme & memory hint strip
                    if (currentSub.outlineTitle.isNotEmpty() || currentSub.answerNote.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.emeraldSoft.copy(alpha = 0.7f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (currentSub.outlineTitle.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Filled.Bookmark,
                                            contentDescription = null,
                                            tint = emerald,
                                            modifier = Modifier.padding(top = 2.dp).size(13.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = currentSub.outlineTitle,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = emerald,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                                if (currentSub.answerNote.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Filled.Lightbulb,
                                            contentDescription = null,
                                            tint = palette.gold,
                                            modifier = Modifier.padding(top = 2.dp).size(13.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = currentSub.answerNote,
                                            fontSize = 12.sp,
                                            color = palette.secondaryText,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Appendix section header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "附录提纲精背",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.secondaryText
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${outlineParagraphs.size} 条 · ${currentSub.outlineCharacterCount} 字",
                                fontSize = 11.5.sp,
                                color = palette.secondaryText
                            )
                        }
                    }

                    // Appendix Cloze Cards (default + custom cloze!)
                    itemsIndexed(
                        outlineParagraphs,
                        key = { idx, para -> "outline_${currentSub.id}_${idx}_${para.stableId}" }
                    ) { idx, para ->
                        val clozeKey = Xiao4Store.outlineClozeKey(currentSub.id, idx)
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
                                    title = "${currentQuestion.shortCode}(${currentSub.index}) · 附录",
                                    pointLabel = para.pointLabel,
                                    text = para.text,
                                    defaultKeywords = para.clozeKeywords
                                )
                            },
                            onSpeakParagraph = null
                        )
                    }
                } else {
                    if (currentSub.answerNote.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.goldSoft.copy(alpha = 0.6f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lightbulb,
                                    contentDescription = null,
                                    tint = palette.gold,
                                    modifier = Modifier.padding(top = 2.dp).size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = currentSub.answerNote,
                                    fontSize = 12.sp,
                                    color = palette.secondaryText,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    // Full Reference Answer Section header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "完整参考答案",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.secondaryText
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${currentSub.paragraphs.size} 段 · ${currentSub.characterCount} 字",
                                fontSize = 11.5.sp,
                                color = palette.secondaryText
                            )
                        }
                    }

                    // Reference answer paragraphs
                    itemsIndexed(
                        currentSub.paragraphs,
                        key = { idx, para -> "ans_${currentSub.id}_${idx}_${para.stableId}" }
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
                }

                // Personal note card
                item {
                    PersonalNoteCard(
                        note = currentProgress.personalNote,
                        placeholder = "记录自己的口诀、万能答题模板或串联关键词…",
                        onClick = {
                            noteDraft = currentProgress.personalNote
                            showNoteDialog = true
                        }
                    )
                }

                // Prev / Next question bar
                item {
                    val prev = xiao4Store.repository.previousQuestion(currentQuestion.id)
                    val next = xiao4Store.repository.nextQuestion(currentQuestion.id)
                    PrevNextTopicBar(
                        prevLabel = "上一大题",
                        prevTitle = prev?.shortCode,
                        onPrevClick = prev?.let { target ->
                            {
                                currentQuestion = target
                                selectedSubIndex = target.subQuestions.firstOrNull()?.index ?: 1
                            }
                        },
                        nextLabel = "下一大题",
                        nextTitle = next?.shortCode,
                        onNextClick = next?.let { target ->
                            {
                                currentQuestion = target
                                selectedSubIndex = target.subQuestions.firstOrNull()?.index ?: 1
                            }
                        }
                    )
                }
            }

            FloatingToast(
                message = toast.message,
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
                toast.show("已保存本段挖空（${newKws.size} 个词）")
            },
            onResetDefault = {
                xiao4Store.resetCustomCloze(activeEditor.key)
                toast.show("已恢复本段默认挖空")
            },
            onDismiss = { clozeEditorTarget = null }
        )
    }
}
