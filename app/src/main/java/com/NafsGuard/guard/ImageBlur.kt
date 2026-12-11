package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions

/**
 * সব অ্যাপে শুধু মানুষের ছবির ওপর ঘোলা পর্দা (Google SafeSearch-এর মতো; মাঝে পাওয়ার আইকন)।
 *
 * ধাপ:
 *  ১) অ্যাক্সেসিবিলিটি থেকে বড় ছবির জায়গা (bounds) নেওয়া।
 *  ২) নতুন ছবি দেখা গেলে সাথে সাথে পর্দা দিয়ে ঢাকা ("যাচাই বাকি")।
 *  ৩) স্ক্রিনশট নিয়ে ছবির অংশ কেটে ফোনের ভেতরেই ML Kit দিয়ে মুখ/মানুষ আছে কি না দেখা (ইন্টারনেট লাগে না)।
 *     মানুষ থাকলে পর্দা থেকে যায়, না থাকলে সরে যায়। যাচাইয়ের ঠিক আগের মুহূর্তে সেই ছবির পর্দা এক ঝলকের জন্য
 *     স্বচ্ছ করা হয় (নইলে স্ক্রিনশটে পর্দাই আসবে) — তাই নতুন ছবিতে খুব অল্প সময়ের ঝলক দেখা যেতে পারে।
 *  ৪) Android 11-এর নিচে স্ক্রিনশট নেওয়া যায় না — তখন নিরাপদ থাকতে সব বড় ছবিই ঢাকা থাকে।
 * Android 12+ এ সাপোর্ট থাকলে আসল ব্লার (window blur-behind), নয়তো ঘন ঘোলা পর্দা।
 * স্ক্রিনে ভাসমান ⏻ বাটন — চাপলে চালু/বন্ধ; টেনে সরানো যায়।
 */
class ImageBlur(private val svc: AccessibilityService) {
    private val wm = svc.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val dm = svc.resources.displayMetrics
    private val ui = Handler(Looper.getMainLooper())

    private class Cand(val key: String, val rect: Rect)
    private class Verdict(val person: Boolean, val at: Long, val retry: Boolean = false)

    private val covers = HashMap<String, Cover>()
    private val verdicts = HashMap<String, Verdict>()
    private var btn: EyeButton? = null

    @Volatile private var analyzing = false
    private var shotOk = 0
    private var shotFail = 0
    private var lastShotAt = 0L

