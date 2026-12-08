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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.Xiao4Question
import com.md16.politics.model.Xiao4Set
import com.md16.politics.model.Xiao4Subject
import com.md16.politics.ui.theme.CapsuleBadge
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import kotlin.math.roundToInt

@Composable
fun Xiao4ListScreen(
    xiao4Store: Xiao4Store,
    hasMiniPlayer: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenQuestion: (questionId: String, subIndex: Int) -> Unit
) {
    val palette = LocalAppPalette.current
    val state by xiao4Store.state.collectAsState()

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
                    text = "肖四主观题",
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
                placeholder = "搜 4 套卷 20 道分析题设问、提纲或答案…"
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
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = emerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "2027 终极预测 4 套卷 · 主观题",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "4 套卷 · 20 大题 · $totalSubCount 小问（含附录提纲） · 熟记 $masteredCount/$totalSubCount",
                            fontSize = 11.5.sp,
                            color = palette.secondaryText
                        )
                    }
                    Text(
                        text = "$overallPercent%",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = emerald,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.emeraldSoft)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Set filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill(
                    title = "全部套卷 (${xiao4Store.repository.questions.size})",
                    selected = selectedSet == null,
                    tint = palette.accent,
                    onClick = { selectedSet = null }
                )
                Xiao4Set.entries.forEach { s ->
                    val count = xiao4Store.repository.questionsIn(s).size
                    FilterChipPill(
                        title = "${s.shortName} ($count)",
                        selected = selectedSet == s,
                        tint = s.badgeColor,
                        onClick = { selectedSet = if (selectedSet == s) null else s }
                    )
                }
            }
        }

        // Subject filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                FilterChipPill(
                    title = "全部科目",
                    selected = selectedSubject == null,
                    tint = palette.secondaryText,
                    onClick = { selectedSubject = null }
                )
                Xiao4Subject.entries.forEach { sub ->
                    FilterChipPill(
                        title = sub.chipTitle,
                        selected = selectedSubject == sub,
                        tint = sub.badgeColor,
                        onClick = { selectedSubject = if (selectedSubject == sub) null else sub }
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
                    text = "显示 ${filteredQuestions.size} 道分析题",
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
                        text = "仅看未熟记",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (onlyUnmastered) palette.accent else palette.secondaryText
                    )
                }
            }
        }

        if (filteredQuestions.isEmpty()) {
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
                            text = "没有找到匹配的肖四分析题",
                            fontSize = 14.sp,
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
                    onOpenSub = { subIndex -> onOpenQuestion(q.id, subIndex) }
                )
            }
        }
    }
}

@Composable
private fun Xiao4QuestionCardItem(
    question: Xiao4Question,
    store: Xiao4Store,
    snapshot: com.md16.politics.model.PersistedXiao4State,
    onOpenSub: (Int) -> Unit
) {
    val palette = LocalAppPalette.current

    EditorialCard(cornerRadius = 16.dp, padding = 13.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSub(1) },
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(question.setCategory.badgeColor),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = question.setCategory.badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Text(
                        text = "${question.questionNumber}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CapsuleBadge(
                            text = question.subjectCategory.chipTitle,
                            backgroundColor = question.subjectCategory.badgeColor
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = question.setCategory.shortName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.secondaryText
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${question.totalClozeCount} 挖空词",
                            fontSize = 11.sp,
                            color = palette.secondaryText
                        )
                    }

                    Text(
                        text = question.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        lineHeight = 20.sp
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.secondaryText.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 12.dp).size(18.dp)
                )
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.75f), thickness = 0.7.dp)

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                question.subQuestions.forEach { sq ->
                    val prog = store.progress(sq.id, snapshot)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.elevatedSurface.copy(alpha = 0.65f))
                            .clickable { onOpenSub(sq.index) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "(${sq.index})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (palette.isDark) palette.emerald else question.setCategory.badgeColor,
                            modifier = Modifier.width(24.dp)
                        )
                        Text(
                            text = sq.outlineTitle.ifEmpty { sq.question },
                            fontSize = 12.5.sp,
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
                                .size(6.dp)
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
