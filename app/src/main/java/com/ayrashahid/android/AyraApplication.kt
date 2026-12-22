package com.ayrashahid.android

import android.app.Application
import com.ayrashahid.android.core.di.AppContainer

class AyraApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.ensureChannels()
    }
}
