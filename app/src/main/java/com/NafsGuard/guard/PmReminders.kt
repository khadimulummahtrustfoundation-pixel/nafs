package com.NafsGuard.guard

import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * Practicing Muslim এর মৃদু দৈনিক রিমাইন্ডার (সালাত বাদে; সালাত আগের নামাজ-রিমাইন্ডারেই আছে)।
 * বিদ্যমান ReminderReceiver ও SchedReceiver-ই ব্যবহার হয়, তাই ম্যানিফেস্টে নতুন কিছু লাগে না।
 */
object PmReminders {
    class Item(val key: String, val bn: String, val en: String, val icon: String, val h: Int, val m: Int,
               val titleBn: String, val titleEn: String, val textBn: String, val textEn: String,
               /** "fajr" / "asr": ওয়াক্তের কত মিনিট পর (off) রিমাইন্ডার; null হলে শুধু নির্দিষ্ট সময় */
               val anchor: String? = null, val off: Int = 0)

    const val CH = "pm_reminders"
    private const val REQ = 400   // ৪০০–৪৯৯ (ITEMS এর সূচক)
    private const val NID = 7400
    private const val REQ_T = 500   // ৫০০+ : টাস্কভিত্তিক রিমাইন্ডার (PmContent.items এর সূচক)
    private const val NID_T = 7500

    fun anchorAuto(c: Context, it: Item) = it.anchor != null && PmStore.rmAuto(c, it.key)

    fun anchorLabel(c: Context, it: Item): String {
        val bn = PmUi.bn(c)
        val w = if (it.anchor == "fajr") (if (bn) "ফজরের" else "Fajr") else (if (bn) "আসরের" else "Asr")
        return if (bn) "$w ${PmUi.dg(c, "${it.off}")} মিনিট পর" else "${it.off} min after $w"
    }

    /** ওয়াক্তভিত্তিক পরের সময় (হিসাব না হলে -১) */
    private fun anchorNext(c: Context, it: Item, min: Long): Long {
        val pi = if (it.anchor == "fajr") 0 else 2
        for (d in 0..2) {
            val t = try { Reminders.timesFor(c, d)[Reminders.PRAYER_IDX[pi]] } catch (e: Throwable) { -1L }
            if (t > 0 && t + it.off * 60_000L >= min) return t + it.off * 60_000L
        }
        return -1L
    }

    /** টাস্কের ডিফল্ট রিমাইন্ডার সময় (রুটিন অনুযায়ী) */
    fun taskDefault(item: PmItem): Pair<Int, Int> = when (item.slot) {
        PmSlot.MORNING -> 6 to 30
        PmSlot.DAY -> 13 to 0
        PmSlot.AFTERNOON -> 16 to 30
        PmSlot.EVENING -> 18 to 30
        PmSlot.NIGHT -> 20 to 30
        PmSlot.SLEEP -> 22 to 0
        null -> 9 to 0
    }

