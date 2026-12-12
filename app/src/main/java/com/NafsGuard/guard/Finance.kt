package com.NafsGuard.guard

import android.content.Context
import android.content.Intent

/**
 * ব্যাংক / মোবাইল ব্যাংকিং অ্যাপ (bKash, Nagad, Rocket, Upay, ব্যাংক অ্যাপ) VPN চালু থাকলে নিজেই খোলে না।
 * তাই দুইভাবে সামলানো হয়:
 *  ১) VPN তৈরির সময় এই অ্যাপগুলোকে VPN-এর বাইরে রাখা (addDisallowedApplication)
 *  ২) এই অ্যাপ সামনে এলে VPN সাময়িক বন্ধ, বের হলে আবার চালু (GuardService দেখে)
 */
object Finance {
    @Volatile var paused = false

    private val known = setOf(
        "com.bKash.customerapp", "com.bkash.customerapp", "com.bKash.agentapp",
        "com.konasl.nagad", "com.dbbl.mbs.apps.main", "com.upay.android",
        "com.bd.upay", "com.tap.tapapp", "com.islamibank.ibbl", "com.dutchbangla.rocket"
    )
    private val words = listOf("bkash", "nagad", "upay", "rocket.mbs", "mbanking", "mobilebanking",
        "internetbanking", "ebanking", "bank")
    private val labelWords = listOf("bkash", "nagad", "rocket", "upay", "bank", "ব্যাংক", "বিকাশ", "নগদ")

    fun isFinance(pkg: String): Boolean {
        if (pkg in known) return true
        val p = pkg.lowercase()
        return words.any { p.contains(it) }
    }

    /** ফোনে ইনস্টল থাকা সব ফাইন্যান্স অ্যাপের package নাম */
    fun installed(c: Context): List<String> {
        val out = LinkedHashSet<String>()
        try {
            val pm = c.packageManager
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            for (ri in pm.queryIntentActivities(i, 0)) {
                val p = ri.activityInfo?.packageName ?: continue
                if (p == c.packageName) continue
                if (isFinance(p)) { out.add(p); continue }
                val l = try { ri.loadLabel(pm).toString().lowercase() } catch (e: Exception) { "" }
                if (l.isNotEmpty() && labelWords.any { l.contains(it) }) out.add(p)
            }
        } catch (e: Exception) {}
        for (k in known) {
            try { c.packageManager.getPackageInfo(k, 0); out.add(k) } catch (e: Exception) {}
        }
        return out.toList()
    }
}
