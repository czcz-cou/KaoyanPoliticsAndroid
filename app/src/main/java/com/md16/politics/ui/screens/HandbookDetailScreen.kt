package com.md16.politics.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EditNote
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.StudyStore
import com.md16.politics.model.HandbookTopic
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.ReciteMode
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
fun HandbookDetailScreen(
    initialTopic: HandbookTopic,
    studyStore: StudyStore,
    handbookStore: HandbookStore,
    onBack: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val studyState by studyStore.state.collectAsState()
    val handbookState by handbookStore.state.collectAsState()

    var currentTopic by remember(initialTopic.id) { mutableStateOf(initialTopic) }
    var reciteMode by remember { mutableStateOf(ReciteMode.CLOZE) }
    var revealSignal by remember { mutableIntStateOf(0) }
    var hideSignal by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var clozeEditorTarget by remember { mutableStateOf<ClozeEditorTarget?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val currentProgress = handbookStore.progress(currentTopic.id, handbookState)

    fun showToast(msg: String) {
        toastMessage = msg
        scope.launch {
            delay(1800)
            if (toastMessage == msg) toastMessage = null
        }
    }

    LaunchedEffect(currentTopic.id) {
        handbookStore.markVisited(currentTopic.id)
    }

    Scaffold(
        containerColor = palette.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentTopic.shortCode,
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
                        val saved = handbookStore.toggleBookmark(currentTopic.id)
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
                    val next = handbookStore.toggleMastery(currentTopic.id, level)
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
                                text = currentTopic.subjectCategory.fullName,
                                backgroundColor = currentTopic.subjectCategory.badgeColor
                            )
                            if (currentTopic.isKeyTopic) {
                                CapsuleBadge(
                                    text = "红字核心必背",
                                    backgroundColor = Color(0xFFC62828)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "考点 ${currentTopic.number}  ${currentTopic.title}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            lineHeight = 22.sp
                        )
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
                            text = "核心考点精背",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${currentTopic.points.size} 条 · ${currentTopic.characterCount} 字",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                }

                // Points (silent recitation, no audio buttons)
                itemsIndexed(currentTopic.points, key = { idx, pt -> "${currentTopic.id}_${idx}_${pt.stableId}" }) { idx, pt ->
                    val clozeKey = HandbookStore.clozeKey(currentTopic.id, idx)
                    val effectiveKws = handbookStore.effectiveClozeKeywords(
                        key = clozeKey,
                        defaults = pt.clozeKeywords,
                        useOnlyCustom = studyState.settings.useOnlyCustomCloze,
                        snapshot = handbookState
                    )
                    val isCustom = handbookStore.hasCustomCloze(clozeKey, handbookState)
                    ClozeParagraphCard(
                        paragraph = pt.toAnswerParagraph(),
                        mode = reciteMode,
                        fontSizeScale = studyState.settings.fontSizeScale,
                        highlightKeywordsInFullMode = studyState.settings.highlightKeywordsInFullMode,
                        isCurrentlySpoken = false,
                        isRedKeyPoint = pt.isKeyPoint,
                        activeKeywordsOverride = effectiveKws,
                        isCustomizedCloze = isCustom,
                        revealSignal = revealSignal,
                        hideSignal = hideSignal,
                        onEditCloze = {
                            clozeEditorTarget = ClozeEditorTarget(
                                key = clozeKey,
                                title = currentTopic.shortCode,
                                pointLabel = pt.label,
                                text = pt.text,
                                defaultKeywords = pt.clozeKeywords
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
                            text = currentProgress.personalNote.ifEmpty { "记录自己的口诀、易混点或选择题关键字…" },
                            fontSize = if (currentProgress.personalNote.isEmpty()) 12.5.sp else 14.sp,
                            color = if (currentProgress.personalNote.isEmpty()) palette.secondaryText.copy(alpha = 0.8f) else palette.primaryText,
                            lineHeight = 20.sp
                        )
                    }
                }

                // Prev / Next navigation bar
                item {
                    val prev = handbookStore.repository.previousTopic(currentTopic.id)
                    val next = handbookStore.repository.nextTopic(currentTopic.id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (prev != null) {
                            EditorialCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 13.dp,
                                padding = 11.dp,
                                onClick = { currentTopic = prev }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = null,
                                        tint = palette.secondaryText
                                    )
                                    Column {
                                        Text("上一考点", fontSize = 10.5.sp, color = palette.secondaryText)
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
                                onClick = { currentTopic = next }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("下一考点", fontSize = 10.5.sp, color = palette.secondaryText)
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
            subtitle = "${currentTopic.shortCode} · ${currentTopic.title}",
            value = noteDraft,
            onValueChange = { noteDraft = it },
            onDismiss = { showNoteDialog = false },
            onSave = {
                handbookStore.updateNote(currentTopic.id, noteDraft.trim())
                showNoteDialog = false
            }
        )
    }

    val activeEditor = clozeEditorTarget
    if (activeEditor != null) {
        ClozeEditorSheet(
            target = activeEditor,
            initialKeywords = handbookStore.effectiveClozeKeywords(
                key = activeEditor.key,
                defaults = activeEditor.defaultKeywords,
                useOnlyCustom = studyState.settings.useOnlyCustomCloze,
                snapshot = handbookState
            ),
            store = studyStore,
            onSave = { newKws ->
                handbookStore.setCustomClozeKeywords(activeEditor.key, newKws)
                showToast("已保存本段挖空（${newKws.size} 个词）")
            },
            onResetDefault = {
                handbookStore.resetCustomCloze(activeEditor.key)
                showToast("已恢复本段默认挖空")
            },
            onDismiss = { clozeEditorTarget = null }
        )
    }
}
