package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Play ভার্সন: লক চালু অবস্থায় বন্ধ করতে গেলে পর্দা; খোলে মেয়াদ শেষে বা অ্যাডমিন খুলে দিলে */
object ReleaseGate {
    private var view: View? = null

    fun show(s: AccessibilityService) {
        if (view != null) return
        val wm = s.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val box = LinearLayout(s).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(8, 20, 16))
            setPadding(60, 60, 60, 60)
        }
        fun close() {
            view?.let { try { wm.removeView(it) } catch (e: Exception) {} }
            view = null
            s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        }
        val msg = TextView(s).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        val until = java.text.SimpleDateFormat("dd/MM/yyyy, h:mm a", java.util.Locale.getDefault())
            .format(java.util.Date(Prefs.lockUntil(s)))
        msg.text = "আপনার সম্মতিতে Nafs Guard লক করা আছে।\nমেয়াদ: $until পর্যন্ত।\n\nজরুরি প্রয়োজনে অ্যাডমিনের সাথে যোগাযোগ করুন।"
        box.addView(msg)
        box.addView(Button(s).apply { text = "ফিরে যাই"; setOnClickListener { close() } })
        fun link(label: String, url: String) = Button(s).apply {
            text = label
            visibility = View.GONE
            setOnClickListener {
                close()
                try {
                    s.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {}
            }
        }
        val options = listOf(
            link("Telegram", "https://t.me/rishadhossainmahib"),
            link("Facebook", "https://www.facebook.com/profile.php?id=61595943711140")
        )
        box.addView(Button(s).apply {
            text = "অ্যাডমিনের সাথে যোগাযোগ"
            setOnClickListener { options.forEach { it.visibility = View.VISIBLE } }
        })
        options.forEach { box.addView(it) }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.OPAQUE
        )
        try { wm.addView(box, lp); view = box } catch (e: Exception) {}
    }
}
