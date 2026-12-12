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
        REPORT -> PmUi.tr(c, "সাপ্তাহিক ও মাসিক রিপোর্ট", "Weekly & Monthly Report")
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

    private fun dateLine(c: Context): String {
        val cal = Calendar.getInstance()
        val bn = PmUi.bn(c)
        val wd = (if (bn) DAYS_BN else DAYS_EN)[cal[Calendar.DAY_OF_WEEK] - 1]
        val mo = (if (bn) MONTHS_BN else MONTHS_EN)[cal[Calendar.MONTH]]
        return PmUi.dg(c, "$wd, ${cal[Calendar.DAY_OF_MONTH]} $mo ${cal[Calendar.YEAR]}")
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
        menu.addView(PmUi.menuRow(c, "check", PmUi.tr(c, "দৈনিক ইসলামী কাজ", "Daily Islamic Tasks"), PmUi.tr(c, "ছয়টি রুটিনে আজকের আমল", "Today's practices in six routines")) { open(a, TASKS) })
        menu.addView(PmUi.divider(c))
        menu.addView(PmUi.menuRow(c, "moon", PmUi.tr(c, "সালাত ট্র্যাকার", "Salah Tracker"), PmUi.tr(c, "৫ ওয়াক্ত, সুন্নাত ও পরিসংখ্যান", "Five prayers, Sunnah prayers and stats")) { open(a, SALAH) })
        menu.addView(PmUi.divider(c))
        menu.addView(PmUi.menuRow(c, "sparkle", PmUi.tr(c, "সুন্নাহ জীবনযাপন", "Sunnah Lifestyle"), PmUi.tr(c, "দৈনন্দিন ১০টি সুন্নাহ", "Ten everyday Sunnah practices")) { open(a, SUNNAH) })
        menu.addView(PmUi.divider(c))
        menu.addView(PmUi.menuRow(c, "shield_check", PmUi.tr(c, "আত্মশুদ্ধি (তাযকিয়াহ)", "Self-Purification"), PmUi.tr(c, "চরিত্র গঠন ও আত্মসংযম", "Character and self-control")) { open(a, TAZKIYAH) })
        menu.addView(PmUi.divider(c))
        menu.addView(PmUi.menuRow(c, "drop", PmUi.tr(c, "নৈশ তাওবাহ", "Nightly Tawbah"), PmUi.tr(c, "ঘুমের আগে ক্ষমা প্রার্থনা ও আত্মসমালোচনা", "Forgiveness and reflection before sleep")) { open(a, TAWBAH) })
        root.addView(menu)

        val menu2 = PmUi.card(c, 12)
        val ch = PmData.CHALLENGES[PmData.challengeToday()]
        menu2.addView(PmUi.menuRow(c, "sparkle", PmUi.tr(c, "দৈনিক যিকির ও তাসবিহ", "Dhikr & Tasbih"), PmUi.tr(c, "ডিজিটাল তাসবিহ, লক্ষ্য ও রেফারেন্স", "Digital tasbih, targets and references")) { open(a, DHIKR) })
        menu2.addView(PmUi.divider(c))
        menu2.addView(PmUi.menuRow(c, "clock", PmUi.tr(c, "সকালের আযকার", "Morning Azkar"), PmUi.tr(c, "ফজরের পরের যিকির", "Remembrance after Fajr")) { open(a, AZKAR_M) })
        menu2.addView(PmUi.divider(c))
        menu2.addView(PmUi.menuRow(c, "moon", PmUi.tr(c, "সন্ধ্যার আযকার", "Evening Azkar"), PmUi.tr(c, "আসর থেকে মাগরিবের মধ্যে", "Between Asr and Maghrib")) { open(a, AZKAR_E) })
        menu2.addView(PmUi.divider(c))
        menu2.addView(PmUi.menuRow(c, "book", PmUi.tr(c, "দুআ সংগ্রহ", "Dua Collection"), PmUi.tr(c, "১৩টি ক্যাটাগরি, আরবি-উচ্চারণ-অর্থ-সূত্র", "13 categories with Arabic, transliteration, meaning, source")) { open(a, DUA) })
        menu2.addView(PmUi.divider(c))
        menu2.addView(PmUi.menuRow(c, "book", PmUi.tr(c, "কুরআন ট্র্যাকার", "Quran Tracker"), PmUi.tr(c, "দৈনিক লক্ষ্য, ইতিহাস ও পড়া চালিয়ে যান", "Daily target, history and continue reading")) { open(a, QURAN) })
        root.addView(menu2)

        val menu3 = PmUi.card(c, 12)
        menu3.addView(PmUi.menuRow(c, "info", PmUi.tr(c, "ইসলামী জ্ঞান", "Islamic Knowledge"), PmUi.tr(c, "কুরআন, হাদীস, সীরাত, আদব ও আরও", "Quran, Hadith, Seerah, manners and more")) { open(a, KNOW) })
        menu3.addView(PmUi.divider(c))
        menu3.addView(PmUi.menuRow(c, "check", PmUi.tr(c, "দৈনিক চ্যালেঞ্জ", "Daily Challenge"), PmUi.tr(c, ch.bn, ch.en)) { open(a, CHALLENGE) })
        menu3.addView(PmUi.divider(c))
        menu3.addView(PmUi.menuRow(c, "search", PmUi.tr(c, "সাপ্তাহিক ও মাসিক রিপোর্ট", "Weekly & Monthly Report"), PmUi.tr(c, "চার্ট, পরিসংখ্যান ও আগের দিনগুলো", "Charts, statistics and previous days")) { open(a, REPORT) })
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
