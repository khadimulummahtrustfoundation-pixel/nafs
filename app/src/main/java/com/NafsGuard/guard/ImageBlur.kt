package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

/**
 * পুরো স্ক্রিন ব্লার (কোনো AI/মানুষ শনাক্ত নেই, স্ক্রিনশট নেই)।
 *
 *  • ভাসমান ⏻ বাটনে এক চাপ: পুরো স্ক্রিন ব্লার চালু/বন্ধ।
 *  • চালু করলে বা বাটন চেপে ধরলে পাশে ভলিউমের মতো একটা দাগ (স্লাইডার) আসে।
 *    আঙুল ওপরে টানলে ঘন, নিচে টানলে হালকা; এক টানেই হালকা থেকে পুরো ঘন করা যায়।
 *    একদম নিচে নামালে ব্লার বন্ধ (ভলিউম শূন্যের মতো)।
 *  • ব্লারের পর্দা ছোঁয়া আটকায় না, তাই ফোন স্বাভাবিকভাবে চালানো যায়।
 *  • Android 12+ এ আসল ব্লার, পুরনো ফোনে ঘনত্ব অনুযায়ী দুধ-কাঁচের পর্দা।
 */
class ImageBlur(private val svc: AccessibilityService) {
    private val wm = svc.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val dm = svc.resources.displayMetrics
    private val ui = Handler(Looper.getMainLooper())

    private var running = false
    private var veil: Veil? = null
    private var btn: PowerButton? = null
    private var btnLp: WindowManager.LayoutParams? = null
    private var slider: LevelSlider? = null
    private var lastRadius = -1

    private fun dp(v: Int) = (v * dm.density).toInt()

    private fun blurSupported(): Boolean =
        Build.VERSION.SDK_INT >= 31 && try { wm.isCrossWindowBlurEnabled } catch (e: Throwable) { false }

    private fun level() = Prefs.imgBlurLevel(svc).coerceIn(0, 100)
    private fun isOn() = Prefs.fullBlurOn(svc) && level() > 0

    // ---------- চালু/বন্ধ (GuardService প্রতি ~০.৫ সেকেন্ডে poll() ডাকে, মূল থ্রেডে) ----------
    fun poll() {
        val screenOn = try { (svc.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive } catch (e: Throwable) { true }
        val want = Prefs.imgBlurFeature(svc) && Prefs.loggedIn(svc) && screenOn
        if (!want) { if (running) { running = false; clear() }; return }
        running = true
        // নিজের অ্যাপের ভেতরে ব্লার/বাটন নয়, যাতে সেটিং বদলানো যায়
        val pkg = try { svc.rootInActiveWindow?.packageName?.toString() } catch (e: Throwable) { null }
        if (pkg == svc.packageName) { removeVeil(); hideSlider(); hideButton(); return }
        showButton()
        applyVeil()
        Diag.imgInfo = if (isOn()) "পুরো স্ক্রিন ব্লার চালু, ঘনত্ব ${level()}%" + (if (blurSupported()) " (আসল ব্লার)" else " (কাঁচের পর্দা)")
            else "বন্ধ (ঘনত্ব ${level()}%)"
    }

    fun clear() {
        removeVeil()
        hideSlider()
        hideButton()
    }

    // ---------- পুরো স্ক্রিনের ব্লার পর্দা ----------
    private fun applyVeil() {
        if (!isOn()) { removeVeil(); return }
        val blur = blurSupported()
        val lv = level()
        val radius = if (blur) 1 + lv * 3 / 2 else 0          // ১% → ২ (লেখা পড়া যায়), ১০০% → ১৫১
        val v = veil
        if (v == null) {
            val nv = Veil(svc)
            nv.set(lv, blur)
            val lp = baseParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, false)
            if (blur) {
                lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                lp.blurBehindRadius = radius
            }
            try {
                wm.addView(nv, lp); veil = nv; lastRadius = radius
                bringToFront()            // বাটন ও স্লাইডার পর্দার ওপরে থাকবে
            } catch (e: Throwable) {}
        } else {
            v.set(lv, blur)
            if (Build.VERSION.SDK_INT >= 31 && radius != lastRadius) {
                val lp = v.layoutParams as WindowManager.LayoutParams
                if (blur) {
                    lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                    lp.blurBehindRadius = radius
                } else {
                    lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                    lp.blurBehindRadius = 0
                }
                try { wm.updateViewLayout(v, lp); lastRadius = radius } catch (e: Throwable) {}
            }
        }
    }

