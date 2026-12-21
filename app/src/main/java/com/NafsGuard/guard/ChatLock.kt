package com.NafsGuard.guard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

object ChatLock {
    private val apps = linkedMapOf(
        "WhatsApp" to listOf("com.whatsapp", "com.whatsapp.w4b"),
        "imo" to listOf("com.imo.android.imoim"),
        "Messenger" to listOf("com.facebook.orca", "com.facebook.mlite"),
        "Telegram" to listOf("org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.plus")
    )

    private fun sp(c: Context) = c.getSharedPreferences("chatlock", Context.MODE_PRIVATE)
    private fun all(c: Context): Set<String> = sp(c).getStringSet("list", emptySet()) ?: emptySet()
    private fun save(c: Context, s: Set<String>) = sp(c).edit().putStringSet("list", s).apply()

    fun names(c: Context, pkg: String): List<String> {
        val app = apps.entries.firstOrNull { pkg in it.value }?.key ?: return emptyList()
        return all(c).filter { it.startsWith("$app|") }.map { it.substringAfter('|') }
    }

    /** শুধু ওপরের টাইটেল বারের লেখা, নামের সাথে হুবহু মিল */
    fun titleMatches(c: Context, root: AccessibilityNodeInfo, names: List<String>): Boolean {
        val top = c.resources.displayMetrics.heightPixels * 16 / 100
        val r = Rect()
        var count = 0
        fun hit(s: CharSequence?): Boolean {
            val t = s?.toString()?.trim() ?: return false
            return names.any { t.equals(it, true) || t.startsWith("$it\n", true) || t.startsWith("$it,", true) }
        }
        fun walk(n: AccessibilityNodeInfo?, d: Int): Boolean {
            if (n == null || d > 30 || ++count > 600) return false
            n.getBoundsInScreen(r)
            if (n.isVisibleToUser && !n.isEditable && r.bottom <= top &&
                (hit(n.text) || hit(n.contentDescription))) return true
            for (i in 0 until n.childCount) if (walk(n.getChild(i), d + 1)) return true
            return false
        }
        return walk(root, 0)
    }

    fun card(a: Activity, locked: Boolean, refresh: () -> Unit): View {
        val card = Ui.dcard(a)
        val list = all(a).sorted()
        card.addView(Ui.sectionHeader(a, "lock", "চ্যাট ও গ্রুপ লক", "${list.size}টি"))
        card.addView(Ui.note(a, "যে চ্যাট বা গ্রুপ যোগ করবেন, সেটা খুললেই পেছনে চলে যাবে। গার্ড চালু থাকতে হবে।"))
        card.addView(Ui.dbutton(a, "+ চ্যাট বা গ্রুপ যোগ করুন") { pickApp(a, refresh) })
        list.forEach { item ->
            val app = item.substringBefore('|')
            val name = item.substringAfter('|')
            card.addView(Ui.dtext(a, "$name  •  $app", 15f, true).apply { setPadding(0, 24, 0, 8) })
            card.addView(Ui.dbutton(a, "সরান", true) {
                if (locked) Toast.makeText(a, "লক চলাকালীন সরানো যাবে না", Toast.LENGTH_SHORT).show()
                else { save(a, all(a) - item); refresh() }
            })
        }
        return card
    }

    private fun pickApp(a: Activity, refresh: () -> Unit) {
        val keys = apps.keys.toTypedArray()
        AlertDialog.Builder(a).setTitle("কোন অ্যাপ?")
            .setItems(keys) { _, i -> askName(a, keys[i], refresh) }.show()
    }

    private fun askName(a: Activity, app: String, refresh: () -> Unit) {
        val input = Ui.dedit(a, "চ্যাট বা গ্রুপের হুবহু নাম")
        AlertDialog.Builder(a).setTitle(app).setView(input)
            .setPositiveButton("লক করুন") { _, _ ->
                val n = input.text.toString().trim()
                if (n.isNotEmpty()) { save(a, all(a) + "$app|$n"); refresh() }
            }
            .setNegativeButton("বাতিল", null).show()
    }
}
