package com.NafsGuard.guard

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar

/** Practicing Muslim এর বাকি পেজ: তাসবিহ, আযকার, দুআ, কুরআন, জ্ঞান, চ্যালেঞ্জ, রিপোর্ট, রিমাইন্ডার */
object PmPages {
    private val WM = ViewGroup.LayoutParams.WRAP_CONTENT
    private val MP = ViewGroup.LayoutParams.MATCH_PARENT

    private fun lpw(w: Int = MP, h: Int = WM, top: Int = 0, c: Context? = null) =
        LinearLayout.LayoutParams(w, h).apply { if (c != null) topMargin = PmUi.dp(c, top) }

    private fun srcLine(c: Context, ref: String) =
        PmUi.tv(c, PmUi.tr(c, "সূত্র: ", "Source: ") + ref, 11.5f, Ui.withAlpha(PmUi.GOLD, 220)).apply { setPadding(0, PmUi.dp(c, 6), 0, 0) }

    private fun title(c: Context, s: String) = PmUi.tv(c, s, 15.5f, PmUi.TXT, true)

    /** টাস্ক-সারির ডানদিকের ঘণ্টা: চাপলে সময় বেছে রিমাইন্ডার চালু, চালু থাকলে চাপলে বন্ধ */
    fun taskBell(a: Activity, item: PmItem, rebuild: () -> Unit): android.view.View {
        val c: Context = a
        val on = PmStore.taskRmOn(c, item.id)
        return Ui.iconView(c, "bell", 20, if (on) PmUi.GOLD else PmUi.TXT2).apply {
            val p = PmUi.dp(c, 8); setPadding(p, p, p, p)
            layoutParams = LinearLayout.LayoutParams(PmUi.dp(c, 40), PmUi.dp(c, 40)).apply { marginStart = PmUi.dp(c, 4) }
            alpha = if (on) 1f else 0.7f
            setOnClickListener {
                val d = PmReminders.taskDefault(item)
                if (on) {
                    val (h, m) = PmStore.taskRmTime(c, item.id, d.first, d.second)
                    PmStore.setTaskRm(c, item.id, false, h, m)
                    try { PmReminders.scheduleAll(c) } catch (e: Throwable) {}
                    rebuild()
                } else {
                    val (h0, m0) = PmStore.taskRmTime(c, item.id, d.first, d.second)
                    PmReminders.askPermission(a)
                    TimePickerDialog(a, { _, hh, mm ->
                        PmStore.setTaskRm(c, item.id, true, hh, mm)
                        try { PmReminders.scheduleAll(c) } catch (e: Throwable) {}
                        PracticingMuslim.toast(c, PmUi.tr(c, "রিমাইন্ডার চালু: ", "Reminder on: ") + PmReminders.fmt(c, hh, mm))
                        rebuild()
                    }, h0, m0, false).show()
                }
            }
        }
    }

    // ===================== তাসবিহ / যিকির =====================
    fun dhikrPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val list = PmData.ZIKR
        val selId = PmStore.str(c, "dhikrSel", list[0].id)
        val z = list.firstOrNull { it.id == selId } ?: list[0]
        val key = "dhikr." + z.id
        val target = PmStore.zikrTarget(c, z.id, z.defTarget)

        // দৈনিক মোট লক্ষ্য
        val total = PmStore.dhikrTotal(c); val goal = PmStore.dhikrTarget(c)
        val top = PmUi.card(c, 6)
        val th = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        th.addView(PmUi.tv(c, PmUi.tr(c, "আজকের মোট যিকির", "Today's total dhikr"), 14f, PmUi.TXT2), lpw(0, WM).apply { weight = 1f })
        th.addView(PmUi.tv(c, PmUi.dg(c, "$total / $goal"), 17f, PmUi.GOLD, true))
        top.addView(th)
        top.addView(PmUi.bar(c, total.toFloat() / goal, anim = false))
        top.addView(PmUi.tv(c, PmUi.tr(c, "দৈনিক লক্ষ্য বদলাতে চাপুন: ", "Tap to change the daily goal: ") + PmUi.dg(c, "$goal"), 12f, PmUi.GREEN).apply {
            setPadding(0, PmUi.dp(c, 8), 0, 0)
            setOnClickListener {
                val steps = PmData.DAILY_DHIKR_GOALS
                val next = steps.firstOrNull { it > goal } ?: steps[0]
                PmStore.setDhikrTarget(c, next); rebuild()
            }
        })
        root.addView(top)

