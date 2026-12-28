package dev.sumukh.simplephone

import android.app.Application
import dev.sumukh.simplephone.di.AppContainer

class SimplePhoneApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