    private val faceDet by lazy {
        FaceDetection.getClient(FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setMinFaceSize(0.10f).build())
    }
    private val labeler by lazy {
        ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.75f).build())
    }
    // ML Kit-এর ছবি-লেবেলে মানুষ বোঝায় এমন নাম (শুধু স্পষ্টগুলো; "skin/hair/nose" জাতীয় সাধারণ লেবেল বাদ — ওগুলো বিড়াল, খাবার ইত্যাদিতেও আসে)
    private val personLabels = setOf(
        "person", "selfie", "girl", "boy", "woman", "man", "human", "child", "toddler", "bikini", "swimwear",
        "lingerie", "undergarment", "thigh", "abdomen", "chest", "muscle", "barechested", "veil", "hijab"
    )

    private fun dp(v: Int) = (v * dm.density).toInt()

    private fun skipPkg(pkg: String): Boolean {
        val p = pkg.lowercase()
        return pkg == svc.packageName || pkg == "android" || p.contains("systemui") || p.contains("launcher") ||
            p.contains("inputmethod") || p.contains("keyboard") || p.contains("camera") || p.contains("permissioncontroller")
    }

    private fun blurSupported(): Boolean =
        Build.VERSION.SDK_INT >= 31 && try { wm.isCrossWindowBlurEnabled } catch (e: Throwable) { false }

    fun clear() {
        clearCovers()
        hideButton()
    }

    private fun clearCovers() {
        for (c in covers.values) try { wm.removeView(c) } catch (e: Throwable) {}
        covers.clear()
    }

    /** প্রতি ~২০০ms-এ GuardService থেকে ডাকা হয় */
    fun tick(root: AccessibilityNodeInfo?, pkg: String?) {
        if (!Prefs.imgBlurFeature(svc) || !Prefs.loggedIn(svc) || root == null || pkg == null || skipPkg(pkg)) {
            clear(); return
        }
        showButton()
        if (!Prefs.imgBlurOn(svc)) { clearCovers(); return }
        val sw = dm.widthPixels
        val sh = dm.heightPixels
        val cands = ArrayList<Cand>()
        val cnt = intArrayOf(0)
        fun walk(n: AccessibilityNodeInfo?, d: Int) {
            if (n == null || cnt[0] > 900 || d > 45 || cands.size >= 10) return
            cnt[0]++
            if (n.isVisibleToUser && !n.isEditable) {
                val cls = n.className?.toString() ?: ""
                val desc = n.contentDescription?.toString()?.lowercase() ?: ""
                // Lite অ্যাপে ছবির নোডে নাম/ক্লাস নাও থাকতে পারে, তাই লেখাহীন বড় "পাতা" (কোনো child নেই) ভিউও ধরা হয়;
                // মানুষ-যাচাইয়ে ফাঁকা জায়গা বাদ পড়ে যায়
                val blankLeaf = n.childCount == 0 && desc.isEmpty() && n.text.isNullOrEmpty() && !n.isScrollable
                val looksImage = cls.contains("ImageView") || cls.contains("Image") || desc.startsWith("may be an image") ||
                    desc.contains("image of") || desc.startsWith("photo") || desc.startsWith("ছবি") || blankLeaf
                if (looksImage) {
                    val r = Rect()
                    n.getBoundsInScreen(r)
                    // পুরো স্ক্রিন/ফিড ঢাকা এড়াতে উচ্চতার সীমা: "লেখাহীন পাতা" ভিউ হলে ৫৫% এর বেশি নয়, ছবির ক্লাস হলে ৮৫%
                    val maxH = if (cls.contains("Image") || desc.startsWith("may be an image") || desc.contains("image of") ||
                        desc.startsWith("photo") || desc.startsWith("ছবি")) sh * 85 / 100 else sh * 55 / 100
                    if (r.intersect(0, 0, sw, sh) && r.width() >= sw * 35 / 100 && r.height() >= sh * 12 / 100 && r.height() <= maxH) {
                        val key = (n.viewIdResourceName ?: "") + "#" + n.hashCode() + "#" + desc.hashCode()
                        addCand(cands, Cand(key, r))
                        return
                    }
                }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
        }
        walk(root, 0)

        val now = System.currentTimeMillis()
        if (verdicts.size > 250) verdicts.clear()
        val canAnalyze = Build.VERSION.SDK_INT >= 30
        val show = ArrayList<Cand>()
        val pending = ArrayList<Cand>()
        for (c in cands) {
            var v = verdicts[c.key]
            if (v != null && v.retry && now - v.at > 3000) { verdicts.remove(c.key); v = null }   // যাচাই ব্যর্থ হয়েছিল: আবার চেষ্টা
            when {
                !canAnalyze -> show.add(c)                       // স্ক্রিনশট নেই: সব ঢাকা
                v == null -> { show.add(c); pending.add(c) }     // যাচাই বাকি: আপাতত ঢাকা
                v.person -> show.add(c)                          // মানুষ আছে: ঢাকা থাকবে
                else -> {}                                       // মানুষ নেই: ঢাকা নেই
            }
        }
        reconcile(show)
        Diag.imgInfo = "নোড ${cnt[0]}, ছবি-মতো ${cands.size}, ঢাকা ${show.size}, যাচাই বাকি ${pending.size}, মানুষ-রায় ${verdicts.values.count { it.person && !it.retry }}/${verdicts.size}, স্ক্রিনশট ঠিক $shotOk/ব্যর্থ $shotFail"
        if (pending.isNotEmpty() && !analyzing && now - lastShotAt > 700) analyze(pending)
    }

    private fun addCand(list: ArrayList<Cand>, c: Cand) {
        for (e in list) if (e.rect.contains(c.rect)) return
        list.removeAll { c.rect.contains(it.rect) }
        list.add(c)
    }

    private fun reconcile(show: List<Cand>) {
        val blur = blurSupported()
        var added = false
        val want = HashSet<String>()
        for (c in show) want.add(c.key)
        val it = covers.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.key !in want) { try { wm.removeView(e.value) } catch (x: Throwable) {}; it.remove() }
        }
        for (c in show) {
            val r = c.rect
            val cv = covers[c.key]
            if (cv != null) {
                val lp = cv.layoutParams as WindowManager.LayoutParams
                if (Math.abs(lp.x - r.left) > 1 || Math.abs(lp.y - r.top) > 1 ||
                    lp.width != r.width() || lp.height != r.height()) {
                    lp.x = r.left; lp.y = r.top; lp.width = r.width(); lp.height = r.height()
                    try { wm.updateViewLayout(cv, lp) } catch (e: Throwable) {}
                }
            } else {
                val nv = Cover(svc, blur, dm.density)
                val lp = baseParams(r.width(), r.height(), false)
                lp.x = r.left; lp.y = r.top
                if (blur && Build.VERSION.SDK_INT >= 31) {
                    lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                    lp.blurBehindRadius = BLUR_R
                }
                try { wm.addView(nv, lp); covers[c.key] = nv; added = true } catch (e: Throwable) {}
            }
        }
        // নতুন পর্দা সবসময় ওপরে বসে, তাই বাটন তার নিচে ঢাকা পড়ত। পর্দা যোগ হলে বাটন আবার ওপরে বসানো
        if (added) bringButtonToFront()
    }

    private fun bringButtonToFront() {
        val b = btn ?: return
        val lp = b.layoutParams as? WindowManager.LayoutParams ?: return
        try { wm.removeView(b) } catch (e: Throwable) {}
        try { wm.addView(b, lp) } catch (e: Throwable) { btn = null }
    }

    private fun setCoverVisible(cv: Cover, visible: Boolean) {
        try {
            cv.alpha = if (visible) 1f else 0f
            if (Build.VERSION.SDK_INT >= 31) {
                val lp = cv.layoutParams as WindowManager.LayoutParams
                lp.blurBehindRadius = if (visible && blurSupported()) BLUR_R else 0
                wm.updateViewLayout(cv, lp)
            }
        } catch (e: Throwable) {}
    }

    // ---------- মানুষ শনাক্ত ----------
    private fun analyze(pending: List<Cand>) {
        analyzing = true
        lastShotAt = System.currentTimeMillis()
        val batch = pending.sortedByDescending { it.rect.width() * it.rect.height() }.take(4)
        val hidden = batch.mapNotNull { covers[it.key] }
        for (cv in hidden) setCoverVisible(cv, false)
        // কম্পোজিটর ছবিটা দেখাতে এক-দুই ফ্রেম সময় পায়, তারপর স্ক্রিনশট
        ui.postDelayed({
            try {
                svc.takeScreenshot(Display.DEFAULT_DISPLAY, svc.mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                        var bmp: Bitmap? = null
                        try {
                            val hb = r.hardwareBuffer
                            val hw = Bitmap.wrapHardwareBuffer(hb, r.colorSpace)
                            bmp = hw?.copy(Bitmap.Config.ARGB_8888, false)
                            hb.close()
                        } catch (e: Throwable) {}
                        for (cv in hidden) setCoverVisible(cv, true)      // সাথে সাথে আবার ঢাকা
                        if (bmp == null) { failSafe(batch); return }
                        shotOk++
                        detect(bmp, batch)
                    }
                    override fun onFailure(code: Int) {
                        for (cv in hidden) setCoverVisible(cv, true)
                        failSafe(batch)
                    }
                })
            } catch (e: Throwable) {
                for (cv in hidden) setCoverVisible(cv, true)
                failSafe(batch)
            }
        }, 70)
    }

    // যাচাই করা গেল না: নিরাপদ থাকতে "মানুষ আছে" ধরে ঢেকে রাখা, ~৩ সেকেন্ড পর আবার চেষ্টা
    private fun failSafe(batch: List<Cand>) {
        val t = System.currentTimeMillis()
        shotFail++
        for (c in batch) verdicts[c.key] = Verdict(true, t, true)
        analyzing = false
    }

    private fun detect(shot: Bitmap, batch: List<Cand>) {
        val sx = shot.width.toFloat() / dm.widthPixels
        val sy = shot.height.toFloat() / dm.heightPixels
        var left = batch.size
        fun done() { left--; if (left <= 0) { analyzing = false; try { shot.recycle() } catch (e: Throwable) {} } }
        for (c in batch) {
            var crop: Bitmap? = null
            try {
                val x = (c.rect.left * sx).toInt().coerceIn(0, shot.width - 1)
                val y = (c.rect.top * sy).toInt().coerceIn(0, shot.height - 1)
                val w = (c.rect.width() * sx).toInt().coerceAtMost(shot.width - x).coerceAtLeast(1)
                val h = (c.rect.height() * sy).toInt().coerceAtMost(shot.height - y).coerceAtLeast(1)
                val raw = Bitmap.createBitmap(shot, x, y, w, h)
                val m = maxOf(w, h)
                crop = if (m > 640) {
                    val f = 640f / m
                    Bitmap.createScaledBitmap(raw, (w * f).toInt().coerceAtLeast(1), (h * f).toInt().coerceAtLeast(1), true)
                        .also { if (it !== raw) raw.recycle() }
                } else raw
            } catch (e: Throwable) {}
            val cb = crop
            if (cb == null) { verdicts[c.key] = Verdict(true, System.currentTimeMillis(), true); done(); continue }
            val img = InputImage.fromBitmap(cb, 0)
            fun finish(person: Boolean) {
                verdicts[c.key] = Verdict(person, System.currentTimeMillis())
                if (person) { try { covers[c.key]?.setBlur(makeBlur(cb)) } catch (e: Throwable) {} }
                try { cb.recycle() } catch (e: Throwable) {}
                done()
            }
            fun fail() {
                verdicts[c.key] = Verdict(true, System.currentTimeMillis(), true)
                try { cb.recycle() } catch (e: Throwable) {}
                done()
            }
            faceDet.process(img)
                .addOnSuccessListener { faces ->
                    if (faces.isNotEmpty()) finish(true)
                    else labeler.process(img)
                        .addOnSuccessListener { labels -> finish(labels.any { it.text.lowercase() in personLabels }) }
                        .addOnFailureListener { fail() }
                }
                .addOnFailureListener { fail() }
        }
    }

    // আসল ছবি থেকেই ঘোলা (frosted glass) ছবি: খুব ছোট করে বড় করলে ব্লার দেখায়
    private fun makeBlur(src: Bitmap): Bitmap {
        val w = maxOf(6, src.width / 22)
        val h = maxOf(6, src.height / 22)
        val a = Bitmap.createScaledBitmap(src, w, h, true)
        val b = Bitmap.createScaledBitmap(a, maxOf(3, w / 2), maxOf(3, h / 2), true)
        return b
    }

    private fun baseParams(w: Int, h: Int, touchable: Boolean): WindowManager.LayoutParams {
        var f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (!touchable) f = f or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        val lp = WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, f, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START
        return lp
    }

    // ---------- ভাসমান ⏻ সুইচ ----------
    private fun showButton() {
        val b = btn
        if (b != null) { b.invalidate(); return }
        val eb = EyeButton(svc, dm.density) { Prefs.setImgBlurOn(svc, !Prefs.imgBlurOn(svc)) }
        val size = dp(46)
        val lp = baseParams(size, size, true)
        lp.x = dm.widthPixels - size - dp(4)
        lp.y = dm.heightPixels * 40 / 100
        eb.onDrag = { dx, dy ->
            lp.x = (lp.x + dx).coerceIn(0, dm.widthPixels - size)
            lp.y = (lp.y + dy).coerceIn(0, dm.heightPixels - size)
            try { wm.updateViewLayout(eb, lp) } catch (e: Throwable) {}
        }
        try { wm.addView(eb, lp); btn = eb } catch (e: Throwable) {}
    }

    private fun hideButton() {
        val b = btn ?: return
        try { wm.removeView(b) } catch (e: Throwable) {}
        btn = null
    }

    // ---------- ছবির পর্দা: সাদা গ্লসি দুধ-কাঁচ (কোনো অ্যানিমেশন নেই) ----------
    // ১) Android 12+ : সিস্টেমের আসল ব্লারের ওপর হালকা সাদাটে আস্তরণ
    // ২) অন্য ফোনে : যাচাইয়ের পর ছবিটারই ঘোলা ছোট-করা কপি; যাচাইয়ের আগে হালকা ধূসর কাঁচ
    private class Cover(c: Context, private val frosted: Boolean, private val d: Float) : View(c) {
        private var blurBmp: Bitmap? = null
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bmpP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val tint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ic = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = Color.WHITE; strokeCap = Paint.Cap.ROUND; strokeWidth = 3f * d
            setShadowLayer(5f * d, 0f, 1f * d, Color.argb(170, 40, 60, 90))
        }
        private val rr = RectF()
        private val clip = android.graphics.Path()
        private val streak = android.graphics.Path()
        private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.WHITE }
        private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.argb(150, 255, 255, 255) }
        fun setBlur(b: Bitmap) { blurBmp = b; invalidate() }
        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            rr.set(0f, 0f, w, h)
            clip.reset(); clip.addRoundRect(rr, 14f * d, 14f * d, android.graphics.Path.Direction.CW)
            cv.save()
            cv.clipPath(clip)
            val b = blurBmp
            if (frosted) {
                // আসল ব্লারের ওপর সাদা দুধ-কাঁচের আস্তরণ
                tint.color = Color.argb(120, 248, 250, 253)
                cv.drawRect(rr, tint)
            } else if (b != null) {
                cv.drawBitmap(b, null, rr, bmpP)
                tint.color = Color.argb(135, 248, 250, 253)
                cv.drawRect(rr, tint)
            } else {
                bg.shader = LinearGradient(0f, 0f, w * 0.5f, h, Color.rgb(238, 241, 245), Color.rgb(214, 220, 228), Shader.TileMode.CLAMP)
                cv.drawRect(rr, bg)
            }
            // গ্লসি: ওপরে উজ্জ্বল আলোর আভা
            bg.shader = LinearGradient(0f, 0f, 0f, h * 0.55f, Color.argb(120, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP)
            cv.drawRect(0f, 0f, w, h * 0.55f, bg)
            // গ্লসি: কোনাকুনি চকচকে দাগ
            val band = Math.max(w, h) * 0.16f
            streak.reset()
            streak.moveTo(w * 0.18f, 0f); streak.lineTo(w * 0.18f + band, 0f)
            streak.lineTo(w * 0.18f + band - h * 0.45f, h); streak.lineTo(w * 0.18f - h * 0.45f, h)
            streak.close()
            bg.shader = LinearGradient(w * 0.18f, 0f, w * 0.18f + band, 0f, intArrayOf(Color.argb(0, 255, 255, 255), Color.argb(95, 255, 255, 255), Color.argb(0, 255, 255, 255)), null, Shader.TileMode.CLAMP)
            cv.drawPath(streak, bg)
            cv.restore()
            // কাঁচের সাদা সরু কিনারা
            border.strokeWidth = 1.6f * d
            rr.inset(0.8f * d, 0.8f * d)
            cv.drawRoundRect(rr, 14f * d, 14f * d, border)
            drawAlert(cv, w / 2, h / 2, minOf(w, h) * 0.07f + 10f * d, ic, dot)
        }
    }

    // ---------- ভাসমান বাটন ----------
    private class EyeButton(c: Context, private val d: Float, private val onTap: () -> Unit) : View(c) {
        var onDrag: ((Int, Int) -> Unit)? = null
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ic = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = Color.WHITE; strokeCap = Paint.Cap.ROUND; strokeWidth = 2.2f * d
        }
        private var lastX = 0f; private var lastY = 0f; private var moved = 0f
        override fun onDraw(cv: Canvas) {
            val on = Prefs.imgBlurOn(context)
            val w = width.toFloat(); val h = height.toFloat()
            bg.color = if (on) Color.argb(200, 21, 101, 192) else Color.argb(170, 60, 60, 60)
            cv.drawCircle(w / 2, h / 2, w / 2, bg)
            drawPower(cv, w / 2, h / 2, w * 0.24f, ic)
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { lastX = e.rawX; lastY = e.rawY; moved = 0f }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - lastX; val dy = e.rawY - lastY
                    moved += Math.abs(dx) + Math.abs(dy)
                    lastX = e.rawX; lastY = e.rawY
                    if (moved > 12 * d) onDrag?.invoke(dx.toInt(), dy.toInt())
                }
                MotionEvent.ACTION_UP -> if (moved <= 12 * d) { onTap(); invalidate() }
            }
            return true
        }
    }

    companion object {
        private const val BLUR_R = 90
        /** অ্যালার্ট আইকন: গোল কোনার ত্রিভুজ + ভেতরে বিস্ময়চিহ্ন (!) */
        fun drawAlert(cv: Canvas, cx: Float, cy: Float, r: Float, line: Paint, fill: Paint) {
            val p = android.graphics.Path()
            val top = cy - r * 1.15f
            val bot = cy + r * 0.85f
            val half = r * 1.3f
            p.moveTo(cx, top); p.lineTo(cx + half, bot); p.lineTo(cx - half, bot); p.close()
            line.strokeJoin = Paint.Join.ROUND
            cv.drawPath(p, line)
            cv.drawLine(cx, cy - r * 0.45f, cx, cy + r * 0.25f, line)
            cv.drawCircle(cx, cy + r * 0.55f, line.strokeWidth * 0.55f, fill)
        }
        /** পাওয়ার বাটনের আইকন: ওপরে ফাঁকওয়ালা বৃত্ত + মাঝখানে দাঁড়ানো দাগ */
        fun drawPower(cv: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
            cv.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -55f, 290f, false, p)
            cv.drawLine(cx, cy - r * 1.15f, cx, cy - r * 0.1f, p)
        }
    }
}
