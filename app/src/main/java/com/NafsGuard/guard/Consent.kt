package com.NafsGuard.guard

import android.app.Activity
import android.app.AlertDialog

/** Play ভার্সন: লক ও Accessibility চালুর আগে পরিষ্কার সম্মতি */
object Consent {
    private fun ask(a: Activity, title: String, msg: String, ok: () -> Unit) {
        AlertDialog.Builder(a).setTitle(title).setMessage(msg).setCancelable(false)
            .setPositiveButton("আমি সম্মত") { _, _ -> ok() }
            .setNegativeButton("না", null).show()
    }

    fun accessibility(a: Activity, ok: () -> Unit) = ask(a, "Accessibility অনুমতি কেন লাগে",
        "Nafs Guard খারাপ শব্দ ও সাইট আটকাতে Accessibility Service দিয়ে স্ক্রিনের লেখা ও খোলা অ্যাপ দেখে, " +
        "প্রয়োজনে স্ক্রিনের ছবি পরীক্ষা করে এবং পেছনে বা হোমে নিয়ে যায়। লক চালু করলে বন্ধ বা আনইনস্টলের " +
        "স্ক্রিনে সতর্ক পর্দা দেখায়। স্ক্রিনের লেখা ফোনেই পরীক্ষা হয়।", ok)
}
