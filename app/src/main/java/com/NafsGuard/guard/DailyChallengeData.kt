package com.NafsGuard.guard

/**
 * Premium Daily Challenge: ধাপ ২ — ৬টি ক্যাটাগরি ও চ্যালেঞ্জের তালিকা।
 * দৈনিক বাছাই (ধাপ ৩) এই তালিকা থেকেই হবে।
 *
 * নোট: এখানে কোনো আমলকে নির্দিষ্ট সওয়াবের বা "সুন্নত" বলে দাবি করা হয়নি; শুধু সহজ ও সম্পন্নযোগ্য কাজের নাম আছে।
 * ফরজ/নফল ইত্যাদির হুকুম অ্যাপে আলাদা বিষয়বস্তুতে (ফরজ ও ওয়াজিব, সুন্নাহ) আছে।
 */
object DailyChallengeData {
    class Challenge(val id: String, val cat: Category, val bn: String, val en: String)

    enum class Category(val key: String, val icon: String, val bn: String, val en: String) {
        IBADAH("ibadah", "dc_dome", "ইবাদত ও অতিরিক্ত নফল আমল", "Worship & nafl deeds"),
        SELF("self", "dc_organ", "আত্মশুদ্ধি ও চরিত্র গঠন", "Character building"),
        NAFS("nafs", "dc_phone_off", "নফস ও ডিজিটাল আত্মনিয়ন্ত্রণ", "Digital self-control"),
        GROWTH("growth", "book", "জ্ঞান ও ব্যক্তিগত উন্নয়ন", "Knowledge & growth"),
        SOCIAL("social", "dc_handshake", "সামাজিক ও মানবিক দায়িত্ব", "Social duty"),
        RECOVERY("recovery", "refresh", "বিশেষ রিকভারি ও নফস নিয়ন্ত্রণ", "Recovery")
    }

    /** id = dc2.<তালিকার ক্রমিক নম্বর> */
    private fun MutableList<Challenge>.add(cat: Category, start: Int, lines: String) {
        lines.trim().lines().forEachIndexed { i, line ->
            val (bn, en) = line.split("|")
            add(Challenge("dc2.${start + i}", cat, bn, en))
        }
    }

    val ALL: List<Challenge> = buildList0()

