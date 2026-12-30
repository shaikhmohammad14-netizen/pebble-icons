package com.pebble.icons

import android.app.Application
import com.pebble.icons.data.AppScanner
import com.pebble.icons.data.PebbleDatabase
import com.pebble.icons.data.PreferencesRepository
import com.pebble.icons.export.ExportManager
import com.pebble.icons.iconpack.PackEngine

class AppContainer(app: Application) {
    val database: PebbleDatabase = PebbleDatabase.getInstance(app)
    val preferences: PreferencesRepository = PreferencesRepository(app)
    val appScanner: AppScanner = AppScanner(app)
    val packEngine: PackEngine = PackEngine(app)
    val exportManager: ExportManager = ExportManager(app)
}

class PebbleApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
