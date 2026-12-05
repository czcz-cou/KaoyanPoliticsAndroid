package com.md16.politics.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusStore
import com.md16.politics.model.AppThemePreference
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.StudyBook
import com.md16.politics.model.SubjectCategory
import com.md16.politics.model.XiFocusSection
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun StatsSettingsScreen(
    store: StudyStore,
    handbookStore: HandbookStore,
    xiFocusStore: XiFocusStore,
    audioManager: AudioPlaybackManager,
    hasMiniPlayer: Boolean
) {
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    val studyState by store.state.collectAsState()
    val handbookState by handbookStore.state.collectAsState()
    val xiState by xiFocusStore.state.collectAsState()
    val audioState by audioManager.uiState.collectAsState()

    var selectedBook by rememberSaveable { mutableStateOf(StudyBook.MD16) }
    var showVoicePicker by remember { mutableStateOf(false) }
    var showCustomTTSSettings by remember { mutableStateOf(false) }
    var showResetMD16Confirm by remember { mutableStateOf(false) }
    var showResetHandbookConfirm by remember { mutableStateOf(false) }
    var showResetXiFocusConfirm by remember { mutableStateOf(false) }

    val ratio = when (selectedBook) {
        StudyBook.MD16 -> store.overallProgressRatio(studyState)
        StudyBook.HANDBOOK -> handbookStore.overallProgressRatio(handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.overallProgressRatio(xiState)
    }
    val mastered = when (selectedBook) {
        StudyBook.MD16 -> store.countByMastery(MasteryLevel.MASTERED, studyState)
        StudyBook.HANDBOOK -> handbookStore.countByMastery(MasteryLevel.MASTERED, handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.countByMastery(MasteryLevel.MASTERED, xiState)
    }
    val familiar = when (selectedBook) {
        StudyBook.MD16 -> store.countByMastery(MasteryLevel.FAMILIAR, studyState)
        StudyBook.HANDBOOK -> handbookStore.countByMastery(MasteryLevel.FAMILIAR, handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.countByMastery(MasteryLevel.FAMILIAR, xiState)
    }
    val learning = when (selectedBook) {
        StudyBook.MD16 -> store.countByMastery(MasteryLevel.LEARNING, studyState)
        StudyBook.HANDBOOK -> handbookStore.countByMastery(MasteryLevel.LEARNING, handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.countByMastery(MasteryLevel.LEARNING, xiState)
    }
    val unstarted = when (selectedBook) {
        StudyBook.MD16 -> store.countByMastery(MasteryLevel.UNSTARTED, studyState)
        StudyBook.HANDBOOK -> handbookStore.countByMastery(MasteryLevel.UNSTARTED, handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.countByMastery(MasteryLevel.UNSTARTED, xiState)
    }
    val totalCount = when (selectedBook) {
        StudyBook.MD16 -> store.repository.allSubQuestions.size
        StudyBook.HANDBOOK -> handbookStore.repository.topics.size
        StudyBook.XI_FOCUS -> xiFocusStore.repository.topics.size
    }
    val bookmarkedCount = when (selectedBook) {
        StudyBook.MD16 -> store.bookmarkedSubQuestions(studyState).size
        StudyBook.HANDBOOK -> handbookStore.bookmarkedTopics(handbookState).size
        StudyBook.XI_FOCUS -> xiFocusStore.bookmarkedTopics(xiState).size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (hasMiniPlayer) 92.dp else 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "进度与设置",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.primaryText
        )

        // 3-Way Book Switcher
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StudyBook.entries.forEach { book ->
                val selected = selectedBook == book
                val shape = RoundedCornerShape(11.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (selected) palette.accent else palette.surface)
                        .border(0.9.dp, if (selected) palette.accent else palette.border, shape)
                        .clickable { selectedBook = book }
                        .padding(vertical = 9.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = book.statsShortTitle,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Countdown & Mastery Hero Card
        val heroGradient = when (selectedBook) {
            StudyBook.MD16 -> listOf(Color(0xFF9C1F27), Color(0xFFC63A32))
            StudyBook.HANDBOOK -> listOf(Color(0xFF1E517B), Color(0xFF2E74A6))
            StudyBook.XI_FOCUS -> listOf(Color(0xFF8A3B12), Color(0xFFC05621))
        }
        val heroTitle = when (selectedBook) {
            StudyBook.MD16 -> "魔笛 16 题 · 掌握总览"
            StudyBook.HANDBOOK -> "决战考前必背手册 · 掌握总览"
            StudyBook.XI_FOCUS -> "习思想重点整理 · 掌握总览"
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(heroGradient))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = heroTitle,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )

                Row(verticalAlignment = Alignment.Bottom) {
                    Text("距初试", fontSize = 14.sp, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(bottom = 4.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${store.daysUntilExam(studyState)}",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("天", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(bottom = 4.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("熟记 $mastered/$totalCount", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.92f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("收藏 $bookmarkedCount", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.92f))
                    }
                }
            }

            Box(modifier = Modifier.size(82.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(82.dp)) {
                    val stroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = Color.White.copy(alpha = 0.22f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = Color(0xFFFAD782),
                        startAngle = -90f,
                        sweepAngle = 360f * ratio,
                        useCenter = false,
                        style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${(ratio * 100f).roundToInt()}%",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text("掌握度", fontSize = 10.sp, color = Color.White.copy(alpha = 0.88f))
                }
            }
        }

        // 4 Status Breakdown Pills
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill("生疏", learning, MasteryLevel.LEARNING.tintColor, Modifier.weight(1f))
            StatPill("模糊", familiar, MasteryLevel.FAMILIAR.tintColor, Modifier.weight(1f))
            StatPill("已熟记", mastered, MasteryLevel.MASTERED.tintColor, Modifier.weight(1f))
            StatPill("未标记", unstarted, palette.secondaryText, Modifier.weight(1f))
        }

        // Category Progress Bars
        EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.GridView, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when (selectedBook) {
                        StudyBook.MD16 -> "魔笛16题 · 五科掌握分布（共 32 小问）"
                        StudyBook.HANDBOOK -> "背诵手册 · 五科掌握分布（共 55 考点）"
                        StudyBook.XI_FOCUS -> "习思想重点 · 11 板块掌握分布（共 ${xiFocusStore.repository.topics.size} 专题）"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (selectedBook) {
                    StudyBook.MD16 -> {
                        SubjectCategory.entries.forEach { cat ->
                            val info = store.subjectProgress(cat, studyState)
                            SubjectProgressBarRow(
                                name = cat.fullName,
                                color = cat.badgeColor,
                                detail = "熟记 ${info.mastered}/${info.total} 小问",
                                ratio = info.ratio
                            )
                        }
                    }

                    StudyBook.HANDBOOK -> {
                        HandbookSubject.entries.forEach { cat ->
                            val info = handbookStore.subjectProgress(cat, handbookState)
                            SubjectProgressBarRow(
                                name = cat.fullName,
                                color = cat.badgeColor,
                                detail = "熟记 ${info.mastered}/${info.total} 考点",
                                ratio = info.ratio
                            )
                        }
                    }

                    StudyBook.XI_FOCUS -> {
                        XiFocusSection.entries.forEach { sec ->
                            val info = xiFocusStore.sectionProgress(sec, xiState)
                            SubjectProgressBarRow(
                                name = sec.fullName,
                                color = sec.badgeColor,
                                detail = "熟记 ${info.mastered}/${info.total} 专题",
                                ratio = info.ratio
                            )
                        }
                    }
                }
            }
        }

        // Appearance Settings
        EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.FormatSize, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("护眼外观与排版", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
            }
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemePreference.entries.forEach { pref ->
                    val selected = studyState.settings.themePreference == pref
                    val icon = when (pref) {
                        AppThemePreference.PAPER -> Icons.Filled.Book
                        AppThemePreference.LIGHT -> Icons.Filled.LightMode
                        AppThemePreference.DARK -> Icons.Filled.DarkMode
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) palette.accent else palette.elevatedSurface)
                            .clickable { store.updateSettings { it.copy(themePreference = pref) } }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(icon, contentDescription = null, tint = if (selected) Color.White else palette.primaryText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(pref.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else palette.primaryText)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = palette.border, thickness = 0.8.dp)
            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Text("背诵字号大小", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
                Spacer(Modifier.weight(1f))
                Text("${(studyState.settings.fontSizeScale * 100f).roundToInt()}%", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.accent)
            }
            Slider(
                value = studyState.settings.fontSizeScale,
                onValueChange = { value ->
                    val stepped = (value * 20f).roundToInt() / 20f
                    store.updateSettings { it.copy(fontSizeScale = stepped) }
                },
                valueRange = 0.85f..1.25f,
                steps = 7,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
            Text(
                text = "预览：任何成功的实践都是真理与价值的统一。",
                fontSize = (16.5f * studyState.settings.fontSizeScale).sp,
                color = palette.primaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.elevatedSurface.copy(alpha = 0.65f))
                    .padding(10.dp)
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = palette.border, thickness = 0.8.dp)
            Spacer(Modifier.height(6.dp))

            SettingsSwitchRow(
                title = "全文模式高亮挖空词",
                subtitle = "精读时用底色标出当前生效的挖空关键词",
                checked = studyState.settings.highlightKeywordsInFullMode,
                onCheckedChange = { checked -> store.updateSettings { it.copy(highlightKeywordsInFullMode = checked) } }
            )

            SettingsSwitchRow(
                title = "仅显示我的自定义挖空",
                subtitle = "开启后关闭系统默认高亮与默认挖空，由你在段落中自行划选挖空",
                checked = studyState.settings.useOnlyCustomCloze,
                onCheckedChange = { checked -> store.updateSettings { it.copy(useOnlyCustomCloze = checked) } }
            )

            SettingsSwitchRow(
                title = "默认展开速记脑图（魔笛16题）",
                subtitle = "进入魔笛16题时先展示脑图框架",
                checked = studyState.settings.autoExpandMindMap,
                onCheckedChange = { checked -> store.updateSettings { it.copy(autoExpandMindMap = checked) } }
            )
        }

        // Voice & Exam Date Settings
        EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("语音与备考目标", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
            }
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showVoicePicker = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("磨耳朵朗读声音", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.primaryText)
                    Text(
                        text = audioState.activeVoice?.displayName ?: "点击选择声音",
                        fontSize = 12.sp,
                        color = palette.accent
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.secondaryText)
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = palette.border, thickness = 0.8.dp)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCustomTTSSettings = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("自定义在线语音接口（＋本地缓存）", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.primaryText)
                    Text(
                        text = if (studyState.settings.customTTS.isReady) {
                            studyState.settings.customTTS.effectiveDisplayName
                        } else {
                            "支持微软 Azure / 硅基 CosyVoice2 / OpenAI"
                        },
                        fontSize = 12.sp,
                        color = if (studyState.settings.customTTS.isReady) Color(0xFF24639C) else palette.secondaryText
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.secondaryText)
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = palette.border, thickness = 0.8.dp)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val current = runCatching { LocalDate.parse(studyState.settings.examDateIso) }
                            .getOrDefault(LocalDate.of(2026, 12, 19))
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = LocalDate.of(y, m + 1, d).toString()
                                store.updateSettings { it.copy(examDateIso = picked) }
                            },
                            current.year,
                            current.monthValue - 1,
                            current.dayOfMonth
                        ).show()
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("2027 考研初试日期", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.primaryText)
                    Text("用于上方考研倒计时", fontSize = 11.5.sp, color = palette.secondaryText)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.elevatedSurface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = studyState.settings.examDateIso,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText
                    )
                }
            }
        }

        // Separate 3-Book Reset Buttons
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResetDangerButton("重置16题", Modifier.weight(1f)) { showResetMD16Confirm = true }
            ResetDangerButton("重置手册", Modifier.weight(1f)) { showResetHandbookConfirm = true }
            ResetDangerButton("重置习思想", Modifier.weight(1f)) { showResetXiFocusConfirm = true }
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

    if (showResetMD16Confirm) {
        AlertDialog(
            onDismissRequest = { showResetMD16Confirm = false },
            containerColor = palette.surface,
            title = { Text("确认重置「魔笛16题」背诵进度？", fontWeight = FontWeight.Bold, color = palette.primaryText) },
            text = { Text("仅清空魔笛16题（32小问）的掌握状态、收藏、挖空与笔记，不影响背诵手册和习思想重点。", color = palette.secondaryText) },
            confirmButton = {
                TextButton(onClick = {
                    store.resetAllProgress()
                    showResetMD16Confirm = false
                }) {
                    Text("确认清空", color = Color(0xFFD94141), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetMD16Confirm = false }) {
                    Text("取消", color = palette.secondaryText)
                }
            }
        )
    }

    if (showResetHandbookConfirm) {
        AlertDialog(
            onDismissRequest = { showResetHandbookConfirm = false },
            containerColor = palette.surface,
            title = { Text("确认重置「背诵手册」背诵进度？", fontWeight = FontWeight.Bold, color = palette.primaryText) },
            text = { Text("仅清空背诵手册（55考点）的掌握状态、收藏、挖空与笔记，不影响魔笛16题和习思想重点。", color = palette.secondaryText) },
            confirmButton = {
                TextButton(onClick = {
                    handbookStore.resetAllProgress()
                    showResetHandbookConfirm = false
                }) {
                    Text("确认清空", color = Color(0xFFD94141), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetHandbookConfirm = false }) {
                    Text("取消", color = palette.secondaryText)
                }
            }
        )
    }

    if (showResetXiFocusConfirm) {
        AlertDialog(
            onDismissRequest = { showResetXiFocusConfirm = false },
            containerColor = palette.surface,
            title = { Text("确认重置「习思想重点」背诵进度？", fontWeight = FontWeight.Bold, color = palette.primaryText) },
            text = { Text("仅清空习思想重点（19专题）的掌握状态、收藏、挖空与笔记，不影响魔笛16题和背诵手册。", color = palette.secondaryText) },
            confirmButton = {
                TextButton(onClick = {
                    xiFocusStore.resetAllProgress()
                    showResetXiFocusConfirm = false
                }) {
                    Text("确认清空", color = Color(0xFFD94141), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetXiFocusConfirm = false }) {
                    Text("取消", color = palette.secondaryText)
                }
            }
        )
    }
}

@Composable
private fun StatPill(title: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(palette.surface)
            .border(0.8.dp, palette.border, shape)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("$count", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = color)
        Spacer(Modifier.height(2.dp))
        Text(title, fontSize = 11.sp, color = palette.secondaryText)
    }
}

@Composable
private fun SubjectProgressBarRow(name: String, color: Color, detail: String, ratio: Float) {
    val palette = LocalAppPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(name, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText, modifier = Modifier.weight(1f))
            Text(detail, fontSize = 11.sp, color = palette.secondaryText)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(palette.elevatedSurface)
        ) {
            if (ratio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0.04f, 1f))
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.primaryText)
            Text(subtitle, fontSize = 11.5.sp, color = palette.secondaryText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
        )
    }
}

@Composable
private fun ResetDangerButton(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val dangerRed = Color(0xFFD94141)
    val shape = RoundedCornerShape(13.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, dangerRed.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, tint = dangerRed, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            text = title,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = dangerRed,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
