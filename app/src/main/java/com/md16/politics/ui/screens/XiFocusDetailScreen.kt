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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PauseCircle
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
import com.md16.politics.data.XiFocusStore
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.ReciteMode
import com.md16.politics.model.StudyBook
import com.md16.politics.model.XiFocusTopic
import com.md16.politics.ui.components.ClozeEditorSheet
import com.md16.politics.ui.components.ClozeEditorTarget
import com.md16.politics.ui.components.ClozeParagraphCard
import com.md16.politics.ui.components.QuickJumpBottomSheet
import com.md16.politics.ui.components.QuickJumpItem
import com.md16.politics.ui.components.ReciteModeToolbar
import com.md16.politics.ui.theme.AnimatedBookmarkButton
import com.md16.politics.ui.theme.DetailTitleJumpTrigger
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.FloatingToast
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.MasterySelectorDock
import com.md16.politics.ui.theme.NoteEditorDialog
import com.md16.politics.ui.theme.PersonalNoteCard
import com.md16.politics.ui.theme.rememberToastController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XiFocusDetailScreen(
    initialTopic: XiFocusTopic,
    studyStore: StudyStore,
    xiFocusStore: XiFocusStore,
    audioManager: AudioPlaybackManager,
    onBack: () -> Unit
) {
    val palette = LocalAppPalette.current
    val toast = rememberToastController()
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val studyState by studyStore.state.collectAsState()
    val xiState by xiFocusStore.state.collectAsState()
    val audioState by audioManager.uiState.collectAsState()

    var currentTopic by remember(initialTopic.id) { mutableStateOf(initialTopic) }
    var reciteMode by remember { mutableStateOf(ReciteMode.CLOZE) }
    var revealSignal by remember { mutableIntStateOf(0) }
    var hideSignal by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var showQuickJump by remember { mutableStateOf(false) }
    var showCustomTTSSettings by remember { mutableStateOf(false) }
    var clozeEditorTarget by remember { mutableStateOf<ClozeEditorTarget?>(null) }

    val currentProgress = xiFocusStore.progress(currentTopic.id, xiState)
    val prevTopic = remember(currentTopic.id) { xiFocusStore.repository.previousTopic(currentTopic.id) }
    val nextTopic = remember(currentTopic.id) { xiFocusStore.repository.nextTopic(currentTopic.id) }
    val isSpeakingThis = audioManager.isCurrentTrack(StudyBook.XI_FOCUS, currentTopic.id, audioState)
    val isActivePlayingThis = isSpeakingThis && (audioState.isPlaying || audioState.isSynthesizingOnline)

    fun startOrToggleAudio(startingAtParagraph: Int? = null) {
        if (startingAtParagraph == null) {
            when {
                isActivePlayingThis -> {
                    audioManager.pause()
                    return
                }
                isSpeakingThis && audioState.isPaused -> {
                    audioManager.resume()
                    return
                }
            }
        }
        if (!audioManager.isCustomOnlineReady()) {
            toast.show("请先配置在线大模型语音接口（习思想重点使用在线朗读）", durationMs = 2400L)
            showCustomTTSSettings = true
            return
        }
        audioManager.playXiFocus(
            topic = currentTopic,
            startingAtParagraph = startingAtParagraph
        )
    }

    LaunchedEffect(audioState.lastPlaybackError) {
        val err = audioState.lastPlaybackError
        if (err != null && audioState.currentBook == StudyBook.XI_FOCUS) {
            toast.show(err, durationMs = 2600L)
        }
    }

    LaunchedEffect(currentTopic.id) {
        xiFocusStore.markVisited(currentTopic.id)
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
                        title = currentTopic.shortCode,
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
                    IconButton(onClick = { startOrToggleAudio() }) {
                        AnimatedContent(
                            targetState = isActivePlayingThis,
                            transitionSpec = {
                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.78f))
                                    .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.78f))
                            },
                            label = "xiFocusAudioBtn"
                        ) { playingNow ->
                            Icon(
                                imageVector = if (playingNow) Icons.Filled.PauseCircle else Icons.Filled.Headphones,
                                contentDescription = "在线大模型朗读",
                                tint = palette.terracotta
                            )
                        }
                    }

                    AnimatedBookmarkButton(
                        isBookmarked = currentProgress.isBookmarked,
                        onToggle = {
                            val saved = xiFocusStore.toggleBookmark(currentTopic.id)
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
                onPrev = { prevTopic?.let { currentTopic = it } },
                onNext = { nextTopic?.let { currentTopic = it } },
                onSelect = { level ->
                    val next = xiFocusStore.toggleMastery(currentTopic.id, level)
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
                item(key = "hero_${currentTopic.id}") {
                    EditorialCard(cornerRadius = 22.dp, padding = 16.dp) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentTopic.sectionTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.terracotta,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.terracottaSoft)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                            Text(
                                text = "专题 ${currentTopic.number}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.secondaryText
                            )
                        }
                        Spacer(Modifier.height(9.dp))
                        Text(
                            text = currentTopic.title,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            lineHeight = 23.sp
                        )
                    }
                }

                item(key = "mode_toolbar") {
                    ReciteModeToolbar(
                        mode = reciteMode,
                        onModeChange = { reciteMode = it },
                        onRevealAll = { revealSignal += 1 },
                        onHideAll = { hideSignal += 1 }
                    )
                }

                item(key = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "专题重点精背",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.secondaryText
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${currentTopic.points.size} 条 · ${currentTopic.characterCount} 字",
                            fontSize = 11.5.sp,
                            color = palette.secondaryText
                        )
                    }
                }

                itemsIndexed(currentTopic.points, key = { idx, pt -> "${currentTopic.id}_${idx}_${pt.stableId}" }) { idx, pt ->
                    val clozeKey = XiFocusStore.clozeKey(currentTopic.id, idx)
                    val effectiveKws = xiFocusStore.effectiveClozeKeywords(
                        key = clozeKey,
                        defaults = pt.clozeKeywords,
                        useOnlyCustom = studyState.settings.useOnlyCustomCloze,
                        snapshot = xiState
                    )
                    val isCustom = xiFocusStore.hasCustomCloze(clozeKey, xiState)
                    val isSpokenNow = audioManager.isPlayingParagraph(
                        book = StudyBook.XI_FOCUS,
                        rawId = currentTopic.id,
                        paragraphIndex = idx,
                        state = audioState
                    )
                    ClozeParagraphCard(
                        paragraph = pt.toAnswerParagraph(),
                        mode = reciteMode,
                        fontSizeScale = studyState.settings.fontSizeScale,
                        highlightKeywordsInFullMode = studyState.settings.highlightKeywordsInFullMode,
                        isCurrentlySpoken = isSpokenNow,
                        isRedKeyPoint = false,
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
                        onSpeakParagraph = { startOrToggleAudio(idx) },
                        modifier = Modifier.animateItem()
                    )
                }

                item(key = "personal_note") {
                    PersonalNoteCard(
                        note = currentProgress.personalNote,
                        placeholder = "记录自己的口诀、易混定位词（如首要任务/主线/根本动力）…",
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
        val jumpGroups = remember {
            xiFocusStore.repository.topics.map { it.section }.distinct()
        }
        val jumpItems = remember(xiState) {
            xiFocusStore.repository.topics.map { t ->
                val prog = xiFocusStore.progress(t.id, xiState)
                QuickJumpItem(
                    id = t.id,
                    group = t.section,
                    badgeText = t.number.toString().padStart(2, '0'),
                    badgeSubText = "专题",
                    badgeColor = t.sectionCategory.badgeColor,
                    title = t.title,
                    subtitle = t.sectionTitle,
                    masteryDots = listOf(prog.mastery),
                    isBookmarked = prog.isBookmarked
                )
            }
        }
        QuickJumpBottomSheet(
            sheetTitle = "快速选目录 · 习思想重点",
            items = jumpItems,
            groups = jumpGroups,
            currentId = currentTopic.id,
            accentColor = palette.terracotta,
            onSelect = { targetId ->
                xiFocusStore.repository.topics.firstOrNull { it.id == targetId }?.let { target ->
                    currentTopic = target
                }
            },
            onDismiss = { showQuickJump = false }
        )
    }

    if (showNoteDialog) {
        NoteEditorDialog(
            title = "助记口诀",
            subtitle = "${currentTopic.shortCode} · ${currentTopic.title}",
            value = noteDraft,
            onValueChange = { noteDraft = it },
            onDismiss = { showNoteDialog = false },
            onSave = {
                xiFocusStore.updateNote(currentTopic.id, noteDraft.trim())
                showNoteDialog = false
            }
        )
    }

    val activeEditor = clozeEditorTarget
    if (activeEditor != null) {
        ClozeEditorSheet(
            target = activeEditor,
            initialKeywords = xiFocusStore.effectiveClozeKeywords(
                key = activeEditor.key,
                defaults = activeEditor.defaultKeywords,
                useOnlyCustom = studyState.settings.useOnlyCustomCloze,
                snapshot = xiState
            ),
            store = studyStore,
            onSave = { newKws ->
                xiFocusStore.setCustomClozeKeywords(activeEditor.key, newKws)
                toast.show("已保存本段挖空（${newKws.size} 个词）")
            },
            onResetDefault = {
                xiFocusStore.resetCustomCloze(activeEditor.key)
                toast.show("已恢复本段默认挖空")
            },
            onDismiss = { clozeEditorTarget = null }
        )
    }

    if (showCustomTTSSettings) {
        CustomTTSSettingsSheet(
            store = studyStore,
            audioManager = audioManager,
            onDismiss = { showCustomTTSSettings = false }
        )
    }
}
