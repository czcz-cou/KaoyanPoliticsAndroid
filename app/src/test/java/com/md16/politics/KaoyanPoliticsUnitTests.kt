package com.md16.politics

import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.audio.CustomTTSClient
import com.md16.politics.data.BackupManager
import com.md16.politics.data.HandbookRepository
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.InMemorySecretKeyStore
import com.md16.politics.data.PersistenceIO
import com.md16.politics.data.QuestionRepository
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusRepository
import com.md16.politics.data.XiFocusStore
import com.md16.politics.data.Xiao4Repository
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.AppThemePreference
import com.md16.politics.model.AudioPlayScope
import com.md16.politics.model.CustomTTSConfig
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.OfflineVoicePack
import com.md16.politics.model.PersistedStudyState
import com.md16.politics.model.SpeechSegment
import com.md16.politics.model.SubjectCategory
import com.md16.politics.model.Xiao4AudioSource
import com.md16.politics.ui.components.ClozeMatcher
import com.md16.politics.ui.theme.AppPalette
import com.md16.politics.ui.theme.resolvesDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class KaoyanPoliticsUnitTests {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun readAsset(name: String): String {
        val candidates = listOf(
            File("src/main/assets/$name"),
            File("app/src/main/assets/$name")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Asset $name not found from working dir ${System.getProperty("user.dir")}")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun testAllFourDatasetAssetsDecodeCleanly() {
        val md16Repo = QuestionRepository(readAsset("QuestionsData.json"))
        val xiao4Repo = Xiao4Repository(readAsset("Xiao4Data.json"))
        val handbookRepo = HandbookRepository(readAsset("HandbookData.json"))
        val xiRepo = XiFocusRepository(readAsset("XiFocusData.json"))

        assertEquals(16, md16Repo.topics.size)
        assertEquals(32, md16Repo.allSubQuestions.size)
        assertNull(md16Repo.previousTopic(1))
        assertEquals(2, md16Repo.nextTopic(1)?.id)
        assertEquals(15, md16Repo.previousTopic(16)?.id)
        assertNull(md16Repo.nextTopic(16))

        assertEquals(20, xiao4Repo.questions.size)
        assertEquals(40, xiao4Repo.allSubItems.size)

        assertEquals(55, handbookRepo.topics.size)
        assertEquals(19, xiRepo.topics.size)
        assertEquals(67, xiRepo.totalPointsCount)
    }

    @Test
    fun testClozeMatcherMultiOccurrenceAndLongestTieBreak() {
        val text = "推动高质量发展是全面建设社会主义现代化国家的首要任务，高质量发展必须贯彻新发展理念。"
        val matches = ClozeMatcher.findMatches(
            text = text,
            keywords = listOf("发展", "高质量发展", "新发展理念")
        )

        // "高质量发展" appears twice and should beat shorter overlapping "发展" at both positions
        assertEquals(3, matches.size)
        assertEquals("高质量发展", matches[0].keyword)
        assertEquals(0, matches[0].matchIndex)
        assertEquals("高质量发展", matches[1].keyword)
        assertEquals(1, matches[1].matchIndex)
        assertEquals("新发展理念", matches[2].keyword)
        assertEquals(2, matches[2].matchIndex)
        assertTrue(matches[0].endExclusive <= matches[1].start)
        assertTrue(matches[1].endExclusive <= matches[2].start)
    }

    @Test
    fun testMasteryProgressWeightsUnifiedAndSingleSelect() {
        val repo = QuestionRepository(readAsset("QuestionsData.json"))
        val file = File(tempFolder.root, "md16_weights.json")
        val store = StudyStore(file, repo, InMemorySecretKeyStore())

        val firstSub = repo.allSubQuestions[0]
        val secondSub = repo.allSubQuestions[1]

        assertEquals(MasteryLevel.LEARNING, store.toggleMastery(firstSub.id, MasteryLevel.LEARNING))
        assertEquals(MasteryLevel.FAMILIAR, store.toggleMastery(secondSub.id, MasteryLevel.FAMILIAR))

        val expectedOverall = ((0.30 + 0.65) / repo.allSubQuestions.size).toFloat()
        assertEquals(expectedOverall, store.overallProgressRatio(), 0.0001f)

        val firstTopic = repo.topics.first()
        assertEquals(((0.30 + 0.65) / firstTopic.subQuestions.size).toFloat(), store.topicMasteryRatio(firstTopic), 0.0001f)

        val subjectInfo = store.subjectProgress(SubjectCategory.MARXISM)
        val marxismSubs = repo.topics.filter { it.subjectCategory == SubjectCategory.MARXISM }.flatMap { it.subQuestions }
        assertEquals(((0.30 + 0.65) / marxismSubs.size).toFloat(), subjectInfo.ratio, 0.0001f)

        // Tapping same level clears back to UNSTARTED
        assertEquals(MasteryLevel.UNSTARTED, store.toggleMastery(firstSub.id, MasteryLevel.LEARNING))
        store.flushPendingSave()
    }

    @Test
    fun testPersistenceSecretMigrationAndBakRecovery() {
        val repo = QuestionRepository(readAsset("QuestionsData.json"))
        val stateFile = File(tempFolder.root, "md16_secret_migration.json")
        val secretStore = InMemorySecretKeyStore()

        // Seed legacy plaintext JSON containing an API key
        val legacyState = PersistedStudyState(
            settings = com.md16.politics.model.AppSettings(
                customTTS = CustomTTSConfig.siliconFlowCosyVoicePreset(existingKey = "sk-legacy-secret-123")
            )
        )
        PersistenceIO.writeAtomically(
            stateFile,
            PersistenceIO.json.encodeToString(PersistedStudyState.serializer(), legacyState)
        )

        val store = StudyStore(stateFile, repo, secretStore)
        store.flushPendingSave()

        // Migrated to SecretKeyStore and scrubbed from disk JSON
        assertEquals("sk-legacy-secret-123", store.currentState.settings.customTTS.apiKey)
        assertEquals("sk-legacy-secret-123", secretStore.loadApiKey())
        assertFalse(stateFile.readText(Charsets.UTF_8).contains("sk-legacy-secret-123"))

        // Trigger a second write so `.bak` holds valid JSON, then corrupt primary file
        val subId = repo.allSubQuestions.first().id
        store.toggleMastery(subId, MasteryLevel.MASTERED)
        store.flushPendingSave()
        store.toggleBookmark(subId)
        store.flushPendingSave()

        stateFile.writeText("{corrupted-json", Charsets.UTF_8)

        val recoveredStore = StudyStore(stateFile, repo, secretStore)
        assertEquals(MasteryLevel.MASTERED, recoveredStore.progress(subId).mastery)
        assertEquals("sk-legacy-secret-123", recoveredStore.currentState.settings.customTTS.apiKey)
    }

    @Test
    fun testBackupExportStripsApiKeyAndRestorePreservesLocalKey() {
        val md16Repo = QuestionRepository(readAsset("QuestionsData.json"))
        val xiao4Repo = Xiao4Repository(readAsset("Xiao4Data.json"))
        val handbookRepo = HandbookRepository(readAsset("HandbookData.json"))
        val xiRepo = XiFocusRepository(readAsset("XiFocusData.json"))

        val srcSecret = InMemorySecretKeyStore()
        val srcMd16 = StudyStore(File(tempFolder.root, "src_md16.json"), md16Repo, srcSecret)
        val srcXiao4 = Xiao4Store(File(tempFolder.root, "src_xiao4.json"), xiao4Repo)
        val srcHandbook = HandbookStore(File(tempFolder.root, "src_handbook.json"), handbookRepo)
        val srcXi = XiFocusStore(File(tempFolder.root, "src_xi.json"), xiRepo)

        val mdSubId = md16Repo.allSubQuestions.first().id
        val x4SubId = xiao4Repo.allSubItems.first().subQuestion.id
        val hbId = handbookRepo.topics.first().id
        val xiId = xiRepo.topics.first().id

        srcMd16.toggleMastery(mdSubId, MasteryLevel.MASTERED)
        srcMd16.updateNote(mdSubId, "真理与价值统一口诀")
        srcMd16.updateSettings {
            it.copy(customTTS = CustomTTSConfig.openAIPreset(existingKey = "sk-top-secret-export"))
        }
        srcXiao4.toggleBookmark(x4SubId)
        srcHandbook.toggleMastery(hbId, MasteryLevel.FAMILIAR)
        srcXi.setCustomClozeKeywords(XiFocusStore.clozeKey(xiId, 0), listOf("中国式现代化"))

        val exported = BackupManager.exportJson(srcMd16, srcXiao4, srcHandbook, srcXi)
        assertFalse("Exported backup must NEVER contain plaintext API key", exported.contains("sk-top-secret-export"))

        // Restore into a fresh device that already has its own local API key
        val dstSecret = InMemorySecretKeyStore(initial = "sk-local-device-key")
        val dstMd16 = StudyStore(File(tempFolder.root, "dst_md16.json"), md16Repo, dstSecret)
        val dstXiao4 = Xiao4Store(File(tempFolder.root, "dst_xiao4.json"), xiao4Repo)
        val dstHandbook = HandbookStore(File(tempFolder.root, "dst_handbook.json"), handbookRepo)
        val dstXi = XiFocusStore(File(tempFolder.root, "dst_xi.json"), xiRepo)

        val summary = BackupManager.restoreFromJson(exported, dstMd16, dstXiao4, dstHandbook, dstXi)
        assertEquals(1, summary.md16Count)
        assertEquals(1, summary.xiao4Count)
        assertEquals(1, summary.handbookCount)
        assertEquals(MasteryLevel.MASTERED, dstMd16.progress(mdSubId).mastery)
        assertEquals("真理与价值统一口诀", dstMd16.progress(mdSubId).personalNote)
        assertEquals("sk-local-device-key", dstMd16.currentState.settings.customTTS.apiKey)
        assertTrue(dstXiao4.progress(x4SubId).isBookmarked)
        assertEquals(MasteryLevel.FAMILIAR, dstHandbook.progress(hbId).mastery)
        assertEquals(listOf("中国式现代化"), dstXi.currentState.customClozeByKey[XiFocusStore.clozeKey(xiId, 0)])

        dstMd16.flushPendingSave()
        dstXiao4.flushPendingSave()
        dstHandbook.flushPendingSave()
        dstXi.flushPendingSave()
    }

    @Test
    fun testCustomTTSAudioMagicByteAndContentTypeValidation() {
        val validMp3Id3 = ByteArray(512).apply {
            this[0] = 'I'.code.toByte()
            this[1] = 'D'.code.toByte()
            this[2] = '3'.code.toByte()
        }
        val validMp3Sync = ByteArray(512).apply {
            this[0] = 0xFF.toByte()
            this[1] = 0xFB.toByte()
        }
        val validWav = ByteArray(512).apply {
            this[0] = 'R'.code.toByte()
            this[1] = 'I'.code.toByte()
            this[2] = 'F'.code.toByte()
            this[3] = 'F'.code.toByte()
        }
        val validM4a = ByteArray(512).apply {
            this[4] = 'f'.code.toByte()
            this[5] = 't'.code.toByte()
            this[6] = 'y'.code.toByte()
            this[7] = 'p'.code.toByte()
        }
        val fakeJson200 = """{"error":{"message":"invalid api key","code":401}}""".repeat(10).toByteArray()
        val fakeHtml200 = "<html><body>502 Bad Gateway</body></html>".repeat(10).toByteArray()
        val tinyMp3 = ByteArray(100).apply {
            this[0] = 'I'.code.toByte()
            this[1] = 'D'.code.toByte()
            this[2] = '3'.code.toByte()
        }

        assertTrue(CustomTTSClient.isLikelyAudioData(validMp3Id3))
        assertTrue(CustomTTSClient.isLikelyAudioData(validMp3Sync))
        assertTrue(CustomTTSClient.isLikelyAudioData(validWav))
        assertTrue(CustomTTSClient.isLikelyAudioData(validM4a))
        assertFalse(CustomTTSClient.isLikelyAudioData(fakeJson200))
        assertFalse(CustomTTSClient.isLikelyAudioData(fakeHtml200))
        assertFalse(CustomTTSClient.isLikelyAudioData(tinyMp3))

        assertTrue(CustomTTSClient.isRejectedErrorContentType("application/json; charset=utf-8"))
        assertTrue(CustomTTSClient.isRejectedErrorContentType("text/html"))
        assertFalse(CustomTTSClient.isRejectedErrorContentType("audio/mpeg"))
        assertFalse(CustomTTSClient.isRejectedErrorContentType("application/octet-stream"))
    }

    @Test
    fun testAudioPlayScopeAllowedKinds() {
        assertEquals(
            setOf(SpeechSegment.Kind.HEADER, SpeechSegment.Kind.QUESTION, SpeechSegment.Kind.ANSWER_PARAGRAPH),
            AudioPlaybackManager.allowedKinds(AudioPlayScope.QUESTION_AND_ANSWER)
        )
        assertEquals(
            setOf(SpeechSegment.Kind.ANSWER_PARAGRAPH),
            AudioPlaybackManager.allowedKinds(AudioPlayScope.ANSWER_ONLY)
        )
        assertEquals(
            setOf(SpeechSegment.Kind.HEADER, SpeechSegment.Kind.MIND_MAP, SpeechSegment.Kind.ANSWER_PARAGRAPH),
            AudioPlaybackManager.allowedKinds(AudioPlayScope.MIND_MAP_AND_ANSWER)
        )
    }

    @Test
    fun testCustomTTSNormalizationAndSentenceSplit() {
        val normalized = CustomTTSClient.normalizeForOnlineTTS("① 人工智能+与AI治理→高质量发展")
        assertTrue(normalized.contains("第一，"))
        assertTrue(normalized.contains("人工智能加"))
        assertTrue(normalized.contains("，进而"))

        val sentences = CustomTTSClient.splitIntoSentences("第一句。第二句！第三句？")
        assertEquals(listOf("第一句。", "第二句！", "第三句？"), sentences)
        assertNotNull(BackupManager.suggestedFileName())
    }

    @Test
    fun testXiao4AppendixClozeCoverageAndKeyIsolation() {
        val repo = Xiao4Repository(readAsset("Xiao4Data.json"))
        var totalOutlinePts = 0
        for (item in repo.allSubItems) {
            val sq = item.subQuestion
            val outlineParas = sq.outlineParagraphs
            assertEquals(sq.outlinePoints.size, outlineParas.size)
            for (para in outlineParas) {
                totalOutlinePts += 1
                assertTrue(
                    "Appendix point in ${sq.id} should have >=2 default cloze keywords",
                    para.clozeKeywords.size >= 2
                )
                val matches = ClozeMatcher.findMatches(para.text, para.clozeKeywords)
                assertTrue(matches.size >= para.clozeKeywords.size)
            }
        }
        assertEquals(105, totalOutlinePts)

        val stateFile = File(tempFolder.root, "xiao4_appendix_cloze.json")
        val store = Xiao4Store(stateFile, repo)
        val sq = repo.allSubItems.first().subQuestion
        val outlineKey = Xiao4Store.outlineClozeKey(sq.id, 0)
        val answerKey = Xiao4Store.clozeKey(sq.id, 0)
        assertTrue(outlineKey != answerKey)

        store.setCustomClozeKeywords(outlineKey, listOf("矛盾具有特殊性"))
        store.flushPendingSave()

        val reloaded = Xiao4Store(stateFile, repo)
        assertTrue(reloaded.hasCustomCloze(outlineKey))
        assertFalse(reloaded.hasCustomCloze(answerKey))
        assertEquals(
            listOf("矛盾具有特殊性"),
            reloaded.effectiveClozeKeywords(outlineKey, defaults = listOf("默认"), useOnlyCustom = false)
        )
    }

    @Test
    fun testThemePreferencesDynamicFallbackAndPersistenceCompatibility() {
        assertFalse(AppThemePreference.PAPER.resolvesDark(systemDark = true))
        assertFalse(AppThemePreference.LIGHT.resolvesDark(systemDark = true))
        assertTrue(AppThemePreference.DARK.resolvesDark(systemDark = false))
        assertFalse(AppThemePreference.DYNAMIC.resolvesDark(systemDark = false))
        assertTrue(AppThemePreference.DYNAMIC.resolvesDark(systemDark = true))

        val paper = AppPalette.forPreference(AppThemePreference.PAPER)
        val light = AppPalette.forPreference(AppThemePreference.LIGHT)
        val dark = AppPalette.forPreference(AppThemePreference.DARK)
        val dynamicFallbackDark = AppPalette.forPreference(AppThemePreference.DYNAMIC, systemDark = true, dynamicScheme = null)

        assertFalse(paper.isDark)
        assertFalse(light.isDark)
        assertTrue(dark.isDark)
        assertTrue(dynamicFallbackDark.isDark)

        // Ensure legacy persisted JSON values decode cleanly alongside new DYNAMIC theme
        for (pref in AppThemePreference.entries) {
            val state = PersistedStudyState(
                settings = com.md16.politics.model.AppSettings(themePreference = pref)
            )
            val encoded = PersistenceIO.json.encodeToString(PersistedStudyState.serializer(), state)
            val decoded = PersistenceIO.json.decodeFromString(PersistedStudyState.serializer(), encoded)
            assertEquals(pref, decoded.settings.themePreference)
        }
    }

    @Test
    fun testXingyuVoiceFilteredFromOfflineManifest() {
        val rawVoices = listOf(
            OfflineVoicePack(
                id = "matcha_baker",
                name = "Removed Voice",
                subtitle = "legacy",
                badge = "legacy",
                sampleFile = "matcha_baker/1-1.m4a",
                sampleStartSec = 0.0,
                sampleEndSec = 3.0
            ),
            OfflineVoicePack(
                id = "kokoro_gentle",
                name = "晴岚 · 温柔陪伴女声",
                subtitle = "温柔清晰",
                badge = "离线真人感",
                sampleFile = "kokoro_gentle/1-1.m4a",
                sampleStartSec = 0.0,
                sampleEndSec = 3.0
            )
        )
        val kept = AudioPlaybackManager.filterSupportedOfflineVoices(rawVoices)
        assertEquals(1, kept.size)
        assertEquals("kokoro_gentle", kept.first().id)
        assertFalse(kept.any { it.id == "matcha_baker" })
    }

    @Test
    fun testMultiBookOnlineAudioSegmentBuilders() {
        val xiao4Repo = Xiao4Repository(readAsset("Xiao4Data.json"))
        val handbookRepo = HandbookRepository(readAsset("HandbookData.json"))
        val xiRepo = XiFocusRepository(readAsset("XiFocusData.json"))

        // Xiao4 appendix vs fullAnswer segment isolation
        val x4Item = xiao4Repo.allSubItems.first { it.subQuestion.outlinePoints.isNotEmpty() }
        val appendixSegs = AudioPlaybackManager.buildXiao4Segments(
            question = x4Item.question,
            subQuestion = x4Item.subQuestion,
            playScope = AudioPlayScope.QUESTION_AND_ANSWER,
            explicitSource = Xiao4AudioSource.APPENDIX
        )
        assertTrue(appendixSegs.any { it.kind == SpeechSegment.Kind.MIND_MAP && it.paragraphIndex == 0 })
        assertFalse(appendixSegs.any { it.kind == SpeechSegment.Kind.ANSWER_PARAGRAPH })

        val fullSegs = AudioPlaybackManager.buildXiao4Segments(
            question = x4Item.question,
            subQuestion = x4Item.subQuestion,
            playScope = AudioPlayScope.ANSWER_ONLY,
            explicitSource = Xiao4AudioSource.FULL_ANSWER
        )
        assertTrue(fullSegs.any { it.kind == SpeechSegment.Kind.ANSWER_PARAGRAPH && it.paragraphIndex == 0 })
        assertFalse(fullSegs.any { it.kind == SpeechSegment.Kind.MIND_MAP })

        // Handbook red-key-only scope filtering
        val hbMixed = handbookRepo.topics.first { t ->
            t.points.any { it.isKeyPoint } && t.points.any { !it.isKeyPoint }
        }
        val hbAll = AudioPlaybackManager.buildHandbookSegments(hbMixed, AudioPlayScope.ANSWER_ONLY)
        val hbRed = AudioPlaybackManager.buildHandbookSegments(hbMixed, AudioPlayScope.MIND_MAP_AND_ANSWER)
        val hbRedIndices = hbRed.mapNotNull { it.paragraphIndex }.toSet()
        assertTrue(hbAll.isNotEmpty())
        assertTrue(hbRedIndices.isNotEmpty())
        assertTrue(hbRedIndices.all { hbMixed.points[it].isKeyPoint })

        // XiFocus outline-only vs full points
        val xiTopic = xiRepo.topics.first()
        val xiOutline = AudioPlaybackManager.buildXiFocusSegments(xiTopic, AudioPlayScope.MIND_MAP_AND_ANSWER)
        val xiBody = AudioPlaybackManager.buildXiFocusSegments(xiTopic, AudioPlayScope.ANSWER_ONLY)
        assertEquals(xiTopic.points.size, xiOutline.count { it.kind == SpeechSegment.Kind.MIND_MAP })
        assertTrue(xiBody.all { it.kind == SpeechSegment.Kind.ANSWER_PARAGRAPH })
        assertTrue(xiBody.any { it.paragraphIndex == 0 })
    }
}
