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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.Xiao4Question
import com.md16.politics.model.Xiao4Set
import com.md16.politics.model.Xiao4Subject
import com.md16.politics.ui.theme.AnimatedSegmentedControl
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.SegmentItem
import com.md16.politics.ui.theme.adaptiveTint
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Xiao4ListScreen(
    xiao4Store: Xiao4Store,
    hasMiniPlayer: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenQuestion: (questionId: String, subIndex: Int) -> Unit
) {
    val palette = LocalAppPalette.current
    val state by xiao4Store.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    var selectedSet by rememberSaveable { mutableStateOf<Xiao4Set?>(null) }
    var selectedSubject by rememberSaveable { mutableStateOf<Xiao4Subject?>(null) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var onlyUnmastered by rememberSaveable { mutableStateOf(false) }

    val filteredQuestions = remember(state, selectedSet, selectedSubject, searchText, onlyUnmastered) {
        val query = searchText.trim()
        xiao4Store.repository.questions.filter { q ->
            if (selectedSet != null && q.setCategory != selectedSet) return@filter false
            if (selectedSubject != null && q.subjectCategory != selectedSubject) return@filter false
            if (onlyUnmastered) {
                val allMastered = q.subQuestions.all {
                    xiao4Store.progress(it.id, state).mastery == MasteryLevel.MASTERED
                }
                if (allMastered) return@filter false
            }
            if (query.isEmpty()) return@filter true
            if (q.title.contains(query, ignoreCase = true) ||
                q.subject.contains(query, ignoreCase = true) ||
                q.shortCode.contains(query, ignoreCase = true)
            ) {
                return@filter true
            }
            q.subQuestions.any { sq ->
                sq.question.contains(query, ignoreCase = true) ||
                    sq.outlineTitle.contains(query, ignoreCase = true) ||
                    sq.outlinePoints.any { it.contains(query, ignoreCase = true) } ||
                    sq.paragraphs.any { it.text.contains(query, ignoreCase = true) }
            }
        }
    }

    val masteredCount = xiao4Store.countByMastery(MasteryLevel.MASTERED, state)
    val totalSubCount = xiao4Store.repository.allSubItems.size
    val overallPercent = (xiao4Store.overallProgressRatio(state) * 100f).roundToInt()
    val emerald = palette.emerald
    val setSegments = remember {
        listOf(SegmentItem<Xiao4Set?>(null, "全部")) + Xiao4Set.entries.map { SegmentItem<Xiao4Set?>(it, it.badgeText) }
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
                        text = "肖四主观题",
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
                    placeholder = "搜 4 套卷设问、附录提纲或答案…"
                )
            }

            // Sliding Material 3 Segmented Set Switcher (All / Set 1-4)
            item(key = "set_switcher") {
                AnimatedSegmentedControl(
                    items = setSegments,
                    selected = selectedSet,
                    onSelect = { selectedSet = it },
                    trackColor = palette.surfaceContainer,
                    activeThumbColor = palette.surface,
                    activeContentColor = emerald,
                    inactiveContentColor = palette.secondaryText,
                    cornerRadius = 14.dp,
                    height = 40.dp
                )
            }

            // Subject filter chips
            item(key = "subject_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    FilterChipPill(
                        title = "全部科目",
                        selected = selectedSubject == null,
                        tint = emerald,
                        onClick = { selectedSubject = null }
                    )
                    Xiao4Subject.entries.forEach { sub ->
                        FilterChipPill(
                            title = sub.chipTitle,
                            selected = selectedSubject == sub,
                            tint = sub.badgeColor.adaptiveTint(palette.isDark),
                            onClick = { selectedSubject = if (selectedSubject == sub) null else sub }
                        )
                    }
                }
            }

            // Single-line compact progress & filter row
            item(key = "stats_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "熟记 $masteredCount/$totalSubCount · $overallPercent% · 显示 ${filteredQuestions.size} 题",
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
                            tint = if (onlyUnmastered) emerald else palette.secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "仅看未熟记",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (onlyUnmastered) emerald else palette.secondaryText
                        )
                    }
                }
            }

            if (filteredQuestions.isEmpty()) {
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
                                text = "没有找到匹配的肖四分析题",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primaryText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "试试搜索「新质生产力」「长征精神」「全过程人民民主」「人工智能」",
                                fontSize = 12.sp,
                                color = palette.secondaryText
                            )
                        }
                    }
                }
            } else {
                items(filteredQuestions, key = { it.id }) { q ->
                    Xiao4QuestionCardItem(
                        question = q,
                        store = xiao4Store,
                        snapshot = state,
                        onOpenSub = { subIndex -> onOpenQuestion(q.id, subIndex) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun Xiao4QuestionCardItem(
    question: Xiao4Question,
    store: Xiao4Store,
    snapshot: com.md16.politics.model.PersistedXiao4State,
    onOpenSub: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val subjectTint = question.subjectCategory.badgeColor.adaptiveTint(palette.isDark)

    EditorialCard(modifier = modifier, cornerRadius = 20.dp, padding = 15.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenSub(1) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(44.dp)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(question.setCategory.badgeColor),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = question.setCategory.badgeText,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = "${question.questionNumber}",
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = question.subjectCategory.chipTitle,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = subjectTint
                    )

                    Text(
                        text = question.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        lineHeight = 21.sp
                    )
                }

                Spacer(Modifier.width(4.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.secondaryText.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.5.dp)) {
                question.subQuestions.forEach { sq ->
                    val prog = store.progress(sq.id, snapshot)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceLow)
                            .clickable { onOpenSub(sq.index) }
                            .padding(horizontal = 11.dp, vertical = 8.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "(${sq.index})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.emerald,
                            modifier = Modifier.width(24.dp)
                        )
                        Text(
                            text = sq.outlineTitle.ifEmpty { sq.question },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (prog.isBookmarked) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = palette.gold,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(6.5.dp)
                                .clip(CircleShape)
                                .background(prog.mastery.displayColor(palette.isDark))
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = prog.mastery.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = prog.mastery.displayColor(palette.isDark)
                        )
                    }
                }
            }
        }
    }
}