    private fun buildList0(): List<Challenge> = ArrayList<Challenge>().apply {
        add(Category.IBADAH, 1, """
তাহাজ্জুদের নামাজ আদায় করা|Pray Tahajjud
ইশরাকের নামাজ আদায় করা|Pray Ishraq
আওয়াবিনের নামাজ আদায় করা|Pray Awwabin
চাশতের নামাজ আদায় করা|Pray Duha
সোমবার নফল রোজা রাখা|Keep the Monday fast
বৃহস্পতিবার নফল রোজা রাখা|Keep the Thursday fast
আইয়ামে বীজের রোজা রাখা|Fast the White Days
আশুরার রোজা রাখা|Fast on Ashura
আরাফার দিনের রোজা রাখা|Fast on the Day of Arafah
শাওয়ালের ছয়টি রোজা রাখা|Keep the six fasts of Shawwal
সূরা আল-কাহফ তিলাওয়াত করা|Recite Surah Al-Kahf
সূরা আল-মুলক তিলাওয়াত করা|Recite Surah Al-Mulk
সূরা ইয়াসিন তিলাওয়াত করা|Recite Surah Yasin
সূরা আস-সাজদাহ তিলাওয়াত করা|Recite Surah As-Sajdah
কুরআনের কোনো একটি সূরার তাফসির পড়া|Read the tafsir of a surah
দুই রাকাত সালাতুত তাওবা আদায় করা|Pray two rakats of Salat al-Tawbah
দুই রাকাত নফল নামাজ আদায় করা|Pray two rakats of nafl
নফল সদকা করা|Give voluntary sadaqah
তাহিয়্যাতুল মসজিদ আদায় করা|Pray Tahiyyatul Masjid
কোনো মৃত মুসলিমের জন্য দোয়া করা|Pray for a deceased Muslim""")
        add(Category.SELF, 21, """
কারও সঙ্গে প্রতারণা না করা|Deceive no one
কারও আমানত যথাযথভাবে রক্ষা করা|Guard what is entrusted to you
কথা দিলে তা পূরণ করা|Keep your word
কারও ব্যক্তিগত বিষয় গোপন রাখা|Keep private matters private
অন্যের ভুল প্রকাশ না করা|Do not expose others' mistakes
নিজের প্রশংসা নিজে না করা|Do not praise yourself
কারও সাফল্যে আন্তরিকভাবে খুশি হওয়া|Be sincerely happy at others' success
অন্যের ভালো কাজের প্রশংসা করা|Praise others' good work
অপ্রয়োজনীয় বিতর্ক এড়িয়ে চলা|Avoid needless arguments
কাউকে অপমান করে কথা না বলা|Insult no one
প্রতিশ্রুতি দেওয়ার আগে চিন্তা করা|Think before you promise
অন্যের কথা মনোযোগ দিয়ে শোনা|Listen attentively
ভুল হলে দ্রুত ক্ষমা চাওয়া|Apologise quickly
সবার সঙ্গে নম্রভাবে কথা বলা|Speak gently to everyone
অন্যের সম্পদ ও অধিকার রক্ষা করা|Protect others' property and rights
কাউকে নিয়ে উপহাস না করা|Mock no one
কারও দুর্বলতা নিয়ে হাসাহাসি না করা|Do not laugh at weaknesses
নিজের নিয়ত যাচাই করা|Check your intention
নিজের একটি খারাপ স্বভাব চিহ্নিত করা|Identify one bad trait
কারও অনুপস্থিতিতে তার সম্মান রক্ষা করা|Defend the honour of the absent""")
        add(Category.NAFS, 41, """
ঘুম থেকে উঠে প্রথম ৩০ মিনিট ফোন ব্যবহার না করা|No phone for 30 minutes after waking
অপ্রয়োজনীয় নোটিফিকেশন বন্ধ রাখা|Turn off needless notifications
ঘুমানোর আগে শেষ ৩০ মিনিট স্ক্রিন থেকে দূরে থাকা|No screens 30 minutes before sleep
অকারণে গুগলে সার্চ না করা|No aimless searching
উদ্দেশ্য ছাড়া সোশ্যাল মিডিয়ায় প্রবেশ না করা|No social media without a purpose
একাকী সময়ে নিজেকে ভালো কাজে ব্যস্ত রাখা|Stay usefully busy when alone
উত্তেজক ছবি দেখলে সঙ্গে সঙ্গে স্ক্রল বন্ধ করা|Stop scrolling at a provocative image
খারাপ ওয়েবসাইটের লিংকে প্রবেশ না করা|Do not open harmful links
নিজের ফোন ব্যবহারের সময় পর্যালোচনা করা|Review your screen time
অপ্রয়োজনীয় অ্যাপের ব্যবহার কমানো|Use needless apps less
মন খারাপ হলে ফোনের পরিবর্তে ভালো কাজে যুক্ত হওয়া|When low, do something good instead of the phone
খারাপ চিন্তা এলে স্থান পরিবর্তন করা|Change place when a bad thought comes
প্রলোভন অনুভব করলে অজু করা|Make wudu when tempted
প্রলোভন অনুভব করলে কিছুক্ষণ হাঁটাহাঁটি করা|Take a walk when tempted
একাকিত্ব কমাতে পরিবারের সঙ্গে সময় কাটানো|Spend time with family to ease loneliness
রাত জেগে অপ্রয়োজনীয় ইন্টারনেট ব্যবহার না করা|No needless late-night internet
নিজের জন্য দৈনিক ডিজিটাল সীমা নির্ধারণ করা|Set a daily digital limit
অপ্রয়োজনীয় বুকমার্ক ও লিংক সরিয়ে ফেলা|Remove needless bookmarks and links
খারাপ অভ্যাসের ট্রিগার চিহ্নিত করা|Identify a bad-habit trigger
প্রলোভন এলে ১০ মিনিট অপেক্ষা করে সিদ্ধান্ত নেওয়া|Wait 10 minutes when tempted""")
        add(Category.GROWTH, 61, """
১০ মিনিট ইসলামিক বই পড়া|Read an Islamic book for 10 minutes
একটি নতুন ইসলামিক বিষয় শেখা|Learn a new Islamic topic
একটি কুরআনের আয়াতের অর্থ বোঝা|Understand one Quran verse
একটি হাদিসের শিক্ষা বাস্তব জীবনে প্রয়োগ করা|Apply a lesson from a hadith
৫টি নতুন ইংরেজি শব্দ শেখা|Learn 5 new English words
১৫ মিনিট নতুন কোনো দক্ষতা শেখা|Practise a new skill for 15 minutes
নিজের ভুল থেকে একটি শিক্ষা লেখা|Write a lesson from a mistake
একটি ভালো অভ্যাস অনুশীলন করা|Practise a good habit
দিনের সবচেয়ে গুরুত্বপূর্ণ কাজটি আগে শেষ করা|Do the most important task first
অসমাপ্ত একটি কাজ সম্পন্ন করা|Finish an unfinished task
সময় নষ্টের কারণ চিহ্নিত করা|Find what wastes your time
প্রতিদিনের আয়-ব্যয়ের হিসাব রাখা|Record income and expenses
একটি নতুন উপকারী তথ্য শেখা|Learn a useful fact
নিজের আগামী ৩০ দিনের লক্ষ্য পর্যালোচনা করা|Review your 30-day goals
১০ মিনিট আত্মপর্যালোচনা করা|Reflect for 10 minutes
নিজের অর্জনগুলো লিখে রাখা|Write down your achievements
একটি খারাপ অভ্যাসের বিকল্প অভ্যাস তৈরি করা|Build a replacement for a bad habit
আগামী দিনের তিনটি গুরুত্বপূর্ণ কাজ লিখে রাখা|List tomorrow's three key tasks
প্রতিদিন একটি সমস্যার সমাধান খোঁজা|Work on solving one problem
নিজের সময় ব্যবহারের হিসাব করা|Track how you used your time""")
        add(Category.SOCIAL, 81, """
প্রতিবেশীর খোঁজখবর নেওয়া|Check on a neighbour
দীর্ঘদিন যোগাযোগ নেই এমন আত্মীয়ের খোঁজ নেওয়া|Reach out to a distant relative
রাস্তার কোনো প্রাণীকে খাবার দেওয়া|Feed a stray animal
পাখির জন্য পানি রাখার ব্যবস্থা করা|Put out water for birds
কারও কাজে বাধা সৃষ্টি না করা|Do not obstruct anyone's work
শ্রমজীবী মানুষের সঙ্গে সম্মানজনক আচরণ করা|Treat workers with respect
কারও পাওনা পরিশোধ করা|Pay what you owe
কারও কাছ থেকে নেওয়া জিনিস ফেরত দেওয়া|Return what you borrowed
পরিবারের সদস্যদের সঙ্গে একসঙ্গে খাবার খাওয়া|Share a meal with family
ছোটদের ভালো কোনো বিষয় শেখানো|Teach a child something good
বৃদ্ধ ব্যক্তির প্রয়োজনীয় কাজে সহযোগিতা করা|Help an elderly person
কারও সঙ্গে সম্পর্কের দূরত্ব কমানোর উদ্যোগ নেওয়া|Mend a strained relationship
জনসমাগমস্থলে পরিষ্কার-পরিচ্ছন্নতা বজায় রাখা|Keep public places clean
কাউকে ভালো কাজে উৎসাহ দেওয়া|Encourage someone to do good
বিপদে থাকা কাউকে যথাসাধ্য পরামর্শ দেওয়া|Advise someone in difficulty
কারও জন্য বিনা স্বার্থে সময় দেওয়া|Give time selflessly
পরিবারের কোনো সদস্যের মন ভালো করার চেষ্টা করা|Cheer up a family member
কারও প্রতি করা অন্যায়ের প্রতিকার করা|Make amends for a wrong
নিজের ব্যবহৃত জায়গা পরিষ্কার রেখে যাওয়া|Leave your space clean
মানুষের উপকারে আসে এমন তথ্য শেয়ার করা|Share useful information""")
        add(Category.RECOVERY, 101, """
প্রলোভনের মুহূর্তে স্থান পরিবর্তন করা|Move away in a tempting moment
একাকী সময়ের জন্য বিকল্প কাজ নির্ধারণ করা|Plan an activity for time alone
নিজের দুর্বল সময় চিহ্নিত করা|Identify your weak hours
২৪ ঘণ্টা অশ্লীল কনটেন্টমুক্ত থাকা|24 hours free of obscene content
নিজের জন্য একটি রিকভারি লক্ষ্য লেখা|Write a recovery goal
প্রলোভনের কারণগুলো লিখে রাখা|Write down your triggers
মন খারাপের সময় ইতিবাচক কাজে যুক্ত হওয়া|Do something positive when low
নিজের অগ্রগতি পর্যালোচনা করা|Review your progress
ভুল হয়ে গেলে হতাশ না হয়ে আবার শুরু করা|If you slip, start again without despair
আগামীকালের জন্য একটি ভালো অভ্যাস নির্ধারণ করা|Choose a good habit for tomorrow""")
    }

