package com.NafsGuard.guard

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import java.util.Calendar

/** Premium Daily Challenge: ধাপ ৬ — ইতিহাস (আগের দিনের চ্যালেঞ্জ, দৈনিক %, সাপ্তাহিক ও মাসিক অগ্রগতি) */
object DailyChallengeHistory {
    private val WD_BN = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")
    private val WD_EN = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    private val MO_BN = arrayOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    private val MO_EN = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    private fun cal(offset: Int) = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }

    /** সেদিনের (সম্পন্ন, মোট); চ্যালেঞ্জ বাছাই না হলে মোট ০ */
    private fun stat(c: Context, offset: Int): Pair<Int, Int> {
        val day = PmStore.key(offset)
        val ids = PmStore.challengeIds(c, day).filter { DailyChallengeData.byId(it) != null }
        if (ids.isEmpty()) return 0 to 0
        val done = PmStore.doneSet(c, day)
        return ids.count { it in done } to ids.size
    }

    private fun range(c: Context, days: Int): Triple<Int, Int, Int> {
        var d = 0; var t = 0
        for (off in -(days - 1)..0) { val s = stat(c, off); d += s.first; t += s.second }
        return Triple(d, t, if (t == 0) 0 else d * 100 / t)
    }

    fun section(c: Context): LinearLayout {
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val bn = PmUi.bn(c)
        fun full(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, top) }

        root.addView(PmUi.tv(c, PmUi.tr(c, "ইতিহাস", "History"), 17f, PmUi.GREEN, true), full(18))

        // সাপ্তাহিক ও মাসিক অগ্রগতি
        val prog = PmUi.card(c, 10)
        fun row(title: String, r: Triple<Int, Int, Int>) {
            val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            line.addView(PmUi.tv(c, title, 14f, PmUi.TXT, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            line.addView(PmUi.tv(c, PmUi.dg(c, "${r.first}/${r.second} · ${r.third}%"), 13f, PmUi.GOLD, true))
            prog.addView(line, full(8))
            prog.addView(PmUi.bar(c, if (r.second == 0) 0f else r.first.toFloat() / r.second, PmUi.GREEN, 8), full(6))
        }
        row(PmUi.tr(c, "সাপ্তাহিক (শেষ ৭ দিন)", "Weekly (last 7 days)"), range(c, 7))
        row(PmUi.tr(c, "মাসিক (শেষ ৩০ দিন)", "Monthly (last 30 days)"), range(c, 30))
        root.addView(prog)

        // ৭ দিনের বার-চার্ট (আজ সহ)
        val chart = PmUi.card(c, 10)
        chart.addView(PmUi.tv(c, PmUi.tr(c, "দৈনিক সম্পন্নের হার", "Daily completion"), 13f, PmUi.TXT2))
        val offs = (-6..0).toList()
        chart.addView(PmUi.barChart(
            c,
            offs.map { (if (bn) WD_BN else WD_EN)[cal(it)[Calendar.DAY_OF_WEEK] - 1] },
            offs.map { val s = stat(c, it); if (s.second == 0) 0f else s.first.toFloat() / s.second }
        ))
        root.addView(chart)

        // আগের দিনগুলোর বিস্তারিত (গতকাল থেকে ৭ দিন পর্যন্ত)
        var any = false
        for (off in -1 downTo -7) {
            val s = stat(c, off)
            if (s.second == 0) continue
            any = true
            val day = PmStore.key(off)
            val done = PmStore.doneSet(c, day)
            val k = cal(off)
            val head = (if (bn) WD_BN else WD_EN)[k[Calendar.DAY_OF_WEEK] - 1] + ", " + k[Calendar.DAY_OF_MONTH] + " " + (if (bn) MO_BN else MO_EN)[k[Calendar.MONTH]]
            val pct = s.first * 100 / s.second
            val card = PmUi.card(c, 10)
            val top = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            top.addView(PmUi.tv(c, PmUi.dg(c, head), 14f, PmUi.TXT, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            top.addView(PmUi.tv(c, PmUi.dg(c, "$pct%"), 13f, if (pct == 100) PmUi.GOLD else PmUi.GREEN, true))
            card.addView(top)
            PmStore.challengeIds(c, day).mapNotNull { DailyChallengeData.byId(it) }.forEach { ch ->
                val ok = ch.id in done
                val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                line.addView(PmUi.tv(c, if (ok) "✓" else "○", 14f, if (ok) PmUi.GREEN else PmUi.TXT2, true), LinearLayout.LayoutParams(PmUi.dp(c, 22), ViewGroup.LayoutParams.WRAP_CONTENT))
                line.addView(PmUi.tv(c, PmUi.tr(c, ch.bn, ch.en), 13f, if (ok) PmUi.TXT else PmUi.TXT2))
                card.addView(line, full(6))
            }
            root.addView(card)
        }
        if (!any) {
            val empty = PmUi.card(c, 10)
            empty.addView(PmUi.tv(c, PmUi.tr(c, "আগের দিনের কোনো চ্যালেঞ্জ এখনো নেই। আগামীকাল থেকে এখানে ইতিহাস দেখা যাবে।", "No past challenges yet. History will appear here from tomorrow."), 13f, PmUi.TXT2))
            root.addView(empty)
        }
        return root
    }
}
