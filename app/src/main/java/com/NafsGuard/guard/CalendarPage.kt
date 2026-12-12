package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.icu.util.IslamicCalendar
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/** "আরও" ট্যাবের ইসলামিক ক্যালেন্ডার: ইংরেজি, বাংলা ও আরবি (হিজরি) তারিখ একসাথে */
object CalendarPage {
    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")
    private val EN = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val BN = arrayOf("বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন", "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র")
    private val AR = arrayOf("مُحَرَّم", "صَفَر", "رَبِيع الأَوَّل", "رَبِيع الآخِر", "جُمَادَى الأُولَى", "جُمَادَى الآخِرَة", "رَجَب", "شَعْبَان", "رَمَضَان", "شَوَّال", "ذُو القَعْدَة", "ذُو الحِجَّة")
    private val AR_BN = arrayOf("মুহাররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ")
    private val WEEK = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")

    private var shown = 0                    // আজ থেকে কত মাস আগে/পরে
    private var picked: Calendar? = null

    private class D(val d: Int, val m: Int, val y: Int)

    private fun bnNum(n: Int) = n.toString().map { '০' + (it - '0') }.joinToString("")
    private fun arNum(n: Int) = n.toString().map { '٠' + (it - '0') }.joinToString("")

    private fun day(y: Int, m: Int, d: Int): Calendar = GregorianCalendar(UTC).apply { clear(); set(y, m, d, 12, 0) }

