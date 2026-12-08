package com.md16.politics.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.StudyStore
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.QuestionTopic
import com.md16.politics.model.SubjectCategory
import com.md16.politics.ui.theme.AnimatedLinearProgress
import com.md16.politics.ui.theme.AppMotion
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.MaterialSearchPill
import com.md16.politics.ui.theme.adaptiveTint
import com.md16.politics.ui.theme.formatPercent
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicListScreen(
    store: StudyStore,
    hasMiniPlayer: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenTopic: (topicId: Int, subIndex: Int) -> Unit
) {
    val palette = LocalAppPalette.current
    val state by store.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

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

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text(
                        text = "魔笛 16 题",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primaryText
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回书架",
                                tint = palette.primaryText
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.background,
                    scrolledContainerColor = palette.surfaceContainer
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = navInset + if (hasMiniPlayer) 168.dp else 102.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "search") {
                SearchField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = "搜题干、脑图或采分关键词…"
                )
            }

            item(key = "chips") {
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
                            tint = category.badgeColor.adaptiveTint(palette.isDark),
                            onClick = {
                                selectedSubject = if (selectedSubject == category) null else category
                            }
                        )
                    }
                }
            }

            item(key = "stats_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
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
                            .clip(CircleShape)
                            .clickable { onlyUnmastered = !onlyUnmastered }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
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
                item(key = "empty") {
                    EditorialCard(modifier = Modifier.fillMaxWidth(), padding = 28.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = palette.secondaryText,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "没有找到匹配的题目",
                                fontSize = 14.5.sp,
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
                        onOpenTopic = onOpenTopic,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicCardItem(
    topic: QuestionTopic,
    store: StudyStore,
    stateSnapshot: com.md16.politics.model.PersistedStudyState,
    onOpenTopic: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val ratio = store.topicMasteryRatio(topic, stateSnapshot)
    val subjectTint = topic.subjectCategory.badgeColor.adaptiveTint(palette.isDark)

    EditorialCard(modifier = modifier, cornerRadius = 20.dp, padding = 15.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenTopic(topic.id, 1) },
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(topic.subjectCategory.badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = String.format("%02d", topic.id),
                    color = Color.White,
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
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
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = subjectTint
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = formatPercent(ratio),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.secondaryText
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = topic.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText,
                    lineHeight = 21.sp
                )
            }
        }

        Spacer(Modifier.height(11.dp))

        AnimatedLinearProgress(
            progress = ratio,
            height = 4.5.dp,
            trackColor = palette.surfaceContainer,
            fillColor = subjectTint
        )

        Spacer(Modifier.height(11.dp))

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            topic.subQuestions.forEach { sq ->
                val prog = store.progress(sq.id, stateSnapshot)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceLow)
                        .clickable { onOpenTopic(topic.id, sq.index) }
                        .padding(horizontal = 11.dp, vertical = 9.dp),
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
                        fontSize = 13.sp,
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
                        tint = palette.secondaryText.copy(alpha = 0.55f),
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
    MaterialSearchPill(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder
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
    val bg by animateColorAsState(
        targetValue = if (selected) tint else palette.surface,
        animationSpec = AppMotion.colorTween(180),
        label = "chipBg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) tint else palette.border.copy(alpha = 0.65f),
        animationSpec = AppMotion.colorTween(180),
        label = "chipBorder"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) {
            if (palette.isDark) Color(0xFF101317) else Color.White
        } else {
            palette.secondaryText
        },
        animationSpec = AppMotion.colorTween(180),
        label = "chipFg"
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.7.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
        }
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg
        )
    }
}
