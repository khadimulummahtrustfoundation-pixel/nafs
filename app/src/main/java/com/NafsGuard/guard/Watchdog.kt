package com.NafsGuard.guard

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** লক চালু থাকা অবস্থায় গার্ড বা অ্যাডমিন বন্ধ হয়ে গেলে ইউজারকে জানায় */
object Watchdog {
    private const val ID = 4099
    private const val CHANNEL = "nafs_watchdog"

    fun start(c: Context) {
        try {
            val req = PeriodicWorkRequestBuilder<WatchWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(c).enqueueUniquePeriodicWork("nafs_watchdog", ExistingPeriodicWorkPolicy.KEEP, req)
        } catch (e: Throwable) {}
        check(c)
    }

    fun check(c: Context) {
        try {
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!Prefs.loggedIn(c) || !Prefs.locked(c)) { nm.cancel(ID); return }
            schedule(c)

            val dpm = c.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val admin = ComponentName(c, AdminReceiver::class.java)
            val enabled = guardEnabled(c)
            // সেটিংসে চালু দেখাচ্ছে কিন্তু সার্ভিস সংযুক্ত হয়নি (কিছু ফোনে এমন হয়)
            val stuck = enabled && !GuardService.alive &&
                SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime() > 30_000

            when {
                !enabled -> warn(c, "গার্ড বন্ধ হয়ে গেছে। চাপ দিয়ে আবার চালু করুন।",
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                stuck -> warn(c, "গার্ড আটকে আছে। চাপ দিয়ে একবার বন্ধ করে আবার চালু করুন।",
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                // অ্যাডমিন যোগ করার স্ক্রিন নোটিফিকেশন থেকে নতুন task-এ খোলে না, তাই অ্যাপ খোলা হয়
                !dpm.isAdminActive(admin) -> warn(c, "অ্যাডমিন বন্ধ। অ্যাপ খুলে আবার চালু করুন।",
                    Intent(c, LoginActivity::class.java))
                else -> nm.cancel(ID)
            }
        } catch (e: Throwable) {}
    }

    private fun guardEnabled(c: Context): Boolean {
        val me = ComponentName(c, GuardService::class.java)
        val list = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        return list.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    // প্রায় প্রতি ১ মিনিটে (ফোন জেগে থাকলে); ঘুমন্ত ফোনকে জাগায় না, তাই ব্যাটারি খরচ কম
    private fun schedule(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(c, ID, Intent(c, WatchReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 60_000, pi)
    }

    private fun warn(c: Context, text: String, target: Intent) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "সুরক্ষা বন্ধের সতর্কতা", NotificationManager.IMPORTANCE_HIGH))
        }
        val pi = PendingIntent.getActivity(c, ID, target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CHANNEL) else Notification.Builder(c)
        nm.notify(ID, b.setContentTitle("⚠️ NafsGuard সুরক্ষা থেমে গেছে")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build())
    }
}

class WatchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Watchdog.check(context)
}

class WatchWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result {
        Watchdog.check(applicationContext)
        return Result.success()
    }
}
