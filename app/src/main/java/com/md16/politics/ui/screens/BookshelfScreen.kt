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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "考研政治书架",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryText
            )
        }

        // Clean frameless countdown strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "2027 冲刺 · 四套独立资料",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.secondaryText
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .padding(horizontal = 10.dp, vertical = 4.5.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text("距初试 ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                    Text(
                        text = "${store.daysUntilExam(studyState)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.accent
                    )
                    Text(" 天", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                }
            }
        }

        // Book 1: MD16
        item {
            BookshelfBookCard(
                title = "魔笛 16 题",
                subtitle = "16 大题 · 32 小问 · 脑图与离线磨耳朵",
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
                subtitle = "4 套卷 · 20 大题 · 附录速背与参考答案挖空",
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
                subtitle = "全五科 · 55 核心考点 · 红字高频精背",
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
                subtitle = "11 板块 · 19 专题 · 67 条时政要点",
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

    EditorialCard(cornerRadius = 16.dp, padding = 15.dp, onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(gradient)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }

                Spacer(Modifier.width(13.dp))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            color = accentColor
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.secondaryText.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(palette.elevatedSurface)
                ) {
                    if (ratio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceIn(0.04f, 1f))
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(gradient))
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已熟记 $mastered/$total $unit",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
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
