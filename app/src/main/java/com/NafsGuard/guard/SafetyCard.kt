package com.NafsGuard.guard

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Telephony
import android.telecom.TelecomManager
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/** কল, মেসেজ, ব্যাংক, সোশ্যাল মিডিয়া, ইমেইল ও ব্রাউজার অ্যাপ খোলার সময় নিরাপত্তা সতর্কতা। */
object SafetyCard {
    private val social = setOf("com.facebook.katana", "com.facebook.lite", "com.facebook.orca", "com.facebook.mlite",
        "com.instagram.android", "com.instagram.lite", "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thunderdog.challegram",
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

    private fun dialer(c: Context) = try {
        (c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).defaultDialerPackage
    } catch (e: Exception) { null }

    /** যেকোনো ব্রাউজার: সাধারণ ওয়েব লিংক খুলতে পারে এমন অ্যাপ */
    private fun browser(c: Context, pkg: String): Boolean {
        val p = pkg.lowercase()
        if (listOf("browser", "chrome", "firefox", "fenix", "opera", "brave", "vivaldi", "duckduckgo", "phoenix", "ucmobile",
                "com.microsoft.emmx").any { p.contains(it) }) return true
        return try {
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)
            c.packageManager.queryIntentActivities(web, PackageManager.MATCH_ALL).any { it.activityInfo.packageName == pkg }
        } catch (e: Exception) { false }
    }

    private fun sensitive(c: Context, pkg: String): Boolean {
        if (browser(c, pkg)) return true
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
        // কার্ড খোলা থাকলে সেটাই থাকবে; শুধু বাটনে চাপলে যাবে
        if (view != null) return
        val now = System.currentTimeMillis()
        // একই অ্যাপে বারবার যাওয়া-আসায় ১ মিনিটের মধ্যে আবার দেখাবে না
        if (now - (shownAt[pkg] ?: 0L) < 60000 || !sensitive(c, pkg)) return
        shownAt[pkg] = now
        show(c, pkg == dialer(c) || p.endsWith(".incallui"))
    }

    fun dismiss(c: Context) {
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

    /** OTP, PIN, PASSWORD, LINK CLICK লাল ও মোটা অক্ষরে */
    private fun redWords(s: String) = SpannableString(s).apply {
        Regex("OTP|PIN|PASSWORD|LINK CLICK").findAll(s).forEach {
            val a = it.range.first; val b = it.range.last + 1
            setSpan(ForegroundColorSpan(Color.parseColor("#FF4D4D")), a, b, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), a, b, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(RelativeSizeSpan(1.12f), a, b, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun alertCard(c: Context, call: Boolean) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(Ui.dp(c, 20), Ui.dp(c, 26), Ui.dp(c, 20), Ui.dp(c, 20))
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#12392C"), Color.parseColor("#071A13"))).apply {
            cornerRadius = Ui.dp(c, 28).toFloat()
            setStroke(Ui.dp(c, 2), Ui.NEON)
        }
        fun full(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = Ui.dp(c, top) }
        fun line(s: String, size: Float, bold: Boolean, color: Int) = Ui.dtext(c, s, size, bold, color).apply {
            gravity = Gravity.CENTER
            text = redWords(text.toString())
            setLineSpacing(0f, 1.15f)
        }
        // লাল কথাগুলোর বাক্স
        fun warnBox(main: String, sub: String?) = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(c, 14), Ui.dp(c, 8), Ui.dp(c, 14), Ui.dp(c, 14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#26FF4D4D")); cornerRadius = Ui.dp(c, 18).toFloat()
                setStroke(Ui.dp(c, 1), Color.parseColor("#66FF4D4D"))
            }
            addView(line(main, 18f, true, Ui.TXT), full(4))
            if (sub != null) addView(line(sub, 14f, false, Ui.TXT2), full(4))
        }

        addView(Ui.tile(c, "shield", 74), LinearLayout.LayoutParams(Ui.dp(c, 74), Ui.dp(c, 74)))
        addView(line("Nafs Guard Alert", 12f, false, Color.parseColor("#9E9E9E")), full(6))
        addView(line("সাবধান থাকুন", 26f, true, Ui.NEON), full(4))
        addView(warnBox("আপনার OTP, PIN, PASSWORD কাউকে বলবেন না।", "ব্যাংক বা মোবাইল ব্যাংকিংয়ের লোক পরিচয় দিলেও না।"), full(14))
        addView(warnBox("অচেনা লিংকে LINK CLICK করবেন না।", null), full(10))
        // শুধু কল অ্যাপে
        if (call) addView(warnBox("অপরিচিত কেউ আপনার ফোন থেকে কাউকে কল দিতে চাইলে বিরত থাকুন।",
            "তবুও দিলে ফোনটি নিজের সামনে রাখুন। নাহলে OTP চুরি হতে পারে।"), full(10))
        addView(line("অসতর্ক হলে তথ্য ও টাকা চুরি বা অ্যাকাউন্ট হ্যাক হতে পারে।", 14.5f, false, Ui.AMBER), full(14))
        addView(Ui.dbutton(c, "বুঝেছি") { dismiss(c) }, full(16))
    }

    private fun show(c: Context, call: Boolean) {
        // ছোট স্ক্রিনেও যেন বাটন পর্যন্ত যাওয়া যায়, তাই স্ক্রল
        val scroll = ScrollView(c).apply { isVerticalScrollBarEnabled = false; addView(alertCard(c, call)) }
        // কার্ডের বাইরে স্পর্শ আটকায় না, যাতে কল ধরা বা অ্যাপ ব্যবহার বন্ধ না হয়
        val box = FrameLayout(c).apply { val m = Ui.dp(c, 14); setPadding(m, 0, m, 0); addView(scroll) }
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
        } catch (e: Exception) {}
    }
}
