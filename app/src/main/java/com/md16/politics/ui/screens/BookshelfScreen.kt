package com.md16.politics.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusStore
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.StudyBook
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import kotlin.math.roundToInt

@Composable
fun BookshelfScreen(
    store: StudyStore,
    xiao4Store: Xiao4Store,
    handbookStore: HandbookStore,
    xiFocusStore: XiFocusStore,
    hasMiniPlayer: Boolean,
    onOpenBook: (StudyBook) -> Unit
) {
    val palette = LocalAppPalette.current
    val studyState by store.state.collectAsState()
    val xiao4State by xiao4Store.state.collectAsState()
    val handbookState by handbookStore.state.collectAsState()
    val xiState by xiFocusStore.state.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = if (hasMiniPlayer) 92.dp else 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Text(
                text = "考研政治书架",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryText
            )
        }

        // Exam countdown header
        item {
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2027 考研政治冲刺背诵",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "4 套独立资料 · 各自独立目录、收藏与本地存档",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text("距初试 ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                        Text(
                            text = "${store.daysUntilExam(studyState)}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accent
                        )
                        Text(" 天", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                    }
                }
            }
        }

        // Book 1: MD16
        item {
            BookshelfBookCard(
                title = "魔笛 16 题",
                subtitle = "《米神魔笛分析背诵 16 题》 · 16 大题 / 32 小问",
                tags = listOf("树状脑图", "支持磨耳朵"),
                icon = Icons.AutoMirrored.Filled.MenuBook,
                mastered = store.countByMastery(MasteryLevel.MASTERED, studyState),
                total = store.repository.allSubQuestions.size,
                bookmarked = store.bookmarkedSubQuestions(studyState).size,
                ratio = store.overallProgressRatio(studyState),
                unit = "小问",
                gradient = listOf(Color(0xFF9C1F27), Color(0xFFC63A32)),
                accentColor = palette.bookMd16Accent,
                onClick = { onOpenBook(StudyBook.MD16) }
            )
        }

        // Book 2: Xiao 4
        item {
            BookshelfBookCard(
                title = "肖四主观题",
                subtitle = "《2027 终极预测 4 套卷》 · 4 套卷 / 20 大题 / 40 小问",
                tags = listOf("含附录背诵提纲", "去材料纯精背"),
                icon = Icons.Filled.Description,
                mastered = xiao4Store.countByMastery(MasteryLevel.MASTERED, xiao4State),
                total = xiao4Store.repository.allSubItems.size,
                bookmarked = xiao4Store.bookmarkedItems(xiao4State).size,
                ratio = xiao4Store.overallProgressRatio(xiao4State),
                unit = "小问",
                gradient = listOf(Color(0xFF1B6B50), Color(0xFF2A8C68)),
                accentColor = palette.bookXiao4Accent,
                onClick = { onOpenBook(StudyBook.XIAO4) }
            )
        }

        // Book 3: Handbook
        item {
            BookshelfBookCard(
                title = "决战考前必背手册",
                subtitle = "《冲刺阶段必背手册》 · 全五科 / 55 考点",
                tags = listOf("红字核心必背", "静默文字精背"),
                icon = Icons.Filled.Book,
                mastered = handbookStore.countByMastery(MasteryLevel.MASTERED, handbookState),
                total = handbookStore.repository.topics.size,
                bookmarked = handbookStore.bookmarkedTopics(handbookState).size,
                ratio = handbookStore.overallProgressRatio(handbookState),
                unit = "考点",
                gradient = listOf(Color(0xFF1E517B), Color(0xFF2E74A6)),
                accentColor = palette.bookHandbookAccent,
                onClick = { onOpenBook(StudyBook.HANDBOOK) }
            )
        }

        // Book 4: Xi Focus
        item {
            BookshelfBookCard(
                title = "习思想重点整理",
                subtitle = "《习思想时政高频重点》 · 11 板块 / 19 专题 / 67 要点",
                tags = listOf("时政高频考点", "静默文字精背"),
                icon = Icons.Filled.Flag,
                mastered = xiFocusStore.countByMastery(MasteryLevel.MASTERED, xiState),
                total = xiFocusStore.repository.topics.size,
                bookmarked = xiFocusStore.bookmarkedTopics(xiState).size,
                ratio = xiFocusStore.overallProgressRatio(xiState),
                unit = "专题",
                gradient = listOf(Color(0xFF8A3B12), Color(0xFFC05621)),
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
    tags: List<String>,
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
    val primaryColor = accentColor

    EditorialCard(cornerRadius = 17.dp, padding = 14.dp, onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(gradient)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(ratio * 100f).roundToInt()}%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = primaryColor
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.secondaryText.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                        lineHeight = 17.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tags.forEach { tag ->
                            Text(
                                text = tag,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(primaryColor.copy(alpha = if (palette.isDark) 0.18f else 0.11f))
                                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.elevatedSurface)
                ) {
                    if (ratio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceIn(0.04f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(gradient))
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = palette.secondaryText,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "已熟记 $mastered/$total $unit",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.secondaryText
                    )
                    Spacer(Modifier.weight(1f))
                    if (bookmarked > 0) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "收藏 $bookmarked",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.gold
                        )
                    }
                }
            }
        }
    }
}
