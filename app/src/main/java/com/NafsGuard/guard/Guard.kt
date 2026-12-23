package com.NafsGuard.guard

import android.content.Context

/**
 * খারাপ শব্দ চেনা: এখন পুরো শব্দ ধরে মেলানো হয় (আগে শব্দের ভেতরের অংশ ধরত, তাই
 * "Essex" বা সাধারণ বাংলা শব্দেও ভুল করে আটকে যেত)।
 */
object Guard {
    private val tokenRe = Regex("[\\p{L}\\p{M}\\p{N}]+")

    // পুরো শব্দ হিসেবে মিললে ব্লক
    private val exact = setOf(
        "sex", "sexy", "xxx", "nsfw", "nude", "nudes", "nudity", "erotic", "erotica",
        "onlyfans", "camgirl", "camgirls", "chudai", "boobs", "blowjob", "handjob",
        "milf", "fetish", "bdsm", "orgy", "bluefilm", "sexvideo", "sexvideos", "sexchat",
        "sextoys", "fap", "fapping",
        "বেটিং", "ক্যাসিনো", "ক্যাসিনু", "জুয়া", "জুয়াড়ি",
        "সেক্স", "সেক্সি", "নগ্ন", "ন্যুড", "চুদাচুদি", "ব্লুফিল্ম"
    )

    // শব্দের শুরু মিললে ব্লক (সাইটের নাম ও রূপভেদ ধরার জন্য, যেমন pornhub, pornography)
    private val prefixes = listOf(
        "porn", "xvideo", "xnxx", "xhamster", "redtube", "brazzers", "youporn",
        "hentai", "onlyfans", "chudai", "camgirl", "পর্ন", "পর্ণ",
        // সেক্স-টয়/শপ বিজ্ঞাপন (যেমন "sextoy.com" — আগে "sex" আলাদা শব্দ না হওয়ায় ধরা পড়ত না)
        "sextoy", "sexshop", "sexdoll", "sexstore", "dildo", "fleshlight",
        // হস্তমৈথুন সংক্রান্ত পোস্ট
        "masturbat", "mastrubat",
        "মাস্টারবে", "মাস্তারবে", "মাষ্টারবে", "হস্তমৈথুন", "সেক্সটয়", "সেক্সডল",
        // কবিরাজ/তান্ত্রিক (বশীকরণ, তাবিজ ইত্যাদির বিজ্ঞাপন) — "কবির" নামটা ধরে না
        "কবিরাজ", "কোবিরাজ", "কবীরাজ", "তান্ত্রিক", "তান্ত্রীক", "তন্ত্রিক",
        "kobiraj", "kabiraj", "kobiraz", "tantrik", "tantrick",
        // জুয়া/বেটিং সাইট (নাম ধরে; "bet" একা বা "alphabet" ধরনের শব্দ ধরা হয় না)
        "casino", "gambl", "betting", "sportsbook", "1xbet", "1xbit", "1win", "melbet", "mostbet",
        "parimatch", "betway", "betwinner", "betpro", "betjili", "betfair", "betano", "bet365", "bet9ja",
        "22bet", "12bet", "linebet", "megapari", "dafabet", "fun88", "888starz",
        "jeetbuzz", "jeetwin", "crickex", "babu88", "krikya", "marvelbet", "bajilive", "baji999",
        "rajabaji", "bajiscore", "six6s", "pinup", "betbhai",
        "বেট৩৬৫", "ওয়ানএক্সবেট", "মেলবেট", "বাজিলাইভ", "ক্রিকেক্স", "বাবু৮৮", "জিতবাজ"
    )

    // "bet365", "22bet", "1xbet" ধরনের নাম (সংখ্যা + bet), "alphabet" ধরে না
    private val betNameRe = Regex("^(bet\\d+|\\d+x?bet|bet\\d+[a-z]{0,3})$")

    private fun combos(a: List<String>, b: List<String>): List<String> = a.flatMap { x -> b.map { "$x $it" } }

