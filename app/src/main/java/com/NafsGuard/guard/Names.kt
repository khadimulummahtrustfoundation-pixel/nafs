package com.NafsGuard.guard

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.min

/** পেছনে ছড়িয়ে পড়া আলোর বলয় (লুপ অ্যানিমেশন) */
class RingsView(c: Context) : View(c) {
    private val dpf = c.resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * dpf; color = Ui.NEON }
    private var t = 0f
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 3600
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(cv: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val maxR = min(width, height) / 2f
        for (i in 0 until 3) {
            val ph = (t + i / 3f) % 1f
            p.alpha = ((1f - ph) * 90f).toInt().coerceIn(0, 255)
            cv.drawCircle(cx, cy, maxR * (0.30f + 0.70f * ph), p)
        }
    }
}

/** আল্লাহর ৯৯ নাম: গ্রিড + অ্যানিমেটেড বিস্তারিত পেজ */
object Names {

    private fun isBn(c: Context) = Prefs.language(c) != "en"
    private fun tr(c: Context, bn: String, en: String) = if (isBn(c)) bn else en
    private fun dg(c: Context, s: String) = PrayerCalc.digits(s, isBn(c))

    private fun arabicFace(): Typeface = Typeface.SERIF

    /** আরবি লেখার ভিউ: ডান-থেকে-বামে, মাঝখানে */
    private fun arabicView(c: Context, s: String, sp: Float) = TextView(c).apply {
        text = s; textSize = sp; setTextColor(Ui.TXT); typeface = arabicFace()
        gravity = Gravity.CENTER; textDirection = View.TEXT_DIRECTION_RTL
    }

    // =====================================================================
    // মূল পেজ (গ্রিড)
    // =====================================================================
    fun page(a: Activity): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

        // --- উপরের কার্ড: আজকের নাম ---
        val card = Ui.dcard(c)
        card.addView(Ui.sectionHeader(c, "sparkle", tr(c, "আল্লাহর ৯৯ নাম", "99 Names of Allah"), dg(c, "99")))

