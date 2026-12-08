package com.md16.politics.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Description
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.md16.politics.audio.AudioUiState
import com.md16.politics.model.AnswerParagraph
import com.md16.politics.model.AppThemePreference
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.ReciteMode
import com.md16.politics.model.SpeechSegment
import com.md16.politics.model.SubQuestion
import com.md16.politics.ui.components.ClozeParagraphCard
import com.md16.politics.ui.components.MiniPlayerBar
import com.md16.politics.ui.components.ReciteModeToolbar
import com.md16.politics.ui.theme.AnimatedSegmentedControl
import com.md16.politics.ui.theme.KaoyanPoliticsTheme
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.MasterySelectorDock
import com.md16.politics.ui.theme.MaterialSearchPill
import com.md16.politics.ui.theme.SegmentItem

@Composable
private fun ReciteComponentsPreviewContent(theme: AppThemePreference) {
    KaoyanPoliticsTheme(preference = theme) {
        val palette = LocalAppPalette.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MaterialSearchPill(
                value = "",
                onValueChange = {},
                placeholder = "搜 4 套卷设问、附录提纲或答案…"
            )

            AnimatedSegmentedControl(
                items = listOf(
                    SegmentItem("appendix", "附录速背", icon = Icons.Filled.Bolt, badge = "3条"),
                    SegmentItem("full", "完整答案", icon = Icons.Filled.Description, badge = "4段")
                ),
                selected = "appendix",
                onSelect = {},
                activeThumbColor = palette.emerald,
                activeContentColor = palette.onEmerald,
                height = 44.dp
            )

            ReciteModeToolbar(
                mode = ReciteMode.CLOZE,
                onModeChange = {},
                onRevealAll = {},
                onHideAll = {}
            )

            ClozeParagraphCard(
                paragraph = AnswerParagraph(
                    pointLabel = "提纲 1",
                    text = "推动高质量发展是全面建设社会主义现代化国家的首要任务，必须完整准确全面贯彻新发展理念。",
                    clozeKeywords = listOf("高质量发展", "首要任务", "新发展理念")
                ),
                mode = ReciteMode.CLOZE,
                fontSizeScale = 1.0f,
                highlightKeywordsInFullMode = true,
                isCurrentlySpoken = false,
                revealSignal = 0,
                hideSignal = 0,
                onEditCloze = {}
            )

            MiniPlayerBar(
                audioState = AudioUiState(
                    isPlaying = true,
                    currentSubQuestion = SubQuestion(
                        id = "q1_1",
                        topicId = 1,
                        index = 1,
                        mindMapTitle = "真理与价值的统一",
                        question = "人工智能治理蕴含的哲学原理"
                    ),
                    currentSegmentIndex = 1,
                    segments = listOf(
                        SpeechSegment(0, SpeechSegment.Kind.QUESTION, null, "人工智能治理蕴含的哲学原理", startSec = 0.0, endSec = 5.0),
                        SpeechSegment(1, SpeechSegment.Kind.ANSWER_PARAGRAPH, 0, "任何成功的实践都是真理尺度与价值尺度的统一。", startSec = 5.0, endSec = 12.0),
                        SpeechSegment(2, SpeechSegment.Kind.ANSWER_PARAGRAPH, 1, "坚持科技向善与以人为本。", startSec = 12.0, endSec = 18.0)
                    )
                ),
                onOpenPlayer = {},
                onTogglePlayPause = {},
                onNext = {},
                onStop = {}
            )

            MasterySelectorDock(
                currentMastery = MasteryLevel.FAMILIAR,
                onSelect = {}
            )
        }
    }
}

@Preview(name = "Paper Theme", showBackground = true, widthDp = 390)
@Composable
fun ReciteComponentsPaperPreview() {
    ReciteComponentsPreviewContent(AppThemePreference.PAPER)
}

@Preview(name = "Light Theme", showBackground = true, widthDp = 390)
@Composable
fun ReciteComponentsLightPreview() {
    ReciteComponentsPreviewContent(AppThemePreference.LIGHT)
}

@Preview(name = "Dark Theme", showBackground = true, widthDp = 390)
@Composable
fun ReciteComponentsDarkPreview() {
    ReciteComponentsPreviewContent(AppThemePreference.DARK)
}
