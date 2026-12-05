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
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PauseCircle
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
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.StudyStore
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.QuestionTopic
import com.md16.politics.model.ReciteMode
import com.md16.politics.ui.components.ClozeEditorSheet
import com.md16.politics.ui.components.ClozeEditorTarget
import com.md16.politics.ui.components.ClozeParagraphCard
import com.md16.politics.ui.components.MindMapCard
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
fun ReciteDetailScreen(
    topic: QuestionTopic,
    initialSubIndex: Int,
    store: StudyStore,
    audioManager: AudioPlaybackManager,
    onBack: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val studyState by store.state.collectAsState()
    val audioState by audioManager.uiState.collectAsState()

    var selectedSubIndex by remember(topic.id) { mutableIntStateOf(initialSubIndex) }
    var reciteMode by remember { mutableStateOf(ReciteMode.CLOZE) }
    var isMindMapExpanded by remember { mutableStateOf(studyState.settings.autoExpandMindMap) }
    var revealSignal by remember { mutableIntStateOf(0) }
    var hideSignal by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var clozeEditorTarget by remember { mutableStateOf<ClozeEditorTarget?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val activeSub = topic.subQuestions.firstOrNull { it.index == selectedSubIndex }
        ?: topic.subQuestions.first()
    val currentProgress = store.progress(activeSub.id, studyState)
    val isSpeakingThis = audioState.currentSubQuestion?.id == activeSub.id && (audioState.isPlaying || audioState.isPaused)

    fun showToast(msg: String) {
        toastMessage = msg
        scope.launch {
            delay(1800)
            if (toastMessage == msg) toastMessage = null
        }
    }

    LaunchedEffect(activeSub.id) {
        store.markVisited(activeSub.id)
    }

    Scaffold(
        containerColor = palette.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "第 ${topic.id} 题",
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
                        when {
                            isSpeakingThis && audioState.isPlaying -> audioManager.pause()
                            isSpeakingThis && audioState.isPaused -> audioManager.resume()
                            else -> audioManager.play(activeSub)
                        }
                    }) {
                        Icon(
                            imageVector = if (isSpeakingThis && audioState.isPlaying) {
                                Icons.Filled.PauseCircle
                            } else {
                                Icons.Filled.Headphones
                            },
                            contentDescription = "磨耳朵朗读",
                            tint = palette.accent
                        )
                    }

                    IconButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val saved = store.toggleBookmark(activeSub.id)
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
                    val next = store.toggleMastery(activeSub.id, level)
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
                                text = topic.subjectCategory.shortName,
                                backgroundColor = topic.subjectCategory.badgeColor
                            )
                            topic.tags.take(3).forEach { tag ->
                                Text(
                                    text = "#$tag",
                                    fontSize = 11.sp,
                                    color = palette.secondaryText,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.elevatedSurface)
                                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "第 ${topic.id} 题  ${topic.title}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Sub-question switcher
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        topic.subQuestions.forEach { sq ->
                            val isSelected = sq.index == selectedSubIndex
                            val prog = store.progress(sq.id, studyState)
                            val shape = RoundedCornerShape(12.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(if (isSelected) palette.accent else palette.surface)
                                    .border(1.dp, if (isSelected) palette.accent else palette.border, shape)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedSubIndex = sq.index
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else prog.mastery.tintColor)
                                )
                                Spacer(Modifier.width(7.dp))
                                Column {
                                    Text(
                                        text = "第（${sq.index}）小问",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else palette.primaryText
                                    )
                                    Text(
                                        text = sq.mindMapTitle,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White.copy(alpha = 0.9f) else palette.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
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

                // Question prompt card
                item {
                    EditorialCard(cornerRadius = 15.dp, padding = 14.dp) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "设问",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = activeSub.question,
                                    fontSize = (15.5f * studyState.settings.fontSizeScale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primaryText,
                                    lineHeight = (23f * studyState.settings.fontSizeScale).sp
                                )
                            }
                        }
                    }
                }

                // Mind map card
                item {
                    MindMapCard(
                        subQuestion = activeSub,
                        isExpanded = isMindMapExpanded,
                        onToggleExpand = { isMindMapExpanded = !isMindMapExpanded }
                    )
                }

                // Section header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "旱区高分答案精背",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${activeSub.characterCount} 字 · ${activeSub.clozeCount} 个采分点",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                }

                // Answer paragraphs
                itemsIndexed(activeSub.paragraphs, key = { idx, p -> "${activeSub.id}_${idx}_${p.stableId}" }) { idx, para ->
                    val isSpokenNow = audioState.currentSubQuestion?.id == activeSub.id &&
                        audioState.isPlaying &&
                        audioState.currentParagraphIndex == idx
                    val clozeKey = StudyStore.clozeKey(activeSub.id, idx)
                    val effectiveKws = store.effectiveClozeKeywords(clozeKey, para.clozeKeywords, studyState)
                    val isCustom = store.hasCustomCloze(clozeKey, studyState)
                    ClozeParagraphCard(
                        paragraph = para,
                        mode = reciteMode,
                        fontSizeScale = studyState.settings.fontSizeScale,
                        highlightKeywordsInFullMode = studyState.settings.highlightKeywordsInFullMode,
                        isCurrentlySpoken = isSpokenNow,
                        activeKeywordsOverride = effectiveKws,
                        isCustomizedCloze = isCustom,
                        revealSignal = revealSignal,
                        hideSignal = hideSignal,
                        onEditCloze = {
                            clozeEditorTarget = ClozeEditorTarget(
                                key = clozeKey,
                                title = activeSub.shortCode,
                                pointLabel = para.pointLabel,
                                text = para.text,
                                defaultKeywords = para.clozeKeywords
                            )
                        },
                        onSpeakParagraph = {
                            audioManager.play(subQuestion = activeSub, startingAtParagraph = idx)
                        }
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
                            text = currentProgress.personalNote.ifEmpty { "记录自己的谐音口诀、答题模板或易错词…" },
                            fontSize = if (currentProgress.personalNote.isEmpty()) 12.5.sp else 14.sp,
                            color = if (currentProgress.personalNote.isEmpty()) palette.secondaryText.copy(alpha = 0.8f) else palette.primaryText,
                            lineHeight = 20.sp
                        )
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
            subtitle = "${activeSub.shortCode} · ${activeSub.mindMapTitle}",
            value = noteDraft,
            onValueChange = { noteDraft = it },
            onDismiss = { showNoteDialog = false },
            onSave = {
                store.updateNote(activeSub.id, noteDraft.trim())
                showNoteDialog = false
            }
        )
    }

    val activeEditor = clozeEditorTarget
    if (activeEditor != null) {
        ClozeEditorSheet(
            target = activeEditor,
            initialKeywords = store.effectiveClozeKeywords(activeEditor.key, activeEditor.defaultKeywords, studyState),
            store = store,
            onSave = { newKws ->
                store.setCustomClozeKeywords(activeEditor.key, newKws)
                showToast("已保存本段挖空（${newKws.size} 个词）")
            },
            onResetDefault = {
                store.resetCustomCloze(activeEditor.key)
                showToast("已恢复本段默认挖空")
            },
            onDismiss = { clozeEditorTarget = null }
        )
    }
}
