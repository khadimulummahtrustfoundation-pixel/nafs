package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout

/** ঘুমের আগের "নৈশ তাওবাহ ও আত্মসমালোচনা" পেজ */
object TawbahPage {
    private const val ISTIGHFAR_KEY = "dhikr.astaghfirullah"
    private const val ISTIGHFAR_TARGET = 100

    const val REMINDER_EN = "Before you close your eyes tonight, turn back to Allah. No matter how many mistakes you made today, never lose hope in His mercy."
    const val REMINDER_BN = "আজ রাতে চোখ বন্ধ করার আগে আল্লাহর দিকে ফিরে আসুন। আজ যত ভুলই করে থাকুন না কেন, তাঁর রহমত থেকে কখনো নিরাশ হবেন না।"

    // সহীহ বুখারি ৬৩০৬
    const val SAYYID_AR = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ"
    const val SAYYID_PRON = "আল্লাহুম্মা আনতা রাব্বী, লা ইলাহা ইল্লা আনতা, খালাকতানী ওয়া আনা আবদুকা, ওয়া আনা আলা আহদিকা ওয়া ওয়াদিকা মাসতাতা'তু, আঊযু বিকা মিন শাররি মা সানা'তু, আবূউ লাকা বিনি'মাতিকা আলাইয়া, ওয়া আবূউ বিযানবী ফাগফির লী, ফাইন্নাহূ লা ইয়াগফিরুয যুনূবা ইল্লা আনতা।"
    const val SAYYID_BN = "হে আল্লাহ! আপনি আমার রব, আপনি ছাড়া কোনো ইলাহ নেই। আপনি আমাকে সৃষ্টি করেছেন, আমি আপনার বান্দা। আমি যথাসাধ্য আপনার অঙ্গীকার ও প্রতিশ্রুতির ওপর আছি। আমি যা করেছি তার অনিষ্ট থেকে আপনার কাছে আশ্রয় চাই। আমার ওপর আপনার নিয়ামত স্বীকার করছি এবং আমার গুনাহও স্বীকার করছি। অতএব আমাকে ক্ষমা করুন; কেননা আপনি ছাড়া আর কেউ গুনাহ ক্ষমা করতে পারে না।"
    const val SAYYID_EN = "O Allah, You are my Lord; none has the right to be worshipped but You. You created me and I am Your servant, and I keep Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favour upon me and I acknowledge my sin, so forgive me, for none forgives sins but You."

