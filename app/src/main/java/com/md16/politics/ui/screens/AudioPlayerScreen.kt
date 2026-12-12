package com.md16.politics.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusStore
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.AudioLoopMode
import com.md16.politics.model.AudioPlayScope
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.SleepTimerOption
import com.md16.politics.model.StudyBook
import com.md16.politics.model.VoiceProfile
import com.md16.politics.model.XiFocusSection
import com.md16.politics.ui.theme.AnimatedEqualizerBars
import com.md16.politics.ui.theme.AnimatedLinearProgress
import com.md16.politics.ui.theme.AnimatedSegmentedControl
import com.md16.politics.ui.theme.AppMotion
import com.md16.politics.ui.theme.CapsuleBadge
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.SegmentItem
import com.md16.politics.ui.theme.adaptiveTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerScreen(
    store: StudyStore,
    xiao4Store: Xiao4Store,
    handbookStore: HandbookStore,
    xiFocusStore: XiFocusStore,
    audioManager: AudioPlaybackManager
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val studyState by store.state.collectAsState()
    val xiao4State by xiao4Store.state.collectAsState()
    val handbookState by handbookStore.state.collectAsState()
    val xiFocusState by xiFocusStore.state.collectAsState()
    val audioState by audioManager.uiState.collectAsState()

    var showVoicePicker by remember { mutableStateOf(false) }
    var showCustomTTSSettings by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    val activeTrack = audioState.currentTrackItem ?: audioManager.defaultTrackItem(audioState.currentBook) ?: return
    val currentBook = audioState.currentBook
    val isOnlineOnlyBook = audioState.isOnlineOnlyBook

    val speedPresets = remember { listOf(0.8f, 0.9f, 1.0f, 1.15f, 1.3f) }
    val speedSegments = remember {
        speedPresets.map { p -> SegmentItem(p, String.format("%.2gx", p)) }
    }
    val scopeSegments = remember(currentBook) {
        AudioPlayScope.entries.map { SegmentItem(it, it.displayTitle(currentBook)) }
    }

    val captionListState = rememberLazyListState()
    LaunchedEffect(audioState.currentTrackItem?.id, audioState.currentSegmentIndex) {
        if (audioState.segments.isNotEmpty() && audioState.currentSegmentIndex in audioState.segments.indices) {
            captionListState.animateScrollToItem(audioState.currentSegmentIndex)
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val playlistCount = remember(currentBook, studyState, xiao4State, handbookState, xiFocusState, audioState.currentTrackItem) {
        audioManager.currentPlaylistItems(currentBook).size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = topInset + 14.dp,
                bottom = navInset + 104.dp
            ),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "全库 · 磨耳朵",
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                color = palette.primaryText,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (isOnlineOnlyBook) "大模型" else "选女声",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccentContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.accentSoft)
                    .clickable {
                        if (isOnlineOnlyBook) {
                            showCustomTTSSettings = true
                        } else {
                            showVoicePicker = true
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.5.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "曲目表",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primaryText,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.surface)
                    .border(0.6.dp, palette.border.copy(alpha = 0.7f), CircleShape)
                    .clickable { showPlaylistSheet = true }
                    .padding(horizontal = 12.dp, vertical = 6.5.dp)
            )
        }

        // 4-Book Switcher Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudyBook.entries.forEach { book ->
                val selected = currentBook == book
                val icon = when (book) {
                    StudyBook.MD16 -> Icons.AutoMirrored.Filled.MenuBook
                    StudyBook.XIAO4 -> Icons.Filled.Description
                    StudyBook.HANDBOOK -> Icons.Filled.Book
                    StudyBook.XI_FOCUS -> Icons.Filled.Flag
                }
                val bookAccent = when (book) {
                    StudyBook.MD16 -> palette.bookMd16Accent
                    StudyBook.XIAO4 -> palette.bookXiao4Accent
                    StudyBook.HANDBOOK -> palette.bookHandbookAccent
                    StudyBook.XI_FOCUS -> palette.bookXiFocusAccent
                }
                val activeFg = if (palette.isDark) Color(0xFF101317) else Color.White
                val chipBg by animateColorAsState(
                    targetValue = if (selected) bookAccent else palette.surface,
                    animationSpec = AppMotion.colorTween(200),
                    label = "audioBookBg_${book.name}"
                )
                val chipBorder by animateColorAsState(
                    targetValue = if (selected) bookAccent else palette.border.copy(alpha = 0.65f),
                    animationSpec = AppMotion.colorTween(200),
                    label = "audioBookBorder_${book.name}"
                )
                val chipFg by animateColorAsState(
                    targetValue = if (selected) activeFg else palette.primaryText,
                    animationSpec = AppMotion.colorTween(180),
                    label = "audioBookFg_${book.name}"
                )
                val shape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .clip(shape)
                        .background(chipBg)
                        .border(0.7.dp, chipBorder, shape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            audioManager.selectBook(book)
                        }
                        .padding(horizontal = 12.5.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = chipFg,
                        modifier = Modifier.size(14.5.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = book.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = chipFg
                    )
                    if (book != StudyBook.MD16) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "AI",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) bookAccent else palette.infoBlue,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) activeFg else palette.infoBlue.copy(alpha = if (palette.isDark) 0.22f else 0.13f)
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        // Voice Status Banner
        EditorialCard(
            cornerRadius = 18.dp,
            padding = 13.dp,
            onClick = {
                if (isOnlineOnlyBook) {
                    showCustomTTSSettings = true
                } else {
                    showVoicePicker = true
                }
            }
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val iconBoxBg = when {
                    isOnlineOnlyBook && !audioState.isCustomOnlineReady -> palette.goldSoft
                    audioState.isUsingOnlinePipelineForCurrentTrack -> Color(0xFF24639C).copy(alpha = if (palette.isDark) 0.24f else 0.13f)
                    else -> palette.accentSoft
                }
                val iconTint = when {
                    isOnlineOnlyBook && !audioState.isCustomOnlineReady -> palette.gold
                    audioState.isUsingOnlinePipelineForCurrentTrack -> palette.infoBlue
                    else -> palette.accent
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBoxBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (audioState.isUsingOnlinePipelineForCurrentTrack) {
                            Icons.Filled.Cloud
                        } else {
                            Icons.Filled.RecordVoiceOver
                        },
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isOnlineOnlyBook) "在线大模型朗读" else "当前朗读声音",
                            fontSize = 11.sp,
                            color = palette.secondaryText
                        )
                        Spacer(Modifier.width(6.dp))
                        CapsuleBadge(
                            text = audioState.effectiveVoiceBadge,
                            backgroundColor = when {
                                isOnlineOnlyBook && !audioState.isCustomOnlineReady -> palette.gold
                                audioState.isUsingOnlinePipelineForCurrentTrack -> Color(0xFF24639C)
                                else -> Color(0xFF1F7F4D)
                            }
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isOnlineOnlyBook && !audioState.isCustomOnlineReady) {
                            "点此配置接口（支持 Azure / CosyVoice2 / OpenAI）"
                        } else {
                            audioState.effectiveVoiceDisplayName
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        isOnlineOnlyBook && !audioState.isCustomOnlineReady -> "去配置"
                        isOnlineOnlyBook -> "配置/试听"
                        else -> "切换/试听"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Online TTS Error Banner
        val playbackError = audioState.lastPlaybackError
        if (playbackError != null) {
            EditorialCard(cornerRadius = 18.dp, padding = 13.dp, borderColor = palette.danger.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = palette.danger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (audioState.isCustomOnlineReady) "在线语音请求失败" else "尚未配置在线大模型语音",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.danger
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(playbackError, fontSize = 12.sp, color = palette.secondaryText, lineHeight = 17.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "配置/检查接口",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onAccentContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .clickable { showCustomTTSSettings = true }
                            .padding(horizontal = 11.dp, vertical = 5.5.dp)
                    )
                    if (!isOnlineOnlyBook) {
                        Text(
                            text = "切回离线女声「晴岚」",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF1F7F4D))
                                .clickable { audioManager.switchToDefaultOfflineVoice() }
                                .padding(horizontal = 11.dp, vertical = 5.5.dp)
                        )
                    }
                }
            }
        }

        // Now Playing Expressive Hero Card
        EditorialCard(
            cornerRadius = 22.dp,
            padding = 17.dp,
            borderColor = if (audioState.isPlaying) palette.accent.copy(alpha = 0.35f) else null
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CapsuleBadge(
                    text = activeTrack.badgeText,
                    backgroundColor = activeTrack.badgeColor
                )
                Spacer(Modifier.width(6.dp))
                CapsuleBadge(
                    text = activeTrack.shortCode,
                    backgroundColor = palette.accentSoft,
                    textColor = palette.onAccentContainer
                )
                Spacer(Modifier.width(8.dp))
                if (audioState.isPlaying) {
                    AnimatedEqualizerBars(
                        isPlaying = true,
                        tint = palette.accent,
                        barWidth = 2.6.dp,
                        maxHeight = 13.dp
                    )
                }
                Spacer(Modifier.weight(1f))
                val remaining = audioState.sleepRemainingSeconds
                if (remaining != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bedtime, contentDescription = null, tint = palette.gold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatTimer(remaining),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.gold
                        )
                    }
                } else if (audioState.sleepTimerOption == SleepTimerOption.END_OF_CURRENT) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bedtime, contentDescription = null, tint = palette.gold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (currentBook == StudyBook.MD16 || currentBook == StudyBook.XIAO4) "本问后停止" else "本篇后停止",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.gold
                        )
                    }
                }
            }

            Spacer(Modifier.height(11.dp))

            Text(
                text = activeTrack.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText,
                lineHeight = 24.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = if (currentBook == StudyBook.MD16) {
                    "脑图主题：${activeTrack.subtitle}"
                } else {
                    activeTrack.subtitle
                },
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.secondaryText
            )

            Spacer(Modifier.height(13.dp))

            AnimatedLinearProgress(
                progress = audioState.progressFraction,
                height = 6.dp,
                trackColor = palette.surfaceContainer,
                fillColor = palette.accent
            )

            Spacer(Modifier.height(7.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = when {
                        audioState.isSynthesizingOnline -> "正在合成在线语音并缓存…"
                        audioState.segments.isEmpty() -> {
                            if (isOnlineOnlyBook && !audioState.isCustomOnlineReady) {
                                "配置在线大模型后即可开始朗读"
                            } else {
                                "点击播放开始磨耳朵"
                            }
                        }
                        else -> "第 ${minOf(audioState.currentSegmentIndex + 1, audioState.segments.size)} / ${audioState.segments.size} 句"
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (audioState.isSynthesizingOnline) palette.accent else palette.secondaryText
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "预计约 ${formatDuration(activeTrack.estimatedListenSeconds)}",
                    fontSize = 11.5.sp,
                    color = palette.secondaryText
                )
            }
        }

        // Synchronized Captions Card with Soft Top/Bottom Fade Edges (fixed 185.dp height so Play never jumps)
        EditorialCard(cornerRadius = 20.dp, padding = 15.dp) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ClosedCaption, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("实时同步字幕", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.gold)
                Spacer(Modifier.weight(1f))
                Text("轻点任意句跳转朗读", fontSize = 11.sp, color = palette.secondaryText)
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
            ) {
                if (audioState.segments.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = activeTrack.previewStem,
                            fontSize = 14.sp,
                            color = palette.primaryText,
                            lineHeight = 22.sp
                        )
                        val previewBody = activeTrack.previewBody
                        if (!previewBody.isNullOrBlank()) {
                            Text(
                                text = previewBody,
                                fontSize = 13.sp,
                                color = palette.secondaryText,
                                lineHeight = 20.sp,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isOnlineOnlyBook) {
                                "本资料使用在线大模型语音逐句合成并自动写入本地缓存，播过即可离线秒播。"
                            } else {
                                "点击下方播放键开始磨耳朵，实时字幕将逐句高亮同步滚动。"
                            },
                            fontSize = 12.sp,
                            color = palette.secondaryText,
                            lineHeight = 18.sp
                        )
                    }
                } else {
                    LazyColumn(
                        state = captionListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            audioState.segments,
                            key = { idx, seg -> "${activeTrack.id}_${idx}_${seg.startSec}" }
                        ) { idx, seg ->
                            val isCurrent = idx == audioState.currentSegmentIndex &&
                                (audioState.isPlaying || audioState.isPaused || audioState.isSynthesizingOnline)
                            val lineBg by animateColorAsState(
                                targetValue = if (isCurrent) palette.accentSoft else Color.Transparent,
                                animationSpec = AppMotion.colorTween(220),
                                label = "captionBg_$idx"
                            )
                            val lineFg by animateColorAsState(
                                targetValue = if (isCurrent) palette.onAccentContainer else palette.secondaryText,
                                animationSpec = AppMotion.colorTween(220),
                                label = "captionFg_$idx"
                            )
                            Text(
                                text = seg.displayText,
                                fontSize = if (isCurrent) 14.sp else 13.5.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = lineFg,
                                lineHeight = 21.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(lineBg)
                                    .clickable { audioManager.jumpToSegment(idx) }
                                    .padding(horizontal = 11.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(Brush.verticalGradient(listOf(palette.surface, Color.Transparent)))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, palette.surface)))
                    )
                }
            }
        }

        // Material 3 Expressive Transport Controls Card (Morphing Circle <-> Squircle Play FAB)
        EditorialCard(cornerRadius = 22.dp, padding = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportIconPill(
                    icon = Icons.Filled.SkipPrevious,
                    contentDescription = "上一篇",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isOnlineOnlyBook && !audioState.isCustomOnlineReady) {
                            showCustomTTSSettings = true
                        } else {
                            audioManager.playPreviousTrack()
                        }
                    }
                )

                Spacer(Modifier.width(24.dp))

                val playInteraction = remember { MutableInteractionSource() }
                val playPressed by playInteraction.collectIsPressedAsState()
                val playScale by animateFloatAsState(
                    targetValue = if (playPressed) 0.92f else 1f,
                    animationSpec = AppMotion.expressiveSpring(),
                    label = "playBtnScale"
                )
                val isPlayingOrSynth = audioState.isPlaying || audioState.isSynthesizingOnline
                val playCorner by animateDpAsState(
                    targetValue = if (isPlayingOrSynth) 22.dp else 36.dp,
                    animationSpec = AppMotion.expressiveSpring(),
                    label = "playBtnCorner"
                )
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .clip(RoundedCornerShape(playCorner))
                        .background(palette.accent)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = LocalIndication.current
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isOnlineOnlyBook && !audioState.isCustomOnlineReady && !isPlayingOrSynth && !audioState.isPaused) {
                                showCustomTTSSettings = true
                            } else {
                                audioManager.togglePlayPause()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isPlayingOrSynth,
                        transitionSpec = {
                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.72f, animationSpec = AppMotion.expressiveSpring()))
                                .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.72f))
                        },
                        label = "playPauseIcon"
                    ) { playingNow ->
                        Icon(
                            imageVector = if (playingNow) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "播放/暂停",
                            tint = palette.onAccent,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(Modifier.width(24.dp))

                TransportIconPill(
                    icon = Icons.Filled.SkipNext,
                    contentDescription = "下一篇",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isOnlineOnlyBook && !audioState.isCustomOnlineReady) {
                            showCustomTTSSettings = true
                        } else {
                            audioManager.playNextTrack()
                        }
                    }
                )
            }

            Spacer(Modifier.height(16.dp))

            val loopMode = studyState.settings.audioLoopMode
            val loopIcon = when (loopMode) {
                AudioLoopMode.SEQUENTIAL_ALL, AudioLoopMode.SINGLE_TOPIC -> Icons.Filled.Repeat
                AudioLoopMode.SINGLE_SUB_QUESTION -> Icons.Filled.RepeatOne
                AudioLoopMode.WEAK_AND_BOOKMARKED -> Icons.Filled.LocalFireDepartment
                AudioLoopMode.BOOKMARKED_ONLY -> Icons.Filled.Star
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.surfaceContainer)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val all = AudioLoopMode.entries
                            val next = all[(all.indexOf(loopMode) + 1) % all.size]
                            store.updateSettings { it.copy(audioLoopMode = next) }
                        }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(loopIcon, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = loopMode.shortLabel(currentBook),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText
                    )
                }

                val activeTimer = audioState.sleepTimerOption != SleepTimerOption.OFF
                val timerBg by animateColorAsState(
                    targetValue = if (activeTimer) palette.gold else palette.surfaceContainer,
                    animationSpec = AppMotion.colorTween(),
                    label = "sleepTimerBg"
                )
                val timerFg by animateColorAsState(
                    targetValue = if (activeTimer) {
                        if (palette.isDark) Color(0xFF1A1200) else Color.White
                    } else {
                        palette.primaryText
                    },
                    animationSpec = AppMotion.colorTween(),
                    label = "sleepTimerFg"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(timerBg)
                        .clickable { showSleepDialog = true }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (activeTimer) Icons.Filled.Bedtime else Icons.Filled.Timer,
                        contentDescription = null,
                        tint = timerFg,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = audioState.sleepTimerOption.shortTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = timerFg
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.surfaceContainer)
                        .clickable { showPlaylistSheet = true }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "换题($playlistCount)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText
                    )
                }
            }
        }

        // Speed & Scope Card with Fluid Sliding Segmented Controls
        EditorialCard(cornerRadius = 20.dp, padding = 16.dp) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("朗读语速", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                Spacer(Modifier.weight(1f))
                Text(
                    text = String.format("%.2gx", studyState.settings.speechRateMultiplier),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
            }
            Spacer(Modifier.height(9.dp))
            val nearestSpeed = speedPresets.minByOrNull { kotlin.math.abs(it - studyState.settings.speechRateMultiplier) } ?: 1.0f
            AnimatedSegmentedControl(
                items = speedSegments,
                selected = nearestSpeed,
                onSelect = { preset ->
                    store.updateSettings { it.copy(speechRateMultiplier = preset) }
                    audioManager.applyAudioSettingsChange()
                },
                trackColor = palette.surfaceContainer,
                activeThumbColor = palette.accent,
                activeContentColor = palette.onAccent,
                inactiveContentColor = palette.primaryText,
                cornerRadius = 13.dp,
                height = 38.dp
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = palette.border.copy(alpha = 0.55f), thickness = 0.6.dp)
            Spacer(Modifier.height(13.dp))

            Text("听背内容范围", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
            Spacer(Modifier.height(9.dp))
            AnimatedSegmentedControl(
                items = scopeSegments,
                selected = studyState.settings.audioScope,
                onSelect = { playScope ->
                    store.updateSettings { it.copy(audioScope = playScope) }
                    audioManager.applyAudioSettingsChange()
                },
                trackColor = palette.surfaceContainer,
                activeThumbColor = palette.accent,
                activeContentColor = palette.onAccent,
                inactiveContentColor = palette.primaryText,
                cornerRadius = 13.dp,
                height = 40.dp
            )

            Spacer(Modifier.height(11.dp))
            Text(
                text = if (isOnlineOnlyBook) {
                    "「${currentBook.statsShortTitle}」由在线大模型语音逐句合成并自动写入本地缓存，播过即可断网离线秒播，支持锁屏与蓝牙耳机切题。"
                } else {
                    "魔笛16题支持内置离线女声「晴岚」及在线大模型语音，支持锁屏与后台连续播放，通勤、散步或睡前佩戴蓝牙耳机也可直接切题。"
                },
                fontSize = 11.5.sp,
                color = palette.secondaryText,
                lineHeight = 17.sp
            )
        }
    }

    if (showVoicePicker) {
        VoicePickerBottomSheet(
            store = store,
            audioManager = audioManager,
            onOpenCustomSettings = {
                showVoicePicker = false
                showCustomTTSSettings = true
            },
            onDismiss = { showVoicePicker = false }
        )
    }

    if (showCustomTTSSettings) {
        CustomTTSSettingsSheet(
            store = store,
            audioManager = audioManager,
            onDismiss = { showCustomTTSSettings = false }
        )
    }

    if (showPlaylistSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlaylistSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surfaceLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    text = when (currentBook) {
                        StudyBook.MD16 -> "魔笛16题 · ${store.repository.allSubQuestions.size} 小问队列"
                        StudyBook.XIAO4 -> "肖四主观题 · ${xiao4Store.repository.allSubItems.size} 小问队列"
                        StudyBook.HANDBOOK -> "背诵手册 · ${handbookStore.repository.topics.size} 考点队列"
                        StudyBook.XI_FOCUS -> "习思想重点 · ${xiFocusStore.repository.topics.size} 专题队列"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(430.dp),
                    contentPadding = PaddingValues(bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (currentBook) {
                        StudyBook.MD16 -> {
                            store.repository.topics.forEach { topic ->
                                item(key = "md16_hdr_${topic.id}") {
                                    Text(
                                        text = "第 ${topic.id} 题 · ${topic.subjectCategory.shortName} · ${topic.shortTitle}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = topic.subjectCategory.badgeColor.adaptiveTint(palette.isDark),
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                    )
                                }
                                itemsIndexed(topic.subQuestions, key = { _, sq -> "md16_${sq.id}" }) { _, sq ->
                                    val isCurrent = audioState.currentTrackItem?.book == StudyBook.MD16 &&
                                        audioState.currentTrackItem?.rawId == sq.id
                                    val prog = store.progress(sq.id, studyState)
                                    PlaylistTrackRow(
                                        title = "${sq.shortCode} · ${sq.mindMapTitle}",
                                        subtitle = "${sq.characterCount} 字 · ${prog.mastery.title}",
                                        masteryColor = prog.mastery.displayColor(palette.isDark),
                                        isCurrent = isCurrent,
                                        isPlaying = isCurrent && (audioState.isPlaying || audioState.isSynthesizingOnline),
                                        onClick = {
                                            audioManager.play(sq)
                                            showPlaylistSheet = false
                                        }
                                    )
                                }
                            }
                        }

                        StudyBook.XIAO4 -> {
                            xiao4Store.repository.questions.forEach { q ->
                                item(key = "x4_hdr_${q.id}") {
                                    Text(
                                        text = "${q.shortCode} · ${q.subject} · ${q.title}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = q.setCategory.badgeColor.adaptiveTint(palette.isDark),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                    )
                                }
                                itemsIndexed(q.subQuestions, key = { _, sq -> "x4_${sq.id}" }) { _, sq ->
                                    val isCurrent = audioState.currentTrackItem?.book == StudyBook.XIAO4 &&
                                        audioState.currentTrackItem?.rawId == sq.id
                                    val prog = xiao4Store.progress(sq.id, xiao4State)
                                    PlaylistTrackRow(
                                        title = "第(${sq.index})问 · ${sq.outlineTitle.ifEmpty { sq.question }}",
                                        subtitle = "${sq.characterCount} 字 · ${prog.mastery.title}",
                                        masteryColor = prog.mastery.displayColor(palette.isDark),
                                        isCurrent = isCurrent,
                                        isPlaying = isCurrent && (audioState.isPlaying || audioState.isSynthesizingOnline),
                                        onClick = {
                                            audioManager.playXiao4(q, sq)
                                            showPlaylistSheet = false
                                            if (!audioState.isCustomOnlineReady) {
                                                showCustomTTSSettings = true
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        StudyBook.HANDBOOK -> {
                            HandbookSubject.entries.forEach { subj ->
                                val list = handbookStore.repository.topicsIn(subj)
                                if (list.isNotEmpty()) {
                                    item(key = "hb_hdr_${subj.name}") {
                                        Text(
                                            text = "${subj.shortName} · ${subj.fullName}（${list.size} 考点）",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = subj.badgeColor.adaptiveTint(palette.isDark),
                                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                        )
                                    }
                                    itemsIndexed(list, key = { _, t -> "hb_${t.id}" }) { _, topic ->
                                        val isCurrent = audioState.currentTrackItem?.book == StudyBook.HANDBOOK &&
                                            audioState.currentTrackItem?.rawId == topic.id
                                        val prog = handbookStore.progress(topic.id, handbookState)
                                        PlaylistTrackRow(
                                            title = "考点 ${topic.number} · ${topic.title}",
                                            subtitle = "${topic.points.size} 条要点 · ${topic.characterCount} 字 · ${prog.mastery.title}",
                                            masteryColor = prog.mastery.displayColor(palette.isDark),
                                            isCurrent = isCurrent,
                                            isPlaying = isCurrent && (audioState.isPlaying || audioState.isSynthesizingOnline),
                                            onClick = {
                                                audioManager.playHandbook(topic)
                                                showPlaylistSheet = false
                                                if (!audioState.isCustomOnlineReady) {
                                                    showCustomTTSSettings = true
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        StudyBook.XI_FOCUS -> {
                            XiFocusSection.entries.forEach { sec ->
                                val list = xiFocusStore.repository.topicsIn(sec)
                                if (list.isNotEmpty()) {
                                    item(key = "xi_hdr_${sec.name}") {
                                        Text(
                                            text = "${sec.fullName}（${list.size} 专题）",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sec.badgeColor.adaptiveTint(palette.isDark),
                                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                        )
                                    }
                                    itemsIndexed(list, key = { _, t -> "xi_${t.id}" }) { _, topic ->
                                        val isCurrent = audioState.currentTrackItem?.book == StudyBook.XI_FOCUS &&
                                            audioState.currentTrackItem?.rawId == topic.id
                                        val prog = xiFocusStore.progress(topic.id, xiFocusState)
                                        PlaylistTrackRow(
                                            title = "专题 ${topic.number} · ${topic.title}",
                                            subtitle = "${topic.points.size} 条重点 · ${topic.characterCount} 字 · ${prog.mastery.title}",
                                            masteryColor = prog.mastery.displayColor(palette.isDark),
                                            isCurrent = isCurrent,
                                            isPlaying = isCurrent && (audioState.isPlaying || audioState.isSynthesizingOnline),
                                            onClick = {
                                                audioManager.playXiFocus(topic)
                                                showPlaylistSheet = false
                                                if (!audioState.isCustomOnlineReady) {
                                                    showCustomTTSSettings = true
                                                }
                                            }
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

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = palette.surface,
            title = { Text("睡前定时关闭", fontWeight = FontWeight.Bold, color = palette.primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SleepTimerOption.entries.forEach { option ->
                        val selected = audioState.sleepTimerOption == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accentSoft else Color.Transparent)
                                .clickable {
                                    audioManager.setSleepTimer(option)
                                    showSleepDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option.title,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) palette.onAccentContainer else palette.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text("关闭", color = palette.secondaryText)
                }
            }
        )
    }
}

@Composable
private fun PlaylistTrackRow(
    title: String,
    subtitle: String,
    masteryColor: Color,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(if (isCurrent) palette.accentSoft else palette.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.PlayCircleOutline,
            contentDescription = null,
            tint = if (isCurrent) palette.accent else palette.secondaryText,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = if (isCurrent) palette.onAccentContainer else palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = palette.secondaryText
            )
        }
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(masteryColor)
        )
    }
}

@Composable
private fun TransportIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = AppMotion.expressiveSpring(),
        label = "transportScale"
    )

    Box(
        modifier = Modifier
            .size(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(palette.surfaceContainer)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = palette.primaryText, modifier = Modifier.size(26.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicePickerBottomSheet(
    store: StudyStore,
    audioManager: AudioPlaybackManager,
    onOpenCustomSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val audioState by audioManager.uiState.collectAsState()

    DisposableEffect(Unit) {
        onDispose { audioManager.stopPreview() }
    }

    ModalBottomSheet(
        onDismissRequest = {
            audioManager.stopPreview()
            onDismiss()
        },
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = palette.gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "内置离线女声（魔笛16题专属 · 零流量秒播）",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
            }

            if (audioState.offlineVoices.isEmpty()) {
                EditorialCard {
                    Text(
                        text = "未检测到离线语音包，请使用包含语音包的 Release 安装包。",
                        fontSize = 13.5.sp,
                        color = palette.secondaryText
                    )
                }
            } else {
                audioState.offlineVoices.forEach { voice ->
                    VoiceRowItem(
                        voice = voice,
                        isSelected = audioState.activeVoice?.id == voice.id,
                        isPreviewing = audioState.isPreviewingVoiceId == voice.id,
                        onSelect = { audioManager.selectVoice(voice) },
                        onTogglePreview = {
                            if (audioState.isPreviewingVoiceId == voice.id) {
                                audioManager.stopPreview()
                            } else {
                                audioManager.previewVoice(voice)
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Cloud, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "在线大模型语音（全四套资料通用）",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .clickable {
                            audioManager.stopPreview()
                            onOpenCustomSettings()
                        }
                        .padding(horizontal = 11.dp, vertical = 5.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = palette.onAccentContainer, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("配置接口", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.onAccentContainer)
                }
            }

            val customVoice = audioState.customOnlineVoice
            if (customVoice != null) {
                VoiceRowItem(
                    voice = customVoice,
                    isSelected = audioState.activeVoice?.id == customVoice.id,
                    isPreviewing = audioState.isPreviewingVoiceId == customVoice.id,
                    onSelect = { audioManager.selectVoice(customVoice) },
                    onTogglePreview = {
                        if (audioState.isPreviewingVoiceId == customVoice.id) {
                            audioManager.stopPreview()
                        } else {
                            audioManager.previewVoice(customVoice)
                        }
                    }
                )
            } else {
                EditorialCard(cornerRadius = 18.dp, padding = 14.dp, onClick = {
                    audioManager.stopPreview()
                    onOpenCustomSettings()
                }) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AddCircle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "接入微软 Azure 晓晓 / 硅基 CosyVoice2 / OpenAI",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "配置后不仅可用于魔笛16题，还支持肖四主观题、背诵手册与习思想重点的在线朗读与本地缓存复用。",
                                fontSize = 11.5.sp,
                                color = palette.secondaryText,
                                lineHeight = 16.sp
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.secondaryText)
                    }
                }
            }

            Text(
                text = "内置离线女声「晴岚」专供魔笛16题零流量秒播；肖四、背诵手册、习思想统一采用在线大模型语音，按句 SHA-256 自动缓存并预加载下一句。",
                fontSize = 11.5.sp,
                color = palette.secondaryText,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun VoiceRowItem(
    voice: VoiceProfile,
    isSelected: Boolean,
    isPreviewing: Boolean,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit
) {
    val palette = LocalAppPalette.current
    EditorialCard(
        cornerRadius = 18.dp,
        padding = 14.dp,
        borderColor = if (isSelected) palette.accent else null,
        borderWidth = if (isSelected) 1.5.dp else 0.5.dp
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onSelect),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) palette.accent else palette.secondaryText.copy(alpha = 0.6f),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = voice.displayName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.width(6.dp))
                        CapsuleBadge(
                            text = voice.badge,
                            backgroundColor = if (voice.isOnline) Color(0xFF24639C) else Color(0xFF1F7F4D)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = voice.subtitle,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                        lineHeight = 17.sp
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isPreviewing) palette.accent else palette.accentSoft)
                    .clickable(onClick = onTogglePreview)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isPreviewing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (isPreviewing) palette.onAccent else palette.onAccentContainer,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = if (isPreviewing) "停止" else "试听",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPreviewing) palette.onAccent else palette.onAccentContainer
                )
            }
        }
    }
}

private fun formatTimer(seconds: Int): String = String.format("%02d:%02d", seconds / 60, seconds % 60)

private fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return if (m > 0) "${m}分${s}秒" else "${s}秒"
}
