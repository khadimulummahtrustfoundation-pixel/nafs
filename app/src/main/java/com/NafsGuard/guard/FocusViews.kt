package com.NafsGuard.guard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.min
import kotlin.math.sin

/**
 * ফোকাস মোড অ্যানিমেশন: ছড়িয়ে পড়া তরঙ্গ, ঘুরতে থাকা ড্যাশ-বৃত্ত, মাঝে ঢাল,
 * আর ঢালের ভেতরের তালা ওপর থেকে নেমে "ক্লিক" করে বন্ধ হয়।
 */
class FocusShieldView(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shield = Path()
    private val box = RectF()
    private var phase = 0f          // ০..১ ঘুরতে থাকে
    private var shackle = 1f        // ১ = খোলা, ০ = বন্ধ

    private val loop = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2600
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }
    private val lock = ValueAnimator.ofFloat(1f, 0f).apply {
        duration = 520
        startDelay = 500
        interpolator = OvershootInterpolator(2.4f)
        addUpdateListener { shackle = it.animatedValue as Float; invalidate() }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        loop.start(); lock.start()
    }

    override fun onDetachedFromWindow() {
        loop.cancel(); lock.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(cv: Canvas) {
        val s = min(width, height) / 150f      // ১৫০ x ১৫০ মাপে আঁকা
        cv.save()
        cv.translate(width / 2f, height / 2f)
        cv.scale(s, s)

        // ছড়িয়ে পড়া তিনটি তরঙ্গ
        p.style = Paint.Style.FILL
        for (i in 0..2) {
            val t = (phase + i / 3f) % 1f
            p.color = Color.argb(((1f - t) * 60).toInt(), 46, 175, 98)
            cv.drawCircle(0f, 0f, 42f + t * 32f, p)
        }
        p.color = Color.parseColor("#E7F6EC")
        cv.drawCircle(0f, 0f, 52f, p)

        // ঘুরতে থাকা ড্যাশ-বৃত্ত (মনোযোগের বলয়)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.strokeCap = Paint.Cap.ROUND
        p.color = Color.parseColor("#2EAF62")
        box.set(-61f, -61f, 61f, 61f)
        for (i in 0..5) cv.drawArc(box, phase * 360f + i * 60f, 26f, false, p)

        // ঢাল, হালকা শ্বাস নেয়
        val breathe = 1f + 0.035f * sin(phase * 2 * Math.PI).toFloat()
        cv.scale(breathe, breathe)
        shield.reset()
        shield.moveTo(0f, -40f)
        shield.lineTo(33f, -28f)
        shield.lineTo(33f, 0f)
        shield.cubicTo(33f, 22f, 18f, 35f, 0f, 43f)
        shield.cubicTo(-18f, 35f, -33f, 22f, -33f, 0f)
        shield.lineTo(-33f, -28f)
        shield.close()
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#1B8A4B")
        cv.drawPath(shield, p)

        // তালার আংটা
        val lift = shackle * 9f
        p.style = Paint.Style.STROKE
        p.strokeWidth = 5f
        p.color = Color.WHITE
        box.set(-10f, -20f - lift, 10f, 0f - lift)
        cv.drawArc(box, 180f, 180f, false, p)
        cv.drawLine(-10f, -10f - lift, -10f, 0f, p)
        cv.drawLine(10f, -10f - lift, 10f, -3f - lift, p)

        // তালার শরীর ও চাবির ফুটো
        p.style = Paint.Style.FILL
        box.set(-17f, -4f, 17f, 21f)
        cv.drawRoundRect(box, 6f, 6f, p)
        p.color = Color.parseColor("#1B8A4B")
        cv.drawCircle(0f, 6f, 4f, p)
        box.set(-1.8f, 7f, 1.8f, 15f)
        cv.drawRoundRect(box, 1.8f, 1.8f, p)
        cv.restore()
    }
}

/** ১ থেকে total পর্যন্ত গণনা: প্রতিটি সংখ্যা লাফিয়ে আসে, চারপাশের বৃত্ত ধীরে ভরে */
class CountRingView(c: Context, private val total: Int) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private var number = 0
    private var pop = 1f
    private var sweep = 0f
    private var popAnim: ValueAnimator? = null
    private var sweepAnim: ValueAnimator? = null

    fun showNumber(n: Int) {
        number = n
        popAnim?.cancel(); sweepAnim?.cancel()
        popAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 420
            interpolator = OvershootInterpolator(3f)
            addUpdateListener { pop = it.animatedValue as Float; invalidate() }
            start()
        }
        sweepAnim = ValueAnimator.ofFloat((n - 1f) / total, n.toFloat() / total).apply {
            duration = 1000
            interpolator = LinearInterpolator()
            addUpdateListener { sweep = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        popAnim?.cancel(); sweepAnim?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(cv: Canvas) {
        val w = min(width, height).toFloat()
        val stroke = w * 0.085f
        val cx = width / 2f
        val cy = height / 2f
        val r = w / 2f - stroke
        box.set(cx - r, cy - r, cx + r, cy + r)

        p.style = Paint.Style.STROKE
        p.strokeWidth = stroke
        p.strokeCap = Paint.Cap.ROUND
        p.color = Color.parseColor("#E3F1E8")
        cv.drawCircle(cx, cy, r, p)
        p.color = Color.parseColor("#2EAF62")
        cv.drawArc(box, -90f, sweep * 360f, false, p)

        if (number == 0) return
        val english = Lang.t(context, "← ফিরে যান") != "← ফিরে যান"
        val label = if (english) number.toString() else Ui.bn(number)
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#146C3C")
        p.typeface = Ui.tf(context, true)
        p.textAlign = Paint.Align.CENTER
        p.textSize = w * 0.46f * (0.4f + 0.6f * pop)
        p.alpha = (pop.coerceIn(0f, 1f) * 255).toInt()
        cv.drawText(label, cx, cy - (p.ascent() + p.descent()) / 2f, p)
        p.alpha = 255
    }
}
