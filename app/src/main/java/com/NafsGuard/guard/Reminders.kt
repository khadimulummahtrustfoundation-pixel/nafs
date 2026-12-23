package com.NafsGuard.guard

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import java.util.Calendar
import java.util.TimeZone

/** ঝলক ট্যাবের সেভ করা সেটিংস (আলাদা SharedPreferences, বাকি অ্যাপের ডেটায় হাত দেয় না) */
object JPrefs {
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("jholok", Context.MODE_PRIVATE)

    class Place(val country: String, val en: String, val bn: String?, val lat: Double, val lng: Double, val tz: String)

    // ডিফল্ট: বাংলাদেশ / ঢাকা
    fun place(c: Context): Place {
        val s = sp(c)
        val saved = s.contains("areaEn")
        return Place(
            s.getString("country", "BD") ?: "BD",
            s.getString("areaEn", "Dhaka") ?: "Dhaka",
            if (saved) s.getString("areaBn", null) else "ঢাকা",
            s.getString("lat", null)?.toDoubleOrNull() ?: 23.8103,
            s.getString("lng", null)?.toDoubleOrNull() ?: 90.4125,
            s.getString("tz", "Asia/Dhaka") ?: "Asia/Dhaka"
        )
    }

    fun setPlace(c: Context, country: String, a: Places.Area) {
        sp(c).edit().putString("country", country).putString("areaEn", a.en).putString("areaBn", a.bn)
            .putString("lat", a.lat.toString()).putString("lng", a.lng.toString()).putString("tz", a.tz).apply()
    }

    fun method(c: Context): String = sp(c).getString("method", null) ?: PrayerCalc.defaultMethod(place(c).country)
    fun setMethod(c: Context, id: String) = sp(c).edit().putString("method", id).apply()
    fun asr(c: Context): Int = if (sp(c).contains("asr")) sp(c).getInt("asr", 2) else PrayerCalc.defaultAsr(place(c).country)
    fun setAsr(c: Context, v: Int) = sp(c).edit().putInt("asr", v).apply()
    /** দেশ বদলালে সেই দেশের ডিফল্ট পদ্ধতি ও আসর ফিরিয়ে আনা */
    fun resetMethodForCountry(c: Context) = sp(c).edit().remove("method").remove("asr").apply()

    // নামাজের নোটিফিকেশন (ডিফল্ট চালু, ৫ ওয়াক্তই)
    fun prayerOn(c: Context) = sp(c).getBoolean("prayerOn", true)
    fun setPrayerOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("prayerOn", v).apply()
    // আজানের সুর (ডিফল্ট চালু): ফজরে ফজরের আজান, বাকি ওয়াক্তে এক আজান
    fun adhanOn(c: Context) = sp(c).getBoolean("adhanOn", true)
    fun setAdhanOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("adhanOn", v).apply()
    fun prayerFlag(c: Context, i: Int) = sp(c).getBoolean("pf$i", true)
    fun setPrayerFlag(c: Context, i: Int, v: Boolean) = sp(c).edit().putBoolean("pf$i", v).apply()

    // পানি খাওয়া রিমাইন্ডার (ডিফল্ট বন্ধ; ব্যবহারকারী চালু করবেন)
    fun waterOn(c: Context) = sp(c).getBoolean("waterOn", false)
    fun setWaterOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("waterOn", v).apply()

    // সর্বশেষ কোন অ্যালার্ম কখন বেজেছে (একই অ্যালার্ম দুইবার না বাজতে, আবার ব্যাকগ্রাউন্ড থেকে বসানোর সময় আসন্ন অ্যালার্ম না হারাতে)
    fun lastRing(c: Context, key: String) = sp(c).getLong("lr_$key", 0L)
    fun setLastRing(c: Context, key: String, t: Long) = sp(c).edit().putLong("lr_$key", t).apply()

    private fun today(): String {
        val k = Calendar.getInstance()
        return "%04d%02d%02d".format(k[Calendar.YEAR], k[Calendar.MONTH] + 1, k[Calendar.DAY_OF_MONTH])
    }

