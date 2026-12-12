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
    private const val REQ = 400   // ৪০০–৪০৫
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
        Item("azkar_m", "সকালের আযকার", "Morning Azkar", "sparkle", 6, 0,
            "সকালের আযকারের সময়", "Time for morning azkar",
            "দিনটি আল্লাহর স্মরণ দিয়ে শুরু করুন। কিছুক্ষণ সময় হলে আযকার পড়ে নিন।", "Begin your day with the remembrance of Allah. Take a few quiet minutes for your azkar.", "fajr", 30),
        Item("azkar_e", "সন্ধ্যার আযকার", "Evening Azkar", "sparkle", 17, 30,
            "সন্ধ্যার আযকারের সময়", "Time for evening azkar",
            "সন্ধ্যার আযকার পড়ার সুন্দর সময় এখন। আল্লাহর সুরক্ষা চেয়ে নিন।", "A good moment for your evening azkar. Ask Allah for His protection.", "asr", 20),
        Item("quran", "কুরআন তিলাওয়াত", "Quran Reading", "book", 8, 0,
            "আজকের কুরআন তিলাওয়াত", "Today's Quran reading",
            "অল্প হলেও আজ কুরআনের সাথে সময় কাটান। নিয়মিততাই আসল।", "Spend a little time with the Quran today, even a page. Consistency is what matters."),
        Item("tasks", "দৈনিক ইসলামী কাজ", "Daily Islamic Tasks", "check", 13, 30,
            "আজকের ছোট ছোট ভালো কাজ", "Today's small good deeds",
            "আজকের আমলের তালিকাটা একবার দেখে নিন। যতটুকু পারেন, ততটুকুই ভালো।", "Take a look at today's list of good deeds. Whatever you can do is good."),
        Item("sleep", "ঘুমের আগে", "Before Sleep", "moon", 22, 0,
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
