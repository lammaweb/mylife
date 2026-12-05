package com.mylife.app

import android.app.Application
import com.mylife.app.data.AppDatabase

class MyLifeApp : Application() {
    // حاوية بسيطة للاعتمادات (تقدر نبدلها بـ Hilt لاحقاً)
    val db: AppDatabase by lazy { AppDatabase.get(this) }
}
