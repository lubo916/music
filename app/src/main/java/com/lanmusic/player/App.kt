package com.lanmusic.player

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        AudioRepository.init(this)
    }
}