    private fun removeVeil() {
        val v = veil ?: return
        try { wm.removeView(v) } catch (e: Throwable) {}
        veil = null; lastRadius = -1
    }

    private fun bringToFront() {
        btn?.let { b -> val lp = b.layoutParams as? WindowManager.LayoutParams
            if (lp != null) { try { wm.removeView(b); wm.addView(b, lp) } catch (e: Throwable) { btn = null } } }
        slider?.let { s -> val lp = s.layoutParams as? WindowManager.LayoutParams
            if (lp != null) { try { wm.removeView(s); wm.addView(s, lp) } catch (e: Throwable) { slider = null } } }
    }

    private fun baseParams(w: Int, h: Int, touchable: Boolean): WindowManager.LayoutParams {
        var f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (!touchable) f = f or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        val lp = WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, f, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START
        return lp
    }

    // ---------- ভাসমান ⏻ বাটন ----------
    private fun showButton() {
        val b = btn
        if (b != null) { b.invalidate(); return }
        val size = dp(46)
        val lp = baseParams(size, size, true)
        lp.x = dm.widthPixels - size - dp(4)
        lp.y = dm.heightPixels * 40 / 100
        val pb = PowerButton(svc, dm.density, { isOn() }, onTap = { toggle() }, onLong = { showSlider() })
        pb.onDrag = { dx, dy ->
            lp.x = (lp.x + dx).coerceIn(0, dm.widthPixels - size)
            lp.y = (lp.y + dy).coerceIn(0, dm.heightPixels - size)
            try { wm.updateViewLayout(pb, lp) } catch (e: Throwable) {}
            placeSlider()
        }
        try { wm.addView(pb, lp); btn = pb; btnLp = lp } catch (e: Throwable) {}
    }

    private fun hideButton() {
        val b = btn ?: return
        try { wm.removeView(b) } catch (e: Throwable) {}
        btn = null; btnLp = null
    }

    private fun toggle() {
        if (isOn()) {
            Prefs.setFullBlurOn(svc, false)
            hideSlider()
        } else {
            if (level() == 0) Prefs.setImgBlurLevel(svc, 50)
            Prefs.setFullBlurOn(svc, true)
            showSlider()
        }
        applyVeil()
        btn?.invalidate()
    }

    // ---------- ভলিউমের মতো ঘনত্বের স্লাইডার ----------
    private val autoHide = Runnable { hideSlider() }

    private fun showSlider() {
        if (slider == null) {
            val s = LevelSlider(svc, dm.density, { level() }) { lv, done ->
                Prefs.setImgBlurLevel(svc, lv)
                Prefs.setFullBlurOn(svc, lv > 0)
                applyVeil()
                btn?.invalidate()
                ui.removeCallbacks(autoHide)
                if (done) ui.postDelayed(autoHide, 2500)
            }
            val lp = baseParams(dp(52), dp(220), true)
            try { wm.addView(s, lp); slider = s } catch (e: Throwable) { return }
            placeSlider()
        }
        slider?.invalidate()
        ui.removeCallbacks(autoHide)
        ui.postDelayed(autoHide, 3000)
    }

    // বাটনের পাশে বসানো: বাটন ডানদিকে থাকলে স্লাইডার তার বামে, নাহলে ডানে
    private fun placeSlider() {
        val s = slider ?: return
        val b = btnLp ?: return
        val lp = s.layoutParams as? WindowManager.LayoutParams ?: return
        val size = dp(46)
        lp.x = if (b.x + size / 2 > dm.widthPixels / 2) b.x - lp.width - dp(6) else b.x + size + dp(6)
        lp.y = (b.y + size / 2 - lp.height / 2).coerceIn(0, (dm.heightPixels - lp.height).coerceAtLeast(0))
        try { wm.updateViewLayout(s, lp) } catch (e: Throwable) {}
    }

    private fun hideSlider() {
        ui.removeCallbacks(autoHide)
        val s = slider ?: return
        try { wm.removeView(s) } catch (e: Throwable) {}
        slider = null
    }

