package com.ayrashahid.android.core.di

import android.content.Context
import com.ayrashahid.android.automation.AndroidActionExecutor
import com.ayrashahid.android.automation.SkillCoordinator
import com.ayrashahid.android.core.notifications.AyraNotificationHelper
import com.ayrashahid.android.core.security.KeystoreCryptoManager
import com.ayrashahid.android.data.local.AyraDatabase
import com.ayrashahid.android.data.preferences.AyraPreferences
import com.ayrashahid.android.data.repository.ConversationRepository
import com.ayrashahid.android.data.repository.MemoryRepository
import com.ayrashahid.android.data.repository.PersonaRepository
import com.ayrashahid.android.data.repository.SkillRepository
import com.ayrashahid.android.gemini.GeminiProvider
import com.ayrashahid.android.python_engine.PythonBridge
import com.ayrashahid.android.python_engine.PythonRuntimeManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val notificationHelper = AyraNotificationHelper(appContext)
    val cryptoManager = KeystoreCryptoManager()
    val preferences = AyraPreferences(appContext)
    val database = AyraDatabase.build(appContext)

    val conversationRepository = ConversationRepository(database.conversationDao())
    val memoryRepository = MemoryRepository(database.memoryDao())
    val personaRepository = PersonaRepository(database.personaDao())
    val skillRepository = SkillRepository(database.skillDao())

    val pythonRuntime = PythonRuntimeManager(appContext)
    val pythonBridge = PythonBridge(pythonRuntime)

    val geminiProvider = GeminiProvider(appContext, preferences, cryptoManager)
    val actionExecutor = AndroidActionExecutor(appContext)
    val skillCoordinator = SkillCoordinator(actionExecutor, skillRepository, memoryRepository, pythonBridge)
}
