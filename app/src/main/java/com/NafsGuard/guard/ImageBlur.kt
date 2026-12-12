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
 * পুরো স্ক্রিন গ্লাসি ব্লার (কোনো AI/মানুষ শনাক্ত নেই, স্ক্রিনশট নেই)।
 *
 *  • ভাসমান ⏻ বাটন প্রথমে বন্ধ। প্রথমবার চাপলে ব্লার চালু হয় এবং আড়াআড়ি (horizontal) ভলিউম ট্রে আসে।
 *  • একবার ঘনত্ব সেট হয়ে গেলে পরের বারগুলোতে চাপলে শুধু চালু/বন্ধ হয়, ট্রে আর আসে না।
 *  • ঘনত্ব বদলাতে চাইলে বাটন জোরে চেপে ধরুন (long press), ট্রে আসবে: ডানে টানলে ঘন, বামে টানলে হালকা।
 *    একদম বামে (০%) নামালে ব্লার বন্ধ।
 *  • পর্দায় কাঁচের মতো ঝিলিক (sheen), ওপরের আলো ও কিনারার চকচকে রেখা আছে।
 *  • ব্লারের পর্দা ছোঁয়া আটকায় না। Android 12+ এ আসল ব্লার, পুরনো ফোনে ঘনত্ব অনুযায়ী দুধ-কাঁচ।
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
            // ট্রে শুধু প্রথমবার আসে; এরপর বাটন চেপে ধরলে আসবে
            if (!Prefs.blurTraySeen(svc)) { Prefs.setBlurTraySeen(svc, true); showSlider() }
        }
        applyVeil()
        btn?.invalidate()
    }

    // ---------- আড়াআড়ি ভলিউম ট্রে ----------
    private val autoHide = Runnable { hideSlider() }

    private fun showSlider() {
        if (slider == null) {
            val s = LevelSlider(svc, dm.density, { level() }) { lv, done ->
                Prefs.setImgBlurLevel(svc, lv)
                Prefs.setFullBlurOn(svc, lv > 0)
                Prefs.setBlurTraySeen(svc, true)
                applyVeil()
                btn?.invalidate()
                ui.removeCallbacks(autoHide)
                if (done) ui.postDelayed(autoHide, 2500)
            }
            val lp = baseParams(dp(260), dp(54), true)
            try { wm.addView(s, lp); slider = s } catch (e: Throwable) { return }
            placeSlider()
        }
        slider?.invalidate()
        ui.removeCallbacks(autoHide)
        ui.postDelayed(autoHide, 3500)
    }

    // বাটনের নিচে (জায়গা না থাকলে ওপরে), স্ক্রিনের ভেতরে আটকে রাখা
    private fun placeSlider() {
        val s = slider ?: return
        val b = btnLp ?: return
        val lp = s.layoutParams as? WindowManager.LayoutParams ?: return
        val size = dp(46)
        val cx = b.x + size / 2
        lp.x = (cx - lp.width / 2).coerceIn(dp(4), (dm.widthPixels - lp.width - dp(4)).coerceAtLeast(dp(4)))
        val below = b.y + size + dp(8)
        lp.y = if (below + lp.height <= dm.heightPixels - dp(8)) below else (b.y - lp.height - dp(8)).coerceAtLeast(0)
        try { wm.updateViewLayout(s, lp) } catch (e: Throwable) {}
    }

    private fun hideSlider() {
        ui.removeCallbacks(autoHide)
        val s = slider ?: return
        try { wm.removeView(s) } catch (e: Throwable) {}
        slider = null
    }

    // ---------- গ্লাসি পর্দা: ঘনত্ব যত বেশি, তত ঘোলা; সাথে কাঁচের ঝিলিক ----------
    private class Veil(c: Context) : View(c) {
        private val d = c.resources.displayMetrics.density
        private var lv = 50
        private var realBlur = false
        private val tint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
        private val topGlow = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bottomShade = Paint(Paint.ANTI_ALIAS_FLAG)
        private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val edgeR = RectF()

        fun set(level: Int, blur: Boolean) {
            if (level != lv || blur != realBlur) { lv = level; realBlur = blur; invalidate() }
        }

        override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
            super.onSizeChanged(w, h, ow, oh)
            val fw = w.toFloat(); val fh = h.toFloat()
            // ফ্রস্টেড কাঁচের মূল রং (স্বচ্ছতা onDraw-তে paint.alpha দিয়ে)
            tint.shader = LinearGradient(0f, 0f, fw * 0.45f, fh,
                Color.rgb(246, 249, 253), Color.rgb(208, 216, 228), Shader.TileMode.CLAMP)
            // কোণাকুনি ঝিলিক: ওপর-বাম দিকে উজ্জ্বল, মাঝখানে একটা সরু চকচকে রেখা
            sheen.shader = LinearGradient(0f, 0f, fw, fh,
                intArrayOf(Color.argb(190, 255, 255, 255), Color.argb(70, 255, 255, 255), Color.argb(0, 255, 255, 255),
                    Color.argb(0, 255, 255, 255), Color.argb(120, 255, 255, 255), Color.argb(0, 255, 255, 255)),
                floatArrayOf(0f, 0.20f, 0.42f, 0.58f, 0.66f, 0.76f), Shader.TileMode.CLAMP)
            // ওপরের কিনারায় আলোর ছটা
            topGlow.shader = LinearGradient(0f, 0f, 0f, fh * 0.14f,
                Color.argb(200, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP)
            // নিচে হালকা ছায়া, গভীরতার জন্য
            bottomShade.shader = LinearGradient(0f, fh, 0f, fh * 0.80f,
                Color.argb(70, 30, 40, 60), Color.argb(0, 30, 40, 60), Shader.TileMode.CLAMP)
            edge.strokeWidth = 1.6f * d
            edge.shader = LinearGradient(0f, 0f, fw, fh,
                Color.argb(230, 255, 255, 255), Color.argb(60, 255, 255, 255), Shader.TileMode.CLAMP)
            edgeR.set(edge.strokeWidth / 2, edge.strokeWidth / 2, fw - edge.strokeWidth / 2, fh - edge.strokeWidth / 2)
        }

        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            // আসল ব্লারের ওপর হালকা আস্তরণ; পুরনো ফোনে আস্তরণই ঘোলা করে, তাই বেশি ঘন
            val a = if (realBlur) 5 + lv * 160 / 100 else 10 + lv * 243 / 100
            tint.alpha = a.coerceIn(0, 255)
            cv.drawRect(0f, 0f, w, h, tint)
            // গ্লস: হালকা মানেও সামান্য ঝিলিক থাকে, ঘন করলে আরও উজ্জ্বল
            val g = (30 + lv * 1.5f).toInt().coerceIn(0, 190)
            sheen.alpha = g; cv.drawRect(0f, 0f, w, h, sheen)
            topGlow.alpha = (g * 0.9f).toInt().coerceIn(0, 255); cv.drawRect(0f, 0f, w, h * 0.14f, topGlow)
            bottomShade.alpha = (40 + lv).coerceIn(0, 140); cv.drawRect(0f, h * 0.80f, w, h, bottomShade)
            edge.alpha = (90 + lv * 1.5f).toInt().coerceIn(0, 240); cv.drawRect(edgeR, edge)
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
                    postDelayed(longRun, 400)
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

    /** আড়াআড়ি ভলিউম ট্রে: বামে হালকা, ডানে ঘন। ট্রেতে যেখানে ছোঁবেন বা টানবেন সেই ঘনত্ব বসবে */
    private class LevelSlider(
        c: Context, private val d: Float, private val get: () -> Int,
        private val onChange: (Int, Boolean) -> Unit
    ) : View(c) {
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 28, 32, 40) }
        private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f * d; color = Color.argb(110, 255, 255, 255) }
        private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 255, 255, 255) }
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(120, 200, 255) }
        private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = 12.5f * d; isFakeBoldText = true }
        private val r = RectF()
        private fun left() = 56f * d
        private fun right() = width - 18f * d
        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            r.set(0f, 0f, w, h); cv.drawRoundRect(r, h / 2, h / 2, bg)
            r.set(rim.strokeWidth / 2, rim.strokeWidth / 2, w - rim.strokeWidth / 2, h - rim.strokeWidth / 2)
            cv.drawRoundRect(r, h / 2, h / 2, rim)
            val lv = get().coerceIn(0, 100)
            cv.drawText("$lv%", 30f * d, h / 2 + 4.5f * d, txt)
            val th = 8f * d; val cy = h / 2
            r.set(left(), cy - th / 2, right(), cy + th / 2); cv.drawRoundRect(r, th / 2, th / 2, track)
            val x = left() + (right() - left()) * lv / 100f
            r.set(left(), cy - th / 2, x, cy + th / 2); cv.drawRoundRect(r, th / 2, th / 2, fill)
            cv.drawCircle(x, cy, 10f * d, txt)
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            val frac = ((e.x - left()) / (right() - left())).coerceIn(0f, 1f)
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