        val day = todayIndex()
        val today = NamesData.ALL[day]
        card.addView(TextView(c).apply {
            text = tr(c, "আজকের নাম", "Name of the day"); textSize = 12.5f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 6) })

        val feat = FrameLayout(c).apply { clipChildren = false; clipToPadding = false }
        feat.addView(RingsView(c), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val col = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(Ui.dp(c, 8), Ui.dp(c, 18), Ui.dp(c, 8), Ui.dp(c, 18))
            clipChildren = false; clipToPadding = false
        }
        val ar = arabicView(c, today.ar, 42f).apply { setPadding(Ui.dp(c, 20), Ui.dp(c, 6), Ui.dp(c, 20), Ui.dp(c, 6)) }
        col.addView(ar)
        col.addView(TextView(c).apply {
            text = if (isBn(c)) today.pronBn else today.nameEn
            textSize = 19f; setTextColor(Ui.NEON); typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        })
        col.addView(TextView(c).apply {
            text = if (isBn(c)) today.meaningBn else today.meaningEn
            textSize = 14f; setTextColor(Ui.TXT); typeface = Ui.tf(c, false); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 2) })
        feat.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        feat.setOnClickListener { showDetail(a, day) }
        startFloatAndGlow(ar, null)
        card.addView(feat, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        card.addView(Ui.note(c, tr(c,
            "রাসূলুল্লাহ ﷺ বলেছেন, আল্লাহর ৯৯টি নাম আছে; যে ব্যক্তি এগুলো আয়ত্ত করবে (মুখস্থ করবে, বুঝবে ও সে অনুযায়ী আমল করবে) সে জান্নাতে প্রবেশ করবে। (বুখারী ২৭৩৬, মুসলিম ২৬৭৭)। নামের তালিকাটি প্রচলিত তালিকা অনুযায়ী। যেকোনো নামে চাপ দিন।",
            "The Prophet ﷺ said Allah has 99 names, and whoever learns them and acts upon them will enter Paradise (Bukhari 2736, Muslim 2677). The list follows the commonly used list. Tap any name.")))
        root.addView(card)

        // --- গ্রিড: প্রতি সারিতে ৩টি ---
        val grid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val all = NamesData.ALL
        var i = 0
        var rowIndex = 0
        while (i < all.size) {
            val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            for (k in 0 until 3) {
                val idx = i + k
                if (idx < all.size) {
                    row.addView(tile(a, idx, rowIndex * 3 + k), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        val m = Ui.dp(c, 4); setMargins(m, m, m, m)
                    })
                } else {
                    row.addView(View(c), LinearLayout.LayoutParams(0, 1, 1f))
                }
            }
            grid.addView(row)
            i += 3
            rowIndex++
        }
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 10) })
        return root
    }

    private fun todayIndex(): Int {
        val cal = Calendar.getInstance()
        val localMs = cal.timeInMillis + cal.get(Calendar.ZONE_OFFSET) + cal.get(Calendar.DST_OFFSET)
        return ((localMs / 86400000L) % 99L).toInt()
    }

    /** গ্রিডের একটি ঘর: ক্রম, আরবি, বাংলা উচ্চারণ; ঢোকার সময় নিচ থেকে ভেসে ওঠে */
    private fun tile(a: Activity, idx: Int, order: Int): View {
        val c: Context = a
        val n = NamesData.ALL[idx]
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            val p = Ui.dp(c, 6); setPadding(p, Ui.dp(c, 8), p, Ui.dp(c, 10))
            background = GradientDrawable().apply {
                cornerRadius = Ui.dp(c, 16).toFloat(); setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE)
            }
        }
        box.addView(TextView(c).apply {
            text = dg(c, "${idx + 1}"); textSize = 10.5f; setTextColor(Ui.AMBER); typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        })
        val ar = arabicView(c, n.ar, 22f).apply {
            maxLines = 2
            if (Build.VERSION.SDK_INT >= 26) {
                setAutoSizeTextTypeUniformWithConfiguration(13, 24, 1, TypedValue.COMPLEX_UNIT_SP)
            }
        }
        box.addView(ar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 46)))
        box.addView(TextView(c).apply {
            text = if (isBn(c)) n.pronBn else n.nameEn
            textSize = 11.5f; setTextColor(Ui.NEON); typeface = Ui.tf(c, true); gravity = Gravity.CENTER; maxLines = 2
        })

        // ঢোকার অ্যানিমেশন
        box.alpha = 0f
        box.translationY = Ui.dp(c, 26).toFloat()
        box.animate().alpha(1f).translationY(0f)
            .setStartDelay(((order % 3) * 70L + minOf(order / 3, 7) * 60L))
            .setDuration(420).setInterpolator(DecelerateInterpolator()).start()

        // চাপ দিলে ছোট হয়ে আবার ফিরে আসে
        box.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
            }
            false
        }
        box.setOnClickListener { showDetail(a, idx) }
        return box
    }

    // =====================================================================
    // অ্যানিমেশন সহায়ক
    // =====================================================================
    /** আরবি নামের ধীরে ওঠানামা + জ্বলজ্বলে আভা (ভিউ পর্দায় থাকা পর্যন্ত চলে) */
    private fun startFloatAndGlow(tv: TextView, sink: MutableList<android.animation.Animator>?) {
        val c = tv.context
        val dpf = c.resources.displayMetrics.density
        val float = ObjectAnimator.ofFloat(tv, "translationY", -5f * dpf, 5f * dpf).apply {
            duration = 2400; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        val glow = ValueAnimator.ofFloat(4f * dpf, 22f * dpf).apply {
            duration = 1700; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { tv.setShadowLayer(it.animatedValue as Float, 0f, 0f, Ui.withAlpha(Ui.NEON, 230)) }
        }
        sink?.add(float); sink?.add(glow)
        if (sink == null) {
            tv.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) { float.start(); glow.start() }
                override fun onViewDetachedFromWindow(v: View) { float.cancel(); glow.cancel() }
            })
        } else {
            float.start(); glow.start()
        }
    }

    // =====================================================================
    // বিস্তারিত স্ক্রিন (ডায়ালগ): বড় আরবি নাম, উচ্চারণ, অর্থ; ডানে-বামে সোয়াইপ
    // =====================================================================
    private fun showDetail(a: Activity, start: Int) {
        val c: Context = a
        val total = NamesData.ALL.size
        var idx = start
        val anims = ArrayList<android.animation.Animator>()

        val dlg = Dialog(a, android.R.style.Theme_Translucent_NoTitleBar)
        val root = FrameLayout(c).apply { setBackgroundColor(Color.parseColor("#F2040D0A")) }

        // কেন্দ্রের বলয়
        val rings = RingsView(c)
        root.addView(rings, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
            topMargin = Ui.dp(c, 70); bottomMargin = Ui.dp(c, 110)
        })

        // বিষয়বস্তু
        val content = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            val p = Ui.dp(c, 24); setPadding(p, 0, p, 0)
            clipChildren = false; clipToPadding = false
        }
        val counter = TextView(c).apply { textSize = 13f; setTextColor(Ui.AMBER); typeface = Ui.tf(c, true); gravity = Gravity.CENTER }
        val ar = arabicView(c, "", 54f).apply { setPadding(Ui.dp(c, 30), Ui.dp(c, 12), Ui.dp(c, 30), Ui.dp(c, 12)) }
        val line = View(c).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.TRANSPARENT, Ui.NEON, Color.TRANSPARENT))
        }
        val pron = TextView(c).apply { textSize = 26f; setTextColor(Ui.NEON); typeface = Ui.tf(c, true); gravity = Gravity.CENTER }
        val meaning = TextView(c).apply { textSize = 19f; setTextColor(Ui.TXT); typeface = Ui.tf(c, false); gravity = Gravity.CENTER; setLineSpacing(0f, 1.15f) }
        val sub = TextView(c).apply { textSize = 13.5f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false); gravity = Gravity.CENTER }

        content.addView(counter)
        content.addView(ar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 14) })
        content.addView(line, LinearLayout.LayoutParams(Ui.dp(c, 150), Ui.dp(c, 2)).apply { topMargin = Ui.dp(c, 10); bottomMargin = Ui.dp(c, 14) })
        content.addView(pron)
        content.addView(meaning, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 8) })
        content.addView(sub, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 10) })
        root.addView(content, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        // বন্ধ বোতাম
        val close = TextView(c).apply {
            text = "✕"; textSize = 20f; setTextColor(Ui.TXT); gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE) }
            setOnClickListener { dlg.dismiss() }
        }
        root.addView(close, FrameLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44), Gravity.TOP or Gravity.END).apply {
            topMargin = Ui.dp(c, 34); marginEnd = Ui.dp(c, 16)
        })

        // নিচের বোতাম: আগের / পরের
        fun bind(i: Int) {
            val n = NamesData.ALL[i]
            counter.text = dg(c, "${i + 1} / $total")
            ar.text = n.ar
            if (isBn(c)) { pron.text = n.pronBn; meaning.text = n.meaningBn; sub.text = n.nameEn + "  •  " + n.meaningEn }
            else { pron.text = n.nameEn; meaning.text = n.meaningEn; sub.text = n.pronBn + "  •  " + n.meaningBn }
        }

        fun playEntry() {
            ar.scaleX = 0.5f; ar.scaleY = 0.5f; ar.alpha = 0f
            ar.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(650).setInterpolator(OvershootInterpolator(1.6f)).start()
            line.scaleX = 0f
            line.animate().scaleX(1f).setStartDelay(220).setDuration(480).setInterpolator(DecelerateInterpolator()).start()
            var d = 280L
            for (v in listOf<View>(pron, meaning, sub)) {
                v.alpha = 0f; v.translationY = Ui.dp(c, 18).toFloat()
                v.animate().alpha(1f).translationY(0f).setStartDelay(d).setDuration(420).setInterpolator(DecelerateInterpolator()).start()
                d += 130L
            }
            counter.alpha = 0f
            counter.animate().alpha(1f).setDuration(400).start()
        }

        fun go(dir: Int) {
            val next = (idx + dir + total) % total
            val off = Ui.dp(c, 70).toFloat() * dir
            content.animate().cancel()
            content.animate().translationX(-off).alpha(0f).setDuration(150).withEndAction {
                idx = next
                bind(idx)
                content.translationX = off
                content.animate().translationX(0f).alpha(1f).setDuration(220).setInterpolator(DecelerateInterpolator()).start()
                playEntry()
            }.start()
        }

        val nav = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        nav.addView(Ui.dbutton(c, tr(c, "‹  আগের", "‹  Previous"), true) { go(-1) }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = Ui.dp(c, 8) }
        })
        nav.addView(Ui.dbutton(c, tr(c, "পরের  ›", "Next  ›")) { go(1) }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = Ui.dp(c, 8) }
        })
        root.addView(nav, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
            val m = Ui.dp(c, 20); setMargins(m, 0, m, Ui.dp(c, 28))
        })

        // সোয়াইপ: বামে টানলে পরের নাম, ডানে টানলে আগের
        val gd = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vx) > 700f && abs(vx) > abs(vy)) { go(if (vx < 0) 1 else -1); return true }
                return false
            }
        })
        root.setOnTouchListener { _, e -> gd.onTouchEvent(e) }

        // আরবি নামের ওঠানামা + আভা
        startFloatAndGlow(ar, anims)

        dlg.setContentView(root)
        dlg.setOnDismissListener { for (an in anims) an.cancel() }
        bind(idx)
        dlg.show()
        playEntry()
    }
}
