package com.NafsGuard.guard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView

/** "আল্লাহকে ভয় করুন" পপ-আপের সাদা কার্ড ও পেছনের কাচের মতো ব্লার */
object WarnCard {
    fun view(c: Context, onClose: () -> Unit): ScrollView {
        fun dp(v: Int) = Ui.dp(c, v)
        fun full(top: Int) = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(top) }
        fun line(s: String, size: Float, bold: Boolean, color: String) =
            Ui.dtext(c, s, size, bold, Color.parseColor(color)).apply {
                gravity = Gravity.CENTER
                setLineSpacing(0f, 1.2f)
            }
        fun round(fill: String, radius: Int) = GradientDrawable().apply {
            setColor(Color.parseColor(fill)); cornerRadius = dp(radius).toFloat()
        }

        val card = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(28), dp(22), dp(22))
            background = round("#FFFFFF", 30)
            elevation = dp(16).toFloat()

            val flame = ImageView(c).apply {
                setImageResource(R.drawable.ic_flame)
                setPadding(dp(18), dp(18), dp(18), dp(18))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#FFF1E6"))
                    setStroke(dp(6), Color.parseColor("#FFF9F4"))
                }
            }
            addView(flame, LinearLayout.LayoutParams(dp(100), dp(100)))
            addView(line("আল্লাহকে ভয় করুন", 25f, true, "#C62828"), full(16))
            addView(line("“সে কি জানে না যে, আল্লাহ দেখছেন?”\nসূরা আল-আলাক, ৯৬:১৪", 16f, false, "#3E2723").apply {
                setPadding(dp(14), dp(14), dp(14), dp(14))
                background = round("#FFF6EE", 18)
            }, full(16))
            addView(line("আপাতত ফোনটা রেখে একটু পানি খান বা হাঁটাচলা করুন।", 14.5f, false, "#616161"), full(14))
            addView(Button(c).apply {
                text = Lang.t(c, "বন্ধ করুন")
                isAllCaps = false
                textSize = 16.5f
                typeface = Ui.tf(c, true)
                setTextColor(Color.WHITE)
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.parseColor("#1B8A4B"), Color.parseColor("#2EAF62"))
                ).apply { cornerRadius = dp(26).toFloat() }
                stateListAnimator = null
                minHeight = dp(52)
                setOnClickListener { onClose() }
            }, full(20))
        }
        return ScrollView(c).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(0, dp(20), 0, dp(20))
            addView(card)
        }
    }

    /** ছোট করে তিনবার box blur: বড় করে দেখালে ঘষা কাচের মতো মসৃণ লাগে */
    fun frost(src: Bitmap): Bitmap {
        val w = maxOf(1, src.width / 8)
        val h = maxOf(1, src.height / 8)
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        var a = IntArray(w * h)
        var b = IntArray(w * h)
        small.getPixels(a, 0, w, 0, 0, w, h)
        repeat(3) {
            pass(a, b, w, h, true)
            pass(b, a, w, h, false)
        }
        return Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun pass(from: IntArray, to: IntArray, w: Int, h: Int, horizontal: Boolean) {
        val r = 4
        for (y in 0 until h) for (x in 0 until w) {
            var red = 0
            var green = 0
            var blue = 0
            for (k in -r..r) {
                val p = if (horizontal) from[y * w + (x + k).coerceIn(0, w - 1)]
                        else from[(y + k).coerceIn(0, h - 1) * w + x]
                red += Color.red(p); green += Color.green(p); blue += Color.blue(p)
            }
            val n = 2 * r + 1
            to[y * w + x] = Color.rgb(red / n, green / n, blue / n)
        }
    }
}
