package com.md16.politics.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.XiFocusStore
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.XiFocusSection
import com.md16.politics.model.XiFocusTopic
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import kotlin.math.roundToInt

@Composable
fun XiFocusListScreen(
    xiFocusStore: XiFocusStore,
    hasMiniPlayer: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenTopic: (topicId: String) -> Unit
) {
    val palette = LocalAppPalette.current
    val state by xiFocusStore.state.collectAsState()

    var selectedSection by rememberSaveable { mutableStateOf<XiFocusSection?>(null) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var onlyUnmastered by rememberSaveable { mutableStateOf(false) }

    val filteredTopics = remember(state, selectedSection, searchText, onlyUnmastered) {
        val query = searchText.trim()
        xiFocusStore.repository.topics.filter { topic ->
            if (selectedSection != null && topic.sectionCategory != selectedSection) return@filter false
            if (onlyUnmastered && xiFocusStore.progress(topic.id, state).mastery == MasteryLevel.MASTERED) {
                return@filter false
            }
            if (query.isEmpty()) return@filter true
            if (topic.title.contains(query, ignoreCase = true) ||
                topic.section.contains(query, ignoreCase = true) ||
                topic.sectionTitle.contains(query, ignoreCase = true) ||
                topic.shortCode.contains(query, ignoreCase = true)
            ) {
                return@filter true
            }
            topic.points.any { pt ->
                pt.label.contains(query, ignoreCase = true) || pt.text.contains(query, ignoreCase = true)
            }
        }
    }

    val masteredCount = xiFocusStore.countByMastery(MasteryLevel.MASTERED, state)
    val totalCount = xiFocusStore.repository.topics.size
    val totalPoints = xiFocusStore.repository.totalPointsCount
    val overallPercent = (xiFocusStore.overallProgressRatio(state) * 100f).roundToInt()
    val xiAccent = palette.terracotta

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回书架",
                            tint = palette.primaryText
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = "习思想重点",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.primaryText
                )
            }
        }

        item {
            SearchField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = "搜板块、专题或高频关键词…"
            )
        }

        item {
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                tint = xiAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "习思想高频重点整理",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "11 大板块 · $totalCount 专题 · $totalPoints 条要点 · 熟记 $masteredCount/$totalCount",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                    Text(
                        text = "$overallPercent%",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = xiAccent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.terracottaSoft)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill(
                    title = "全部 ($totalCount)",
                    selected = selectedSection == null,
                    tint = palette.accent,
                    onClick = { selectedSection = null }
                )
                XiFocusSection.entries.forEach { section ->
                    val count = xiFocusStore.repository.topicsIn(section).size
                    FilterChipPill(
                        title = "${section.shortName} ($count)",
                        selected = selectedSection == section,
                        tint = section.badgeColor,
                        onClick = {
                            selectedSection = if (selectedSection == section) null else section
                        }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "显示 ${filteredTopics.size} 个专题",
                    fontSize = 12.sp,
                    color = palette.secondaryText
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onlyUnmastered = !onlyUnmastered }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (onlyUnmastered) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (onlyUnmastered) palette.accent else palette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "未熟记",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (onlyUnmastered) palette.accent else palette.secondaryText
                    )
                }
            }
        }

        if (filteredTopics.isEmpty()) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "没有找到匹配的习思想专题",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "试试搜索「十五五」「新质生产力」「正确政绩观」「内涵式发展」",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                }
            }
        } else {
            items(filteredTopics, key = { it.id }) { topic ->
                XiFocusTopicCardItem(
                    topic = topic,
                    progress = xiFocusStore.progress(topic.id, state),
                    onClick = { onOpenTopic(topic.id) }
                )
            }
        }
    }
}

@Composable
private fun XiFocusTopicCardItem(
    topic: XiFocusTopic,
    progress: com.md16.politics.model.SubQuestionProgress,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current

    EditorialCard(cornerRadius = 15.dp, padding = 13.dp, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(topic.sectionCategory.badgeColor),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = topic.section.take(2),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Text(
                    text = String.format("%02d", topic.number),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = topic.sectionTitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = topic.sectionCategory.badgeColor
                    )
                    Spacer(Modifier.weight(1f))
                    if (progress.isBookmarked) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(progress.mastery.displayColor(palette.isDark))
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = progress.mastery.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = progress.mastery.displayColor(palette.isDark)
                    )
                }

                Spacer(Modifier.height(5.dp))

                Text(
                    text = topic.title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText,
                    lineHeight = 20.sp
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    text = "${topic.points.size} 条重点 · ${topic.clozeCount} 个挖空词",
                    fontSize = 11.sp,
                    color = palette.secondaryText
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.secondaryText.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 12.dp).size(18.dp)
            )
        }
    }
}
