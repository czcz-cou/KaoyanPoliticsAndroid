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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LocalFireDepartment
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
import com.md16.politics.data.HandbookStore
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.HandbookTopic
import com.md16.politics.model.MasteryLevel
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.adaptiveTint
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HandbookListScreen(
    handbookStore: HandbookStore,
    hasMiniPlayer: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenTopic: (topicId: String) -> Unit
) {
    val palette = LocalAppPalette.current
    val state by handbookStore.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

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
                        text = "背诵手册",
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
                    placeholder = "搜 55 个考点的原理、标题或关键词…"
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
                        selected = selectedSubject == null,
                        tint = palette.bookHandbookAccent,
                        onClick = { selectedSubject = null }
                    )
                    HandbookSubject.entries.forEach { category ->
                        val count = handbookStore.repository.topicsIn(category).size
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
                val keyRed = palette.keyRed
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
                            .clickable { onlyRedKeyTopics = !onlyRedKeyTopics }
                            .padding(horizontal = 5.dp, vertical = 3.dp),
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
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onlyUnmastered = !onlyUnmastered }
                            .padding(horizontal = 5.dp, vertical = 3.dp),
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
                                text = "没有找到匹配的考点",
                                fontSize = 14.5.sp,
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
                        onClick = { onOpenTopic(topic.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun HandbookTopicCardItem(
    topic: HandbookTopic,
    progress: com.md16.politics.model.SubQuestionProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val keyRed = palette.keyRed
    val subjectTint = topic.subjectCategory.badgeColor.adaptiveTint(palette.isDark)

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
                    .background(topic.subjectCategory.badgeColor),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = topic.subject,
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
                        text = "考点 ${topic.number}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = subjectTint
                    )
                    if (topic.isKeyTopic) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "必背",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = keyRed,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.keyRedSoft)
                                .padding(horizontal = 6.5.dp, vertical = 1.5.dp)
                        )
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
                    color = if (topic.isKeyTopic) keyRed else palette.primaryText,
                    lineHeight = 21.sp
                )

                Spacer(Modifier.height(5.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${topic.points.size} 条要点 · ${topic.clozeCount} 个挖空词",
                        fontSize = 11.5.sp,
                        color = palette.secondaryText
                    )
                    if (topic.keyPointCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "· ${topic.keyPointCount} 条红字重点",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = keyRed
                        )
                    }
                }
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
