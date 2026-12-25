package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * সেটিংস পেজের ওপর সাথে সাথে পুরো স্ক্রিন ঢেকে Home-এ পাঠায়।
 * Activity না খুলে accessibility overlay ব্যবহার করা হয়েছে, তাই দ্রুত এবং অনুমতি লাগে না।
 * ঢাকনা নিজে থেকেই সরে যায়, ফোন কখনো আটকে থাকে না।
 */
object Blocker {
    private val handler = Handler(Looper.getMainLooper())
    private var view: View? = null

    private const val DEFAULT_MSG = "🔒 লক চালু আছে\n\nমেয়াদ শেষ না হওয়া পর্যন্ত NafsGuard বন্ধ বা আনইনস্টল করা যাবে না"

    fun show(
        s: AccessibilityService,
        action: Int = AccessibilityService.GLOBAL_ACTION_HOME,
        msg: String = DEFAULT_MSG
    ) {
        s.performGlobalAction(action)
        if (view != null) return
        val wm = s.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val t = TextView(s).apply {
            text = msg
            textSize = 20f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(8, 20, 16))
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.OPAQUE
        )
        try {
            wm.addView(t, lp)
            view = t
            handler.postDelayed({ hide(s) }, 1800)
        } catch (e: Exception) {}
    }

    fun hide(s: AccessibilityService) {
        val v = view ?: return
        view = null
        try { (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Exception) {}
    }
}
