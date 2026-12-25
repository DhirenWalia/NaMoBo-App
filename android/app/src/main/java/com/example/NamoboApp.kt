package com.example

import android.app.Application
import com.example.data.config.EngineConfigLoader
import com.example.data.content.ContentLoader
import com.example.data.db.NamoboDatabase
import com.example.data.prefs.PreferencesStore
import com.example.data.repo.NamoboRepository
import com.example.data.sync.WebLink
import com.example.security.PasskeyManager
import com.example.speech.AndroidSpeechInput
import com.example.speech.SpeechInput
import com.example.speech.TtsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Clock

class NamoboApp : Application() {

    val clock: Clock = Clock.systemDefaultZone()
    lateinit var database: NamoboDatabase
    lateinit var prefs: PreferencesStore
    lateinit var configLoader: EngineConfigLoader
    lateinit var contentLoader: ContentLoader
    lateinit var repository: NamoboRepository
    lateinit var webLink: WebLink
    lateinit var passkeyManager: PasskeyManager
    lateinit var ttsManager: TtsManager
    lateinit var speechInput: SpeechInput

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = NamoboDatabase.getInstance(this)
        prefs = PreferencesStore(this)
        configLoader = EngineConfigLoader(this)
        contentLoader = ContentLoader(this, database.learningDao())
        repository = NamoboRepository(
            context = this,
            db = database,
            prefs = prefs,
            configLoader = configLoader,
            contentLoader = contentLoader,
            baseClock = clock
        )
        webLink = WebLink(database, prefs, BuildConfig.CONVEX_SITE_URL)
        passkeyManager = PasskeyManager(prefs, clock)
        ttsManager = TtsManager(this)
        speechInput = AndroidSpeechInput(this)

        appScope.launch {
            repository.ensureInitialized()
        }
    }

    override fun onTerminate() {
        ttsManager.shutdown()
        speechInput.destroy()
        super.onTerminate()
    }
}
