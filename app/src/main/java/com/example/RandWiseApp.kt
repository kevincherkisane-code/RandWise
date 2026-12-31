package com.example

import android.app.Application
import com.example.data.db.RandWiseDatabase
import com.example.data.repository.BudgetRepository
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class AppContainer(application: Application) {
    val database: RandWiseDatabase by lazy { RandWiseDatabase.getInstance(application) }
    val repository: BudgetRepository by lazy { BudgetRepository(application, database) }
}

class RandWiseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
    }
}
