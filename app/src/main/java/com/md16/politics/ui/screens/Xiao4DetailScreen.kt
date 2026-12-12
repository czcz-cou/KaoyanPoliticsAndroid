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
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lightbulb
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
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.ReciteMode
import com.md16.politics.model.SpeechSegment
import com.md16.politics.model.StudyBook
import com.md16.politics.model.Xiao4AudioSource
import com.md16.politics.model.Xiao4Question
import com.md16.politics.model.Xiao4Set
import com.md16.politics.ui.components.ClozeEditorSheet
import com.md16.politics.ui.components.ClozeEditorTarget
import com.md16.politics.ui.components.ClozeParagraphCard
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
    audioManager: AudioPlaybackManager,
    onBack: () -> Unit
) {
    val palette = LocalAppPalette.current
    val toast = rememberToastController()
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val studyState by studyStore.state.collectAsState()
    val xiao4State by xiao4Store.state.collectAsState()
    val audioState by audioManager.uiState.collectAsState()

    var currentQuestion by remember(initialQuestion.id) { mutableStateOf(initialQuestion) }
    var selectedSubIndex by remember(initialQuestion.id, initialSubIndex) { mutableIntStateOf(initialSubIndex) }
    var contentTab by remember { mutableStateOf(Xiao4ContentTab.APPENDIX) }
    var reciteMode by remember { mutableStateOf(ReciteMode.CLOZE) }
    var revealSignal by remember { mutableIntStateOf(0) }
    var hideSignal by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var showQuickJump by remember { mutableStateOf(false) }
    var showCustomTTSSettings by remember { mutableStateOf(false) }
    var clozeEditorTarget by remember { mutableStateOf<ClozeEditorTarget?>(null) }

    val currentSub = currentQuestion.subQuestions.firstOrNull { it.index == selectedSubIndex }
        ?: currentQuestion.subQuestions.firstOrNull()
        ?: return
    val outlineParagraphs = remember(currentSub.id) { currentSub.outlineParagraphs }
    val hasAppendix = outlineParagraphs.isNotEmpty()
    val activeTab = if (hasAppendix) contentTab else Xiao4ContentTab.FULL_ANSWER
    val currentAudioSource = if (activeTab == Xiao4ContentTab.APPENDIX) {
        Xiao4AudioSource.APPENDIX
    } else {
        Xiao4AudioSource.FULL_ANSWER
    }
    val currentProgress = xiao4Store.progress(currentSub.id, xiao4State)
    val prevQuestion = remember(currentQuestion.id) { xiao4Store.repository.previousQuestion(currentQuestion.id) }
    val nextQuestion = remember(currentQuestion.id) { xiao4Store.repository.nextQuestion(currentQuestion.id) }
    val emerald = palette.emerald
    val isSpeakingThis = audioManager.isCurrentTrack(StudyBook.XIAO4, currentSub.id, audioState)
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
            toast.show("请先配置在线大模型语音接口（肖四使用在线朗读）", durationMs = 2400L)
            showCustomTTSSettings = true
            return
        }
        audioManager.playXiao4(
            question = currentQuestion,
            subQuestion = currentSub,
            source = currentAudioSource,
            startingAtParagraph = startingAtParagraph
        )
    }

    LaunchedEffect(audioState.lastPlaybackError) {
        val err = audioState.lastPlaybackError
        if (err != null && audioState.currentBook == StudyBook.XIAO4) {
            toast.show(err, durationMs = 2600L)
        }
    }

    LaunchedEffect(currentSub.id) {
        xiao4Store.markVisited(currentSub.id)
    }

    LaunchedEffect(currentQuestion.id, selectedSubIndex) {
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
                        title = "${currentQuestion.shortCode}(${currentSub.index})",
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
                            label = "xiao4AudioBtn"
                        ) { playingNow ->
                            Icon(
                                imageVector = if (playingNow) Icons.Filled.PauseCircle else Icons.Filled.Headphones,
                                contentDescription = "在线大模型朗读",
                                tint = emerald
                            )
                        }
                    }

                    AnimatedBookmarkButton(
                        isBookmarked = currentProgress.isBookmarked,
                        onToggle = {
                            val saved = xiao4Store.toggleBookmark(currentSub.id)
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
                hasPrev = prevQuestion != null,
                hasNext = nextQuestion != null,
                onPrev = {
                    prevQuestion?.let { target ->
                        currentQuestion = target
                        selectedSubIndex = target.subQuestions.firstOrNull()?.index ?: 1
                    }
                },
                onNext = {
                    nextQuestion?.let { target ->
                        currentQuestion = target
                        selectedSubIndex = target.subQuestions.firstOrNull()?.index ?: 1
                    }
                },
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
                // Unified Expressive Question Hero Card
                item(key = "hero_${currentQuestion.id}") {
                    EditorialCard(cornerRadius = 22.dp, padding = 16.dp) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                            Text(
                                text = currentQuestion.subjectCategory.chipTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.secondaryText
                            )
                        }

                        Spacer(Modifier.height(9.dp))

                        Text(
                            text = currentQuestion.title,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            lineHeight = 23.sp
                        )

                        if (currentQuestion.subQuestions.size > 1) {
                            Spacer(Modifier.height(12.dp))
                            val subSegments = currentQuestion.subQuestions.map { sq ->
                                val prog = xiao4Store.progress(sq.id, xiao4State)
                                SegmentItem(
                                    value = sq.index,
                                    label = "第 (${sq.index}) 问",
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
                            targetState = currentSub.question,
                            transitionSpec = {
                                fadeIn(tween(180, easing = AppMotion.Standard))
                                    .togetherWith(fadeOut(tween(120, easing = AppMotion.Standard)))
                            },
                            label = "xiao4QuestionStem"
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
                                        .background(emerald)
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

                // Sliding Emerald Content Switcher: Appendix Fast-Recite (Default) | Full Reference Answer
                if (hasAppendix) {
                    item(key = "content_tab") {
                        val contentSegments = listOf(
                            SegmentItem(
                                value = Xiao4ContentTab.APPENDIX,
                                label = Xiao4ContentTab.APPENDIX.label,
                                icon = Icons.Filled.Bolt,
                                badge = "${outlineParagraphs.size}条"
                            ),
                            SegmentItem(
                                value = Xiao4ContentTab.FULL_ANSWER,
                                label = Xiao4ContentTab.FULL_ANSWER.label,
                                icon = Icons.Filled.Description,
                                badge = "${currentSub.paragraphs.size}段"
                            )
                        )
                        AnimatedSegmentedControl(
                            items = contentSegments,
                            selected = activeTab,
                            onSelect = { contentTab = it },
                            trackColor = palette.surfaceContainer,
                            activeThumbColor = emerald,
                            activeContentColor = palette.onEmerald,
                            inactiveContentColor = palette.secondaryText,
                            cornerRadius = 15.dp,
                            height = 44.dp
                        )
                    }
                }

                // Compact Single-Row Mode Toolbar
                item(key = "mode_toolbar") {
                    ReciteModeToolbar(
                        mode = reciteMode,
                        onModeChange = { reciteMode = it },
                        onRevealAll = { revealSignal += 1 },
                        onHideAll = { hideSignal += 1 }
                    )
                }

                if (activeTab == Xiao4ContentTab.APPENDIX) {
                    if (currentSub.outlineTitle.isNotEmpty() || currentSub.answerNote.isNotEmpty()) {
                        item(key = "appendix_hint_${currentSub.id}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.emeraldSoft.copy(alpha = if (palette.isDark) 0.72f else 0.78f))
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (currentSub.outlineTitle.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Filled.Bookmark,
                                            contentDescription = null,
                                            tint = emerald,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(14.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = currentSub.outlineTitle,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = emerald,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                                if (currentSub.answerNote.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Filled.Lightbulb,
                                            contentDescription = null,
                                            tint = palette.gold,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(14.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = currentSub.answerNote,
                                            fontSize = 12.sp,
                                            color = palette.secondaryText,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "appendix_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 3.dp),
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
                        val isSpokenNow = audioManager.isPlayingParagraph(
                            book = StudyBook.XIAO4,
                            rawId = currentSub.id,
                            paragraphIndex = idx,
                            expectedKind = SpeechSegment.Kind.MIND_MAP,
                            state = audioState
                        )

                        ClozeParagraphCard(
                            paragraph = para,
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
                                    title = "${currentQuestion.shortCode}(${currentSub.index}) · 附录",
                                    pointLabel = para.pointLabel,
                                    text = para.text,
                                    defaultKeywords = para.clozeKeywords
                                )
                            },
                            onSpeakParagraph = { startOrToggleAudio(idx) },
                            modifier = Modifier.animateItem()
                        )
                    }
                } else {
                    if (currentSub.answerNote.isNotEmpty()) {
                        item(key = "answer_note_${currentSub.id}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.goldSoft.copy(alpha = if (palette.isDark) 0.72f else 0.78f))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lightbulb,
                                    contentDescription = null,
                                    tint = palette.gold,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(14.dp)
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

                    item(key = "answer_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 3.dp),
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
                        val isSpokenNow = audioManager.isPlayingParagraph(
                            book = StudyBook.XIAO4,
                            rawId = currentSub.id,
                            paragraphIndex = idx,
                            expectedKind = SpeechSegment.Kind.ANSWER_PARAGRAPH,
                            state = audioState
                        )

                        ClozeParagraphCard(
                            paragraph = para,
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
                                    title = "${currentQuestion.shortCode}(${currentSub.index})",
                                    pointLabel = para.pointLabel,
                                    text = para.text,
                                    defaultKeywords = para.clozeKeywords
                                )
                            },
                            onSpeakParagraph = { startOrToggleAudio(idx) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                // Personal note card
                item(key = "personal_note") {
                    PersonalNoteCard(
                        note = currentProgress.personalNote,
                        placeholder = "记录自己的口诀、万能答题模板或串联关键词…",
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
        val jumpItems = remember(xiao4State) {
            xiao4Store.repository.questions.map { q ->
                QuickJumpItem(
                    id = q.id,
                    group = q.setCategory.badgeText,
                    badgeText = q.questionNumber.toString(),
                    badgeSubText = q.setCategory.badgeText,
                    badgeColor = q.setCategory.badgeColor,
                    title = q.title,
                    subtitle = q.subjectCategory.chipTitle,
                    masteryDots = q.subQuestions.map { xiao4Store.progress(it.id, xiao4State).mastery },
                    isBookmarked = q.subQuestions.any { xiao4Store.progress(it.id, xiao4State).isBookmarked }
                )
            }
        }
        QuickJumpBottomSheet(
            sheetTitle = "快速选目录 · 肖四",
            items = jumpItems,
            groups = Xiao4Set.entries.map { it.badgeText },
            currentId = currentQuestion.id,
            accentColor = emerald,
            onSelect = { targetId ->
                xiao4Store.repository.questions.firstOrNull { it.id == targetId }?.let { target ->
                    currentQuestion = target
                    selectedSubIndex = target.subQuestions.firstOrNull()?.index ?: 1
                }
            },
            onDismiss = { showQuickJump = false }
        )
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

    if (showCustomTTSSettings) {
        CustomTTSSettingsSheet(
            store = studyStore,
            audioManager = audioManager,
            onDismiss = { showCustomTTSSettings = false }
        )
    }
}
