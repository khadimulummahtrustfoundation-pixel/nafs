package com.NafsGuard.guard

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ListView
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import java.util.Calendar
import java.util.TimeZone

/** "ঝলক" ট্যাব: নামাজের সময়সূচি, কুরআন পড়া, পানি খাওয়ার রিমাইন্ডার */
object Jholok {

    private fun isBn(c: Context) = Prefs.language(c) != "en"
    private fun tr(c: Context, bn: String, en: String) = if (isBn(c)) bn else en
    private fun dg(c: Context, s: String) = PrayerCalc.digits(s, isBn(c))

    private val MONTHS_BN = arrayOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    private val MONTHS_EN = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

    /** "আরও" ট্যাব: ৮টি মেনু; প্রতিটিতে চাপ দিলে আলাদা পেজে খোলে */
    fun page(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        try { Reminders.scheduleAll(c) } catch (e: Throwable) {}
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val card = Ui.dcard(c)
        card.addView(menuRow(c, "moon", tr(c, "নামাজের সময়সূচি", "Prayer Times"),
            tr(c, "ওয়াক্তের সময় ও নোটিফিকেশন", "Prayer times and alerts")) { openPage(a, MoreActivity.PRAYER) })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "clock", tr(c, "ইসলামিক ক্যালেন্ডার", "Islamic Calendar"),
            tr(c, "আরবি, বাংলা ও ইংরেজি তারিখ", "Arabic, Bangla and English dates")) { openPage(a, MoreActivity.CALENDAR) })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "book", tr(c, "কুরআন ও হাদিস পাঠ", "Quran & Hadith"),
            tr(c, "কুরআন পড়ুন, শুনুন ও হাদিস পড়ুন", "Read Quran and Hadith")) {
            Session.keep = true
            try { a.startActivity(Intent(a, QuranActivity::class.java)) } catch (e: Exception) { Session.keep = false }
        })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "sparkle", tr(c, "আল্লাহর ৯৯ নাম", "99 Names of Allah"),
            tr(c, "আরবি, উচ্চারণ ও অর্থসহ", "Arabic, pronunciation and meaning")) { openPage(a, MoreActivity.NAMES) })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "drop", tr(c, "পানি খাওয়ার রিমাইন্ডার", "Water Reminder"),
            tr(c, "আদর্শ চার্ট অনুযায়ী মনে করিয়ে দেবে", "Reminds you following an ideal chart")) { openPage(a, MoreActivity.WATER) })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "mosque", tr(c, "মসজিদ ফাইন্ডার", "Mosque Finder"),
            tr(c, "কাছের মসজিদ ও লাইভ দিকনির্দেশনা", "Nearby mosques with live directions")) { openPage(a, MoreActivity.MOSQUE) })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "compass", tr(c, "কিবলা ফাইন্ডার", "Qibla Finder"),
            tr(c, "কম্পাসে কিবলার দিক দেখুন", "Find the Qibla direction with a compass")) { openPage(a, MoreActivity.QIBLA) })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "steps", tr(c, "পদক্ষেপ গণনা", "Step Counter"),
            tr(c, "আজ কত পা হাঁটলেন", "See how many steps you walked today")) { openPage(a, MoreActivity.STEPS) })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "video", tr(c, "ভিডিও", "Videos"),
            tr(c, "ভিডিও দেখুন, ফুল স্ক্রিনেও", "Watch videos, also in full screen")) {
            Session.keep = true
            try { a.startActivity(Intent(a, VideoActivity::class.java)) } catch (e: Exception) { Session.keep = false }
        })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "edit", tr(c, "হিসাব", "Hisab (Accounts)"),
            tr(c, "আয়, খরচ, বাকি ও রসিদ", "Income, expenses, dues and receipts")) {
            Session.keep = true
            try { a.startActivity(Intent(a, HisabActivity::class.java)) } catch (e: Exception) { Session.keep = false }
        })
        card.addView(Ui.divider(c))
        card.addView(menuRow(c, "heart", tr(c, "দান করুন", "Donate"),
            tr(c, "আস-সুন্নাহ ফাউন্ডেশন", "As-Sunnah Foundation")) {
            Session.keep = true
            try { a.startActivity(Intent(a, DonateActivity::class.java)) } catch (e: Exception) { Session.keep = false }
        })
        root.addView(card)
        return root
    }

    /** আলাদা পেজের ভেতরের কনটেন্ট (MoreActivity থেকে ডাকা হয়) */
    fun prayerPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        clearLive()
        try { Reminders.scheduleAll(a) } catch (e: Throwable) {}
        return LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; addView(prayerCard(a, rebuild)) }
    }

    fun waterPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        try { Reminders.scheduleAll(a) } catch (e: Throwable) {}
        return LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; addView(waterCard(a, rebuild)) }
    }

    private fun openPage(a: Activity, which: String) {
        Session.keep = true
        try { a.startActivity(Intent(a, MoreActivity::class.java).putExtra(MoreActivity.EXTRA, which)) }
        catch (e: Exception) { Session.keep = false }
    }

    private fun menuRow(c: Context, icon: String, title: String, sub: String, onClick: () -> Unit) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(0, Ui.dp(c, 12), 0, Ui.dp(c, 12))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        addView(Ui.tile(c, icon), LinearLayout.LayoutParams(Ui.dp(c, 42), Ui.dp(c, 42)))
        val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        mid.addView(TextView(c).apply { text = title; textSize = 15.5f; setTextColor(Ui.TXT); typeface = Ui.tf(c, true) })
        mid.addView(TextView(c).apply { text = sub; textSize = 12.5f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false) })
        addView(mid, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = Ui.dp(c, 12); rightMargin = Ui.dp(c, 8) })
        addView(Ui.iconView(c, "chevron", 22, Ui.TXT2))
        setOnClickListener { onClick() }
    }

    // =====================================================================
    // ১. নামাজের সময়সূচি
    // =====================================================================
    private fun prayerCard(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val bn = isBn(c)
        val p = JPrefs.place(c)
        val tz = Reminders.tzOf(p.tz)
        val meth = PrayerCalc.method(JPrefs.method(c))
        val asr = JPrefs.asr(c)
        val card = Ui.dcard(c)
        card.addView(Ui.sectionHeader(c, "moon", tr(c, "নামাজের সময়সূচি", "Prayer Times")))

        // --- দেশ ও এলাকা ---
        val country = Places.country(c, p.country)
        val countryName = if (country == null) p.country else if (bn) country.bn else country.en
        val areaName = if (bn && p.bn != null) p.bn else p.en
        card.addView(selectRow(c, tr(c, "দেশ", "Country"), countryName) { pickCountry(a, rebuild) })
        card.addView(selectRow(c, tr(c, "এলাকা", "Area"), areaName) { pickArea(a, rebuild) })
        card.addView(selectRow(c, tr(c, "হিসাব পদ্ধতি", "Calculation method"), if (bn) meth.bn else meth.en) { pickMethod(a, rebuild) })
        card.addView(selectRow(c, tr(c, "আসরের হিসাব", "Asr calculation"),
            if (asr == 2) tr(c, "হানাফি (ছায়া ২ গুণ)", "Hanafi (shadow ×2)") else tr(c, "শাফেয়ি / মালেকি / হাম্বলি (ছায়া ১ গুণ)", "Shafi'i / Maliki / Hanbali (shadow ×1)")) { pickAsr(a, rebuild) })

        // --- আজকের সময় ---
        val now = System.currentTimeMillis()
        val today = Reminders.timesFor(c, 0, now)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = now }
        val dateLine = dg(c, "${cal[Calendar.DAY_OF_MONTH]}") + " " + (if (bn) MONTHS_BN else MONTHS_EN)[cal[Calendar.MONTH]] + " " + dg(c, "${cal[Calendar.YEAR]}")

        // --- বর্তমান ওয়াক্ত / পরের ওয়াক্ত (লাইভ কাউন্টডাউন) ---
        val tomorrow = Reminders.timesFor(c, 1, now)
        val fajrT = today[0]; val sunT = today[1]; val dhuT = today[2]; val asrT = today[3]; val magT = today[4]; val ishT = today[5]
        // cur/next = নামাজের সূচক (০ ফজর, ১ যোহর, ২ আসর, ৩ মাগরিব, ৪ ইশা); cur = -১ হলে এখন কোনো ওয়াক্ত চলমান নেই
        val cur: Int; val curEnd: Long; val next: Int; val nextT: Long
        when {
            fajrT > 0 && now < fajrT -> { cur = 4; curEnd = fajrT; next = 0; nextT = fajrT }          // মধ্যরাতের পর ইশার ওয়াক্ত ফজর পর্যন্ত
            sunT > 0 && now < sunT -> { cur = 0; curEnd = sunT; next = 1; nextT = dhuT }              // ফজর সূর্যোদয় পর্যন্ত
            dhuT > 0 && now < dhuT -> { cur = -1; curEnd = -1L; next = 1; nextT = dhuT }              // সূর্যোদয় থেকে যোহর: ওয়াক্ত নেই
            asrT > 0 && now < asrT -> { cur = 1; curEnd = asrT; next = 2; nextT = asrT }
            magT > 0 && now < magT -> { cur = 2; curEnd = magT; next = 3; nextT = magT }
            ishT > 0 && now < ishT -> { cur = 3; curEnd = ishT; next = 4; nextT = ishT }
            else -> { cur = 4; curEnd = tomorrow[0]; next = 0; nextT = tomorrow[0] }                  // ইশা পরদিনের ফজর পর্যন্ত
        }
        fun pName(i: Int) = if (bn) Reminders.PRAYER_BN[i] else Reminders.PRAYER_EN[i]
        val panelBg = GradientDrawable().apply { cornerRadius = Ui.dp(c, 18).toFloat(); setColor(Ui.withAlpha(Ui.NEON, 22)); setStroke(Ui.dp(c, 1), Ui.withAlpha(Ui.NEON, 80)) }
        val panel = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = panelBg
            setPadding(Ui.dp(c, 12), Ui.dp(c, 12), Ui.dp(c, 12), Ui.dp(c, 12))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 12) }
        }
        val curTv = TextView(c).apply {
            textSize = 15f; typeface = Ui.tf(c, true); gravity = Gravity.CENTER
            if (cur >= 0) { text = "● " + tr(c, "ওয়াক্ত চলমান: ", "In progress: ") + pName(cur); setTextColor(Ui.NEON) }
            else { text = tr(c, "এখন কোনো নামাজের ওয়াক্ত চলমান নেই", "No prayer time in progress right now"); setTextColor(Ui.TXT2) }
        }
        val curEndTv = TextView(c).apply { textSize = 12f; typeface = Ui.tf(c, false); setTextColor(Ui.TXT2); gravity = Gravity.CENTER; visibility = if (cur >= 0 && curEnd > 0) View.VISIBLE else View.GONE }
        val nextTitle = TextView(c).apply {
            text = tr(c, "পরের ওয়াক্ত: ", "Next: ") + pName(next) + " • " + fmtTime(c, nextT, tz, next)
            textSize = 13.5f; typeface = Ui.tf(c, true); setTextColor(Ui.TXT); gravity = Gravity.CENTER
            setPadding(0, Ui.dp(c, 10), 0, 0)
        }
        val nextCd = TextView(c).apply { textSize = 30f; typeface = Ui.tf(c, true); setTextColor(Ui.NEON); gravity = Gravity.CENTER }
        val nextLeft = TextView(c).apply { text = tr(c, "বাকি", "remaining"); textSize = 12f; typeface = Ui.tf(c, false); setTextColor(Ui.TXT2); gravity = Gravity.CENTER }
        panel.addView(curTv); panel.addView(curEndTv); panel.addView(nextTitle); panel.addView(nextCd); panel.addView(nextLeft)
        card.addView(panel)

        // --- সাহরী (ফজরের শুরু) ও ইফতার (মাগরিবের শুরু) ---
        val sahriT = if (fajrT > 0 && now < fajrT) fajrT else tomorrow[0]
        val iftarT = if (magT > 0 && now < magT) magT else tomorrow[4]
        val sahriCd = TextView(c).apply { textSize = 15f; typeface = Ui.tf(c, true); setTextColor(Ui.CYAN); gravity = Gravity.CENTER }
        val iftarCd = TextView(c).apply { textSize = 15f; typeface = Ui.tf(c, true); setTextColor(Ui.AMBER); gravity = Gravity.CENTER }
        val twin = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 10) }
        }
        twin.addView(miniTile(c, tr(c, "সাহরী শেষ", "Suhoor ends"), fmtTime(c, sahriT, tz, 0), sahriCd, Ui.CYAN),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = Ui.dp(c, 5) })
        twin.addView(miniTile(c, tr(c, "ইফতার", "Iftar"), fmtTime(c, iftarT, tz, 3), iftarCd, Ui.AMBER),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = Ui.dp(c, 5) })
        card.addView(twin)

        // প্রতি সেকেন্ডে MoreActivity থেকে tick() ডাকা হয়; কোনো ওয়াক্তের সীমা পেরোলে পুরো পেজ নতুন করে সাজানো হয়
        val extra = extraTimes(c, now, today, tomorrow)
        val boundary = (listOf(fajrT, sunT, dhuT, asrT, magT, ishT, tomorrow[0]) + extra.flatMap { listOf(it.start, it.end) }).filter { it > now }.minOrNull() ?: Long.MAX_VALUE
        var fired = false
        val update: () -> Unit = {
            val t = System.currentTimeMillis()
            nextCd.text = hms(c, nextT - t)
            sahriCd.text = hms(c, sahriT - t) + " " + tr(c, "বাকি", "left")
            iftarCd.text = hms(c, iftarT - t) + " " + tr(c, "বাকি", "left")
            if (cur >= 0 && curEnd > 0) curEndTv.text = tr(c, "এই ওয়াক্ত শেষ হতে বাকি ", "This prayer time ends in ") + hms(c, curEnd - t)
        }
        update()
        live.add {
            if (!fired && System.currentTimeMillis() >= boundary) { fired = true; rebuild() }
            else update()
        }
        card.addView(Ui.dtext(c, "${tr(c, "আজ", "Today")}, $dateLine • ${tr(c, "স্থানীয় সময়", "local time")}", 12f, false, Ui.TXT2).apply { gravity = Gravity.CENTER })

        // --- নোটিফিকেশন মাস্টার সুইচ ---
        val on = JPrefs.prayerOn(c)
        card.addView(Ui.toggleRow(c, "bell", tr(c, "ওয়াক্ত হলে নোটিফিকেশন", "Notify at prayer time"),
            tr(c, "ওয়াক্ত শুরু হলেই মনে করিয়ে দেবে (অফলাইনেও)", "Reminds you when each prayer begins (works offline)"), on) {
            JPrefs.setPrayerOn(c, !on)
            if (!on) askNotif(a)
            Reminders.scheduleAll(c); rebuild()
        })
        if (on) {
            val adhanOn = JPrefs.adhanOn(c)
            card.addView(Ui.toggleRow(c, "bell", tr(c, "আজান অ্যালার্ম", "Adhan alarm"),
                tr(c, "ওয়াক্ত হলে অ্যালার্মের মতো আজান বাজবে, সাইলেন্ট মোডেও (অফলাইনে)", "Rings the adhan like an alarm at prayer time, even on silent (offline)"), adhanOn) {
                JPrefs.setAdhanOn(c, !adhanOn)
                if (!adhanOn) askNotif(a) else AdhanService.stop(c)
                Reminders.scheduleAll(c); rebuild()
            })
            if (adhanOn) {
                card.addView(Ui.note(c, tr(c, "আজানের আওয়াজ ফোনের \"অ্যালার্ম\" ভলিউম অনুযায়ী হবে।", "The adhan follows your phone's alarm volume.")))
                card.addView(Ui.dbutton(c, tr(c, "এখনই আজান পরীক্ষা করুন", "Test the adhan now"), true) { AdhanService.start(c, 1) })
                val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                if (android.os.Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) {
                    card.addView(Ui.note(c, tr(c, "লক স্ক্রিনে আজানের পেজ দেখাতে \"ফুল-স্ক্রিন নোটিফিকেশন\" অনুমতি দিন।",
                        "Allow full-screen notifications so the adhan screen can appear over the lock screen."), true))
                    card.addView(Ui.dbutton(c, tr(c, "ফুল-স্ক্রিন অনুমতি দিন", "Allow full-screen alerts"), true) {
                        try {
                            Session.keep = true
                            a.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${c.packageName}")))
                        } catch (e: Exception) { Session.keep = false }
                    })
                }
            }
        }
        if (on && needsNotifPerm(a)) {
            card.addView(Ui.note(c, tr(c, "নোটিফিকেশন বন্ধ আছে। নিচের বাটনে চাপ দিয়ে অনুমতি দিন, নাহলে ওয়াক্তের বার্তা আসবে না।",
                "Notifications are blocked. Tap below to allow them, otherwise prayer alerts will not appear."), true))
            card.addView(Ui.dbutton(c, tr(c, "নোটিফিকেশনের অনুমতি দিন", "Allow notifications"), true) { askNotif(a) })
        }
        if (on && !Reminders.canExact(c)) {
            card.addView(Ui.note(c, tr(c, "সঠিক মিনিটে বাজার জন্য \"Alarms & reminders\" অনুমতি লাগবে। না দিলে কয়েক মিনিট দেরিতে আসতে পারে।",
                "Allow \"Alarms & reminders\" so alerts arrive on the exact minute. Without it they may be a few minutes late."), true))
            card.addView(Ui.dbutton(c, tr(c, "অ্যালার্মের অনুমতি দিন", "Allow exact alarms"), true) {
                try {
                    Session.keep = true
                    a.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${c.packageName}")))
                } catch (e: Exception) { Session.keep = false }
            })
        }
        card.addView(Ui.divider(c))

        // --- সময়ের সারণি ---
        val rows = listOf(0 to 0, 1 to -1, 2 to 1, 3 to 2, 4 to 3, 5 to 4) // (times সূচক, নামাজ সূচক; সূর্যোদয়ের নামাজ নেই)
        val times = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 8))
            background = GradientDrawable().apply { cornerRadius = Ui.dp(c, 20).toFloat(); setStroke(Ui.dp(c, 2), GOLD) }
        }
        times.addView(TextView(c).apply {
            text = tr(c, "নামাজের সময়", "Prayer times"); textSize = 18f; typeface = Ui.tf(c, true)
            setTextColor(GOLD); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = Ui.dp(c, 4) })
        for ((ti, pi) in rows) {
            val name = if (ti == 1) tr(c, "সূর্যোদয়", "Sunrise") else if (bn) Reminders.PRAYER_BN[pi] else Reminders.PRAYER_EN[pi]
            val isCur = pi >= 0 && pi == cur
            val isNext = pi >= 0 && (isCur || (cur < 0 && pi == next))
            times.addView(timeRow(c, WAKT_ICONS[ti], name, fmtTime(c, today[ti], tz, if (ti == 1) 6 else pi), isNext, if (isCur) tr(c, "ওয়াক্ত চলমান", "In progress") else null,
                if (pi >= 0 && on) JPrefs.prayerFlag(c, pi) else null, pi >= 0 && ti != 1) {
                JPrefs.setPrayerFlag(c, pi, !JPrefs.prayerFlag(c, pi)); Reminders.scheduleAll(c); rebuild()
            })
        }
        card.addView(times, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = Ui.dp(c, 10); bottomMargin = Ui.dp(c, 6)
        })
        // --- নফল সালাত ও নিষিদ্ধ সময় ---
        card.addView(extraBox(c, tr(c, "নফল সালাতের সময়", "Voluntary (Nafl) prayers"), extra.filter { !it.forbidden }, GOLD, tz, now))
        card.addView(extraBox(c, tr(c, "নামাজের নিষিদ্ধ সময়", "Forbidden times"), extra.filter { it.forbidden }, RED, tz, now))
        card.addView(Ui.note(c, tr(c, "তাহাজ্জুদ ইশার পর থেকে ফজরের আগ পর্যন্ত পড়া যায়; এখানে উত্তম সময় (রাতের শেষ তৃতীয়াংশ) দেখানো হয়েছে। হাদিসে চাশতের নামাজকেও \"আওয়াবিন\" বলা হয়েছে (সহিহ মুসলিম ৭৪৮)।",
            "Tahajjud may be prayed after Isha until Fajr; the best time (last third of the night) is shown. A hadith also calls the Duha prayer \"Awwabin\" (Sahih Muslim 748).")))
        card.addView(Ui.note(c, tr(c, "নিষিদ্ধ সময়গুলো আনুমানিক ও সতর্কতামূলক। সূর্যাস্তের সময়েও ওই দিনের আসর বাকি থাকলে পড়ে নিতে হবে। এছাড়া ফজরের ফরজের পর সূর্যোদয় এবং আসরের ফরজের পর সূর্যাস্ত পর্যন্ত নফল নামাজ নেই। মাসআলার জন্য আলেমের পরামর্শ নিন।",
            "Forbidden times are approximate. If that day's Asr is still unprayed, pray it even near sunset. There are also no voluntary prayers after Fajr until sunrise, or after Asr until sunset. Ask a scholar for rulings.")))
        card.addView(Ui.note(c, tr(c, "সাহরীর শেষ সময় = ফজরের ওয়াক্ত শুরু, ইফতার = মাগরিবের ওয়াক্ত শুরু (সূর্যাস্ত)। সতর্কতার জন্য সাহরী কয়েক মিনিট আগে শেষ করা ভালো।",
            "Suhoor ends when Fajr begins; Iftar is at Maghrib (sunset). It is wise to finish suhoor a few minutes early.")))
        card.addView(Ui.note(c, tr(c, "সময় সরাসরি ফোনে হিসাব হয়, ইন্টারনেট লাগে না। স্থানীয় মসজিদের ক্যালেন্ডারের সাথে ১–২ মিনিট তফাত হতে পারে; দরকারে ওপরে হিসাব পদ্ধতি বদলান।",
            "Times are calculated on the phone, no internet needed. They may differ by 1–2 minutes from your local mosque calendar; change the method above if needed.")))
        card.addView(Ui.iconButton(c, "clock", tr(c, "এই মাসের পুরো সূচি", "Full month timetable"), true) {
            showMonth(a, cal[Calendar.YEAR], cal[Calendar.MONTH] + 1)
        })
        return card
    }

    // ---------- নফল ও নিষিদ্ধ সময় ----------
    private class Extra(val bn: String, val en: String, val start: Long, val end: Long, val preBn: String, val forbidden: Boolean)

    private val RED = Color.parseColor("#FF6B6B")

    private fun extraTimes(c: Context, now: Long, today: LongArray, tomorrow: LongArray): List<Extra> {
        val min = 60_000L
        val fajr = today[0]; val sun = today[1]; val dhu = today[2]; val mag = today[4]; val isha = today[5]
        val out = ArrayList<Extra>()
        fun add(bn: String, en: String, s: Long, e: Long, pre: String, forbidden: Boolean = false) {
            if (s > 0 && e > s) out.add(Extra(bn, en, s, e, pre, forbidden))
        }
        // তাহাজ্জুদ: রাতের (মাগরিব থেকে ফজর) শেষ তৃতীয়াংশ। ফজরের আগে হলে গত রাত, নাহলে আসন্ন রাত
        val beforeFajr = fajr > 0 && now < fajr
        val nightStart = if (beforeFajr) Reminders.timesFor(c, -1, now)[4] else mag
        val nightEnd = if (beforeFajr) fajr else tomorrow[0]
        if (nightStart > 0 && nightEnd > nightStart) add("তাহাজ্জুদ", "Tahajjud", nightEnd - (nightEnd - nightStart) / 3, nightEnd, "রাত")
        if (sun > 0 && dhu > 0 && mag > 0) {
            val ishraq = sun + 15 * min
            val duha = sun + (mag - sun) / 4   // দিনের এক-চতুর্থাংশ পার হলে
            add("ইশরাক", "Ishraq", ishraq, duha, "সকাল")
            add("চাশত / দুহা", "Chasht / Duha", duha, dhu - 5 * min, "সকাল")
        }
        add("আওয়াবিন", "Awwabin", mag, isha, "সন্ধ্যা")
        if (sun > 0) add("সূর্যোদয়ের সময়", "At sunrise", sun, sun + 15 * min, "সকাল", true)
        if (dhu > 0) add("ঠিক দুপুর (যাওয়াল)", "Midday (zawal)", dhu - 5 * min, dhu, "দুপুর", true)
        if (mag > 0) add("সূর্যাস্তের সময়", "At sunset", mag - 15 * min, mag, "সন্ধ্যা", true)
        return out
    }

    private fun extraBox(c: Context, title: String, items: List<Extra>, color: Int, tz: TimeZone, now: Long) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 8))
        background = GradientDrawable().apply { cornerRadius = Ui.dp(c, 20).toFloat(); setStroke(Ui.dp(c, 2), color) }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 6); bottomMargin = Ui.dp(c, 6) }
        addView(TextView(c).apply { text = title; textSize = 18f; typeface = Ui.tf(c, true); setTextColor(color); gravity = Gravity.CENTER })
        fun hm(t: Long): String {
            val k = Calendar.getInstance(tz).apply { timeInMillis = t }
            return PrayerCalc.hm12(k[Calendar.HOUR_OF_DAY] + k[Calendar.MINUTE] / 60.0, isBn(c))
        }
        fun full(t: Long, pre: String): String {
            if (isBn(c)) return "$pre ${hm(t)}"
            val k = Calendar.getInstance(tz).apply { timeInMillis = t }
            return "${hm(t)} ${if (k[Calendar.HOUR_OF_DAY] < 12) "AM" else "PM"}"
        }
        for (x in items) {
            val active = now >= x.start && now < x.end
            val accent = if (x.forbidden) RED else Ui.NEON
            addView(LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(Ui.dp(c, 10), Ui.dp(c, 9), Ui.dp(c, 10), Ui.dp(c, 9))
                background = GradientDrawable().apply {
                    cornerRadius = Ui.dp(c, 14).toFloat()
                    setStroke(Ui.dp(c, if (active) 2 else 1), if (active) accent else Ui.withAlpha(accent, 110))
                    if (active) setColor(Ui.withAlpha(accent, 40))
                }
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 8) }
                addView(LinearLayout(c).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(c).apply { text = if (isBn(c)) x.bn else x.en; textSize = 15f; typeface = Ui.tf(c, true); setTextColor(if (active) accent else Ui.TXT) })
                    if (active) addView(TextView(c).apply {
                        text = if (x.forbidden) tr(c, "এখন নিষিদ্ধ সময়", "Forbidden now") else tr(c, "এখন চলছে", "Now")
                        textSize = 10.5f; typeface = Ui.tf(c, true); setTextColor(accent)
                    })
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = Ui.dp(c, 8) })
                addView(TextView(c).apply { text = full(x.start, x.preBn) + " – " + hm(x.end); textSize = 14f; typeface = Ui.tf(c, true); setTextColor(if (active) accent else Ui.TXT); gravity = Gravity.END })
            })
        }
    }

    // ---------- লাইভ কাউন্টডাউন ----------
    private val live = ArrayList<() -> Unit>()
    fun clearLive() { live.clear() }
    /** MoreActivity প্রতি সেকেন্ডে ডাকে */
    fun tick() { for (f in ArrayList(live)) try { f() } catch (e: Throwable) {} }

    private fun hms(c: Context, ms: Long): String {
        val t = (ms / 1000).coerceAtLeast(0)
        return dg(c, "%02d:%02d:%02d".format(t / 3600, t % 3600 / 60, t % 60))
    }

    private fun miniTile(c: Context, title: String, time: String, cd: TextView, color: Int) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
        setPadding(Ui.dp(c, 8), Ui.dp(c, 10), Ui.dp(c, 8), Ui.dp(c, 10))
        background = GradientDrawable().apply { cornerRadius = Ui.dp(c, 16).toFloat(); setColor(Ui.withAlpha(color, 24)); setStroke(Ui.dp(c, 1), Ui.withAlpha(color, 90)) }
        addView(TextView(c).apply { text = title; textSize = 12.5f; typeface = Ui.tf(c, true); setTextColor(color); gravity = Gravity.CENTER })
        addView(TextView(c).apply { text = time; textSize = 16f; typeface = Ui.tf(c, true); setTextColor(Ui.TXT); gravity = Gravity.CENTER; setPadding(0, Ui.dp(c, 2), 0, Ui.dp(c, 2)) })
        addView(cd)
    }

    private fun untilText(c: Context, ms: Long): String {
        val min = (ms / 60000).coerceAtLeast(0)
        val h = min / 60; val m = min % 60
        return if (isBn(c)) {
            dg(c, if (h > 0) "$h ঘণ্টা $m মিনিট পরে" else "$m মিনিট পরে")
        } else if (h > 0) "in ${h}h ${m}m" else "in ${m}m"
    }

    /** epoch -> "ভোর ৫:১১" / "5:11 AM"; kind: ০–৪ নামাজ (ফজর…ইশা), ৬ = সূর্যোদয় */
    private fun fmtTime(c: Context, t: Long, tz: TimeZone, kind: Int): String {
        if (t < 0) return "--:--"
        val k = Calendar.getInstance(tz).apply { timeInMillis = t }
        val h = k[Calendar.HOUR_OF_DAY] + k[Calendar.MINUTE] / 60.0
        val hm = PrayerCalc.hm12(h, isBn(c))
        if (!isBn(c)) return "$hm ${PrayerCalc.ampm(h)}"
        val prefix = when (kind) { 0 -> "ভোর"; 6 -> "সকাল"; 1 -> "দুপুর"; 2 -> "বিকাল"; 3 -> "সন্ধ্যা"; else -> "রাত" }
        return "$prefix $hm"
    }

    // times[] এর ক্রমে: ফজর, সূর্যোদয়, যোহর, আসর, মাগরিব, ইশা
    private val WAKT_ICONS = intArrayOf(R.drawable.ic_w_fajr, R.drawable.ic_w_sunrise, R.drawable.ic_w_dhuhr,
        R.drawable.ic_w_asr, R.drawable.ic_w_maghrib, R.drawable.ic_w_isha)
    private val GOLD = Color.parseColor("#E9C46A")

    private fun timeRow(c: Context, icon: Int, name: String, time: String, highlight: Boolean, badge: String?, sw: Boolean?, isPrayer: Boolean, onToggle: () -> Unit) =
        LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(Ui.dp(c, 10), Ui.dp(c, 9), Ui.dp(c, 8), Ui.dp(c, 9))
            // প্রতিটি ওয়াক্তে সবুজ বর্ডার; চলমান ওয়াক্তে মোটা বর্ডার ও সবুজ আভা। সূর্যোদয় ওয়াক্ত নয়, তাই বর্ডার নেই
            if (isPrayer) background = GradientDrawable().apply {
                cornerRadius = Ui.dp(c, 14).toFloat()
                setStroke(Ui.dp(c, if (highlight) 2 else 1), if (highlight) Ui.NEON else Ui.withAlpha(Ui.NEON, 120))
                if (highlight) setColor(Ui.withAlpha(Ui.NEON, 40))
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 8) }
            val main = if (highlight) Ui.NEON else if (isPrayer) Ui.TXT else Ui.TXT2
            addView(ImageView(c).apply {
                setImageResource(icon); setColorFilter(Ui.NEON)
                setPadding(Ui.dp(c, 6), Ui.dp(c, 6), Ui.dp(c, 6), Ui.dp(c, 6))
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Ui.withAlpha(Ui.NEON, 28)) }
            }, LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)).apply { marginEnd = Ui.dp(c, 10) })
            addView(LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(c).apply { text = name; textSize = 16f; typeface = Ui.tf(c, isPrayer); setTextColor(main) })
                if (badge != null) addView(TextView(c).apply { text = badge; textSize = 10.5f; typeface = Ui.tf(c, true); setTextColor(Ui.NEON) })
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(c).apply { text = time; textSize = 16f; typeface = Ui.tf(c, true); setTextColor(main) })
            if (sw != null) {
                addView(miniSwitch(c, sw), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = Ui.dp(c, 10) })
                setOnClickListener { onToggle() }
            } else if (isPrayer) {
                // সুইচ নেই (নোটিফিকেশন বন্ধ) — জায়গা ঠিক রাখতে ফাঁকা
                addView(View(c), LinearLayout.LayoutParams(Ui.dp(c, 4), Ui.dp(c, 4)))
            }
        }

    private fun miniSwitch(c: Context, on: Boolean) = Switch(c).apply {
        isChecked = on; isClickable = false; isFocusable = false
        val st = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(st, intArrayOf(Color.WHITE, Color.parseColor("#9DB3A8")))
        trackTintList = ColorStateList(st, intArrayOf(Ui.NEON, Color.parseColor("#2B4A3D")))
    }

    // --- পিকার (দেশ / এলাকা / পদ্ধতি / আসর) ---
    private fun pickCountry(a: Activity, rebuild: () -> Unit) {
        val c: Context = a
        val bn = isBn(c)
        val list = Places.countries(c).sortedWith(compareBy({ it.code != "BD" }, { it.en }))
        pick(a, tr(c, "দেশ বাছুন", "Choose country"), list.map { if (bn) "${it.bn}  (${it.en})" else it.en }, list.map { "${it.bn} ${it.en}" }) { i ->
            val cc = list[i].code
            val area = Places.defaultArea(c, cc)
            if (area == null) { android.widget.Toast.makeText(c, tr(c, "এই দেশের এলাকার তালিকা পাওয়া যায়নি", "No areas found for this country"), android.widget.Toast.LENGTH_SHORT).show(); return@pick }
            JPrefs.setPlace(c, cc, area); JPrefs.resetMethodForCountry(c)
            Reminders.scheduleAll(c); rebuild()
            pickArea(a, rebuild)   // দেশ বাছার পর সরাসরি এলাকা বাছাই
        }
    }

    private fun pickArea(a: Activity, rebuild: () -> Unit) {
        val c: Context = a
        val bn = isBn(c)
        val cc = JPrefs.place(c).country
        val list = Places.areas(c, cc)
        if (list.isEmpty()) return
        pick(a, tr(c, "এলাকা বাছুন", "Choose area"), list.map { if (bn && it.bn != null) "${it.bn}  (${it.en})" else it.en }, list.map { "${it.bn ?: ""} ${it.en}" }) { i ->
            JPrefs.setPlace(c, cc, list[i]); Reminders.scheduleAll(c); rebuild()
        }
    }

    private fun pickMethod(a: Activity, rebuild: () -> Unit) {
        val c: Context = a
        val bn = isBn(c)
        val list = PrayerCalc.METHODS
        pick(a, tr(c, "হিসাব পদ্ধতি", "Calculation method"), list.map { if (bn) it.bn else it.en }, null) { i ->
            JPrefs.setMethod(c, list[i].id); Reminders.scheduleAll(c); rebuild()
        }
    }

    private fun pickAsr(a: Activity, rebuild: () -> Unit) {
        val c: Context = a
        pick(a, tr(c, "আসরের হিসাব", "Asr calculation"),
            listOf(tr(c, "হানাফি (ছায়া ২ গুণ)", "Hanafi (shadow ×2)"), tr(c, "শাফেয়ি / মালেকি / হাম্বলি (ছায়া ১ গুণ)", "Shafi'i / Maliki / Hanbali (shadow ×1)")), null) { i ->
            JPrefs.setAsr(c, if (i == 0) 2 else 1); Reminders.scheduleAll(c); rebuild()
        }
    }

    private fun needsNotifPerm(a: Activity) =
        Build.VERSION.SDK_INT >= 33 && a.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    private fun askNotif(a: Activity) {
        if (needsNotifPerm(a)) {
            Session.keep = true
            a.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 91)
        }
    }

    // --- মাসিক সূচি ডায়ালগ ---
    private fun showMonth(a: Activity, y0: Int, m0: Int) {
        val c: Context = a
        val bn = isBn(c)
        val p = JPrefs.place(c)
        val tz = Reminders.tzOf(p.tz)
        val meth = PrayerCalc.method(JPrefs.method(c))
        val asr = JPrefs.asr(c)
        var y = y0; var m = m0

        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val pd = Ui.dp(c, 14); setPadding(pd, pd, pd, pd)
            background = GradientDrawable().apply { setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE); cornerRadius = Ui.dp(c, 20).toFloat() }
        }
        val title = TextView(c).apply { textSize = 17f; setTextColor(Ui.NEON); typeface = Ui.tf(c, true); gravity = Gravity.CENTER }
        fun arrow(label: String, delta: Int) = TextView(c).apply {
            text = label; textSize = 26f; setTextColor(Ui.NEON); gravity = Gravity.CENTER; typeface = Ui.tf(c, true)
            setPadding(Ui.dp(c, 14), 0, Ui.dp(c, 14), 0)
            setOnClickListener { m += delta; if (m < 1) { m = 12; y -= 1 } else if (m > 12) { m = 1; y += 1 }; render(c, title, box, y, m, p, tz, meth, asr) }
        }
        box.addView(LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(arrow("‹", -1)); addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)); addView(arrow("›", 1))
        })
        box.addView(Ui.dtext(c, "${if (bn && p.bn != null) p.bn else p.en} • ${tr(c, "স্থানীয় সময়", "local time")}", 12f, false, Ui.TXT2).apply { gravity = Gravity.CENTER })

        val heads = if (bn) listOf("তারিখ", "ফজর", "উদয়", "যোহর", "আসর", "মাগরিব", "ইশা") else listOf("Day", "Fajr", "Rise", "Dhuhr", "Asr", "Magh.", "Isha")
        box.addView(tableRow(c, heads, true, false))
        val list = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; tag = "monthRows" }
        val maxH = (c.resources.displayMetrics.heightPixels * 0.6).toInt()
        val sv = object : ScrollView(c) {
            override fun onMeasure(w: Int, h: Int) = super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(maxH, View.MeasureSpec.AT_MOST))
        }
        sv.addView(list)
        box.addView(sv)

        val dlg = Dialog(c)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.setContentView(box)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dlg.window?.setLayout((c.resources.displayMetrics.widthPixels * 0.96).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        box.addView(Ui.dbutton(c, tr(c, "বন্ধ করুন", "Close"), true) { dlg.dismiss() })
        render(c, title, box, y, m, p, tz, meth, asr)
        dlg.show()
    }

    private fun render(c: Context, title: TextView, box: LinearLayout, y: Int, m: Int, p: JPrefs.Place, tz: TimeZone, meth: PrayerCalc.Method, asr: Int) {
        val bn = isBn(c)
        title.text = (if (bn) MONTHS_BN else MONTHS_EN)[m - 1] + " " + dg(c, "$y")
        val list = box.findViewWithTag<LinearLayout>("monthRows") ?: return
        list.removeAllViews()
        val days = Calendar.getInstance().apply { clear(); set(y, m - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
        val now = Calendar.getInstance(tz)
        for (d in 1..days) {
            val e = PrayerCalc.computeEpoch(y, m, d, p.lat, p.lng, tz, meth, asr)
            val cells = ArrayList<String>()
            cells.add(dg(c, "$d"))
            for (i in 0..5) cells.add(if (e[i] < 0) "--:--" else {
                val k = Calendar.getInstance(tz).apply { timeInMillis = e[i] }
                PrayerCalc.hm12(k[Calendar.HOUR_OF_DAY] + k[Calendar.MINUTE] / 60.0, bn)
            })
            val isToday = now[Calendar.YEAR] == y && now[Calendar.MONTH] + 1 == m && now[Calendar.DAY_OF_MONTH] == d
            list.addView(tableRow(c, cells, false, isToday))
        }
    }

    private fun tableRow(c: Context, cells: List<String>, header: Boolean, highlight: Boolean) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, Ui.dp(c, if (header) 8 else 6), 0, Ui.dp(c, if (header) 8 else 6))
        if (highlight) background = GradientDrawable().apply { cornerRadius = Ui.dp(c, 8).toFloat(); setColor(Ui.withAlpha(Ui.NEON, 38)) }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        cells.forEachIndexed { i, s ->
            addView(TextView(c).apply {
                text = s; textSize = if (header) 11.5f else 11.5f; gravity = Gravity.CENTER; maxLines = 1
                typeface = Ui.tf(c, header || highlight)
                setTextColor(if (header) Ui.NEON else if (highlight) Ui.NEON else if (i == 0) Ui.TXT2 else Ui.TXT)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, if (i == 0) 0.8f else 1.1f))
        }
    }

    // =====================================================================
    // ২. কুরআন
    // =====================================================================
    private fun quranCard(a: Activity): LinearLayout {
        val c: Context = a
        val card = Ui.dcard(c)
        card.addView(Ui.sectionHeader(c, "book", tr(c, "কুরআন ও হাদিস পাঠ", "Quran & Hadith")))
        card.addView(Ui.dtext(c, tr(c, "শব্দে শব্দে কুরআন পড়ুন ও শুনুন — অ্যাপ থেকে বের না হয়েই।", "Read and listen to the Quran word by word — without leaving the app."), 13.5f, false, Ui.TXT2))
        card.addView(Ui.iconButton(c, "book", tr(c, "কুরআন পড়ুন", "Read Quran")) {
            Session.keep = true
            try { a.startActivity(Intent(a, QuranActivity::class.java)) } catch (e: Exception) { Session.keep = false }
        })
        card.addView(Ui.note(c, tr(c, "ইন্টারনেট লাগবে। নিরাপত্তার জন্য এখানে শুধু quranwbw.com খোলে, অন্য সাইটে যাওয়া যায় না।",
            "Internet required. For safety only quranwbw.com opens here; other sites are blocked.")))
        return card
    }

    // =====================================================================
    // ৩. পানি খাওয়া রিমাইন্ডার
    // =====================================================================
    private fun waterCard(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val bn = isBn(c)
        val on = JPrefs.waterOn(c)
        val done = JPrefs.waterDone(c)
        val doneMl = done.filter { it in Reminders.WATER.indices }.sumOf { Reminders.WATER[it].ml }
        val card = Ui.dcard(c)
        card.addView(Ui.sectionHeader(c, "drop", tr(c, "পানি খাওয়ার রিমাইন্ডার", "Water Reminder"), dg(c, "${done.size} / ${Reminders.WATER.size}")))
        card.addView(Ui.toggleRow(c, "drop", tr(c, "রিমাইন্ডার চালু", "Reminders on"),
            tr(c, "নিচের আদর্শ চার্ট অনুযায়ী অফলাইনে মনে করিয়ে দেবে", "Reminds you offline, following the ideal chart below"), on) {
            JPrefs.setWaterOn(c, !on)
            if (!on) askNotif(a)
            Reminders.scheduleAll(c); rebuild()
        })
        if (on && needsNotifPerm(a)) {
            card.addView(Ui.note(c, tr(c, "নোটিফিকেশন বন্ধ আছে। অনুমতি না দিলে রিমাইন্ডার আসবে না।", "Notifications are blocked. Reminders won't appear without permission."), true))
            card.addView(Ui.dbutton(c, tr(c, "নোটিফিকেশনের অনুমতি দিন", "Allow notifications"), true) { askNotif(a) })
        }

        // আজকের অগ্রগতি
        card.addView(Ui.dtext(c, tr(c, "আজ ${dg(c, "$doneMl")} / ${dg(c, "${Reminders.WATER_TOTAL_ML}")} মি.লি.", "Today ${doneMl} / ${Reminders.WATER_TOTAL_ML} ml"), 13.5f, true, Ui.TXT).apply { gravity = Gravity.CENTER })
        card.addView(LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply { cornerRadius = Ui.dp(c, 6).toFloat(); setColor(Color.parseColor("#1A4435")) }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 8)).apply { topMargin = Ui.dp(c, 6); bottomMargin = Ui.dp(c, 6) }
            val frac = (doneMl.toFloat() / Reminders.WATER_TOTAL_ML).coerceIn(0f, 1f)
            addView(View(c).apply { background = GradientDrawable().apply { cornerRadius = Ui.dp(c, 6).toFloat(); setColor(Ui.CYAN) } }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, frac.coerceAtLeast(0.0001f)))
            addView(View(c), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, (1f - frac).coerceAtLeast(0.0001f)))
        })

        // চার্ট
        Reminders.WATER.forEachIndexed { i, s ->
            val isDone = i in done
            card.addView(LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(0, Ui.dp(c, 9), 0, Ui.dp(c, 9))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                addView(TextView(c).apply {
                    text = clock(c, s.h, s.m); textSize = 13.5f; typeface = Ui.tf(c, true); setTextColor(if (isDone) Ui.TXT3 else Ui.CYAN)
                }, LinearLayout.LayoutParams(Ui.dp(c, 84), ViewGroup.LayoutParams.WRAP_CONTENT))
                val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
                mid.addView(TextView(c).apply {
                    text = tr(c, "১ গ্লাস • ${dg(c, "${s.ml}")} মি.লি.", "1 glass • ${s.ml} ml"); textSize = 15f; typeface = Ui.tf(c, true)
                    setTextColor(if (isDone) Ui.TXT3 else Ui.TXT)
                    if (isDone) paintFlags = paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                })
                mid.addView(TextView(c).apply { text = if (bn) s.bn else s.en; textSize = 12f; typeface = Ui.tf(c, false); setTextColor(Ui.TXT2) })
                addView(mid, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = Ui.dp(c, 8) })
                addView(android.widget.FrameLayout(c).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        if (isDone) setColor(Ui.NEON) else { setColor(Color.TRANSPARENT); setStroke(Ui.dp(c, 2), Ui.TXT3) }
                    }
                    if (isDone) addView(Ui.iconView(c, "check", 18, Color.parseColor("#03231A")), android.widget.FrameLayout.LayoutParams(Ui.dp(c, 18), Ui.dp(c, 18), Gravity.CENTER))
                }, LinearLayout.LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30)))
                setOnClickListener { JPrefs.setWaterDone(c, i, !isDone); rebuild() }
            })
            if (i < Reminders.WATER.size - 1) card.addView(Ui.divider(c))
        }
        card.addView(Ui.note(c, tr(c, "পান করার পর গোল বাটনে চাপ দিয়ে টিক দিন (নোটিফিকেশনের \"খেয়েছি\" বাটনেও হয়)। ২২৫০ মি.লি. সাধারণ সুস্থ প্রাপ্তবয়স্কের জন্য একটি আদর্শ নমুনা; কিডনি, হৃদরোগ বা চিকিৎসকের আলাদা নির্দেশ থাকলে সেটাই মানুন।",
            "Tap the circle after drinking to tick it (or use \"Done\" on the notification). 2250 ml is a typical guide for healthy adults; if you have kidney or heart conditions or a doctor's advice, follow that instead.")))
        return card
    }

    private fun clock(c: Context, h: Int, m: Int): String {
        val hh = if (h % 12 == 0) 12 else h % 12
        val t = dg(c, "$hh:${m.toString().padStart(2, '0')}")
        if (!isBn(c)) return "$t ${if (h < 12) "AM" else "PM"}"
        val per = when (h) { in 4..5 -> "ভোর"; in 6..11 -> "সকাল"; in 12..14 -> "দুপুর"; in 15..17 -> "বিকাল"; in 18..19 -> "সন্ধ্যা"; else -> "রাত" }
        return "$per $t"
    }

    // =====================================================================
    // সাধারণ UI সহায়ক
    // =====================================================================
    private fun selectRow(c: Context, label: String, value: String, onClick: () -> Unit) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 8), Ui.dp(c, 10))
        background = GradientDrawable().apply { setColor(Ui.INSET); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE); cornerRadius = Ui.dp(c, 14).toFloat() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 8) }
        val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        mid.addView(TextView(c).apply { text = label; textSize = 11.5f; typeface = Ui.tf(c, false); setTextColor(Ui.TXT2) })
        mid.addView(TextView(c).apply { text = value; textSize = 15f; typeface = Ui.tf(c, true); setTextColor(Ui.TXT) })
        addView(mid, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(Ui.iconView(c, "chevron", 22, Ui.TXT2))
        setOnClickListener { onClick() }
    }

    /** সার্চসহ তালিকা-বাছাই ডায়ালগ. keys = সার্চের জন্য অতিরিক্ত লেখা (null হলে সার্চ বক্স থাকে না) */
    private fun pick(a: Activity, title: String, labels: List<String>, keys: List<String>?, onPick: (Int) -> Unit) {
        val c: Context = a
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val pd = Ui.dp(c, 16); setPadding(pd, pd, pd, pd)
            background = GradientDrawable().apply { setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE); cornerRadius = Ui.dp(c, 20).toFloat() }
        }
        box.addView(Ui.dtext(c, title, 18f, true, Ui.NEON))
        val shown = ArrayList<Int>()
        val adapter = object : BaseAdapter() {
            override fun getCount() = shown.size
            override fun getItem(position: Int) = labels[shown[position]]
            override fun getItemId(position: Int) = shown[position].toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                (convertView as? TextView ?: TextView(c)).apply {
                    text = labels[shown[position]]; textSize = 15f; typeface = Ui.tf(c, false); setTextColor(Ui.TXT)
                    setPadding(Ui.dp(c, 6), Ui.dp(c, 13), Ui.dp(c, 6), Ui.dp(c, 13))
                }
        }
        fun refilter(q: String) {
            shown.clear()
            val s = q.trim()
            for (i in labels.indices) if (s.isEmpty() || labels[i].contains(s, true) || (keys != null && keys[i].contains(s, true))) shown.add(i)
            adapter.notifyDataSetChanged()
        }
        refilter("")
        if (keys != null) {
            box.addView(Ui.dedit(c, tr(c, "খুঁজুন...", "Search...")).apply {
                addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(s: Editable?) { refilter(s?.toString() ?: "") }
                    override fun beforeTextChanged(s: CharSequence?, st: Int, cnt: Int, af: Int) {}
                    override fun onTextChanged(s: CharSequence?, st: Int, b: Int, cnt: Int) {}
                })
            })
        }
        val dlg = Dialog(c)
        val lv = ListView(c).apply {
            this.adapter = adapter
            divider = ColorDrawable(Ui.CARD_STROKE); dividerHeight = Ui.dp(c, 1)
            setOnItemClickListener { _, _, pos, _ -> val idx = shown[pos]; dlg.dismiss(); onPick(idx) }
        }
        box.addView(lv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (c.resources.displayMetrics.heightPixels * 0.45).toInt()).apply { topMargin = Ui.dp(c, 8) })
        box.addView(Ui.dbutton(c, tr(c, "বাতিল", "Cancel"), true) { dlg.dismiss() })
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.setContentView(box)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dlg.window?.setLayout((c.resources.displayMetrics.widthPixels * 0.92).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dlg.show()
    }
}
