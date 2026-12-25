package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * সুরক্ষার একমাত্র পর্দা (accessibility overlay), Full ও Play দুই ভার্সনে এবং সব জায়গায় একই।
 * ফোকাস মোড অ্যানিমেশন, ১ থেকে ৫ গণনা, তারপর "ফিরে যান" বাটন। বাটন বা Back চাপলে Home।
 * নিজে থেকেও সরে যায়, ফোন কখনো আটকে থাকে না (ফোন কল ইত্যাদির জন্য)।
 */
object Blocker {
    private const val WAIT_SECONDS = 5
    private const val AUTO_EXIT_MS = 17_000L

    private val handler = Handler(Looper.getMainLooper())
    private var view: View? = null

    /** আনইনস্টল সুরক্ষা */
    fun show(s: AccessibilityService) =
        present(s, "লকের মেয়াদ শেষ না হওয়া পর্যন্ত NafsGuard বন্ধ বা আনইনস্টল করা যাবে না।")

    /** আগে একটা কাজ (যেমন Back), তারপর একই পর্দা */
    fun flash(s: AccessibilityService, action: Int, message: String) {
        s.performGlobalAction(action)
        present(s, message)
    }

    private fun present(s: AccessibilityService, message: String) {
        if (view != null) return
        var ready = false
        fun goHome() {
            s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            // Home খোলার আগে পর্দা সরালে পেছনের পেজ এক ঝলক দেখা যায়
            handler.postDelayed({ hide(s) }, 350)
        }

        fun dp(v: Int) = Ui.dp(s, v)
        fun full(top: Int) = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(top) }
        fun line(t: String, size: Float, bold: Boolean, color: String) =
            Ui.dtext(s, t, size, bold, Color.parseColor(color)).apply {
                gravity = Gravity.CENTER
                setLineSpacing(0f, 1.2f)
            }
        fun round(fill: String, radius: Int) = GradientDrawable().apply {
            setColor(Color.parseColor(fill)); cornerRadius = dp(radius).toFloat()
        }

        val shield = FocusShieldView(s)
        val counter = CountRingView(s, WAIT_SECONDS)
        val button = Button(s).apply {
            text = Lang.t(s, "← ফিরে যান")
            isAllCaps = false
            textSize = 17f
            typeface = Ui.tf(s, true)
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#1B8A4B"), Color.parseColor("#2EAF62"))
            ).apply { cornerRadius = dp(27).toFloat() }
            stateListAnimator = null
            minHeight = dp(54)
            visibility = View.INVISIBLE
            setOnClickListener { if (ready) goHome() }
        }
        // গণনা আর বাটন একই জায়গায়, তাই কার্ড লাফায় না
        val slot = FrameLayout(s).apply {
            addView(counter, FrameLayout.LayoutParams(dp(92), dp(92), Gravity.CENTER))
            addView(button, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }

        val card = LinearLayout(s).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(22), dp(22), dp(20))
            background = round("#FFFFFF", 30)
            elevation = dp(16).toFloat()

            addView(shield, LinearLayout.LayoutParams(dp(150), dp(150)))
            addView(line("প্রবেশ করা যাবে না", 25f, true, "#146C3C"), full(8))
            addView(line("আপনি এখন ফোকাস মোডে আছেন", 15.5f, true, "#2E7D52"), full(0))
            addView(line("“আর অঙ্গীকার পূর্ণ করো। নিশ্চয়ই অঙ্গীকার সম্পর্কে জিজ্ঞাসা করা হবে।”\nসূরা বনী ইসরাঈল, ১৭:৩৪", 15f, false, "#1F3D2E").apply {
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = round("#EEF8F1", 18)
            }, full(14))
            addView(line(message, 14f, false, "#616161"), full(12))
            addView(slot, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(96)).apply { topMargin = dp(10) })
        }

        val root = object : FrameLayout(s) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
                if (event.action == KeyEvent.ACTION_UP && ready) goHome()
                return true
            }
        }
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#0F3D2E"), Color.parseColor("#04140F"))
        )
        val holder = LinearLayout(s).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(28), dp(22), dp(28))
            addView(card, full(0))
        }
        root.addView(ScrollView(s).apply { isFillViewport = true; isVerticalScrollBarEnabled = false; addView(holder) })

        if (!attach(s, root)) {
            s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            return
        }

        card.alpha = 0f
        card.translationY = dp(36).toFloat()
        card.animate().alpha(1f).translationY(0f).setDuration(420).setInterpolator(DecelerateInterpolator()).start()

        // ১, ২, ৩, ৪, ৫ (প্রতি সেকেন্ডে একটি)
        for (i in 1..WAIT_SECONDS) handler.postDelayed({ counter.showNumber(i) }, (i - 1) * 1000L)
        handler.postDelayed({
            ready = true
            counter.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(220)
                .withEndAction { counter.visibility = View.INVISIBLE }.start()
            button.visibility = View.VISIBLE
            button.alpha = 0f
            button.translationY = dp(18).toFloat()
            button.animate().alpha(1f).translationY(0f).setStartDelay(120).setDuration(300).start()
        }, WAIT_SECONDS * 1000L)
        handler.postDelayed({ goHome() }, AUTO_EXIT_MS)
    }

    fun hide(s: AccessibilityService) {
        handler.removeCallbacksAndMessages(null)
        val v = view ?: return
        view = null
        try { (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Exception) {}
    }

    private fun attach(s: AccessibilityService, v: View): Boolean {
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, 0, PixelFormat.OPAQUE
        )
        return try {
            (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(v, lp)
            view = v
            true
        } catch (e: Exception) { false }
    }
}