    /** আজ যে স্লটগুলোতে পানি খাওয়া হয়েছে (দিন বদলালে নিজে থেকে খালি) */
    fun waterDone(c: Context): Set<Int> {
        val v = sp(c).getString("wd", "") ?: ""
        if (!v.startsWith(today() + ":")) return emptySet()
        return v.substringAfter(":").split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun setWaterDone(c: Context, idx: Int, done: Boolean) {
        val cur = waterDone(c).toMutableSet()
        if (done) cur.add(idx) else cur.remove(idx)
        sp(c).edit().putString("wd", today() + ":" + cur.sorted().joinToString(",")).apply()
    }
}

object Reminders {
    const val CH_PRAYER = "jholok_prayer"
    const val CH_WATER = "jholok_water"
    const val CH_ADHAN_FAJR = "jholok_adhan_fajr_v1"     // সাউন্ড চ্যানেল তৈরির পর বদলানো যায় না, তাই আলাদা আইডি
    const val CH_ADHAN = "jholok_adhan_v3"
    const val ACT_ALARM = "com.NafsGuard.guard.JHOLOK_ALARM"
    const val ACT_DONE = "com.NafsGuard.guard.JHOLOK_WATER_DONE"
    private const val REQ_PRAYER = 100   // ১০০–১০৪ (পরের ওয়াক্ত)
    private const val REQ_PRAYER2 = 110  // ১১০–১১৪ (তার পরের ওয়াক্ত: একটি মিস হলেও চেইন না ভাঙার জন্য)
    private const val REQ_WATER = 200    // ২০০–২০৮
    private const val REQ_DONE = 300
    private const val NID_PRAYER = 7100
    private const val NID_WATER = 7200

    fun bn(c: Context) = Prefs.language(c) != "en"

    // ---------- নামাজ ----------
    // ৫ ওয়াক্ত -> PrayerCalc.compute() এর times[] এর সূচক (০ ফজর, ২ যোহর, ৩ আসর, ৪ মাগরিব, ৫ ইশা)
    val PRAYER_IDX = intArrayOf(0, 2, 3, 4, 5)
    val PRAYER_BN = arrayOf("ফজর", "যোহর", "আসর", "মাগরিব", "ইশা")
    val PRAYER_BN_GEN = arrayOf("ফজরের", "যোহরের", "আসরের", "মাগরিবের", "ইশার")
    val PRAYER_EN = arrayOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")

    // শুক্রবারে যোহরের জায়গায় জুমা
    private fun jumuah(i: Int) = i == 1 && java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.FRIDAY
    fun nameBn(i: Int) = if (jumuah(i)) "জুমা" else PRAYER_BN[i]
    fun genBn(i: Int) = if (jumuah(i)) "জুমার" else PRAYER_BN_GEN[i]
    fun nameEn(i: Int) = if (jumuah(i)) "Jumu'ah" else PRAYER_EN[i]

    fun tzOf(id: String): TimeZone {
        val t = TimeZone.getTimeZone(id)
        // পুরোনো ফোনে অচেনা টাইমজোন আইডি দিলে Java চুপচাপ GMT দেয়; তখন ফোনের নিজের টাইমজোন
        return if (t.id == "GMT" && id != "GMT") TimeZone.getDefault() else t
    }

    /** পছন্দের এলাকার y/m/d তারিখের ৬টি সময় (epoch millis; হিসাব না হলে -১) */
    fun timesFor(c: Context, dayOffset: Int, from: Long = System.currentTimeMillis()): LongArray {
        val p = JPrefs.place(c)
        val tz = tzOf(p.tz)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = from; add(Calendar.DAY_OF_YEAR, dayOffset) }
        return PrayerCalc.computeEpoch(cal[Calendar.YEAR], cal[Calendar.MONTH] + 1, cal[Calendar.DAY_OF_MONTH],
            p.lat, p.lng, tz, PrayerCalc.method(JPrefs.method(c)), JPrefs.asr(c))
    }

    private fun nextPrayer(c: Context, i: Int, min: Long, now: Long): Long {
        for (off in 0..3) {
            val t = timesFor(c, off, now)[PRAYER_IDX[i]]
            if (t >= min) return t
        }
        return -1L
    }

    // ---------- পানি ----------
    class WaterSlot(val h: Int, val m: Int, val ml: Int, val bn: String, val en: String)

