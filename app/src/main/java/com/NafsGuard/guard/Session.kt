package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.content.Intent

// অ্যাপ খোলার সময়কার সেশন (মেমরিতে থাকে; অ্যাপ থেকে বের হলে মুছে যায়)
object Session {
    @Volatile var unlocked = false   // এই খোলায় লগইন হয়েছে কিনা
    @Volatile var keep = false       // সেটিংস/অনুমতির স্ক্রিনে যাওয়ার সময় সেশন ধরে রাখা
    @Volatile var started = 0        // কয়টি অ্যাপ-স্ক্রিন এখন দৃশ্যমান (এক স্ক্রিন থেকে আরেকটিতে গেলে লক হবে না)
}

/** ভেতরের যে পেজ খোলা অবস্থায় অ্যাপ থেকে বের হওয়া হয়েছে, সেটি মনে রাখা; আবার খুললে সরাসরি সেখানে যাওয়া */
object LastPage {
    private fun sp(c: Context) = c.getSharedPreferences("ui", Context.MODE_PRIVATE)
    fun set(c: Context, v: String) { sp(c).edit().putString("lastPage", v).apply() }
    fun clear(c: Context) { sp(c).edit().remove("lastPage").apply() }

    /** মূল স্ক্রিন থেকে ডাকা হয়: সংরক্ষিত পেজ থাকলে সেটি খোলে */
    fun reopen(a: Activity): Boolean {
        val v = sp(a).getString("lastPage", null) ?: return false
        val i = when {
            v.startsWith("more:") -> Intent(a, MoreActivity::class.java).putExtra(MoreActivity.EXTRA, v.removePrefix("more:"))
            v.startsWith("pm:") -> Intent(a, PmActivity::class.java).putExtra(PmActivity.EXTRA, v.removePrefix("pm:"))
            v == "quran" -> Intent(a, QuranActivity::class.java)
            else -> return false
        }
        return try { a.startActivity(i); true } catch (e: Exception) { false }
    }
}