    // ---------- পর্দা: ঘনত্ব যত বেশি, তত ঘোলা/ঘন ----------
    private class Veil(c: Context) : View(c) {
        private var lv = 50
        private var realBlur = false
        private val p = Paint()
        fun set(level: Int, blur: Boolean) {
            if (level != lv || blur != realBlur) { lv = level; realBlur = blur; invalidate() }
        }
        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            // আসল ব্লারের ওপর হালকা সাদাটে আস্তরণ; পুরনো ফোনে আস্তরণই সব কাজ করে, তাই বেশি ঘন
            val a = if (realBlur) 5 + lv * 160 / 100 else 10 + lv * 243 / 100      // ১%: প্রায় স্বচ্ছ (লেখা পড়া যায়), ১০০%: ১৬৫ / ২৫৩
            p.shader = LinearGradient(0f, 0f, w * 0.4f, h,
                Color.argb(a.coerceIn(0, 255), 240, 243, 247), Color.argb(a.coerceIn(0, 255), 214, 220, 228), Shader.TileMode.CLAMP)
            cv.drawRect(0f, 0f, w, h, p)
        }
    }

    private class PowerButton(
        c: Context, private val d: Float, private val on: () -> Boolean,
        private val onTap: () -> Unit, private val onLong: () -> Unit
    ) : View(c) {
        var onDrag: ((Int, Int) -> Unit)? = null
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ic = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = Color.WHITE; strokeCap = Paint.Cap.ROUND; strokeWidth = 2.2f * d
        }
        private var lastX = 0f; private var lastY = 0f; private var moved = 0f; private var longFired = false
        private val longRun = Runnable { if (moved <= 12 * d) { longFired = true; onLong() } }
        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            bg.color = if (on()) Color.argb(225, 46, 160, 67) else Color.argb(170, 60, 60, 60)
            cv.drawCircle(w / 2, h / 2, w / 2, bg)
            drawPower(cv, w / 2, h / 2, w * 0.24f, ic)
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = e.rawX; lastY = e.rawY; moved = 0f; longFired = false
                    postDelayed(longRun, 450)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - lastX; val dy = e.rawY - lastY
                    moved += Math.abs(dx) + Math.abs(dy)
                    lastX = e.rawX; lastY = e.rawY
                    if (moved > 12 * d) { removeCallbacks(longRun); onDrag?.invoke(dx.toInt(), dy.toInt()) }
                }
                MotionEvent.ACTION_UP -> {
                    removeCallbacks(longRun)
                    if (moved <= 12 * d && !longFired) { onTap(); invalidate() }
                }
                MotionEvent.ACTION_CANCEL -> removeCallbacks(longRun)
            }
            return true
        }
    }

    /** ভলিউমের মতো খাড়া দাগ: যেখানে ছোঁবেন সেই ঘনত্ব, টেনে এক টানে ০ থেকে ১০০% */
    private class LevelSlider(
        c: Context, private val d: Float, private val get: () -> Int,
        private val onChange: (Int, Boolean) -> Unit
    ) : View(c) {
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(215, 32, 36, 42) }
        private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 255, 255, 255) }
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(46, 160, 67) }
        private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = 12f * d; isFakeBoldText = true }
        private val r = RectF()
        private fun top() = 26f * d
        private fun bottom() = height - 14f * d
        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            r.set(0f, 0f, w, h); cv.drawRoundRect(r, w / 2, w / 2, bg)
            val lv = get().coerceIn(0, 100)
            cv.drawText("$lv%", w / 2, 18f * d, txt)
            val tw = 8f * d
            r.set(w / 2 - tw / 2, top(), w / 2 + tw / 2, bottom()); cv.drawRoundRect(r, tw / 2, tw / 2, track)
            val y = bottom() - (bottom() - top()) * lv / 100f
            r.set(w / 2 - tw / 2, y, w / 2 + tw / 2, bottom()); cv.drawRoundRect(r, tw / 2, tw / 2, fill)
            cv.drawCircle(w / 2, y, 9f * d, txt)
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            val frac = ((bottom() - e.y) / (bottom() - top())).coerceIn(0f, 1f)
            val lv = Math.round(frac * 100)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> { onChange(lv, false); invalidate() }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { onChange(lv, true); invalidate() }
            }
            return true
        }
    }

    companion object {
        /** পাওয়ার বাটনের আইকন: ওপরে ফাঁকওয়ালা বৃত্ত + মাঝখানে দাঁড়ানো দাগ */
        fun drawPower(cv: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
            cv.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -55f, 290f, false, p)
            cv.drawLine(cx, cy - r * 1.15f, cx, cy - r * 0.1f, p)
        }
    }
}
