package com.mylife.app.update

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mylife.app.AppSettings
import com.mylife.app.BuildConfig
import com.mylife.app.MainActivity
import com.mylife.app.R
import com.mylife.app.t

/** يفحص كل ١٢ ساعة (حتى والتطبيق مقفول) وينبّه لو فيه إصدار أحدث. */
class UpdateWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        AppSettings.load(ctx)
        val i = UpdateChecker.latest() ?: return Result.success()
        if (!UpdateChecker.isNewer(i.version, BuildConfig.VERSION_NAME)) return Result.success()
        val prefs = ctx.getSharedPreferences("mylife_prefs", Context.MODE_PRIVATE)
        if (prefs.getString("update_notified", "") == i.version) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success()
        if (Build.VERSION.SDK_INT >= 26) ctx.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("updates", "التحديثات", NotificationManager.IMPORTANCE_DEFAULT))
        val pi = PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notif = NotificationCompat.Builder(ctx, "updates").setSmallIcon(R.drawable.ic_stat_heart)
            .setContentTitle(t("تحديث جديد لـ MyLife", "New MyLife update")).setContentText(t("إصدار ${i.version} متاح. افتح التطبيق للتحديث.", "Version ${i.version} is available. Open the app to update."))
            .setAutoCancel(true).setContentIntent(pi).build()
        NotificationManagerCompat.from(ctx).notify(2001, notif)
        prefs.edit().putString("update_notified", i.version).apply()
        return Result.success()
    }
}