        // কোন যিকির
        root.addView(PmUi.chipSelector(c, list.map { PmUi.tr(c, it.nameBn, it.nameEn) }, list.indexOf(z)) { i ->
            PmStore.setStr(c, "dhikrSel", list[i].id); rebuild()
        })

        // বড় ডিজিটাল তাসবিহ
        val card = PmUi.card(c, 12)
        card.addView(PmUi.arabic(c, z.ar, 30f).apply { gravity = Gravity.CENTER })
        card.addView(PmUi.tv(c, z.pron, 14f, PmUi.GREEN).apply { gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 6), 0, 0) })
        card.addView(PmUi.tv(c, PmUi.tr(c, z.mBn, z.mEn), 13f, PmUi.TXT2).apply { gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 4), 0, 0) })
        card.addView(srcLine(c, z.ref).apply { gravity = Gravity.CENTER })

        var n = PmStore.count(c, key)
        val ring = PmRing(c).apply {
            strokeDp = 12f
            main = PmUi.dg(c, "$n"); sub = PmUi.dg(c, PmUi.tr(c, "লক্ষ্য $target", "Target $target"))
        }
        ring.setNow(n.toFloat() / target)
        card.addView(ring, lpw(PmUi.dp(c, 200), PmUi.dp(c, 200)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = PmUi.dp(c, 14) })

        val tap = PmUi.primaryButton(c, PmUi.tr(c, "গণনা করুন  (+১)", "Count  (+1)")) {}
        tap.setOnClickListener { v ->
            n += 1
            PmStore.setCount(c, key, n)
            ring.main = PmUi.dg(c, "$n"); ring.setNow(n.toFloat() / target)
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            if (n == target) PracticingMuslim.toast(c, PmUi.tr(c, "মাশাআল্লাহ! লক্ষ্য পূর্ণ হয়েছে", "MashaAllah! Target reached"))
        }
        ring.setOnClickListener { tap.performClick() }
        card.addView(tap)

        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(PmUi.outlineButton(c, PmUi.tr(c, "লক্ষ্য: ", "Target: ") + PmUi.dg(c, "$target")) {
            val steps = PmData.TARGET_STEPS
            PmStore.setZikrTarget(c, z.id, steps.firstOrNull { it > target } ?: steps[0]); rebuild()
        }, lpw(0, WM).apply { weight = 1f; topMargin = PmUi.dp(c, 10); marginEnd = PmUi.dp(c, 5) })
        row.addView(PmUi.outlineButton(c, PmUi.tr(c, "রিসেট", "Reset")) {
            PmStore.setCount(c, key, 0); rebuild()
        }, lpw(0, WM).apply { weight = 1f; topMargin = PmUi.dp(c, 10); marginStart = PmUi.dp(c, 5) })
        card.addView(row)
        root.addView(card)

        // আজকের গণনা
        val sum = PmUi.card(c, 12)
        sum.addView(title(c, PmUi.tr(c, "আজকের গণনা", "Today's counts")))
        list.forEach { it2 ->
            val cnt = PmStore.count(c, "dhikr." + it2.id)
            val r = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 8), 0, 0) }
            r.addView(PmUi.tv(c, PmUi.tr(c, it2.nameBn, it2.nameEn), 13.5f, PmUi.TXT), lpw(0, WM).apply { weight = 1f })
            r.addView(PmUi.tv(c, PmUi.dg(c, "$cnt"), 13.5f, PmUi.GREEN, true))
            sum.addView(r)
        }
        root.addView(sum)
        root.addView(PmUi.note(c, PmUi.tr(c,
            "যিকির প্রতিযোগিতা নয়। সংখ্যার চেয়ে মনোযোগ ও নিয়মিততা গুরুত্বপূর্ণ।",
            "Dhikr is not a competition. Presence of heart and consistency matter more than numbers.")))
        return root
    }

    // ===================== সকাল / সন্ধ্যার আযকার =====================
    fun azkarPage(a: Activity, evening: Boolean, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val p = if (evening) "az.e." else "az.m."
        val list = PmData.AZKAR
        val doneN = list.count { PmStore.count(c, p + it.id) >= it.rep }
        root.addView(PracticingMuslim.summaryCardPublic(c,
            PmUi.tr(c, if (evening) "আজকের সন্ধ্যার আযকার" else "আজকের সকালের আযকার", if (evening) "Today's evening azkar" else "Today's morning azkar"), doneN, list.size))
        root.addView(PmUi.note(c, PmUi.tr(c,
            if (evening) "আসরের পর থেকে মাগরিব পর্যন্ত সন্ধ্যার আযকার পড়া উত্তম। এগুলো সুন্নাহ; ফরজ নয়।"
            else "ফজরের পর থেকে সকালের আযকার পড়া উত্তম। এগুলো সুন্নাহ; ফরজ নয়।",
            if (evening) "The evening azkar are best read between Asr and Maghrib. They are Sunnah, not obligatory."
            else "The morning azkar are best read after Fajr. They are Sunnah, not obligatory.")))
        list.forEach { it2 ->
            val cnt = PmStore.count(c, p + it2.id)
            val done = cnt >= it2.rep
            val card = PmUi.card(c, 12)
            val h = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            h.addView(title(c, PmUi.tr(c, it2.nameBn, it2.nameEn)), lpw(0, WM).apply { weight = 1f })
            h.addView(PmUi.chip(c, PmUi.tr(c, "সুন্নাহ", "Sunnah"), PmUi.GREEN))
            card.addView(h)
            card.addView(PmUi.duaBlock(c, it2.ar, it2.pron, it2.mBn, it2.mEn, it2.ref))
            card.addView(PmUi.tv(c, PmUi.tr(c, "পড়ার সংখ্যা: ", "Repetitions: ") + PmUi.dg(c, "${it2.rep}"), 12f, PmUi.TXT2).apply { setPadding(0, PmUi.dp(c, 6), 0, 0) })
            card.addView(PmUi.bar(c, cnt.toFloat() / it2.rep, anim = false))
            val label = if (done) PmUi.tr(c, "✓ সম্পন্ন  (${PmUi.dg(c, "$cnt")}/${PmUi.dg(c, "${it2.rep}")})", "✓ Done  ($cnt/${it2.rep})")
            else PmUi.tr(c, "পড়েছি  (+১)  ${PmUi.dg(c, "$cnt")}/${PmUi.dg(c, "${it2.rep}")}", "I recited  (+1)  $cnt/${it2.rep}")
            card.addView(PmUi.primaryButton(c, label, !done) {
                PmStore.setCount(c, p + it2.id, cnt + 1)
                PmProgress.syncAzkar(c, evening); rebuild()
            })
            if (cnt > 0) card.addView(PmUi.tv(c, PmUi.tr(c, "রিসেট", "Reset"), 12.5f, PmUi.TXT2).apply {
                gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 10), 0, 0)
                setOnClickListener { PmStore.setCount(c, p + it2.id, 0); rebuild() }
            })
            root.addView(card)
        }
        return root
    }

    // ===================== দুআ সংগ্রহ =====================
    fun duaPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val cats = PmData.DUA_CATS
        val sel = cats.indexOfFirst { it.id == PmStore.str(c, "duaCat", cats[0].id) }.let { if (it < 0) 0 else it }
        root.addView(PmUi.chipSelector(c, cats.map { PmUi.tr(c, it.bn, it.en) }, sel) { i -> PmStore.setStr(c, "duaCat", cats[i].id); rebuild() })
        PmData.duasIn(cats[sel].id).forEach { d ->
            val card = PmUi.card(c, 12)
            card.addView(title(c, PmUi.tr(c, d.tBn, d.tEn)))
            card.addView(PmUi.duaBlock(c, d.ar, d.pron, d.mBn, d.mEn, d.ref))
            root.addView(card)
        }
        root.addView(PmUi.note(c, PmUi.tr(c,
            "দুআগুলো কুরআন ও হাদীসের সূত্রসহ দেওয়া হয়েছে। হাদীসের মান নিয়ে প্রশ্ন থাকলে নির্ভরযোগ্য আলেমের কাছে যাচাই করুন।",
            "Each dua is given with its Quran or Hadith source. If in doubt about a narration's grading, verify with a reliable scholar.")))
        return root
    }

    // ===================== কুরআন ট্র্যাকার =====================
    fun quranPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val pages = PmStore.pages(c); val target = PmStore.quranTarget(c)
        val card = PmUi.card(c, 6)
        val ring = PmRing(c).apply { main = PmUi.dg(c, "$pages/$target"); sub = PmUi.tr(c, "আজকের পৃষ্ঠা", "Pages today"); strokeDp = 11f }
        card.addView(ring, lpw(PmUi.dp(c, 170), PmUi.dp(c, 170)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        ring.post { ring.animateTo(pages.toFloat() / target) }
        if (pages >= target) card.addView(PmUi.tv(c, PmUi.tr(c, "মাশাআল্লাহ! আজকের লক্ষ্য পূর্ণ হয়েছে।", "MashaAllah! Today's target is complete."), 13.5f, PmUi.GOLD, true).apply { gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 8), 0, 0) })
        val btns = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        btns.addView(PmUi.primaryButton(c, PmUi.tr(c, "+১ পৃষ্ঠা পড়েছি", "+1 page read")) {
            PmStore.setPages(c, pages + 1)
            PmStore.setQuranPos(c, if (PmStore.quranPos(c) >= 604) 1 else PmStore.quranPos(c) + 1)
            rebuild()
        }, lpw(0, WM).apply { weight = 1f; topMargin = PmUi.dp(c, 12); marginEnd = PmUi.dp(c, 5) })
        btns.addView(PmUi.outlineButton(c, PmUi.tr(c, "−১", "−1")) {
            if (pages > 0) { PmStore.setPages(c, pages - 1); if (PmStore.quranPos(c) > 0) PmStore.setQuranPos(c, PmStore.quranPos(c) - 1) }
            rebuild()
        }, lpw(PmUi.dp(c, 80), WM).apply { topMargin = PmUi.dp(c, 12); marginStart = PmUi.dp(c, 5) })
        card.addView(btns)
        root.addView(card)

        // লক্ষ্য বাছাই
        val tg = PmUi.card(c, 12)
        tg.addView(title(c, PmUi.tr(c, "দৈনিক লক্ষ্য", "Daily target")))
        tg.addView(PmUi.tv(c, PmUi.tr(c, "আপনার সামর্থ্য অনুযায়ী বেছে নিন। অল্প হলেও নিয়মিত পড়ুন।", "Choose what suits you. A little, regularly, is best."), 12f, PmUi.TXT2))
        val tr = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 10), 0, 0) }
        PmData.QURAN_TARGETS.forEachIndexed { i, t ->
            val on = t == target
            tr.addView(PmUi.tv(c, PmUi.dg(c, "$t"), 16f, if (on) PmUi.ON_GREEN else PmUi.TXT, true).apply {
                gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 11), 0, PmUi.dp(c, 11))
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = PmUi.dp(c, 14).toFloat()
                    if (on) setColor(PmUi.GREEN) else { setColor(android.graphics.Color.TRANSPARENT); setStroke(PmUi.dp(c, 1), PmUi.BORDER) }
                }
                setOnClickListener { PmStore.setQuranTarget(c, t); rebuild() }
            }, lpw(0, WM).apply { weight = 1f; if (i > 0) marginStart = PmUi.dp(c, 6) })
        }
        tg.addView(tr)
        root.addView(tg)

        // পড়া চালিয়ে যান
        val pos = PmStore.quranPos(c)
        val cont = PmUi.card(c, 12)
        cont.addView(title(c, PmUi.tr(c, "পড়া চালিয়ে যান", "Continue reading")))
        cont.addView(PmUi.tv(c, if (pos == 0) PmUi.tr(c, "এখনো কোনো পৃষ্ঠা গণনা হয়নি।", "No pages counted yet.")
        else PmUi.tr(c, "শেষ গণনা করা পৃষ্ঠা: ${PmUi.dg(c, "$pos")} / ${PmUi.dg(c, "604")}", "Last counted page: $pos / 604"), 13f, PmUi.TXT2).apply { setPadding(0, PmUi.dp(c, 4), 0, 0) })
        cont.addView(PmUi.primaryButton(c, PmUi.tr(c, "কুরআন খুলুন", "Open Quran")) {
            Session.keep = true
            try { a.startActivity(Intent(a, QuranActivity::class.java)) } catch (e: Exception) { Session.keep = false }
        })
        root.addView(cont)

        // সাপ্তাহিক পরিসংখ্যান ও ইতিহাস
        val st = PmUi.card(c, 12)
        st.addView(title(c, PmUi.tr(c, "সাপ্তাহিক পরিসংখ্যান", "Weekly statistics")))
        val labels = ArrayList<String>(); val fr = ArrayList<Float>(); var wk = 0
        for (off in 6 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -off) }
            labels.add(PracticingMuslim.dayShort(c, cal[Calendar.DAY_OF_WEEK] - 1))
            val pg = PmStore.pages(c, PmStore.key(-off)); wk += pg
            fr.add(pg.toFloat() / target)
        }
        st.addView(PmUi.barChart(c, labels, fr))
        st.addView(PmUi.tv(c, PmUi.tr(c, "গত ৭ দিনে মোট ${PmUi.dg(c, "$wk")} পৃষ্ঠা", "Total in the last 7 days: $wk pages"), 13f, PmUi.GREEN, true).apply { setPadding(0, PmUi.dp(c, 10), 0, 0) })
        root.addView(st)

        val hist = PmUi.card(c, 12)
        hist.addView(title(c, PmUi.tr(c, "পড়ার ইতিহাস", "Reading history")))
        var any = false
        for (off in 0..13) {
            val k = PmStore.key(-off); val pg = PmStore.pages(c, k)
            if (pg <= 0) continue
            any = true
            val r = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 8), 0, 0) }
            r.addView(PmUi.tv(c, PracticingMuslim.niceDate(c, k), 13f, PmUi.TXT2), lpw(0, WM).apply { weight = 1f })
            r.addView(PmUi.tv(c, PmUi.tr(c, "${PmUi.dg(c, "$pg")} পৃষ্ঠা", "$pg pages"), 13f, PmUi.TXT, true))
            hist.addView(r)
        }
        if (!any) hist.addView(PmUi.tv(c, PmUi.tr(c, "এখনো কোনো ইতিহাস নেই।", "No history yet."), 12.5f, PmUi.TXT2).apply { setPadding(0, PmUi.dp(c, 6), 0, 0) })
        root.addView(hist)
        root.addView(PmUi.note(c, PmUi.tr(c, "কুরআন তিলাওয়াত নফল ইবাদত; লক্ষ্য কম-বেশি করা আপনার ইচ্ছা। নিয়মিততাই আসল।", "Quran reading here is a voluntary act; adjust the target as you wish. Consistency is the key.")))
        return root
    }

    // ===================== ইসলামী জ্ঞান =====================
    fun knowledgePage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val cats = PmData.KNOW_CATS
        val sel = cats.indexOfFirst { it.id == PmStore.str(c, "knowCat", cats[0].id) }.let { if (it < 0) 0 else it }
        root.addView(PmUi.chipSelector(c, cats.map { PmUi.tr(c, it.bn, it.en) }, sel) { i -> PmStore.setStr(c, "knowCat", cats[i].id); rebuild() })
        PmData.knowIn(cats[sel].id).forEach { k ->
            val card = PmUi.card(c, 12)
            card.addView(title(c, PmUi.tr(c, k.tBn, k.tEn)))
            card.addView(PmUi.tv(c, PmUi.tr(c, k.bBn, k.bEn), 13.5f, PmUi.TXT2).apply { setLineSpacing(0f, 1.2f); setPadding(0, PmUi.dp(c, 6), 0, 0) })
            card.addView(srcLine(c, k.ref))
            root.addView(card)
        }
        root.addView(PmUi.note(c, PmUi.tr(c, "এটি সংক্ষিপ্ত স্মরণিকা। গভীর জ্ঞানের জন্য নির্ভরযোগ্য আলেম ও কিতাবের শরণাপন্ন হোন।", "This is a short primer. For deeper knowledge, turn to reliable scholars and books.")))
        return root
    }

    // ===================== দৈনিক চ্যালেঞ্জ =====================
    fun challengePage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val ch = PmData.CHALLENGES[PmData.challengeToday()]
        val id = "challenge.today"
        val done = PmStore.isDone(c, id)
        val card = PmUi.card(c, 6)
        card.addView(PmUi.chip(c, PmUi.tr(c, "আজকের ছোট চ্যালেঞ্জ", "Today's small challenge"), PmUi.GOLD, true))
        card.addView(PmUi.tv(c, PmUi.tr(c, ch.bn, ch.en), 19f, PmUi.TXT, true).apply { setLineSpacing(0f, 1.2f); setPadding(0, PmUi.dp(c, 12), 0, 0) })
        card.addView(srcLine(c, ch.ref))
        card.addView(PmUi.primaryButton(c, if (done) PmUi.tr(c, "✓ সম্পন্ন (টিক সরাতে চাপুন)", "✓ Done (tap to undo)") else PmUi.tr(c, "সম্পন্ন করেছি", "Mark as done")) {
            PmStore.setDone(c, id, !done); rebuild()
        })
        root.addView(card)
        root.addView(PmUi.note(c, PmUi.tr(c,
            "চ্যালেঞ্জ ঐচ্ছিক ও নফল। এটি দৈনিক শতকরা হিসাবে ধরা হয় না এবং কারও সাথে প্রতিযোগিতার জন্য নয়।",
            "The challenge is optional (Nafl). It is not counted in your daily percentage and is not a competition.")))
        // গত ৭ দিন
        var cnt = 0
        for (off in 0..6) if (PmStore.isDone(c, id, PmStore.key(-off))) cnt++
        root.addView(PmUi.tv(c, PmUi.tr(c, "গত ৭ দিনে সম্পন্ন চ্যালেঞ্জ: ${PmUi.dg(c, "$cnt")}", "Challenges completed in the last 7 days: $cnt"), 13f, PmUi.TXT2).apply { gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 14), 0, 0) })
        return root
    }

    // ===================== দৈনিক, সাপ্তাহিক ও মাসিক রিপোর্ট =====================
    fun reportPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val wk = PmStore.span(c, 7); val mo = PmStore.span(c, 30)
        fun stat(v: String, l: String) = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(PmUi.tv(c, PmUi.dg(c, v), 18f, PmUi.GOLD, true).apply { gravity = Gravity.CENTER })
            addView(PmUi.tv(c, l, 11.5f, PmUi.TXT2).apply { gravity = Gravity.CENTER })
        }
        fun statRow(vararg p: Pair<String, String>) = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 12), 0, 0)
            p.forEach { addView(stat(it.first, it.second), lpw(0, WM).apply { weight = 1f }) }
        }

        // দৈনিক রিপোর্ট
        root.addView(PmUi.tv(c, PracticingMuslim.dateLine(c), 13f, PmUi.TXT2).apply { setPadding(0, PmUi.dp(c, 10), 0, 0) })
        root.addView(PracticingMuslim.dailyDashboard(c))

        // সারাংশ
        val tasksW = wk.sumOf { PmProgress.doneCount(c, it) }
        val tasksM = mo.sumOf { PmProgress.doneCount(c, it) }
        val s = PmUi.card(c, 6)
        s.addView(title(c, PmUi.tr(c, "সারাংশ", "Summary")))
        s.addView(statRow(
            "${PmProgress.pct(c)}%" to PmUi.tr(c, "আজ", "Today"),
            "${PmProgress.avg(c, 7)}%" to PmUi.tr(c, "সাপ্তাহিক গড়", "Weekly avg"),
            "${PmProgress.avg(c, 30)}%" to PmUi.tr(c, "মাসিক গড়", "Monthly avg")))
        s.addView(statRow(
            "$tasksW" to PmUi.tr(c, "৭ দিনে সম্পন্ন কাজ", "Tasks (7 days)"),
            "$tasksM" to PmUi.tr(c, "৩০ দিনে সম্পন্ন কাজ", "Tasks (30 days)")))
        s.addView(PmUi.note(c, PmUi.tr(c, PracticingMuslim.DISCLAIMER_BN, PracticingMuslim.DISCLAIMER_EN), true))
        root.addView(s)

        // সাপ্তাহিক চার্ট
        val w = PmUi.card(c, 12)
        w.addView(title(c, PmUi.tr(c, "সাপ্তাহিক অগ্রগতি", "Weekly progress")))
        val wl = ArrayList<String>(); val wf = ArrayList<Float>()
        for (off in 6 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -off) }
            wl.add(PracticingMuslim.dayShort(c, cal[Calendar.DAY_OF_WEEK] - 1))
            wf.add(PmProgress.pct(c, PmStore.key(-off)) / 100f)
        }
        w.addView(PmUi.barChart(c, wl, wf, 80))
        root.addView(w)

        // মাসিক চার্ট (৩০ দিন)
        val m = PmUi.card(c, 12)
        m.addView(title(c, PmUi.tr(c, "মাসিক অগ্রগতি (৩০ দিন)", "Monthly progress (30 days)")))
        val ml = ArrayList<String>(); val mf = ArrayList<Float>()
        for (off in 29 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -off) }
            ml.add(if (off % 5 == 0) PmUi.dg(c, "${cal[Calendar.DAY_OF_MONTH]}") else "")
            mf.add(PmProgress.pct(c, PmStore.key(-off)) / 100f)
        }
        m.addView(PmUi.barChart(c, ml, mf, 80, 6))
        root.addView(m)

        // সালাত, কুরআন, যিকির, সুন্নাহ
        val d = PmUi.card(c, 12)
        d.addView(title(c, PmUi.tr(c, "আমলের বিস্তারিত", "Practice details")))
        fun line(l: String, v7: String, v30: String) {
            val r = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 10), 0, 0) }
            r.addView(PmUi.tv(c, l, 13.5f, PmUi.TXT), lpw(0, WM).apply { weight = 1.4f })
            r.addView(PmUi.tv(c, PmUi.dg(c, v7), 13.5f, PmUi.GREEN, true).apply { gravity = Gravity.END }, lpw(0, WM).apply { weight = 1f })
            r.addView(PmUi.tv(c, PmUi.dg(c, v30), 13.5f, PmUi.GOLD, true).apply { gravity = Gravity.END }, lpw(0, WM).apply { weight = 1f })
            d.addView(r)
        }
        val hdr = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, PmUi.dp(c, 8), 0, 0) }
        hdr.addView(TextView(c), lpw(0, WM).apply { weight = 1.4f })
        hdr.addView(PmUi.tv(c, PmUi.tr(c, "৭ দিন", "7 days"), 11.5f, PmUi.TXT2).apply { gravity = Gravity.END }, lpw(0, WM).apply { weight = 1f })
        hdr.addView(PmUi.tv(c, PmUi.tr(c, "৩০ দিন", "30 days"), 11.5f, PmUi.TXT2).apply { gravity = Gravity.END }, lpw(0, WM).apply { weight = 1f })
        d.addView(hdr)
        line(PmUi.tr(c, "সালাতের ধারাবাহিকতা", "Salah consistency"), "${PmProgress.salahAvg(c, 7)}%", "${PmProgress.salahAvg(c, 30)}%")
        line(PmUi.tr(c, "কুরআনের পৃষ্ঠা", "Quran pages"), "${wk.sumOf { PmStore.pages(c, it) }}", "${mo.sumOf { PmStore.pages(c, it) }}")
        line(PmUi.tr(c, "যিকির (মোট)", "Dhikr (total)"), "${wk.sumOf { PmStore.dhikrTotal(c, it) }}", "${mo.sumOf { PmStore.dhikrTotal(c, it) }}")
        line(PmUi.tr(c, "সুন্নাহ আমল", "Sunnah practices"), "${wk.sumOf { PmProgress.sunnahDone(c, it) }}", "${mo.sumOf { PmProgress.sunnahDone(c, it) }}")
        line(PmUi.tr(c, "নৈশ তাওবাহ (রাত)", "Nightly tawbah (nights)"), "${wk.count { PmStore.isDone(c, "tawbah.done", it) }}", "${mo.count { PmStore.isDone(c, "tawbah.done", it) }}")
        root.addView(d)

        // আগের দিনগুলো
        val h = PmUi.card(c, 12)
        h.addView(title(c, PmUi.tr(c, "আগের দিনের কার্যক্রম", "Previous days")))
        PmStore.span(c, 14).forEach { k ->
            val pct = PmProgress.pct(c, k)
            val r = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(0, PmUi.dp(c, 10), 0, 0) }
            val hr = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            hr.addView(PmUi.tv(c, PracticingMuslim.niceDate(c, k), 13f, PmUi.TXT), lpw(0, WM).apply { weight = 1f })
            hr.addView(PmUi.tv(c, PmUi.tr(c, "সালাত ${PmUi.dg(c, "${PmProgress.salah(c, k)}")}/৫", "Salah ${PmProgress.salah(c, k)}/5") + "  ·  ${PmUi.dg(c, "$pct")}%", 12.5f, if (pct >= 100) PmUi.GOLD else PmUi.GREEN, true))
            r.addView(hr)
            r.addView(PmUi.bar(c, pct / 100f, anim = false, h = 4))
            h.addView(r)
        }
        root.addView(h)
        root.addView(PmUi.note(c, PmUi.tr(c, "এই রিপোর্ট শুধু আপনার নিজের ধারাবাহিকতা দেখার জন্য। ইবাদত কারও সাথে প্রতিযোগিতা নয়।", "This report is only for your own consistency. Worship is not a competition.")))
        return root
    }

    // ===================== রিমাইন্ডার =====================
    fun remindersPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(PmUi.note(c, PmUi.tr(c,
            "মৃদু ও সম্মানজনক রিমাইন্ডার। যেটা দরকার সেটাই চালু রাখুন; সময় বদলাতে সময়ে চাপুন।",
            "Gentle, respectful reminders. Keep on only what helps you; tap a time to change it.")))
        val card = PmUi.card(c, 12)
        // সালাত: বিদ্যমান নামাজের রিমাইন্ডার
        card.addView(PmUi.switchRow(c, "moon", PmUi.tr(c, "সালাত", "Salah"),
            PmUi.tr(c, "ওয়াক্ত অনুযায়ী (নামাজের সময়সূচিতে বদলান)", "At prayer times (set in the prayer timetable)"), JPrefs.prayerOn(c)) {
            JPrefs.setPrayerOn(c, !JPrefs.prayerOn(c))
            try { Reminders.scheduleAll(c) } catch (e: Throwable) {}
            rebuild()
        })
        PmReminders.ITEMS.forEach { it2 ->
            card.addView(PmUi.divider(c))
            val on = PmStore.rmOn(c, it2.key)
            val (h, m) = PmStore.rmTime(c, it2.key, it2.h, it2.m)
            card.addView(PmUi.switchRow(c, it2.icon, PmUi.tr(c, it2.bn, it2.en), (if (PmReminders.anchorAuto(c, it2)) PmReminders.anchorLabel(c, it2) else PmUi.tr(c, "প্রতিদিন ", "Every day at ") + PmReminders.fmt(c, h, m)), on) {
                PmStore.setRmOn(c, it2.key, !on)
                if (!on) PmReminders.askPermission(a)
                try { PmReminders.scheduleAll(c) } catch (e: Throwable) {}
                rebuild()
            })
            if (on && it2.anchor != null) {
                val auto = PmReminders.anchorAuto(c, it2)
                card.addView(PmUi.tv(c, if (auto) PmUi.tr(c, "ওয়াক্ত অনুযায়ী: ", "By prayer time: ") + PmReminders.anchorLabel(c, it2) + PmUi.tr(c, "  (নির্দিষ্ট সময়ে বদলান)", "  (switch to fixed time)")
                else PmUi.tr(c, "ওয়াক্ত অনুযায়ী করুন: ", "Use prayer time: ") + PmReminders.anchorLabel(c, it2), 12.5f, PmUi.GREEN, true).apply {
                    setPadding(PmUi.dp(c, 54), 0, 0, PmUi.dp(c, 6))
                    setOnClickListener { PmStore.setRmAuto(c, it2.key, !auto); try { PmReminders.scheduleAll(c) } catch (e: Throwable) {}; rebuild() }
                })
            }
            if (on && !PmReminders.anchorAuto(c, it2)) card.addView(PmUi.tv(c, PmUi.tr(c, "সময় বদলান", "Change time"), 12.5f, PmUi.GREEN, true).apply {
                setPadding(PmUi.dp(c, 54), 0, 0, PmUi.dp(c, 8))
                setOnClickListener {
                    TimePickerDialog(a, { _, hh, mm ->
                        PmStore.setRmTime(c, it2.key, hh, mm)
                        try { PmReminders.scheduleAll(c) } catch (e: Throwable) {}
                        rebuild()
                    }, h, m, false).show()
                }
            })
        }
        root.addView(card)
        root.addView(PmUi.outlineButton(c, PmUi.tr(c, "নামাজের রিমাইন্ডার ও আযান সেটিং", "Prayer reminder & adhan settings")) {
            Session.keep = true
            try { a.startActivity(Intent(a, MoreActivity::class.java).putExtra(MoreActivity.EXTRA, MoreActivity.PRAYER)) } catch (e: Exception) { Session.keep = false }
        })
        return root
    }
}