    // সুস্থ প্রাপ্তবয়স্কের জন্য একটি আদর্শ নমুনা: ৯ বারে ২৫০ মি.লি. করে = ২২৫০ মি.লি. (প্রায় ২.২৫ লিটার)
    val WATER = listOf(
        WaterSlot(7, 0, 250, "ঘুম থেকে উঠে — শরীর জাগাতে", "On waking up — to start the body"),
        WaterSlot(9, 0, 250, "সকালের কাজ শুরুর আগে", "Before starting the morning's work"),
        WaterSlot(10, 30, 250, "মাঝ-সকালে অল্প অল্প করে চুমুক দিন", "Mid-morning — sip slowly"),
        WaterSlot(12, 0, 250, "দুপুরের খাবারের আগে (খাওয়ার ৩০ মিনিট আগে)", "Before lunch (about 30 minutes before eating)"),
        WaterSlot(14, 0, 250, "দুপুরের খাবারের ১ ঘণ্টা পরে", "An hour after lunch"),
        WaterSlot(15, 30, 250, "বিকেলের ক্লান্তি কাটাতে", "To beat the afternoon slump"),
        WaterSlot(17, 0, 250, "বিকেলে", "Late afternoon"),
        WaterSlot(19, 0, 250, "রাতের খাবারের আগে", "Before dinner"),
        WaterSlot(21, 0, 250, "ঘুমের আগে — অল্প করে", "Before bed — a small amount")
    )
    val WATER_TOTAL_ML = WATER.sumOf { it.ml }

    private fun nextDaily(h: Int, m: Int, min: Long): Long {
        val k = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        if (k.timeInMillis < min) k.add(Calendar.DAY_OF_YEAR, 1)
        return k.timeInMillis
    }

    // ---------- অ্যালার্ম ----------
    private fun pending(c: Context, req: Int, kind: String, idx: Int, flags: Int, at: Long = 0L): PendingIntent? =
        PendingIntent.getBroadcast(c, req,
            Intent(c, ReminderReceiver::class.java).setAction(ACT_ALARM).putExtra("kind", kind).putExtra("idx", idx).putExtra("at", at),
            flags or PendingIntent.FLAG_IMMUTABLE)

