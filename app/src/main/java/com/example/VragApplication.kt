package com.example

import android.app.Application

class VragApplication : Application() {
    
    companion object {
        lateinit var diContainer: AppContainer
            private set
    }
    
    override fun onCreate() {
        super.onCreate()
        diContainer = DefaultAppContainer(this)
    }
}
