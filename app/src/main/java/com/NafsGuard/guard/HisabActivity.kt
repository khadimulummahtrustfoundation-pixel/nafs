package com.NafsGuard.guard

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.MediaStore
import android.text.InputType
import android.view.*
import android.widget.*
import org.json.*
import java.text.SimpleDateFormat
import java.util.*

/** "আরও" ট্যাবের হিসাব: আয়-খরচ, বাকি, রিপোর্ট ও রসিদ (ডেটা শুধু এই ফোনে থাকে) */
class HisabActivity : Activity() {
    private val green = Color.parseColor("#0B6B2F")
    private val soft = Color.parseColor("#E3F6E8")
    private val red = Color.parseColor("#E5333F")
    private val pink = Color.parseColor("#FDE8E9")
    private val ink = Color.parseColor("#15212B")
    private val grey = Color.parseColor("#667085")
    private val page = Color.parseColor("#F4F7F9")

    private var screen = "home"
    private var income = true
    private var owedToMe = true
    private var period = 1          // ০ দৈনিক, ১ মাসিক, ২ বার্ষিক
    private var receiptId = 0L
    private var date = System.currentTimeMillis()
    private val sp by lazy { getSharedPreferences("hisab", MODE_PRIVATE) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Trial.block(this)) return
        if (!Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        window.statusBarColor = green
        window.navigationBarColor = Color.WHITE
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        show("home")
    }
    override fun onStart() { super.onStart(); Session.started++ }
    override fun onResume() {
        super.onResume(); Session.keep = false
        if (Access.enforceExpiry(this) || !Prefs.loggedIn(this) || !Session.unlocked) finish()
    }
    override fun onStop() {
        super.onStop(); Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (screen == "home") finish() else show("home") }

    // ---------- ডেটা ----------
    private fun load(key: String): MutableList<JSONObject> {
        val a = JSONArray(sp.getString(key, "[]"))
        return MutableList(a.length()) { a.getJSONObject(it) }
    }
    private fun save(key: String, l: List<JSONObject>) { sp.edit().putString(key, JSONArray(l).toString()).apply() }
    private fun sum(l: List<JSONObject>, inc: Boolean) = l.filter { it.getBoolean("in") == inc }.sumOf { it.getLong("amt") }
    private fun money(n: Long) = (if (n < 0) "-" else "") + "৳ " + String.format(Locale.US, "%,d", Math.abs(n))
    private fun day(t: Long, f: String = "d MMMM, yyyy") = SimpleDateFormat(f, Locale("bn", "BD")).format(Date(t))

