package com.md16.politics.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.StudyStore
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.QuestionTopic
import com.md16.politics.model.SubjectCategory
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import kotlin.math.roundToInt

@Composable
fun TopicListScreen(
    store: StudyStore,
    hasMiniPlayer: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenTopic: (topicId: Int, subIndex: Int) -> Unit
) {
    val palette = LocalAppPalette.current
    val state by store.state.collectAsState()

    var selectedSubject by rememberSaveable { mutableStateOf<SubjectCategory?>(null) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var onlyUnmastered by rememberSaveable { mutableStateOf(false) }

    val filteredTopics = remember(state, selectedSubject, searchText, onlyUnmastered) {
        val query = searchText.trim()
        store.repository.topics.filter { topic ->
            if (selectedSubject != null && topic.subjectCategory != selectedSubject) return@filter false
            if (onlyUnmastered) {
                val allMastered = topic.subQuestions.all {
                    store.progress(it.id, state).mastery == MasteryLevel.MASTERED
                }
                if (allMastered) return@filter false
            }
            if (query.isEmpty()) return@filter true
            if (topic.title.contains(query, ignoreCase = true) ||
                topic.subject.contains(query, ignoreCase = true) ||
                topic.tags.any { it.contains(query, ignoreCase = true) }
            ) {
                return@filter true
            }
            topic.subQuestions.any { sq ->
                sq.mindMapTitle.contains(query, ignoreCase = true) ||
                    sq.question.contains(query, ignoreCase = true) ||
                    sq.mindMap.any {
                        it.label.contains(query, ignoreCase = true) ||
                            it.detail.contains(query, ignoreCase = true)
                    } ||
                    sq.paragraphs.any { it.text.contains(query, ignoreCase = true) }
            }
        }
    }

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
                    text = "魔笛 16 题",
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
                placeholder = "搜题干、脑图或采分关键词…"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill(
                    title = "全部 16 题",
                    selected = selectedSubject == null,
                    tint = palette.accent,
                    onClick = { selectedSubject = null }
                )
                SubjectCategory.entries.forEach { category ->
                    val count = store.repository.topics.count { it.subjectCategory == category }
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val mastered = store.countByMastery(MasteryLevel.MASTERED, state)
                val pct = (store.overallProgressRatio(state) * 100f).roundToInt()
                Text(
                    text = "熟记 $mastered/${store.repository.allSubQuestions.size} · $pct% · 显示 ${filteredTopics.size} 题",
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
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "仅看未熟记",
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
                            text = "没有找到匹配的题目",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "试试搜索「新质生产力」「自我革命」「生态环境法典」",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                }
            }
        } else {
            items(filteredTopics, key = { it.id }) { topic ->
                TopicCardItem(
                    topic = topic,
                    store = store,
                    stateSnapshot = state,
                    onOpenTopic = onOpenTopic
                )
            }
        }
    }
}

@Composable
private fun TopicCardItem(
    topic: QuestionTopic,
    store: StudyStore,
    stateSnapshot: com.md16.politics.model.PersistedStudyState,
    onOpenTopic: (Int, Int) -> Unit
) {
    val palette = LocalAppPalette.current
    val ratio = store.topicMasteryRatio(topic, stateSnapshot)

    EditorialCard(cornerRadius = 16.dp, padding = 14.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenTopic(topic.id, 1) },
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(topic.subjectCategory.badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = String.format("%02d", topic.id),
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = topic.subjectCategory.shortName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = topic.subjectCategory.badgeColor
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${(ratio * 100f).roundToInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.secondaryText
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = topic.title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(palette.elevatedSurface)
        ) {
            if (ratio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0.03f, 1f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(topic.subjectCategory.badgeColor)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            topic.subQuestions.forEach { sq ->
                val prog = store.progress(sq.id, stateSnapshot)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.elevatedSurface.copy(alpha = 0.65f))
                        .clickable { onOpenTopic(topic.id, sq.index) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(prog.mastery.displayColor(palette.isDark))
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "（${sq.index}）",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    Text(
                        text = sq.mindMapTitle,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (prog.isBookmarked) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = prog.mastery.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = prog.mastery.displayColor(palette.isDark)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.secondaryText.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val palette = LocalAppPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(13.dp),
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "清除",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        placeholder = {
            Text(text = placeholder, fontSize = 13.5.sp, color = palette.secondaryText)
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.border,
            focusedTextColor = palette.primaryText,
            unfocusedTextColor = palette.primaryText,
            cursorColor = palette.accent
        )
    )
}

@Composable
fun FilterChipPill(
    title: String,
    selected: Boolean,
    tint: Color,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) tint else palette.surface)
            .border(0.7.dp, if (selected) tint else palette.border.copy(alpha = 0.75f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else palette.secondaryText
        )
    }
}