    val ITEMS: List<Item> = listOf(
        Item("wake", "ঘুম থেকে জাগ্রত হওয়া", "Waking Up", "w_wake", 4, 30,
            "দিন শুরুর সময়", "Time to start the day",
            "ঘুম থেকে ওঠার দোয়া, মিসওয়াক ও অজু দিয়ে সুন্নাহ অনুযায়ী দিন শুরু করুন।", "Start the day the Sunnah way: the waking dua, miswak and wudu."),
        Item("fajr", "ফজর", "Fajr", "w_fajr", 5, 15,
            "ফজরের আমল", "Fajr practices",
            "ফজরের নামাজ ও নামাজ-পরবর্তী জিকির সেরে নিন।", "Complete your Fajr prayer and the dhikr after it.", "fajr", 10),
        Item("morning", "সকালের আমল", "Morning Practices", "w_sunrise", 6, 0,
            "সকালের দোয়া ও জিকির", "Morning duas and dhikr",
            "দিনটি আল্লাহর স্মরণ দিয়ে শুরু করুন। সকালের দোয়া ও জিকির পড়ে নিন।", "Begin your day with the remembrance of Allah. Recite your morning duas and dhikr.", "fajr", 30),
        Item("daystart", "দিনের শুরু", "Start of the Day", "clock", 7, 30,
            "দিনের প্রস্তুতি", "Getting ready for the day",
            "ইবাদত ও কর্মব্যস্ততার জন্য নিজেকে প্রস্তুত করুন।", "Prepare yourself for worship and the work of the day."),
        Item("quran", "কুরআন তিলাওয়াত", "Quran Reading", "book", 8, 0,
            "আজকের কুরআন তিলাওয়াত", "Today's Quran reading",
            "অল্প হলেও আজ কুরআনের সাথে সময় কাটান। নিয়মিততাই আসল।", "Spend a little time with the Quran today, even a page. Consistency is what matters."),
        Item("dhuhr", "যোহর", "Dhuhr", "w_dhuhr", 12, 15,
            "যোহরের আমল", "Dhuhr practices",
            "অজু করে যোহরের নামাজ আদায় করুন এবং নামাজ-পরবর্তী জিকির সেরে নিন।", "Make wudu, pray Dhuhr and complete the dhikr after it."),
        Item("asr", "আসর", "Asr", "w_asr", 15, 45,
            "আসরের আমল", "Asr practices",
            "আসরের নামাজ ও বিকেলের আমল মনে করিয়ে দিচ্ছি।", "A gentle reminder for Asr prayer and your afternoon practices.", "asr", 10),
        Item("maghrib", "মাগরিব", "Maghrib", "w_maghrib", 17, 35,
            "মাগরিবের আমল", "Maghrib practices",
            "সন্ধ্যা হয়ে গেছে। মাগরিবের নামাজ ও পরবর্তী জিকির সেরে নিন।", "Dusk has come. Pray Maghrib and complete the dhikr after it."),
        Item("isha", "ইশা", "Isha", "w_isha", 19, 15,
            "ইশার আমল", "Isha practices",
            "ইশার নামাজ ও বিতর আদায়ের সময়। দিনের শেষ ফরজ নামাজ ভুলবেন না।", "Time for Isha and Witr. Don't forget the last obligatory prayer of the day."),
        Item("sleep", "ঘুমাতে যাওয়া", "Going to Sleep", "w_sleep", 22, 0,
            "ঘুমের প্রস্তুতি", "Getting ready for sleep",
            "অজু, আযকার ও ডান কাতে শোয়া — ঘুমের সুন্নাহগুলো মনে করিয়ে দিচ্ছি।", "Wudu, azkar and lying on the right side — a gentle reminder of the sleep Sunnah."),
        Item("tawbah", "নৈশ তাওবাহ", "Nightly Tawbah", "drop", 22, 30,
            "আজ রাতের তাওবাহ", "Tonight's tawbah",
            "চোখ বন্ধ করার আগে আল্লাহর দিকে ফিরে আসুন। তাঁর রহমত অনেক বড়।", "Before you close your eyes, turn back to Allah. His mercy is vast.")
    )

    fun fmt(c: Context, h: Int, m: Int): String {
        val hh = if (h % 12 == 0) 12 else h % 12
        val ap = if (h < 12) PmUi.tr(c, "AM", "AM") else "PM"
        return PmUi.dg(c, "$hh:${if (m < 10) "0$m" else "$m"}") + " $ap"
    }

