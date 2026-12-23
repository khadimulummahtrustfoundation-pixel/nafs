package com.NafsGuard.guard

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.text.InputType
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

/** দোকান, মেস/মিল ও ট্যুরের আলাদা হিসাব। এন্ট্রি: k = ধরন, n = নাম, v = পরিমাণ */
object HisabMore {
    private val keys = listOf("shop", "mess", "tour")
    private val actions = listOf(
        listOf("cash" to "নগদ বিক্রি", "due" to "বাকি বিক্রি", "paid" to "বাকি আদায়", "in" to "স্টক তোলা (সংখ্যা)", "sold" to "স্টক বিক্রি (সংখ্যা)"),
        listOf("meal" to "মিল যোগ", "dep" to "টাকা জমা", "cost" to "মেসের বাজার খরচ"),
        listOf("dep" to "সদস্যের জমা", "cost" to "ট্যুর খরচ", "budget" to "বাজেট ঠিক করুন"))

    fun build(a: Activity, root: LinearLayout, m: Int, refresh: () -> Unit) {
        val sp = a.getSharedPreferences("hisab", 0)
        val j = JSONArray(sp.getString(keys[m], "[]"))
        val l = (0 until j.length()).map { j.getJSONObject(it) }
        fun store(x: List<JSONObject>) { sp.edit().putString(keys[m], JSONArray(x).toString()).apply(); refresh() }
        fun of(k: String) = l.filter { it.getString("k") == k }
        fun sum(x: List<JSONObject>) = x.sumOf { it.getDouble("v") }
        fun d(v: Double) = PmUi.dg(a, java.text.DecimalFormat("#,##0.##").format(v))
        fun names(vararg k: String) = l.filter { it.getString("k") in k }.map { it.getString("n") }.distinct()

        val lines = mutableListOf<String>()
        when (m) {
            0 -> {
                lines += "মোট বিক্রি: ৳ ${d(sum(of("cash")) + sum(of("due")))}"
                lines += "মোট বাকি: ৳ ${d(sum(of("due")) - sum(of("paid")))}"
                names("due", "paid").forEach { n ->
                    lines += "👤 $n — বাকি ৳ ${d(sum(of("due").filter { it.getString("n") == n }) - sum(of("paid").filter { it.getString("n") == n }))}"
                }
                names("in", "sold").forEach { n ->
                    lines += "📦 $n — স্টকে ${d(sum(of("in").filter { it.getString("n") == n }) - sum(of("sold").filter { it.getString("n") == n }))}"
                }
            }
            1 -> {
                val meals = sum(of("meal")); val rate = if (meals > 0) sum(of("cost")) / meals else 0.0
                lines += "মোট মিল: ${d(meals)}  •  খরচ: ৳ ${d(sum(of("cost")))}"
                lines += "মিল রেট: ৳ ${d(rate)}"
                names("meal", "dep").forEach { n ->
                    val own = sum(of("meal").filter { it.getString("n") == n })
                    val bal = sum(of("dep").filter { it.getString("n") == n }) - own * rate
                    lines += "👤 $n — মিল ${d(own)}, ${if (bal >= 0) "ফেরত পাবে" else "দিতে হবে"} ৳ ${d(Math.abs(bal))}"
                }
            }
            else -> {
                val cost = sum(of("cost")); val budget = of("budget").lastOrNull()?.getDouble("v") ?: 0.0
                val members = names("dep")
                lines += "জমা: ৳ ${d(sum(of("dep")))}  •  খরচ: ৳ ${d(cost)}"
                if (budget > 0) lines += "বাজেট: ৳ ${d(budget)}" + if (cost > budget) "  ⚠ বাজেট অতিক্রম করেছে!" else ""
                members.forEach { n ->
                    val bal = sum(of("dep").filter { it.getString("n") == n }) - cost / members.size
                    lines += "👤 $n — ${if (bal >= 0) "ফেরত পাবে" else "দিতে হবে"} ৳ ${d(Math.abs(bal))}"
                }
            }
        }
        val card = PmUi.card(a)
        lines.forEach { card.addView(PmUi.tv(a, it, 14.5f)) }
        root.addView(card)

        actions[m].forEach { (k, label) ->
            root.addView(PmUi.outlineButton(a, "＋ $label") {
                val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
                val name = EditText(a).apply { hint = if (k == "in" || k == "sold") "পণ্যের নাম" else if (k == "cost") "খরচের বিবরণ" else "ব্যক্তির নাম" }
                val v = EditText(a).apply { hint = "পরিমাণ"; inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
                if (k != "budget" && k != "cash") box.addView(name)
                box.addView(v)
                AlertDialog.Builder(a).setTitle(label).setView(box).setNegativeButton("বাতিল", null).setPositiveButton("সেভ") { _, _ ->
                    val x = v.text.toString().toDoubleOrNull() ?: return@setPositiveButton
                    val n = name.text.toString().trim().ifEmpty { label }
                    store(l + JSONObject().put("k", k).put("n", n).put("v", x))
                }.show()
            })
        }
        l.reversed().take(20).forEach { o ->
            val label = actions[m].firstOrNull { it.first == o.getString("k") }?.second
            root.addView(PmUi.tv(a, "$label • ${o.getString("n")} • ${d(o.getDouble("v"))}   ✕", 13f, PmUi.TXT2).apply {
                setPadding(0, PmUi.dp(a, 10), 0, 0)
                setOnClickListener { AlertDialog.Builder(a).setMessage("এন্ট্রি মুছবেন?").setPositiveButton("মুছুন") { _, _ -> store(l - o) }.setNegativeButton("না", null).show() }
            })
        }
        root.addView(PmUi.outlineButton(a, "↗ রিপোর্ট শেয়ার") {
            a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n")), "শেয়ার"))
        })
    }
}