    // ইংরেজি ও বাংলা উচ্চারণের একাধিক শব্দের বাক্য — ইউজারের নিজের তালিকার মতোই পাশাপাশি শব্দ মিললে ব্লক
    private val builtinPhrases: Set<String> by lazy {
        val viral = listOf("viral", "ভাইরাল", "ভাইরেল")
        val video = listOf("video", "videos", "vedio", "ভিডিও", "ভিডিয়ো", "ভিডিওর", "ভিডিওস")
        val link = listOf("link", "links", "লিংক", "লিঙ্ক", "লিন্ক", "লিংকস")
        val sexw = listOf("sex", "সেক্স", "সেক্সি")
        val group = listOf("group", "groups", "গ্রুপ", "গ্রুপে")
        val aunty = listOf("aunty", "auntie", "anty", "আন্টি", "আন্টী", "আণ্টি", "আনটি")
        val boudi = listOf("boudi", "boudir", "bou di", "boudhi", "boudy", "বৌদি", "বউদি", "বৌদী", "বউদী", "বৌদির", "বউদির")
        val lover = listOf("lover", "lovers", "লাভার", "লাভারস")
        val imo = listOf("imo", "ইমো")
        val real = listOf("real", "রিয়েল", "রিয়াল")
        val service = listOf("service", "services", "সার্ভিস", "সার্ভিসের")
        val hot = listOf("hot", "হট")
        val coll = listOf("collection", "collections", "কালেকশন", "কালেকসন", "কালেকশনস")
        val all = LinkedHashSet<String>()
        all += combos(viral, video)
        all += combos(combos(viral, video), link)
        all += combos(viral, link)
        all += combos(sexw, group)
        all += combos(aunty, lover)
        all += combos(boudi, lover)
        all += combos(imo, sexw)
        all += combos(real, service)
        all += combos(hot, coll)
        all
    }

    private fun allWords(c: Context): Set<String> = Prefs.words(c) + builtinPhrases

    // অতি-সাধারণ বাংলা/ইংরেজি শব্দ যা ভুলবশত ব্লক-তালিকায় যোগ হলে স্বাভাবিক লেখাও
    // ব্লক হয়ে যায় (যেমন "পারে", "না", "আছে")। এই শব্দগুলো নিজের ব্লক-তালিকায়
    // যোগ করতে দেওয়া হয় না।
    private val commonWords = setOf(
        "না", "হয়", "হবে", "হবো", "করে", "করি", "করব", "করবে", "পারে", "পারি",
        "পারব", "পারবে", "আছে", "নেই", "থেকে", "সাথে", "দিয়ে", "নিয়ে", "কিন্তু",
        "এবং", "অথবা", "তাই", "যদি", "তবে", "এখন", "তখন", "আমি", "তুমি", "সে",
        "আমরা", "তোমরা", "তারা", "এই", "ওই", "সেই", "যে", "কি", "কেন", "কীভাবে",
        "the", "and", "for", "are", "but", "not", "you", "all", "can", "has",
        "was", "were", "with", "that", "this", "from", "have", "will"
    )

    fun isCommonWord(w: String): Boolean = wtok(w).let { it.size == 1 && it[0] in commonWords }

    // ব্লক-তালিকার শব্দ/বাক্য একবারই ভেঙে মনে রাখা (বিল্ট-ইন বাক্য অনেক, প্রতি স্ক্যানে বারবার ভাঙলে ধীর হবে)
    private val wordTok = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    private fun wtok(w: String): List<String> = wordTok.getOrPut(w) { plain(w) }

    private fun plain(text: String): List<String> =
        tokenRe.findAll(text.lowercase()).map { it.value }.toList()

    // "p o r n" ধরনের ফাঁক দিয়ে লেখা ধরতে একক অক্ষরের সারি জোড়া লাগানো
    private fun tokens(text: String): List<String> {
        val base = plain(text)
        val extra = ArrayList<String>()
        val run = StringBuilder()
        var cnt = 0
        for (t in base + "") {
            if (t.length == 1) {
                run.append(t); cnt++
            } else {
                if (cnt >= 3) extra.add(run.toString())
                run.setLength(0); cnt = 0
            }
        }
        return base + extra
    }

    private fun containsSeq(tk: List<String>, seq: List<String>): Boolean {
        if (seq.isEmpty() || seq.size > tk.size) return false
        for (i in 0..(tk.size - seq.size)) {
            var ok = true
            for (j in seq.indices) {
                if (tk[i + j] != seq[j]) { ok = false; break }
            }
            if (ok) return true
        }
        return false
    }