    private fun cancel(c: Context, am: AlarmManager, req: Int) {
        pending(c, req, "", 0, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
    }

    /** এই অ্যালার্মের জন্য সবচেয়ে আগের গ্রহণযোগ্য সময়: সদ্য বাজা অ্যালার্ম বাদ, কিন্তু ২ মিনিটের মধ্যে আসন্ন/ফসকানো অ্যালার্ম ধরা */
    fun minFor(c: Context, key: String): Long =
        maxOf(JPrefs.lastRing(c, key) + 60_000L, System.currentTimeMillis() - 120_000L)

    fun canExact(c: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

    private fun set(c: Context, am: AlarmManager, req: Int, at: Long, kind: String, idx: Int) {
        val pi = pending(c, req, kind, idx, PendingIntent.FLAG_UPDATE_CURRENT, at) ?: return
        try {
            if (kind == "prayer") {
                // নামাজ সবসময় "অ্যালার্ম ঘড়ি" হিসেবে বসে (ফোনের ক্লক অ্যালার্মের মতো): Doze, ব্যাটারি সেভার ও
                // Exact-alarm অনুমতি ছাড়াও ঠিক সময়ে বাজে। আজান বন্ধ থাকলে শুধু নোটিফিকেশন দেখায়।
                val show = PendingIntent.getActivity(c, req, Intent(c, LoginActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
                am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
            } else if (canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: Throwable) {
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) } catch (x: Throwable) {}
        }
    }

    /** সব নামাজ ও পানির পরের অ্যালার্ম নতুন করে বসায় (সেটিং বদলালে, অ্যালার্ম বাজলে, ফোন চালু হলে) */
    fun scheduleAll(ctx: Context) {
        val c = ctx.applicationContext
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        for (i in 0..4) {
            val min = minFor(c, "prayer$i")
            val t = if (JPrefs.prayerOn(c) && JPrefs.prayerFlag(c, i)) nextPrayer(c, i, min, now) else -1L
            if (t > 0) set(c, am, REQ_PRAYER + i, t, "prayer", i) else cancel(c, am, REQ_PRAYER + i)
            // তার পরের ওয়াক্তও আগেই বসানো থাকে
            val t2 = if (t > 0) nextPrayer(c, i, t + 60_000L, now) else -1L
            if (t2 > 0) set(c, am, REQ_PRAYER2 + i, t2, "prayer", i) else cancel(c, am, REQ_PRAYER2 + i)
        }
        WATER.forEachIndexed { i, s ->
            if (JPrefs.waterOn(c)) set(c, am, REQ_WATER + i, nextDaily(s.h, s.m, minFor(c, "water$i")), "water", i)
            else cancel(c, am, REQ_WATER + i)
        }
        try { PmReminders.scheduleAll(c) } catch (e: Throwable) {}   // Practicing Muslim এর মৃদু রিমাইন্ডার
        keepAlive(c)
    }

    /** ফোন অ্যালার্ম মুছে ফেললেও প্রতি ~৬ ঘণ্টায় ব্যাকগ্রাউন্ডে সব অ্যালার্ম আবার বসিয়ে দেয় (ফোন চালু থাকলেই) */
    fun keepAlive(c: Context) {
        try {
            val req = androidx.work.PeriodicWorkRequestBuilder<SchedWorker>(6, java.util.concurrent.TimeUnit.HOURS).build()
            androidx.work.WorkManager.getInstance(c).enqueueUniquePeriodicWork("nafs_alarm_keepalive", androidx.work.ExistingPeriodicWorkPolicy.KEEP, req)
        } catch (e: Throwable) {}
    }

    // ---------- নোটিফিকেশন ----------
    private fun adhanUri(c: Context, res: Int): Uri = Uri.parse("android.resource://${c.packageName}/$res")

    private fun channels(c: Context, nm: NotificationManager) {
        if (Build.VERSION.SDK_INT < 26) return
        nm.deleteNotificationChannel("jholok_adhan_v2")   // পুরনো আজানের চ্যানেল
        nm.createNotificationChannel(NotificationChannel(CH_PRAYER, if (bn(c)) "নামাজের ওয়াক্ত (সাধারণ শব্দ)" else "Prayer times (default sound)", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CH_WATER, if (bn(c)) "পানি খাওয়ার রিমাইন্ডার" else "Water reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        nm.createNotificationChannel(NotificationChannel(CH_ADHAN_FAJR, if (bn(c)) "ফজরের আজান" else "Fajr adhan", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(adhanUri(c, R.raw.adhan_fajr), attrs)
        })
        nm.createNotificationChannel(NotificationChannel(CH_ADHAN, if (bn(c)) "আজান (যোহর, আসর, মাগরিব, ইশা)" else "Adhan (Dhuhr, Asr, Maghrib, Isha)", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(adhanUri(c, R.raw.adhan_normal), attrs)
        })
    }

    private fun builder(c: Context, ch: String): Notification.Builder =
        if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, ch) else Notification.Builder(c)

    /** ওয়াক্তের অ্যালার্ম: আজান চালু থাকলে অ্যালার্ম হিসেবে, নাহলে (বা অনেক দেরিতে এলে) সাধারণ নোটিফিকেশন */
    fun ringPrayer(c: Context, i: Int, at: Long) {
        if (!JPrefs.prayerOn(c) || !JPrefs.prayerFlag(c, i)) return
        val late = at > 0 && System.currentTimeMillis() - at > 10 * 60_000L   // ফোন বন্ধ ছিল / সময় বদলেছে
        if (late) showPrayer(c, i, silent = true)
        else if (!JPrefs.adhanOn(c) || !AdhanService.start(c, i)) showPrayer(c, i)
    }

    fun showPrayer(c: Context, i: Int, silent: Boolean = false) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        channels(c, nm)
        val bn = bn(c)
        val title = if (bn) "নামাজের সময় হয়েছে" else "Prayer time"
        val text = if (bn) "${genBn(i)} নামাজ পড়ার ওয়াক্ত হয়েছে।" else "It is time for ${nameEn(i)} prayer."
        val open = PendingIntent.getActivity(c, NID_PRAYER + i, Intent(c, LoginActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val adhan = !silent && JPrefs.adhanOn(c)
        val ch = if (silent) CH_PRAYER else if (!adhan) CH_PRAYER else if (i == 0) CH_ADHAN_FAJR else CH_ADHAN
        val b = builder(c, ch).setContentTitle(title).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setSmallIcon(R.drawable.ic_moon).setAutoCancel(true).setContentIntent(open)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setOnlyAlertOnce(silent)
        if (silent && Build.VERSION.SDK_INT >= 26) b.setGroup("adhan_done").setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)   // শব্দ ছাড়া
        if (!silent && Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_HIGH)
            if (adhan) b.setSound(adhanUri(c, if (i == 0) R.raw.adhan_fajr else R.raw.adhan_normal)).setDefaults(Notification.DEFAULT_VIBRATE or Notification.DEFAULT_LIGHTS)
            else b.setDefaults(Notification.DEFAULT_ALL)
        }
        nm.notify(NID_PRAYER + i, b.build())
    }

    fun showWater(c: Context, i: Int) {
        if (i !in WATER.indices || i in JPrefs.waterDone(c)) return   // আজ ইতিমধ্যে খেয়ে থাকলে আর বিরক্ত নয়
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        channels(c, nm)
        val bn = bn(c)
        val s = WATER[i]
        val glasses = if (s.ml == 250) (if (bn) "১ গ্লাস" else "1 glass") else ""
        val doneCount = JPrefs.waterDone(c).size
        val title = if (bn) "পানি খাওয়ার সময়" else "Time to drink water"
        val text = if (bn)
            "এখন $glasses (${PrayerCalc.digits("${s.ml}", true)} মি.লি.) পানি পান করুন — ${s.bn}। আজ ${PrayerCalc.digits("$doneCount", true)}/${PrayerCalc.digits("${WATER.size}", true)} গ্লাস হয়েছে।"
        else "Drink $glasses (${s.ml} ml) of water now — ${s.en}. $doneCount/${WATER.size} glasses so far today."
        val open = PendingIntent.getActivity(c, NID_WATER + i, Intent(c, LoginActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val doneIntent = PendingIntent.getBroadcast(c, REQ_DONE + i,
            Intent(c, ReminderReceiver::class.java).setAction(ACT_DONE).putExtra("idx", i),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = builder(c, CH_WATER).setContentTitle(title).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setSmallIcon(R.drawable.ic_drop).setAutoCancel(true).setContentIntent(open)
            .setCategory(Notification.CATEGORY_REMINDER)
            .addAction(Notification.Action.Builder(Icon.createWithResource(c, R.drawable.ic_check),
                if (bn) "খেয়েছি" else "Done", doneIntent).build())
        nm.notify(NID_WATER + i, b.build())
    }

    fun waterDone(c: Context, i: Int) {
        JPrefs.setWaterDone(c, i, true)
        (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NID_WATER + i)
    }
}

/** অ্যালার্ম বাজলে নোটিফিকেশন দেখায় এবং পরের অ্যালার্ম বসায়; নোটিফিকেশনের "খেয়েছি" বাটনও এখানে আসে */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = context.applicationContext
        try {
            when (intent.action) {
                Reminders.ACT_ALARM -> {
                    val idx = intent.getIntExtra("idx", 0)
                    JPrefs.setLastRing(c, "${intent.getStringExtra("kind")}$idx", System.currentTimeMillis())
                    when (intent.getStringExtra("kind")) {
                        "prayer" -> if (idx in 0..4) Reminders.ringPrayer(c, idx, intent.getLongExtra("at", 0L))
                        "water" -> Reminders.showWater(c, idx)
                        "pm" -> PmReminders.show(c, idx)
                        "pmt" -> PmReminders.showTask(c, idx)
                    }
                    Reminders.scheduleAll(c)
                }
                Reminders.ACT_DONE -> intent.getIntExtra("idx", -1).let { if (it in Reminders.WATER.indices) Reminders.waterDone(c, it) }
            }
        } catch (e: Throwable) {}
    }
}

/** ফোন চালু / অ্যাপ আপডেট / সময় বা টাইমজোন বদলালে অ্যালার্ম আবার বসায় */
class SchedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try { Reminders.scheduleAll(context) } catch (e: Throwable) {}
    }
}

/** ব্যাকগ্রাউন্ড পাহারাদার: অ্যাপ বন্ধ থাকলেও অ্যালার্ম ঠিকঠাক আছে কিনা নিশ্চিত করে */
class SchedWorker(c: Context, p: androidx.work.WorkerParameters) : androidx.work.Worker(c, p) {
    override fun doWork(): Result {
        try { Reminders.scheduleAll(applicationContext) } catch (e: Throwable) {}
        return Result.success()
    }
}