    /** নির্দিষ্ট দিন/তারিখের আমল (৫–১১ নম্বর): সাধারণ ঘূর্ণনে আসে না */
    private val DATED = (5..11).map { "dc2.$it" }.toSet()

    /** আজকের বার ও হিজরি তারিখ অনুযায়ী সব বিশেষ আমল (একই দিনে একাধিক হতে পারে); না থাকলে খালি। হিজরি হিসাব অ্যাপের ক্যালেন্ডার পেজের মতোই */
    private fun datedToday(c: android.content.Context): List<String> {
        val now = java.util.Calendar.getInstance()
        val adj = c.getSharedPreferences("hijri_cal", android.content.Context.MODE_PRIVATE)
            .getInt("adj", if (java.util.TimeZone.getDefault().id == "Asia/Dhaka") -1 else 0)
        val utc = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear(); set(now[java.util.Calendar.YEAR], now[java.util.Calendar.MONTH], now[java.util.Calendar.DAY_OF_MONTH], 12, 0)
        }
        val h = android.icu.util.IslamicCalendar(android.icu.util.TimeZone.getTimeZone("UTC"))
        h.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        h.timeInMillis = utc.timeInMillis + adj * 86400000L
        val d = h.get(android.icu.util.Calendar.DAY_OF_MONTH)
        val m = h.get(android.icu.util.Calendar.MONTH) + 1
        val wd = now[java.util.Calendar.DAY_OF_WEEK]
        // রমজানে নফল রোজা নেই; দুই ঈদ ও তাশরিকের দিনে রোজা রাখা নিষেধ
        val canFast = m != 9 && !(m == 10 && d == 1) && !(m == 12 && d in 10..13)
        fun shawwalLeft() = (1 until d).count { "dc2.10" in PmStore.doneSet(c, PmStore.key(-it)) } < 6
        val nos = ArrayList<Int>()
        if (m == 12 && d == 9) nos.add(9)
        if (m == 1 && d == 10) nos.add(8)
        if (wd == java.util.Calendar.FRIDAY) nos.add(11)
        if (canFast) {
            if (d in 13..15) nos.add(7)
            if (wd == java.util.Calendar.MONDAY) nos.add(5)
            if (wd == java.util.Calendar.THURSDAY) nos.add(6)
            if (m == 10 && shawwalLeft()) nos.add(10)
        }
        return nos.map { "dc2.$it" }
    }

    val CATEGORIES: List<Category> = Category.values().toList()

    fun inCategory(cat: Category): List<Challenge> = ALL.filter { it.cat == cat }

    fun byId(id: String): Challenge? = ALL.firstOrNull { it.id == id }

    // ---------- ধাপ ৫: অর্জন (Achievement) ----------
    /** সেই দিনের ৫টি চ্যালেঞ্জ বাছাই হয়েছিল এবং সবগুলোই সম্পন্ন */
    fun isDayComplete(c: android.content.Context, day: String): Boolean {
        val ids = PmStore.challengeIds(c, day).filter { byId(it) != null }
        if (ids.size < CATEGORIES.size) return false
        val done = PmStore.doneSet(c, day)
        return ids.all { it in done }
    }

    /** চলমান টানা সম্পূর্ণ দিন; আজ এখনো শেষ না হলে গতকাল থেকে গোনা হয় (দিন শেষ না হওয়া পর্যন্ত ধারা ভাঙে না) */
    fun currentStreak(c: android.content.Context): Int {
        var off = if (isDayComplete(c, PmStore.key(0))) 0 else -1
        var n = 0
        while (off > -800 && isDayComplete(c, PmStore.key(off))) { n++; off-- }
        return n
    }

    /** এ পর্যন্ত সবচেয়ে লম্বা টানা ধারা */
    fun bestStreak(c: android.content.Context): Int {
        var best = 0; var run = 0
        for (off in -800..0) {
            if (isDayComplete(c, PmStore.key(off))) { run++; if (run > best) best = run } else run = 0
        }
        return best
    }

    class Achievement(val bn: String, val en: String, val descBn: String, val descEn: String, val icon: String, val target: Int, val progress: Int) {
        val earned get() = progress >= target
    }

    /** ডেইলি চ্যাম্পিয়ন (আজ ৬/৬), উইকলি অ্যাচিভার (টানা ৭ দিন), মান্থলি এক্সিলেন্স (টানা ৩০ দিন) */
    fun achievements(c: android.content.Context): List<Achievement> {
        val doneToday = if (isDayComplete(c, PmStore.today())) 1 else 0
        val best = bestStreak(c)
        val cur = currentStreak(c)
        return listOf(
            Achievement("ডেইলি চ্যাম্পিয়ন", "Daily Champion", "একদিনের সব চ্যালেঞ্জ সম্পন্ন", "Complete every challenge in a day", "dc_medal", 1, doneToday),
            Achievement("উইকলি অ্যাচিভার", "Weekly Achiever", "টানা ৭ দিন সব চ্যালেঞ্জ সম্পন্ন", "All challenges for 7 days in a row", "dc_trophy", 7, maxOf(best, cur)),
            Achievement("মান্থলি এক্সিলেন্স", "Monthly Excellence", "টানা ৩০ দিন সব চ্যালেঞ্জ সম্পন্ন", "All challenges for 30 days in a row", "dc_crown", 30, maxOf(best, cur))
        )
    }

    /**
     * ধাপ ৩: আজকের ৬টি চ্যালেঞ্জ (প্রতি ক্যাটাগরির ১টি)।
     * - আজকের বাছাই একবার সেভ হলে আর বদলায় না (অ্যাপ আবার খুললেও একই থাকে)।
     * - আগের দিনগুলোতে যেগুলো এসেছে, ক্যাটাগরির সবগুলো শেষ না হওয়া পর্যন্ত সেগুলো আর আসে না।
     */
    fun today(c: android.content.Context): List<Challenge> {
        val day = PmStore.today()
        val saved = PmStore.challengeIds(c, day).mapNotNull { byId(it) }
        val picks = ArrayList<Challenge>()
        var changed = false
        for (cat in CATEGORIES) {
            val dated = if (cat == Category.IBADAH) datedToday(c).mapNotNull { byId(it) } else emptyList()
            if (dated.isNotEmpty()) {
                picks.addAll(dated)
                if (saved.filter { it.cat == cat } != dated) changed = true
                continue
            }
            val keep = saved.firstOrNull { it.cat == cat }
            if (keep != null) { picks.add(keep); continue }
            val pool = inCategory(cat).filter { it.id !in DATED }
            // আগের দিনগুলোর বাছাই ক্রমানুযায়ী দেখে বর্তমান "রাউন্ডে" ব্যবহৃত আইডি বের করা
            val used = HashSet<String>()
            for (d in PmStore.challengeDays(c)) {
                if (d >= day) continue
                val p = PmStore.challengeIds(c, d).mapNotNull { byId(it) }.firstOrNull { it.cat == cat } ?: continue
                if (p !in pool) continue
                used.add(p.id)
                if (used.size >= pool.size) used.clear()
            }
            val fresh = pool.filter { it.id !in used }.ifEmpty { pool }
            // একই দিনের জন্য সবসময় একই ফল (তারিখ + ক্যাটাগরি থেকে seed)
            val rnd = java.util.Random((day + cat.key).hashCode().toLong())
            picks.add(fresh[rnd.nextInt(fresh.size)])
            changed = true
        }
        if (changed) PmStore.setChallengeIds(c, picks.map { it.id }, day)
        return picks
    }
}
