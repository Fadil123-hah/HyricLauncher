package com.example

import android.app.Application
import com.example.data.local.HyrifyDatabase
import com.example.data.local.LocalMusicScanner
import com.example.data.local.PreferencesDataStore
import com.example.data.network.ConnectivityObserver
import com.example.data.repository.HyrifyRepository
import com.example.media.PlaybackController

class AppContainer(application: Application) {
    val database: HyrifyDatabase = HyrifyDatabase.getInstance(application)
    val preferences: PreferencesDataStore = PreferencesDataStore(application)
    val connectivity: ConnectivityObserver = ConnectivityObserver(application)
    val localScanner: LocalMusicScanner = LocalMusicScanner(application)
    val repository: HyrifyRepository = HyrifyRepository(
        context = application,
        dao = database.dao(),
        preferences = preferences,
        connectivity = connectivity,
        localScanner = localScanner
    )
    val playbackController: PlaybackController = PlaybackController(
        context = application,
        repository = repository
    )
}

class HyrifyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
