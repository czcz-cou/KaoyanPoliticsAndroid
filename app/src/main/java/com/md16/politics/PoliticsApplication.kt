package com.md16.politics

import android.app.Application
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.HandbookRepository
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.PersistenceIO
import com.md16.politics.data.QuestionRepository
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusRepository
import com.md16.politics.data.XiFocusStore
import com.md16.politics.data.Xiao4Repository
import com.md16.politics.data.Xiao4Store

class PoliticsApplication : Application() {
    lateinit var questionRepository: QuestionRepository
        private set
    lateinit var xiao4Repository: Xiao4Repository
        private set
    lateinit var handbookRepository: HandbookRepository
        private set
    lateinit var xiFocusRepository: XiFocusRepository
        private set
    lateinit var studyStore: StudyStore
        private set
    lateinit var xiao4Store: Xiao4Store
        private set
    lateinit var handbookStore: HandbookStore
        private set
    lateinit var xiFocusStore: XiFocusStore
        private set
    lateinit var audioManager: AudioPlaybackManager
        private set

    override fun onCreate() {
        super.onCreate()
        questionRepository = QuestionRepository(this)
        xiao4Repository = Xiao4Repository(this)
        handbookRepository = HandbookRepository(this)
        xiFocusRepository = XiFocusRepository(this)
        studyStore = StudyStore(this, questionRepository)
        xiao4Store = Xiao4Store(this, xiao4Repository)
        handbookStore = HandbookStore(this, handbookRepository)
        xiFocusStore = XiFocusStore(this, xiFocusRepository)
        audioManager = AudioPlaybackManager(
            context = this,
            repository = questionRepository,
            store = studyStore,
            xiao4Repository = xiao4Repository,
            handbookRepository = handbookRepository,
            xiFocusRepository = xiFocusRepository,
            xiao4Store = xiao4Store,
            handbookStore = handbookStore,
            xiFocusStore = xiFocusStore
        )
    }

    fun flushAllStores() {
        PersistenceIO.flushAll()
    }
}
