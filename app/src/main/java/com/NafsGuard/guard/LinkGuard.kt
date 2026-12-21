package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView

/** ব্রাউজারে নতুন সাইট খুললে সতর্কতা। গার্ড চালু থাকলেই কাজ করে। */
object LinkGuard {
    private val bars = mapOf(
        "com.android.chrome" to "url_bar", "com.chrome.beta" to "url_bar", "com.brave.browser" to "url_bar",
        "com.microsoft.emmx" to "url_bar", "com.kiwibrowser.browser" to "url_bar", "com.vivaldi.browser" to "url_bar",
        "com.sec.android.app.sbrowser" to "location_bar_edit_text",
        "org.mozilla.firefox" to "mozac_browser_toolbar_url_view",
        "com.opera.browser" to "url_field", "com.opera.mini.native" to "url_field"
    )
    private val official = listOf("youtube.com", "youtu.be", "facebook.com", "fb.com", "fb.watch")
    private val ours = setOf("nafsguardlite.netlify.app", "nafsguard.netlify.app")

    private val approved = HashMap<String, Long>() // host -> কতক্ষণ পর্যন্ত আর জিজ্ঞেস করবে না
    private var ownAt = 0L
    private var scanAt = 0L
    private var popup: View? = null

    private fun safe(h: String) = h in ours || official.any { h == it || h.endsWith(".$it") }
    private fun allow(h: String) { approved[h] = System.currentTimeMillis() + 30 * 60000L }

    fun onEvent(s: AccessibilityService, e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        val now = System.currentTimeMillis()
        // NafsGuard-এর নিজের পর্দা থেকে খোলা লিংক মনে রাখা
        if (pkg == s.packageName) {
            if (e.className?.startsWith("com.NafsGuard") == true) ownAt = now
            return
        }
        val id = bars[pkg] ?: return
        if (popup != null || now - scanAt < 300) return
        scanAt = now
        val bar = s.rootInActiveWindow?.findAccessibilityNodeInfosByViewId("$pkg:id/$id")?.firstOrNull() ?: return
        if (bar.isFocused) return // ইউজার এখনো টাইপ করছে
        val text = bar.text?.toString()?.trim() ?: return
        if (text.isEmpty() || text.contains(' ')) return
        val url = android.net.Uri.parse(if ("://" in text) text else "https://$text")
        if (url.scheme != "http" && url.scheme != "https") return
        val host = url.host?.lowercase()?.removePrefix("www.") ?: return
        if ('.' !in host || safe(host)) return
        if (now - ownAt < 8000) { allow(host); return }
        if ((approved[host] ?: 0L) > now) return
        show(s, host)
    }

    fun close(s: Context) {
        popup?.let { try { (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(it) } catch (e: Exception) {} }
        popup = null
    }

    private fun show(s: AccessibilityService, host: String) {
        val d = s.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        fun bg(color: String, r: Int, line: String? = null) = GradientDrawable().apply {
            setColor(Color.parseColor(color)); cornerRadius = dp(r).toFloat()
            if (line != null) setStroke(dp(1), Color.parseColor(line))
        }
        fun text(t: String, size: Float, color: String, bold: Boolean = false) = TextView(s).apply {
            text = t; textSize = size; setTextColor(Color.parseColor(color)); gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(6), 0, dp(6))
        }
        val card = LinearLayout(s).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = bg("#0F231A", 24, "#2FBF86"); setPadding(dp(22), dp(24), dp(22), dp(18))
        }
        card.addView(Ui.iconView(s, "shield", 52, Color.parseColor("#2FE58A")))
        card.addView(text("Nafs Guard Security Alert", 19f, "#2FE58A", true))
        card.addView(text(host, 13f, "#8AA497"))
        card.addView(text("সতর্কতা! আপনি একটি লিংকে প্রবেশ করতে যাচ্ছেন। এটি আপনার নিরাপত্তার জন্য ঝুঁকিপূর্ণ হতে পারে।", 15f, "#E4EFE8"))
        card.addView(text("প্রবেশ করলে যেকোনো ঝুঁকি বা ক্ষতির সম্পূর্ণ দায়ভার আপনার নিজের।", 14f, "#FFC857").apply {
            background = bg("#2A2812", 12); setPadding(dp(12), dp(10), dp(12), dp(10))
        })
        card.addView(text("আপনি কি এগিয়ে যেতে চান?", 15f, "#E4EFE8", true))
        fun button(t: String, fill: String, color: String, line: String?, onClick: () -> Unit) =
            text(t, 16f, color, true).apply {
                background = bg(fill, 14, line); setPadding(dp(12), dp(12), dp(12), dp(12))
                setOnClickListener { close(s); onClick() }
                card.addView(this, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
            }
        button("ফিরে যান", "#2FE58A", "#04281C", null) { s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK) }
        button("তবুও প্রবেশ করুন", "#0F231A", "#E4EFE8", "#35594A") { allow(host) }

        val screen = LinearLayout(s).apply {
            gravity = Gravity.CENTER; setBackgroundColor(Color.parseColor("#E6000000"))
            setPadding(dp(24), dp(24), dp(24), dp(24)); addView(card, LinearLayout.LayoutParams(-1, -2))
        }
        try {
            (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(screen, WindowManager.LayoutParams(-1, -1,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT))
            popup = screen
        } catch (e: Exception) {}
    }
}
