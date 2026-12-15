package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import java.util.Calendar

/** "Practicing Muslim" ট্যাব: ড্যাশবোর্ড + আলাদা পেজগুলোর কনটেন্ট (PmActivity থেকে ডাকা হয়) */
object PracticingMuslim {
    const val TASKS = "tasks"
    const val WAKE = "wake"
    const val FAJR = "fajr"
    const val MORNING = "morning_amal"
    const val DAYSTART = "day_start"
    const val DHUHR = "dhuhr_amal"
    const val JUMUAH = "jumuah_amal"
    const val ASR = "asr_amal"
    const val MAGHRIB = "maghrib_amal"
    const val ISHA = "isha_amal"
    const val SLEEP = "sleep_amal"
    const val FARZ = "farz_wajib"
    const val DAILY_CHALLENGE = "daily_challenge"
    const val SALAH = "salah"
    const val SUNNAH = "sunnah"
    const val TAZKIYAH = "tazkiyah"
    const val TAWBAH = "tawbah"
    const val DHIKR = "dhikr"
    const val AZKAR_M = "azkar_m"
    const val AZKAR_E = "azkar_e"
    const val DUA = "dua"
    const val GHUSL = "ghusl_guide"
    const val QURAN = "quran"
    const val KNOW = "know"
    const val CHALLENGE = "challenge"
    const val REPORT = "report"
    const val REMIND = "remind"
    const val AMALNAMA = "amalnama"

    private val DAYS_BN = arrayOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
    private val DAYS_EN = arrayOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    private val DAYS_SHORT_BN = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
    private val DAYS_SHORT_EN = arrayOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
    private val MONTHS_BN = arrayOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    private val MONTHS_EN = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

    const val DISCLAIMER_BN = "এই শতকরা হার আপনার দৈনন্দিন ইসলামী আমল ও ধারাবাহিকতার প্রতিফলন মাত্র, আপনার ঈমানের স্তর বা ইবাদত কবুল হওয়ার মাপকাঠি নয়। অন্তরের খবর কেবল আল্লাহই জানেন।"
    const val DISCLAIMER_EN = "This percentage reflects your daily Islamic practices and consistency, not your level of Iman or acceptance of worship. Only Allah knows what is in the hearts."

    fun open(a: Activity, which: String) {
        Session.keep = true
        try { a.startActivity(Intent(a, PmActivity::class.java).putExtra(PmActivity.EXTRA, which)) }
        catch (e: Exception) { Session.keep = false }
    }

    fun title(c: Context, which: String): String = when (which) {
        TASKS -> PmUi.tr(c, "দৈনিক ইসলামী কাজ", "Daily Islamic Tasks")
        WAKE -> PmUi.tr(c, "ঘুম থেকে জাগ্রত হওয়া", "Waking Up")
        FAJR -> PmUi.tr(c, "ফজর", "Fajr")
        MORNING -> PmUi.tr(c, "সকালের আমল", "Morning Practices")
        DAYSTART -> PmUi.tr(c, "দিনের শুরু", "Start of the Day")
        DHUHR -> PmUi.tr(c, "যোহর", "Dhuhr")
        JUMUAH -> PmUi.tr(c, "জুমার দিনের আমল", "Jumu'ah Day Practices")
        ASR -> PmUi.tr(c, "আসর", "Asr")
        MAGHRIB -> PmUi.tr(c, "মাগরিব", "Maghrib")
        ISHA -> PmUi.tr(c, "ইশা", "Isha")
        SLEEP -> PmUi.tr(c, "ঘুমাতে যাওয়া", "Going to Sleep")
        FARZ -> PmUi.tr(c, "ফরজ ও ওয়াজিব", "Fard & Wajib")
        DAILY_CHALLENGE -> PmUi.tr(c, "দৈনিক চ্যালেঞ্জ", "Daily Challenge")
        SALAH -> PmUi.tr(c, "সালাত ট্র্যাকার", "Salah Tracker")
        SUNNAH -> PmUi.tr(c, "দৈনিক সুন্নাহ জীবনযাপন", "Daily Sunnah Lifestyle")
        TAZKIYAH -> PmUi.tr(c, "আত্মশুদ্ধি (তাযকিয়াহ)", "Self-Purification (Tazkiyah)")
        TAWBAH -> PmUi.tr(c, "নৈশ তাওবাহ", "Nightly Tawbah")
        DHIKR -> PmUi.tr(c, "দৈনিক যিকির ও তাসবিহ", "Dhikr & Tasbih")
        AZKAR_M -> PmUi.tr(c, "সকালের আযকার", "Morning Azkar")
        AZKAR_E -> PmUi.tr(c, "সন্ধ্যার আযকার", "Evening Azkar")
        DUA -> PmUi.tr(c, "দৈনিক দুআ সংগ্রহ", "Daily Dua Collection")
        GHUSL -> "ফরজ গোসলের নিয়ম"
        QURAN -> PmUi.tr(c, "কুরআন ট্র্যাকার", "Quran Tracker")
        KNOW -> PmUi.tr(c, "ইসলামী জ্ঞান", "Islamic Knowledge")
        CHALLENGE -> PmUi.tr(c, "দৈনিক চ্যালেঞ্জ", "Daily Challenge")
        REPORT -> PmUi.tr(c, "দৈনিক, সাপ্তাহিক ও মাসিক রিপোর্ট", "Daily, Weekly & Monthly Report")
        AMALNAMA -> PmUi.tr(c, "আমলনামা", "Deed Record")
        REMIND -> PmUi.tr(c, "রিমাইন্ডার ও নোটিফিকেশন", "Reminders & Notifications")
        else -> "Practicing Muslim"
    }

    /** আজ শুক্রবার কি না */
    fun isFriday(): Boolean = Calendar.getInstance()[Calendar.DAY_OF_WEEK] == Calendar.FRIDAY

