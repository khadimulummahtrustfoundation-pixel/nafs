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
        ASR -> PmUi.tr(c, "আসর", "Asr")
        MAGHRIB -> PmUi.tr(c, "মাগরিব", "Maghrib")
        ISHA -> PmUi.tr(c, "এশা", "Isha")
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
        QURAN -> PmUi.tr(c, "কুরআন ট্র্যাকার", "Quran Tracker")
        KNOW -> PmUi.tr(c, "ইসলামী জ্ঞান", "Islamic Knowledge")
        CHALLENGE -> PmUi.tr(c, "দৈনিক চ্যালেঞ্জ", "Daily Challenge")
        REPORT -> PmUi.tr(c, "দৈনিক, সাপ্তাহিক ও মাসিক রিপোর্ট", "Daily, Weekly & Monthly Report")
        AMALNAMA -> PmUi.tr(c, "আমলনামা", "Deed Record")
        REMIND -> PmUi.tr(c, "রিমাইন্ডার ও নোটিফিকেশন", "Reminders & Notifications")
        else -> "Practicing Muslim"
    }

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
        PmProgress.sync(c)
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

        // বড় রিং: আজকের অগ্রগতি
        val done = PmProgress.doneCount(c)
        val total = PmProgress.total()
        val pct = PmProgress.pct(c)
        val big = PmUi.card(c, 14)
        val ring = PmRing(c).apply { main = PmUi.dg(c, "$pct%"); sub = PmUi.tr(c, "আজকের অগ্রগতি", "Today's Progress"); strokeDp = 12f }
        big.addView(ring, LinearLayout.LayoutParams(PmUi.dp(c, 190), PmUi.dp(c, 190)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = PmUi.dp(c, 4) })
        ring.post { ring.animateTo(pct / 100f) }
        big.addView(PmUi.tv(c, PmUi.tr(c, "আজকের ইসলামিক অগ্রগতি", "Today's Islamic Progress"), 15f, PmUi.TXT, true)
            .apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, 8) })

        val stats = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        fun stat(v: String, l: String) = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(PmUi.tv(c, PmUi.dg(c, v), 17f, PmUi.GOLD, true).apply { gravity = Gravity.CENTER })
            addView(PmUi.tv(c, l, 11.5f, PmUi.TXT2).apply { gravity = Gravity.CENTER })
        }
        stats.addView(stat("$done / $total", PmUi.tr(c, "সম্পন্ন", "Completed")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        stats.addView(stat("${total - done}", PmUi.tr(c, "বাকি", "Remaining")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        stats.addView(stat("${PmProgress.avg(c, 7)}%", PmUi.tr(c, "সাপ্তাহিক গড়", "Weekly avg")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        stats.addView(stat("${PmProgress.avg(c, 30)}%", PmUi.tr(c, "মাসিক গড়", "Monthly avg")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        big.addView(stats, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, 12) })
        big.addView(PmUi.note(c, PmUi.tr(c, DISCLAIMER_BN, DISCLAIMER_EN), true))
        root.addView(big)

        // তিনটি ছোট রিং: সালাত / কুরআন / যিকির
        val trio = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        fun mini(frac: Float, main: String, label: String): LinearLayout = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(PmUi.dp(c, 6), PmUi.dp(c, 12), PmUi.dp(c, 6), PmUi.dp(c, 12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(PmUi.CARD); setStroke(PmUi.dp(c, 1), PmUi.BORDER); cornerRadius = PmUi.dp(c, 20).toFloat()
            }
            val r = PmRing(c).apply { this.main = main; strokeDp = 7f }
            addView(r, LinearLayout.LayoutParams(PmUi.dp(c, 78), PmUi.dp(c, 78)))
            r.post { r.animateTo(frac) }
            addView(PmUi.tv(c, label, 12f, PmUi.TXT2, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, 6) })
        }
        val sal = PmProgress.salah(c)
        val qp = PmStore.pages(c); val qt = PmStore.quranTarget(c)
        val dh = PmStore.dhikrTotal(c); val dt = PmStore.dhikrTarget(c)
        trio.addView(mini(sal / 5f, PmUi.dg(c, "$sal/5"), PmUi.tr(c, "সালাত", "Salah")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        trio.addView(mini(qp.toFloat() / qt, PmUi.dg(c, "$qp/$qt"), PmUi.tr(c, "কুরআন", "Quran")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 8); marginEnd = PmUi.dp(c, 8) })
        trio.addView(mini(dh.toFloat() / dt, PmUi.dg(c, if (dh >= 1000) "${dh / 1000}k" else "$dh"), PmUi.tr(c, "যিকির", "Dhikr")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(trio, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, 12) })

        // সকাল ও সন্ধ্যার আযকার রিং
        val duo = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        fun azCount(p: String) = PmData.AZKAR.count { PmStore.count(c, p + it.id) >= it.rep }
        val am = azCount("az.m."); val ae = azCount("az.e."); val an = PmData.AZKAR.size
        duo.addView(mini(am.toFloat() / an, PmUi.dg(c, "$am/$an"), PmUi.tr(c, "সকালের আযকার", "Morning Azkar")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = PmUi.dp(c, 6) })
        duo.addView(mini(ae.toFloat() / an, PmUi.dg(c, "$ae/$an"), PmUi.tr(c, "সন্ধ্যার আযকার", "Evening Azkar")), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 6) })
        root.addView(duo, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, 12) })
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

        // আজকের চ্যালেঞ্জ
        val chd = PmData.CHALLENGES[PmData.challengeToday()]
        val chDone = PmStore.isDone(c, "challenge.today")
        val chCard = PmUi.card(c, 12)
        chCard.addView(PmUi.chip(c, PmUi.tr(c, if (chDone) "আজকের চ্যালেঞ্জ ✓" else "আজকের ছোট চ্যালেঞ্জ", if (chDone) "Today's challenge ✓" else "Today's small challenge"), PmUi.GOLD, true))
        chCard.addView(PmUi.tv(c, PmUi.tr(c, chd.bn, chd.en), 15f, PmUi.TXT, true).apply { setPadding(0, PmUi.dp(c, 8), 0, 0) })
        chCard.setOnClickListener { open(a, CHALLENGE) }
        root.addView(chCard)

        // ৮ ক্যাটাগরি
        val cats = PmUi.card(c, 12)
        cats.addView(PmUi.tv(c, PmUi.tr(c, "ক্যাটাগরি অনুযায়ী", "By category"), 15.5f, PmUi.TXT, true))
        PmCat.values().forEach { k ->
            val (d, t) = PmProgress.cat(c, k)
            if (t == 0) return@forEach
            val row = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(0, PmUi.dp(c, 10), 0, 0) }
            val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            head.addView(PmUi.tv(c, PmUi.tr(c, k.bn, k.en), 13.5f, PmUi.TXT), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            head.addView(PmUi.tv(c, PmUi.dg(c, "$d/$t"), 13f, if (d == t) PmUi.GOLD else PmUi.GREEN, true))
            row.addView(head)
            row.addView(PmUi.bar(c, d.toFloat() / t))
            cats.addView(row)
        }
        root.addView(cats)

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
        menu.addView(dhuhrRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(asrRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(maghribRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(ishaRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(sleepRow(a))
        menu.addView(PmUi.divider(c))
        menu.addView(PmUi.menuRow(c, "sparkle", PmUi.tr(c, "সুন্নাহ জীবনযাপন", "Sunnah Lifestyle"), PmUi.tr(c, "দৈনন্দিন ১০টি সুন্নাহ", "Ten everyday Sunnah practices")) { open(a, SUNNAH) })
        menu.addView(PmUi.divider(c))
        menu.addView(PmUi.menuRow(c, "shield_check", PmUi.tr(c, "আত্মশুদ্ধি (তাযকিয়াহ)", "Self-Purification"), PmUi.tr(c, "চরিত্র গঠন ও আত্মসংযম", "Character and self-control")) { open(a, TAZKIYAH) })
        menu.addView(PmUi.divider(c))
        menu.addView(PmUi.menuRow(c, "drop", PmUi.tr(c, "নৈশ তাওবাহ", "Nightly Tawbah"), PmUi.tr(c, "ঘুমের আগে ক্ষমা প্রার্থনা ও আত্মসমালোচনা", "Forgiveness and reflection before sleep")) { open(a, TAWBAH) })
        root.addView(menu)

        val menu2 = PmUi.card(c, 12)
        menu2.addView(PmUi.menuRow(c, "sparkle", PmUi.tr(c, "দৈনিক যিকির ও তাসবিহ", "Dhikr & Tasbih"), PmUi.tr(c, "ডিজিটাল তাসবিহ, লক্ষ্য ও রেফারেন্স", "Digital tasbih, targets and references")) { open(a, DHIKR) })
        menu2.addView(PmUi.divider(c))
        menu2.addView(PmUi.menuRow(c, "book", PmUi.tr(c, "দুআ সংগ্রহ", "Dua Collection"), PmUi.tr(c, "২০টি ক্যাটাগরি, আরবি-উচ্চারণ-অর্থ-সূত্র", "20 categories with Arabic, transliteration, meaning, source")) { open(a, DUA) })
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

    private fun morningRow(a: Activity) = routineRow(a, "sparkle", PmUi.tr(a, "সকালের আমল", "Morning Practices"),
        PmUi.tr(a, "সকালবেলার দোয়া ও জিকির", "Morning duas and dhikr"), MORNING, MORNING_TASKS)

    private fun morningPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "সকালবেলার দোয়া ও জিকির", "Morning duas and dhikr"), doneOf(c, MORNING_TASKS), MORNING_TASKS.size))
        root.addView(routineCard(c, null, MORNING_TASKS, rebuild))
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

    private fun dhuhrRow(a: Activity) = routineRow(a, "moon", PmUi.tr(a, "যোহর", "Dhuhr"),
        PmUi.tr(a, "পবিত্রতা অর্জন, নামাজ ও দুপুরের খাবার", "Purification, prayer and lunch"), DHUHR, DHUHR_TASKS)

    private fun dhuhrPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "পবিত্রতা অর্জন, নামাজ ও দুপুরের খাবার", "Purification, prayer and lunch"), doneOf(c, DHUHR_TASKS), DHUHR_TASKS.size))
        root.addView(routineCard(c, null, DHUHR_TASKS, rebuild))
        return root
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

    private fun asrRow(a: Activity) = routineRow(a, "clock", PmUi.tr(a, "আসর", "Asr"),
        PmUi.tr(a, "আসরের নামাজ ও বিকেলের আমল", "Asr prayer and afternoon practices"), ASR, ASR_TASKS)

    private fun asrPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "আসরের নামাজ ও বিকেলের আমল", "Asr prayer and afternoon practices"), doneOf(c, ASR_TASKS), ASR_TASKS.size))
        root.addView(routineCard(c, null, ASR_TASKS, rebuild))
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
            "আওয়াবিনের নফল নামাজ আদায় করা (সম্ভব হলে):\n\nসময়: মাগরিবের ফরজ ও ২ রাকাত সুন্নত আদায়ের পর থেকে এশার ওয়াক্ত শুরু হওয়ার আগ পর্যন্ত।\n\nরাকাত: ২ রাকাত করে নফল নামাজ পড়া যায়। প্রচলিতভাবে ৬ রাকাত পড়া হয়।\n\nনিয়ম: সাধারণ নফল নামাজের মতো প্রতি ২ রাকাত শেষে সালাম ফিরিয়ে আদায় করা।\n\nনিয়ত: আল্লাহর সন্তুষ্টির জন্য ২ রাকাত নফল নামাজ আদায়ের নিয়ত করা।\n\nবিশেষ দ্রষ্টব্য: মাগরিবের পর ৬ রাকাতকে নির্দিষ্ট সুন্নত মনে করা যাবে না। এটি ঐচ্ছিক নফল ইবাদত।",
            "Pray the Awwabin nafl prayer (if possible):\n\nTime: after the Fard and 2 Sunnah of Maghrib, until Isha begins.\n\nRak'ah: pray nafl in sets of 2. It is commonly prayed as 6.\n\nMethod: like any nafl prayer, with salam after every 2 rak'ah.\n\nIntention: 2 rak'ah nafl for the pleasure of Allah.\n\nNote: 6 rak'ah after Maghrib should not be considered a specific Sunnah. It is optional nafl worship."),
        Triple("maghrib.istighfar", "নামাজ শেষে ৩ বার আস্তাগফিরুল্লাহ পড়া", "Say Astaghfirullah 3 times after prayer"),
        Triple("maghrib.salam", "আল্লাহুম্মা আনতাস সালাম দোয়া পড়া", "Recite Allahumma antas-salam"),
        Triple("maghrib.kursi", "আয়াতুল কুরসি ১ বার পাঠ করা", "Recite Ayatul Kursi once"),
        Triple("maghrib.fatimi",
            "তাসবিহে ফাতেমি পাঠ করা:\nসুবহানাল্লাহ — ৩৩ বার\nআলহামদুলিল্লাহ — ৩৩ বার\nআল্লাহু আকবার — ৩৪ বার",
            "Recite Tasbih Fatimi:\nSubhanAllah — 33\nAlhamdulillah — 33\nAllahu Akbar — 34"),
        Triple("maghrib.dua", "নিজের ও পরিবারের জন্য দোয়া করা", "Make dua for yourself and your family")
    )

    private fun maghribRow(a: Activity) = routineRow(a, "moon", PmUi.tr(a, "মাগরিব", "Maghrib"),
        PmUi.tr(a, "নামাজ, পরবর্তী জিকির", "Prayer and the dhikr after it"), MAGHRIB, MAGHRIB_TASKS)

    private fun maghribPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "নামাজ, পরবর্তী জিকির", "Prayer and the dhikr after it"), doneOf(c, MAGHRIB_TASKS), MAGHRIB_TASKS.size))
        root.addView(routineCard(c, null, MAGHRIB_TASKS, rebuild))
        return root
    }

    // ===================== এশা =====================
    // ফরজ, সুন্নত ও বিতরে আগের আইডি (salah.isha, sunnahp.isha, sunnahp.witr), যাতে ড্যাশবোর্ড ও রিপোর্টে হিসাব যোগ হয়
    private val ISHA_TASKS = listOf(
        Triple("isha.wudu", "অজু করা এবং পরিষ্কার পোশাক পরা", "Make wudu and wear clean clothes"),
        Triple("isha.jamaat", "সম্ভব হলে জামাতে নামাজ আদায়ের জন্য মসজিদে যাওয়া", "If possible, go to the mosque for the congregational prayer"),
        Triple("isha.sunnah4", "এশার ৪ রাকাত সুন্নত (গাইরে মুয়াক্কাদা) আদায় করা (সম্ভব হলে)", "Pray the 4 rak'ah Sunnah (ghayr mu'akkadah) before Isha (if possible)"),
        Triple("salah.isha", "এশার ৪ রাকাত ফরজ নামাজ আদায় করা", "Pray the 4 rak'ah Fard of Isha"),
        Triple("sunnahp.isha", "এশার ২ রাকাত সুন্নতে মুয়াক্কাদা আদায় করা", "Pray the 2 rak'ah Sunnah after Isha"),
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
        Triple("isha.dinner", "রাতের খাবার খাওয়া (সম্ভব হলে এশার আগে)", "Have dinner (before Isha if possible)")
    )

    private fun ishaRow(a: Activity) = routineRow(a, "moon", PmUi.tr(a, "এশা", "Isha"),
        PmUi.tr(a, "নামাজ, রাতের জিকির ও ঘুম", "Prayer, night dhikr and sleep"), ISHA, ISHA_TASKS)

    private fun ishaPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "নামাজ, রাতের জিকির ও ঘুম", "Prayer, night dhikr and sleep"), doneOf(c, ISHA_TASKS), ISHA_TASKS.size))
        root.addView(routineCard(c, null, ISHA_TASKS, rebuild))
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
        Triple("sleep.dua",
            "ঘুমানোর দোয়া পড়া:\n\nاللَّهُمَّ بِاسْمِكَ أَمُوتُ وَأَحْيَا\n\nউচ্চারণ: আল্লাহুম্মা বিসমিকা আমূতু ওয়া আহইয়া।\n\nঅর্থ: হে আল্লাহ! আপনার নাম নিয়েই আমি মৃত্যুবরণ করি এবং জীবিত হই।",
            "Recite the sleeping dua:\n\nاللَّهُمَّ بِاسْمِكَ أَمُوتُ وَأَحْيَا\n\nAllahumma bismika amutu wa ahya.\n\nMeaning: O Allah, in Your name I die and I live."),
        Triple("sleep.longdua",
            "দীর্ঘ ঘুমের দোয়া পড়া:\n\nاللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ\n\nউচ্চারণ: আল্লাহুম্মা আসলামতু নাফসি ইলাইকা, ওয়া ফাওওয়াদতু আমরি ইলাইকা, ওয়া ওয়াজ্জাহতু ওয়াজহি ইলাইকা, ওয়া আলজা'তু জাহরি ইলাইকা, রাগবাতাও ওয়া রাহবাতাও ইলাইকা, লা মালজা'আ ওয়া লা মানজা মিংকা ইল্লা ইলাইকা, আমানতু বিকিতাবিকাল্লাজি আনযালতা, ওয়া বিনাবিয়্যিকাল্লাজি আরসালতা।",
            "Recite the longer sleeping dua:\n\nاللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ\n\nAllahumma aslamtu nafsi ilayk, wa fawwadtu amri ilayk, wa wajjahtu wajhi ilayk, wa alja'tu zahri ilayk, raghbatan wa rahbatan ilayk, la malja'a wa la manja minka illa ilayk, amantu bikitabikal-ladhi anzalt, wa binabiyyikal-ladhi arsalt."),
        Triple("sunnah.sleepright", "ডান কাতে শোয়া", "Lie down on the right side"),
        Triple("sleep.by11", "রাত ১১টার মধ্যে ঘুমিয়ে যাওয়া", "Be asleep by 11 PM")
    )

    private fun sleepRow(a: Activity) = routineRow(a, "moon", PmUi.tr(a, "ঘুমাতে যাওয়া", "Going to Sleep"),
        PmUi.tr(a, "ঘুমানোর আগে সুন্নাহ, দোয়া ও রাতের আমল।", "Sunnah, duas and night practices before sleep."), SLEEP, SLEEP_TASKS)

    private fun sleepPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "ঘুমানোর আগে সুন্নাহ, দোয়া ও রাতের আমল।", "Sunnah, duas and night practices before sleep."), doneOf(c, SLEEP_TASKS), SLEEP_TASKS.size))
        root.addView(routineCard(c, null, SLEEP_TASKS, rebuild))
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

    private fun wakeRow(a: Activity) = routineRow(a, "check", PmUi.tr(a, "ঘুম থেকে জাগ্রত হওয়া", "Waking Up"),
        PmUi.tr(a, "সুন্নাহ অনুযায়ী দিনের শুরু", "Start the day the Sunnah way"), WAKE, WAKE_TASKS)

    private fun fajrRow(a: Activity) = routineRow(a, "moon", PmUi.tr(a, "ফজর", "Fajr"),
        PmUi.tr(a, "ফজরের নামাজ, পরবর্তী জিকির", "Fajr prayer and the dhikr after it"), FAJR, FAJR_SALAH + FAJR_AFTER)

    private fun doneOf(c: Context, tasks: List<Triple<String, String, String>>): Int {
        val d = PmStore.doneSet(c)
        return tasks.count { d.contains(it.first) }
    }

    /** মেনুর সারি: শিরোনাম, সাবটাইটেল, তার নিচে সবুজ প্রোগ্রেস বার ও সম্পন্ন/মোট */
    private fun routineRow(a: Activity, icon: String, title: String, sub: String, page: String,
                           tasks: List<Triple<String, String, String>>): LinearLayout {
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
            addView(Ui.iconView(c, "chevron", 18, PmUi.TXT2))
            setOnClickListener { open(a, page) }
        }
    }

    /** টাস্কের কার্ড: প্রতিটি সারিতে গোল চেক বক্স; heading থাকলে ওপরে দেখায় */
    private fun routineCard(c: Context, heading: String?, tasks: List<Triple<String, String, String>>, rebuild: () -> Unit): LinearLayout {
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
        }
        return card
    }

    private fun wakePage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(summaryCard(c, PmUi.tr(c, "সুন্নাহ অনুযায়ী দিনের শুরু", "Start the day the Sunnah way"), doneOf(c, WAKE_TASKS), WAKE_TASKS.size))
        root.addView(routineCard(c, null, WAKE_TASKS, rebuild))
        return root
    }

    private fun fajrPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val all = FAJR_SALAH + FAJR_AFTER
        root.addView(summaryCard(c, PmUi.tr(c, "আজকের ফজরের আমল", "Today's Fajr practices"), doneOf(c, all), all.size))
        root.addView(routineCard(c, PmUi.tr(c, "ফজরের নামাজ", "Fajr prayer"), FAJR_SALAH, rebuild))
        root.addView(routineCard(c, PmUi.tr(c, "নামাজ-পরবর্তী আমল", "After the prayer"), FAJR_AFTER, rebuild))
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
