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
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Cloud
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
import com.md16.politics.data.StudyStore
import com.md16.politics.model.AudioLoopMode
import com.md16.politics.model.AudioPlayScope
import com.md16.politics.model.SleepTimerOption
import com.md16.politics.model.VoiceProfile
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
    audioManager: AudioPlaybackManager
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val studyState by store.state.collectAsState()
    val audioState by audioManager.uiState.collectAsState()

    var showVoicePicker by remember { mutableStateOf(false) }
    var showCustomTTSSettings by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    val activeSub = audioState.currentSubQuestion ?: store.repository.allSubQuestions.firstOrNull() ?: return
    val activeTopic = store.repository.topic(activeSub.topicId)
    val speedPresets = remember { listOf(0.8f, 0.9f, 1.0f, 1.15f, 1.3f) }
    val speedSegments = remember {
        speedPresets.map { p -> SegmentItem(p, String.format("%.2gx", p)) }
    }
    val scopeSegments = remember {
        AudioPlayScope.entries.map { SegmentItem(it, it.title) }
    }

    val captionListState = rememberLazyListState()
    LaunchedEffect(audioState.currentSegmentIndex) {
        if (audioState.segments.isNotEmpty() && audioState.currentSegmentIndex in audioState.segments.indices) {
            captionListState.animateScrollToItem(audioState.currentSegmentIndex)
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
                text = "魔笛16题 · 磨耳朵",
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                color = palette.primaryText,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "选女声",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccentContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.accentSoft)
                    .clickable { showVoicePicker = true }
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

        // Voice Status Banner
        EditorialCard(cornerRadius = 18.dp, padding = 13.dp, onClick = { showVoicePicker = true }) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("当前朗读声音", fontSize = 11.sp, color = palette.secondaryText)
                        Spacer(Modifier.width(6.dp))
                        CapsuleBadge(
                            text = audioState.activeVoice?.badge ?: "离线真人感",
                            backgroundColor = if (audioState.isUsingCustomOnlineVoice) Color(0xFF24639C) else Color(0xFF1F7F4D)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = audioState.activeVoice?.displayName ?: "星语 · 知性播音女声",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                }
                Text("切换/试听", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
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
                    Text("在线语音请求失败", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.danger)
                }
                Spacer(Modifier.height(4.dp))
                Text(playbackError, fontSize = 12.sp, color = palette.secondaryText, lineHeight = 17.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "检查接口配置",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onAccentContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .clickable { showCustomTTSSettings = true }
                            .padding(horizontal = 11.dp, vertical = 5.5.dp)
                    )
                    Text(
                        text = "切回内置离线女声",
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

        // Now Playing Expressive Hero Card
        EditorialCard(
            cornerRadius = 22.dp,
            padding = 17.dp,
            borderColor = if (audioState.isPlaying) palette.accent.copy(alpha = 0.35f) else null
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (activeTopic != null) {
                    CapsuleBadge(
                        text = activeTopic.subjectCategory.shortName,
                        backgroundColor = activeTopic.subjectCategory.badgeColor
                    )
                    Spacer(Modifier.width(6.dp))
                }
                CapsuleBadge(
                    text = activeSub.shortCode,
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
                        Text("本问后停止", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.gold)
                    }
                }
            }

            Spacer(Modifier.height(11.dp))

            Text(
                text = activeTopic?.title.orEmpty(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText,
                lineHeight = 24.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "脑图主题：${activeSub.mindMapTitle}",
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
                        audioState.segments.isEmpty() -> "点击播放开始磨耳朵"
                        else -> "第 ${minOf(audioState.currentSegmentIndex + 1, audioState.segments.size)} / ${audioState.segments.size} 句"
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (audioState.isSynthesizingOnline) palette.accent else palette.secondaryText
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "预计约 ${formatDuration(activeSub.estimatedListenSeconds)}",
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
                            text = activeSub.question,
                            fontSize = 14.sp,
                            color = palette.primaryText,
                            lineHeight = 22.sp
                        )
                        Text(
                            text = "点击下方播放键开始磨耳朵，实时字幕将逐句高亮同步滚动。",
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
                        itemsIndexed(audioState.segments, key = { idx, seg -> "${idx}_${seg.startSec}" }) { idx, seg ->
                            val isCurrent = idx == audioState.currentSegmentIndex && (audioState.isPlaying || audioState.isPaused)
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

                    // Soft edge masks so lyrics glide gracefully in & out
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

        // Material 3 Expressive Transport Controls Card (Morphing Circle ↔ Squircle Play FAB!)
        EditorialCard(cornerRadius = 22.dp, padding = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportIconPill(
                    icon = Icons.Filled.SkipPrevious,
                    contentDescription = "上一问",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audioManager.playPreviousTrack()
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
                val playCorner by animateDpAsState(
                    targetValue = if (audioState.isPlaying) 22.dp else 36.dp,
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
                            audioManager.togglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = audioState.isPlaying,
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
                    contentDescription = "下一问",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audioManager.playNextTrack()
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
                    Text(loopMode.shortLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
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
                        text = "换题(${audioManager.currentPlaylistQueue().size})",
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
                text = "支持锁屏与后台连续播放，通勤、散步或睡前佩戴蓝牙耳机也可直接切题。",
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
                    text = "魔笛16题 · 32小问队列",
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
                    store.repository.topics.forEach { topic ->
                        item(key = "hdr_${topic.id}") {
                            Text(
                                text = "第 ${topic.id} 题 · ${topic.subjectCategory.shortName} · ${topic.shortTitle}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = topic.subjectCategory.badgeColor.adaptiveTint(palette.isDark),
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(topic.subQuestions, key = { _, sq -> sq.id }) { _, sq ->
                            val isCurrent = audioState.currentSubQuestion?.id == sq.id
                            val prog = store.progress(sq.id, studyState)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (isCurrent) palette.accentSoft else palette.surface)
                                    .clickable {
                                        audioManager.play(sq)
                                        showPlaylistSheet = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isCurrent && audioState.isPlaying) Icons.Filled.GraphicEq else Icons.Filled.PlayCircleOutline,
                                    contentDescription = null,
                                    tint = if (isCurrent) palette.accent else palette.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${sq.shortCode} · ${sq.mindMapTitle}",
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCurrent) palette.onAccentContainer else palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sq.characterCount} 字 · ${prog.mastery.title}",
                                        fontSize = 11.sp,
                                        color = palette.secondaryText
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(prog.mastery.displayColor(palette.isDark))
                                )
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
                    text = "内置离线女声（零流量 · 秒播）",
                    fontSize = 15.5.sp,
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
                    text = "自定义在线大模型语音",
                    fontSize = 15.5.sp,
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
                                text = "填入官方 API Key 即可体验真人播音级自然语调，播过的句子自动缓存在本地离线复用。",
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
                text = "内置离线包已优化长句自然断句与呼吸停顿；自定义在线模式按句自动 SHA-256 缓存并预加载下一句。",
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
