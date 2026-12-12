package com.NafsGuard.guard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** ইবাদত → আমলনামা: আজকের ভালো ও খারাপ কাজের হিসাব, দাঁড়িপাল্লা সহ (ডাটা শুধু ফোনে থাকে) */
object Amalnama {
    private val GOOD = listOf(
        "মাশাআল্লাহ! ভালো কাজের পাল্লা ভারী। এভাবেই চালিয়ে যান।",
        "আলহামদুলিল্লাহ! আল্লাহ আপনার আমল কবুল করুন।",
        "চমৎকার! ছোট ছোট ভালো কাজও অনেক মূল্যবান।")
    private val BAD = "নিজেকে নিয়ে ভাবুন।\nতাওবার দরজা খোলা আছে, ইস্তিগফার করুন।"

    private fun bnNum(n: Int) = n.toString().map { '০' + (it - '0') }.joinToString("")

    fun page(c: Context): LinearLayout {
        val sp = c.getSharedPreferences("amalnama", Context.MODE_PRIVATE)
        fun key(k: String) = k + "_" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

        val scale = ScaleView(c)
        val msg = text(c, "", 16f, Ui.TXT, true)
        val card = Ui.dcard(c)
        card.addView(text(c, "আজকের দাঁড়িপাল্লা", 14f, Ui.TXT2, false))
        card.addView(scale, LinearLayout.LayoutParams(-1, Ui.dp(c, 230)))
        card.addView(msg)
        root.addView(card)

        val goodNum = text(c, "", 34f, Ui.NEON, true)
        val badNum = text(c, "", 34f, Ui.RED, true)

        fun refresh(animate: Boolean) {
            val g = sp.getInt(key("good"), 0)
            val b = sp.getInt(key("bad"), 0)
            goodNum.text = bnNum(g)
            badNum.text = bnNum(b)
            msg.text = when {
                g > b -> GOOD[g % GOOD.size]
                b > g -> BAD
                g == 0 -> "আজকের আমল যোগ করুন।"
                else -> "দুই পাল্লা সমান। আরেকটি ভালো কাজ করুন।"
            }
            msg.setTextColor(if (g > b) Ui.NEON else if (b > g) Ui.RED else Ui.AMBER)
            scale.set(g, b, animate)
        }

        fun change(k: String, step: Int) {
            sp.edit().putInt(key(k), (sp.getInt(key(k), 0) + step).coerceIn(0, 999)).apply()
            refresh(true)
        }

        fun box(title: String, num: TextView, k: String, color: Int) = Ui.dcard(c).apply {
            addView(text(c, title, 14f, color, true))
            addView(num)
            val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            for ((t, step) in listOf("−" to -1, "+" to 1)) {
                row.addView(text(c, t, 26f, color, true).apply {
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(Ui.INSET); setStroke(Ui.dp(c, 1), color); cornerRadius = Ui.dp(c, 12).toFloat()
                    }
                    setOnClickListener { change(k, step) }
                }, LinearLayout.LayoutParams(0, Ui.dp(c, 48), 1f).apply { setMargins(Ui.dp(c, 3), 0, Ui.dp(c, 3), 0) })
            }
            addView(row)
        }

        // বামে গোনাহ, ডানে ভালো কাজ (পাল্লার দিকের সাথে মিল রেখে)
        val boxes = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        boxes.addView(box("গোনাহ / খারাপ কাজ", badNum, "bad", Ui.RED), LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = Ui.dp(c, 5) })
        boxes.addView(box("ভালো কাজ", goodNum, "good", Ui.NEON), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = Ui.dp(c, 5) })
        root.addView(boxes)

        refresh(true)
        return root
    }

    private fun text(c: Context, t: String, size: Float, color: Int, bold: Boolean) = TextView(c).apply {
        text = t; textSize = size; setTextColor(color); gravity = Gravity.CENTER
        typeface = Ui.tf(c, bold); setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 4))
    }

    private class ScaleView(c: Context) : View(c) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var angle = 0f          // ধনাত্মক = ডান পাল্লা নিচে
        private var good = 0
        private var bad = 0
        private var anim: ValueAnimator? = null

        fun set(g: Int, b: Int, animate: Boolean) {
            good = g; bad = b
            val target = ((g - b) * 4f).coerceIn(-20f, 20f)
            anim?.cancel()
            if (!animate) { angle = target; invalidate(); return }
            anim = ValueAnimator.ofFloat(angle, target).apply {
                duration = 900
                interpolator = OvershootInterpolator(2.2f)
                addUpdateListener { angle = it.animatedValue as Float; invalidate() }
                start()
            }
        }

        override fun onDetachedFromWindow() { anim?.cancel(); super.onDetachedFromWindow() }

        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            val u = min(w / 320f, h / 230f)
            val cx = w / 2; val top = 48 * u
            val main = if (good > bad) Ui.NEON else if (bad > good) Ui.RED else Ui.AMBER
            // খুঁটি ও ভিত্তি
            p.style = Paint.Style.FILL; p.color = main
            cv.drawRoundRect(RectF(cx - 4 * u, top, cx + 4 * u, h - 18 * u), 4 * u, 4 * u, p)
            cv.drawRoundRect(RectF(cx - 48 * u, h - 24 * u, cx + 48 * u, h - 12 * u), 6 * u, 6 * u, p)
            cv.drawCircle(cx, top - 10 * u, 7 * u, p)
            val r = Math.toRadians(angle.toDouble())
            val dx = (105 * u * cos(r)).toFloat(); val dy = (105 * u * sin(r)).toFloat()
            p.strokeWidth = 6 * u; p.strokeCap = Paint.Cap.ROUND
            cv.drawLine(cx - dx, top - dy, cx + dx, top + dy, p)
            pan(cv, cx - dx, top - dy, u, bad, if (bad > good) Ui.RED else Ui.TXT2, Ui.RED)
            pan(cv, cx + dx, top + dy, u, good, if (good > bad) Ui.NEON else Ui.TXT2, Ui.NEON)
            p.color = Ui.CARD; cv.drawCircle(cx, top, 4 * u, p)
        }

        private fun pan(cv: Canvas, x: Float, y: Float, u: Float, n: Int, rim: Int, ball: Int) {
            val by = y + 78 * u
            p.style = Paint.Style.STROKE; p.strokeWidth = 2 * u; p.color = rim
            cv.drawLine(x, y, x - 44 * u, by, p)
            cv.drawLine(x, y, x + 44 * u, by, p)
            // পাল্লার ভেতরের গোলা (সর্বোচ্চ ১৫টি দেখায়)
            p.style = Paint.Style.FILL; p.color = ball
            for (i in 0 until min(n, 15)) {
                var row = 0; var k = i; var cap = 5
                while (k >= cap) { k -= cap; cap--; row++ }
                cv.drawCircle(x + (k - (cap - 1) / 2f) * 14 * u, by - (7 + row * 12) * u, 6.5f * u, p)
            }
            p.color = rim
            val bowl = Path().apply {
                moveTo(x - 46 * u, by); quadTo(x, by + 38 * u, x + 46 * u, by); close()
            }
            cv.drawPath(bowl, p)
        }
    }
}