    fun build(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val d = PmStore.doneSet(c)

        // প্রেরণামূলক স্মরণ
        val rem = PmUi.card(c, 6).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.parseColor("#0E2A22"), PmUi.CARD)).apply {
                setStroke(PmUi.dp(c, 1), Ui.withAlpha(PmUi.GOLD, 110)); cornerRadius = PmUi.dp(c, 22).toFloat()
            }
        }
        rem.addView(PmUi.tv(c, PmUi.tr(c, REMINDER_BN, REMINDER_EN), 15.5f, PmUi.TXT, true).apply { setLineSpacing(0f, 1.3f) })
        rem.addView(PmUi.tv(c, PmUi.tr(c, "সূত্র: ", "Source: ") + "Quran 39:53", 11.5f, Ui.withAlpha(PmUi.GOLD, 220)).apply { setPadding(0, PmUi.dp(c, 8), 0, 0) })
        root.addView(rem)

        // আত্মসমালোচনা চেকলিস্ট
        val list = PmContent.inGroup("tawbah_check")
        val chk = PmUi.card(c, 12)
        val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(PmUi.tv(c, PmUi.tr(c, "আত্মসমালোচনার চেকলিস্ট", "Self-reflection checklist"), 15.5f, PmUi.TXT, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(PmUi.chip(c, PmUi.dg(c, "${list.count { d.contains(it.id) }}/${list.size}"), PmUi.GREEN, true))
        chk.addView(head)
        list.forEachIndexed { i, item ->
            if (i > 0) chk.addView(PmUi.divider(c))
            chk.addView(PmUi.checkRow(c, item, d.contains(item.id), showKind = false) { v -> PmStore.setDone(c, item.id, v); rebuild() })
        }
        root.addView(chk)

        // সাইয়িদুল ইস্তিগফার
        val sy = PmUi.card(c, 12)
        sy.addView(PmUi.tv(c, PmUi.tr(c, "সাইয়িদুল ইস্তিগফার", "Sayyidul Istighfar"), 15.5f, PmUi.TXT, true))
        sy.addView(PmUi.duaBlock(c, SAYYID_AR, SAYYID_PRON, SAYYID_BN, SAYYID_EN, "Sahih al-Bukhari 6306"))
        root.addView(sy)

        // আসতাগফিরুল্লাহ কাউন্টার
        val n = PmStore.count(c, ISTIGHFAR_KEY)
        val ast = PmUi.card(c, 12)
        ast.addView(PmUi.tv(c, PmUi.tr(c, "আসতাগফিরুল্লাহ", "Astaghfirullah"), 15.5f, PmUi.TXT, true))
        ast.addView(PmUi.arabic(c, "أَسْتَغْفِرُ اللَّهَ", 26f).apply { gravity = Gravity.CENTER })
        ast.addView(PmUi.tv(c, PmUi.tr(c, "আসতাগফিরুল্লাহ — আমি আল্লাহর কাছে ক্ষমা চাই।", "Astaghfirullah — I seek forgiveness from Allah."), 13f, PmUi.TXT2).apply { gravity = Gravity.CENTER })
        ast.addView(PmUi.tv(c, PmUi.tr(c, "সূত্র: ", "Source: ") + "Sahih Muslim 2702", 11.5f, Ui.withAlpha(PmUi.GOLD, 220)).apply { gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 4), 0, 0) })
        ast.addView(PmUi.tv(c, PmUi.dg(c, "$n / $ISTIGHFAR_TARGET"), 30f, PmUi.GREEN, true).apply { gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 10), 0, 0) })
        ast.addView(PmUi.bar(c, n.toFloat() / ISTIGHFAR_TARGET))
        ast.addView(PmUi.primaryButton(c, PmUi.tr(c, "ইস্তিগফার করুন (+১)", "Say Astaghfirullah (+1)")) { PmStore.setCount(c, ISTIGHFAR_KEY, n + 1); rebuild() })
        if (n > 0) ast.addView(PmUi.outlineButton(c, PmUi.tr(c, "রিসেট", "Reset")) { PmStore.setCount(c, ISTIGHFAR_KEY, 0); rebuild() })
        root.addView(ast)

        root.addView(PmUi.note(c, PmUi.tr(c,
            "আন্তরিক তাওবাহর তিনটি অংশ: গুনাহ ছেড়ে দেওয়া, অনুতপ্ত হওয়া এবং আর না করার দৃঢ় সংকল্প। অন্যের হক নষ্ট হয়ে থাকলে তা ফিরিয়ে দেওয়া বা মাফ চাওয়া।",
            "Sincere tawbah means leaving the sin, feeling regret, and resolving not to return. If another person's right was violated, return it or ask their forgiveness.")))

        // তাওবাহ সম্পন্ন বাটন
        val finished = d.contains("tawbah.done")
        if (finished) {
            root.addView(PmUi.primaryButton(c, PmUi.tr(c, "✓ আজকের তাওবাহ সম্পন্ন", "✓ Tonight's tawbah completed"), false) {})
            root.addView(PmUi.tv(c, PmUi.tr(c, "তাওবাহ করার তাওফিক পাওয়া আল্লাহর অনুগ্রহ। তাঁর রহমতের আশা রাখুন।", "Being able to turn back is itself a favour from Allah. Keep hope in His mercy."), 13f, PmUi.TXT2)
                .apply { gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 8), 0, 0) })
            root.addView(PmUi.tv(c, PmUi.tr(c, "টিক সরান", "Undo"), 13f, PmUi.TXT2).apply {
                gravity = Gravity.CENTER; setPadding(0, PmUi.dp(c, 12), 0, PmUi.dp(c, 12))
                setOnClickListener { PmStore.setDone(c, "tawbah.done", false); rebuild() }
            })
        } else {
            root.addView(PmUi.primaryButton(c, PmUi.tr(c, "তাওবাহ সম্পন্ন করুন", "Complete Tawbah")) {
                PmStore.setDone(c, "tawbah.done", true)
                PracticingMuslim.toast(c, PmUi.tr(c, "আল্লাহ আমাদের ক্ষমা করুন", "May Allah forgive us"))
                rebuild()
            })
        }
        return root
    }
}
