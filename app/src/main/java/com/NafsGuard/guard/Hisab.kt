package com.NafsGuard.guard

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

/** হিসাব ট্যাব: আয়-ব্যয়, ওয়ালেট, দেনা-পাওনা, বাজার তালিকা, রিপোর্ট, যাকাত ও ক্যালকুলেটর। ডেটা শুধু ফোনে থাকে। */
object Hisab {
    private val wallets = listOf("নগদ ক্যাশ", "বিকাশ", "নগদ", "ব্যাংক")
    private val outCats = listOf("বাজার", "বাসা ভাড়া", "যাতায়াত", "শিক্ষা", "চিকিৎসা", "বিল", "সদকা / দান", "অন্যান্য")
    private val inCats = listOf("বেতন", "ব্যবসা", "উপহার", "অন্যান্য")
    private val bills = listOf("বিদ্যুৎ বিল" to R.drawable.ic_bill_bolt, "গ্যাস বিল" to R.drawable.ic_bill_local_fire_department,
        "পানি বিল" to R.drawable.ic_bill_water_drop, "ইন্টারনেট" to R.drawable.ic_bill_wifi, "মোবাইল রিচার্জ" to R.drawable.ic_bill_smartphone,
        "বাসা ভাড়া" to R.drawable.ic_bill_home, "স্কুল ফি" to R.drawable.ic_bill_school, "ডিশ / টিভি" to R.drawable.ic_bill_tv,
        "চিকিৎসা" to R.drawable.ic_bill_medical_services, "যাতায়াত" to R.drawable.ic_bill_directions_bus)
    private val hadiths = listOf(
        "আল্লাহ সেই ব্যক্তির উপর রহম করুন, যে বেচা-কেনা ও পাওনা চাওয়ায় নম্র।" to "সহীহ বুখারী ২০৭৬",
        "সদকা করলে সম্পদ কমে না।" to "সহীহ মুসলিম ২৫৮৮",
        "সামর্থ্যবান ব্যক্তির ঋণ পরিশোধে টালবাহানা করা জুলুম।" to "সহীহ বুখারী ২২৮৭",
        "শ্রমিকের ঘাম শুকানোর আগেই তার পারিশ্রমিক দিয়ে দাও।" to "ইবনে মাজাহ ২৪৪৩",
        "উপরের (দাতার) হাত নিচের (গ্রহীতার) হাতের চেয়ে উত্তম।" to "সহীহ বুখারী ১৪২৯")
    private var page = 0
    private var thisMonth = true

