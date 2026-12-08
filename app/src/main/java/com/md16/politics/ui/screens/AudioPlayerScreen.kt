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
import androidx.compose.ui.graphics.Color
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
import com.md16.politics.ui.theme.CapsuleBadge
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette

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
    val speedPresets = listOf(0.8f, 0.9f, 1.0f, 1.15f, 1.3f)

    val captionListState = rememberLazyListState()
    LaunchedEffect(audioState.currentSegmentIndex) {
        if (audioState.segments.isNotEmpty() && audioState.currentSegmentIndex in audioState.segments.indices) {
            captionListState.animateScrollToItem(audioState.currentSegmentIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title Bar Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "魔笛16题 · 磨耳朵",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryText,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "选女声",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.accentSoft)
                    .clickable { showVoicePicker = true }
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "曲目表",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primaryText,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.surface)
                    .border(0.8.dp, palette.border, CircleShape)
                    .clickable { showPlaylistSheet = true }
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            )
        }

        // Voice Status Banner
        EditorialCard(cornerRadius = 15.dp, padding = 12.dp, onClick = { showVoicePicker = true }) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("当前朗读声音", fontSize = 11.sp, color = palette.secondaryText)
                        Spacer(Modifier.width(6.dp))
                        CapsuleBadge(
                            text = audioState.activeVoice?.badge ?: "离线真人感",
                            backgroundColor = if (audioState.isUsingCustomOnlineVoice) Color(0xFF24639C) else Color(0xFF2E8B57)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = audioState.activeVoice?.displayName ?: "星语 · 知性播音女声",
                        fontSize = 14.sp,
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
            EditorialCard(cornerRadius = 14.dp, padding = 12.dp) {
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
                        color = palette.accent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .clickable { showCustomTTSSettings = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                    Text(
                        text = "切回内置离线女声",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF2E8B57))
                            .clickable { audioManager.switchToDefaultOfflineVoice() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Now Playing Hero Card
        EditorialCard(cornerRadius = 18.dp, padding = 16.dp) {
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
                    textColor = palette.accent
                )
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

            Spacer(Modifier.height(10.dp))

            Text(
                text = activeTopic?.title.orEmpty(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText,
                lineHeight = 23.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "脑图主题：${activeSub.mindMapTitle}",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.secondaryText
            )

            Spacer(Modifier.height(12.dp))

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(palette.elevatedSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(audioState.progressFraction.coerceIn(0.03f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = when {
                        audioState.isSynthesizingOnline -> "正在合成在线语音并缓存…"
                        audioState.segments.isEmpty() -> "点击播放开始磨耳朵"
                        else -> "第 ${minOf(audioState.currentSegmentIndex + 1, audioState.segments.size)} / ${audioState.segments.size} 句"
                    },
                    fontSize = 11.5.sp,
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

        // Synchronized Captions Card
        EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ClosedCaption, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("实时同步字幕", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.gold)
                Spacer(Modifier.weight(1f))
                Text("轻点任意句跳转朗读", fontSize = 11.sp, color = palette.secondaryText)
            }

            Spacer(Modifier.height(10.dp))

            // Fixed 185.dp container across both idle and active states so tapping Play never jumps the transport controls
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
                            lineHeight = 21.sp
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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(audioState.segments, key = { idx, seg -> "${idx}_${seg.startSec}" }) { idx, seg ->
                            val isCurrent = idx == audioState.currentSegmentIndex && (audioState.isPlaying || audioState.isPaused)
                            Text(
                                text = seg.displayText,
                                fontSize = 13.5.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) palette.accent else palette.secondaryText,
                                lineHeight = 20.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) palette.accentSoft else Color.Transparent)
                                    .clickable { audioManager.jumpToSegment(idx) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Transport Controls Card
        EditorialCard(cornerRadius = 18.dp, padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(palette.elevatedSurface)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            audioManager.playPreviousTrack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "上一问", tint = palette.primaryText, modifier = Modifier.size(26.dp))
                }

                Spacer(Modifier.width(26.dp))

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            audioManager.togglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "播放/暂停",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(Modifier.width(26.dp))

                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(palette.elevatedSurface)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            audioManager.playNextTrack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "下一问", tint = palette.primaryText, modifier = Modifier.size(26.dp))
                }
            }

            Spacer(Modifier.height(14.dp))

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
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.elevatedSurface)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val all = AudioLoopMode.entries
                            val next = all[(all.indexOf(loopMode) + 1) % all.size]
                            store.updateSettings { it.copy(audioLoopMode = next) }
                        }
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(loopIcon, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(loopMode.shortLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                }

                val activeTimer = audioState.sleepTimerOption != SleepTimerOption.OFF
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (activeTimer) palette.gold else palette.elevatedSurface)
                        .clickable { showSleepDialog = true }
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (activeTimer) Icons.Filled.Bedtime else Icons.Filled.Timer,
                        contentDescription = null,
                        tint = if (activeTimer) Color.White else palette.primaryText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = audioState.sleepTimerOption.shortTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeTimer) Color.White else palette.primaryText
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.elevatedSurface)
                        .clickable { showPlaylistSheet = true }
                        .padding(vertical = 9.dp),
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

        // Speed & Scope Card
        EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("朗读语速", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                Spacer(Modifier.weight(1f))
                Text(
                    text = String.format("%.2gx", studyState.settings.speechRateMultiplier),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                speedPresets.forEach { preset ->
                    val selected = kotlin.math.abs(studyState.settings.speechRateMultiplier - preset) < 0.03f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) palette.accent else palette.elevatedSurface)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                store.updateSettings { it.copy(speechRateMultiplier = preset) }
                                audioManager.applyAudioSettingsChange()
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format("%.2gx", preset),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else palette.primaryText
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = palette.border, thickness = 0.8.dp)
            Spacer(Modifier.height(12.dp))

            Text("听背内容范围", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AudioPlayScope.entries.forEach { playScope ->
                    val selected = studyState.settings.audioScope == playScope
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) palette.accent else palette.elevatedSurface)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                store.updateSettings { it.copy(audioScope = playScope) }
                                audioManager.applyAudioSettingsChange()
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = playScope.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else palette.primaryText
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "支持锁屏与后台连续播放，通勤、散步或睡前佩戴蓝牙耳机也可直接切题。",
                fontSize = 11.5.sp,
                color = palette.secondaryText
            )
        }

        Spacer(Modifier.height(12.dp))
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
            containerColor = palette.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    text = "魔笛16题 · 32小问队列",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(420.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    store.repository.topics.forEach { topic ->
                        item(key = "hdr_${topic.id}") {
                            Text(
                                text = "第 ${topic.id} 题 · ${topic.subjectCategory.shortName} · ${topic.shortTitle}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = topic.subjectCategory.badgeColor,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(topic.subQuestions, key = { _, sq -> sq.id }) { _, sq ->
                            val isCurrent = audioState.currentSubQuestion?.id == sq.id
                            val prog = store.progress(sq.id, studyState)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (isCurrent) palette.accentSoft else palette.elevatedSurface.copy(alpha = 0.6f))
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
                                        color = if (isCurrent) palette.accent else palette.primaryText,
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
            containerColor = palette.surface,
            title = { Text("睡前定时关闭", fontWeight = FontWeight.Bold, color = palette.primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SleepTimerOption.entries.forEach { option ->
                        val selected = audioState.sleepTimerOption == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) palette.accentSoft else Color.Transparent)
                                .clickable {
                                    audioManager.setSleepTimer(option)
                                    showSleepDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option.title,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) palette.accent else palette.primaryText,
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
        containerColor = palette.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = palette.gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "内置离线女声（零流量 · 秒播）",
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
                    text = "自定义在线大模型语音",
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
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("配置接口", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.accent)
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
                EditorialCard(cornerRadius = 14.dp, padding = 13.dp, onClick = {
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
        cornerRadius = 14.dp,
        padding = 13.dp,
        borderColor = if (isSelected) palette.accent else palette.border,
        borderWidth = if (isSelected) 1.5.dp else 0.8.dp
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
                            backgroundColor = if (voice.isOnline) Color(0xFF24639C) else Color(0xFF2E8B57)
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
                    tint = if (isPreviewing) Color.White else palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = if (isPreviewing) "停止" else "试听",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPreviewing) Color.White else palette.accent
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
