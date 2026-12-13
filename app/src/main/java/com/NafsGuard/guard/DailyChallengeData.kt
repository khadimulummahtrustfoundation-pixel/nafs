package com.NafsGuard.guard

/**
 * Premium Daily Challenge: ধাপ ২ — ৫টি ক্যাটাগরি ও চ্যালেঞ্জের তালিকা।
 * দৈনিক বাছাই (ধাপ ৩) এই তালিকা থেকেই হবে।
 *
 * নোট: এখানে কোনো আমলকে নির্দিষ্ট সওয়াবের বা "সুন্নত" বলে দাবি করা হয়নি; শুধু সহজ ও সম্পন্নযোগ্য কাজের নাম আছে।
 * ফরজ/নফল ইত্যাদির হুকুম অ্যাপে আলাদা বিষয়বস্তুতে (ফরজ ও ওয়াজিব, সুন্নাহ) আছে।
 */
object DailyChallengeData {
    class Challenge(val id: String, val cat: Category, val bn: String, val en: String)

    enum class Category(val key: String, val icon: String, val bn: String, val en: String) {
        IBADAH("ibadah", "moon", "ইবাদত", "Worship"),
        SELF("self", "shield_check", "আত্মশুদ্ধি", "Self-purification"),
        NAFS("nafs", "drop", "নফস নিয়ন্ত্রণ", "Self-control"),
        HEALTH("health", "clock", "স্বাস্থ্য ও লাইফস্টাইল", "Health & lifestyle"),
        GOOD("good", "sparkle", "মানবিকতা ও নেক আমল", "Good deeds")
    }

    private fun ch(cat: Category, key: String, bn: String, en: String) = Challenge("dc.${cat.key}.$key", cat, bn, en)

    /** সব চ্যালেঞ্জ (ক্যাটাগরি অনুযায়ী সাজানো) */
    val ALL: List<Challenge> = listOf(
        // ১. ইবাদত
        ch(Category.IBADAH, "salah5", "পাঁচ ওয়াক্ত নামাজ সময়মতো আদায় করা", "Pray the five daily prayers on time"),
        ch(Category.IBADAH, "quran", "কুরআন তিলাওয়াত করা", "Recite the Quran"),
        ch(Category.IBADAH, "istighfar", "ইস্তিগফার করা", "Make istighfar"),
        ch(Category.IBADAH, "durood", "দরুদ পাঠ করা", "Send salawat upon the Prophet ﷺ"),
        ch(Category.IBADAH, "tahajjud", "তাহাজ্জুদ আদায়ের চেষ্টা করা", "Try to pray Tahajjud"),
        ch(Category.IBADAH, "duha", "চাশতের নামাজ পড়া", "Pray Duha"),
        ch(Category.IBADAH, "adhkar", "সকাল ও সন্ধ্যার মাসনুন জিকির করা", "Recite the morning and evening adhkar"),

        // ২. আত্মশুদ্ধি
        ch(Category.SELF, "nolie", "মিথ্যা কথা থেকে বিরত থাকা", "Avoid lying"),
        ch(Category.SELF, "nogibat", "গিবত না করা", "Avoid backbiting"),
        ch(Category.SELF, "anger", "রাগ নিয়ন্ত্রণ করা", "Control your anger"),
        ch(Category.SELF, "salam", "বেশি বেশি সালাম দেওয়া", "Greet people with salam often"),
        ch(Category.SELF, "parents", "বাবা-মায়ের সঙ্গে সুন্দর আচরণ করা", "Be kind to your parents"),
        ch(Category.SELF, "nohurt", "কাউকে কষ্ট না দেওয়া", "Do not hurt anyone"),

        // ৩. নফস নিয়ন্ত্রণ
        ch(Category.NAFS, "noharam", "অশ্লীল কনটেন্ট থেকে দূরে থাকা", "Stay away from obscene content"),
        ch(Category.NAFS, "noreels", "অপ্রয়োজনীয় রিলস না দেখা", "Skip unnecessary reels"),
        ch(Category.NAFS, "social", "সোশ্যাল মিডিয়ার ব্যবহার সীমিত রাখা", "Limit social media use"),
        ch(Category.NAFS, "redirect", "খারাপ চিন্তা এলে মনোযোগ অন্যদিকে ফেরানো", "Redirect your attention when a bad thought comes"),
        ch(Category.NAFS, "badhabit", "খারাপ অভ্যাস থেকে নিজেকে বিরত রাখা", "Hold yourself back from a bad habit"),

        // ৪. স্বাস্থ্য ও লাইফস্টাইল
        ch(Category.HEALTH, "walk20", "২০ মিনিট হাঁটা", "Walk for 20 minutes"),
        ch(Category.HEALTH, "exercise15", "১৫ মিনিট ব্যায়াম করা", "Exercise for 15 minutes"),
        ch(Category.HEALTH, "water", "পর্যাপ্ত পানি পান করা", "Drink enough water"),
        ch(Category.HEALTH, "meals", "সময়মতো খাবার খাওয়া", "Eat your meals on time"),
        ch(Category.HEALTH, "sleep", "পর্যাপ্ত ঘুমানো", "Get enough sleep"),
        ch(Category.HEALTH, "nophone30", "৩০ মিনিট ফোন ছাড়া সময় কাটানো", "Spend 30 minutes without your phone"),

        // ৫. মানবিকতা ও নেক আমল
        ch(Category.GOOD, "sadaqah", "সামর্থ্য অনুযায়ী সদকা করা", "Give sadaqah as you are able"),
        ch(Category.GOOD, "helpneedy", "কোনো অসহায় মানুষকে সাহায্য করা", "Help someone in need"),
        ch(Category.GOOD, "family", "পরিবারের কাজে সহযোগিতা করা", "Help with family chores"),
        ch(Category.GOOD, "visitsick", "অসুস্থ ব্যক্তির খোঁজ নেওয়া", "Check on someone who is sick"),
        ch(Category.GOOD, "secretgood", "গোপনে একটি ভালো কাজ করা", "Do one good deed in secret")
    )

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

