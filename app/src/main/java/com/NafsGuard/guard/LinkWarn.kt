package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/** ব্রাউজারে অচেনা সাইট খুললে সতর্কতা: "ফিরে যান" অথবা "তবুও এগিয়ে যান" */
object LinkWarn {
    // এই সাইট ও এদের সাবডোমেইনে সতর্কতা আসবে না। নতুন সাইট এখানে যোগ করুন
    private val trusted = listOf(
        // নিজেদের সাইট
        "tizaarahstocktrack.netlify.app", "nafsguardlite.netlify.app", "nafsguard.netlify.app",
        // সরকারি ও শিক্ষা
        "gov.bd", "mil.bd", "gov", "edu.bd", "ac.bd", "edu",
        // পরিচিত অফিশিয়াল সাইট
        "youtube.com", "youtu.be", "wikipedia.org", "facebook.com", "instagram.com", "messenger.com",
        "whatsapp.com", "microsoft.com", "live.com", "apple.com", "github.com", "linkedin.com",
        "bkash.com", "nagad.com.bd", "dutchbanglabank.com",
        "bdjobs.com", "indeed.com", "glassdoor.com", "chakri.com", "forms.gle", "forms.office.com"
    )
    // google.com-এর সব সাবডোমেইন নয় (sites.google.com-এ যে কেউ পেজ বানাতে পারে)
    private val trustedExact = setOf(
        "google.com", "www.google.com", "google.com.bd", "www.google.com.bd",
        "accounts.google.com", "myaccount.google.com", "mail.google.com", "play.google.com"
    )
    private val hostRe = Regex("^(?:[\\p{L}\\p{M}\\p{N}-]+\\.)+(?:\\p{L}[\\p{L}\\p{M}]+|xn--[a-z0-9-]+)$|^(?:\\d{1,3}\\.){3}\\d{1,3}$")

    private const val ALLOW_MS = 30 * 60_000L
    private val allowed = HashMap<String, Long>()   // "তবুও এগিয়ে যান" দেওয়া সাইট
    private var cameFromApp = false
    private var fromAppUntil = 0L
    private var backAt = 0L
    private var view: View? = null

    /** অ্যাড্রেস বারের লেখা থেকে হোস্ট; সার্চের কথা বা অন্য কিছু হলে null */
    private fun hostOf(bar: String): String? {
        var t = bar.trim().lowercase()
        if (t.isEmpty() || t.any { it.isWhitespace() }) return null
        if (t.contains("://")) {
            if (!t.startsWith("http://") && !t.startsWith("https://")) return null
            t = t.substringAfter("://")
        }
        val h = t.substringBefore('/').substringBefore('?').substringBefore('#')
            .substringAfterLast('@').substringBefore(':').trimEnd('.')
        return h.takeIf { hostRe.matches(it) }
    }

    private fun isTrusted(h: String) = h in trustedExact || trusted.any { h == it || h.endsWith(".$it") }

    /** প্রতিটা স্ক্রিন বদলে: NafsGuard থেকে ব্রাউজারে যাওয়া হলো কি না মনে রাখা */
    fun onWindow(c: Context, pkg: String, cls: String, isBrowser: Boolean) {
        val p = pkg.lowercase()
        if (pkg == c.packageName) {
            if (cls.startsWith("com.NafsGuard")) { cameFromApp = true; dismiss(c) }
            return
        }
        if (isBrowser || pkg == "android" || p.contains("systemui") || p.contains("inputmethod") ||
            p.contains("keyboard") || p.contains("intentresolver")) return
        cameFromApp = false
        fromAppUntil = 0L
        dismiss(c)
    }

    fun check(s: AccessibilityService, bar: String) {
        val host = hostOf(bar) ?: return
        val now = System.currentTimeMillis()
        if (cameFromApp) { cameFromApp = false; fromAppUntil = now + 6000 }
        if (now < fromAppUntil) allowed[host] = now + ALLOW_MS
        if (isTrusted(host) || (allowed[host] ?: 0L) > now) { dismiss(s); return }
        if (view != null || now - backAt < 1500) return
        show(s, host)
    }

    fun dismiss(c: Context) {
        val v = view ?: return
        view = null
        try { (c.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Exception) {}
    }

    private fun show(s: AccessibilityService, host: String) {
        val c: Context = s
        fun full(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = Ui.dp(c, top) }
        fun line(t: String, size: Float, bold: Boolean, color: Int) = Ui.dtext(c, t, size, bold, color).apply {
            gravity = Gravity.CENTER; setLineSpacing(0f, 1.2f)
        }
        val card = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(Ui.dp(c, 20), Ui.dp(c, 24), Ui.dp(c, 20), Ui.dp(c, 20))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#12392C"), Color.parseColor("#071A13"))).apply {
                cornerRadius = Ui.dp(c, 28).toFloat()
                setStroke(Ui.dp(c, 2), Ui.AMBER)
            }
            addView(Ui.tile(c, "shield", 70), LinearLayout.LayoutParams(Ui.dp(c, 70), Ui.dp(c, 70)))
            addView(line("⚠️ সতর্কতা", 25f, true, Ui.AMBER), full(10))
            addView(line("আপনি একটি অচেনা লিংকে প্রবেশ করছেন", 15.5f, true, Ui.TXT), full(4))
            addView(line(host, 13.5f, false, Ui.NEON), full(6))
            addView(line("এই লিংকে প্রবেশ করলে আপনার ক্ষতি হতে পারে। আপনার তথ্য, টাকা বা অ্যাকাউন্ট চুরি হতে পারে।", 15f, false, Ui.TXT).apply {
                setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#26FF4D4D")); cornerRadius = Ui.dp(c, 16).toFloat()
                    setStroke(Ui.dp(c, 1), Color.parseColor("#66FF4D4D"))
                }
            }, full(14))
            addView(line("তবুও প্রবেশ করলে, এর ফলে হওয়া যেকোনো ক্ষতির দায়ভার সম্পূর্ণ আপনার নিজের।", 13.5f, false, Ui.TXT2), full(12))
            addView(Ui.dbutton(c, "ফিরে যান") {
                dismiss(c)
                backAt = System.currentTimeMillis()
                s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }, full(16))
            addView(Ui.dbutton(c, "তবুও এগিয়ে যান", true) {
                allowed[host] = System.currentTimeMillis() + ALLOW_MS
                dismiss(c)
            }, full(8))
        }
        // পুরো পর্দা ঢাকা থাকে, বাটন না চাপা পর্যন্ত পেজে কিছু করা যাবে না
        val box = FrameLayout(c).apply {
            setBackgroundColor(Color.parseColor("#D9000000"))
            val m = Ui.dp(c, 18); setPadding(m, m, m, m)
            addView(ScrollView(c).apply { addView(card) }, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }
        val lp = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        )
        try {
            (c.getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(box, lp)
            view = box
        } catch (e: Exception) {}
    }
}
