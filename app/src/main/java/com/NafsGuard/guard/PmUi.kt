package com.NafsGuard.guard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Practicing Muslim এর থিম (ব্যবহারকারীর দেওয়া প্যালেট) ও ছোট UI উপাদান */
object PmUi {
    val BG = Color.parseColor("#080A09")
    val CARD = Color.parseColor("#151917")
    val GREEN = Color.parseColor("#10C995")
    val GREEN2 = Color.parseColor("#087F62")
    val GOLD = Color.parseColor("#E5BC35")
    val TXT = Color.parseColor("#FFFFFF")
    val TXT2 = Color.parseColor("#929A96")
    val BORDER = Color.parseColor("#252B28")
    val ON_GREEN = Color.parseColor("#04281C")

    fun bn(c: Context) = Prefs.language(c) != "en"
    fun tr(c: Context, b: String, e: String) = if (bn(c)) b else e
    fun dg(c: Context, s: String) = PrayerCalc.digits(s, bn(c))
    fun dp(c: Context, v: Int) = Ui.dp(c, v)

    private fun lp(c: Context, top: Int) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(c, top) }

    fun tv(c: Context, s: String, size: Float = 14f, color: Int = TXT, bold: Boolean = false) = TextView(c).apply {
        text = s; textSize = size; setTextColor(color); typeface = Ui.tf(c, bold)
    }

    fun card(c: Context, top: Int = 12) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14))
        background = GradientDrawable().apply {
            setColor(CARD); setStroke(dp(c, 1), BORDER); cornerRadius = dp(c, 22).toFloat()
        }
        layoutParams = lp(c, top)
    }

    fun divider(c: Context) = View(c).apply {
        setBackgroundColor(BORDER)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1))
    }

    fun sectionTitle(c: Context, title: String, right: String? = null) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = lp(c, 16)
        addView(tv(c, title, 16.5f, TXT, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (right != null) addView(chip(c, right, GREEN, true))
    }

    /** ছোট গোল-কোণা ট্যাগ */
    fun chip(c: Context, s: String, col: Int, filled: Boolean = false) = TextView(c).apply {
        text = s; textSize = 11f; setTextColor(col); typeface = Ui.tf(c, true)
        setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2))
        background = GradientDrawable().apply {
            cornerRadius = dp(c, 99).toFloat()
            if (filled) setColor(Ui.withAlpha(col, 36)) else { setColor(Color.TRANSPARENT); setStroke(dp(c, 1), Ui.withAlpha(col, 120)) }
        }
    }

    fun kindChip(c: Context, k: PmKind): TextView {
        val col = when (k) { PmKind.FARD -> GOLD; PmKind.SUNNAH -> GREEN; PmKind.NAFL -> TXT2 }
        return chip(c, tr(c, k.bn, k.en), col)
    }

    /** পাতলা প্রগ্রেস বার */
    fun bar(c: Context, frac: Float, col: Int = GREEN, h: Int = 6, anim: Boolean = true) = FrameLayout(c).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, h)).apply { topMargin = dp(c, 6) }
        background = GradientDrawable().apply { setColor(BORDER); cornerRadius = dp(c, h).toFloat() }
        val f = frac.coerceIn(0f, 1f)
        val fill = View(c).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(GREEN2, col)).apply { cornerRadius = dp(c, h).toFloat() }
        }
        addView(fill, FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT))
        post {
            val target = (width * f).toInt()
            if (!anim) { fill.layoutParams = fill.layoutParams.apply { width = target }; fill.requestLayout(); return@post }
            ValueAnimator.ofInt(0, target).apply {
                duration = 600; interpolator = DecelerateInterpolator()
                addUpdateListener { fill.layoutParams = fill.layoutParams.apply { width = it.animatedValue as Int }; fill.requestLayout() }
                start()
            }
        }
    }

    fun primaryButton(c: Context, label: String, enabled: Boolean = true, onClick: () -> Unit) = TextView(c).apply {
        text = label; textSize = 15.5f; typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        setTextColor(if (enabled) ON_GREEN else TXT2)
        setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14))
        background = GradientDrawable().apply {
            cornerRadius = dp(c, 15).toFloat()
            if (enabled) setColor(GREEN) else { setColor(CARD); setStroke(dp(c, 1), BORDER) }
        }
        layoutParams = lp(c, 12)
        if (enabled) setOnClickListener { onClick() }
    }

    fun outlineButton(c: Context, label: String, onClick: () -> Unit) = TextView(c).apply {
        text = label; textSize = 14.5f; typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        setTextColor(GREEN)
        setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12))
        background = GradientDrawable().apply { cornerRadius = dp(c, 15).toFloat(); setColor(Color.TRANSPARENT); setStroke(dp(c, 1), Ui.withAlpha(GREEN, 150)) }
        layoutParams = lp(c, 10)
        setOnClickListener { onClick() }
    }

    fun note(c: Context, s: String, gold: Boolean = false) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10))
        val col = if (gold) GOLD else TXT2
        background = GradientDrawable().apply { cornerRadius = dp(c, 14).toFloat(); setColor(Ui.withAlpha(col, 18)) }
        layoutParams = lp(c, 12)
        addView(Ui.iconView(c, "info", 16, col), LinearLayout.LayoutParams(dp(c, 16), dp(c, 16)).apply { topMargin = dp(c, 2) })
        addView(tv(c, s, 12.3f, if (gold) Color.parseColor("#F1E2A8") else TXT2).apply { setLineSpacing(0f, 1.15f) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(c, 9) })
    }

    /** মেনুর সারি: রঙিন আইকন-টাইল + শিরোনাম + সাবটাইটেল + তীর */
    fun menuRow(c: Context, icon: String, title: String, sub: String, onClick: () -> Unit) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(c, 11), 0, dp(c, 11))
        addView(Ui.tile(c, icon, 42, GREEN), LinearLayout.LayoutParams(dp(c, 42), dp(c, 42)))
        val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        mid.addView(tv(c, title, 15.5f, TXT, true))
        mid.addView(tv(c, sub, 12.5f, TXT2))
        addView(mid, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(c, 12); marginEnd = dp(c, 8) })
        addView(Ui.iconView(c, "chevron", 18, TXT2))
        setOnClickListener { onClick() }
    }

    /** টিক বক্স: সম্পন্ন = সবুজ ভরা বৃত্ত, নাহলে খালি বৃত্ত */
    fun checkBox(c: Context, done: Boolean): View =
        if (done) ImageView(c).apply { setImageResource(R.drawable.ic_check); setColorFilter(GREEN) }
        else View(c).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT); setStroke(dp(c, 2), Color.parseColor("#3A423E")) }
        }

    /** একটি আমলের সারি: টিক + নাম + বিবরণ + ফরজ/সুন্নাহ/নফল ট্যাগ + রেফারেন্স */
    fun checkRow(c: Context, item: PmItem, done: Boolean, showKind: Boolean = true, showRef: Boolean = true, onToggle: (Boolean) -> Unit) =
        LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(c, 11), 0, dp(c, 11))
            val box = FrameLayout(c).apply { addView(checkBox(c, done), FrameLayout.LayoutParams(dp(c, 26), dp(c, 26))) }
            addView(box, LinearLayout.LayoutParams(dp(c, 26), dp(c, 26)).apply { topMargin = dp(c, 2) })
            val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            head.addView(tv(c, tr(c, item.bn, item.en), 15.5f, if (done) TXT2 else TXT, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            mid.addView(head)
            mid.addView(tv(c, tr(c, item.dbn, item.den), 12.5f, TXT2).apply { setLineSpacing(0f, 1.1f) })
            val tags = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            if (showKind) tags.addView(kindChip(c, item.kind))
            if (!item.counted && item.group != "tawbah_check") tags.addView(chip(c, tr(c, "ঐচ্ছিক", "Optional"), TXT2, true),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(c, 6) })
            if (showRef && item.ref.isNotEmpty()) tags.addView(tv(c, item.ref, 11f, Ui.withAlpha(GOLD, 200)).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(c, 8) })
            mid.addView(tags, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(c, 5) })
            addView(mid, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(c, 12) })
            setOnClickListener {
                box.animate().scaleX(1.25f).scaleY(1.25f).setDuration(110).withEndAction { onToggle(!done) }.start()
            }
        }

    /** অন/অফ সুইচসহ সারি (আইকন-টাইল, শিরোনাম, সাবটাইটেল) */
    fun switchRow(c: Context, icon: String, title: String, sub: String, on: Boolean, onClick: () -> Unit) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(c, 11), 0, dp(c, 11))
        addView(Ui.tile(c, icon, 42, GREEN), LinearLayout.LayoutParams(dp(c, 42), dp(c, 42)))
        val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        mid.addView(tv(c, title, 15f, TXT, true)); mid.addView(tv(c, sub, 12.2f, TXT2))
        addView(mid, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(c, 12); marginEnd = dp(c, 8) })
        val st = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        addView(android.widget.Switch(c).apply {
            isChecked = on; isClickable = false; isFocusable = false
            thumbTintList = android.content.res.ColorStateList(st, intArrayOf(Color.WHITE, Color.parseColor("#9AA39F")))
            trackTintList = android.content.res.ColorStateList(st, intArrayOf(GREEN, Color.parseColor("#2B322F")))
        })
        setOnClickListener { onClick() }
    }

    /** আনুভূমিক স্ক্রলযোগ্য চিপ-সিলেক্টর */
    fun chipSelector(c: Context, labels: List<String>, selected: Int, onPick: (Int) -> Unit) = android.widget.HorizontalScrollView(c).apply {
        isHorizontalScrollBarEnabled = false
        layoutParams = lp(c, 12)
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        labels.forEachIndexed { i, l ->
            val sel = i == selected
            row.addView(tv(c, l, 13f, if (sel) ON_GREEN else TXT, true).apply {
                setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8))
                background = GradientDrawable().apply {
                    cornerRadius = dp(c, 99).toFloat()
                    if (sel) setColor(GREEN) else { setColor(CARD); setStroke(dp(c, 1), BORDER) }
                }
                setOnClickListener { onPick(i) }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { if (i > 0) marginStart = dp(c, 8) })
        }
        addView(row)
        // পেজ নতুন করে আঁকা হলে স্ক্রল শুরুতে ফিরে যায়; তাই নির্বাচিত চিপটিকে মাঝখানে এনে দেখানো হয়
        addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
            override fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, oldL: Int, oldT: Int, oldR: Int, oldB: Int) {
                val chip = row.getChildAt(selected) ?: return
                if (width == 0 || chip.width == 0) return
                removeOnLayoutChangeListener(this)
                scrollTo((chip.left + chip.width / 2 - width / 2).coerceAtLeast(0), 0)
            }
        })
    }

    /** আরবি লেখা: ডান থেকে বামে, বড় ও পরিষ্কার */
    fun arabic(c: Context, s: String, size: Float = 23f) = TextView(c).apply {
        text = s; textSize = size; setTextColor(TXT); typeface = Typeface.DEFAULT
        gravity = Gravity.END; textDirection = View.TEXT_DIRECTION_RTL; layoutDirection = View.LAYOUT_DIRECTION_RTL
        setLineSpacing(0f, 1.45f)
        layoutParams = lp(c, 6)
    }

    /** দুআ/আযকারের ব্লক: আরবি + বাংলা উচ্চারণ + অর্থ + রেফারেন্স (ভাষা অনুযায়ী অর্থ) */
    fun duaBlock(c: Context, ar: String, pronBn: String, meaningBn: String, meaningEn: String, ref: String): LinearLayout =
        LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            addView(arabic(c, ar))
            addView(tv(c, pronBn, 13.5f, GREEN).apply { setLineSpacing(0f, 1.2f); setPadding(0, dp(c, 8), 0, 0) })
            addView(tv(c, tr(c, meaningBn, meaningEn), 13f, TXT2).apply { setLineSpacing(0f, 1.2f); setPadding(0, dp(c, 6), 0, 0) })
            if (ref.isNotEmpty()) addView(tv(c, tr(c, "সূত্র: ", "Source: ") + ref, 11.5f, Ui.withAlpha(GOLD, 220)).apply { setPadding(0, dp(c, 6), 0, 0) })
        }

    /** সাত দিনের মতো ছোট বার-চার্ট; fracs: ০..১, labels: নিচের লেখা */
    fun barChart(c: Context, labels: List<String>, fracs: List<Float>, h: Int = 70, barW: Int = 18) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = lp(c, 10)
        labels.forEachIndexed { i, l ->
            val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
            val track = FrameLayout(c).apply {
                background = GradientDrawable().apply { setColor(BORDER); cornerRadius = dp(c, 6).toFloat() }
            }
            val f = fracs[i].coerceIn(0f, 1f)
            val fill = View(c).apply {
                background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, intArrayOf(GREEN2, if (f >= 1f) GOLD else GREEN)).apply { cornerRadius = dp(c, 6).toFloat() }
            }
            track.addView(fill, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (dp(c, h) * f).toInt().coerceAtLeast(if (f > 0f) dp(c, 3) else 0), Gravity.BOTTOM))
            col.addView(track, LinearLayout.LayoutParams(dp(c, barW), dp(c, h)))
            col.addView(tv(c, l, 10.5f, TXT2).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(c, 4) })
            addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }
}