    /** ডেইলি চ্যাম্পিয়ন (আজ ৫/৫), উইকলি অ্যাচিভার (টানা ৭ দিন), মান্থলি এক্সিলেন্স (টানা ৩০ দিন) */
    fun achievements(c: android.content.Context): List<Achievement> {
        val doneToday = if (isDayComplete(c, PmStore.today())) 1 else 0
        val best = bestStreak(c)
        val cur = currentStreak(c)
        return listOf(
            Achievement("ডেইলি চ্যাম্পিয়ন", "Daily Champion", "একদিনের ৫টি চ্যালেঞ্জ সম্পন্ন", "Complete all 5 challenges in a day", "sparkle", 1, doneToday),
            Achievement("উইকলি অ্যাচিভার", "Weekly Achiever", "টানা ৭ দিন সব চ্যালেঞ্জ সম্পন্ন", "All challenges for 7 days in a row", "shield_check", 7, maxOf(best, cur)),
            Achievement("মান্থলি এক্সিলেন্স", "Monthly Excellence", "টানা ৩০ দিন সব চ্যালেঞ্জ সম্পন্ন", "All challenges for 30 days in a row", "moon", 30, maxOf(best, cur))
        )
    }

    /**
     * ধাপ ৩: আজকের ৫টি চ্যালেঞ্জ (প্রতি ক্যাটাগরির ১টি)।
     * - আজকের বাছাই একবার সেভ হলে আর বদলায় না (অ্যাপ আবার খুললেও একই থাকে)।
     * - আগের দিনগুলোতে যেগুলো এসেছে, ক্যাটাগরির সবগুলো শেষ না হওয়া পর্যন্ত সেগুলো আর আসে না।
     */
    fun today(c: android.content.Context): List<Challenge> {
        val day = PmStore.today()
        val saved = PmStore.challengeIds(c, day).mapNotNull { byId(it) }
        val picks = ArrayList<Challenge>()
        var changed = false
        for (cat in CATEGORIES) {
            val keep = saved.firstOrNull { it.cat == cat }
            if (keep != null) { picks.add(keep); continue }
            val pool = inCategory(cat)
            // আগের দিনগুলোর বাছাই ক্রমানুযায়ী দেখে বর্তমান "রাউন্ডে" ব্যবহৃত আইডি বের করা
            val used = HashSet<String>()
            for (d in PmStore.challengeDays(c)) {
                if (d >= day) continue
                val p = PmStore.challengeIds(c, d).mapNotNull { byId(it) }.firstOrNull { it.cat == cat } ?: continue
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
