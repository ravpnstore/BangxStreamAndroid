package com.bangxstream.app

import android.app.Application
import com.bangxstream.app.data.local.LocalStorage
import com.bangxstream.app.data.repository.AnimeSource
import com.bangxstream.app.data.repository.OploverzRepository

class BangxStreamApplication : Application() {

    lateinit var localStorage: LocalStorage
        private set

    lateinit var animeSource: AnimeSource
        private set

    override fun onCreate() {
        super.onCreate()
        localStorage = LocalStorage(this)
        animeSource = OploverzRepository { localStorage.getBaseUrl() }
    }
}
