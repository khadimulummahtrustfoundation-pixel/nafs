package com.NafsGuard.guard

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import java.util.Calendar
import kotlin.math.roundToInt

/** আজকের অ্যাপ ব্যবহারের সময়: ছোট কার্ড, তালিকা ভেতরে স্ক্রল হয় */
object ScreenTime {
    private fun allowed(c: Context): Boolean {
        val ops = c.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun today(c: Context): Map<String, Long> {
        val now = System.currentTimeMillis()
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val events = (c.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager).queryEvents(start, now)
        val open = HashMap<String, Long>()
        val seen = HashSet<String>()
        val total = HashMap<String, Long>()
        fun close(p: String, from: Long, to: Long) { total[p] = (total[p] ?: 0L) + (to - from) }
        val e = UsageEvents.Event()
        @Suppress("DEPRECATION")
        while (events.getNextEvent(e)) {
            val p = e.packageName
            when (e.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> { seen.add(p); if (p !in open) open[p] = e.timeStamp }
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    // মাঝরাতের আগে থেকে খোলা থাকলে রাত ১২টা থেকে গোনা হবে
                    val from = open.remove(p) ?: if (p !in seen) start else null
                    seen.add(p)
                    if (from != null) close(p, from, e.timeStamp)
                }
                16 -> { for ((k, v) in open) close(k, v, e.timeStamp); open.clear() }   // স্ক্রিন বন্ধ
            }
        }
        for ((k, v) in open) close(k, v, now)
        return total
    }

    private fun fmt(c: Context, ms: Long): String {
        val m = ms / 60000
        val en = Prefs.language(c) == "en"
        val s = if (m >= 60) "${m / 60}${if (en) "h" else " ঘণ্টা"} ${m % 60}${if (en) "m" else " মিনিট"}"
                else "$m${if (en) "m" else " মিনিট"}"
        return digits(c, s)
    }

    private fun digits(c: Context, s: String) = if (Prefs.language(c) == "en") s
        else s.map { if (it in '0'..'9') "০১২৩৪৫৬৭৮৯"[it - '0'] else it }.joinToString("")

    fun card(a: Activity): View {
        val c: Context = a
        val card = Ui.dcard(c)
        val ok = allowed(c)
        card.addView(Ui.sectionHeader(c, "apps", "অ্যাপ ব্যবহারের সময়"))
        card.addView(Ui.toggleRow(c, "key", "ব্যবহারের তথ্য দেখার অনুমতি", if (ok) null else "স্ক্রিন টাইম দেখতে চালু করুন", ok) {
            try { a.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } catch (e: Exception) {}
        })
        if (!ok) return card

        val list = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val scroll = object : ScrollView(c) {
            override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                // ভেতরের তালিকা স্ক্রল করার সময় বাইরের পেজ যেন না নড়ে
                if (canScrollVertically(1) || canScrollVertically(-1)) parent.requestDisallowInterceptTouchEvent(true)
                return super.onInterceptTouchEvent(ev)
            }
        }
        scroll.addView(list)
        val total = Ui.dtext(c, "…", 22f, true, Ui.TXT)
        val strip = LinearLayout(c)
        card.addView(Ui.dtext(c, "আজ মোট", 12f, false, Ui.TXT2))
        card.addView(total)
        card.addView(strip, LinearLayout.LayoutParams(-1, Ui.dp(c, 10)).apply { topMargin = Ui.dp(c, 8); bottomMargin = Ui.dp(c, 6) })
        card.addView(scroll)

        Thread {
            val pm = c.packageManager
            val rows = try {
                today(c).filter { it.value >= 60000 && pm.getLaunchIntentForPackage(it.key) != null }
                    .entries.sortedByDescending { it.value }.map { it.key to it.value }
            } catch (e: Exception) { emptyList() }
            a.runOnUiThread {
                val sum = rows.sumOf { it.second }
                if (sum == 0L) { list.addView(Ui.dtext(c, "আজ এখনো কোনো হিসাব নেই", 12.5f, false, Ui.TXT2)); return@runOnUiThread }
                val colors = intArrayOf(Ui.NEON, Ui.SKY, Ui.AMBER, Ui.CYAN)
                total.text = fmt(c, sum)
                // ওপরের এক লাইনের গ্রাফ: সব অ্যাপের ভাগ একসাথে
                rows.forEachIndexed { i, r ->
                    strip.addView(View(c).apply { setBackgroundColor(colors[minOf(i, 3)]) },
                        LinearLayout.LayoutParams(0, -1, r.second.toFloat()).apply { marginEnd = Ui.dp(c, 1) })
                }
                rows.forEachIndexed { i, (pkg, ms) ->
                    val info = try { pm.getApplicationInfo(pkg, 0) } catch (e: Exception) { return@forEachIndexed }
                    val pct = ms * 100f / sum
                    val color = colors[minOf(i, 3)]
                    val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
                    mid.addView(LinearLayout(c).apply {
                        addView(Ui.dtext(c, pm.getApplicationLabel(info).toString(), 13.5f, true, Ui.TXT).apply { maxLines = 1 },
                            LinearLayout.LayoutParams(0, -2, 1f))
                        addView(Ui.dtext(c, fmt(c, ms), 12f, false, Ui.TXT2), LinearLayout.LayoutParams(-2, -2))
                    })
                    mid.addView(LinearLayout(c).apply {
                        gravity = Gravity.CENTER_VERTICAL
                        addView(ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal).apply {
                            max = 1000; progress = (pct * 10).toInt()
                            progressTintList = ColorStateList.valueOf(color)
                        }, LinearLayout.LayoutParams(0, Ui.dp(c, 8), 1f))
                        val label = if (pct < 1f) "<1%" else "${pct.roundToInt()}%"
                        addView(Ui.dtext(c, digits(c, label), 12f, true, color).apply { gravity = Gravity.END },
                            LinearLayout.LayoutParams(Ui.dp(c, 42), -2))
                    })
                    list.addView(LinearLayout(c).apply {
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, Ui.dp(c, 6), 0, Ui.dp(c, 6))
                        addView(ImageView(c).apply { setImageDrawable(pm.getApplicationIcon(info)) },
                            LinearLayout.LayoutParams(Ui.dp(c, 34), Ui.dp(c, 34)))
                        addView(mid, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = Ui.dp(c, 10) })
                    })
                }
                // ৫টির বেশি হলে ঠিক ৫ সারির সমান উচ্চতা, বাকিটা স্ক্রল
                if (list.childCount > 5) list.post {
                    scroll.layoutParams = scroll.layoutParams.apply { height = list.getChildAt(4).bottom }
                }
            }
        }.start()
        return card
    }
}
