package com.md16.politics.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PauseCircle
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.StudyStore
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.QuestionTopic
import com.md16.politics.model.ReciteMode
import com.md16.politics.model.StudyBook
import com.md16.politics.model.SubjectCategory
import com.md16.politics.ui.components.ClozeEditorSheet
import com.md16.politics.ui.components.ClozeEditorTarget
import com.md16.politics.ui.components.ClozeParagraphCard
import com.md16.politics.ui.components.MindMapCard
import com.md16.politics.ui.components.QuickJumpBottomSheet
import com.md16.politics.ui.components.QuickJumpItem
import com.md16.politics.ui.components.ReciteModeToolbar
import com.md16.politics.ui.theme.AnimatedBookmarkButton
import com.md16.politics.ui.theme.AnimatedSegmentedControl
import com.md16.politics.ui.theme.AppMotion
import com.md16.politics.ui.theme.DetailTitleJumpTrigger
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.FloatingToast
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.MasterySelectorDock
import com.md16.politics.ui.theme.NoteEditorDialog
import com.md16.politics.ui.theme.PersonalNoteCard
import com.md16.politics.ui.theme.SegmentItem
import com.md16.politics.ui.theme.rememberToastController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReciteDetailScreen(
    initialTopic: QuestionTopic,
    initialSubIndex: Int,
    store: StudyStore,
    audioManager: AudioPlaybackManager,
    onBack: () -> Unit
) {
    val palette = LocalAppPalette.current
    val toast = rememberToastController()
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val studyState by store.state.collectAsState()
    val audioState by audioManager.uiState.collectAsState()

    var currentTopic by remember(initialTopic.id) { mutableStateOf(initialTopic) }
    var selectedSubIndex by remember(initialTopic.id, initialSubIndex) { mutableIntStateOf(initialSubIndex) }
    var reciteMode by remember { mutableStateOf(ReciteMode.CLOZE) }
    var isMindMapExpanded by remember { mutableStateOf(studyState.settings.autoExpandMindMap) }
    var revealSignal by remember { mutableIntStateOf(0) }
    var hideSignal by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var showQuickJump by remember { mutableStateOf(false) }
    var clozeEditorTarget by remember { mutableStateOf<ClozeEditorTarget?>(null) }

    val activeSub = currentTopic.subQuestions.firstOrNull { it.index == selectedSubIndex }
        ?: currentTopic.subQuestions.firstOrNull()
        ?: return
    val currentProgress = store.progress(activeSub.id, studyState)
    val prevTopic = remember(currentTopic.id) { store.repository.previousTopic(currentTopic.id) }
    val nextTopic = remember(currentTopic.id) { store.repository.nextTopic(currentTopic.id) }
    val isSpeakingThis = audioManager.isCurrentTrack(StudyBook.MD16, activeSub.id, audioState)
    val isActivePlayingThis = isSpeakingThis && (audioState.isPlaying || audioState.isSynthesizingOnline)

    LaunchedEffect(activeSub.id) {
        store.markVisited(activeSub.id)
    }

    LaunchedEffect(currentTopic.id, selectedSubIndex) {
        listState.scrollToItem(0)
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    DetailTitleJumpTrigger(
                        title = "第 ${currentTopic.id} 题",
                        onClick = { showQuickJump = true }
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
                            isActivePlayingThis -> audioManager.pause()
                            isSpeakingThis && audioState.isPaused -> audioManager.resume()
                            else -> audioManager.play(activeSub)
                        }
                    }) {
                        AnimatedContent(
                            targetState = isActivePlayingThis,
                            transitionSpec = {
                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.78f))
                                    .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.78f))
                            },
                            label = "detailAudioBtn"
                        ) { playingNow ->
                            Icon(
                                imageVector = if (playingNow) Icons.Filled.PauseCircle else Icons.Filled.Headphones,
                                contentDescription = "磨耳朵朗读",
                                tint = palette.accent
                            )
                        }
                    }

                    AnimatedBookmarkButton(
                        isBookmarked = currentProgress.isBookmarked,
                        onToggle = {
                            val saved = store.toggleBookmark(activeSub.id)
                            toast.show(if (saved) "已加入收藏夹" else "已取消收藏")
                        }
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.background,
                    scrolledContainerColor = palette.surfaceContainer
                )
            )
        },
        bottomBar = {
            MasterySelectorDock(
                currentMastery = currentProgress.mastery,
                hasPrev = prevTopic != null,
                hasNext = nextTopic != null,
                onPrev = {
                    prevTopic?.let { target ->
                        currentTopic = target
                        selectedSubIndex = target.subQuestions.firstOrNull()?.index ?: 1
                    }
                },
                onNext = {
                    nextTopic?.let { target ->
                        currentTopic = target
                        selectedSubIndex = target.subQuestions.firstOrNull()?.index ?: 1
                    }
                },
                onSelect = { level ->
                    val next = store.toggleMastery(activeSub.id, level)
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
                // Unified Topic Hero Card
                item(key = "hero_${currentTopic.id}") {
                    EditorialCard(cornerRadius = 22.dp, padding = 16.dp) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentTopic.subjectCategory.shortName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onAccentContainer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                            currentTopic.tags.firstOrNull()?.let { tag ->
                                Text(
                                    text = tag,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.secondaryText
                                )
                            }
                        }

                        Spacer(Modifier.height(9.dp))

                        Text(
                            text = "第 ${currentTopic.id} 题  ${currentTopic.title}",
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            lineHeight = 23.sp
                        )

                        if (currentTopic.subQuestions.size > 1) {
                            Spacer(Modifier.height(12.dp))
                            val subSegments = currentTopic.subQuestions.map { sq ->
                                val prog = store.progress(sq.id, studyState)
                                SegmentItem(
                                    value = sq.index,
                                    label = "第(${sq.index})问 · ${sq.mindMapTitle}",
                                    dotColor = prog.mastery.displayColor(palette.isDark)
                                )
                            }
                            AnimatedSegmentedControl(
                                items = subSegments,
                                selected = selectedSubIndex,
                                onSelect = { selectedSubIndex = it },
                                trackColor = palette.surfaceContainer,
                                activeThumbColor = palette.surface,
                                activeContentColor = palette.primaryText,
                                inactiveContentColor = palette.secondaryText,
                                cornerRadius = 13.dp,
                                height = 38.dp
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = palette.border.copy(alpha = 0.55f), thickness = 0.6.dp)
                        Spacer(Modifier.height(11.dp))

                        AnimatedContent(
                            targetState = activeSub.question,
                            transitionSpec = {
                                fadeIn(tween(180, easing = AppMotion.Standard))
                                    .togetherWith(fadeOut(tween(120, easing = AppMotion.Standard)))
                            },
                            label = "md16QuestionStem"
                        ) { questionText ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = questionText,
                                    fontSize = (15f * studyState.settings.fontSizeScale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primaryText,
                                    lineHeight = (23f * studyState.settings.fontSizeScale).sp
                                )
                            }
                        }
                    }
                }

                // Compact Mode toolbar
                item(key = "mode_toolbar") {
                    ReciteModeToolbar(
                        mode = reciteMode,
                        onModeChange = { reciteMode = it },
                        onRevealAll = { revealSignal += 1 },
                        onHideAll = { hideSignal += 1 }
                    )
                }

                // Mind map card
                item(key = "mindmap_${activeSub.id}") {
                    MindMapCard(
                        subQuestion = activeSub,
                        isExpanded = isMindMapExpanded,
                        onToggleExpand = { isMindMapExpanded = !isMindMapExpanded }
                    )
                }

                // Section header
                item(key = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "旱区高分答案精背",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.secondaryText
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${activeSub.characterCount} 字 · ${activeSub.clozeCount} 个采分点",
                            fontSize = 11.5.sp,
                            color = palette.secondaryText
                        )
                    }
                }

                // Answer paragraphs
                itemsIndexed(activeSub.paragraphs, key = { idx, p -> "${activeSub.id}_${idx}_${p.stableId}" }) { idx, para ->
                    val isSpokenNow = audioManager.isPlayingParagraph(
                        book = StudyBook.MD16,
                        rawId = activeSub.id,
                        paragraphIndex = idx,
                        state = audioState
                    )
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
                        },
                        modifier = Modifier.animateItem()
                    )
                }

                // Personal note card
                item(key = "personal_note") {
                    PersonalNoteCard(
                        note = currentProgress.personalNote,
                        placeholder = "记录自己的谐音口诀、答题模板或易错词…",
                        onClick = {
                            noteDraft = currentProgress.personalNote
                            showNoteDialog = true
                        }
                    )
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(6.dp))
                }
            }

            FloatingToast(
                message = toast.message,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (showQuickJump) {
        val jumpItems = remember(studyState) {
            store.repository.topics.map { t ->
                QuickJumpItem(
                    id = t.id.toString(),
                    group = t.subjectCategory.shortName,
                    badgeText = t.id.toString().padStart(2, '0'),
                    badgeColor = t.subjectCategory.badgeColor,
                    title = t.title,
                    subtitle = t.subjectCategory.shortName,
                    masteryDots = t.subQuestions.map { store.progress(it.id, studyState).mastery },
                    isBookmarked = t.subQuestions.any { store.progress(it.id, studyState).isBookmarked }
                )
            }
        }
        QuickJumpBottomSheet(
            sheetTitle = "快速选目录 · 魔笛16题",
            items = jumpItems,
            groups = SubjectCategory.entries.map { it.shortName },
            currentId = currentTopic.id.toString(),
            accentColor = palette.accent,
            onSelect = { targetId ->
                targetId.toIntOrNull()?.let { idInt ->
                    store.repository.topics.firstOrNull { it.id == idInt }?.let { target ->
                        currentTopic = target
                        selectedSubIndex = target.subQuestions.firstOrNull()?.index ?: 1
                    }
                }
            },
            onDismiss = { showQuickJump = false }
        )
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
                toast.show("已保存本段挖空（${newKws.size} 个词）")
            },
            onResetDefault = {
                store.resetCustomCloze(activeEditor.key)
                toast.show("已恢复本段默认挖空")
            },
            onDismiss = { clozeEditorTarget = null }
        )
    }
}