    /** "yyyy-MM-dd" কীর তারিখটি শুক্রবার কি না */
    fun isFridayKey(key: String): Boolean = try {
        val p = key.split("-")
        Calendar.getInstance().apply { set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt()) }[Calendar.DAY_OF_WEEK] == Calendar.FRIDAY
    } catch (e: Exception) { false }

    fun dayShort(c: Context, dow0: Int): String = (if (PmUi.bn(c)) DAYS_SHORT_BN else DAYS_SHORT_EN)[dow0]

    /** "yyyy-MM-dd" কীকে পাঠযোগ্য তারিখে (যেমন: শনিবার, ১২ ডিসেম্বর) রূপ দেয় */
    fun niceDate(c: Context, key: String): String = try {
        val p = key.split("-")
        val cal = Calendar.getInstance().apply { set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt()) }
        val bn = PmUi.bn(c)
        val wd = (if (bn) DAYS_BN else DAYS_EN)[cal[Calendar.DAY_OF_WEEK] - 1]
        val mo = (if (bn) MONTHS_BN else MONTHS_EN)[cal[Calendar.MONTH]]
        PmUi.dg(c, "$wd, ${cal[Calendar.DAY_OF_MONTH]} $mo")
    } catch (e: Exception) { key }

    fun summaryCardPublic(c: Context, text: String, done: Int, total: Int) = summaryCard(c, text, done, total)

    fun dateLine(c: Context): String {
        val cal = Calendar.getInstance()
        val bn = PmUi.bn(c)
        val wd = (if (bn) DAYS_BN else DAYS_EN)[cal[Calendar.DAY_OF_WEEK] - 1]
        val mo = (if (bn) MONTHS_BN else MONTHS_EN)[cal[Calendar.MONTH]]
        return PmUi.dg(c, "$wd, ${cal[Calendar.DAY_OF_MONTH]} $mo ${cal[Calendar.YEAR]}")
    }

    // ===================== দৈনিক অগ্রগতির ড্যাশবোর্ড (শুধু রিপোর্ট পেইজ) =====================
    fun dailyDashboard(c: Context): LinearLayout {
        class Part(val icon: String, val name: String, val ids: List<String>)
        fun part(icon: String, page: String, tasks: List<Triple<String, String, String>>) = Part(icon, title(c, page), tasks.map { it.first })
        // শুক্রবারে যোহরের জায়গায় জুমার আমল গোনা হয়
        fun routinesFor(fri: Boolean) = listOf(
            part("w_wake", WAKE, WAKE_TASKS), part("w_fajr", FAJR, FAJR_SALAH + FAJR_AFTER),
            part("w_sunrise", MORNING, MORNING_TASKS), part("clock", DAYSTART, DAYSTART_TASKS),
            if (fri) part("w_dhuhr", JUMUAH, JUMUAH_TASKS) else part("w_dhuhr", DHUHR, DHUHR_TASKS),
            part("w_asr", ASR, ASR_TASKS),
            part("w_maghrib", MAGHRIB, MAGHRIB_TASKS), part("w_isha", ISHA, ISHA_TASKS),
            part("w_sleep", SLEEP, SLEEP_TASKS))
        val routines = routinesFor(isFriday())
        DailyChallengeData.today(c) // আজকের চ্যালেঞ্জ বাছাই নিশ্চিত করা

        fun challenge(day: String): Pair<Int, Int> {
            val ids = PmStore.challengeIds(c, day).filter { DailyChallengeData.byId(it) != null }
            val done = PmStore.doneSet(c, day)
            return ids.count { it in done } to (if (ids.isEmpty()) DailyChallengeData.CATEGORIES.size else ids.size)
        }
        val idsNormal = routinesFor(false).flatMap { it.ids }.distinct()
        val idsFriday = routinesFor(true).flatMap { it.ids }.distinct()
        fun routineIds(day: String) = if (isFridayKey(day)) idsFriday else idsNormal
        fun total(day: String): Pair<Int, Int> {
            val done = PmStore.doneSet(c, day)
            val ch = challenge(day)
            val rid = routineIds(day)
            return (rid.count { it in done } + ch.first) to (rid.size + ch.second)
        }
        fun pct(day: String) = total(day).let { it.first * 100 / it.second }
        val week = PmStore.span(c, 7)
        val month = PmStore.span(c, 30)
        val today = PmStore.today()
        val sp = c.getSharedPreferences("amalnama", Context.MODE_PRIVATE)
        fun deeds(kind: String, days: List<String>) = days.sumOf { sp.getInt("${kind}_$it", 0) }

        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        fun wide() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        fun cell() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        fun card(heading: String) = PmUi.card(c, 12).also {
            it.addView(PmUi.tv(c, heading, 15.5f, PmUi.GREEN, true))
            root.addView(it)
        }
        fun row(vararg cells: Pair<String, Float>, color: Int = PmUi.TXT) = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 10), 0, 0)
            cells.forEachIndexed { i, p ->
                addView(PmUi.tv(c, PmUi.dg(c, p.first), 13.5f, color, i > 0).apply { if (i > 0) gravity = Gravity.END },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, p.second))
            }
        }

        // আজকের সামগ্রিক অগ্রগতি
        val now = total(today)
        val big = PmUi.card(c, 12)
        val ring = PmRing(c).apply { main = PmUi.dg(c, "${pct(today)}%"); sub = PmUi.tr(c, "আজকের অগ্রগতি", "Today"); strokeDp = 12f }
        big.addView(ring, LinearLayout.LayoutParams(PmUi.dp(c, 170), PmUi.dp(c, 170)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        ring.post { ring.animateTo(pct(today) / 100f) }
        val stats = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            "${now.first}/${now.second}" to PmUi.tr(c, "সম্পন্ন", "Completed"),
            "${week.sumOf { pct(it) } / week.size}%" to PmUi.tr(c, "সাপ্তাহিক গড়", "Weekly avg"),
            "${month.sumOf { pct(it) } / month.size}%" to PmUi.tr(c, "মাসিক গড়", "Monthly avg")
        ).forEach { s ->
            stats.addView(LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                addView(PmUi.tv(c, PmUi.dg(c, s.first), 17f, PmUi.GOLD, true).apply { gravity = Gravity.CENTER })
                addView(PmUi.tv(c, s.second, 11.5f, PmUi.TXT2).apply { gravity = Gravity.CENTER })
            }, cell())
        }
        big.addView(stats, wide().apply { topMargin = PmUi.dp(c, 12) })
        root.addView(big)

        // প্রতিটি ফিচারের আজকের হিসাব
        val list = card(PmUi.tr(c, "আজকের ইবাদত", "Today's worship"))
        fun progress(icon: String, name: String, done: Int, all: Int) {
            val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            line.addView(Ui.tile(c, icon, 36, PmUi.GREEN), LinearLayout.LayoutParams(PmUi.dp(c, 36), PmUi.dp(c, 36)))
            val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            mid.addView(row(name to 2f, "$done/$all" to 1f).apply { setPadding(0, 0, 0, 0) })
            mid.addView(PmUi.bar(c, if (all == 0) 0f else done.toFloat() / all, PmUi.GREEN, 6))
            line.addView(mid, cell().apply { marginStart = PmUi.dp(c, 12) })
            list.addView(line, wide().apply { topMargin = PmUi.dp(c, 14) })
        }
        val doneToday = PmStore.doneSet(c, today)
        routines.forEach { p -> progress(p.icon, p.name, p.ids.count { it in doneToday }, p.ids.size) }
        progress("drop", title(c, TAWBAH), if ("tawbah.done" in doneToday) 1 else 0, 1)
        val dhikr = PmStore.dhikrTotal(c, today)
        progress("sparkle", title(c, DHIKR), dhikr, PmStore.dhikrTarget(c))
        challenge(today).let { progress("check", title(c, DAILY_CHALLENGE), it.first, it.second) }

        // চার্ট
        fun chart(heading: String, days: Int, barW: Int) {
            val labels = ArrayList<String>(); val values = ArrayList<Float>()
            for (off in days - 1 downTo 0) {
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -off) }
                labels.add(if (days == 7) dayShort(c, cal[Calendar.DAY_OF_WEEK] - 1) else if (off % 5 == 0) PmUi.dg(c, "${cal[Calendar.DAY_OF_MONTH]}") else "")
                values.add(pct(PmStore.key(-off)) / 100f)
            }
            card(heading).addView(PmUi.barChart(c, labels, values, 80, barW))
        }
        chart(PmUi.tr(c, "সাপ্তাহিক অগ্রগতি", "Weekly progress"), 7, 18)
        chart(PmUi.tr(c, "মাসিক অগ্রগতি (৩০ দিন)", "Monthly progress (30 days)"), 30, 6)

        // ৭ ও ৩০ দিনের মোট
        val sum = card(PmUi.tr(c, "মোট হিসাব", "Totals"))
        sum.addView(row("" to 2f, PmUi.tr(c, "৭ দিন", "7 days") to 1f, PmUi.tr(c, "৩০ দিন", "30 days") to 1f, color = PmUi.TXT2))
        fun line(label: String, f: (List<String>) -> Int) = sum.addView(row(label to 2f, "${f(week)}" to 1f, "${f(month)}" to 1f))
        line(PmUi.tr(c, "সম্পন্ন আমল", "Tasks completed")) { d -> d.sumOf { total(it).first } }
        line(PmUi.tr(c, "দৈনিক চ্যালেঞ্জ", "Challenges")) { d -> d.sumOf { challenge(it).first } }
        line(PmUi.tr(c, "যিকির", "Dhikr")) { d -> d.sumOf { PmStore.dhikrTotal(c, it) } }
        line(PmUi.tr(c, "নৈশ তাওবাহ (রাত)", "Tawbah nights")) { d -> d.count { PmStore.isDone(c, "tawbah.done", it) } }
        line(PmUi.tr(c, "আমলনামা: ভালো কাজ", "Good deeds")) { d -> deeds("good", d) }
        line(PmUi.tr(c, "আমলনামা: খারাপ কাজ", "Bad deeds")) { d -> deeds("bad", d) }

        // আগের দিনগুলো
        val past = card(PmUi.tr(c, "আগের দিনের কার্যক্রম", "Previous days"))
        PmStore.span(c, 14).forEach { k ->
            past.addView(row(niceDate(c, k) to 2f, "${pct(k)}%" to 1f))
            past.addView(PmUi.bar(c, pct(k) / 100f, anim = false, h = 4))
        }
        root.addView(PmUi.note(c, PmUi.tr(c, DISCLAIMER_BN, DISCLAIMER_EN), true))
        return root
    }

    // ===================== ড্যাশবোর্ড (মূল ট্যাব) =====================
    fun page(a: Activity): LinearLayout {
        val c: Context = a
        PmProgress.sync(c)
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

        // শুভেচ্ছা + তারিখ
        val name = Prefs.name(c).trim()
        root.addView(PmUi.tv(c, PmUi.tr(c, "আসসালামু আলাইকুম", "Assalamu Alaikum") + if (name.isNotEmpty()) ", $name" else "", 21f, PmUi.GREEN, true)
            .apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, 14) } })
        root.addView(PmUi.tv(c, dateLine(c), 13f, PmUi.TXT2))

        // মেনু
        val menu = PmUi.card(c, 12)
        menu.addView(PmUi.menuRow(c, "shield_check", PmUi.tr(c, "আমলনামা", "Deed Record"), PmUi.tr(c, "আজকের ভালো ও খারাপ কাজের দাঁড়িপাল্লা", "Weigh today's good and bad deeds")) { open(a, AMALNAMA) })
        menu.addView(PmUi.divider(c))
        menu.addView(wakeRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(fajrRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(morningRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(dayStartRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(if (isFriday()) jumuahRow(a) else dhuhrRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(asrRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(maghribRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(ishaRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(sleepRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(PmUi.menuRow(c, "drop", PmUi.tr(c, "নৈশ তাওবাহ", "Nightly Tawbah"), PmUi.tr(c, "ঘুমের আগে ক্ষমা প্রার্থনা ও আত্মসমালোচনা", "Forgiveness and reflection before sleep")) { open(a, TAWBAH) })
        root.addView(menu)

        val menu2 = PmUi.card(c, 12)
        menu2.addView(PmUi.menuRow(c, "sparkle", PmUi.tr(c, "দৈনিক যিকির ও তাসবিহ", "Dhikr & Tasbih"), PmUi.tr(c, "ডিজিটাল তাসবিহ, লক্ষ্য ও রেফারেন্স", "Digital tasbih, targets and references")) { open(a, DHIKR) })
        menu2.addView(PmUi.divider(c))
        menu2.addView(PmUi.menuRow(c, "book", PmUi.tr(c, "দুআ সংগ্রহ", "Dua Collection"), PmUi.tr(c, "২০টি ক্যাটাগরি, আরবি-উচ্চারণ-অর্থ-সূত্র", "20 categories with Arabic, transliteration, meaning, source")) { open(a, DUA) })
        menu2.addView(PmUi.divider(c))
        menu2.addView(PmUi.menuRow(c, "shower", "ফরজ গোসলের নিয়ম", "অপবিত্রতা থেকে পবিত্র হওয়ার সঠিক পদ্ধতি") { open(a, GHUSL) })
        menu2.addView(PmUi.divider(c))
        menu2.addView(PmUi.menuRow(c, "check", PmUi.tr(c, "ফরজ ও ওয়াজিব", "Fard & Wajib"), PmUi.tr(c, "নামাজ, অজু, গোসল ও অন্যান্য", "Prayer, wudu, ghusl and more")) { open(a, FARZ) })
        root.addView(menu2)

        val menu3 = PmUi.card(c, 12)
        menu3.addView(PmUi.menuRow(c, "check", PmUi.tr(c, "দৈনিক চ্যালেঞ্জ", "Daily Challenge"), PmUi.tr(c, "আজকের চ্যালেঞ্জ ও অগ্রগতি", "Today's challenges and progress")) { open(a, DAILY_CHALLENGE) })
        menu3.addView(PmUi.divider(c))
        menu3.addView(PmUi.menuRow(c, "search", PmUi.tr(c, "দৈনিক, সাপ্তাহিক ও মাসিক রিপোর্ট", "Daily, Weekly & Monthly Report"), PmUi.tr(c, "চার্ট, পরিসংখ্যান ও আগের দিনগুলো", "Charts, statistics and previous days")) { open(a, REPORT) })
        menu3.addView(PmUi.divider(c))
        menu3.addView(PmUi.menuRow(c, "bell", PmUi.tr(c, "রিমাইন্ডার ও নোটিফিকেশন", "Reminders & Notifications"), PmUi.tr(c, "মৃদু রিমাইন্ডার চালু/বন্ধ করুন", "Turn gentle reminders on or off")) { open(a, REMIND) })
        root.addView(menu3)

        root.addView(PmUi.note(c, PmUi.tr(c,
            "ইবাদত কারও সাথে প্রতিযোগিতা নয়। এখানের হিসাব শুধু আপনার নিজের ধারাবাহিকতার জন্য।",
            "Worship is not a competition. These numbers are only for your own consistency.")))
        return root
    }

    // ===================== সাব-পেজ =====================
    fun subPage(a: Activity, which: String, rebuild: () -> Unit): LinearLayout = when (which) {
        TASKS -> tasksPage(a, rebuild)
        WAKE -> wakePage(a, rebuild)
        FAJR -> fajrPage(a, rebuild)
        MORNING -> morningPage(a, rebuild)
        DAYSTART -> dayStartPage(a, rebuild)
        DHUHR -> dhuhrPage(a, rebuild)
        JUMUAH -> jumuahPage(a, rebuild)
        ASR -> asrPage(a, rebuild)
        MAGHRIB -> maghribPage(a, rebuild)
        ISHA -> ishaPage(a, rebuild)
        SLEEP -> sleepPage(a, rebuild)
        FARZ -> farzPage(a)
        DAILY_CHALLENGE -> DailyChallengeUi.page(a, rebuild)
        SALAH -> salahPage(a, rebuild)
        SUNNAH -> listPage(a, rebuild, "lifestyle",
            PmUi.tr(a, "রাসূলুল্লাহ ﷺ-এর সুন্নাহ থেকে ছোট ছোট আমল। এগুলো সুন্নাহ; ফরজ নয়।", "Small practices from the Sunnah of the Prophet ﷺ. These are Sunnah, not obligatory."))
        TAZKIYAH -> tazkiyahPage(a, rebuild)
        TAWBAH -> TawbahPage.build(a, rebuild)
        DHIKR -> PmPages.dhikrPage(a, rebuild)
        AZKAR_M -> PmPages.azkarPage(a, false, rebuild)
        AZKAR_E -> PmPages.azkarPage(a, true, rebuild)
        DUA -> PmPages.duaPage(a, rebuild)
        GHUSL -> GhuslGuide.page(a)
        QURAN -> PmPages.quranPage(a, rebuild)
        KNOW -> PmPages.knowledgePage(a, rebuild)
        CHALLENGE -> PmPages.challengePage(a, rebuild)
        REPORT -> PmPages.reportPage(a, rebuild)
        REMIND -> PmPages.remindersPage(a, rebuild)
        AMALNAMA -> Amalnama.page(a)
        else -> LinearLayout(a)
    }

    private fun toggle(c: Context, id: String, v: Boolean, rebuild: () -> Unit) {
        PmStore.setDone(c, id, v); rebuild()
    }

    private fun summaryCard(c: Context, text: String, done: Int, total: Int): LinearLayout {
        val card = PmUi.card(c, 6)
        val h = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        h.addView(PmUi.tv(c, text, 14f, PmUi.TXT2), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        h.addView(PmUi.tv(c, PmUi.dg(c, "$done/$total"), 17f, PmUi.GOLD, true))
        card.addView(h)
        card.addView(PmUi.bar(c, if (total == 0) 0f else done.toFloat() / total))
        return card
    }

    // ===================== ঘুম থেকে জাগ্রত হওয়া =====================
    /** (আইডি, বাংলা, ইংরেজি)। দৈনিক শতকরা হিসাবে ধরা হয় না; টিক প্রতিদিন নতুন করে শুরু হয় */
    private val WAKE_TASKS = listOf(
        Triple("wake.dua", "ঘুম থেকে ওঠার দোয়া পড়া", "Recite the dua on waking up"),
        Triple("wake.face", "দুই হাত দিয়ে মুখমণ্ডল মুছে নেওয়া", "Wipe the face with both hands"),
        Triple("wake.miswak", "মিসওয়াক বা দাঁত ব্রাশ করা", "Use miswak or brush the teeth"),
        Triple("wake.toiletin", "টয়লেটে প্রবেশের দোয়া পড়ে প্রবেশ করা", "Recite the dua before entering the toilet"),
        Triple("wake.toiletout", "টয়লেট থেকে বের হওয়ার দোয়া পড়া", "Recite the dua on leaving the toilet"),
        Triple("wake.wudu", "অজু করা", "Perform wudu"),
        Triple("wake.tahajjud", "তাহাজ্জুদের নামাজ আদায় করা (সম্ভব হলে)", "Pray Tahajjud (if possible)"),
        Triple("wake.witr", "বিতর নামাজ আদায় করা (আগে আদায় না করে থাকলে)", "Pray Witr (if not prayed earlier)")
    )

    // ===================== ফজর =====================
    // সুন্নত ও ফরজে আগের আইডি (sunnahp.fajr, salah.fajr) রাখা হয়েছে, যাতে ড্যাশবোর্ড ও রিপোর্টে হিসাব যোগ হয়
    private val FAJR_SALAH = listOf(
        Triple("sunnahp.fajr", "ফজরের ২ রাকাত সুন্নত আদায়", "Pray 2 rak'ah Sunnah of Fajr"),
        Triple("salah.fajr", "ফজরের ২ রাকাত ফরজ আদায়", "Pray 2 rak'ah Fard of Fajr")
    )
    private val FAJR_AFTER = listOf(
        Triple("fajr.istighfar", "৩ বার আস্তাগফিরুল্লাহ পড়া", "Say Astaghfirullah 3 times"),
        Triple("fajr.salam", "আল্লাহুম্মা আনতাস সালাম দোয়া পড়া", "Recite Allahumma antas-salam"),
        Triple("fajr.kursi", "আয়াতুল কুরসি পাঠ", "Recite Ayatul Kursi"),
        Triple("fajr.subhan", "৩৩ বার সুবহানাল্লাহ", "SubhanAllah 33 times"),
        Triple("fajr.hamd", "৩৩ বার আলহামদুলিল্লাহ", "Alhamdulillah 33 times"),
        Triple("fajr.akbar", "৩৪ বার আল্লাহু আকবার", "Allahu Akbar 34 times")
    )

    // ===================== সকালের আমল =====================
    private val MORNING_TASKS = listOf(
        Triple("morning.kursi", "আয়াতুল কুরসি পাঠ করা (১ বার)", "Recite Ayatul Kursi (once)"),
        Triple("morning.ikhlas", "সূরা ইখলাস পাঠ করা (৩ বার)", "Recite Surah Al-Ikhlas (3 times)"),
        Triple("morning.falaq", "সূরা ফালাক পাঠ করা (৩ বার)", "Recite Surah Al-Falaq (3 times)"),
        Triple("morning.nas", "সূরা নাস পাঠ করা (৩ বার)", "Recite Surah An-Nas (3 times)"),
        Triple("morning.sayyid", "সাইয়্যিদুল ইস্তিগফার পড়া (১ বার)", "Recite Sayyidul Istighfar (once)"),
        Triple("morning.bika", "আল্লাহুম্মা বিকা আসবাহনা দোয়া পড়া", "Recite Allahumma bika asbahna"),
        Triple("morning.raditu", "রাদিতু বিল্লাহি রব্বা দোয়া পড়া (৩ বার)", "Recite Raditu billahi rabba (3 times)"),
        Triple("morning.bismillah", "বিসমিল্লাহিল্লাজি লা ইয়াদুররু দোয়া পড়া (৩ বার)", "Recite Bismillahil-ladhi la yadurru (3 times)"),
        Triple("morning.mulk", "আসবাহনা ওয়া আসবাহাল মুলকু লিল্লাহ দোয়া পড়া", "Recite Asbahna wa asbahal-mulku lillah"),
        Triple("morning.afiyah", "আল্লাহুম্মা ইন্নি আসআলুকাল আফওয়া ওয়াল আফিয়াহ দোয়া পড়া", "Recite Allahumma inni as'alukal-'afwa wal-'afiyah"),
        Triple("morning.tasbih",
            "সকালবেলার তাসবিহ ও জিকির করা:\nসুবহানাল্লাহ — ১০০ বার\nআলহামদুলিল্লাহ — ১০০ বার\nলা ইলাহা ইল্লাল্লাহ — ১০০ বার\nআল্লাহু আকবার — ১০০ বার\nআস্তাগফিরুল্লাহ — ১০০ বার\nদরুদ শরিফ — ১০ বার",
            "Morning tasbih and dhikr:\nSubhanAllah — 100\nAlhamdulillah — 100\nLa ilaha illallah — 100\nAllahu Akbar — 100\nAstaghfirullah — 100\nDurood — 10"),
        Triple("morning.dua", "দিনের কল্যাণ, হালাল রিজিক ও নিরাপত্তার জন্য দোয়া করা", "Make dua for a good day, halal provision and safety")
    )

    private fun morningRow(a: Activity) = routineRow(a, "w_sunrise", PmUi.tr(a, "সকালের আমল", "Morning Practices"),
        PmUi.tr(a, "সকালবেলার দোয়া ও জিকির", "Morning duas and dhikr"), MORNING, MORNING_TASKS)

    private fun morningPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "সকালবেলার দোয়া ও জিকির", "Morning duas and dhikr"), doneOf(c, MORNING_TASKS), MORNING_TASKS.size))
        root.addView(routineCard(c, null, MORNING_TASKS, rebuild, morningDuas()))
        root.addView(PmUi.note(c, PmUi.tr(c,
            "বি.দ্র.: সাধারণ জিকিরের সংখ্যাগুলো প্রস্তাবিত; সবগুলোকে নির্দিষ্ট সুন্নাহর সংখ্যা মনে করা যাবে না।",
            "Note: the counts for general dhikr are suggestions; do not treat all of them as fixed Sunnah numbers.")))
        return root
    }

    // ===================== দিনের শুরু =====================
    private val DAYSTART_TASKS = listOf(
        Triple("daystart.ishraq", "ইশরাকের নামাজ আদায় করা", "Pray Ishraq"),
        Triple("daystart.exercise", "শরীরচর্চা বা হালকা ব্যায়াম করা", "Do some light exercise"),
        Triple("daystart.bath", "গোসল ও ব্যক্তিগত পরিচ্ছন্নতা সম্পন্ন করা", "Bathe and complete personal hygiene"),
        Triple("daystart.breakfast",
            "নাশতা করা এবং খাওয়ার সুন্নাহ মেনে চলা:\n• খাওয়ার আগে বিসমিল্লাহ বলা\n• ডান হাত দিয়ে খাওয়া\n• নিজের সামনে থেকে খাওয়া\n• হেলান দিয়ে না খাওয়া\n• খাবারের কোনো দোষ না ধরা\n• খাবার অপচয় না করা এবং পরিমিত খাওয়া\n• খাবার শেষে আলহামদুলিল্লাহ বলা\n• সম্ভব হলে আঙুল চেটে খাওয়া\n• খাবার শেষে পড়ার দোয়া পড়া: আলহামদু লিল্লাহিল্লাজি আতআমানি হাযা ওয়া রাযাকানিহি মিন গাইরি হাওলিম মিন্নি ওয়া লা কুওয়াহ",
            "Have breakfast following the Sunnah of eating:\n• Say Bismillah first\n• Eat with the right hand\n• Eat from what is in front of you\n• Do not recline while eating\n• Do not find fault with food\n• Do not waste; eat in moderation\n• Say Alhamdulillah afterwards\n• Lick the fingers if possible\n• Recite: Alhamdu lillahil-ladhi at'amani hadha wa razaqanihi min ghayri hawlin minni wa la quwwah"),
        Triple("daystart.plan", "দিনের কাজের পরিকল্পনা করা", "Plan the day's work")
    )

    private fun dayStartRow(a: Activity) = routineRow(a, "clock", PmUi.tr(a, "দিনের শুরু", "Start of the Day"),
        PmUi.tr(a, "ইবাদত ও কর্মব্যস্ততার প্রস্তুতি", "Getting ready for worship and work"), DAYSTART, DAYSTART_TASKS)

    private fun dayStartPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "ইবাদত ও কর্মব্যস্ততার প্রস্তুতি", "Getting ready for worship and work"), doneOf(c, DAYSTART_TASKS), DAYSTART_TASKS.size))
        root.addView(routineCard(c, null, DAYSTART_TASKS, rebuild))
        return root
    }

    // ===================== যোহর =====================
    // ফরজে আগের আইডি (salah.dhuhr), যাতে সালাত রিং ও রিপোর্টে হিসাব যোগ হয়
    private val DHUHR_TASKS = listOf(
        Triple("dhuhr.wudu", "অজু করা এবং পরিষ্কার পোশাক পরা", "Make wudu and wear clean clothes"),
        Triple("dhuhr.jamaat", "মসজিদে জামাতের সাথে সালাত আদায় করা", "Pray in congregation at the mosque"),
        Triple("dhuhr.sunnah4", "যোহরের ৪ রাকাত সুন্নতে মুয়াক্কাদা আদায় করা", "Pray the 4 rak'ah Sunnah before Dhuhr"),
        Triple("salah.dhuhr", "যোহরের ৪ রাকাত ফরজ নামাজ আদায় করা", "Pray the 4 rak'ah Fard of Dhuhr"),
        Triple("dhuhr.sunnah2", "যোহরের ২ রাকাত সুন্নতে মুয়াক্কাদা আদায় করা", "Pray the 2 rak'ah Sunnah after Dhuhr"),
        Triple("dhuhr.istighfar", "নামাজ শেষে ৩ বার আস্তাগফিরুল্লাহ পড়া", "Say Astaghfirullah 3 times after prayer"),
        Triple("dhuhr.salam", "আল্লাহুম্মা আনতাস সালাম দোয়া পড়া", "Recite Allahumma antas-salam"),
        Triple("dhuhr.kursi", "আয়াতুল কুরসি ১ বার পাঠ করা", "Recite Ayatul Kursi once"),
        Triple("dhuhr.fatimi",
            "তাসবিহে ফাতেমি পাঠ করা:\nসুবহানাল্লাহ — ৩৩ বার\nআলহামদুলিল্লাহ — ৩৩ বার\nআল্লাহু আকবার — ৩৪ বার",
            "Recite Tasbih Fatimi:\nSubhanAllah — 33\nAlhamdulillah — 33\nAllahu Akbar — 34"),
        Triple("dhuhr.lunch", "দুপুরের খাবার গ্রহণ করা এবং খাওয়ার সুন্নাহ মেনে চলা", "Have lunch following the Sunnah of eating"),
        Triple("dhuhr.rest", "প্রয়োজন হলে কিছুক্ষণ বিশ্রাম নেওয়া", "Rest a little if needed")
    )

    private fun dhuhrRow(a: Activity) = routineRow(a, "w_dhuhr", PmUi.tr(a, "যোহর", "Dhuhr"),
        PmUi.tr(a, "পবিত্রতা অর্জন, নামাজ ও দুপুরের খাবার", "Purification, prayer and lunch"), DHUHR, DHUHR_TASKS)

    private fun dhuhrPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "পবিত্রতা অর্জন, নামাজ ও দুপুরের খাবার", "Purification, prayer and lunch"), doneOf(c, DHUHR_TASKS), DHUHR_TASKS.size))
        root.addView(routineCard(c, null, DHUHR_TASKS, rebuild, dhuhrDuas()))
        return root
    }

    // ===================== জুমার দিনের আমল (শুক্রবারে যোহরের জায়গায়) =====================
    // ফরজে আগের আইডি (salah.dhuhr), যাতে সালাত রিং ও রিপোর্টে যোহরের হিসাব যোগ হয়
    private val JUMUAH_TASKS = listOf(
        Triple("jumuah.ghusl", "জুমার দিনের প্রস্তুতি হিসেবে গোসল করেছি।", "I took ghusl in preparation for Jumu'ah."),
        Triple("jumuah.clothes", "পরিষ্কার-পরিচ্ছন্ন পোশাক পরেছি।", "I wore clean, neat clothes."),
        Triple("jumuah.miswak", "মিসওয়াক করেছি ও সুগন্ধি ব্যবহার করেছি।", "I used the miswak and applied perfume."),
        Triple("jumuah.early", "আগেভাগে মসজিদে গিয়েছি।", "I went to the mosque early."),
        Triple("jumuah.tahiyyat", "তাহিয়্যাতুল মসজিদ নামাজ আদায় করেছি।", "I prayed Tahiyyatul Masjid."),
        Triple("jumuah.khutbah", "মনোযোগ দিয়ে জুমার খুতবা শুনেছি।", "I listened attentively to the Jumu'ah khutbah."),
        Triple("salah.dhuhr", "ইমামের সঙ্গে দুই রাকাত জুমার ফরজ নামাজ আদায় করেছি।", "I prayed the 2 rak'ah Jumu'ah Fard with the imam."),
        Triple("jumuah.sunnah", "জুমার পর সুন্নত নামাজ আদায় করেছি।", "I prayed the Sunnah prayers after Jumu'ah."),
        Triple("jumuah.charity", "সামর্থ্য অনুযায়ী দান করেছি।", "I gave charity according to my means."),
        Triple("jumuah.durood", "বেশি বেশি দরুদ শরিফ পাঠ করেছি।", "I sent abundant blessings upon the Prophet ﷺ."),
        Triple("jumuah.kahf", "সূরা কাহফ তিলাওয়াত করেছি।", "I recited Surah Al-Kahf."),
        Triple("jumuah.hour", "আসরের পর থেকে মাগরিব পর্যন্ত দোয়া করেছি।", "I made dua from after Asr until Maghrib."),
        Triple("jumuah.istighfar", "আল্লাহর কাছে নিজের গুনাহের জন্য ক্ষমা চেয়েছি।", "I asked Allah for forgiveness for my sins.")
    )

    private fun jumuahRow(a: Activity) = routineRow(a, "w_dhuhr", PmUi.tr(a, "জুমার দিনের আমল", "Jumu'ah Day Practices"),
        PmUi.tr(a, "জুমার দিনের বিশেষ ইবাদত ও সুন্নাহ পালন।", "Special worship and Sunnah of Jumu'ah."), JUMUAH, JUMUAH_TASKS, important = true)

    private fun jumuahPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "জুমার দিনের বিশেষ ইবাদত ও সুন্নাহ পালন।", "Special worship and Sunnah of Jumu'ah."), doneOf(c, JUMUAH_TASKS), JUMUAH_TASKS.size))
        root.addView(routineCard(c, null, JUMUAH_TASKS, rebuild, jumuahDuas()))
        return root
    }

    private fun jumuahDuas(): Map<String, List<PmDua>> {
        val f = fajrDuas()
        return mapOf(
            "jumuah.early" to listOf(duaOf("mosque", "মসজিদে প্রবেশের দোয়া")),
            "jumuah.charity" to listOf(PmDua("charity", "দান কবুলের দুআ", "Dua for acceptance of charity",
                "رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ",
                "রাব্বানা তাকাব্বাল মিন্না, ইন্নাকা আনতাস সামীউল আলীম।",
                "হে আমাদের রব! আমাদের পক্ষ থেকে (এটি) কবুল করুন। নিশ্চয়ই আপনি সর্বশ্রোতা, সর্বজ্ঞ।",
                "Our Lord, accept this from us. Indeed, You are the All-Hearing, the All-Knowing.", "Quran 2:127")),
            "jumuah.durood" to listOf(duaOf("salah", "দরুদে ইবরাহিম")),
            "jumuah.hour" to listOf(
                PmDua("dunya", "দুনিয়া ও আখিরাতের কল্যাণের দুআ", "Dua for good in this world and the Hereafter",
                    "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                    "রাব্বানা আতিনা ফিদ দুনইয়া হাসানাতাঁও ওয়া ফিল আখিরাতি হাসানাতাঁও ওয়া কিনা আযাবান নার।",
                    "হে আমাদের রব! আমাদের দুনিয়াতে কল্যাণ দিন, আখিরাতেও কল্যাণ দিন এবং আমাদের জাহান্নামের আযাব থেকে রক্ষা করুন।",
                    "Our Lord, give us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.", "Quran 2:201"),
                morningDuas().getValue("morning.afiyah").first()),
            "jumuah.istighfar" to (f.getValue("fajr.istighfar") + listOf(azkarDua("sayyid"), duaOf("forgive", "আদম (আ.)-এর দুআ")))
        )
    }

    // ===================== আসর =====================
    // ফরজে আগের আইডি (salah.asr), যাতে সালাত রিং ও রিপোর্টে হিসাব যোগ হয়
    private val ASR_TASKS = listOf(
        Triple("asr.wudu", "অজু করা এবং পরিষ্কার পোশাক পরা", "Make wudu and wear clean clothes"),
        Triple("asr.jamaat", "জামাতে নামাজ আদায়ের জন্য মসজিদে যাওয়া", "Go to the mosque for the congregational prayer"),
        Triple("salah.asr", "আসরের ৪ রাকাত ফরজ নামাজ আদায় করা", "Pray the 4 rak'ah Fard of Asr"),
        Triple("asr.istighfar", "নামাজ শেষে ৩ বার আস্তাগফিরুল্লাহ পড়া", "Say Astaghfirullah 3 times after prayer"),
        Triple("asr.salam", "আল্লাহুম্মা আনতাস সালাম দোয়া পড়া", "Recite Allahumma antas-salam"),
        Triple("asr.kursi", "আয়াতুল কুরসি ১ বার পাঠ করা", "Recite Ayatul Kursi once"),
        Triple("asr.fatimi",
            "তাসবিহে ফাতেমি পাঠ করা:\nসুবহানাল্লাহ — ৩৩ বার\nআলহামদুলিল্লাহ — ৩৩ বার\nআল্লাহু আকবার — ৩৪ বার",
            "Recite Tasbih Fatimi:\nSubhanAllah — 33\nAlhamdulillah — 33\nAllahu Akbar — 34"),
        Triple("asr.evening",
            "সন্ধ্যার মাসনুন দোয়া ও জিকির পাঠ করা:\nআয়াতুল কুরসি — ১ বার\nসূরা ইখলাস — ৩ বার\nসূরা ফালাক — ৩ বার\nসূরা নাস — ৩ বার\nসাইয়্যিদুল ইস্তিগফার — ১ বার\nবিসমিল্লাহিল্লাজি লা ইয়াদুররু — ৩ বার\nরাদিতু বিল্লাহি রব্বা — ৩ বার\nসন্ধ্যার অন্যান্য মাসনুন দোয়া ও জিকির পাঠ করা",
            "Recite the evening duas and dhikr:\nAyatul Kursi — once\nSurah Al-Ikhlas — 3\nSurah Al-Falaq — 3\nSurah An-Nas — 3\nSayyidul Istighfar — once\nBismillahil-ladhi la yadurru — 3\nRaditu billahi rabba — 3\nOther evening duas and dhikr"),
        Triple("asr.exercise", "বিকেলে শরীরচর্চা বা খেলাধুলা করা", "Exercise or play in the afternoon")
    )

    private fun asrRow(a: Activity) = routineRow(a, "w_asr", PmUi.tr(a, "আসর", "Asr"),
        PmUi.tr(a, "আসরের নামাজ ও বিকেলের আমল", "Asr prayer and afternoon practices"), ASR, ASR_TASKS)

    private fun asrPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "আসরের নামাজ ও বিকেলের আমল", "Asr prayer and afternoon practices"), doneOf(c, ASR_TASKS), ASR_TASKS.size))
        root.addView(routineCard(c, null, ASR_TASKS, rebuild, asrDuas()))
        return root
    }

    // ===================== মাগরিব =====================
    // ফরজ ও সুন্নতে আগের আইডি (salah.maghrib, sunnahp.maghrib), যাতে ড্যাশবোর্ড ও রিপোর্টে হিসাব যোগ হয়
    private val MAGHRIB_TASKS = listOf(
        Triple("maghrib.doors", "সন্ধ্যার সময় দরজা-জানালা বন্ধ করা এবং বিসমিল্লাহ বলা", "Close doors and windows at dusk, saying Bismillah"),
        Triple("maghrib.wudu", "অজু করা এবং পরিষ্কার পোশাক পরা", "Make wudu and wear clean clothes"),
        Triple("maghrib.jamaat", "জামাতে নামাজ আদায়ের জন্য মসজিদে যাওয়া", "Go to the mosque for the congregational prayer"),
        Triple("salah.maghrib", "মাগরিবের ৩ রাকাত ফরজ নামাজ আদায় করা", "Pray the 3 rak'ah Fard of Maghrib"),
        Triple("sunnahp.maghrib", "মাগরিবের ২ রাকাত সুন্নতে মুয়াক্কাদা আদায় করা", "Pray the 2 rak'ah Sunnah of Maghrib"),
        Triple("maghrib.awwabin",
            "আওয়াবিনের নফল নামাজ আদায় করা (সম্ভব হলে):\n\nসময়: মাগরিবের ফরজ ও ২ রাকাত সুন্নত আদায়ের পর থেকে ইশার ওয়াক্ত শুরু হওয়ার আগ পর্যন্ত।\n\nরাকাত: ২ রাকাত করে নফল নামাজ পড়া যায়। প্রচলিতভাবে ৬ রাকাত পড়া হয়।\n\nনিয়ম: সাধারণ নফল নামাজের মতো প্রতি ২ রাকাত শেষে সালাম ফিরিয়ে আদায় করা।\n\nনিয়ত: আল্লাহর সন্তুষ্টির জন্য ২ রাকাত নফল নামাজ আদায়ের নিয়ত করা।\n\nবিশেষ দ্রষ্টব্য: মাগরিবের পর ৬ রাকাতকে নির্দিষ্ট সুন্নত মনে করা যাবে না। এটি ঐচ্ছিক নফল ইবাদত।",
            "Pray the Awwabin nafl prayer (if possible):\n\nTime: after the Fard and 2 Sunnah of Maghrib, until Isha begins.\n\nRak'ah: pray nafl in sets of 2. It is commonly prayed as 6.\n\nMethod: like any nafl prayer, with salam after every 2 rak'ah.\n\nIntention: 2 rak'ah nafl for the pleasure of Allah.\n\nNote: 6 rak'ah after Maghrib should not be considered a specific Sunnah. It is optional nafl worship."),
        Triple("maghrib.istighfar", "নামাজ শেষে ৩ বার আস্তাগফিরুল্লাহ পড়া", "Say Astaghfirullah 3 times after prayer"),
        Triple("maghrib.salam", "আল্লাহুম্মা আনতাস সালাম দোয়া পড়া", "Recite Allahumma antas-salam"),
        Triple("maghrib.kursi", "আয়াতুল কুরসি ১ বার পাঠ করা", "Recite Ayatul Kursi once"),
        Triple("maghrib.fatimi",
            "তাসবিহে ফাতেমি পাঠ করা:\nসুবহানাল্লাহ — ৩৩ বার\nআলহামদুলিল্লাহ — ৩৩ বার\nআল্লাহু আকবার — ৩৪ বার",
            "Recite Tasbih Fatimi:\nSubhanAllah — 33\nAlhamdulillah — 33\nAllahu Akbar — 34"),
        Triple("maghrib.dua", "নিজের ও পরিবারের জন্য দোয়া করা", "Make dua for yourself and your family")
    )

    private fun maghribRow(a: Activity) = routineRow(a, "w_maghrib", PmUi.tr(a, "মাগরিব", "Maghrib"),
        PmUi.tr(a, "নামাজ, পরবর্তী জিকির", "Prayer and the dhikr after it"), MAGHRIB, MAGHRIB_TASKS)

    private fun maghribPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "নামাজ, পরবর্তী জিকির", "Prayer and the dhikr after it"), doneOf(c, MAGHRIB_TASKS), MAGHRIB_TASKS.size))
        root.addView(routineCard(c, null, MAGHRIB_TASKS, rebuild, maghribDuas()))
        return root
    }

    // ===================== ইশা =====================
    // ফরজ, সুন্নত ও বিতরে আগের আইডি (salah.isha, sunnahp.isha, sunnahp.witr), যাতে ড্যাশবোর্ড ও রিপোর্টে হিসাব যোগ হয়
    private val ISHA_TASKS = listOf(
        Triple("isha.wudu", "অজু করা এবং পরিষ্কার পোশাক পরা", "Make wudu and wear clean clothes"),
        Triple("isha.jamaat", "সম্ভব হলে জামাতে নামাজ আদায়ের জন্য মসজিদে যাওয়া", "If possible, go to the mosque for the congregational prayer"),
        Triple("isha.sunnah4", "ইশার ৪ রাকাত সুন্নত (গাইরে মুয়াক্কাদা) আদায় করা (সম্ভব হলে)", "Pray the 4 rak'ah Sunnah (ghayr mu'akkadah) before Isha (if possible)"),
        Triple("salah.isha", "ইশার ৪ রাকাত ফরজ নামাজ আদায় করা", "Pray the 4 rak'ah Fard of Isha"),
        Triple("sunnahp.isha", "ইশার ২ রাকাত সুন্নতে মুয়াক্কাদা আদায় করা", "Pray the 2 rak'ah Sunnah after Isha"),
        Triple("isha.istighfar", "নামাজ শেষে ৩ বার আস্তাগফিরুল্লাহ পড়া", "Say Astaghfirullah 3 times after prayer"),
        Triple("isha.salam", "আল্লাহুম্মা আনতাস সালাম দোয়া পড়া", "Recite Allahumma antas-salam"),
        Triple("isha.kursi", "আয়াতুল কুরসি ১ বার পাঠ করা", "Recite Ayatul Kursi once"),
        Triple("isha.fatimi",
            "তাসবিহে ফাতেমি পাঠ করা:\nসুবহানাল্লাহ — ৩৩ বার\nআলহামদুলিল্লাহ — ৩৩ বার\nআল্লাহু আকবার — ৩৪ বার",
            "Recite Tasbih Fatimi:\nSubhanAllah — 33\nAlhamdulillah — 33\nAllahu Akbar — 34"),
        Triple("isha.dua", "নিজের ও পরিবারের জন্য দোয়া করা", "Make dua for yourself and your family"),
        Triple("sunnahp.witr",
            "বিতর নামাজ আদায় করা:\n৩ রাকাত বিতর নামাজ আদায় করা (হানাফি মাজহাব অনুযায়ী)।\nতৃতীয় রাকাতে দোয়া কুনুত পড়া।",
            "Pray Witr:\nPray 3 rak'ah of Witr (according to the Hanafi school).\nRecite Dua Qunut in the third rak'ah."),
        Triple("isha.dinner", "রাতের খাবার খাওয়া (সম্ভব হলে ইশার আগে)", "Have dinner (before Isha if possible)")
    )

    private fun ishaRow(a: Activity) = routineRow(a, "w_isha", PmUi.tr(a, "ইশা", "Isha"),
        PmUi.tr(a, "নামাজ, রাতের জিকির ও ঘুম", "Prayer, night dhikr and sleep"), ISHA, ISHA_TASKS)

    private fun ishaPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "নামাজ, রাতের জিকির ও ঘুম", "Prayer, night dhikr and sleep"), doneOf(c, ISHA_TASKS), ISHA_TASKS.size))
        root.addView(routineCard(c, null, ISHA_TASKS, rebuild, ishaDuas()))
        return root
    }

    // ===================== ঘুমাতে যাওয়া =====================
    // তাওবাহ, অজু, তিন কুল ও ডান কাতে শোয়ায় আগের আইডি, যাতে ড্যাশবোর্ড ও রিপোর্টের সাথে মিল থাকে
    private val SLEEP_TASKS = listOf(
        Triple("tawbah.done", "তাওবা ও ইস্তিগফার করা", "Make tawbah and istighfar"),
        Triple("sleep.wudu", "অজু করে ঘুমাতে যাওয়া", "Go to sleep with wudu"),
        Triple("sleep.dust", "বিছানা ঝেড়ে নেওয়া", "Dust off the bed"),
        Triple("sleep.kursi", "আয়াতুল কুরসি ১ বার পাঠ করা", "Recite Ayatul Kursi once"),
        Triple("sleep.baqarah", "সূরা বাকারার শেষ দুই আয়াত ১ বার পাঠ করা", "Recite the last two verses of Surah Al-Baqarah once"),
        Triple("sleep.quls",
            "তিন কুল পাঠ করা:\nসূরা ইখলাস — ৩ বার\nসূরা ফালাক — ৩ বার\nসূরা নাস — ৩ বার\n\nদুই হাত একত্র করে ফুঁ দিয়ে মাথা, মুখ ও শরীরের সামনের অংশে হাত বুলিয়ে নেওয়া। এভাবে ৩ বার করা।",
            "Recite the three Quls:\nSurah Al-Ikhlas — 3\nSurah Al-Falaq — 3\nSurah An-Nas — 3\n\nCup both hands, blow into them and wipe over the head, face and front of the body. Do this 3 times."),
        Triple("sleep.tasbih",
            "ঘুমানোর তাসবিহ পাঠ করা:\nসুবহানাল্লাহ — ৩৩ বার\nআলহামদুলিল্লাহ — ৩৩ বার\nআল্লাহু আকবার — ৩৪ বার",
            "Recite the bedtime tasbih:\nSubhanAllah — 33\nAlhamdulillah — 33\nAllahu Akbar — 34"),
        Triple("sleep.dua", "ঘুমানোর দোয়া পড়া", "Recite the sleeping dua"),
        Triple("sleep.longdua", "দীর্ঘ ঘুমের দোয়া পড়া", "Recite the longer sleeping dua"),
        Triple("sunnah.sleepright", "ডান কাতে শোয়া", "Lie down on the right side"),
        Triple("sleep.by11", "রাত ১১টার মধ্যে ঘুমিয়ে যাওয়া", "Be asleep by 11 PM")
    )

    private fun sleepRow(a: Activity) = routineRow(a, "w_sleep", PmUi.tr(a, "ঘুমাতে যাওয়া", "Going to Sleep"),
        PmUi.tr(a, "ঘুমানোর আগে সুন্নাহ, দোয়া ও রাতের আমল।", "Sunnah, duas and night practices before sleep."), SLEEP, SLEEP_TASKS)

    private fun sleepPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "ঘুমানোর আগে সুন্নাহ, দোয়া ও রাতের আমল।", "Sunnah, duas and night practices before sleep."), doneOf(c, SLEEP_TASKS), SLEEP_TASKS.size))
        root.addView(routineCard(c, null, SLEEP_TASKS, rebuild, sleepDuas()))
        // নৈশ তাওবাহ পেজের সাথে সংযোগ; সেখানে সম্পন্ন করলে এখানের ১ নম্বর আমলে টিক পড়ে (একই আইডি tawbah.done)
        root.addView(PmUi.outlineButton(c, PmUi.tr(c, "নৈশ তাওবাহ করুন", "Open Nightly Tawbah")) { open(a, TAWBAH) })
        return root
    }

    // ===================== ফরজ ও ওয়াজিব (হানাফি মাজহাব) =====================
    /** (শিরোনাম, ";" দিয়ে আলাদা করা বিষয়গুলো) */
    private val FARZ_SECTIONS = listOf(
        "অজুর ফরজ (৪টি)" to "মুখমণ্ডল একবার ধোয়া;দুই হাত কনুইসহ ধোয়া;মাথার চার ভাগের এক ভাগ মাসেহ করা;দুই পা টাখনুসহ ধোয়া",
        "গোসলের ফরজ (৩টি)" to "গড়গড়াসহ কুলি করা (রোজা অবস্থায় গড়গড়া নয়);নাকের নরম অংশ পর্যন্ত পানি পৌঁছানো;সমস্ত শরীরে পানি পৌঁছানো, যেন চুল পরিমাণ জায়গাও শুকনো না থাকে",
        "তায়াম্মুমের ফরজ (৩টি)" to "পবিত্রতার নিয়ত করা;সমস্ত মুখমণ্ডল মাসেহ করা;দুই হাত কনুইসহ মাসেহ করা",
        "নামাজের বাইরের ফরজ (৭টি)" to "শরীর পবিত্র হওয়া;কাপড় পবিত্র হওয়া;নামাজের জায়গা পবিত্র হওয়া;সতর ঢাকা;কিবলামুখী হওয়া;ওয়াক্ত হওয়া;নামাজের নিয়ত করা",
        "নামাজের ভেতরের ফরজ (৬টি)" to "তাকবিরে তাহরিমা বলা;দাঁড়িয়ে নামাজ পড়া (কিয়াম);কিরাত পড়া;রুকু করা;দুই সিজদা করা;শেষ বৈঠক",
        "নামাজের ওয়াজিব (১৪টি)" to "সূরা ফাতিহা পড়া;ফাতিহার সাথে সূরা বা আয়াত মিলানো;ফরজের প্রথম দুই রাকাতে কিরাত নির্দিষ্ট করা;অন্য সূরার আগে ফাতিহা পড়া;রুকু-সিজদা ধীরস্থিরভাবে আদায় করা;রুকু থেকে সোজা হয়ে দাঁড়ানো;দুই সিজদার মাঝে সোজা হয়ে বসা;প্রথম বৈঠক করা;উভয় বৈঠকে তাশাহহুদ পড়া;ইমামের জন্য জোরের নামাজে জোরে ও আস্তের নামাজে আস্তে কিরাত পড়া;বিতরে দোয়া কুনুত পড়া;দুই ঈদের নামাজে অতিরিক্ত ছয় তাকবির বলা;ফরজ ও ওয়াজিবগুলো ধারাবাহিকভাবে আদায় করা;সালাম বলে নামাজ শেষ করা",
        "রোজা ও যাকাতের ফরজ" to "রমজানের রোজা রাখা;সুবহে সাদিক থেকে সূর্যাস্ত পর্যন্ত পানাহার ও সহবাস থেকে বিরত থাকা;নিসাব পরিমাণ সম্পদে এক বছর পূর্ণ হলে যাকাত দেওয়া",
        "হজের ফরজ (৩টি)" to "ইহরাম বাঁধা;আরাফার ময়দানে অবস্থান;তাওয়াফে জিয়ারত",
        "হজের ওয়াজিব (প্রধান ৬টি)" to "মুযদালিফায় অবস্থান;সাফা-মারওয়া সাঈ করা;জামারায় কংকর নিক্ষেপ;তামাত্তু ও কিরান হজে কুরবানি;মাথা মুণ্ডানো বা চুল ছাঁটা;বহিরাগতদের বিদায়ি তাওয়াফ",
        "অন্যান্য ওয়াজিব" to "বিতর নামাজ;দুই ঈদের নামাজ;সামর্থ্যবানের সদকাতুল ফিতর;সামর্থ্যবানের কুরবানি",
    )

    private fun farzPage(a: Activity): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        FARZ_SECTIONS.forEach { (head, body) ->
            val card = PmUi.card(c, 12)
            card.addView(PmUi.tv(c, head, 16f, PmUi.GREEN, true))
            body.split(";").forEachIndexed { i, line ->
                card.addView(PmUi.tv(c, PmUi.dg(c, "${i + 1}") + ". " + line, 14.5f, PmUi.TXT).apply { setPadding(0, PmUi.dp(c, 8), 0, 0) })
            }
            root.addView(card)
        }
        root.addView(PmUi.note(c, "হানাফি মাজহাব অনুযায়ী। অন্য মাজহাবে কিছু পার্থক্য আছে; প্রয়োজনে আলেমের কাছ থেকে জেনে নিন।"))
        return root
    }

    private fun wakeRow(a: Activity) = routineRow(a, "w_wake", PmUi.tr(a, "ঘুম থেকে জাগ্রত হওয়া", "Waking Up"),
        PmUi.tr(a, "সুন্নাহ অনুযায়ী দিনের শুরু", "Start the day the Sunnah way"), WAKE, WAKE_TASKS)

    private fun fajrRow(a: Activity) = routineRow(a, "w_fajr", PmUi.tr(a, "ফজর", "Fajr"),
        PmUi.tr(a, "ফজরের নামাজ, পরবর্তী জিকির", "Fajr prayer and the dhikr after it"), FAJR, FAJR_SALAH + FAJR_AFTER)

    private fun doneOf(c: Context, tasks: List<Triple<String, String, String>>): Int {
        val d = PmStore.doneSet(c)
        return tasks.count { d.contains(it.first) }
    }

    /** মেনুর সারি: শিরোনাম, সাবটাইটেল, তার নিচে সবুজ প্রোগ্রেস বার ও সম্পন্ন/মোট */
    private fun routineRow(a: Activity, icon: String, title: String, sub: String, page: String,
                           tasks: List<Triple<String, String, String>>, important: Boolean = false): LinearLayout {
        val c: Context = a
        val done = doneOf(c, tasks)
        val total = tasks.size
        return LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, PmUi.dp(c, 11), 0, PmUi.dp(c, 11))
            addView(Ui.tile(c, icon, 42, PmUi.GREEN), LinearLayout.LayoutParams(PmUi.dp(c, 42), PmUi.dp(c, 42)))
            val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            mid.addView(PmUi.tv(c, title, 15.5f, PmUi.TXT, true))
            mid.addView(PmUi.tv(c, sub, 12.5f, PmUi.TXT2))
            val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            line.addView(PmUi.bar(c, done.toFloat() / total), LinearLayout.LayoutParams(0, PmUi.dp(c, 6), 1f))
            line.addView(PmUi.tv(c, PmUi.dg(c, "$done/$total"), 12.5f, if (done == total) PmUi.GOLD else PmUi.GREEN, true),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = PmUi.dp(c, 8) })
            mid.addView(line, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, 4) })
            addView(mid, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 12); marginEnd = PmUi.dp(c, 8) })
            if (important) addView(Ui.iconView(c, "important", 20, PmUi.GREEN),
                LinearLayout.LayoutParams(PmUi.dp(c, 20), PmUi.dp(c, 20)).apply { marginEnd = PmUi.dp(c, 8) })
            addView(Ui.iconView(c, "chevron", 18, PmUi.TXT2))
            setOnClickListener { open(a, page) }
        }
    }

    /** টাস্কের কার্ড: প্রতিটি সারিতে গোল চেক বক্স; heading থাকলে ওপরে দেখায় */
    private fun routineCard(c: Context, heading: String?, tasks: List<Triple<String, String, String>>, rebuild: () -> Unit,
                            duas: Map<String, List<PmDua>> = emptyMap()): LinearLayout {
        val d = PmStore.doneSet(c)
        val card = PmUi.card(c, 12)
        if (heading != null) card.addView(PmUi.tv(c, heading, 16f, PmUi.GREEN, true))
        tasks.forEachIndexed { i, (id, bn, en) ->
            if (i > 0) card.addView(PmUi.divider(c))
            val done = d.contains(id)
            card.addView(LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(0, PmUi.dp(c, 13), 0, PmUi.dp(c, 13))
                addView(PmUi.checkBox(c, done), LinearLayout.LayoutParams(PmUi.dp(c, 26), PmUi.dp(c, 26)))
                addView(PmUi.tv(c, PmUi.tr(c, bn, en), 15f, if (done) PmUi.TXT2 else PmUi.TXT, true),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 12) })
                setOnClickListener { toggle(c, id, !done, rebuild) }
            })
            duas[id]?.let { list -> card.addView(duaBox(c, id, list, rebuild)) }
        }
        return card
    }

    /** এই মুহূর্তে যে আমলের দোয়া খোলা আছে (একসাথে একটাই)। পেজ থেকে বের হলে মুছে যায় */
    private var openDua: String? = null
    fun closeDuas() { openDua = null }

    /** টাস্কের নিচে "দোয়া দেখুন" বোতাম; চাপলে দোয়া ভাসে, অন্যটি খুললে এটি বন্ধ হয়।
     *  আরবি ও অর্থ সাদা, বাংলা উচ্চারণ গোল্ডেন */
    private fun duaBox(c: Context, id: String, list: List<PmDua>, rebuild: () -> Unit): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(PmUi.dp(c, 38), 0, 0, PmUi.dp(c, 14))
        val open = openDua == id
        addView(PmUi.chip(c, PmUi.tr(c, if (open) "দোয়া লুকান" else "দোয়া দেখুন", if (open) "Hide dua" else "Show dua"), PmUi.GREEN, true).apply {
            textSize = 13f; setPadding(PmUi.dp(c, 14), PmUi.dp(c, 7), PmUi.dp(c, 14), PmUi.dp(c, 7))
            setOnClickListener { openDua = if (open) null else id; rebuild() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        if (!open) return@apply
        list.forEachIndexed { i, d ->
            if (list.size > 1) addView(PmUi.tv(c, PmUi.tr(c, d.tBn, d.tEn), 12.5f, PmUi.TXT2, true)
                .apply { setPadding(0, PmUi.dp(c, if (i == 0) 12 else 14), 0, 0) })
            addView(PmUi.arabic(c, d.ar, 22f))
            addView(PmUi.tv(c, d.pron, 14f, PmUi.GOLD).apply { setLineSpacing(0f, 1.2f); setPadding(0, PmUi.dp(c, 8), 0, 0) })
            addView(PmUi.tv(c, PmUi.tr(c, d.mBn, d.mEn), 13.5f, PmUi.TXT).apply { setLineSpacing(0f, 1.2f); setPadding(0, PmUi.dp(c, 6), 0, 0) })
        }
    }

    private fun fajrDuas(): Map<String, List<PmDua>> {
        val k = PmData.AZKAR.first { it.id == "kursi" }
        return mapOf(
            "fajr.istighfar" to listOf(PmDua("fajr", "আস্তাগফিরুল্লাহ", "Astaghfirullah",
                "أَسْتَغْفِرُ اللَّهَ", "আস্তাগফিরুল্লাহ।",
                "আমি আল্লাহর কাছে ক্ষমা চাই। (৩ বার)", "I seek forgiveness from Allah. (3 times)", "Sahih Muslim 591")),
            "fajr.salam" to listOf(PmDua("fajr", "আল্লাহুম্মা আনতাস সালাম", "Allahumma antas-salam",
                "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
                "আল্লাহুম্মা আনতাস সালাম, ওয়া মিনকাস সালাম, তাবারাকতা ইয়া যাল জালালি ওয়াল ইকরাম।",
                "হে আল্লাহ! আপনি শান্তিময়, আপনার কাছ থেকেই শান্তি আসে। হে মহিমা ও সম্মানের অধিকারী! আপনি বরকতময়।",
                "O Allah, You are Peace and from You comes peace. Blessed are You, O Owner of majesty and honour.", "Sahih Muslim 591")),
            "fajr.kursi" to listOf(PmDua("fajr", k.nameBn, k.nameEn, k.ar, k.pron, k.mBn, k.mEn, k.ref)),
            "fajr.subhan" to listOf(PmDua("fajr", "সুবহানাল্লাহ", "SubhanAllah",
                "سُبْحَانَ اللَّهِ", "সুবহানাল্লাহ।", "আল্লাহ পবিত্র। (৩৩ বার)", "Glory be to Allah. (33 times)", "Sahih Muslim 595")),
            "fajr.hamd" to listOf(PmDua("fajr", "আলহামদুলিল্লাহ", "Alhamdulillah",
                "الْحَمْدُ لِلَّهِ", "আলহামদুলিল্লাহ।", "সকল প্রশংসা আল্লাহর। (৩৩ বার)", "All praise is for Allah. (33 times)", "Sahih Muslim 595")),
            "fajr.akbar" to listOf(PmDua("fajr", "আল্লাহু আকবার", "Allahu Akbar",
                "اللَّهُ أَكْبَرُ", "আল্লাহু আকবার।", "আল্লাহ সর্বশ্রেষ্ঠ। (৩৪ বার)", "Allah is the Greatest. (34 times)", "Sahih Muslim 595"))
        )
    }

    private fun azkarDua(id: String): PmDua {
        val k = PmData.AZKAR.first { it.id == id }
        return PmDua("morning", k.nameBn, k.nameEn, k.ar, k.pron, k.mBn, k.mEn, k.ref)
    }

    private fun morningDuas(): Map<String, List<PmDua>> {
        fun zikr(bn: String, en: String, ar: String, pron: String, mBn: String, mEn: String) =
            PmDua("morning", bn, en, ar, pron, mBn, mEn, "")
        return mapOf(
            "morning.kursi" to listOf(azkarDua("kursi")),
            "morning.ikhlas" to listOf(azkarDua("ikhlas")),
            "morning.falaq" to listOf(azkarDua("falaq")),
            "morning.nas" to listOf(azkarDua("nas")),
            "morning.sayyid" to listOf(azkarDua("sayyid")),
            "morning.bika" to listOf(PmData.DUAS.first { it.cat == "morning" && it.ar.startsWith("اللَّهُمَّ بِكَ أَصْبَحْنَا") }),
            "morning.raditu" to listOf(azkarDua("raditu")),
            "morning.bismillah" to listOf(azkarDua("bismillah")),
            "morning.mulk" to listOf(PmDua("morning", "সকালের দুআ", "Morning supplication",
                "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                "আসবাহনা ওয়া আসবাহাল মুলকু লিল্লাহি, ওয়াল হামদু লিল্লাহ, লা ইলাহা ইল্লাল্লাহু ওয়াহদাহু লা শারীকা লাহু, লাহুল মুলকু ওয়া লাহুল হামদু ওয়া হুওয়া আলা কুল্লি শাইয়িন কাদীর।",
                "আমরা সকালে উপনীত হলাম এবং সমগ্র রাজত্বও আল্লাহর জন্য সকালে উপনীত হলো। সকল প্রশংসা আল্লাহর। আল্লাহ ছাড়া কোনো ইলাহ নেই, তিনি একক, তাঁর কোনো শরিক নেই। রাজত্ব ও প্রশংসা তাঁরই, আর তিনি সবকিছুর ওপর ক্ষমতাবান।",
                "We have reached the morning and the dominion has reached the morning for Allah. All praise is for Allah. None has the right to be worshipped but Allah alone, without partner. His is the dominion and His is the praise, and He is over all things capable.",
                "Sahih Muslim 2723")),
            "morning.afiyah" to listOf(PmDua("morning", "ক্ষমা ও নিরাপত্তার দোয়া", "Dua for pardon and well-being",
                "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ",
                "আল্লাহুম্মা ইন্নী আসআলুকাল আফওয়া ওয়াল আফিয়াতা ফিদ দুনইয়া ওয়াল আখিরাহ।",
                "হে আল্লাহ! আমি দুনিয়া ও আখিরাতে আপনার কাছে ক্ষমা ও নিরাপত্তা চাই।",
                "O Allah, I ask You for pardon and well-being in this world and the Hereafter.",
                "Sunan Abi Dawud 5074; Sunan Ibn Majah 3871")),
            "morning.tasbih" to listOf(
                zikr("সুবহানাল্লাহ — ১০০ বার", "SubhanAllah — 100", "سُبْحَانَ اللَّهِ", "সুবহানাল্লাহ।", "আল্লাহ পবিত্র।", "Glory be to Allah."),
                zikr("আলহামদুলিল্লাহ — ১০০ বার", "Alhamdulillah — 100", "الْحَمْدُ لِلَّهِ", "আলহামদুলিল্লাহ।", "সকল প্রশংসা আল্লাহর।", "All praise is for Allah."),
                zikr("লা ইলাহা ইল্লাল্লাহ — ১০০ বার", "La ilaha illallah — 100", "لَا إِلَهَ إِلَّا اللَّهُ", "লা ইলাহা ইল্লাল্লাহ।", "আল্লাহ ছাড়া কোনো ইলাহ নেই।", "There is no deity but Allah."),
                zikr("আল্লাহু আকবার — ১০০ বার", "Allahu Akbar — 100", "اللَّهُ أَكْبَرُ", "আল্লাহু আকবার।", "আল্লাহ সর্বশ্রেষ্ঠ।", "Allah is the Greatest."),
                zikr("আস্তাগফিরুল্লাহ — ১০০ বার", "Astaghfirullah — 100", "أَسْتَغْفِرُ اللَّهَ", "আস্তাগফিরুল্লাহ।", "আমি আল্লাহর কাছে ক্ষমা চাই।", "I seek forgiveness from Allah."),
                zikr("দরুদ শরিফ — ১০ বার", "Durood — 10", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", "আল্লাহুম্মা সাল্লি ওয়া সাল্লিম আলা নাবিইয়্যিনা মুহাম্মাদ।", "হে আল্লাহ! আমাদের নবী মুহাম্মাদ ﷺ-এর ওপর রহমত ও শান্তি বর্ষণ করুন।", "O Allah, send blessings and peace upon our Prophet Muhammad.")),
            "morning.dua" to listOf(PmDua("morning", "কল্যাণ, হালাল রিজিক ও কবুলযোগ্য আমলের দোয়া", "Dua for beneficial knowledge, good provision and accepted deeds",
                "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
                "আল্লাহুম্মা ইন্নী আসআলুকা ইলমান নাফিআন, ওয়া রিযকান তাইয়্যিবান, ওয়া আমালান মুতাকাব্বালা।",
                "হে আল্লাহ! আমি আপনার কাছে উপকারী জ্ঞান, হালাল রিজিক ও কবুলযোগ্য আমল চাই।",
                "O Allah, I ask You for beneficial knowledge, good provision and accepted deeds.",
                "Sunan Ibn Majah 925"))
        )
    }

    private fun dhuhrDuas(): Map<String, List<PmDua>> {
        val f = fajrDuas()
        fun counted(id: String, label: String) = f.getValue(id).map {
            PmDua(it.cat, label, label, it.ar, it.pron, it.mBn, it.mEn, it.ref)
        }
        return mapOf(
            "dhuhr.wudu" to listOf(duaOf("wudu", "অজুর শুরুতে"), duaOf("wudu", "অজুর শেষে")),
            "dhuhr.istighfar" to f.getValue("fajr.istighfar"),
            "dhuhr.salam" to f.getValue("fajr.salam"),
            "dhuhr.kursi" to f.getValue("fajr.kursi"),
            "dhuhr.fatimi" to counted("fajr.subhan", "সুবহানাল্লাহ — ৩৩ বার") +
                counted("fajr.hamd", "আলহামদুলিল্লাহ — ৩৩ বার") +
                counted("fajr.akbar", "আল্লাহু আকবার — ৩৪ বার"),
            "dhuhr.lunch" to listOf(
                PmData.DUAS.first { it.cat == "beat" && it.tBn == "খাওয়া শুরুর দুআ" },
                PmData.DUAS.first { it.cat == "aeat" && it.tBn == "খাওয়ার পরের দুআ" })
        )
    }

    private fun asrDuas(): Map<String, List<PmDua>> {
        val f = fajrDuas()
        fun counted(id: String, label: String) = f.getValue(id).map {
            PmDua(it.cat, label, label, it.ar, it.pron, it.mBn, it.mEn, it.ref)
        }
        return mapOf(
            "asr.wudu" to listOf(duaOf("wudu", "অজুর শুরুতে"), duaOf("wudu", "অজুর শেষে")),
            "asr.istighfar" to f.getValue("fajr.istighfar"),
            "asr.salam" to f.getValue("fajr.salam"),
            "asr.kursi" to f.getValue("fajr.kursi"),
            "asr.fatimi" to counted("fajr.subhan", "সুবহানাল্লাহ — ৩৩ বার") +
                counted("fajr.hamd", "আলহামদুলিল্লাহ — ৩৩ বার") +
                counted("fajr.akbar", "আল্লাহু আকবার — ৩৪ বার"),
            "asr.evening" to listOf(
                azkarDua("kursi"), azkarDua("ikhlas"), azkarDua("falaq"), azkarDua("nas"),
                azkarDua("sayyid"), azkarDua("bismillah"), azkarDua("raditu"),
                PmData.DUAS.first { it.cat == "evening" && it.ar.startsWith("اللَّهُمَّ بِكَ أَمْسَيْنَا") },
                PmDua("evening", "সন্ধ্যার দুআ", "Evening supplication",
                    "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                    "আমসাইনা ওয়া আমসাল মুলকু লিল্লাহি, ওয়াল হামদু লিল্লাহ, লা ইলাহা ইল্লাল্লাহু ওয়াহদাহু লা শারীকা লাহু, লাহুল মুলকু ওয়া লাহুল হামদু ওয়া হুওয়া আলা কুল্লি শাইয়িন কাদীর।",
                    "আমরা সন্ধ্যায় উপনীত হলাম এবং সমগ্র রাজত্বও আল্লাহর জন্য সন্ধ্যায় উপনীত হলো। সকল প্রশংসা আল্লাহর। আল্লাহ ছাড়া কোনো ইলাহ নেই, তিনি একক, তাঁর কোনো শরিক নেই। রাজত্ব ও প্রশংসা তাঁরই, আর তিনি সবকিছুর ওপর ক্ষমতাবান।",
                    "We have reached the evening and the dominion has reached the evening for Allah. All praise is for Allah. None has the right to be worshipped but Allah alone, without partner. His is the dominion and His is the praise, and He is over all things capable.",
                    "Sahih Muslim 2723"))
        )
    }

    private fun d(cat: String, bn: String, en: String, ar: String, pron: String, mBn: String, mEn: String, ref: String) =
        PmDua(cat, bn, en, ar, pron, mBn, mEn, ref)

    private fun counted(f: Map<String, List<PmDua>>) =
        f.getValue("fajr.subhan").map { PmDua(it.cat, "সুবহানাল্লাহ — ৩৩ বার", "SubhanAllah — 33", it.ar, it.pron, it.mBn, it.mEn, it.ref) } +
        f.getValue("fajr.hamd").map { PmDua(it.cat, "আলহামদুলিল্লাহ — ৩৩ বার", "Alhamdulillah — 33", it.ar, it.pron, it.mBn, it.mEn, it.ref) } +
        f.getValue("fajr.akbar").map { PmDua(it.cat, "আল্লাহু আকবার — ৩৪ বার", "Allahu Akbar — 34", it.ar, it.pron, it.mBn, it.mEn, it.ref) }

    private fun wuduDuas() = listOf(duaOf("wudu", "অজুর শুরুতে"), duaOf("wudu", "অজুর শেষে"))

    private fun familyDuas() = listOf(
        d("family", "পরিবারের জন্য দোয়া", "Dua for family",
            "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
            "রাব্বানা হাব লানা মিন আযওয়াজিনা ওয়া যুররিয়্যাতিনা কুররাতা আ'ইউনিঁও ওয়াজ'আলনা লিলমুত্তাকীনা ইমামা।",
            "হে আমাদের রব! আমাদের স্ত্রী ও সন্তানদের মাধ্যমে আমাদের চোখ জুড়িয়ে দিন এবং আমাদের মুত্তাকীদের নেতা বানিয়ে দিন।",
            "Our Lord, grant us from our spouses and offspring comfort to our eyes and make us leaders of the righteous.", "Quran 25:74"),
        d("family", "দুনিয়া ও আখিরাতের কল্যাণের দোয়া", "Dua for good in both worlds",
            "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            "রাব্বানা আতিনা ফিদ দুনইয়া হাসানাতাঁও ওয়া ফিল আখিরাতি হাসানাতাঁও ওয়া কিনা আযাবান নার।",
            "হে আমাদের রব! আমাদের দুনিয়াতে কল্যাণ দিন, আখিরাতেও কল্যাণ দিন এবং আগুনের শাস্তি থেকে রক্ষা করুন।",
            "Our Lord, give us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.", "Quran 2:201; Sahih al-Bukhari 4522"),
        d("family", "পিতা-মাতা ও মুমিনদের জন্য ক্ষমার দোয়া", "Forgiveness for parents and believers",
            "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
            "রাব্বানাগফির লী ওয়া লিওয়ালিদাইয়া ওয়া লিলমু'মিনীনা ইয়াওমা ইয়াকূমুল হিসাব।",
            "হে আমাদের রব! হিসাবের দিন আমাকে, আমার পিতা-মাতাকে এবং মুমিনদেরকে ক্ষমা করুন।",
            "Our Lord, forgive me, my parents and the believers on the Day the account is established.", "Quran 14:41"))

    private fun afterPrayerDuas(prefix: String): Map<String, List<PmDua>> {
        val f = fajrDuas()
        return mapOf(
            "$prefix.wudu" to wuduDuas(),
            "$prefix.istighfar" to f.getValue("fajr.istighfar"),
            "$prefix.salam" to f.getValue("fajr.salam"),
            "$prefix.kursi" to f.getValue("fajr.kursi"),
            "$prefix.fatimi" to counted(f),
            "$prefix.dua" to familyDuas()
        )
    }

    private fun maghribDuas(): Map<String, List<PmDua>> = afterPrayerDuas("maghrib") + mapOf(
        "maghrib.doors" to listOf(d("maghrib", "দরজা বন্ধ করার সময়", "When closing doors",
            "بِسْمِ اللَّهِ", "বিসমিল্লাহ।", "আল্লাহর নামে।", "In the name of Allah.", "Sahih al-Bukhari 3280"))
    )

    private fun ishaDuas(): Map<String, List<PmDua>> = afterPrayerDuas("isha") + mapOf(
        "sunnahp.witr" to listOf(d("isha", "দোয়া কুনুত", "Dua Qunut",
            "اللَّهُمَّ إِنَّا نَسْتَعِينُكَ وَنَسْتَغْفِرُكَ وَنُؤْمِنُ بِكَ وَنَتَوَكَّلُ عَلَيْكَ وَنُثْنِي عَلَيْكَ الْخَيْرَ، وَنَشْكُرُكَ وَلَا نَكْفُرُكَ، وَنَخْلَعُ وَنَتْرُكُ مَنْ يَفْجُرُكَ. اللَّهُمَّ إِيَّاكَ نَعْبُدُ، وَلَكَ نُصَلِّي وَنَسْجُدُ، وَإِلَيْكَ نَسْعَى وَنَحْفِدُ، وَنَرْجُو رَحْمَتَكَ وَنَخْشَى عَذَابَكَ، إِنَّ عَذَابَكَ بِالْكُفَّارِ مُلْحِقٌ",
            "আল্লাহুম্মা ইন্না নাস্তাঈনুকা ওয়া নাস্তাগফিরুকা ওয়া নুমিনু বিকা ওয়া নাতাওয়াক্কালু আলাইকা ওয়া নুসনী আলাইকাল খাইর; ওয়া নাশকুরুকা ওয়া লা নাকফুরুকা ওয়া নাখলাউ ওয়া নাতরুকু মাই ইয়াফজুরুক। আল্লাহুম্মা ইইয়্যাকা নাবুদু ওয়া লাকা নুসাল্লী ওয়া নাসজুদু ওয়া ইলাইকা নাসআ ওয়া নাহফিদু ওয়া নারজু রাহমাতাকা ওয়া নাখশা আযাবাকা, ইন্না আযাবাকা বিলকুফফারি মুলহিক।",
            "হে আল্লাহ! আমরা আপনার কাছে সাহায্য চাই, ক্ষমা চাই, আপনার প্রতি ঈমান আনি, আপনার ওপর ভরসা করি এবং উত্তমভাবে আপনার প্রশংসা করি। আমরা আপনার কৃতজ্ঞতা প্রকাশ করি, অকৃতজ্ঞ হই না; যে আপনার অবাধ্য হয় তাকে ত্যাগ করি ও পরিহার করি। হে আল্লাহ! আমরা আপনারই ইবাদত করি, আপনারই জন্য নামাজ পড়ি ও সিজদা করি, আপনার দিকেই ছুটে যাই ও দ্রুত অগ্রসর হই; আপনার রহমতের আশা করি ও আপনার শাস্তিকে ভয় করি। নিশ্চয়ই আপনার শাস্তি কাফিরদের ওপর পতিত হবে।",
            "O Allah, we seek Your help and forgiveness, believe in You, rely on You and praise You with all good. We thank You and are not ungrateful; we cast off and forsake whoever disobeys You. O Allah, You alone we worship; to You we pray and prostrate; to You we hasten and strive; we hope for Your mercy and fear Your punishment. Indeed Your punishment will overtake the disbelievers.",
            "Musannaf Ibn Abi Shaybah (Hanafi practice)")),
        "isha.dinner" to listOf(
            PmData.DUAS.first { it.cat == "beat" && it.tBn == "খাওয়া শুরুর দুআ" },
            PmData.DUAS.first { it.cat == "aeat" && it.tBn == "খাওয়ার পরের দুআ" })
    )

    private fun sleepDuas(): Map<String, List<PmDua>> {
        val f = fajrDuas()
        fun az(id: String) = azkarDua(id)
        return mapOf(
            "tawbah.done" to listOf(az("sayyid")),
            "sleep.wudu" to wuduDuas(),
            "sleep.dust" to listOf(d("sleep", "বিছানায় শোয়ার সময়", "When lying on the bed",
                "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ",
                "বিসমিকা রাব্বী ওয়াদাতু জানবী ওয়া বিকা আরফাউহু, ফাইন আমসাকতা নাফসী ফারহামহা, ওয়া ইন আরসালতাহা ফাহফাযহা বিমা তাহফাযু বিহী ইবাদাকাস সালিহীন।",
                "হে আমার রব! আপনার নামে আমি পার্শ্ব রাখলাম এবং আপনার নামেই তা উঠাব। যদি আপনি আমার প্রাণ রেখে দেন, তাহলে তার প্রতি দয়া করুন; আর যদি ছেড়ে দেন, তাহলে তাকে হেফাজত করুন, যেভাবে আপনার নেককার বান্দাদের হেফাজত করেন।",
                "My Lord, in Your name I lay down my side and by You I raise it. If You take my soul, have mercy on it; and if You release it, protect it as You protect Your righteous servants.",
                "Sahih al-Bukhari 6320")),
            "sleep.kursi" to listOf(az("kursi")),
            "sleep.baqarah" to listOf(d("sleep", "সূরা বাকারার শেষ দুই আয়াত", "Last two verses of Al-Baqarah",
                "آمَنَ الرَّسُولُ بِمَا أُنْزِلَ إِلَيْهِ مِنْ رَبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِنْ رُسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ﴿٢٨٥﴾ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِنْ نَسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِنْ قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنْتَ مَوْلَانَا فَانْصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ ﴿٢٨٦﴾",
                "আমানার রাসূলু বিমা উনযিলা ইলাইহি মির রাব্বিহী ওয়াল মুমিনূন; কুল্লুন আমানা বিল্লাহি ওয়া মালাইকাতিহী ওয়া কুতুবিহী ওয়া রুসুলিহ; লা নুফাররিকু বাইনা আহাদিম মির রুসুলিহ; ওয়া কালূ সামিনা ওয়া আতানা গুফরানাকা রাব্বানা ওয়া ইলাইকাল মাসীর। লা ইউকাল্লিফুল্লাহু নাফসান ইল্লা উসআহা; লাহা মা কাসাবাত ওয়া আলাইহা মাকতাসাবাত; রাব্বানা লা তুআখিযনা ইন নাসীনা আও আখতানা; রাব্বানা ওয়া লা তাহমিল আলাইনা ইসরান কামা হামালতাহূ আলাল্লাযীনা মিন কাবলিনা; রাব্বানা ওয়া লা তুহাম্মিলনা মা লা তাকাতা লানা বিহ; ওয়াফু আন্না ওয়াগফির লানা ওয়ারহামনা; আনতা মাওলানা ফানসুরনা আলাল কাওমিল কাফিরীন।",
                "রাসূল তাঁর রবের পক্ষ থেকে তাঁর প্রতি যা নাযিল হয়েছে তাতে ঈমান এনেছেন, মুমিনরাও। সবাই ঈমান এনেছে আল্লাহ, তাঁর ফেরেশতা, কিতাব ও রাসূলদের প্রতি। (তারা বলে) আমরা তাঁর রাসূলদের মধ্যে কোনো পার্থক্য করি না। তারা বলে, আমরা শুনলাম ও মেনে নিলাম; হে আমাদের রব, আপনার ক্ষমা চাই, আর আপনার কাছেই ফিরে যেতে হবে। আল্লাহ কাউকে তার সাধ্যের বাইরে দায়িত্ব দেন না। সে যা অর্জন করেছে তা তারই, আর যা করেছে তার দায়ও তারই। হে আমাদের রব, আমরা ভুলে গেলে বা ভুল করলে আমাদের পাকড়াও করবেন না। হে আমাদের রব, আমাদের পূর্ববর্তীদের ওপর যেমন বোঝা চাপিয়েছিলেন, তেমন বোঝা আমাদের ওপর চাপাবেন না। হে আমাদের রব, যা বহনের সামর্থ্য আমাদের নেই তা আমাদের ওপর চাপাবেন না। আমাদের মার্জনা করুন, ক্ষমা করুন ও দয়া করুন। আপনিই আমাদের অভিভাবক; অতএব কাফির সম্প্রদায়ের বিরুদ্ধে আমাদের সাহায্য করুন।",
                "The Messenger believes in what was revealed to him from his Lord, and so do the believers. All believe in Allah, His angels, His books and His messengers. We make no distinction between any of His messengers. They say: we hear and we obey; Your forgiveness, our Lord, and to You is the destination. Allah does not burden a soul beyond its capacity. It will have what it earned and bear what it earned. Our Lord, do not punish us if we forget or err. Our Lord, do not lay on us a burden like that which You laid on those before us. Our Lord, do not burden us with what we cannot bear. Pardon us, forgive us and have mercy on us. You are our Protector, so help us against the disbelieving people.",
                "Quran 2:285-286; Sahih al-Bukhari 5009")),
            "sleep.quls" to listOf(az("ikhlas"), az("falaq"), az("nas")),
            "sleep.tasbih" to counted(f),
            "sleep.dua" to listOf(PmData.DUAS.first { it.cat == "bsleep" }),
            "sleep.longdua" to listOf(d("sleep", "দীর্ঘ ঘুমের দোয়া", "Longer sleeping dua",
                "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ",
                "আল্লাহুম্মা আসলামতু নাফসি ইলাইকা, ওয়া ফাওওয়াদতু আমরি ইলাইকা, ওয়া ওয়াজ্জাহতু ওয়াজহি ইলাইকা, ওয়া আলজা'তু জাহরি ইলাইকা, রাগবাতাও ওয়া রাহবাতাং ইলাইকা, লা মালজা'আ ওয়া লা মানজা মিংকা ইল্লা ইলাইকা, আমানতু বিকিতাবিকাল্লাজি আনযালতা, ওয়া বিনাবিয়্যিকাল্লাজি আরসালতা।",
                "হে আল্লাহ! আমি নিজেকে আপনার কাছে সমর্পণ করলাম, আমার সব বিষয় আপনার কাছে ন্যস্ত করলাম, আমার মুখ আপনার দিকে ফেরালাম এবং আপনার ওপর ভরসা করে পিঠ আপনার আশ্রয়ে সঁপে দিলাম, আপনার প্রতি আশা ও ভয় নিয়ে। আপনার (পাকড়াও) থেকে আপনার কাছে ছাড়া কোনো আশ্রয় ও মুক্তির উপায় নেই। আপনি যে কিতাব নাযিল করেছেন তাতে এবং যে নবীকে পাঠিয়েছেন তাঁর প্রতি আমি ঈমান এনেছি।",
                "O Allah, I submit myself to You, entrust my affairs to You, turn my face to You and lay my back to You, out of hope and fear of You. There is no refuge or escape from You except to You. I believe in Your Book which You revealed and Your Prophet whom You sent.",
                "Sahih al-Bukhari 6311"))
        )
    }

    private fun duaOf(cat: String, bn: String): PmDua = PmData.DUAS.first { it.cat == cat && it.tBn == bn }

    private fun wakeDuas(): Map<String, List<PmDua>> = mapOf(
        "wake.dua" to listOf(duaOf("wake", "ঘুম থেকে ওঠার দুআ")),
        "wake.toiletin" to listOf(duaOf("toilet", "টয়লেটে প্রবেশের দোয়া")),
        "wake.toiletout" to listOf(duaOf("toilet", "টয়লেট থেকে বের হওয়ার দোয়া")),
        "wake.wudu" to listOf(duaOf("wudu", "অজুর শুরুতে"), duaOf("wudu", "অজুর শেষে"))
    )

    private fun wakePage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "সুন্নাহ অনুযায়ী দিনের শুরু", "Start the day the Sunnah way"), doneOf(c, WAKE_TASKS), WAKE_TASKS.size))
        root.addView(routineCard(c, null, WAKE_TASKS, rebuild, wakeDuas()))
        return root
    }

    private fun fajrPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val all = FAJR_SALAH + FAJR_AFTER
        root.addView(summaryCard(c, PmUi.tr(c, "আজকের ফজরের আমল", "Today's Fajr practices"), doneOf(c, all), all.size))
        root.addView(routineCard(c, PmUi.tr(c, "ফজরের নামাজ", "Fajr prayer"), FAJR_SALAH, rebuild))
        root.addView(routineCard(c, PmUi.tr(c, "নামাজ-পরবর্তী আমল", "After the prayer"), FAJR_AFTER, rebuild, fajrDuas()))
        return root
    }

    private fun tasksPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val d = PmStore.doneSet(c)
        root.addView(summaryCard(c, PmUi.tr(c, "আজকের অগ্রগতি", "Today's progress"), PmProgress.doneCount(c), PmProgress.total()))
        root.addView(PmUi.note(c, PmUi.tr(c,
            "ফরজ, সুন্নাহ ও নফল আলাদা চিহ্নে দেখানো হয়েছে। 'ঐচ্ছিক' চিহ্নিত আমল শতকরা হিসাবে ধরা হয় না। ডানদিকের ঘণ্টায় চেপে যেকোনো আমলের রিমাইন্ডার চালু করুন।",
            "Fard, Sunnah and Nafl are marked separately. Items marked 'Optional' are not counted in the percentage. Tap the bell on any item to set a reminder.")))
        PmSlot.values().forEach { s ->
            val list = PmContent.inSlot(s)
            if (list.isEmpty()) return@forEach
            val counted = list.filter { it.counted }
            val card = PmUi.card(c, 14)
            val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val t = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            t.addView(PmUi.tv(c, PmUi.tr(c, s.bn, s.en), 16f, PmUi.TXT, true))
            t.addView(PmUi.tv(c, PmUi.tr(c, s.subBn, s.subEn), 12f, PmUi.TXT2))
            head.addView(t, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            head.addView(PmUi.chip(c, PmUi.dg(c, "${counted.count { d.contains(it.id) }}/${counted.size}"), PmUi.GREEN, true))
            card.addView(head)
            list.forEachIndexed { i, it ->
                if (i > 0) card.addView(PmUi.divider(c))
                val row = PmUi.checkRow(c, it, d.contains(it.id)) { v -> toggle(c, it.id, v, rebuild) }
                row.addView(PmPages.taskBell(a, it, rebuild))
                card.addView(row)
            }
            if (s == PmSlot.SLEEP) card.addView(PmUi.outlineButton(c, PmUi.tr(c, "নৈশ তাওবাহ খুলুন", "Open Nightly Tawbah")) { open(a, TAWBAH) })
            root.addView(card)
        }
        root.addView(PmUi.note(c, PmUi.tr(c, "প্রতিদিন নতুন তালিকা শুরু হয়; আগের দিনের হিসাব সংরক্ষিত থাকে।", "A fresh list starts every day; previous days stay saved.")))
        root.addView(PmUi.outlineButton(c, PmUi.tr(c, "রুটিনের রিমাইন্ডার সেট করুন", "Set routine reminders")) { open(a, REMIND) })
        return root
    }

    private fun listPage(a: Activity, rebuild: () -> Unit, group: String, intro: String): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val d = PmStore.doneSet(c)
        val list = PmContent.inGroup(group)
        root.addView(summaryCard(c, PmUi.tr(c, "আজকের সুন্নাহ আমল", "Today's Sunnah practices"), list.count { d.contains(it.id) }, list.size))
        root.addView(PmUi.note(c, intro))
        val card = PmUi.card(c, 12)
        list.forEachIndexed { i, it ->
            if (i > 0) card.addView(PmUi.divider(c))
            card.addView(PmUi.checkRow(c, it, d.contains(it.id)) { v -> toggle(c, it.id, v, rebuild) })
        }
        root.addView(card)
        return root
    }

    private fun tazkiyahPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val d = PmStore.doneSet(c)
        val list = PmContent.inGroup("tazkiyah")
        root.addView(summaryCard(c, PmUi.tr(c, "আজকের আত্মশুদ্ধি", "Today's self-purification"), list.count { d.contains(it.id) }, list.size))
        root.addView(PmUi.note(c, PmUi.tr(c,
            "যেটা আজ পেরেছেন সেটায় টিক দিন। না পারলে হতাশ হবেন না, কাল আবার চেষ্টা করুন ও আল্লাহর কাছে ক্ষমা চান।",
            "Tick what you managed today. If you fell short, don't lose heart — try again tomorrow and ask Allah for forgiveness.")))
        val card = PmUi.card(c, 12)
        list.forEachIndexed { i, it ->
            if (i > 0) card.addView(PmUi.divider(c))
            card.addView(PmUi.checkRow(c, it, d.contains(it.id)) { v -> toggle(c, it.id, v, rebuild) })
        }
        root.addView(card)

        // দৈনিক আত্মমূল্যায়ন
        val sc = PmUi.card(c, 12)
        sc.addView(PmUi.tv(c, PmUi.tr(c, "দৈনিক আত্মমূল্যায়ন", "Daily self-assessment"), 15.5f, PmUi.TXT, true))
        sc.addView(PmUi.tv(c, PmUi.tr(c, "আজ নিজের আচরণ নিয়ে আপনি কতটা সন্তুষ্ট? (শুধু আপনার নিজের জন্য)", "How satisfied are you with your conduct today? (only for yourself)"), 12.5f, PmUi.TXT2))
        val cur = PmStore.rating(c)
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 10), 0, 0) }
        for (n in 1..5) {
            val sel = n == cur
            row.addView(PmUi.tv(c, PmUi.dg(c, "$n"), 16f, if (sel) PmUi.ON_GREEN else PmUi.TXT, true).apply {
                gravity = Gravity.CENTER
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = PmUi.dp(c, 14).toFloat()
                    if (sel) setColor(PmUi.GREEN) else { setColor(android.graphics.Color.TRANSPARENT); setStroke(PmUi.dp(c, 1), PmUi.BORDER) }
                }
                setPadding(0, PmUi.dp(c, 11), 0, PmUi.dp(c, 11))
                setOnClickListener { PmStore.setRating(c, if (sel) 0 else n); rebuild() }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (n > 1) marginStart = PmUi.dp(c, 6) })
        }
        sc.addView(row)
        sc.addView(PmUi.tv(c, PmUi.tr(c, "১ = আরও চেষ্টা দরকার    ৫ = আলহামদুলিল্লাহ, ভালো কেটেছে", "1 = need more effort    5 = Alhamdulillah, a good day"), 11.5f, PmUi.TXT2).apply { setPadding(0, PmUi.dp(c, 6), 0, 0) })
        root.addView(sc)
        root.addView(PmUi.outlineButton(c, PmUi.tr(c, "নৈশ তাওবাহ খুলুন", "Open Nightly Tawbah")) { open(a, TAWBAH) })
        return root
    }

    // ===================== সালাত ট্র্যাকার =====================
    private fun prayerTime(c: Context, i: Int): String = try {
        val t = Reminders.timesFor(c, 0)[Reminders.PRAYER_IDX[i]]
        if (t < 0) "--:--" else {
            val cal = Calendar.getInstance(Reminders.tzOf(JPrefs.place(c).tz)).apply { timeInMillis = t }
            val h = cal[Calendar.HOUR_OF_DAY] + cal[Calendar.MINUTE] / 60.0
            PrayerCalc.hm12(h, PmUi.bn(c)) + " " + PrayerCalc.ampm(h)
        }
    } catch (e: Throwable) { "--:--" }

    private fun salahPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val d = PmStore.doneSet(c)
        val fard = PmContent.FARD_SALAH
        root.addView(summaryCard(c, PmUi.tr(c, "আজকের ফরজ সালাত", "Today's obligatory prayers"), PmProgress.salah(c), 5))

        val card = PmUi.card(c, 12)
        fard.forEachIndexed { i, it ->
            if (i > 0) card.addView(PmUi.divider(c))
            val row = PmUi.checkRow(c, it, d.contains(it.id), showKind = true, showRef = false) { v -> toggle(c, it.id, v, rebuild) }
            row.addView(PmUi.tv(c, prayerTime(c, i), 13f, PmUi.GOLD, true).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = PmUi.dp(c, 8); topMargin = PmUi.dp(c, 2) })
            card.addView(row)
        }
        root.addView(card)

        // সাপ্তাহিক চার্ট ও পরিসংখ্যান
        val st = PmUi.card(c, 12)
        st.addView(PmUi.tv(c, PmUi.tr(c, "পরিসংখ্যান", "Statistics"), 15.5f, PmUi.TXT, true))
        val labels = ArrayList<String>(); val fr = ArrayList<Float>()
        for (off in 6 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -off) }
            labels.add((if (PmUi.bn(c)) DAYS_SHORT_BN else DAYS_SHORT_EN)[cal[Calendar.DAY_OF_WEEK] - 1])
            fr.add(PmProgress.salah(c, PmStore.key(-off)) / 5f)
        }
        st.addView(PmUi.barChart(c, labels, fr))
        val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 12), 0, 0) }
        fun cell(v: String, l: String) = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(PmUi.tv(c, PmUi.dg(c, v), 18f, PmUi.GREEN, true).apply { gravity = Gravity.CENTER })
            addView(PmUi.tv(c, l, 11.5f, PmUi.TXT2).apply { gravity = Gravity.CENTER })
        }
        line.addView(cell("${PmProgress.salah(c) * 100 / 5}%", PmUi.tr(c, "আজ", "Today")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        line.addView(cell("${PmProgress.salahAvg(c, 7)}%", PmUi.tr(c, "সাপ্তাহিক", "Weekly")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        line.addView(cell("${PmProgress.salahAvg(c, 30)}%", PmUi.tr(c, "মাসিক", "Monthly")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        st.addView(line)
        root.addView(st)

        // সুন্নাত ও নফল নামাজ (আলাদা)
        val sn = PmUi.card(c, 12)
        val rawatib = PmContent.inGroup("rawatib")
        sn.addView(PmUi.tv(c, PmUi.tr(c, "সুন্নাত ও নফল নামাজ", "Sunnah & Nafl prayers"), 15.5f, PmUi.TXT, true))
        sn.addView(PmUi.tv(c, PmUi.tr(c, "এগুলো আলাদাভাবে ট্র্যাক হয়; ফরজ হিসাবে ধরা হয় না।", "Tracked separately; never counted as obligatory."), 12f, PmUi.TXT2))
        rawatib.forEachIndexed { i, it ->
            sn.addView(PmUi.divider(c).apply { (layoutParams as LinearLayout.LayoutParams).topMargin = if (i == 0) PmUi.dp(c, 8) else 0 })
            sn.addView(PmUi.checkRow(c, it, d.contains(it.id)) { v -> toggle(c, it.id, v, rebuild) })
        }
        root.addView(sn)

        // রিমাইন্ডার: বিদ্যমান নামাজের সময়সূচি পেজ
        val rm = PmUi.card(c, 12)
        rm.addView(PmUi.menuRow(c, "bell", PmUi.tr(c, "নামাজের রিমাইন্ডার ও আযান", "Prayer reminders & adhan"), PmUi.tr(c, "ওয়াক্ত অনুযায়ী নোটিফিকেশন চালু/বন্ধ করুন", "Turn prayer notifications on or off")) {
            Session.keep = true
            try { a.startActivity(Intent(a, MoreActivity::class.java).putExtra(MoreActivity.EXTRA, MoreActivity.PRAYER)) } catch (e: Exception) { Session.keep = false }
        })
        root.addView(rm)
        return root
    }

    fun toast(c: Context, s: String) = Toast.makeText(c, s, Toast.LENGTH_SHORT).show()
}
