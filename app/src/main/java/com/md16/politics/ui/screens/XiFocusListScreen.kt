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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.XiFocusStore
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.XiFocusSection
import com.md16.politics.model.XiFocusTopic
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.adaptiveTint
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XiFocusListScreen(
    xiFocusStore: XiFocusStore,
    hasMiniPlayer: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenTopic: (topicId: String) -> Unit
) {
    val palette = LocalAppPalette.current
    val state by xiFocusStore.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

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
    val overallPercent = (xiFocusStore.overallProgressRatio(state) * 100f).roundToInt()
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
                        text = "习思想重点",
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
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            item(key = "search") {
                SearchField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = "搜板块、专题或高频关键词…"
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
                        title = "全部 ($totalCount)",
                        selected = selectedSection == null,
                        tint = palette.bookXiFocusAccent,
                        onClick = { selectedSection = null }
                    )
                    XiFocusSection.entries.forEach { section ->
                        val count = xiFocusStore.repository.topicsIn(section).size
                        FilterChipPill(
                            title = "${section.shortName} ($count)",
                            selected = selectedSection == section,
                            tint = section.badgeColor.adaptiveTint(palette.isDark),
                            onClick = {
                                selectedSection = if (selectedSection == section) null else section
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
                    Text(
                        text = "熟记 $masteredCount/$totalCount · $overallPercent% · 显示 ${filteredTopics.size}",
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
                            tint = if (onlyUnmastered) palette.terracotta else palette.secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "未熟记",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (onlyUnmastered) palette.terracotta else palette.secondaryText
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
                                text = "没有找到匹配的习思想专题",
                                fontSize = 14.5.sp,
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
                        onClick = { onOpenTopic(topic.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun XiFocusTopicCardItem(
    topic: XiFocusTopic,
    progress: com.md16.politics.model.SubQuestionProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val sectionTint = topic.sectionCategory.badgeColor.adaptiveTint(palette.isDark)

    EditorialCard(modifier = modifier, cornerRadius = 19.dp, padding = 14.dp, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .width(44.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(topic.sectionCategory.badgeColor),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = topic.section.take(2),
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = String.format("%02d", topic.number),
                    fontSize = 16.sp,
                    lineHeight = 19.sp,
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
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = sectionTint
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
                            .size(6.5.dp)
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
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText,
                    lineHeight = 21.sp
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    text = "${topic.points.size} 条重点 · ${topic.clozeCount} 个挖空词",
                    fontSize = 11.5.sp,
                    color = palette.secondaryText
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.secondaryText.copy(alpha = 0.55f),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(18.dp)
            )
        }
    }
}