    /** বাংলাদেশের সংশোধিত বাংলা পঞ্জিকা: ১ বৈশাখ = ১৪ এপ্রিল */
    private fun bangla(g: Calendar): D {
        var y = g.get(Calendar.YEAR)
        if (g.timeInMillis < day(y, Calendar.APRIL, 14).timeInMillis) y--
        var left = ((g.timeInMillis - day(y, Calendar.APRIL, 14).timeInMillis) / 86400000L).toInt()
        val falgun = if (GregorianCalendar().isLeapYear(y + 1)) 30 else 29
        val len = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, falgun, 30)
        var m = 0
        while (left >= len[m]) { left -= len[m]; m++ }
        return D(left + 1, m, y - 593)
    }

    private fun hijri(g: Calendar, adj: Int): D {
        val h = IslamicCalendar(android.icu.util.TimeZone.getTimeZone("UTC"))
        h.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        h.timeInMillis = g.timeInMillis + adj * 86400000L
        return D(h.get(android.icu.util.Calendar.DAY_OF_MONTH), h.get(android.icu.util.Calendar.MONTH), h.get(android.icu.util.Calendar.YEAR))
    }

    private fun special(h: D): String? = when (h.m * 100 + h.d) {
        1 -> "হিজরি নববর্ষ"
        10 -> "আশুরা"
        212 -> "ঈদে মিলাদুন্নবী (১২ রবিউল আউয়াল)"
        626 -> "শবে মেরাজ (আজ দিবাগত রাত)"
        714 -> "শবে বরাত (আজ দিবাগত রাত)"
        801 -> "রমজান শুরু"
        826 -> "শবে কদর তালাশ (২৭ রমজানের রাত)"
        901 -> "ঈদুল ফিতর"
        1109 -> "আরাফার দিন"
        1110 -> "ঈদুল আযহা"
        else -> null
    }

    fun page(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val sp = c.getSharedPreferences("hijri_cal", Context.MODE_PRIVATE)
        // বাংলাদেশে চাঁদ দেখা সাধারণত সৌদির ১ দিন পরে
        val adj = sp.getInt("adj", if (TimeZone.getDefault().id == "Asia/Dhaka") -1 else 0)
        val now = Calendar.getInstance()
        val today = day(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH))
        val first = day(today.get(Calendar.YEAR), today.get(Calendar.MONTH), 1).apply { add(Calendar.MONTH, shown) }
        val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val last = day(first.get(Calendar.YEAR), first.get(Calendar.MONTH), days)
        val sel = picked ?: today

        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

        // বাছাই করা দিনের তিন ভাষার তারিখ
        val h = hijri(sel, adj)
        val b = bangla(sel)
        val info = Ui.dcard(c)
        info.addView(label(c, "${arNum(h.d)} ${AR[h.m]} ${arNum(h.y)} هـ", 22f, Ui.NEON, true))
        info.addView(label(c, "${bnNum(h.d)} ${AR_BN[h.m]} ${bnNum(h.y)} হিজরি", 15f, Ui.TXT, false))
        info.addView(label(c, "${bnNum(b.d)} ${BN[b.m]} ${bnNum(b.y)} বঙ্গাব্দ", 15f, Ui.AMBER, false))
        info.addView(label(c, "${sel.get(Calendar.DAY_OF_MONTH)} ${EN[sel.get(Calendar.MONTH)]} ${sel.get(Calendar.YEAR)}", 15f, Ui.TXT2, false))
        special(h)?.let { info.addView(label(c, it, 14f, Ui.CYAN, true)) }
        root.addView(info)

        val cal = Ui.dcard(c)
        val nav = row(c)
        fun arrow(t: String, step: Int) = label(c, t, 26f, Ui.NEON, true).apply {
            setOnClickListener { shown += step; picked = null; rebuild() }
        }
        val h1 = hijri(first, adj); val h2 = hijri(last, adj)
        val b1 = bangla(first); val b2 = bangla(last)
        val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        mid.addView(label(c, "${EN[first.get(Calendar.MONTH)]} ${first.get(Calendar.YEAR)}", 17f, Ui.TXT, true))
        mid.addView(label(c, "${BN[b1.m]} – ${BN[b2.m]} ${bnNum(b2.y)}", 13f, Ui.AMBER, false))
        mid.addView(label(c, "${AR[h1.m]} – ${AR[h2.m]} ${arNum(h2.y)}", 14f, Ui.NEON, false))
        nav.addView(arrow("‹", -1), LinearLayout.LayoutParams(Ui.dp(c, 40), -2))
        nav.addView(mid, LinearLayout.LayoutParams(0, -2, 1f))
        nav.addView(arrow("›", 1), LinearLayout.LayoutParams(Ui.dp(c, 40), -2))
        cal.addView(nav)

        val head = row(c)
        WEEK.forEachIndexed { i, w -> head.addView(label(c, w, 12f, if (i == 5) Ui.NEON else Ui.TXT2, true), LinearLayout.LayoutParams(0, -2, 1f)) }
        cal.addView(head)

        val lead = first.get(Calendar.DAY_OF_WEEK) - 1
        var line = row(c)
        for (i in 0 until ((lead + days + 6) / 7) * 7) {
            val n = i - lead + 1
            val cell = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 4)) }
            if (n in 1..days) {
                val g = day(first.get(Calendar.YEAR), first.get(Calendar.MONTH), n)
                val hd = hijri(g, adj)
                cell.addView(label(c, n.toString(), 16f, if (special(hd) != null) Ui.CYAN else Ui.TXT, true))
                cell.addView(label(c, bnNum(bangla(g).d), 11f, Ui.AMBER, false))
                cell.addView(label(c, arNum(hd.d), 12f, Ui.NEON, false))
                val isSel = g.timeInMillis == sel.timeInMillis
                val isToday = g.timeInMillis == today.timeInMillis
                if (isSel || isToday) cell.background = GradientDrawable().apply {
                    cornerRadius = Ui.dp(c, 10).toFloat()
                    if (isSel) setColor(Ui.CARD_STROKE)
                    if (isToday) setStroke(Ui.dp(c, 1), Ui.NEON)
                }
                cell.setOnClickListener { picked = g; rebuild() }
            }
            line.addView(cell, LinearLayout.LayoutParams(0, -1, 1f))
            if (i % 7 == 6) { cal.addView(line); line = row(c) }
        }
        root.addView(cal)

        // চাঁদ দেখা অনুযায়ী হিজরি তারিখ ঠিক করা
        val fix = Ui.dcard(c)
        fix.addView(label(c, "চাঁদ দেখা অনুযায়ী হিজরি তারিখ ঠিক করুন", 13f, Ui.TXT2, false))
        val btns = row(c)
        fun btn(t: String, v: Int) = label(c, t, 15f, Ui.NEON, true).apply {
            setPadding(0, Ui.dp(c, 10), 0, Ui.dp(c, 4))
            setOnClickListener { sp.edit().putInt("adj", v.coerceIn(-2, 2)).apply(); rebuild() }
        }
        btns.addView(btn("− ১ দিন", adj - 1), LinearLayout.LayoutParams(0, -2, 1f))
        btns.addView(btn("+ ১ দিন", adj + 1), LinearLayout.LayoutParams(0, -2, 1f))
        fix.addView(btns)
        root.addView(fix)
        return root
    }

    private fun row(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }

    private fun label(c: Context, t: String, size: Float, color: Int, bold: Boolean) = TextView(c).apply {
        text = t; textSize = size; setTextColor(color); gravity = Gravity.CENTER
        typeface = Ui.tf(c, bold)
    }
}
