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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LocalFireDepartment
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
import com.md16.politics.data.HandbookStore
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.HandbookTopic
import com.md16.politics.model.MasteryLevel
import com.md16.politics.ui.theme.CapsuleBadge
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import kotlin.math.roundToInt

@Composable
fun HandbookListScreen(
    handbookStore: HandbookStore,
    hasMiniPlayer: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenTopic: (topicId: String) -> Unit
) {
    val palette = LocalAppPalette.current
    val state by handbookStore.state.collectAsState()

    var selectedSubject by rememberSaveable { mutableStateOf<HandbookSubject?>(null) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var onlyRedKeyTopics by rememberSaveable { mutableStateOf(false) }
    var onlyUnmastered by rememberSaveable { mutableStateOf(false) }

    val filteredTopics = remember(state, selectedSubject, searchText, onlyRedKeyTopics, onlyUnmastered) {
        val query = searchText.trim()
        handbookStore.repository.topics.filter { topic ->
            if (selectedSubject != null && topic.subjectCategory != selectedSubject) return@filter false
            if (onlyRedKeyTopics && !topic.isKeyTopic) return@filter false
            if (onlyUnmastered && handbookStore.progress(topic.id, state).mastery == MasteryLevel.MASTERED) return@filter false
            if (query.isEmpty()) return@filter true
            if (topic.title.contains(query, ignoreCase = true) ||
                topic.subject.contains(query, ignoreCase = true) ||
                topic.shortCode.contains(query, ignoreCase = true)
            ) {
                return@filter true
            }
            topic.points.any { pt ->
                pt.label.contains(query, ignoreCase = true) || pt.text.contains(query, ignoreCase = true)
            }
        }
    }

    val masteredCount = handbookStore.countByMastery(MasteryLevel.MASTERED, state)
    val totalCount = handbookStore.repository.topics.size
    val overallPercent = (handbookStore.overallProgressRatio(state) * 100f).roundToInt()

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
                    text = "背诵手册",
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
                placeholder = "搜 55 个考点的原理、标题或关键词…"
            )
        }

        item {
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "决战考前必背手册",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "全五科 $totalCount 个核心考点 · 熟记 $masteredCount/$totalCount",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                    Text(
                        text = "$overallPercent%",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.accent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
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
                    selected = selectedSubject == null,
                    tint = palette.accent,
                    onClick = { selectedSubject = null }
                )
                HandbookSubject.entries.forEach { category ->
                    val count = handbookStore.repository.topicsIn(category).size
                    FilterChipPill(
                        title = "${category.shortName} ($count)",
                        selected = selectedSubject == category,
                        tint = category.badgeColor,
                        onClick = {
                            selectedSubject = if (selectedSubject == category) null else category
                        }
                    )
                }
            }
        }

        item {
            val keyRed = palette.keyRed
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "显示 ${filteredTopics.size} 个考点",
                    fontSize = 12.sp,
                    color = palette.secondaryText
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onlyRedKeyTopics = !onlyRedKeyTopics }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (onlyRedKeyTopics) Icons.Filled.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (onlyRedKeyTopics) keyRed else palette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "红字必背",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (onlyRedKeyTopics) keyRed else palette.secondaryText
                    )
                }
                Spacer(Modifier.width(10.dp))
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
                            text = "没有找到匹配的考点",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "试试搜索「底线思维」「新质生产力」「两个结合」",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                }
            }
        } else {
            items(filteredTopics, key = { it.id }) { topic ->
                HandbookTopicCardItem(
                    topic = topic,
                    progress = handbookStore.progress(topic.id, state),
                    onClick = { onOpenTopic(topic.id) }
                )
            }
        }
    }
}

@Composable
private fun HandbookTopicCardItem(
    topic: HandbookTopic,
    progress: com.md16.politics.model.SubQuestionProgress,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val keyRed = palette.keyRed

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
                    .background(topic.subjectCategory.badgeColor),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = topic.subject,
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
                        text = "考点 ${topic.number}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = topic.subjectCategory.badgeColor
                    )
                    if (topic.isKeyTopic) {
                        Spacer(Modifier.width(6.dp))
                        CapsuleBadge(text = "核心必背", backgroundColor = Color(0xFFC62828))
                    }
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
                    color = if (topic.isKeyTopic) keyRed else palette.primaryText,
                    lineHeight = 20.sp
                )

                Spacer(Modifier.height(5.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${topic.points.size} 条要点 · ${topic.clozeCount} 个挖空词",
                        fontSize = 11.sp,
                        color = palette.secondaryText
                    )
                    if (topic.keyPointCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "· ${topic.keyPointCount} 条红字重点",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = keyRed
                        )
                    }
                }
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
