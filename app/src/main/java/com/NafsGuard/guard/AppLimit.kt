package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.Toast
import java.util.Calendar

object AppLimit {
    private class Rule(val limit: Int, val from: Int, val to: Int) // মিনিট; -1 = নেই

    private fun sp(c: Context) = c.getSharedPreferences("applimit", Context.MODE_PRIVATE)
    private fun rule(c: Context, p: String): Rule? {
        val x = sp(c).getString(p, null)?.split(",")?.map { it.toInt() } ?: return null
        return Rule(x[0], x[1], x[2])
    }
    private fun put(c: Context, p: String, r: Rule) = sp(c).edit().putString(p, "${r.limit},${r.from},${r.to}").apply()

    private fun allowed(c: Context) = (c.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager)
        .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.packageName) == AppOpsManager.MODE_ALLOWED

    private var cacheAt = 0L
    private var cache: Map<String, Long> = emptyMap()

    /** আজ রাত ১২টা থেকে প্রতিটি অ্যাপের সময় (ms) */
    private fun usage(c: Context): Map<String, Long> {
        val now = System.currentTimeMillis()
        if (now - cacheAt < 10000) return cache
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val total = HashMap<String, Long>()
        val open = HashMap<String, Long>()
        val seen = HashSet<String>()
        val events = (c.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager).queryEvents(start, now)
        val e = UsageEvents.Event()
        while (events.getNextEvent(e)) {
            val p = e.packageName
            if (e.eventType == 1) { open.getOrPut(p) { e.timeStamp }; seen.add(p) }
            else if (e.eventType == 2) {
                val s = open.remove(p) ?: if (p in seen) null else start
                if (s != null) total[p] = (total[p] ?: 0L) + e.timeStamp - s
                seen.add(p)
            }
        }
        open.forEach { (p, s) -> total[p] = (total[p] ?: 0L) + now - s }
        cacheAt = now
        cache = total
        return total
    }

    private var lastBlock = 0L
    fun check(s: AccessibilityService, pkg: String): Boolean {
        val r = rule(s, pkg) ?: return false
        val cal = Calendar.getInstance()
        val m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val night = r.from >= 0 && (if (r.from <= r.to) m >= r.from && m < r.to else m >= r.from || m < r.to)
        val over = r.limit >= 0 && allowed(s) && (usage(s)[pkg] ?: 0L) >= r.limit * 60000L
        if (!night && !over) return false
        val now = System.currentTimeMillis()
        if (now - lastBlock > 1500) {
            lastBlock = now
            s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            Toast.makeText(s, if (night) "এই সময়ে অ্যাপটি বন্ধ" else "আজকের সময়সীমা শেষ", Toast.LENGTH_SHORT).show()
        }
        return true
    }

    private val handler = Handler(Looper.getMainLooper())
    fun watch(s: AccessibilityService) {
        handler.removeCallbacksAndMessages(null)
        handler.post(object : Runnable {
            override fun run() {
                try {
                    if (Prefs.loggedIn(s)) s.rootInActiveWindow?.packageName?.let { check(s, it.toString()) }
                } catch (e: Throwable) {}
                handler.postDelayed(this, 15000)
            }
        })
    }

    private fun label(c: Context, p: String) = try {
        c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(p, 0)).toString()
    } catch (e: Exception) { p }
    private fun dur(min: Long) = "${min / 60} ঘণ্টা ${min % 60} মিনিট"
    private fun clock(m: Int) = String.format("%d:%02d %s", (m / 60 + 11) % 12 + 1, m % 60, if (m < 720) "AM" else "PM")

    fun card(a: Activity, locked: Boolean, refresh: () -> Unit): View {
        val card = Ui.dcard(a)
        val rules = sp(a).all.keys.sortedBy { label(a, it) }
        card.addView(Ui.sectionHeader(a, "lock", "অ্যাপ সময়সীমা", "${rules.size}টি"))
        if (!allowed(a)) {
            card.addView(Ui.note(a, "দৈনিক সীমা ও স্ক্রিন টাইমের জন্য Usage access অনুমতি দিন।", true))
            card.addView(Ui.dbutton(a, "অনুমতি দিন") { a.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) })
        }
        card.addView(Ui.dbutton(a, "+ অ্যাপ যোগ করুন") { pickApp(a, locked, refresh) })
        rules.forEach { p ->
            val r = rule(a, p) ?: return@forEach
            val parts = mutableListOf<String>()
            if (r.limit >= 0) parts.add("দিনে " + dur(r.limit.toLong()))
            if (r.from >= 0) parts.add("${clock(r.from)} – ${clock(r.to)} বন্ধ")
            card.addView(Ui.dtext(a, "${label(a, p)}\n${parts.joinToString("  •  ")}", 15f, true).apply { setPadding(0, 24, 0, 8) })
            card.addView(Ui.dbutton(a, "সরান", true) {
                if (locked) Toast.makeText(a, "লক চলাকালীন সরানো যাবে না", Toast.LENGTH_SHORT).show()
                else { sp(a).edit().remove(p).apply(); refresh() }
            })
        }
        card.addView(Ui.dbutton(a, "আজকের স্ক্রিন টাইম", true) { screenTime(a) })
        return card
    }

    private fun apps(a: Activity): List<Pair<String, String>> {
        val pm = a.packageManager
        val home = pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }.distinct()
            .filter { it != a.packageName && it != home && it != "com.android.settings" }
            .map { it to label(a, it) }.sortedBy { it.second.lowercase() }
    }

    private fun screenTime(a: Activity) {
        if (!allowed(a)) { Toast.makeText(a, "আগে Usage access অনুমতি দিন", Toast.LENGTH_SHORT).show(); return }
        cacheAt = 0
        val shown = apps(a).toMap()
        val list = usage(a).filter { it.key in shown && it.value >= 60000 }.entries.sortedByDescending { it.value }
        val text = if (list.isEmpty()) "আজ এখনো তেমন ব্যবহার হয়নি।"
            else "মোট: ${dur(list.sumOf { it.value } / 60000)}\n\n" +
                list.joinToString("\n\n") { "${shown[it.key]}\n${dur(it.value / 60000)}" }
        AlertDialog.Builder(a).setTitle("আজকের স্ক্রিন টাইম").setMessage(text).setPositiveButton("ঠিক আছে", null).show()
    }

    private fun pickApp(a: Activity, locked: Boolean, refresh: () -> Unit) {
        val list = apps(a)
        AlertDialog.Builder(a).setTitle("অ্যাপ বেছে নিন")
            .setItems(list.map { it.second }.toTypedArray()) { _, i ->
                val p = list[i].first
                if (locked && rule(a, p) != null) Toast.makeText(a, "লক চলাকালীন বদলানো যাবে না", Toast.LENGTH_SHORT).show()
                else pickType(a, p, refresh)
            }.show()
    }

    private fun pickType(a: Activity, p: String, refresh: () -> Unit) {
        val old = rule(a, p)
        AlertDialog.Builder(a).setTitle(label(a, p))
            .setItems(arrayOf("দিনে কতক্ষণ চালানো যাবে", "কোন সময়ে বন্ধ থাকবে")) { _, i ->
                if (i == 0) TimePickerDialog(a, android.R.style.Theme_Holo_Light_Dialog_NoActionBar, { _, h, m ->
                    put(a, p, Rule(h * 60 + m, old?.from ?: -1, old?.to ?: -1)); refresh()
                }, 1, 0, true).apply { setTitle("ঘণ্টা : মিনিট"); show() }
                else time(a, "কখন থেকে বন্ধ", 22) { from ->
                    time(a, "কখন আবার খুলবে", 6) { to -> put(a, p, Rule(old?.limit ?: -1, from, to)); refresh() }
                }
            }.show()
    }

    private fun time(a: Activity, title: String, hour: Int, done: (Int) -> Unit) {
        TimePickerDialog(a, { _, h, m -> done(h * 60 + m) }, hour, 0, false).apply { setMessage(title); show() }
    }
}
