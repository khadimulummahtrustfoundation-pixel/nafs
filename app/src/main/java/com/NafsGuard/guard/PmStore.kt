package com.NafsGuard.guard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Practicing Muslim এর সব সেভ করা ডেটা (SharedPreferences "practicing_muslim")।
 * প্রতিদিনের জন্য আলাদা রেকর্ড: d_yyyy-MM-dd = {"done":[id..], "cnt":{key:n}, "pages":n, "rating":n}
 * নতুন দিন শুরু হলে নতুন রেকর্ড; পুরোনো রেকর্ড মুছে যায় না, তাই হিস্ট্রি থেকে যায়।
 */
object PmStore {
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("practicing_muslim", Context.MODE_PRIVATE)

    fun key(offset: Int = 0): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
    fun today() = key(0)

    private fun load(c: Context, day: String): JSONObject =
        try { JSONObject(sp(c).getString("d_$day", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }

    private fun save(c: Context, day: String, o: JSONObject) {
        sp(c).edit().putString("d_$day", o.toString()).apply()
    }

    // ---------- সম্পন্ন কাজ ----------
    fun doneSet(c: Context, day: String = today()): Set<String> {
        val a = load(c, day).optJSONArray("done") ?: return emptySet()
        val s = HashSet<String>()
        for (i in 0 until a.length()) s.add(a.optString(i))
        return s
    }

    fun isDone(c: Context, id: String, day: String = today()) = doneSet(c, day).contains(id)

    fun setDone(c: Context, id: String, v: Boolean, day: String = today()) {
        val o = load(c, day)
        val s = LinkedHashSet<String>()
        val a = o.optJSONArray("done")
        if (a != null) for (i in 0 until a.length()) s.add(a.optString(i))
        if (v) s.add(id) else s.remove(id)
        val out = JSONArray(); s.forEach { out.put(it) }
        o.put("done", out)
        save(c, day, o)
    }

    // ---------- কাউন্টার (তাসবিহ ইত্যাদি) ----------
    fun count(c: Context, k: String, day: String = today()): Int =
        load(c, day).optJSONObject("cnt")?.optInt(k, 0) ?: 0

    fun setCount(c: Context, k: String, n: Int, day: String = today()) {
        val o = load(c, day)
        val m = o.optJSONObject("cnt") ?: JSONObject()
        m.put(k, if (n < 0) 0 else n)
        o.put("cnt", m)
        save(c, day, o)
    }

    /** "dhikr." দিয়ে শুরু সব কাউন্টারের যোগফল */
    fun dhikrTotal(c: Context, day: String = today()): Int {
        val m = load(c, day).optJSONObject("cnt") ?: return 0
        var t = 0
        val it = m.keys()
        while (it.hasNext()) { val k = it.next(); if (k.startsWith("dhikr.")) t += m.optInt(k, 0) }
        return t
    }

    // ---------- কুরআনের পৃষ্ঠা ও আত্মমূল্যায়ন ----------
    fun pages(c: Context, day: String = today()) = load(c, day).optInt("pages", 0)
    fun setPages(c: Context, n: Int, day: String = today()) {
        val o = load(c, day); o.put("pages", if (n < 0) 0 else n); save(c, day, o)
    }
    fun rating(c: Context, day: String = today()) = load(c, day).optInt("rating", 0)
    fun setRating(c: Context, n: Int, day: String = today()) {
        val o = load(c, day); o.put("rating", n); save(c, day, o)
    }

    // ---------- লক্ষ্য (কাস্টমাইজ) ----------
    fun quranTarget(c: Context) = sp(c).getInt("quranTarget", 1)
    fun setQuranTarget(c: Context, n: Int) = sp(c).edit().putInt("quranTarget", n).apply()
    fun dhikrTarget(c: Context) = sp(c).getInt("dhikrTarget", 100)
    fun setDhikrTarget(c: Context, n: Int) = sp(c).edit().putInt("dhikrTarget", n).apply()

    // ---------- আরও লক্ষ্য ও পছন্দ ----------
    fun zikrTarget(c: Context, id: String, def: Int) = sp(c).getInt("zt_$id", def)
    fun setZikrTarget(c: Context, id: String, n: Int) = sp(c).edit().putInt("zt_$id", n).apply()
    fun str(c: Context, k: String, def: String) = sp(c).getString(k, def) ?: def
    fun setStr(c: Context, k: String, v: String) = sp(c).edit().putString(k, v).apply()
    /** কুরআনের পাতার সর্বশেষ অবস্থান (১–৬০৪); "পড়া চালিয়ে যান" এর জন্য */
    fun quranPos(c: Context) = sp(c).getInt("quranPos", 0)
    fun setQuranPos(c: Context, n: Int) = sp(c).edit().putInt("quranPos", n.coerceIn(0, 604)).apply()
    fun rmOn(c: Context, k: String) = sp(c).getBoolean("rm_on_$k", false)
    fun setRmOn(c: Context, k: String, v: Boolean) = sp(c).edit().putBoolean("rm_on_$k", v).apply()
    fun rmAuto(c: Context, k: String) = sp(c).getBoolean("rm_auto_$k", true)
    fun setRmAuto(c: Context, k: String, v: Boolean) = sp(c).edit().putBoolean("rm_auto_$k", v).apply()
    fun taskRmOn(c: Context, id: String) = sp(c).getBoolean("rt_on_$id", false)
    fun taskRmTime(c: Context, id: String, defH: Int, defM: Int): Pair<Int, Int> =
        sp(c).getInt("rt_h_$id", defH) to sp(c).getInt("rt_m_$id", defM)
    fun setTaskRm(c: Context, id: String, on: Boolean, h: Int, m: Int) =
        sp(c).edit().putBoolean("rt_on_$id", on).putInt("rt_h_$id", h).putInt("rt_m_$id", m).apply()
    fun rmTime(c: Context, k: String, defH: Int, defM: Int): Pair<Int, Int> =
        sp(c).getInt("rm_h_$k", defH) to sp(c).getInt("rm_m_$k", defM)
    fun setRmTime(c: Context
