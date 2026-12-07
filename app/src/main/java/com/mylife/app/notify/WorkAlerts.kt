package com.mylife.app.notify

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
import androidx.work.*
import com.mylife.app.AppSettings
import com.mylife.app.MainActivity
import com.mylife.app.R
import com.mylife.app.data.AppDatabase
import com.mylife.app.t
import com.mylife.app.util.n
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** تنبيهات صحية لساعات العمل الطويلة: عند حد التحذير (١٠ س) والحد الشديد (١٢ س) وبعده بساعتين. */
object WorkAlerts {
    const val CHANNEL = "work_alerts"
    private const val TAG = "work_alert"

    fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            c.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(CHANNEL, "تنبيهات ساعات العمل", NotificationManager.IMPORTANCE_HIGH))
        }
    }

    /** ٠ لا تنبيه، ١ تحذير، ٢ شديد، ٣ عاجل. */
    fun level(minutes: Int): Int = when {
        !AppSettings.alertsOn -> 0
        minutes >= (AppSettings.limitHours + 2) * 60 -> 3
        minutes >= AppSettings.limitHours * 60 -> 2
        minutes >= AppSettings.warnHours * 60 -> 1
        else -> 0
    }

    fun title(l: Int): String = when (l) {
        1 -> t("تنبيه صحي: ${n(AppSettings.warnHours)} ساعات عمل", "Health alert: ${AppSettings.warnHours}h of work")
        2 -> t("تنبيه: عدّيت ${n(AppSettings.limitHours)} ساعة", "Alert: over ${AppSettings.limitHours}h")
        else -> t("تنبيه عاجل: ساعات عمل طويلة جداً", "Urgent: very long hours")
    }

    fun text(l: Int): String = when (l) {
        1 -> t("خد استراحة ٥ دقايق، اشرب مياه، وقف وحرّك جسمك، وارجع ركّز.", "Take a 5-minute break, drink water and move around.")
        2 -> t("الإرهاق بعد ${n(AppSettings.limitHours)} ساعة بيزود احتمال الأخطاء والإجهاد على القلب والضغط. الأفضل تنهي الوردية وتاخد راحة ونوم كفاية.",
            "Fatigue after ${AppSettings.limitHours}h raises the risk of mistakes and strain on the heart and blood pressure. Consider wrapping up and resting.")
        else -> t("ساعات العمل الطويلة جداً خطر على صحتك وسلامتك، خصوصاً مع الضغط والسكر. افصل وارتاح. ولو حاسس بدوخة أو ألم في الصدر أو ضيق نفس اطلب مساعدة طبية.",
            "Very long hours are risky for your health and safety. Stop and rest. If you feel dizzy, chest pain or short of breath, seek medical help.")
    }

    fun schedule(c: Context, startMs: Long) {
        cancel(c)
        if (!AppSettings.alertsOn) return
        val wm = WorkManager.getInstance(c)
        listOf(1 to AppSettings.warnHours * 60, 2 to AppSettings.limitHours * 60, 3 to (AppSettings.limitHours + 2) * 60).forEach { (lv, min) ->
            val delay = startMs + min * 60_000L - System.currentTimeMillis()
            if (delay > 0) wm.enqueueUniqueWork(
                "work_alert_$lv", ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<AlertWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .setInputData(workDataOf("level" to lv, "start" to startMs)).addTag(TAG).build()
            )
        }
    }

    fun cancel(c: Context) { WorkManager.getInstance(c).cancelAllWorkByTag(TAG) }
}

class AlertWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        AppSettings.load(ctx)
        val lv = inputData.getInt("level", 1)
        val start = inputData.getLong("start", 0L)
        val open = AppDatabase.get(ctx).work().observeOpen().first()
        if (open == null || open.startAt != start || !AppSettings.alertsOn) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success()
        WorkAlerts.ensureChannel(ctx)
        val pi = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val msg = WorkAlerts.text(lv)
        val notif = NotificationCompat.Builder(ctx, WorkAlerts.CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_heart).setContentTitle(WorkAlerts.title(lv)).setContentText(msg)
            .setStyle(NotificationCompat.BigTextStyle().bigText(msg)).setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true).setContentIntent(pi).build()
        NotificationManagerCompat.from(ctx).notify(1000 + lv, notif)
        return Result.success()
    }
}
