package com.NafsGuard.guard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.view.View
import android.widget.Toast

object ReelLimit {
    private fun sp(c: Context) = c.getSharedPreferences("reellimit", Context.MODE_PRIVATE)
    private fun today() = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
    fun limit(c: Context) = sp(c).getInt("limit", 0) // 0 = বন্ধ
    fun count(c: Context) = if (sp(c).getString("day", "") == today()) sp(c).getInt("count", 0) else 0
    fun add(c: Context) = sp(c).edit().putInt("count", count(c) + 1).putString("day", today()).apply()
    fun reached(c: Context) = limit(c) > 0 && count(c) >= limit(c)

    fun card(a: Activity, locked: Boolean, refresh: () -> Unit): View {
        val card = Ui.dcard(a)
        val l = limit(a)
        card.addView(Ui.sectionHeader(a, "lock", "রিল স্ক্রল সীমা", if (l == 0) "বন্ধ" else "${count(a)}/$l"))
        card.addView(Ui.note(a, "দিনে কয়টা রিল দেখা যাবে। সীমা শেষ হলে রিল ব্লক হবে। গার্ড চালু থাকতে হবে।"))
        card.addView(Ui.dbutton(a, "সীমা ঠিক করুন") {
            val input = Ui.dedit(a, "দিনে কয়টা রিল (0 = সীমা বন্ধ)")
            input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
            if (l > 0) input.setText(l.toString())
            AlertDialog.Builder(a).setTitle("রিল সীমা").setView(input)
                .setPositiveButton("সেভ করুন") { _, _ ->
                    val v = input.text.toString().trim().toIntOrNull()
                    if (v == null || v < 0) Toast.makeText(a, "সঠিক সংখ্যা লিখুন", Toast.LENGTH_SHORT).show()
                    else if (locked && l > 0 && (v == 0 || v > l)) Toast.makeText(a, "লক চলাকালীন সীমা বাড়ানো যাবে না", Toast.LENGTH_SHORT).show()
                    else { sp(a).edit().putInt("limit", v).apply(); refresh() }
                }
                .setNegativeButton("বাতিল", null).show()
        })
        return card
    }
}