    // ---------- ছোট UI সহায়ক ----------
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun box(color: Int, r: Int = 16) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }
    private fun tv(s: String, size: Float = 14f, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); typeface = Ui.tf(this@HisabActivity, bold)
    }
    private fun col(color: Int = Color.WHITE, pad: Int = 14) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = box(color); setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
    }
    private fun row(vararg v: View) = LinearLayout(this).apply {
        v.forEachIndexed { i, x -> addView(x, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) leftMargin = dp(8) }) }
    }
    private fun LinearLayout.put(v: View, top: Int = 10) = addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
    private fun button(s: String, fill: Int = green, fg: Int = Color.WHITE, onTap: () -> Unit) = tv(s, 14.5f, fg, true).apply {
        gravity = Gravity.CENTER; background = box(fill, 24); setPadding(dp(8), dp(13), dp(8), dp(13)); setOnClickListener { onTap() }
    }
    private fun stat(label: String, value: Long, fill: Int, fg: Int) = col(fill, 10).apply {
        addView(tv(label, 12f, ink).apply { gravity = Gravity.CENTER })
        addView(tv(money(value), 17f, fg, true).apply { gravity = Gravity.CENTER })
    }
    private fun line(left: String, sub: String, right: String, color: Int) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(8))
        val names = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        names.addView(tv(left, 15f, ink, true)); names.addView(tv(sub, 12f, grey))
        addView(names, LinearLayout.LayoutParams(0, -2, 1f))
        addView(tv(right, 16f, color, true))
    }
    private fun field(hint: String, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply {
        this.hint = hint; inputType = type; setTextColor(ink); setHintTextColor(grey)
        background = box(Color.WHITE, 12).apply { setStroke(dp(1), Color.LTGRAY) }
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }
    private fun tabs(names: List<String>, sel: Int, pick: (Int) -> Unit) =
        row(*names.mapIndexed { i, n -> button(n, if (i == sel) green else Color.WHITE, if (i == sel) Color.WHITE else ink) { pick(i) } }.toTypedArray())
    private fun confirm(msg: String, yes: String, action: () -> Unit) {
        AlertDialog.Builder(this).setMessage(msg).setPositiveButton(yes) { _, _ -> action() }.setNegativeButton("বাতিল", null).show()
    }

    // ---------- কাঠামো ----------
    private fun show(s: String) {
        screen = s
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(4), dp(14), dp(20)) }
        val heading = when (s) { "add" -> "নতুন লেনদেন"; "list" -> "লেনদেন"; "due" -> "বাকি হিসাব"; "report" -> "রিপোর্ট"; "receipt" -> "রসিদ"; else -> "হিসাব" }
        val head = tv("←  $heading", 21f, Color.WHITE, true).apply {
            setBackgroundColor(green); setPadding(dp(16), dp(16), dp(16), dp(16)); setOnClickListener { onBackPressed() }
        }
        when (s) { "add" -> addPage(body); "list" -> listPage(body); "due" -> duePage(body); "report" -> reportPage(body); "receipt" -> receiptPage(body); else -> homePage(body) }
        val nav = row(*listOf("home" to "⌂\nহোম", "list" to "☰\nলেনদেন", "due" to "⚖\nবাকি হিসাব", "report" to "▥\nরিপোর্ট", "receipt" to "▤\nরসিদ").map { (k, n) ->
            tv(n, 11.5f, if (k == s) green else grey, k == s).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(6))
                setOnClickListener { if (k == "receipt") receiptId = 0L; show(k) }
            }
        }.toTypedArray()).apply { setBackgroundColor(Color.WHITE) }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(page)
            addView(head, LinearLayout.LayoutParams(-1, -2))
            addView(ScrollView(context).apply { addView(body) }, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(nav, LinearLayout.LayoutParams(-1, -2))
        })
    }

    private fun homePage(b: LinearLayout) {
        val all = load("tx"); val dues = load("due")
        val inc = sum(all, true); val exp = sum(all, false)
        b.put(col(green, 18).apply {
            addView(tv("বর্তমান ব্যালেন্স", 14f, Color.WHITE))
            addView(tv(money(inc - exp), 32f, Color.WHITE, true))
        })
        b.put(row(stat("মোট আয়", inc, soft, green), stat("মোট খরচ", exp, pink, red)))
        b.put(row(button("+ আয় যোগ করুন") { startAdd(true) }, button("− খরচ যোগ করুন", red) { startAdd(false) }))
        b.put(col().apply {
            addView(tv("সাম্প্রতিক লেনদেন", 16f, ink, true))
            entries(this, all.sortedByDescending { it.getLong("d") }.take(3))
        })
        b.put(row(stat("বাকি পাওনা", sum(dues, true), soft, green), stat("বাকি দিতে হবে", sum(dues, false), pink, red)).apply { setOnClickListener { show("due") } })
    }

    private fun startAdd(inc: Boolean) { income = inc; date = System.currentTimeMillis(); show("add") }

    private fun entries(into: LinearLayout, l: List<JSONObject>) {
        if (l.isEmpty()) into.addView(tv("এখনো কোনো লেনদেন নেই। আয় বা খরচ যোগ করুন।", 13f, grey))
        l.forEach { t ->
            val inc = t.getBoolean("in")
            into.addView(line(t.getString("cat"), day(t.getLong("d")), (if (inc) "+" else "-") + money(t.getLong("amt")), if (inc) green else red).apply {
                setOnClickListener { receiptId = t.getLong("id"); show("receipt") }
                setOnLongClickListener {
                    confirm("এই লেনদেন মুছে ফেলবেন?", "মুছুন") { save("tx", load("tx").filter { it.getLong("id") != t.getLong("id") }); show(screen) }; true
                }
            })
        }
    }

    private fun addPage(b: LinearLayout) {
        val amount = field("৳ পরিমাণ লিখুন", InputType.TYPE_CLASS_NUMBER)
        val note = field("নোট (ঐচ্ছিক)")
        val cats = if (income) listOf("কাজের আয়", "বেতন", "ব্যবসা", "কাস্টমার পেমেন্ট", "অন্যান্য আয়")
                   else listOf("বাজার খরচ", "খাবার খরচ", "যাতায়াত", "বাসা ভাড়া ও বিল", "চিকিৎসা", "দান-সদকা", "অন্যান্য খরচ")
        val spin = Spinner(this).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, cats) }
        b.put(tabs(listOf("আয়", "খরচ"), if (income) 0 else 1) { income = it == 0; show("add") })
        b.put(amount)
        b.put(tv("ক্যাটাগরি নির্বাচন করুন", 14f, ink, true))
        b.put(spin, 2)
        lateinit var dateBtn: TextView
        dateBtn = button("তারিখ: " + day(date), Color.WHITE, ink) {
            val c = Calendar.getInstance().apply { timeInMillis = date }
            DatePickerDialog(this, { _, y, m, d -> c.set(y, m, d); date = c.timeInMillis; dateBtn.text = "তারিখ: " + day(date) },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }
        b.put(dateBtn)
        b.put(note)
        b.put(button("✓ সংরক্ষণ করুন") {
            val n = amount.text.toString().toLongOrNull() ?: 0L
            if (n <= 0) amount.error = "পরিমাণ লিখুন" else {
                receiptId = System.currentTimeMillis()
                save("tx", load("tx") + JSONObject().put("id", receiptId).put("d", date).put("in", income)
                    .put("amt", n).put("cat", spin.selectedItem.toString()).put("note", note.text.toString().trim()))
                show("receipt")
            }
        }, 16)
    }

    private fun listPage(b: LinearLayout) {
        b.put(row(button("+ আয়") { startAdd(true) }, button("− খরচ", red) { startAdd(false) }))
        b.put(col().apply { entries(this, load("tx").sortedByDescending { it.getLong("d") }) })
        b.put(tv("রসিদ দেখতে চাপ দিন, মুছতে চেপে ধরে রাখুন।", 12f, grey))
    }

    private fun duePage(b: LinearLayout) {
        val all = load("due")
        b.put(row(stat("আমি পাবো", sum(all, true), soft, green), stat("আমাকে দিতে হবে", sum(all, false), pink, red)))
        b.put(tabs(listOf("পাওনা", "দিতে হবে"), if (owedToMe) 0 else 1) { owedToMe = it == 0; show("due") })
        b.put(col().apply {
            val l = all.filter { it.getBoolean("in") == owedToMe }
            if (l.isEmpty()) addView(tv("এই তালিকায় কেউ নেই।", 13f, grey))
            l.forEach { p ->
                addView(line(p.getString("name"), p.getString("phone"), money(p.getLong("amt")), if (owedToMe) green else red).apply {
                    setOnClickListener {
                        confirm("${p.getString("name")}: বাকি পরিশোধ হয়ে গেছে?", "হ্যাঁ, তালিকা থেকে সরান") {
                            save("due", load("due").filter { it.getLong("id") != p.getLong("id") }); show("due")
                        }
                    }
                })
            }
        })
        val name = field("নাম")
        val phone = field("মোবাইল নম্বর (ঐচ্ছিক)", InputType.TYPE_CLASS_PHONE)
        val amount = field("৳ পরিমাণ", InputType.TYPE_CLASS_NUMBER)
        b.put(name); b.put(phone); b.put(amount)
        b.put(button("+ বাকি যোগ করুন") {
            val n = amount.text.toString().toLongOrNull() ?: 0L
            if (name.text.isBlank()) name.error = "নাম লিখুন" else if (n <= 0) amount.error = "পরিমাণ লিখুন" else {
                save("due", load("due") + JSONObject().put("id", System.currentTimeMillis()).put("in", owedToMe)
                    .put("name", name.text.toString().trim()).put("phone", phone.text.toString().trim()).put("amt", n))
                show("due")
            }
        })
    }

    private fun reportPage(b: LinearLayout) {
        val all = load("tx")
        val fmt = listOf("yyyyMMdd", "yyyyMM", "yyyy")[period]
        val label = listOf("d MMM", "MMM", "yyyy")[period]
        val unit = listOf(Calendar.DAY_OF_MONTH, Calendar.MONTH, Calendar.YEAR)[period]
        val groups = (5 downTo 0).map { back ->
            val t = Calendar.getInstance().apply { add(unit, -back) }.timeInMillis
            day(t, label) to all.filter { day(it.getLong("d"), fmt) == day(t, fmt) }
        }
        val now = groups.last().second
        b.put(tabs(listOf("দৈনিক", "মাসিক", "বার্ষিক"), period) { period = it; show("report") })
        b.put(tv(listOf("আজকের হিসাব", "এই মাসের হিসাব", "এই বছরের হিসাব")[period], 16f, ink, true))
        b.put(row(stat("আয়", sum(now, true), soft, green), stat("খরচ", sum(now, false), pink, red), stat("সঞ্চয়", sum(now, true) - sum(now, false), Color.WHITE, ink)))
        val values = groups.map { Triple(it.first, sum(it.second, true), sum(it.second, false)) }
        val chart = object : View(this) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c: Canvas) {
                val max = maxOf(1L, values.maxOf { maxOf(it.second, it.third) }).toFloat()
                val w = width / values.size.toFloat(); val base = height - dp(22).toFloat()
                paint.textSize = dp(11).toFloat(); paint.textAlign = Paint.Align.CENTER
                values.forEachIndexed { i, v ->
                    val mid = w * i + w / 2
                    paint.color = green; c.drawRect(mid - w * .3f, base - v.second / max * (base - dp(8)), mid - 2, base, paint)
                    paint.color = red; c.drawRect(mid + 2, base - v.third / max * (base - dp(8)), mid + w * .3f, base, paint)
                    paint.color = grey; c.drawText(v.first, mid, height - dp(5).toFloat(), paint)
                }
            }
        }
        b.put(col().apply {
            addView(tv("সবুজ = আয়, লাল = খরচ", 12f, grey))
            addView(chart, LinearLayout.LayoutParams(-1, dp(190)))
        })
    }

    private fun receiptPage(b: LinearLayout) {
        val all = load("tx")
        val t = all.firstOrNull { it.getLong("id") == receiptId } ?: all.lastOrNull()
        if (t == null) { b.put(tv("রসিদ দেখানোর মতো কোনো লেনদেন নেই।", 14f, grey)); return }
        val inc = t.getBoolean("in")
        val id = t.getLong("id")
        val upto = all.filter { it.getLong("id") <= id }
        val tone = if (inc) green else red
        val no = "#TRX" + SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(id)) + "-" + String.format(Locale.US, "%04d", upto.size)

        // সফল ব্যানার
        b.put(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; background = box(soft, 18); setPadding(dp(16), dp(14), dp(16), dp(14))
            addView(badge("✓", green, 52))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0)
                addView(tv("লেনদেন সফল হয়েছে!", 18f, green, true))
                addView(tv("আপনার হিসাবে সংরক্ষণ করা হয়েছে।", 12.5f, green))
            }, LinearLayout.LayoutParams(0, -2, 1f))
        })

        // খাঁজকাটা কাগজের রসিদ (এই অংশটুকুই ছবি হিসেবে শেয়ার/সেভ হয়)
        val paper = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = box(Color.WHITE, 18) }
        paper.addView(object : View(this) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = page }
            override fun onDraw(c: Canvas) {
                val step = width / 18f
                for (i in 0..18) c.drawCircle(i * step, 0f, dp(7).toFloat(), p)
            }
        }, LinearLayout.LayoutParams(-1, dp(10)))
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(6), dp(16), dp(16)) }
        inner.addView(tv("হিসাব", 28f, green, true).apply { gravity = Gravity.CENTER })
        inner.addView(tv("সহজ হিসাব, সঠিক সিদ্ধান্ত", 13f, grey).apply { gravity = Gravity.CENTER })
        inner.addView(tv("রসিদ নং  $no", 13f, green, true).apply {
            gravity = Gravity.CENTER; background = box(soft, 20); setPadding(dp(14), dp(5), dp(14), dp(5))
        }, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(10); bottomMargin = dp(8) })

        fun info(icon: String, label: String, value: String, color: Int = ink, size: Float = 14.5f) {
            inner.addView(View(this).apply { setBackgroundColor(Color.parseColor("#E8ECF0")) }, LinearLayout.LayoutParams(-1, dp(1)))
            inner.addView(LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(9), 0, dp(9))
                addView(badge(icon, green, 30))
                addView(tv(label, 14f, ink).apply { setPadding(dp(10), 0, dp(10), 0) })
                addView(tv(value, size, color, true).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(0, -2, 1f))
            })
        }
        info("◷", "তারিখ", day(t.getLong("d")))
        info(if (inc) "↑" else "↓", "ধরন", if (inc) "জমা" else "খরচ", tone)
        info("☰", "ক্যাটাগরি", t.getString("cat"))
        info("৳", "পরিমাণ", money(t.getLong("amt")), tone, 24f)
        info("▣", "নতুন ব্যালেন্স", money(sum(upto, true) - sum(upto, false)), green, 22f)
        info("✎", "মন্তব্য", t.getString("note").ifEmpty { "--" })
        inner.addView(tv("নিরাপদ থাকুন, নিয়ন্ত্রণে থাকুন।\n— হিসাব অ্যাপ", 13f, green, true).apply {
            gravity = Gravity.CENTER; background = box(soft, 14).apply { setStroke(dp(1), Color.parseColor("#A9DDB8")) }
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        paper.addView(inner)
        b.put(paper)

        b.put(button("⌂ হোমে ফিরে যান") { show("home") }, 16)
        b.put(row(button("↗ শেয়ার করুন", Color.WHITE, ink) { export(paper, true) }, button("⤓ ডাউনলোড করুন", Color.WHITE, ink) { export(paper, false) }))
    }

    private fun badge(s: String, fill: Int, size: Int) = tv(s, size * 0.45f, Color.WHITE, true).apply {
        gravity = Gravity.CENTER; includeFontPadding = false
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(fill) }
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    }

    /** রসিদটি ছবি হিসেবে গ্যালারিতে রাখে; share হলে সেই ছবিই পাঠায় */
    private fun export(v: View, share: Boolean) {
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != 0) {
            Session.keep = true
            requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE), 1); return
        }
        try {
            val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            Canvas(bmp).apply { drawColor(Color.WHITE); v.draw(this) }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "hisab-${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
            contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (!share) { Toast.makeText(this, "রসিদ গ্যালারিতে সেভ হয়েছে", Toast.LENGTH_SHORT).show(); return }
            Session.keep = true
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "রসিদ শেয়ার"))
        } catch (e: Exception) {
            Session.keep = false
            Toast.makeText(this, "রসিদ সেভ করা যায়নি, আবার চেষ্টা করুন", Toast.LENGTH_LONG).show()
        }
    }
}
