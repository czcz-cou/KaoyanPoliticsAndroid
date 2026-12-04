package com.md16.politics

import android.app.Application
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.HandbookRepository
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.QuestionRepository
import com.md16.politics.data.StudyStore

class PoliticsApplication : Application() {
    lateinit var questionRepository: QuestionRepository
        private set
    lateinit var handbookRepository: HandbookRepository
        private set
    lateinit var studyStore: StudyStore
        private set
    lateinit var handbookStore: HandbookStore
        private set
    lateinit var audioManager: AudioPlaybackManager
        private set

    override fun onCreate() {
        super.onCreate()
        questionRepository = QuestionRepository(this)
        handbookRepository = HandbookRepository(this)
        studyStore = StudyStore(this, questionRepository)
        handbookStore = HandbookStore(this, handbookRepository)
        audioManager = AudioPlaybackManager(this, questionRepository, studyStore)
    }
}
