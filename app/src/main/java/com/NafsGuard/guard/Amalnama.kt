package com.NafsGuard.guard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.tanh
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
        card.addView(scale, LinearLayout.LayoutParams(-1, Ui.dp(c, 250)))
        card.addView(text(c, "আজকের আমলনামা যাচাই করুন", 18f, Ui.TXT, true))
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
        root.addView(boxes, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(c, 22) })

        refresh(true)
        return root
    }

    private fun text(c: Context, t: String, size: Float, color: Int, bold: Boolean) = TextView(c).apply {
        text = t; textSize = size; setTextColor(color); gravity = Gravity.CENTER
        typeface = Ui.tf(c, bold); setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 4))
    }

    /** স্প্রিং-ভিত্তিক মসৃণ দোলা, সোনালি দাঁড়িপাল্লা, ভারী পাশে আলোর আভা */
    private class ScaleView(c: Context) : View(c) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var angle = 0f          // ধনাত্মক = ডান পাল্লা নিচে
        private var speed = 0f
        private var target = 0f
        private var last = 0L
        private var good = 0
        private var bad = 0

        private val goldLight = Color.parseColor("#FFF0B8")
        private val gold = Color.parseColor("#D9AE4E")
        private val goldDark = Color.parseColor("#8A6420")

        fun set(g: Int, b: Int, animate: Boolean) {
            good = g; bad = b
            target = 15f * tanh((g - b) / 4f)
            if (!animate) { angle = target; speed = 0f }
            last = 0L
            invalidate()
        }

        private fun step() {
            val now = SystemClock.uptimeMillis()
            val dt = if (last == 0L) 0.016f else ((now - last) / 1000f).coerceAtMost(0.032f)
            last = now
            speed += (-30f * (angle - target) - 4.2f * speed) * dt
            angle += speed * dt
            if (abs(angle - target) > 0.03f || abs(speed) > 0.05f) postInvalidateOnAnimation()
            else { angle = target; speed = 0f; last = 0L }
        }

        private fun metal(x0: Float, y0: Float, x1: Float, y1: Float) {
            p.style = Paint.Style.FILL; p.color = Color.WHITE
            p.shader = LinearGradient(x0, y0, x1, y1, intArrayOf(goldDark, goldLight, gold, goldDark),
                floatArrayOf(0f, 0.35f, 0.65f, 1f), Shader.TileMode.CLAMP)
        }

        override fun onDraw(cv: Canvas) {
            step()
            val w = width.toFloat(); val h = height.toFloat()
            val u = min(w / 320f, h / 240f)
            val cx = w / 2; val top = 52 * u; val base = h - 14 * u

            // খুঁটি ও ধাপওয়ালা ভিত্তি
            metal(cx - 6 * u, 0f, cx + 6 * u, 0f)
            cv.drawPath(Path().apply {
                moveTo(cx - 3 * u, top); lineTo(cx + 3 * u, top)
                lineTo(cx + 6 * u, base - 16 * u); lineTo(cx - 6 * u, base - 16 * u); close()
            }, p)
            metal(cx - 54 * u, 0f, cx + 54 * u, 0f)
            cv.drawRoundRect(RectF(cx - 30 * u, base - 18 * u, cx + 30 * u, base - 8 * u), 5 * u, 5 * u, p)
            cv.drawRoundRect(RectF(cx - 54 * u, base - 9 * u, cx + 54 * u, base), 4 * u, 4 * u, p)

            val r = Math.toRadians(angle.toDouble())
            val dx = (108 * u * cos(r)).toFloat(); val dy = (108 * u * sin(r)).toFloat()

            pan(cv, cx - dx, top - dy, u, bad, Ui.RED, bad > good)
            pan(cv, cx + dx, top + dy, u, good, Ui.NEON, good > bad)

            // দণ্ড
            cv.save(); cv.rotate(angle, cx, top)
            metal(0f, top - 5 * u, 0f, top + 5 * u)
            cv.drawRoundRect(RectF(cx - 112 * u, top - 4 * u, cx + 112 * u, top + 4 * u), 4 * u, 4 * u, p)
            cv.restore()

            // মাঝের অলংকৃত কবজা ও চূড়া
            metal(cx - 12 * u, top - 12 * u, cx + 12 * u, top + 12 * u)
            cv.drawCircle(cx, top, 11 * u, p)
            cv.drawPath(Path().apply {
                moveTo(cx, top - 30 * u); quadTo(cx + 9 * u, top - 18 * u, cx, top - 10 * u)
                quadTo(cx - 9 * u, top - 18 * u, cx, top - 30 * u); close()
            }, p)
            p.shader = null; p.color = Ui.CARD
            cv.drawCircle(cx, top, 4.5f * u, p)
        }

        private fun pan(cv: Canvas, x: Float, y: Float, u: Float, n: Int, color: Int, heavy: Boolean) {
            val by = y + 88 * u
            if (heavy) {
                p.style = Paint.Style.FILL; p.color = Color.WHITE
                p.shader = RadialGradient(x, by, 66 * u, Ui.withAlpha(color, 110), Ui.withAlpha(color, 0), Shader.TileMode.CLAMP)
                cv.drawCircle(x, by, 66 * u, p)
            }
            // শিকল
            p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * u; p.color = gold
            for (off in floatArrayOf(-42f, 0f, 42f)) cv.drawLine(x, y, x + off * u, by, p)
            // বাটি
            metal(x - 46 * u, 0f, x + 46 * u, 0f)
            cv.drawPath(Path().apply {
                moveTo(x - 46 * u, by); cubicTo(x - 34 * u, by + 30 * u, x + 34 * u, by + 30 * u, x + 46 * u, by); close()
            }, p)
            cv.drawRoundRect(RectF(x - 48 * u, by - 3 * u, x + 48 * u, by + 2 * u), 3 * u, 3 * u, p)
            // সংখ্যার মেডেল
            p.shader = null; p.style = Paint.Style.FILL; p.color = Ui.INSET
            cv.drawCircle(x, by - 24 * u, 20 * u, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f * u; p.color = color
            cv.drawCircle(x, by - 24 * u, 20 * u, p)
            p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER
            p.typeface = Ui.tf(context, true); p.textSize = (if (n > 99) 15f else 19f) * u
            cv.drawText(bnNum(n), x, by - 24 * u - (p.ascent() + p.descent()) / 2, p)
        }

        private fun bnNum(n: Int) = n.toString().map { '০' + (it - '0') }.joinToString("")
    }
}
