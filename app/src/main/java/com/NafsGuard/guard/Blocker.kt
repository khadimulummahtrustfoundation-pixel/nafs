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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * সুরক্ষার পর্দা (accessibility overlay)।
 * show(): আনইনস্টল সুরক্ষা। আগে পর্দা, ৩ সেকেন্ড টাইমার, তারপর বাটন বা ফোনের Back চাপলে Home।
 * flash(): অল্প সময় ঢেকে রেখে সাথে সাথে একটা কাজ (যেমন Back)।
 * দুটোই নিজে থেকে সরে যায়, ফোন কখনো আটকে থাকে না (ফোন কল ইত্যাদির জন্য)।
 */
object Blocker {
    private const val WAIT_SECONDS = 3
    private const val AUTO_EXIT_MS = 15_000L

    private val handler = Handler(Looper.getMainLooper())
    private var view: View? = null

    fun show(s: AccessibilityService) {
        if (view != null) return
        var ready = false
        fun goHome() {
            s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            // Home খোলার আগে পর্দা সরালে পেছনের পেজ এক ঝলক দেখা যায়
            handler.postDelayed({ hide(s) }, 350)
        }

        val button = Button(s).apply {
            isAllCaps = false
            textSize = 17f
            typeface = Ui.tf(s, true)
            stateListAnimator = null
            minHeight = Ui.dp(s, 54)
            setOnClickListener { if (ready) goHome() }
        }
        fun paint(left: Int) {
            ready = left <= 0
            button.isEnabled = ready
            button.text = if (ready) "← ফিরে যান" else "অপেক্ষা করুন  ${Ui.bn(left)}"
            button.setTextColor(Color.parseColor(if (ready) "#04281C" else "#8FB5A6"))
            button.background = GradientDrawable().apply {
                cornerRadius = Ui.dp(s, 27).toFloat()
                setColor(Color.parseColor(if (ready) "#34D399" else "#1AFFFFFF"))
            }
        }
        paint(WAIT_SECONDS)

        val root = object : FrameLayout(s) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
                if (event.action == KeyEvent.ACTION_UP && ready) goHome()
                return true
            }
        }
        root.background = background()
        root.addView(content(s, "সুরক্ষা সক্রিয় আছে",
            "নিজের সাথে করা অঙ্গীকার রক্ষা করতে এই পেজটি এখন বন্ধ রাখা হয়েছে।",
            "লকের মেয়াদ শেষ না হওয়া পর্যন্ত NafsGuard বন্ধ বা আনইনস্টল করা যাবে না।", button))

        if (!attach(s, root, 0)) {
            s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            return
        }
        for (i in 1..WAIT_SECONDS) handler.postDelayed({ paint(WAIT_SECONDS - i) }, i * 1000L)
        handler.postDelayed({ goHome() }, AUTO_EXIT_MS)
    }

    fun flash(s: AccessibilityService, action: Int, title: String, message: String) {
        s.performGlobalAction(action)
        if (view != null) return
        val root = FrameLayout(s)
        root.background = background()
        root.addView(content(s, title, message, null, null))
        if (attach(s, root, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)) {
            handler.postDelayed({ hide(s) }, 1800)
        }
    }

    fun hide(s: AccessibilityService) {
        handler.removeCallbacksAndMessages(null)
        val v = view ?: return
        view = null
        try { (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Exception) {}
    }

    private fun attach(s: AccessibilityService, v: View, flags: Int): Boolean {
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, flags, PixelFormat.OPAQUE
        )
        return try {
            (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(v, lp)
            view = v
            true
        } catch (e: Exception) { false }
    }

    private fun background() = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(Color.parseColor("#0E3B2E"), Color.parseColor("#04140F"))
    )

    private fun content(c: Context, title: String, message: String, note: String?, button: Button?): View {
        fun dp(v: Int) = Ui.dp(c, v)
        fun full(top: Int) = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(top) }
        fun line(t: String, size: Float, bold: Boolean, color: String) = TextView(c).apply {
            text = t
            textSize = size
            typeface = Ui.tf(c, bold)
            setTextColor(Color.parseColor(color))
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
        }
        val column = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(30), dp(40), dp(30), dp(40))
            addView(ImageView(c).apply { setImageResource(R.drawable.ic_block_big) },
                LinearLayout.LayoutParams(dp(112), dp(112)))
            addView(line("NafsGuard", 13f, true, "#34D399").apply { letterSpacing = 0.2f }, full(14))
            addView(line(title, 26f, true, "#FFFFFF"), full(6))
            addView(line(message, 16f, false, "#D7EDE4"), full(14))
            if (note != null) addView(line(note, 13.5f, false, "#A7C9BC").apply {
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(Color.parseColor("#14FFFFFF"))
                    setStroke(dp(1), Color.parseColor("#2634D399"))
                }
            }, full(20))
            if (button != null) addView(button, full(30))
        }
        return ScrollView(c).apply { isFillViewport = true; addView(column) }
    }
}
