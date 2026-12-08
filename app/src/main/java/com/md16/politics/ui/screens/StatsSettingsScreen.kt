package com.md16.politics.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.BackupManager
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusStore
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.AppThemePreference
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.StudyBackupPayload
import com.md16.politics.model.StudyBook
import com.md16.politics.model.SubjectCategory
import com.md16.politics.model.XiFocusSection
import com.md16.politics.model.Xiao4Set
import com.md16.politics.model.Xiao4Subject
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.FloatingToast
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.rememberToastController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun StatsSettingsScreen(
    store: StudyStore,
    xiao4Store: Xiao4Store,
    handbookStore: HandbookStore,
    xiFocusStore: XiFocusStore,
    audioManager: AudioPlaybackManager,
    hasMiniPlayer: Boolean
) {
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toast = rememberToastController()

    val studyState by store.state.collectAsState()
    val xiao4State by xiao4Store.state.collectAsState()
    val handbookState by handbookStore.state.collectAsState()
    val xiState by xiFocusStore.state.collectAsState()
    val audioState by audioManager.uiState.collectAsState()

    var selectedBook by rememberSaveable { mutableStateOf(StudyBook.MD16) }
    var showVoicePicker by remember { mutableStateOf(false) }
    var showCustomTTSSettings by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var pendingRestoreRaw by remember { mutableStateOf<String?>(null) }
    var pendingRestorePayload by remember { mutableStateOf<StudyBackupPayload?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val jsonText = BackupManager.exportJson(store, xiao4Store, handbookStore, xiFocusStore)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("无法打开目标文件进行写入")
                }
            }
            result.onSuccess {
                toast.show("已成功导出四书完整备份（已自动隐藏 API Key）", durationMs = 2400L)
            }.onFailure { err ->
                toast.show("导出失败：${err.message ?: "请重试"}", durationMs = 2600L)
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("无法读取所选备份文件")
                    raw to BackupManager.decodeJson(raw)
                }
            }
            parsed.onSuccess { (raw, payload) ->
                pendingRestoreRaw = raw
                pendingRestorePayload = payload
            }.onFailure { err ->
                toast.show("备份文件无效：${err.message ?: "格式错误"}", durationMs = 2600L)
            }
        }
    }

    val ratio = when (selectedBook) {
        StudyBook.MD16 -> store.overallProgressRatio(studyState)
        StudyBook.XIAO4 -> xiao4Store.overallProgressRatio(xiao4State)
        StudyBook.HANDBOOK -> handbookStore.overallProgressRatio(handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.overallProgressRatio(xiState)
    }
    val mastered = when (selectedBook) {
        StudyBook.MD16 -> store.countByMastery(MasteryLevel.MASTERED, studyState)
        StudyBook.XIAO4 -> xiao4Store.countByMastery(MasteryLevel.MASTERED, xiao4State)
        StudyBook.HANDBOOK -> handbookStore.countByMastery(MasteryLevel.MASTERED, handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.countByMastery(MasteryLevel.MASTERED, xiState)
    }
    val familiar = when (selectedBook) {
        StudyBook.MD16 -> store.countByMastery(MasteryLevel.FAMILIAR, studyState)
        StudyBook.XIAO4 -> xiao4Store.countByMastery(MasteryLevel.FAMILIAR, xiao4State)
        StudyBook.HANDBOOK -> handbookStore.countByMastery(MasteryLevel.FAMILIAR, handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.countByMastery(MasteryLevel.FAMILIAR, xiState)
    }
    val learning = when (selectedBook) {
        StudyBook.MD16 -> store.countByMastery(MasteryLevel.LEARNING, studyState)
        StudyBook.XIAO4 -> xiao4Store.countByMastery(MasteryLevel.LEARNING, xiao4State)
        StudyBook.HANDBOOK -> handbookStore.countByMastery(MasteryLevel.LEARNING, handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.countByMastery(MasteryLevel.LEARNING, xiState)
    }
    val unstarted = when (selectedBook) {
        StudyBook.MD16 -> store.countByMastery(MasteryLevel.UNSTARTED, studyState)
        StudyBook.XIAO4 -> xiao4Store.countByMastery(MasteryLevel.UNSTARTED, xiao4State)
        StudyBook.HANDBOOK -> handbookStore.countByMastery(MasteryLevel.UNSTARTED, handbookState)
        StudyBook.XI_FOCUS -> xiFocusStore.countByMastery(MasteryLevel.UNSTARTED, xiState)
    }
    val totalCount = when (selectedBook) {
        StudyBook.MD16 -> store.repository.allSubQuestions.size
        StudyBook.XIAO4 -> xiao4Store.repository.allSubItems.size
        StudyBook.HANDBOOK -> handbookStore.repository.topics.size
        StudyBook.XI_FOCUS -> xiFocusStore.repository.topics.size
    }
    val bookmarkedCount = when (selectedBook) {
        StudyBook.MD16 -> store.bookmarkedSubQuestions(studyState).size
        StudyBook.XIAO4 -> xiao4Store.bookmarkedItems(xiao4State).size
        StudyBook.HANDBOOK -> handbookStore.bookmarkedTopics(handbookState).size
        StudyBook.XI_FOCUS -> xiFocusStore.bookmarkedTopics(xiState).size
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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

            // Scalable Horizontal Book Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudyBook.entries.forEach { book ->
                    val selected = selectedBook == book
                    val icon = when (book) {
                        StudyBook.MD16 -> Icons.AutoMirrored.Filled.MenuBook
                        StudyBook.XIAO4 -> Icons.Filled.Description
                        StudyBook.HANDBOOK -> Icons.Filled.Book
                        StudyBook.XI_FOCUS -> Icons.Filled.Flag
                    }
                    val shape = RoundedCornerShape(11.dp)
                    Row(
                        modifier = Modifier
                            .clip(shape)
                            .background(if (selected) palette.accent else palette.surface)
                            .border(0.9.dp, if (selected) palette.accent else palette.border, shape)
                            .clickable { selectedBook = book }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else palette.primaryText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = book.statsShortTitle,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else palette.primaryText
                        )
                    }
                }
            }

            // Countdown & Mastery Hero Card
            val heroGradient = when (selectedBook) {
                StudyBook.MD16 -> listOf(Color(0xFF9C1F27), Color(0xFFC63A32))
                StudyBook.XIAO4 -> listOf(Color(0xFF1B6B50), Color(0xFF2A8C68))
                StudyBook.HANDBOOK -> listOf(Color(0xFF1E517B), Color(0xFF2E74A6))
                StudyBook.XI_FOCUS -> listOf(Color(0xFF8A3B12), Color(0xFFC05621))
            }
            val heroTitle = when (selectedBook) {
                StudyBook.MD16 -> "魔笛 16 题 · 掌握总览"
                StudyBook.XIAO4 -> "肖四主观题 · 掌握总览"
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
                StatPill("生疏", learning, MasteryLevel.LEARNING.displayColor(palette.isDark), Modifier.weight(1f))
                StatPill("模糊", familiar, MasteryLevel.FAMILIAR.displayColor(palette.isDark), Modifier.weight(1f))
                StatPill("已熟记", mastered, MasteryLevel.MASTERED.displayColor(palette.isDark), Modifier.weight(1f))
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
                            StudyBook.XIAO4 -> "肖四主观题 · 套卷与科目分布（共 ${xiao4Store.repository.allSubItems.size} 小问）"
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

                        StudyBook.XIAO4 -> {
                            Xiao4Set.entries.forEach { s ->
                                val info = xiao4Store.setProgress(s, xiao4State)
                                SubjectProgressBarRow(
                                    name = "终极预测${s.shortName}（第 34–38 题）",
                                    color = s.badgeColor,
                                    detail = "熟记 ${info.mastered}/${info.total} 小问",
                                    ratio = info.ratio
                                )
                            }
                            HorizontalDivider(color = palette.border, thickness = 0.8.dp)
                            Xiao4Subject.entries.forEach { sub ->
                                val info = xiao4Store.subjectProgress(sub, xiao4State)
                                SubjectProgressBarRow(
                                    name = sub.fullName,
                                    color = sub.badgeColor,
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
                        store.updateSettings(debounceMs = 300L) { it.copy(fontSizeScale = stepped) }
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
                                "支持微软 Azure / 硅基 CosyVoice2 / OpenAI（Key 硬件加密保护）"
                            },
                            fontSize = 12.sp,
                            color = if (studyState.settings.customTTS.isReady) palette.infoBlue else palette.secondaryText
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

            // Full Backup & Restore Card (all 4 books, API key stripped)
            EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Backup, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("数据备份与换机恢复", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "一键打包全部四本书的掌握状态、收藏、自定义挖空与个人笔记为 JSON 文件，换机或重装随时无损恢复；敏感 API Key 不会写入备份文件。",
                    fontSize = 11.5.sp,
                    color = palette.secondaryText,
                    lineHeight = 16.5.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.accentSoft)
                            .clickable { exportBackupLauncher.launch(BackupManager.suggestedFileName()) }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("导出备份", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.elevatedSurface)
                            .clickable { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("恢复备份", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                    }
                }
            }

            // Scalable Single Selected-Book Reset Button
            ResetDangerButton(
                title = "重置「${selectedBook.statsShortTitle}」的背诵进度",
                modifier = Modifier.fillMaxWidth()
            ) {
                showResetConfirm = true
            }
        }

        FloatingToast(
            message = toast.message,
            modifier = Modifier.align(Alignment.TopCenter)
        )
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

    val confirmPayload = pendingRestorePayload
    val confirmRaw = pendingRestoreRaw
    if (confirmPayload != null && confirmRaw != null) {
        AlertDialog(
            onDismissRequest = {
                pendingRestoreRaw = null
                pendingRestorePayload = null
            },
            containerColor = palette.surface,
            title = { Text("确认恢复此备份文件？", fontWeight = FontWeight.Bold, color = palette.primaryText) },
            text = {
                Text(
                    text = "将覆盖当前四本书的背诵进度、收藏、自定义挖空与笔记：\n" +
                        "• 魔笛16题：${confirmPayload.md16.progressById.size} 条记录\n" +
                        "• 肖四主观题：${confirmPayload.xiao4.progressById.size} 条记录\n" +
                        "• 背诵手册：${confirmPayload.handbook.progressById.size} 条记录\n" +
                        "• 习思想重点：${confirmPayload.xiFocus.progressById.size} 条记录\n\n" +
                        "本机已加密保存的在线语音 API Key 将自动保留。",
                    color = palette.secondaryText,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val result = runCatching {
                        BackupManager.restoreFromJson(confirmRaw, store, xiao4Store, handbookStore, xiFocusStore)
                    }
                    pendingRestoreRaw = null
                    pendingRestorePayload = null
                    result.onSuccess {
                        audioManager.refreshCustomVoiceAvailability()
                        toast.show("已成功恢复全部四书备份进度！", durationMs = 2400L)
                    }.onFailure { err ->
                        toast.show("恢复失败：${err.message ?: "请重试"}", durationMs = 2400L)
                    }
                }) {
                    Text("确认恢复", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingRestoreRaw = null
                    pendingRestorePayload = null
                }) {
                    Text("取消", color = palette.secondaryText)
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.surface,
            title = { Text("确认重置「${selectedBook.statsShortTitle}」背诵进度？", fontWeight = FontWeight.Bold, color = palette.primaryText) },
            text = { Text("仅清空「${selectedBook.statsShortTitle}」的掌握状态、收藏、自定义挖空与笔记，完全不影响其他资料板块。", color = palette.secondaryText) },
            confirmButton = {
                TextButton(onClick = {
                    when (selectedBook) {
                        StudyBook.MD16 -> store.resetAllProgress()
                        StudyBook.XIAO4 -> xiao4Store.resetAllProgress()
                        StudyBook.HANDBOOK -> handbookStore.resetAllProgress()
                        StudyBook.XI_FOCUS -> xiFocusStore.resetAllProgress()
                    }
                    showResetConfirm = false
                    toast.show("已重置「${selectedBook.statsShortTitle}」背诵进度")
                }) {
                    Text("确认清空", color = palette.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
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
    val dangerRed = palette.danger
    val shape = RoundedCornerShape(13.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, dangerRed.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, tint = dangerRed, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = dangerRed
        )
    }
}
