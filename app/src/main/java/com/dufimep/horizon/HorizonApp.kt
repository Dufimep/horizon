package com.dufimep.horizon

import android.app.Application

class HorizonApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.playbackManager.connect()
        container.smartDownloadManager.start()
    }
}
