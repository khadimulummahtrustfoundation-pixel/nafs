package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout

/** Premium Daily Challenge: ধাপ ১ (শুধু UI)। চ্যালেঞ্জগুলো আপাতত নমুনা; ধাপ ২-৩ এ ক্যাটাগরি ও দৈনিক বাছাই আসবে */
object DailyChallengeUi {
    private class Item(val id: String, val icon: String, val catBn: String, val catEn: String, val bn: String, val en: String)

    // ধাপ ৩: আজকের ৫টি চ্যালেঞ্জ DailyChallengeData.today() থেকে আসে
    private fun todayItems(c: Context): List<Item> = DailyChallengeData.today(c).map {
        Item(it.id, it.cat.icon, it.cat.bn, it.cat.en, it.bn, it.en)
    }

    private fun full(c: Context, top: Int = 0) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, top) }

    fun page(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val items = todayItems(c)
        val doneSet = PmStore.doneSet(c)
        val total = items.size
        val done = items.count { doneSet.contains(it.id) }
        val pct = done * 100 / total

        // উপরের সারাংশ কার্ড
        val hero = PmUi.card(c, 12)
        hero.addView(PmUi.tv(c, PmUi.tr(c, "দৈনিক চ্যালেঞ্জ", "Daily Challenge"), 21f, PmUi.GREEN, true))
        hero.addView(PmUi.tv(c, PracticingMuslim.dateLine(c), 13f, PmUi.TXT2))
        val stats = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        fun stat(value: String, label: String, color: Int) = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(PmUi.tv(c, PmUi.dg(c, value), 22f, color, true).apply { gravity = Gravity.CENTER })
            addView(PmUi.tv(c, label, 12f, PmUi.TXT2).apply { gravity = Gravity.CENTER })
        }
        val w = { LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        stats.addView(stat("$total", PmUi.tr(c, "মোট চ্যালেঞ্জ", "Total"), PmUi.TXT), w())
        stats.addView(stat("$done", PmUi.tr(c, "সম্পন্ন", "Completed"), PmUi.GREEN), w())
        stats.addView(stat("$pct%", PmUi.tr(c, "অগ্রগতি", "Progress"), PmUi.GOLD), w())
        hero.addView(stats, full(c, 14))
        hero.addView(PmUi.bar(c, done.toFloat() / total, PmUi.GREEN, 9))
        root.addView(hero)

        // ধাপ ৪: সব চ্যালেঞ্জ সম্পন্ন হলে অভিনন্দন বার্তা
        if (total > 0 && done == total) {
            val congrats = PmUi.card(c, 10).apply {
                background = GradientDrawable().apply {
                    setColor(PmUi.CARD); setStroke(PmUi.dp(c, 1), Ui.withAlpha(PmUi.GOLD, 170)); cornerRadius = PmUi.dp(c, 22).toFloat()
                }
            }
            congrats.addView(PmUi.tv(c, PmUi.tr(c, "মাশাআল্লাহ! অভিনন্দন 🎉", "MashaAllah! Congratulations 🎉"), 17f, PmUi.GOLD, true))
            congrats.addView(PmUi.tv(c, PmUi.tr(c, "আজকের সবগুলো চ্যালেঞ্জ আপনি সম্পন্ন করেছেন। আল্লাহ আপনার প্রচেষ্টা কবুল করুন।", "You completed all of today's challenges. May Allah accept your effort."), 13.5f, PmUi.TXT2))
            root.addView(congrats)
        }

        // চ্যালেঞ্জের কার্ড
        items.forEach { item ->
            val isDone = doneSet.contains(item.id)
            val card = PmUi.card(c, 10).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                if (isDone) background = GradientDrawable().apply {
                    setColor(PmUi.CARD); setStroke(PmUi.dp(c, 1), Ui.withAlpha(PmUi.GREEN, 150)); cornerRadius = PmUi.dp(c, 22).toFloat()
                }
            }
            card.addView(Ui.tile(c, item.icon, 42, PmUi.GREEN), LinearLayout.LayoutParams(PmUi.dp(c, 42), PmUi.dp(c, 42)))
            val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            mid.addView(PmUi.tv(c, PmUi.tr(c, item.catBn, item.catEn), 11.5f, PmUi.GOLD, true))
            mid.addView(PmUi.tv(c, PmUi.tr(c, item.bn, item.en), 15f, if (isDone) PmUi.TXT2 else PmUi.TXT, true))
            card.addView(mid, w().apply { marginStart = PmUi.dp(c, 12); marginEnd = PmUi.dp(c, 8) })

            if (isDone) {
                // সবুজ চেক মার্ক; চাপ দিলে ভুল টিক তুলে নেওয়া যায়
                card.addView(PmUi.checkBox(c, true).apply {
                    contentDescription = PmUi.tr(c, "সম্পন্ন", "Completed")
                    setOnClickListener { PmStore.setDone(c, item.id, false); rebuild() }
                }, LinearLayout.LayoutParams(PmUi.dp(c, 34), PmUi.dp(c, 34)))
            } else {
                card.addView(PmUi.tv(c, PmUi.tr(c, "সম্পন্ন করুন", "Complete"), 12.5f, PmUi.ON_GREEN, true).apply {
                    setPadding(PmUi.dp(c, 12), PmUi.dp(c, 9), PmUi.dp(c, 12), PmUi.dp(c, 9))
                    background = GradientDrawable().apply { setColor(PmUi.GREEN); cornerRadius = PmUi.dp(c, 13).toFloat() }
                    setOnClickListener { PmStore.setDone(c, item.id, true); rebuild() }
                })
            }
            root.addView(card)
        }

        // ধাপ ৫: অর্জন ও ব্যাজ
        root.addView(PmUi.tv(c, PmUi.tr(c, "অর্জন", "Achievements"), 17f, PmUi.GREEN, true), full(c, 18))
        DailyChallengeData.achievements(c).forEach { a ->
            val on = a.earned
            val card = PmUi.card(c, 10).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    setColor(PmUi.CARD); cornerRadius = PmUi.dp(c, 22).toFloat()
                    setStroke(PmUi.dp(c, 1), if (on) Ui.withAlpha(PmUi.GOLD, 190) else Ui.withAlpha(PmUi.TXT2, 60))
                }
            }
            // ব্যাজ: অর্জিত হলে সোনালি বৃত্ত, না হলে ধূসর
            val badge = LinearLayout(c).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (on) Ui.withAlpha(PmUi.GOLD, 60) else Ui.withAlpha(PmUi.TXT2, 30))
                    setStroke(PmUi.dp(c, 2), if (on) PmUi.GOLD else Ui.withAlpha(PmUi.TXT2, 90))
                }
                alpha = if (on) 1f else 0.55f
                addView(Ui.iconView(c, a.icon, 26, if (on) PmUi.GOLD else PmUi.TXT2))
            }
            card.addView(badge, LinearLayout.LayoutParams(PmUi.dp(c, 54), PmUi.dp(c, 54)))
            val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            mid.addView(PmUi.tv(c, PmUi.tr(c, a.bn, a.en), 15f, if (on) PmUi.GOLD else PmUi.TXT, true))
            mid.addView(PmUi.tv(c, PmUi.tr(c, a.descBn, a.descEn), 12.5f, PmUi.TXT2))
            val shown = minOf(a.progress, a.target)
            mid.addView(PmUi.tv(c,
                if (on) PmUi.tr(c, "অর্জিত ✓", "Earned ✓") else PmUi.dg(c, "$shown/${a.target}") + PmUi.tr(c, " দিন", " days"),
                12f, if (on) PmUi.GREEN else PmUi.TXT2, true))
            if (!on) mid.addView(PmUi.bar(c, shown.toFloat() / a.target, PmUi.GOLD, 6), full(c, 4))
            card.addView(mid, w().apply { marginStart = PmUi.dp(c, 12) })
            root.addView(card)
        }

        // ধাপ ৬: ইতিহাস
        root.addView(DailyChallengeHistory.section(c))

        // ধাপ ৭: পেজ খোলা অবস্থায় মধ্যরাত পার হলে নতুন দিনের চ্যালেঞ্জ নিজে থেকে দেখানো (আগের দিনের ডেটা মোছে না)
        val shownDay = PmStore.today()
        val cal = java.util.Calendar.getInstance()
        val next = (cal.clone() as java.util.Calendar).apply {
            add(java.util.Calendar.DAY_OF_YEAR, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 1); set(java.util.Calendar.MILLISECOND, 0)
        }
        val wait = (next.timeInMillis - cal.timeInMillis).coerceIn(1000L, 26L * 3600 * 1000)
        root.postDelayed({
            if (root.isAttachedToWindow && !a.isFinishing && PmStore.today() != shownDay) rebuild()
        }, wait)
        return root
    }
}
