package com.kkphim.app

import android.app.Application
import com.kkphim.app.data.AppContainer

class KKPhimApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
