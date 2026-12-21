package com.NafsGuard.guard

import android.app.Activity
import android.widget.Toast

/** ফ্রী ট্রায়ালে "আরও" ও "ইবাদত" এর তালিকা দেখা যায়, কিন্তু ভেতরের পেজ খোলে না */
object Trial {
    /** পেজের onCreate থেকে ডাকা হয়; true হলে পেজ বন্ধ করা হয়েছে */
    fun block(a: Activity): Boolean {
        if (!Prefs.isTrial(a)) return false
        Session.keep = false
        LastPage.clear(a)
        val msg = if (Prefs.language(a) == "en") "Get a Premium subscription" else "প্রিমিয়াম সাবস্ক্রিপশন নিন"
        Toast.makeText(a.applicationContext, msg, Toast.LENGTH_LONG).show()
        a.finish()
        return true
    }
}
