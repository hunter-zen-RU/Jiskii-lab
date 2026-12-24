package com.example.core

import android.content.Context
import androidx.room.Room
import com.example.data.JiskiiDatabase
import com.example.data.JiskiiRepository
import com.example.data.SettingsStore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: JiskiiDatabase = Room.databaseBuilder(
        appContext,
        JiskiiDatabase::class.java,
        "jiskii_launcher.db",
    ).fallbackToDestructiveMigration(dropAllTables = true).build()

    val workspaceFs = WorkspaceFs(appContext)
    val systemBridge = SystemBridge(appContext)
    val settingsStore = SettingsStore(appContext)
    val audioEngine = AudioSynthEngine(appContext)

    val repository = JiskiiRepository(
        htmlAppDao = database.customHtmlAppDao(),
        bookmarkDao = database.bookmarkDao(),
        workspaceFs = workspaceFs,
    )
}