    private fun tokenBad(c: Context, t: String, custom: Set<String>): Boolean {
        if (t in exact) return true
        if (prefixes.any { t.startsWith(it) }) return true
        if (betNameRe.matches(t)) return true
        for (w in custom) {
            val wt = wtok(w)
            if (wt.size == 1) {
                val x = wt[0]
                if (t == x || (x.length >= 5 && t.startsWith(x))) return true
            }
        }
        return false
    }

    /** পেজের লেখায় কতবার খারাপ শব্দ আছে (পেজ স্ক্যানের জন্য) */
    fun badCount(c: Context, text: String): Int {
        if (!Prefs.wordGuard(c)) return 0
        if (text.isBlank()) return 0
        val tk = tokens(text)
        if (tk.isEmpty()) return 0
        val custom = allWords(c)
        var n = tk.count { tokenBad(c, it, custom) }
        for (w in custom) {
            val wt = wtok(w)
            if (wt.size > 1 && containsSeq(tk, wt)) n++
        }
        return n
    }

    /**
     * টেক্সট বক্সের জন্য: পুরো লেখা না মুছে শুধু খারাপ শব্দ(গুলো) বাদ দিয়ে বাকি লেখা ফেরত দেয়।
     * "p o r n" ধরনের ফাঁকা-অক্ষর এবং একাধিক শব্দের ব্লক-বাক্যও সরানো হয়।
     */
    fun removeBad(c: Context, text: String): String {
        if (!Prefs.wordGuard(c)) return text
        val ms = tokenRe.findAll(text).toList()
        if (ms.isEmpty()) return text
        val custom = allWords(c)
        val del = BooleanArray(ms.size)

        for (i in ms.indices) if (tokenBad(c, ms[i].value.lowercase(), custom)) del[i] = true

        // একাধিক শব্দের ব্লক-বাক্য
        for (w in custom) {
            val wt = wtok(w)
            if (wt.size < 2) continue
            for (i in 0..(ms.size - wt.size)) {
                var ok = true
                for (j in wt.indices) if (ms[i + j].value.lowercase() != wt[j]) { ok = false; break }
                if (ok) for (j in wt.indices) del[i + j] = true
            }
        }

        // ফাঁক দিয়ে লেখা একক অক্ষরের সারি (যেমন "p o r n")
        var i = 0
        while (i < ms.size) {
            if (ms[i].value.length == 1) {
                var j = i
                while (j + 1 < ms.size && ms[j + 1].value.length == 1 &&
                    text.substring(ms[j].range.last + 1, ms[j + 1].range.first).isBlank()) j++
                if (j - i + 1 >= 3) {
                    val joined = (i..j).joinToString("") { ms[it].value.lowercase() }
                    if (tokenBad(c, joined, custom)) for (k in i..j) del[k] = true
                }
                i = j + 1
            } else i++
        }

        if (del.none { it }) return text
        val sb = StringBuilder()
        var pos = 0
        for (k in ms.indices) {
            if (!del[k]) continue
            sb.append(text, pos, ms[k].range.first)
            pos = ms[k].range.last + 1
            // শব্দ সরানোর পর দুই ফাঁক পাশাপাশি হলে একটা বাদ
            if (sb.isNotEmpty() && sb.last().isWhitespace() && pos < text.length && text[pos].isWhitespace()) pos++
        }
        sb.append(text, pos, text.length)
        return sb.toString()
    }

    fun isBad(c: Context, text: String): Boolean {
        if (!Prefs.wordGuard(c)) return false
        if (text.isBlank()) return false
        val tk = tokens(text)
        if (tk.isEmpty()) return false
        if (tk.any { it in exact }) return true
        if (tk.any { t -> prefixes.any { t.startsWith(it) } }) return true
        if (tk.any { betNameRe.matches(it) }) return true
        // ইউজারের নিজের যোগ করা শব্দ: পুরো শব্দ মিললে (৫+ অক্ষরের হলে শুরু মিললেও)
        for (w in allWords(c)) {
            val wt = wtok(w)
            if (wt.isEmpty()) continue
            if (wt.size == 1) {
                val x = wt[0]
                if (tk.any { it == x || (x.length >= 5 && it.startsWith(x)) }) return true
            } else if (containsSeq(tk, wt)) return true
        }
        return false
    }
}
