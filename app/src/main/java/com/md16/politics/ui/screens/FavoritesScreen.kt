package com.md16.politics.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusStore
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.AudioLoopMode
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.HandbookTopic
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.QuestionTopic
import com.md16.politics.model.StudyBook
import com.md16.politics.model.SubQuestion
import com.md16.politics.model.SubjectCategory
import com.md16.politics.model.XiFocusSection
import com.md16.politics.model.XiFocusTopic
import com.md16.politics.model.Xiao4Question
import com.md16.politics.model.Xiao4Set
import com.md16.politics.model.Xiao4SubQuestion
import com.md16.politics.ui.theme.AppMotion
import com.md16.politics.ui.theme.CapsuleBadge
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.MasteryPill
import com.md16.politics.ui.theme.adaptiveTint

@Composable
fun FavoritesScreen(
    store: StudyStore,
    xiao4Store: Xiao4Store,
    handbookStore: HandbookStore,
    xiFocusStore: XiFocusStore,
    audioManager: AudioPlaybackManager,
    hasMiniPlayer: Boolean,
    onOpenMD16Topic: (topicId: Int, subIndex: Int) -> Unit,
    onOpenXiao4Question: (questionId: String, subIndex: Int) -> Unit,
    onOpenHandbookTopic: (topicId: String) -> Unit,
    onOpenXiFocusTopic: (topicId: String) -> Unit,
    onOpenBook: (StudyBook) -> Unit,
    onSwitchToAudioTab: () -> Unit
) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val studyState by store.state.collectAsState()
    val xiao4State by xiao4Store.state.collectAsState()
    val handbookState by handbookStore.state.collectAsState()
    val xiState by xiFocusStore.state.collectAsState()

    var selectedBook by rememberSaveable { mutableStateOf(StudyBook.MD16) }
    var selectedMD16Subject by rememberSaveable { mutableStateOf<SubjectCategory?>(null) }
    var selectedXiao4Set by rememberSaveable { mutableStateOf<Xiao4Set?>(null) }
    var selectedHandbookSubject by rememberSaveable { mutableStateOf<HandbookSubject?>(null) }
    var selectedXiSection by rememberSaveable { mutableStateOf<XiFocusSection?>(null) }
    var autoSelectedOnce by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var onlyUnmastered by rememberSaveable { mutableStateOf(false) }

    val allMD16Favs = remember(studyState) { store.bookmarkedSubQuestions(studyState) }
    val allXiao4Favs = remember(xiao4State) { xiao4Store.bookmarkedItems(xiao4State) }
    val allHandbookFavs = remember(handbookState) { handbookStore.bookmarkedTopics(handbookState) }
    val allXiFavs = remember(xiState) { xiFocusStore.bookmarkedTopics(xiState) }

    LaunchedEffect(Unit) {
        if (!autoSelectedOnce) {
            autoSelectedOnce = true
            if (allMD16Favs.isEmpty()) {
                if (allXiao4Favs.isNotEmpty()) {
                    selectedBook = StudyBook.XIAO4
                } else if (allHandbookFavs.isNotEmpty()) {
                    selectedBook = StudyBook.HANDBOOK
                } else if (allXiFavs.isNotEmpty()) {
                    selectedBook = StudyBook.XI_FOCUS
                }
            }
        }
    }

    val filteredMD16 = remember(allMD16Favs, studyState, selectedMD16Subject, searchText, onlyUnmastered) {
        val query = searchText.trim()
        allMD16Favs.filter { sq ->
            if (selectedMD16Subject != null &&
                store.repository.topic(sq.topicId)?.subjectCategory != selectedMD16Subject
            ) {
                return@filter false
            }
            val prog = store.progress(sq.id, studyState)
            if (onlyUnmastered && prog.mastery == MasteryLevel.MASTERED) return@filter false
            if (query.isEmpty()) return@filter true
            val topicTitle = store.repository.topic(sq.topicId)?.title.orEmpty()
            sq.mindMapTitle.contains(query, ignoreCase = true) ||
                sq.question.contains(query, ignoreCase = true) ||
                sq.shortCode.contains(query, ignoreCase = true) ||
                topicTitle.contains(query, ignoreCase = true) ||
                prog.personalNote.contains(query, ignoreCase = true) ||
                sq.paragraphs.any { it.text.contains(query, ignoreCase = true) }
        }
    }

    val filteredXiao4 = remember(allXiao4Favs, xiao4State, selectedXiao4Set, searchText, onlyUnmastered) {
        val query = searchText.trim()
        allXiao4Favs.filter { item ->
            if (selectedXiao4Set != null && item.question.setCategory != selectedXiao4Set) return@filter false
            val prog = xiao4Store.progress(item.subQuestion.id, xiao4State)
            if (onlyUnmastered && prog.mastery == MasteryLevel.MASTERED) return@filter false
            if (query.isEmpty()) return@filter true
            item.question.title.contains(query, ignoreCase = true) ||
                item.question.shortCode.contains(query, ignoreCase = true) ||
                item.subQuestion.question.contains(query, ignoreCase = true) ||
                item.subQuestion.outlineTitle.contains(query, ignoreCase = true) ||
                prog.personalNote.contains(query, ignoreCase = true) ||
                item.subQuestion.paragraphs.any { it.text.contains(query, ignoreCase = true) }
        }
    }

    val filteredHandbook = remember(allHandbookFavs, handbookState, selectedHandbookSubject, searchText, onlyUnmastered) {
        val query = searchText.trim()
        allHandbookFavs.filter { topic ->
            if (selectedHandbookSubject != null && topic.subjectCategory != selectedHandbookSubject) {
                return@filter false
            }
            val prog = handbookStore.progress(topic.id, handbookState)
            if (onlyUnmastered && prog.mastery == MasteryLevel.MASTERED) return@filter false
            if (query.isEmpty()) return@filter true
            topic.title.contains(query, ignoreCase = true) ||
                topic.subject.contains(query, ignoreCase = true) ||
                topic.shortCode.contains(query, ignoreCase = true) ||
                prog.personalNote.contains(query, ignoreCase = true) ||
                topic.points.any {
                    it.label.contains(query, ignoreCase = true) || it.text.contains(query, ignoreCase = true)
                }
        }
    }

    val filteredXiFocus = remember(allXiFavs, xiState, selectedXiSection, searchText, onlyUnmastered) {
        val query = searchText.trim()
        allXiFavs.filter { topic ->
            if (selectedXiSection != null && topic.sectionCategory != selectedXiSection) {
                return@filter false
            }
            val prog = xiFocusStore.progress(topic.id, xiState)
            if (onlyUnmastered && prog.mastery == MasteryLevel.MASTERED) return@filter false
            if (query.isEmpty()) return@filter true
            topic.title.contains(query, ignoreCase = true) ||
                topic.section.contains(query, ignoreCase = true) ||
                topic.sectionTitle.contains(query, ignoreCase = true) ||
                topic.shortCode.contains(query, ignoreCase = true) ||
                prog.personalNote.contains(query, ignoreCase = true) ||
                topic.points.any {
                    it.label.contains(query, ignoreCase = true) || it.text.contains(query, ignoreCase = true)
                }
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topInset + 14.dp,
            bottom = navInset + if (hasMiniPlayer) 168.dp else 102.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Text(
                text = "收藏夹",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = palette.primaryText
            )
        }

        item(key = "search") {
            SearchField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = "在收藏中搜索题目、专题或笔记…"
            )
        }

        // Animated Book Switcher (each book uses its own signature accent!)
        item(key = "book_switcher") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudyBook.entries.forEach { book ->
                    val isSelected = selectedBook == book
                    val count = when (book) {
                        StudyBook.MD16 -> allMD16Favs.size
                        StudyBook.XIAO4 -> allXiao4Favs.size
                        StudyBook.HANDBOOK -> allHandbookFavs.size
                        StudyBook.XI_FOCUS -> allXiFavs.size
                    }
                    val icon = when (book) {
                        StudyBook.MD16 -> Icons.AutoMirrored.Filled.MenuBook
                        StudyBook.XIAO4 -> Icons.Filled.Description
                        StudyBook.HANDBOOK -> Icons.Filled.Book
                        StudyBook.XI_FOCUS -> Icons.Filled.Flag
                    }
                    val bookAccent = when (book) {
                        StudyBook.MD16 -> palette.bookMd16Accent
                        StudyBook.XIAO4 -> palette.bookXiao4Accent
                        StudyBook.HANDBOOK -> palette.bookHandbookAccent
                        StudyBook.XI_FOCUS -> palette.bookXiFocusAccent
                    }
                    val activeTextColor = if (palette.isDark) Color(0xFF101317) else Color.White
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) bookAccent else palette.surface,
                        animationSpec = AppMotion.colorTween(200),
                        label = "favBookBg_${book.name}"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (isSelected) bookAccent else palette.border.copy(alpha = 0.65f),
                        animationSpec = AppMotion.colorTween(200),
                        label = "favBookBorder_${book.name}"
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (isSelected) activeTextColor else palette.primaryText,
                        animationSpec = AppMotion.colorTween(180),
                        label = "favBookFg_${book.name}"
                    )

                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .clip(shape)
                            .background(chipBg)
                            .border(0.7.dp, chipBorder, shape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedBook = book
                            }
                            .padding(horizontal = 13.dp, vertical = 9.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = chipFg,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = book.title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = chipFg
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$count",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isSelected -> bookAccent
                                count > 0 -> Color.White
                                else -> palette.secondaryText
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> activeTextColor
                                        count > 0 -> palette.gold
                                        else -> palette.surfaceContainer
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }
            }
        }

        // Category Classification Filter Strip
        item(key = "cat_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedBook) {
                    StudyBook.MD16 -> {
                        FilterChipPill(
                            title = "全部 (${allMD16Favs.size})",
                            selected = selectedMD16Subject == null,
                            tint = palette.bookMd16Accent,
                            onClick = { selectedMD16Subject = null }
                        )
                        SubjectCategory.entries.forEach { category ->
                            val count = allMD16Favs.count {
                                store.repository.topic(it.topicId)?.subjectCategory == category
                            }
                            FilterChipPill(
                                title = "${category.shortName} ($count)",
                                selected = selectedMD16Subject == category,
                                tint = category.badgeColor.adaptiveTint(palette.isDark),
                                onClick = {
                                    selectedMD16Subject = if (selectedMD16Subject == category) null else category
                                }
                            )
                        }
                    }

                    StudyBook.XIAO4 -> {
                        FilterChipPill(
                            title = "全部 (${allXiao4Favs.size})",
                            selected = selectedXiao4Set == null,
                            tint = palette.bookXiao4Accent,
                            onClick = { selectedXiao4Set = null }
                        )
                        Xiao4Set.entries.forEach { s ->
                            val count = allXiao4Favs.count { it.question.setCategory == s }
                            FilterChipPill(
                                title = "${s.shortName} ($count)",
                                selected = selectedXiao4Set == s,
                                tint = s.badgeColor.adaptiveTint(palette.isDark),
                                onClick = {
                                    selectedXiao4Set = if (selectedXiao4Set == s) null else s
                                }
                            )
                        }
                    }

                    StudyBook.HANDBOOK -> {
                        FilterChipPill(
                            title = "全部 (${allHandbookFavs.size})",
                            selected = selectedHandbookSubject == null,
                            tint = palette.bookHandbookAccent,
                            onClick = { selectedHandbookSubject = null }
                        )
                        HandbookSubject.entries.forEach { category ->
                            val count = allHandbookFavs.count { it.subjectCategory == category }
                            FilterChipPill(
                                title = "${category.shortName} ($count)",
                                selected = selectedHandbookSubject == category,
                                tint = category.badgeColor.adaptiveTint(palette.isDark),
                                onClick = {
                                    selectedHandbookSubject = if (selectedHandbookSubject == category) null else category
                                }
                            )
                        }
                    }

                    StudyBook.XI_FOCUS -> {
                        FilterChipPill(
                            title = "全部 (${allXiFavs.size})",
                            selected = selectedXiSection == null,
                            tint = palette.bookXiFocusAccent,
                            onClick = { selectedXiSection = null }
                        )
                        XiFocusSection.entries.forEach { section ->
                            val count = allXiFavs.count { it.sectionCategory == section }
                            FilterChipPill(
                                title = "${section.shortName} ($count)",
                                selected = selectedXiSection == section,
                                tint = section.badgeColor.adaptiveTint(palette.isDark),
                                onClick = {
                                    selectedXiSection = if (selectedXiSection == section) null else section
                                }
                            )
                        }
                    }
                }
            }
        }

        // Summary & Filter Bar
        item(key = "summary_row") {
            val summaryText = when (selectedBook) {
                StudyBook.MD16 -> "已收藏 ${allMD16Favs.size} 小问（显示 ${filteredMD16.size}）"
                StudyBook.XIAO4 -> "已收藏 ${allXiao4Favs.size} 小问（显示 ${filteredXiao4.size}）"
                StudyBook.HANDBOOK -> "已收藏 ${allHandbookFavs.size} 考点（显示 ${filteredHandbook.size}）"
                StudyBook.XI_FOCUS -> "已收藏 ${allXiFavs.size} 专题（显示 ${filteredXiFocus.size}）"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summaryText,
                    fontSize = 12.sp,
                    color = palette.secondaryText
                )
                Spacer(Modifier.weight(1f))

                val hasBookmarkedForSelected = when (selectedBook) {
                    StudyBook.MD16 -> allMD16Favs.isNotEmpty()
                    StudyBook.XIAO4 -> allXiao4Favs.isNotEmpty()
                    StudyBook.HANDBOOK -> allHandbookFavs.isNotEmpty()
                    StudyBook.XI_FOCUS -> allXiFavs.isNotEmpty()
                }
                if (hasBookmarkedForSelected) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .clickable {
                                store.updateSettings { it.copy(audioLoopMode = AudioLoopMode.BOOKMARKED_ONLY) }
                                when (selectedBook) {
                                    StudyBook.MD16 -> {
                                        val first = filteredMD16.firstOrNull() ?: allMD16Favs.firstOrNull()
                                        if (first != null) audioManager.play(first)
                                    }
                                    StudyBook.XIAO4 -> {
                                        val first = filteredXiao4.firstOrNull() ?: allXiao4Favs.firstOrNull()
                                        if (first != null) audioManager.playXiao4(first.question, first.subQuestion)
                                    }
                                    StudyBook.HANDBOOK -> {
                                        val first = filteredHandbook.firstOrNull() ?: allHandbookFavs.firstOrNull()
                                        if (first != null) audioManager.playHandbook(first)
                                    }
                                    StudyBook.XI_FOCUS -> {
                                        val first = filteredXiFocus.firstOrNull() ?: allXiFavs.firstOrNull()
                                        if (first != null) audioManager.playXiFocus(first)
                                    }
                                }
                                onSwitchToAudioTab()
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Headphones,
                            contentDescription = null,
                            tint = palette.onAccentContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "听收藏题",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onAccentContainer
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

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

        when (selectedBook) {
            StudyBook.MD16 -> {
                if (allMD16Favs.isEmpty()) {
                    item(key = "empty_md16") {
                        FavoritesEmptyCard(
                            title = "还没有收藏魔笛 16 题",
                            subtitle = "背诵时点击任意题目右上角 ★，即可集中收录到这里随时复背。",
                            buttonTitle = "去浏览魔笛 16 题",
                            onClick = { onOpenBook(StudyBook.MD16) }
                        )
                    }
                } else if (filteredMD16.isEmpty()) {
                    item(key = "nomatch_md16") {
                        FavoritesNoMatchCard(
                            hasFilters = onlyUnmastered || selectedMD16Subject != null || searchText.isNotEmpty()
                        ) {
                            onlyUnmastered = false
                            selectedMD16Subject = null
                            searchText = ""
                        }
                    }
                } else {
                    items(filteredMD16, key = { "md16_${it.id}" }) { sq ->
                        val topic = store.repository.topic(sq.topicId)
                        if (topic != null) {
                            MD16FavoriteCard(
                                topic = topic,
                                subQuestion = sq,
                                progress = store.progress(sq.id, studyState),
                                onOpen = { onOpenMD16Topic(topic.id, sq.index) },
                                onUnbookmark = { store.toggleBookmark(sq.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }

            StudyBook.XIAO4 -> {
                if (allXiao4Favs.isEmpty()) {
                    item(key = "empty_xiao4") {
                        FavoritesEmptyCard(
                            title = "还没有收藏肖四主观题",
                            subtitle = "背诵肖四分析题时点击右上角 ★，即可集中收录到这里冲刺复背。",
                            buttonTitle = "去浏览肖四主观题",
                            onClick = { onOpenBook(StudyBook.XIAO4) }
                        )
                    }
                } else if (filteredXiao4.isEmpty()) {
                    item(key = "nomatch_xiao4") {
                        FavoritesNoMatchCard(
                            hasFilters = onlyUnmastered || selectedXiao4Set != null || searchText.isNotEmpty()
                        ) {
                            onlyUnmastered = false
                            selectedXiao4Set = null
                            searchText = ""
                        }
                    }
                } else {
                    items(filteredXiao4, key = { "xiao4_${it.subQuestion.id}" }) { item ->
                        Xiao4FavoriteCard(
                            question = item.question,
                            subQuestion = item.subQuestion,
                            progress = xiao4Store.progress(item.subQuestion.id, xiao4State),
                            onOpen = { onOpenXiao4Question(item.question.id, item.subQuestion.index) },
                            onUnbookmark = { xiao4Store.toggleBookmark(item.subQuestion.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }

            StudyBook.HANDBOOK -> {
                if (allHandbookFavs.isEmpty()) {
                    item(key = "empty_handbook") {
                        FavoritesEmptyCard(
                            title = "还没有收藏背诵手册考点",
                            subtitle = "阅读考点时点击右上角 ★，即可集中收录到这里重点冲刺。",
                            buttonTitle = "去浏览背诵手册",
                            onClick = { onOpenBook(StudyBook.HANDBOOK) }
                        )
                    }
                } else if (filteredHandbook.isEmpty()) {
                    item(key = "nomatch_handbook") {
                        FavoritesNoMatchCard(
                            hasFilters = onlyUnmastered || selectedHandbookSubject != null || searchText.isNotEmpty()
                        ) {
                            onlyUnmastered = false
                            selectedHandbookSubject = null
                            searchText = ""
                        }
                    }
                } else {
                    items(filteredHandbook, key = { "hb_${it.id}" }) { topic ->
                        HandbookFavoriteCard(
                            topic = topic,
                            progress = handbookStore.progress(topic.id, handbookState),
                            onOpen = { onOpenHandbookTopic(topic.id) },
                            onUnbookmark = { handbookStore.toggleBookmark(topic.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }

            StudyBook.XI_FOCUS -> {
                if (allXiFavs.isEmpty()) {
                    item(key = "empty_xifocus") {
                        FavoritesEmptyCard(
                            title = "还没有收藏习思想重点专题",
                            subtitle = "背诵习思想重点时点击右上角 ★，即可集中收录到这里随时复背。",
                            buttonTitle = "去浏览习思想重点",
                            onClick = { onOpenBook(StudyBook.XI_FOCUS) }
                        )
                    }
                } else if (filteredXiFocus.isEmpty()) {
                    item(key = "nomatch_xifocus") {
                        FavoritesNoMatchCard(
                            hasFilters = onlyUnmastered || selectedXiSection != null || searchText.isNotEmpty()
                        ) {
                            onlyUnmastered = false
                            selectedXiSection = null
                            searchText = ""
                        }
                    }
                } else {
                    items(filteredXiFocus, key = { "xi_${it.id}" }) { topic ->
                        XiFocusFavoriteCard(
                            topic = topic,
                            progress = xiFocusStore.progress(topic.id, xiState),
                            onOpen = { onOpenXiFocusTopic(topic.id) },
                            onUnbookmark = { xiFocusStore.toggleBookmark(topic.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MD16FavoriteCard(
    topic: QuestionTopic,
    subQuestion: SubQuestion,
    progress: com.md16.politics.model.SubQuestionProgress,
    onOpen: () -> Unit,
    onUnbookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    EditorialCard(modifier = modifier, cornerRadius = 19.dp, padding = 14.dp, onClick = onOpen) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CapsuleBadge(
                        text = topic.subjectCategory.shortName,
                        backgroundColor = topic.subjectCategory.badgeColor
                    )
                    Text(
                        text = subQuestion.shortCode,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    MasteryPill(progress.mastery)
                }

                Text(
                    text = subQuestion.mindMapTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )

                Text(
                    text = topic.title,
                    fontSize = 12.sp,
                    color = palette.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (progress.personalNote.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = progress.personalNote,
                            fontSize = 11.5.sp,
                            color = palette.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            FavoriteTrailingAction(onUnbookmark = onUnbookmark)
        }
    }
}

@Composable
private fun Xiao4FavoriteCard(
    question: Xiao4Question,
    subQuestion: Xiao4SubQuestion,
    progress: com.md16.politics.model.SubQuestionProgress,
    onOpen: () -> Unit,
    onUnbookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    EditorialCard(modifier = modifier, cornerRadius = 19.dp, padding = 14.dp, onClick = onOpen) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CapsuleBadge(
                        text = question.setCategory.badgeText,
                        backgroundColor = question.setCategory.badgeColor
                    )
                    Text(
                        text = "第${question.questionNumber}题(${subQuestion.index}) · ${question.subject}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    MasteryPill(progress.mastery)
                }

                Text(
                    text = subQuestion.outlineTitle.ifEmpty { question.title },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )

                Text(
                    text = subQuestion.question,
                    fontSize = 12.sp,
                    color = palette.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (progress.personalNote.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = progress.personalNote,
                            fontSize = 11.5.sp,
                            color = palette.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            FavoriteTrailingAction(onUnbookmark = onUnbookmark)
        }
    }
}

@Composable
private fun HandbookFavoriteCard(
    topic: HandbookTopic,
    progress: com.md16.politics.model.SubQuestionProgress,
    onOpen: () -> Unit,
    onUnbookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val keyRed = palette.keyRed

    EditorialCard(modifier = modifier, cornerRadius = 19.dp, padding = 14.dp, onClick = onOpen) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CapsuleBadge(text = topic.subject, backgroundColor = topic.subjectCategory.badgeColor)
                    Text(
                        text = "考点 ${topic.number}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    if (topic.isKeyTopic) {
                        Text(
                            text = "必背",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = keyRed,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.keyRedSoft)
                                .padding(horizontal = 6.5.dp, vertical = 2.dp)
                        )
                    }
                    MasteryPill(progress.mastery)
                }

                Text(
                    text = topic.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (topic.isKeyTopic) keyRed else palette.primaryText
                )

                Text(
                    text = "${topic.points.size} 条要点 · ${topic.clozeCount} 个挖空词",
                    fontSize = 11.5.sp,
                    color = palette.secondaryText
                )

                if (progress.personalNote.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = progress.personalNote,
                            fontSize = 11.5.sp,
                            color = palette.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            FavoriteTrailingAction(onUnbookmark = onUnbookmark)
        }
    }
}

@Composable
private fun XiFocusFavoriteCard(
    topic: XiFocusTopic,
    progress: com.md16.politics.model.SubQuestionProgress,
    onOpen: () -> Unit,
    onUnbookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    EditorialCard(modifier = modifier, cornerRadius = 19.dp, padding = 14.dp, onClick = onOpen) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CapsuleBadge(text = topic.section, backgroundColor = topic.sectionCategory.badgeColor)
                    Text(
                        text = "专题 ${topic.number}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    MasteryPill(progress.mastery)
                }

                Text(
                    text = topic.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )

                Text(
                    text = "${topic.points.size} 条重点 · ${topic.clozeCount} 个挖空词",
                    fontSize = 11.5.sp,
                    color = palette.secondaryText
                )

                if (progress.personalNote.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = progress.personalNote,
                            fontSize = 11.5.sp,
                            color = palette.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            FavoriteTrailingAction(onUnbookmark = onUnbookmark)
        }
    }
}

@Composable
private fun FavoriteTrailingAction(onUnbookmark: () -> Unit) {
    val palette = LocalAppPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onUnbookmark),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(palette.goldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "取消收藏",
                    tint = palette.gold,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.secondaryText.copy(alpha = 0.55f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun FavoritesEmptyCard(
    title: String,
    subtitle: String,
    buttonTitle: String,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    EditorialCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, padding = 26.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(palette.goldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = palette.gold,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText
            )
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = palette.secondaryText,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )
            Text(
                text = buttonTitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccent,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.accent)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun FavoritesNoMatchCard(
    hasFilters: Boolean,
    onResetFilter: () -> Unit
) {
    val palette = LocalAppPalette.current
    EditorialCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, padding = 26.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = "当前分类或筛选条件下没有收藏题目",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primaryText
            )
            if (hasFilters) {
                Text(
                    text = "显示全部收藏",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onAccentContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .clickable(onClick = onResetFilter)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
