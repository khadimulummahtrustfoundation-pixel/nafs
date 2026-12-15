package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.animation.ObjectAnimator
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** ধাপে ধাপে পারমিশন গাইডের সাধারণ অংশ */
object Guide {
    @Volatile var svc: AccessibilityService? = null
    private var banner: TextView? = null

    fun onServiceReady(s: AccessibilityService) { svc = s }

    /** গার্ড চালু থাকলে অন্য স্ক্রিনের উপরে কোথায় চাপতে হবে তা লিখে দেখানো */
    fun show(text: String) {
        val s = svc ?: return
        hide()
        try {
            val tv = TextView(s).apply {
                this.text = text; textSize = 16f; setTextColor(Color.WHITE)
                val p = Ui.dp(s, 14); setPadding(p, p, p, p)
                background = GradientDrawable().apply { setColor(Color.parseColor("#EE0B6B45")); cornerRadius = Ui.dp(s, 14).toFloat() }
            }
            val lp = WindowManager.LayoutParams(-1, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT)
            lp.gravity = Gravity.TOP
            (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(tv, lp)
            banner = tv
            tv.postDelayed({ if (banner === tv) hide() }, 25000)
        } catch (e: Exception) {}
    }

    fun hide() {
        val s = svc ?: return
        val b = banner ?: return
        try { (s.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(b) } catch (e: Exception) {}
        banner = null
    }

}

class GuideActivity : Activity() {
    private class Step(val title: String, val done: () -> Boolean, val path: List<String>, val open: () -> Unit)

    private val admin by lazy { ComponentName(this, AdminReceiver::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.bars(this)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 11)
    }

    override fun onStart() { super.onStart(); Session.started++ }
    override fun onStop() {
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0) Session.unlocked = false
    }

    override fun onResume() {
        super.onResume()
        Session.keep = false
        Guide.hide()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(7788)
        if (!Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        render()
    }

    private fun go(i: Intent) {
        Session.keep = true
        try { startActivity(i) } catch (e: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (x: Exception) { Session.keep = false }
        }
    }

    private fun vpn(apply: () -> Unit) {
        val i = VpnService.prepare(this)
        if (i != null) { Session.keep = true; Guide.show("এখন OK চাপুন"); startActivityForResult(i, 12); return }
        apply()
        try { DnsVpnService.start(this) } catch (e: Exception) {}
        render()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 12 && resultCode == RESULT_OK) steps().firstOrNull { !it.done() }?.open?.invoke()
    }

    private fun steps(): List<Step> {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return listOf(
            Step("অ্যাডমিন অ্যাপ চালু করুন", { dpm.isAdminActive(admin) }, listOf("নিচে স্ক্রল করুন", "Activate / Activate this device admin app")) {
                Guide.show("নিচে গিয়ে Activate বাটনে চাপুন")
                go(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin))
            },
            Step("ব্যাটারি সেভার থেকে মুক্ত করুন", { pm.isIgnoringBatteryOptimizations(packageName) }, listOf("পপআপে Allow চাপুন")) {
                Guide.show("Allow চাপুন")
                go(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            },
            Step("সেইফ সার্চ চালু করুন", { Prefs.forceSafe(this) }, listOf("VPN অনুমতি চাইলে OK চাপুন")) { vpn { Prefs.setForceSafe(this, true) } },
            Step("সেইফ সার্চ Pro চালু করুন", { Prefs.safe(this) }, listOf("VPN অনুমতি চাইলে OK চাপুন")) { vpn { Prefs.setSafe(this, true) } }
        )
    }

    private fun render() {
        val all = steps()
        val idx = all.indexOfFirst { !it.done() }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = Ui.dp(this@GuideActivity, 20); setPadding(p, p, p, p)
        }
        if (idx < 0) {
            root.addView(Ui.dtext(this, "সব ধাপ শেষ।", 20f, true, Ui.NEON))
            root.addView(Ui.dbutton(this, "মূল পেজে যান") { finish() })
        } else {
            val s = all[idx]
            root.addView(Ui.dtext(this, "ধাপ ${Ui.bn(idx + 1)} / ${Ui.bn(all.size)}", 14f, false, Ui.TXT2))
            root.addView(Ui.dtext(this, s.title, 22f, true, Ui.NEON))
            root.addView(Ui.dtext(this, "সেটিংসে গিয়ে পরপর এগুলো করুন:", 14f, false, Ui.TXT2))
            s.path.forEachIndexed { i, label -> root.addView(mockRow(i + 1, label)) }
            root.addView(Ui.dbutton(this, "নিয়ে চলুন") { s.open() })
            root.addView(Ui.dbutton(this, "পরে করব", true) { finish() })
        }
        setContentView(ScrollView(this).apply { background = Ui.bg(); fitsSystemWindows = true; addView(root) })
    }

    /** সেটিংসের সারির মতো ছবি; যেখানে চাপতে হবে সেটা জ্বলবে-নিভবে */
    private fun mockRow(n: Int, label: String) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val p = Ui.dp(this@GuideActivity, 14); setPadding(p, p, p, p)
        background = GradientDrawable().apply {
            setColor(Ui.CARD); setStroke(Ui.dp(this@GuideActivity, 1), Ui.NEON); cornerRadius = Ui.dp(this@GuideActivity, 12).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@GuideActivity, 8) }
        addView(Ui.dtext(this@GuideActivity, "${Ui.bn(n)}. $label", 15f, true), LinearLayout.LayoutParams(0, -2, 1f))
        val arrow = Ui.iconView(this@GuideActivity, "arrow_forward", 22, Ui.NEON)
        addView(arrow)
        ObjectAnimator.ofFloat(arrow, "alpha", 1f, 0.15f).apply {
            duration = 700; startDelay = n * 200L; repeatCount = ObjectAnimator.INFINITE; repeatMode = ObjectAnimator.REVERSE
        }.start()
    }
}
