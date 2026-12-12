package com.NafsGuard.guard

/** Practicing Muslim ট্যাবের কনটেন্ট: ফরজ / সুন্নাহ / নফল আলাদা করে দেখানো হয়। */
enum class PmKind(val bn: String, val en: String) {
    FARD("ফরজ", "Fard"), SUNNAH("সুন্নাহ", "Sunnah"), NAFL("নফল", "Nafl")
}

/** দৈনিক অগ্রগতির ৮টি ক্যাটাগরি */
enum class PmCat(val bn: String, val en: String) {
    SALAH("সালাত সম্পন্ন", "Salah Completion"),
    AZKAR("সকাল-সন্ধ্যার আযকার", "Morning & Evening Azkar"),
    QURAN("কুরআন তিলাওয়াত", "Quran Reading"),
    DHIKR("দৈনিক যিকির", "Daily Dhikr"),
    SUNNAH("সুন্নাহ আমল", "Sunnah Practices"),
    CHARACTER("উত্তম চরিত্র", "Good Character"),
    CONTROL("আত্মসংযম", "Self-Control"),
    TAWBAH("নৈশ তাওবাহ", "Nightly Tawbah")
}

/** ছয়টি দৈনিক রুটিন */
enum class PmSlot(val bn: String, val en: String, val subBn: String, val subEn: String) {
    MORNING("সকালের রুটিন", "Morning Routine", "ফজরের পর", "After Fajr"),
    DAY("দিনের রুটিন", "Daytime Routine", "যোহরের সময়", "Around Dhuhr"),
    AFTERNOON("বিকালের রুটিন", "Afternoon Routine", "আসর", "Asr"),
    EVENING("সন্ধ্যার রুটিন", "Evening Routine", "মাগরিব", "Maghrib"),
    NIGHT("রাতের রুটিন", "Night Routine", "ইশা", "Isha"),
    SLEEP("ঘুমের আগে", "Before Sleep", "দিনের শেষ আমল", "End-of-day practices")
}

class PmItem(
    val id: String,
    val slot: PmSlot?,
    val kind: PmKind,
    val cat: PmCat,
    val bn: String, val en: String,
    val dbn: String, val den: String,
    val ref: String = "",
    /** true হলে দৈনিক শতকরা হিসাবে ধরা হয়; false = ঐচ্ছিক বোনাস */
    val counted: Boolean = true,
    /** lifestyle / tazkiyah / rawatib / tawbah_check */
    val group: String = ""
)

object PmContent {
    private const val SALAH_REF = "Quran 4:103"