    private fun load(a: Activity, k: String): JSONArray =
        try { JSONArray(a.getSharedPreferences("hisab", 0).getString(k, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(a: Activity, k: String, v: JSONArray) = a.getSharedPreferences("hisab", 0).edit().putString(k, v.toString()).apply()
    private fun list(a: Activity, k: String) = load(a, k).let { j -> (0 until j.length()).map { j.getJSONObject(it) } }
    private fun put(a: Activity, k: String, l: List<JSONObject>) = save(a, k, JSONArray(l))
    private fun money(a: Activity, v: Double) = PmUi.dg(a, "৳ " + java.text.DecimalFormat("#,##0.##").format(v))
    private fun month(t: Long) = SimpleDateFormat("yyyyMM", Locale.US).format(Date(t))
    private fun num(s: String) = s.map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("").trim().toDoubleOrNull()

    /** ওয়ালেটে প্রভাব: আয় +, ব্যয় −, বাকি পাওনা −, বাকি দেনা +, ট্রান্সফার এক ওয়ালেট থেকে অন্যটিতে */
    private fun effect(o: JSONObject, w: String?): Double {
        val v = o.getDouble("amt")
        if (o.getString("t") == "tr") return if (w == null) 0.0 else (if (o.getString("to") == w) v else 0.0) - (if (o.getString("w") == w) v else 0.0)
        if ((w != null && o.getString("w") != w) || o.optBoolean("done")) return 0.0
        return if (o.getString("t") == "in" || o.getString("t") == "dena") v else -v
    }

    fun build(a: Activity, root: LinearLayout, refresh: () -> Unit) {
        val all = list(a, "tx")
        val now = month(System.currentTimeMillis())
        val shown = all.filter { !thisMonth || month(it.getLong("at")) == now }
        fun total(l: List<JSONObject>, t: String) = l.filter { it.getString("t") == t && !it.optBoolean("done") }.sumOf { it.getDouble("amt") }
        val income = total(shown, "in"); val expense = total(shown, "out")
        val balance = all.sumOf { effect(it, null) }

        // হাদিস ব্যানার: ৫ সেকেন্ড পরপর স্লাইড
        root.addView(ViewFlipper(a).apply {
            hadiths.forEach { (text, ref) ->
                val c = PmUi.card(a)
                c.background = GradientDrawable().apply {
                    setColor(PmUi.CARD); setStroke(PmUi.dp(a, 1), PmUi.GOLD); cornerRadius = PmUi.dp(a, 20).toFloat()
                }
                c.addView(PmUi.tv(a, "📖 হাদিস", 12f, PmUi.GOLD, true))
                c.addView(PmUi.tv(a, text, 15f))
                c.addView(PmUi.tv(a, "— $ref", 12f, PmUi.TXT2))
                addView(c)
            }
            inAnimation = android.view.animation.AnimationUtils.loadAnimation(a, android.R.anim.slide_in_left)
            outAnimation = android.view.animation.AnimationUtils.loadAnimation(a, android.R.anim.slide_out_right)
            flipInterval = 5000
            isAutoStart = true
        })

        val hero = PmUi.card(a).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(PmUi.GREEN2, PmUi.CARD)).apply {
                cornerRadius = PmUi.dp(a, 24).toFloat(); setStroke(PmUi.dp(a, 1), PmUi.GOLD)
            }
        }
        hero.addView(PmUi.arabic(a, "بِسْمِ اللهِ الرَّحْمٰنِ الرَّحِيْمِ", 20f))
        hero.addView(PmUi.tv(a, "☪  মোট ব্যালেন্স", 13f, PmUi.GOLD, true))
        hero.addView(PmUi.tv(a, money(a, balance), 32f, PmUi.TXT, true))
        hero.addView(PmUi.tv(a, "আয় ${money(a, income)}   •   ব্যয় ${money(a, expense)}", 13.5f))
        root.addView(hero)

        root.addView(PmUi.chipSelector(a, listOf("খাতা", "ওয়ালেট", "দেনা-পাওনা", "বাজার", "বিশ্লেষণ", "দোকান", "মেস ও মিল", "ট্যুর"), page) { page = it; refresh() })
        root.addView(PmUi.primaryButton(a, "🧮  ক্যালকুলেটর") { calculator(a) })

        fun row(o: JSONObject) = PmUi.card(a, 8).apply {
            val t = o.getString("t")
            val label = mapOf("in" to "আয়", "out" to "ব্যয়", "pawna" to "পাবো", "dena" to "দেবো", "tr" to "ট্রান্সফার")[t]
            addView(PmUi.tv(a, "${o.optString("name")}  •  ${money(a, o.getDouble("amt"))}", 15f, if (t == "in" || t == "pawna") PmUi.GREEN else PmUi.GOLD, true))
            val date = PmUi.dg(a, SimpleDateFormat("d/M/yyyy", Locale.US).format(Date(o.getLong("at"))))
            addView(PmUi.tv(a, "$label • ${o.getString("w")}${if (t == "tr") " → " + o.getString("to") else ""} • $date${if (o.optBoolean("done")) " • ✓ পরিশোধিত" else ""}", 12f, PmUi.TXT2))
            bills.firstOrNull { o.optString("name").substringBefore(" –") == it.first }?.let {
                (getChildAt(0) as TextView).apply {
                    setCompoundDrawablesRelativeWithIntrinsicBounds(it.second, 0, 0, 0)
                    compoundDrawablePadding = PmUi.dp(a, 8)
                }
            }
            setOnClickListener {
                val debt = (t == "pawna" || t == "dena") && !o.optBoolean("done")
                AlertDialog.Builder(a).setTitle(o.optString("name"))
                    .setItems(if (debt) arrayOf("পরিশোধ হয়েছে", "মুছে ফেলুন") else arrayOf("মুছে ফেলুন")) { _, i ->
                        val l = list(a, "tx"); val x = l.firstOrNull { it.getLong("at") == o.getLong("at") } ?: return@setItems
                        if (debt && i == 0) { x.put("done", true); put(a, "tx", l) } else put(a, "tx", l - x)
                        refresh()
                    }.show()
            }
        }

        when (page) {
            0 -> {
                root.addView(PmUi.primaryButton(a, "＋ আয় যোগ") { entry(a, "in", refresh) })
                root.addView(PmUi.primaryButton(a, "－ ব্যয় যোগ") { entry(a, "out", refresh) })
                val grid = PmUi.card(a)
                grid.addView(PmUi.tv(a, "বিল ও খরচ", 15f, PmUi.GOLD, true))
                bills.chunked(5).forEach { line ->
                    val r = LinearLayout(a)
                    line.forEach { (name, icon) ->
                        r.addView(LinearLayout(a).apply {
                            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                            setPadding(0, PmUi.dp(a, 10), 0, 0)
                            addView(ImageView(a).apply {
                                setImageResource(icon); setColorFilter(PmUi.GOLD)
                                val p = PmUi.dp(a, 10); setPadding(p, p, p, p)
                                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(PmUi.BORDER) }
                            }, LinearLayout.LayoutParams(PmUi.dp(a, 46), PmUi.dp(a, 46)))
                            addView(PmUi.tv(a, name, 10.5f).apply { gravity = Gravity.CENTER })
                            setOnClickListener { entry(a, "out", refresh, name) }
                        }, LinearLayout.LayoutParams(0, -2, 1f))
                    }
                    grid.addView(r)
                }
                root.addView(grid)
                all.filter { it.getString("t") == "in" || it.getString("t") == "out" }.reversed().take(30).forEach { root.addView(row(it)) }
            }
            1 -> {
                wallets.forEach { w ->
                    val card = PmUi.card(a, 8)
                    card.addView(PmUi.tv(a, w, 13f, PmUi.TXT2))
                    card.addView(PmUi.tv(a, money(a, all.sumOf { effect(it, w) }), 20f, PmUi.GREEN, true))
                    root.addView(card)
                }
                root.addView(PmUi.primaryButton(a, "⇄ ট্রান্সফার") { entry(a, "tr", refresh) })
                all.filter { it.getString("t") == "tr" }.reversed().take(10).forEach { root.addView(row(it)) }
            }
            2 -> {
                root.addView(PmUi.note(a, "মোট পাবো ${money(a, total(all, "pawna"))}  •  মোট দেবো ${money(a, total(all, "dena"))}\nঋণ লিখে রাখুন (সূরা বাকারা ২:২৮২)", true))
                root.addView(PmUi.primaryButton(a, "＋ পাওনা (আমি দিলাম)") { entry(a, "pawna", refresh) })
                root.addView(PmUi.primaryButton(a, "＋ দেনা (আমি নিলাম)") { entry(a, "dena", refresh) })
                all.filter { it.getString("t") == "pawna" || it.getString("t") == "dena" }.reversed().forEach { root.addView(row(it)) }
            }
            3 -> {
                val items = list(a, "bazar")
                val card = PmUi.card(a)
                card.addView(PmUi.tv(a, "বাজার তালিকা (চেপে ধরলে মুছবে)", 15f, PmUi.GOLD, true))
                items.forEachIndexed { i, o ->
                    card.addView(CheckBox(a).apply {
                        text = o.getString("n"); setTextColor(PmUi.TXT); isChecked = o.optBoolean("ok")
                        setOnCheckedChangeListener { _, v -> o.put("ok", v); put(a, "bazar", items) }
                        setOnLongClickListener { put(a, "bazar", items.filterIndexed { j, _ -> j != i }); refresh(); true }
                    })
                }
                root.addView(card)
                root.addView(PmUi.primaryButton(a, "＋ জিনিস যোগ") {
                    val e = field(a, "যেমন: চাল ৫ কেজি", false)
                    AlertDialog.Builder(a).setTitle("বাজার").setView(e).setPositiveButton("যোগ") { _, _ ->
                        val n = e.text.toString().trim()
                        if (n.isNotEmpty()) { put(a, "bazar", items + JSONObject().put("n", n)); refresh() }
                    }.setNegativeButton("বাতিল", null).show()
                })
            }
            4 -> {
                root.addView(PmUi.chipSelector(a, listOf("চলতি মাস", "সর্বমোট"), if (thisMonth) 0 else 1) { thisMonth = it == 0; refresh() })
                val cats = shown.filter { it.getString("t") == "out" }.groupBy { it.optString("name").substringBefore(" –") }
                    .mapValues { e -> e.value.sumOf { it.getDouble("amt") } }.toList().sortedByDescending { it.second }
                val card = PmUi.card(a)
                if (cats.isEmpty()) card.addView(PmUi.tv(a, "এখনো কোনো ব্যয় নেই", 13f, PmUi.TXT2))
                cats.forEach { (n, v) ->
                    val f = (v / expense).toFloat()
                    card.addView(PmUi.tv(a, "$n  •  ${money(a, v)}  (${PmUi.dg(a, "${(f * 100).toInt()}%")})", 13.5f))
                    card.addView(PmUi.bar(a, f, PmUi.GOLD))
                }
                root.addView(card)
                root.addView(PmUi.primaryButton(a, "↗ রিপোর্ট শেয়ার") {
                    val s = "হিসাব রিপোর্ট (${if (thisMonth) "চলতি মাস" else "সর্বমোট"})\nআয়: ${money(a, income)}\nব্যয়: ${money(a, expense)}\n" +
                        cats.joinToString("\n") { "• ${it.first}: ${money(a, it.second)}" }
                    a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, s), "শেয়ার"))
                })
                root.addView(PmUi.primaryButton(a, "🕌 যাকাত হিসাব (২.৫%)") {
                    val e = field(a, "যাকাতযোগ্য মোট সম্পদ (ঋণ বাদে)", true)
                    AlertDialog.Builder(a).setTitle("যাকাত").setView(e).setPositiveButton("হিসাব") { _, _ ->
                        val v = num(e.text.toString()) ?: return@setPositiveButton
                        AlertDialog.Builder(a).setMessage("২.৫% = ${money(a, v * 0.025)}\n\nসম্পদ নিসাব পরিমাণ হলে ও এক চান্দ্র বছর পূর্ণ হলে যাকাত ফরজ। বিস্তারিত আলেমের কাছে জেনে নিন।")
                            .setPositiveButton("ঠিক আছে", null).show()
                    }.show()
                })
            }
            else -> HisabMore.build(a, root, page - 5, refresh)
        }
    }

    private fun field(a: Activity, h: String, number: Boolean) = EditText(a).apply {
        hint = h
        if (number) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    }

    private fun spin(a: Activity, l: List<String>) = Spinner(a).apply {
        adapter = ArrayAdapter(a, android.R.layout.simple_spinner_dropdown_item, l)
    }

    private fun entry(a: Activity, t: String, refresh: () -> Unit, bill: String? = null) {
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; val p = PmUi.dp(a, 20); setPadding(p, p, p, 0) }
        val amt = field(a, "টাকার পরিমাণ", true)
        val wallet = spin(a, wallets); val to = spin(a, wallets)
        val cat = spin(a, if (t == "in") inCats else outCats)
        val note = field(a, if (t == "in" || t == "out") "নোট (ঐচ্ছিক)" else "ব্যক্তির নাম", false)
        box.addView(amt); box.addView(wallet)
        if (t == "tr") box.addView(to) else { if (bill == null && (t == "in" || t == "out")) box.addView(cat); box.addView(note) }
        AlertDialog.Builder(a).setTitle(bill).setView(box).setNegativeButton("বাতিল", null).setPositiveButton("সেভ") { _, _ ->
            val v = num(amt.text.toString())
            val w = wallet.selectedItem.toString(); val w2 = to.selectedItem.toString()
            if (v == null || v <= 0 || (t == "tr" && w == w2)) {
                Toast.makeText(a, "সঠিক পরিমাণ / ওয়ালেট দিন", Toast.LENGTH_SHORT).show(); return@setPositiveButton
            }
            val n = note.text.toString().trim()
            val name = when (t) {
                "in", "out" -> (bill ?: cat.selectedItem.toString()) + if (n.isEmpty()) "" else " – $n"
                "tr" -> "ট্রান্সফার"
                else -> n.ifEmpty { "নাম নেই" }
            }
            put(a, "tx", list(a, "tx") + JSONObject().put("t", t).put("amt", v).put("w", w).put("to", w2)
                .put("name", name).put("at", System.currentTimeMillis()))
            refresh()
        }.show()
    }

    private fun calculator(a: Activity) {
        var exp = ""
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(PmUi.BG); val p = PmUi.dp(a, 12); setPadding(p, p, p, p) }
        val screen = PmUi.tv(a, "0", 30f, PmUi.GOLD, true).apply { gravity = Gravity.END }
        box.addView(screen)
        listOf("C ⌫ % ÷", "7 8 9 ×", "4 5 6 −", "1 2 3 +", "00 0 . =").forEach { line ->
            val r = LinearLayout(a)
            line.split(" ").forEach { k ->
                r.addView(Button(a).apply {
                    text = k; textSize = 20f; setTextColor(PmUi.TXT)
                    background = GradientDrawable().apply {
                        setColor(if (k == "=") PmUi.GREEN2 else PmUi.CARD); setStroke(PmUi.dp(a, 1), PmUi.BORDER); cornerRadius = PmUi.dp(a, 14).toFloat()
                    }
                    setOnClickListener {
                        exp = when (k) {
                            "C" -> ""
                            "⌫" -> exp.dropLast(1)
                            "=" -> eval(exp)?.let { java.math.BigDecimal.valueOf(it).setScale(6, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() } ?: exp
                            else -> exp + k
                        }
                        screen.text = exp.ifEmpty { "0" }
                    }
                }, LinearLayout.LayoutParams(0, PmUi.dp(a, 58), 1f).apply { val m = PmUi.dp(a, 3); setMargins(m, m, m, m) })
            }
            box.addView(r)
        }
        AlertDialog.Builder(a).setView(box).setPositiveButton("বন্ধ", null).show()
    }

    /** গুণ-ভাগ আগে, তারপর যোগ-বিয়োগ; % মানে ১০০ দিয়ে ভাগ */
    private fun eval(s: String): Double? {
        var sum = 0.0; var term = 1.0; var op = '×'; var sign = 1.0; var n = ""
        for (ch in "$s+") {
            if (ch.isDigit() || ch == '.' || (ch == '-' && n.isEmpty())) { n += ch; continue }
            if (ch == '%') { n = ((n.toDoubleOrNull() ?: return null) / 100).toBigDecimal().toPlainString(); continue }
            val v = n.toDoubleOrNull() ?: return null
            if (op == '÷' && v == 0.0) return null
            term = if (op == '÷') term / v else term * v
            n = ""
            if (ch == '+' || ch == '−') { sum += sign * term; term = 1.0; op = '×'; sign = if (ch == '+') 1.0 else -1.0 } else op = ch
        }
        return sum
    }
}
