package com.example

import android.app.Application
import com.example.data.prefs.LitePreferences

class LiteGramApp : Application() {
    lateinit var preferences: LitePreferences
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = LitePreferences(this)
    }
}
