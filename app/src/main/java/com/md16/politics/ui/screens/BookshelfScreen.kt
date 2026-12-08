package com.md16.politics.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusStore
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.StudyBook
import com.md16.politics.ui.theme.AnimatedCircularProgress
import com.md16.politics.ui.theme.AnimatedLinearProgress
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.formatPercent

@Composable
fun BookshelfScreen(
    store: StudyStore,
    xiao4Store: Xiao4Store,
    handbookStore: HandbookStore,
    xiFocusStore: XiFocusStore,
    hasMiniPlayer: Boolean,
    onOpenBook: (StudyBook) -> Unit,
    onResumeMD16: (topicId: Int, subIndex: Int) -> Unit = { _, _ -> },
    onResumeXiao4: (questionId: String, subIndex: Int) -> Unit = { _, _ -> }
) {
    val palette = LocalAppPalette.current
    val studyState by store.state.collectAsState()
    val xiao4State by xiao4Store.state.collectAsState()
    val handbookState by handbookStore.state.collectAsState()
    val xiState by xiFocusStore.state.collectAsState()

    val md16Mastered = store.countByMastery(MasteryLevel.MASTERED, studyState)
    val md16Total = store.repository.allSubQuestions.size
    val xiao4Mastered = xiao4Store.countByMastery(MasteryLevel.MASTERED, xiao4State)
    val xiao4Total = xiao4Store.repository.allSubItems.size
    val handbookMastered = handbookStore.countByMastery(MasteryLevel.MASTERED, handbookState)
    val handbookTotal = handbookStore.repository.topics.size
    val xiMastered = xiFocusStore.countByMastery(MasteryLevel.MASTERED, xiState)
    val xiTotal = xiFocusStore.repository.topics.size

    val combinedTotal = (md16Total + xiao4Total + handbookTotal + xiTotal).coerceAtLeast(1)
    val combinedMastered = md16Mastered + xiao4Mastered + handbookMastered + xiMastered
    val combinedRatio = combinedMastered.toFloat() / combinedTotal.toFloat()

    // Quick-resume target: prioritize Xiao4 last studied (exam crunch), then MD16
    val resumeXiao4Item = xiao4State.lastStudiedSubQuestionId?.let { id ->
        xiao4Store.repository.allSubItems.firstOrNull { it.subQuestion.id == id }
    }
    val resumeMd16Item = studyState.lastStudiedSubQuestionId?.let { id ->
        store.repository.allSubQuestions.firstOrNull { it.id == id }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topInset + 14.dp,
            bottom = navInset + if (hasMiniPlayer) 168.dp else 102.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Header
        item(key = "header") {
            Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                Text(
                    text = "考研政治书架",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    color = palette.primaryText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "2027 冲刺背诵 · 四套独立资料库",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.secondaryText
                )
            }
        }

        // Material 3 Tonal Countdown & Mastery Overview Card
        item(key = "overview_hero") {
            EditorialCard(
                cornerRadius = 24.dp,
                padding = 18.dp,
                containerColor = palette.surface,
                borderColor = palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.14f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "2027 考研初试倒计时",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onAccentContainer,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.accentSoft)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        )

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${store.daysUntilExam(studyState)}",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primaryText,
                                letterSpacing = (-1).sp
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "天",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.secondaryText,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        Text(
                            text = "四书累计已熟记 $combinedMastered / $combinedTotal 项",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.secondaryText
                        )
                    }

                    Box(
                        modifier = Modifier.size(72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedCircularProgress(
                            progress = combinedRatio,
                            modifier = Modifier.size(72.dp),
                            strokeWidth = 7.dp,
                            trackColor = palette.surfaceContainer,
                            indicatorColor = palette.accent
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatPercent(combinedRatio),
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primaryText
                            )
                            Text(
                                text = "总熟记",
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                color = palette.secondaryText
                            )
                        }
                    }
                }

                // Quick-Resume Pill (when user has studied a question previously)
                if (resumeXiao4Item != null || resumeMd16Item != null) {
                    Spacer(Modifier.height(12.dp))
                    val resumeLabel = if (resumeXiao4Item != null) {
                        "继续背诵 · 肖四 ${resumeXiao4Item.question.shortCode}(${resumeXiao4Item.subQuestion.index})"
                    } else {
                        "继续背诵 · 魔笛 ${resumeMd16Item!!.shortCode} ${resumeMd16Item.mindMapTitle}"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.surfaceContainer)
                            .clickable {
                                if (resumeXiao4Item != null) {
                                    onResumeXiao4(resumeXiao4Item.question.id, resumeXiao4Item.subQuestion.index)
                                } else if (resumeMd16Item != null) {
                                    onResumeMD16(resumeMd16Item.topicId, resumeMd16Item.index)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = resumeLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Book 1: MD16
        item(key = "book_md16") {
            BookshelfBookCard(
                title = "魔笛 16 题",
                subtitle = "16 大题 · 32 小问 · 脑图与离线磨耳朵",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                mastered = md16Mastered,
                total = md16Total,
                bookmarked = store.bookmarkedSubQuestions(studyState).size,
                ratio = store.overallProgressRatio(studyState),
                unit = "小问",
                gradient = listOf(Color(0xFF9E1F28), Color(0xFFD03E36)),
                accentColor = palette.bookMd16Accent,
                onClick = { onOpenBook(StudyBook.MD16) }
            )
        }

        // Book 2: Xiao 4
        item(key = "book_xiao4") {
            BookshelfBookCard(
                title = "肖四主观题",
                subtitle = "4 套卷 · 20 大题 · 附录速背与参考答案挖空",
                icon = Icons.Filled.Description,
                mastered = xiao4Mastered,
                total = xiao4Total,
                bookmarked = xiao4Store.bookmarkedItems(xiao4State).size,
                ratio = xiao4Store.overallProgressRatio(xiao4State),
                unit = "小问",
                gradient = listOf(Color(0xFF146B4E), Color(0xFF28966F)),
                accentColor = palette.bookXiao4Accent,
                onClick = { onOpenBook(StudyBook.XIAO4) }
            )
        }

        // Book 3: Handbook
        item(key = "book_handbook") {
            BookshelfBookCard(
                title = "决战考前必背手册",
                subtitle = "全五科 · 55 核心考点 · 红字高频精背",
                icon = Icons.Filled.Book,
                mastered = handbookMastered,
                total = handbookTotal,
                bookmarked = handbookStore.bookmarkedTopics(handbookState).size,
                ratio = handbookStore.overallProgressRatio(handbookState),
                unit = "考点",
                gradient = listOf(Color(0xFF1C4F7C), Color(0xFF2F78B0)),
                accentColor = palette.bookHandbookAccent,
                onClick = { onOpenBook(StudyBook.HANDBOOK) }
            )
        }

        // Book 4: Xi Focus
        item(key = "book_xifocus") {
            BookshelfBookCard(
                title = "习思想重点整理",
                subtitle = "11 板块 · 19 专题 · 67 条时政要点",
                icon = Icons.Filled.Flag,
                mastered = xiMastered,
                total = xiTotal,
                bookmarked = xiFocusStore.bookmarkedTopics(xiState).size,
                ratio = xiFocusStore.overallProgressRatio(xiState),
                unit = "专题",
                gradient = listOf(Color(0xFF8C3B14), Color(0xFFC95C24)),
                accentColor = palette.bookXiFocusAccent,
                onClick = { onOpenBook(StudyBook.XI_FOCUS) }
            )
        }
    }
}

@Composable
private fun BookshelfBookCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    mastered: Int,
    total: Int,
    bookmarked: Int,
    ratio: Float,
    unit: String,
    gradient: List<Color>,
    accentColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current

    EditorialCard(cornerRadius = 22.dp, padding = 16.dp, onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(50.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Brush.linearGradient(gradient)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatPercent(ratio),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = if (palette.isDark) 0.18f else 0.11f))
                                .padding(horizontal = 8.5.dp, vertical = 2.5.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.secondaryText.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = subtitle,
                        fontSize = 12.5.sp,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                AnimatedLinearProgress(
                    progress = ratio,
                    height = 6.dp,
                    trackColor = palette.surfaceContainer,
                    fillBrush = Brush.horizontalGradient(gradient)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已熟记 $mastered/$total $unit",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.secondaryText
                    )
                    Spacer(Modifier.weight(1f))
                    if (bookmarked > 0) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.goldSoft)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = palette.gold,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "收藏 $bookmarked",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.gold
                            )
                        }
                    }
                }
            }
        }
    }
}
