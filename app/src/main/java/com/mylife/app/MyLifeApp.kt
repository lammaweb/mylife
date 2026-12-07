package com.mylife.app

import android.app.Application
import com.mylife.app.data.AppDatabase

class MyLifeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.load(this)
        com.mylife.app.notify.WorkAlerts.ensureChannel(this)
    }

    // حاوية بسيطة للاعتمادات (تقدر نبدلها بـ Hilt لاحقاً)
    val db: AppDatabase by lazy { AppDatabase.get(this) }
}
