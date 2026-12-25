package com.example

import android.app.Application
import com.example.data.BrowserDatabase
import com.example.data.BrowserPreferences
import com.example.data.BrowserRepository

class QuestChromeApp : Application() {
    lateinit var repository: BrowserRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = BrowserDatabase.getInstance(this)
        val preferences = BrowserPreferences(this)
        repository = BrowserRepository(database, preferences)
    }
}
