package com.example

import android.app.Application
import com.example.data.local.DiningDatabase
import com.example.data.local.DiningRepository

class AppContainer(application: Application) {
    private val database: DiningDatabase by lazy {
        DiningDatabase.build(application)
    }

    val diningRepository: DiningRepository by lazy {
        DiningRepository(application, database)
    }
}

class ResutoranApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
