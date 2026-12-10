package com.mylife.app

import android.app.Application
import com.mylife.app.data.AppDatabase

class MyLifeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.load(this)
        com.mylife.app.notify.WorkAlerts.ensureChannel(this)
        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "update_check", androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            androidx.work.PeriodicWorkRequestBuilder<com.mylife.app.update.UpdateWorker>(12, java.util.concurrent.TimeUnit.HOURS)
                .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build()).build()
        )
    }

    // حاوية بسيطة للاعتمادات (تقدر نبدلها بـ Hilt لاحقاً)
    val db: AppDatabase by lazy { AppDatabase.get(this) }
}
