package com.f7developer.strobeshot

import android.app.Application

class StrobeShotApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: StrobeShotApplication
            private set
    }
}