/** গোলাকার প্রগ্রেস: অ্যানিমেশনসহ চাপ আঁকে, মাঝখানে বড় লেখা ও নিচে ছোট লেখা */
class PmRing(c: Context) : View(c) {
    var main = ""
    var sub = ""
    var strokeDp = 10f
    var colorEnd = PmUi.GREEN
    private var value = 0f
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = PmUi.BORDER }
    private val prog = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val pMain = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = PmUi.TXT }
    private val pSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = PmUi.TXT2 }
    private val rect = RectF()

    /** অ্যানিমেশন ছাড়াই সরাসরি মান বসায় (বারবার ট্যাপ করার কাউন্টারের জন্য) */
    fun setNow(f: Float) { value = f.coerceIn(0f, 1f); invalidate() }

    fun animateTo(target: Float) {
        val t = target.coerceIn(0f, 1f)
        ValueAnimator.ofFloat(0f, t).apply {
            duration = 900; interpolator = DecelerateInterpolator()
            addUpdateListener { value = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sw = strokeDp * resources.displayMetrics.density
        track.strokeWidth = sw; prog.strokeWidth = sw
        prog.color = if (value >= 0.999f) PmUi.GOLD else colorEnd
        val half = sw / 2f
        rect.set(half, half, width - half, height - half)
        canvas.drawArc(rect, -90f, 360f, false, track)
        if (value > 0f) canvas.drawArc(rect, -90f, 360f * value, false, prog)
        val tf = Ui.tf(context, true)
        pMain.typeface = tf; pSub.typeface = Ui.tf(context, false)
        val d = resources.displayMetrics.density
        pMain.textSize = width * (if (sub.isEmpty()) 0.26f else 0.25f)
        pSub.textSize = (width * 0.085f).coerceAtLeast(10f * d)
        val cy = height / 2f
        if (sub.isEmpty()) {
            canvas.drawText(main, width / 2f, cy + pMain.textSize * 0.34f, pMain)
        } else {
            canvas.drawText(main, width / 2f, cy + pMain.textSize * 0.1f, pMain)
            canvas.drawText(sub, width / 2f, cy + pMain.textSize * 0.1f + pSub.textSize * 1.5f, pSub)
        }
    }
}