    /** অ্যান্ড্রয়েড ১৩+ এ নোটিফিকেশন অনুমতি চায় */
    fun askPermission(a: Activity) {
        try {
            if (Build.VERSION.SDK_INT >= 33 && a.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Session.keep = true
                a.requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 4401)
            }
        } catch (e: Throwable) {}
    }

    private fun pending(c: Context, i: Int, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(c, REQ + i,
            Intent(c, ReminderReceiver::class.java).setAction(Reminders.ACT_ALARM).putExtra("kind", "pm").putExtra("idx", i),
            flags or PendingIntent.FLAG_IMMUTABLE)

    private fun nextAt(h: Int, m: Int, min: Long): Long {
        val k = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        if (k.timeInMillis < min) k.add(Calendar.DAY_OF_YEAR, 1)
        return k.timeInMillis
    }

    /** চালু থাকা রিমাইন্ডারের পরের অ্যালার্ম বসায়, বন্ধগুলো বাতিল করে */
    fun scheduleAll(ctx: Context) {
        try { scheduleTasks(ctx) } catch (e: Throwable) {}
        val c = ctx.applicationContext
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val min = System.currentTimeMillis() + 30_000
        ITEMS.forEachIndexed { i, it ->
            if (PmStore.rmOn(c, it.key)) {
                val (h, m) = PmStore.rmTime(c, it.key, it.h, it.m)
                val pi = pending(c, i, PendingIntent.FLAG_UPDATE_CURRENT) ?: return@forEachIndexed
                val auto = if (anchorAuto(c, it)) anchorNext(c, it, min) else -1L
                val at = if (auto > 0) auto else nextAt(h, m, min)
                try {
                    if (Reminders.canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } catch (e: SecurityException) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
            } else {
                pending(c, i, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
            }
        }
    }

    private fun taskPending(c: Context, i: Int, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(c, REQ_T + i,
            Intent(c, ReminderReceiver::class.java).setAction(Reminders.ACT_ALARM).putExtra("kind", "pmt").putExtra("idx", i),
            flags or PendingIntent.FLAG_IMMUTABLE)

    fun scheduleTasks(ctx: Context) {
        val c = ctx.applicationContext
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val min = System.currentTimeMillis() + 30_000
        PmContent.items.forEachIndexed { i, item ->
            if (PmStore.taskRmOn(c, item.id)) {
                val d = taskDefault(item)
                val (h, m) = PmStore.taskRmTime(c, item.id, d.first, d.second)
                val pi = taskPending(c, i, PendingIntent.FLAG_UPDATE_CURRENT) ?: return@forEachIndexed
                val at = nextAt(h, m, min)
                try {
                    if (Reminders.canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } catch (e: SecurityException) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
            } else {
                taskPending(c, i, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
            }
        }
    }

    fun showTask(c: Context, i: Int) {
        val item = PmContent.items.getOrNull(i) ?: return
        if (!PmStore.taskRmOn(c, item.id)) return
        if (PmStore.isDone(c, item.id)) return   // আজ সম্পন্ন হয়ে গেলে আর বিরক্ত নয়
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val bn = Prefs.language(c) != "en"
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(NotificationChannel(CH, if (bn) "ইবাদতের মৃদু রিমাইন্ডার" else "Gentle ibadah reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, NID_T + i, Intent(c, LoginActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val name = if (bn) item.bn else item.en
        val text = (if (bn) "মৃদু স্মরণ: " else "A gentle reminder: ") + (if (bn) item.dbn else item.den)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CH) else Notification.Builder(c)
        b.setContentTitle(name).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
            .setSmallIcon(R.drawable.ic_moon).setAutoCancel(true).setContentIntent(open)
            .setCategory(Notification.CATEGORY_REMINDER)
        nm.notify(NID_T + i, b.build())
    }

    fun show(c: Context, i: Int) {
        val it = ITEMS.getOrNull(i) ?: return
        if (!PmStore.rmOn(c, it.key)) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val bn = Prefs.language(c) != "en"
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(NotificationChannel(CH, if (bn) "ইবাদতের মৃদু রিমাইন্ডার" else "Gentle ibadah reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, NID + i, Intent(c, LoginActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val text = if (bn) it.textBn else it.textEn
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CH) else Notification.Builder(c)
        b.setContentTitle(if (bn) it.titleBn else it.titleEn).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setSmallIcon(R.drawable.ic_moon).setAutoCancel(true).setContentIntent(open)
            .setCategory(Notification.CATEGORY_REMINDER)
        nm.notify(NID + i, b.build())
    }
}
