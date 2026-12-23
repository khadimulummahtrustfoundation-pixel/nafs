package com.NafsGuard.guard

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.telecom.TelecomManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout

/** কল, মেসেজ, ব্যাংক, সোশ্যাল মিডিয়া ও ইমেইল অ্যাপ খোলার সময় নিরাপত্তা সতর্কতা। */
object SafetyCard {
    private val social = setOf("com.facebook.katana", "com.facebook.lite", "com.facebook.orca", "com.facebook.mlite",
        "com.instagram.android", "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thunderdog.challegram",
        "com.snapchat.android", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.twitter.android",
        "com.linkedin.android", "com.imo.android.imoim", "com.viber.voip", "com.discord", "com.reddit.frontpage",
        "com.tencent.mm", "jp.naver.line.android", "org.thoughtcrime.securesms", "com.instagram.barcelona")
    private val mail = setOf("com.google.android.gm", "com.google.android.gm.lite", "com.microsoft.office.outlook",
        "com.yahoo.mobile.client.android.mail", "ch.protonmail.android", "com.samsung.android.email.provider")
    // বিশ্বজুড়ে পরিচিত পেমেন্ট ও ওয়ালেট অ্যাপ (package-এর অংশ)
    private val pay = listOf("paypal", "transferwise", "revolut", "squareup.cash", "com.venmo", "walletnfcrel",
        "nbu.paisa", "phonepe", "one97.paytm", "alipay", "easypaisa", "jazzcash", "mpesa", "payoneer", "skrill",
        "binance", "westernunion", "remitly", "gcash", "stcpay", "zellepay", "monzo", "n26", "chase.sig", "wellsfargo")

    private var front = ""
    private val shownAt = HashMap<String, Long>()
    private var view: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private var hide: Runnable? = null

    private fun dialer(c: Context) = try {
        (c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).defaultDialerPackage
    } catch (e: Exception) { null }

    private fun sensitive(c: Context, pkg: String): Boolean {
        if (pkg in social || pkg in mail || Finance.isFinance(pkg) || pay.any { pkg.lowercase().contains(it) }) return true
        if (pkg == dialer(c) || pkg.endsWith(".incallui")) return true
        if (pkg == try { Telephony.Sms.getDefaultSmsPackage(c) } catch (e: Exception) { null }) return true
        val label = try {
            c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString().lowercase()
        } catch (e: Exception) { "" }
        return listOf("bank", "wallet", "ব্যাংক", "বিকাশ", "নগদ").any { label.contains(it) }
    }

    fun onWindow(c: Context, pkg: String) {
        val p = pkg.lowercase()
        if (pkg == c.packageName || pkg == "android" || p.contains("systemui") || p.contains("inputmethod") || p.contains("keyboard")) return
        if (pkg == front) return
        front = pkg
        dismiss(c)
        val now = System.currentTimeMillis()
        // একই অ্যাপে বারবার যাওয়া-আসায় ১ মিনিটের মধ্যে আবার দেখাবে না
        if (now - (shownAt[pkg] ?: 0L) < 60000 || !sensitive(c, pkg)) return
        shownAt[pkg] = now
        show(c, pkg == dialer(c) || p.endsWith(".incallui"))
    }

    fun dismiss(c: Context) {
        hide?.let { handler.removeCallbacks(it) }
        val v = view ?: return
        view = null
        try { (c.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Exception) {}
    }

    /** থিম অনুযায়ী কার্ড: আইকন, শিরোনাম, লেখা ও বাটন */
    fun themed(c: Context, icon: String, title: String, lines: List<String>, button: String, onClick: () -> Unit) =
        LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val p = Ui.dp(c, 22); setPadding(p, p, p, Ui.dp(c, 14))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#12392C"), Color.parseColor("#071A13"))).apply {
                cornerRadius = Ui.dp(c, 26).toFloat()
                setStroke(Ui.dp(c, 2), Ui.NEON)
            }
            addView(Ui.tile(c, icon, 62), LinearLayout.LayoutParams(Ui.dp(c, 62), Ui.dp(c, 62)))
            addView(Ui.dtext(c, title, 21f, true, Ui.NEON).apply { gravity = Gravity.CENTER })
            lines.forEach { addView(Ui.dtext(c, it, 14.5f, false, Ui.TXT).apply { gravity = Gravity.CENTER }) }
            addView(Ui.dbutton(c, button) { onClick() })
        }

    private fun show(c: Context, call: Boolean) {
        val card = themed(c, "shield", "সাবধান থাকুন", listOf(
            "OTP, PIN বা পাসওয়ার্ড কাউকে বলবেন না। ব্যাংক বা মোবাইল ব্যাংকিংয়ের লোক পরিচয় দিলেও না।",
            "অচেনা লিংকে প্রবেশ করবেন না।",
            "অসতর্ক হলে তথ্য ও টাকা চুরি বা অ্যাকাউন্ট হ্যাক হতে পারে।"
        ), "বুঝেছি") { dismiss(c) }
        // কার্ডের বাইরে স্পর্শ আটকায় না, যাতে কল ধরা বা অ্যাপ ব্যবহার বন্ধ না হয়
        val box = FrameLayout(c).apply { val m = Ui.dp(c, 22); setPadding(m, 0, m, 0); addView(card) }
        val lp = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (call) Gravity.TOP else Gravity.CENTER
            if (call) y = Ui.dp(c, 48)
        }
        try {
            (c.getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(box, lp)
            view = box
            hide = Runnable { dismiss(c) }.also { handler.postDelayed(it, 9000) }
        } catch (e: Exception) {}
    }
}