    val items: List<PmItem> = listOf(
        // ---------- ৫ ওয়াক্ত ফরজ ----------
        PmItem("salah.fajr", PmSlot.MORNING, PmKind.FARD, PmCat.SALAH, "ফজর", "Fajr", "২ রাকাত ফরজ", "2 rak'ah obligatory", SALAH_REF),
        PmItem("salah.dhuhr", PmSlot.DAY, PmKind.FARD, PmCat.SALAH, "যোহর", "Dhuhr", "৪ রাকাত ফরজ", "4 rak'ah obligatory", SALAH_REF),
        PmItem("salah.asr", PmSlot.AFTERNOON, PmKind.FARD, PmCat.SALAH, "আসর", "Asr", "৪ রাকাত ফরজ", "4 rak'ah obligatory", SALAH_REF),
        PmItem("salah.maghrib", PmSlot.EVENING, PmKind.FARD, PmCat.SALAH, "মাগরিব", "Maghrib", "৩ রাকাত ফরজ", "3 rak'ah obligatory", SALAH_REF),
        PmItem("salah.isha", PmSlot.NIGHT, PmKind.FARD, PmCat.SALAH, "ইশা", "Isha", "৪ রাকাত ফরজ", "4 rak'ah obligatory", SALAH_REF),

        // ---------- সুন্নাহ নামাজ (আলাদা ট্র্যাকিং; শতকরা হিসাবে ধরা হয় না) ----------
        PmItem("sunnahp.fajr", PmSlot.MORNING, PmKind.SUNNAH, PmCat.SUNNAH, "ফজরের সুন্নাত", "Fajr Sunnah",
            "ফরজের আগে ২ রাকাত (সুন্নাতে মুয়াক্কাদাহ)", "2 rak'ah before the fard (Sunnah Mu'akkadah)", "Sahih Muslim 725", false, "rawatib"),
        PmItem("sunnahp.dhuhr", PmSlot.DAY, PmKind.SUNNAH, PmCat.SUNNAH, "যোহরের সুন্নাত", "Dhuhr Sunnah",
            "ফরজের আগে ৪ ও পরে ২ রাকাত", "4 rak'ah before and 2 after the fard", "Sahih Muslim 728; Jami' at-Tirmidhi 415", false, "rawatib"),
        PmItem("sunnahp.maghrib", PmSlot.EVENING, PmKind.SUNNAH, PmCat.SUNNAH, "মাগরিবের সুন্নাত", "Maghrib Sunnah",
            "ফরজের পরে ২ রাকাত", "2 rak'ah after the fard", "Jami' at-Tirmidhi 415", false, "rawatib"),
        PmItem("sunnahp.isha", PmSlot.NIGHT, PmKind.SUNNAH, PmCat.SUNNAH, "ইশার সুন্নাত", "Isha Sunnah",
            "ফরজের পরে ২ রাকাত", "2 rak'ah after the fard", "Jami' at-Tirmidhi 415", false, "rawatib"),
        PmItem("sunnahp.witr", PmSlot.NIGHT, PmKind.SUNNAH, PmCat.SUNNAH, "বিতর", "Witr",
            "রাতের শেষ নামাজ। হানাফি মাযহাবে ওয়াজিব, অন্য মাযহাবে সুন্নাতে মুয়াক্কাদাহ।",
            "Last prayer of the night. Wajib in the Hanafi school; Sunnah Mu'akkadah in others.", "Sahih al-Bukhari 998", false, "rawatib"),

        // ---------- নফল (ঐচ্ছিক বোনাস) ----------
        PmItem("nafl.duha", PmSlot.DAY, PmKind.NAFL, PmCat.SUNNAH, "দুহা (চাশত)", "Duha",
            "সূর্য ওপরে উঠার পর ২ বা বেশি রাকাত", "2 or more rak'ah after the sun has risen", "Sahih Muslim 720", false, "rawatib"),
        PmItem("nafl.tahajjud", PmSlot.NIGHT, PmKind.NAFL, PmCat.SUNNAH, "তাহাজ্জুদ", "Tahajjud",
            "ঘুমের পর রাতের শেষ ভাগের নফল নামাজ", "Voluntary night prayer after sleeping", "Quran 17:79", false, "rawatib"),
        PmItem("nafl.charity", PmSlot.AFTERNOON, PmKind.NAFL, PmCat.SUNNAH, "সাদাকাহ", "Charity",
            "সামান্য হলেও কিছু দান করুন", "Give something, however small", "Quran 2:261", false),

        // ---------- আযকার / কুরআন / যিকির ----------
        PmItem("azkar.m", PmSlot.MORNING, PmKind.SUNNAH, PmCat.AZKAR, "সকালের আযকার", "Morning Azkar",
            "ফজরের পর সকালের যিকির ও দুআ", "Morning remembrance after Fajr", "Quran 33:41-42"),
        PmItem("azkar.e", PmSlot.EVENING, PmKind.SUNNAH, PmCat.AZKAR, "সন্ধ্যার আযকার", "Evening Azkar",
            "আসরের পর থেকে মাগরিব পর্যন্ত সন্ধ্যার যিকির", "Evening remembrance between Asr and Maghrib", "Quran 33:41-42"),
        PmItem("quran.read", PmSlot.MORNING, PmKind.NAFL, PmCat.QURAN, "কুরআন তিলাওয়াত", "Quran Reading",
            "আজকের লক্ষ্য অনুযায়ী কুরআন পড়ুন", "Read Quran according to today's target", "Quran 73:4"),
        PmItem("dhikr.daily", PmSlot.DAY, PmKind.NAFL, PmCat.DHIKR, "দৈনিক যিকির", "Daily Dhikr",
            "তাসবিহ কাউন্টারে আজকের লক্ষ্য পূরণ করুন", "Reach today's target on the Tasbih counter", "Quran 33:41"),

        // ---------- সুন্নাহ জীবনযাপন ----------
        PmItem("sunnah.miswak", null, PmKind.SUNNAH, PmCat.SUNNAH, "মিসওয়াক ব্যবহার", "Using Miswak",
            "মুখের পরিচ্ছন্নতা ও আল্লাহর সন্তুষ্টির উপায়।", "Cleanses the mouth and pleases the Lord.", "Sahih al-Bukhari 887", true, "lifestyle"),
        PmItem("sunnah.righthand", null, PmKind.SUNNAH, PmCat.SUNNAH, "ডান হাতে খাওয়া", "Eating with the right hand",
            "খাওয়া ও পান করা ডান হাতে।", "Eat and drink with the right hand.", "Sahih al-Bukhari 5376", true, "lifestyle"),
        PmItem("sunnah.bismillah", null, PmKind.SUNNAH, PmCat.SUNNAH, "খাওয়ার আগে বিসমিল্লাহ", "Bismillah before eating",
            "খাওয়া শুরুর আগে আল্লাহর নাম নিন।", "Mention Allah's name before you begin eating.", "Sahih al-Bukhari 5376", true, "lifestyle"),
        PmItem("sunnah.moderation", null, PmKind.SUNNAH, PmCat.SUNNAH, "পরিমিত খাওয়া", "Eating in moderation",
            "পেটের এক-তৃতীয়াংশ খাবার, এক-তৃতীয়াংশ পানি ও এক-তৃতীয়াংশ শ্বাসের জন্য।",
            "A third for food, a third for drink and a third for breath.", "Quran 7:31; Jami' at-Tirmidhi 2380", true, "lifestyle"),
        PmItem("sunnah.salam", null, PmKind.SUNNAH, PmCat.SUNNAH, "সালাম দেওয়া", "Greeting with Salam",
            "পরিচিত-অপরিচিত সবাইকে সালাম দিন, সালাম ছড়িয়ে দিন।", "Spread salam among people you know and don't know.", "Sahih Muslim 54", true, "lifestyle"),
        PmItem("sunnah.smile", null, PmKind.SUNNAH, PmCat.SUNNAH, "মুচকি হাসি", "Smiling at others",
            "ভাইয়ের সামনে হাসিমুখে থাকাও সাদাকাহ।", "Smiling at your brother is a form of charity.", "Jami' at-Tirmidhi 1956", true, "lifestyle"),
        PmItem("sunnah.sleepright", PmSlot.SLEEP, PmKind.SUNNAH, PmCat.SUNNAH, "ডান কাতে ঘুমানো", "Sleeping on the right side",
            "অজু করে ডান কাতে শুয়ে ঘুমান।", "Make wudu and lie down on your right side.", "Sahih al-Bukhari 247", true, "lifestyle"),
        PmItem("sunnah.clean", null, PmKind.SUNNAH, PmCat.SUNNAH, "পরিচ্ছন্নতা বজায় রাখা", "Maintaining cleanliness",
            "শরীর, পোশাক ও পরিবেশ পরিচ্ছন্ন রাখুন।", "Keep your body, clothes and surroundings clean.", "Sahih Muslim 223", true, "lifestyle"),
        PmItem("sunnah.family", PmSlot.EVENING, PmKind.SUNNAH, PmCat.SUNNAH, "আত্মীয়তার সম্পর্ক রক্ষা", "Maintaining family ties",
            "পরিবার ও আত্মীয়ের খোঁজ নিন, সম্পর্ক জোড়া রাখুন।", "Check on family and relatives; keep the ties alive.", "Sahih al-Bukhari 5985", true, "lifestyle"),
        PmItem("sunnah.truth", null, PmKind.SUNNAH, PmCat.SUNNAH, "সত্য কথা বলা", "Speaking truthfully",
            "সত্যবাদিতা নেক কাজের দিকে নিয়ে যায়।", "Truthfulness leads to righteousness.", "Sahih al-Bukhari 6094", true, "lifestyle"),

        // ---------- তাযকিয়াহ: আত্মসংযম ----------
        PmItem("tz.gaze", null, PmKind.FARD, PmCat.CONTROL, "দৃষ্টি নিচু রাখা", "Lower your gaze",
            "হারাম দৃষ্টি থেকে চোখ ফিরিয়ে নিন।", "Turn your eyes away from what is forbidden.", "Quran 24:30", true, "tazkiyah"),
        PmItem("tz.content", null, PmKind.FARD, PmCat.CONTROL, "অনুপযুক্ত কনটেন্ট এড়ানো", "Avoid inappropriate content",
            "যা অন্তরকে কলুষিত করে তা দেখা ও শোনা থেকে বিরত থাকুন।", "Stay away from what harms the heart.", "Quran 23:3", true, "tazkiyah"),
        PmItem("tz.social", null, PmKind.SUNNAH, PmCat.CONTROL, "অপ্রয়োজনীয় সোশ্যাল মিডিয়া এড়ানো", "Avoid unnecessary social media",
            "যা আপনার কাজে আসে না তা ছেড়ে দেওয়া ইসলামের সৌন্দর্য।", "Leaving what doesn't concern you is part of good Islam.", "Jami' at-Tirmidhi 2317", true, "tazkiyah"),
        PmItem("tz.anger", null, PmKind.SUNNAH, PmCat.CONTROL, "রাগ নিয়ন্ত্রণ", "Control anger",
            "প্রকৃত শক্তিশালী সে, যে রাগের সময় নিজেকে সামলায়।", "The strong one is who controls himself in anger.", "Sahih al-Bukhari 6114", true, "tazkiyah"),
        PmItem("tz.backbite", null, PmKind.FARD, PmCat.CHARACTER, "গীবত থেকে বিরত থাকা", "Avoid backbiting",
            "কারও অনুপস্থিতিতে তার দোষ আলোচনা করবেন না।", "Don't speak ill of someone behind their back.", "Quran 49:12", true, "tazkiyah"),
        PmItem("tz.lying", null, PmKind.FARD, PmCat.CHARACTER, "মিথ্যা থেকে বিরত থাকা", "Avoid lying",
            "ছোট-বড় সব মিথ্যা বর্জন করুন।", "Avoid lying, big or small.", "Sahih al-Bukhari 6094", true, "tazkiyah"),
        PmItem("tz.patience", null, PmKind.SUNNAH, PmCat.CHARACTER, "ধৈর্য ধারণ", "Practice patience",
            "কষ্ট ও পরীক্ষায় সবর করুন।", "Be patient in hardship and trial.", "Quran 2:153", true, "tazkiyah"),
        PmItem("tz.forgive", null, PmKind.NAFL, PmCat.CHARACTER, "অন্যকে ক্ষমা করা", "Forgive others",
            "ক্ষমা করুন, আল্লাহও আপনাকে ক্ষমা করুন।", "Pardon others, hoping Allah pardons you.", "Quran 24:22", true, "tazkiyah"),
        PmItem("tz.help", null, PmKind.NAFL, PmCat.CHARACTER, "কাউকে সাহায্য করা", "Help someone",
            "আল্লাহ বান্দাকে সাহায্য করেন, যতক্ষণ সে তার ভাইকে সাহায্য করে।", "Allah helps a servant as long as he helps his brother.", "Sahih Muslim 2699", true, "tazkiyah"),
        PmItem("tawbah.done", PmSlot.SLEEP, PmKind.FARD, PmCat.TAWBAH, "ভুলের জন্য তাওবাহ", "Repent for mistakes",
            "রাতে আন্তরিক তাওবাহ ও ইস্তিগফার করুন।", "Make sincere tawbah and istighfar tonight.", "Quran 66:8", true, "tazkiyah"),

        // ---------- ঘুমের আগের আমল (ঐচ্ছিক) ----------
        PmItem("sleep.wudu", PmSlot.SLEEP, PmKind.SUNNAH, PmCat.SUNNAH, "ঘুমের আগে অজু", "Wudu before sleep",
            "নামাজের অজুর মতো অজু করে শোয়া।", "Make wudu as for prayer before lying down.", "Sahih al-Bukhari 247", false),
        PmItem("sleep.quls", PmSlot.SLEEP, PmKind.SUNNAH, PmCat.SUNNAH, "আয়াতুল কুরসি ও তিন কুল", "Ayatul Kursi & the three Quls",
            "ঘুমের আগে পড়ে হাতে ফুঁ দিয়ে শরীরে হাত বুলান।", "Recite before sleep, blow into your palms and wipe over the body.", "Sahih al-Bukhari 5017; 2311", false),

        // ---------- নৈশ তাওবাহ চেকলিস্ট ----------
        PmItem("tw.reflect", null, PmKind.SUNNAH, PmCat.TAWBAH, "আজকের দিনের আত্মসমালোচনা", "Reflect on today",
            "সারা দিনে কী করেছি, ভেবে দেখুন।", "Look back honestly at your day.", "", false, "tawbah_check"),
        PmItem("tw.sins", null, PmKind.SUNNAH, PmCat.TAWBAH, "গুনাহ ও বদ-অভ্যাস চিহ্নিত করা", "Identify sins and bad habits",
            "কোন ভুলগুলো বারবার হচ্ছে তা চিনে নিন।", "Notice which mistakes keep repeating.", "", false, "tawbah_check"),
        PmItem("tw.istighfar", null, PmKind.SUNNAH, PmCat.TAWBAH, "ক্ষমা প্রার্থনা (ইস্তিগফার)", "Seek forgiveness",
            "আল্লাহর কাছে সব ভুলের জন্য ক্ষমা চান।", "Ask Allah to forgive all your mistakes.", "", false, "tawbah_check"),
        PmItem("tw.intent", null, PmKind.SUNNAH, PmCat.TAWBAH, "আগামীকাল ভালো করার নিয়ত", "Intend to improve tomorrow",
            "গুনাহ ছেড়ে দেওয়ার দৃঢ় সংকল্প করুন।", "Resolve firmly to leave the sin.", "", false, "tawbah_check"),
        PmItem("tw.forgive", null, PmKind.NAFL, PmCat.TAWBAH, "অন্যকে ক্ষমা ও অন্তর পরিষ্কার", "Forgive others, clear the heart",
            "মনের ভেতরের ঘৃণা ও অভিমান দূর করুন।", "Let go of hatred and grudges.", "Quran 24:22", false, "tawbah_check")
    )

    fun byId(id: String): PmItem? = items.firstOrNull { it.id == id }
    fun counted(): List<PmItem> = items.filter { it.counted }
    fun inSlot(s: PmSlot): List<PmItem> = items.filter { it.slot == s }
    fun inGroup(g: String): List<PmItem> = items.filter { it.group == g }
    val FARD_SALAH: List<PmItem> get() = items.filter { it.id.startsWith("salah.") }
}
