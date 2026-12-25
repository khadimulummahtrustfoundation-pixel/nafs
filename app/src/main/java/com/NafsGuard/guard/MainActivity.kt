package com.NafsGuard.guard

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

class MainActivity : Activity() {

    private val REQ_VPN = 77

    private val admin get() = ComponentName(this, AdminReceiver::class.java)
    private val dpm get() = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.bars(this)
        tab = getSharedPreferences("ui", Context.MODE_PRIVATE).getInt("lastTab", 0).coerceIn(0, 5)
        handleIntent(intent)
        // আগের বার ভেতরের কোনো পেজ খোলা রেখে বের হলে সরাসরি সেখানে যাওয়া
        if (savedInstanceState == null && Prefs.loggedIn(this) && Session.unlocked) LastPage.reopen(this)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        // নোটিফিকেশন থেকে ক্লিক করে আসলে নোটিশ ডায়ালগ ওপেন করা
        if (intent?.action == "OPEN_NOTICES" || intent?.getStringExtra("open_page") == "notices") {
            // একটু দেরি করে ডায়ালগ ওপেন করা যাতে UI লোড হতে সমস্যা না হয়
            Handler(Looper.getMainLooper()).postDelayed({
                showNoticesDialog()
            }, 300)
        }
    }

    override fun onStart() {
        super.onStart()
        Session.started++
    }

    override fun onResume() {
        super.onResume()
        Session.keep = false
        Update.onFound = Runnable { runOnUiThread { Update.showIfNeeded(this) } }
        Access.enforceExpiry(this)       // মেয়াদ শেষ হলে সব বন্ধ করে Pending পেজে পাঠাবে
        UpdateCheck.checkOnOpen(this)
        if (!Prefs.loggedIn(this) || !Session.unlocked) { goLogin(); return }
        expiryTick.removeCallbacksAndMessages(null)
        expiryTick.postDelayed(expiryRun, 1000)
        build()
        recheck()
        ensureSafe()
        Watchdog.start(this)
        if (!BuildConfig.PLAY && Prefs.locked(this)) Owner.applyLock(this)
        askBattery()
        try { Reminders.scheduleAll(this) } catch (e: Throwable) {}   // নামাজ/পানির অ্যালার্ম ঠিকঠাক বসানো আছে কিনা নিশ্চিত করা
        Update.showIfNeeded(this)
    }

    // অ্যাপ খোলা থাকা অবস্থায় মেয়াদ শেষ হলেও সাথে সাথে বন্ধ হবে (ইন্টারনেট লাগে না)
    private val expiryTick = Handler(Looper.getMainLooper())
    private val expiryRun = object : Runnable {
        override fun run() {
            if (isFinishing) return
            if (Access.enforceExpiry(this@MainActivity)) { goLogin(); return }
            expiryTick.postDelayed(this, 1000)
        }
    }

    override fun onStop() {
        expiryTick.removeCallbacksAndMessages(null)
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0) Session.unlocked = false
        Remote.onChange = null
        Update.onFound = null
    }

    private fun goLogin() {
        startActivity(Intent(this, LoginActivity::class.java)); finish()
    }

    private fun openExternal(i: Intent) {
        Session.keep = true
        try { startActivity(i) } catch (e: Exception) { Session.keep = false }
    }

    private fun stopEverything() {
        Prefs.logout(this)
        Prefs.setSafePro(this, false)
        try { DnsVpnService.stop(this) } catch (e: Exception) {}
        Session.unlocked = false
    }

    private fun recheck() {
        Remote.onChange = Runnable {
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                if (!Prefs.loggedIn(this)) goLogin()
                else if (Session.unlocked) build()
            }
        }
    }

    private var battDialogShown = false
    private fun askBattery() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isIgnoringBatteryOptimizations(packageName) || battDialogShown || isFinishing) return
        val now = System.currentTimeMillis()
        if (now - Prefs.battAskedAt(this) < 6L * 3600 * 1000) return
        battDialogShown = true
        Prefs.setBattAskedAt(this, now)
        AlertDialog.Builder(this)
            .setTitle(Lang.t(this, "সবসময় চালু রাখার অনুমতি"))
            .setMessage(Lang.t(this, "ফোন ব্যাকগ্রাউন্ডে NafsGuard বন্ধ করে দিলে সুরক্ষা থেমে যায়। পরের পর্দায় \"Allow\" চাপলে ব্যাটারি সেভার আর NafsGuard-কে বন্ধ করবে না।"))
            .setPositiveButton(Lang.t(this, "চালু করুন")) { _, _ ->
                openExternal(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(Uri.parse("package:$packageName")))
            }
            .setNegativeButton(Lang.t(this, "পরে"), null)
            .show()
    }

    private fun openAutoStart() {
        val list = listOf(
            "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
            "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
            "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
            "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
            "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            "com.transsion.phonemaster" to "com.cyin.himgr.autostart.AutoStartActivity",
            "com.samsung.android.lool" to "com.samsung.android.sm.ui.battery.BatteryActivity"
        )
        for ((pk, cl) in list) {
            val i = Intent().setComponent(ComponentName(pk, cl))
            if (packageManager.resolveActivity(i, 0) != null) {
                Session.keep = true
                try { startActivity(i); return } catch (e: Exception) { Session.keep = false }
            }
        }
        openExternal(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:$packageName")))
        toast("এখানে \"Battery\" বা \"Autostart\" খুঁজে সবসময় চালু / Unrestricted করুন")
    }

    private fun ensureSafe() {
        // আগে সেইফ সার্চ ও সেইফ সার্চ Pro আলাদা ছিল; এখন একটাই, তাই একটা চালু থাকলে দুটোই চালু করে মিলিয়ে দেওয়া
        if (Prefs.safe(this) != Prefs.forceSafe(this)) Prefs.setSafePro(this, Prefs.safePro(this))
        if (Prefs.needVpn(this) && !DnsVpnService.active && VpnService.prepare(this) == null) {
            try { DnsVpnService.start(this) } catch (e: Exception) {}
            refreshLater()
        }
    }

    private fun refreshLater() {
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isFinishing && Session.unlocked) build()
        }, 800)
    }

    private fun a11yOn(): Boolean {
        val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return s.contains("$packageName/${GuardService::class.java.name}", true) ||
            s.contains("$packageName/.GuardService", true)
    }

    private var pendingLink = false
    private var pendingVpn: (() -> Unit)? = null

    /** VPN অনুমতি নিয়ে (দরকার হলে) সেটিং চালু করা */
    private fun withVpn(apply: () -> Unit) {
        if (VpnService.prepare(this) == null) {
            apply()
            try { DnsVpnService.start(this) } catch (e: Exception) {}
            build()
            refreshLater()
            return
        }
        pendingLink = false
        pendingVpn = apply
        enableSafe()
    }

    private fun stopVpnIfUnused() {
        if (!Prefs.needVpn(this)) { try { DnsVpnService.stop(this) } catch (e: Exception) {} }
    }

    private fun enableLinkBlock() {
        // VPN অনুমতি আগে থেকেই থাকলে (যেমন সেইফ সার্চ চালু) সরাসরি চালু করে সাথে সাথে স্ক্রিন আপডেট
        if (VpnService.prepare(this) == null) {
            pendingLink = false
            Prefs.setLinkBlock(this, true)
            try { DnsVpnService.start(this) } catch (e: Exception) {}
            build()
            refreshLater()
            return
        }
        pendingVpn = null
        pendingLink = true
        enableSafe()
    }

    private fun enableSafe() {
        val i = VpnService.prepare(this)
        if (i != null) {
            Session.keep = true
            try { startActivityForResult(i, REQ_VPN) }
            catch (e: Exception) { Session.keep = false; toast("VPN চালু করা যাচ্ছে না") }
        } else startSafe()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VPN) {
            if (resultCode == RESULT_OK) startSafe()
            else { pendingLink = false; pendingVpn = null; toast("VPN অনুমতি না দিলে এটা চালু হবে না") }
        }
    }

    private fun startSafe() {
        val extra = pendingVpn
        pendingVpn = null
        if (extra != null) extra()
        else if (pendingLink) { pendingLink = false; Prefs.setLinkBlock(this, true) } else Prefs.setSafePro(this, true)
        DnsVpnService.start(this)
        build()
        refreshLater()
    }

    private fun fmtDate(t: Long): String {
        val f = java.text.SimpleDateFormat("d MMM yyyy, hh:mm a", java.util.Locale.ENGLISH)
        f.timeZone = java.util.TimeZone.getTimeZone("Asia/Dhaka")
        return f.format(java.util.Date(t))
    }

    private fun startLockFlow() {
        val c: Context = this
        if (!a11yOn() || !dpm.isAdminActive(admin)) {
            toast("আগে গার্ড ও অ্যাডমিন চালু করুন"); return
        }
        val pmx = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pmx.isIgnoringBatteryOptimizations(packageName)) {
            toast("আগে ব্যাটারি সেভার থেকে NafsGuard বাদ দিন"); return
        }
        if (Prefs.expiryAt(c) <= Prefs.now(c)) {
            toast("অ্যাডমিন এখনো মেয়াদ নির্ধারণ করেননি বা মেয়াদ শেষ"); return
        }
        val release = if (BuildConfig.PLAY) "In an emergency, an admin can unlock it for you."
            else "Only an admin can unlock it before then."
        NafsDialog.show(this, "lock", "Confirm Lock", "Locked until ${fmtDate(Prefs.expiryAt(c))}",
            listOf(
                "You can't turn it off yourself" to "Nafs Guard stays on until the lock period ends.",
                if (BuildConfig.PLAY) "Uninstall warning" to "A warning screen appears if you try to turn off or uninstall the app."
                else "Uninstall protection" to "The app cannot be turned off or uninstalled during the lock.",
                "Emergency unlock" to release
            ),
            "Do you agree to lock Nafs Guard?", "Lock Now", "Cancel") {
            Prefs.startLock(c); if (!BuildConfig.PLAY) Owner.applyLock(c); Watchdog.start(c)
            tab = 3; saveTab(); build()
            Countdown.showStarted(this, Prefs.lockUntil(c))
        }
    }

    private var taps = 0
    private var tab = 0
    private fun saveTab() { getSharedPreferences("ui", Context.MODE_PRIVATE).edit().putInt("lastTab", tab).apply() }
    private val GUARD_HOWTO = "গার্ড চালু করার নিয়ম:\n" +
        "১. উপরের গার্ড সুইচে চাপুন, ফোনের Accessibility পেজ খুলবে (না খুললে Settings → Accessibility)।\n" +
        "২. Downloaded apps বা Installed apps চাপুন।\n" +
        "৩. NafsGuard চাপুন।\n" +
        "৪. সুইচ চালু করে Allow / OK চাপুন।\n" +
        "৫. সুইচ ধূসর থাকলে: Settings → Apps → NafsGuard → উপরে ডানে ⋮ → Allow restricted settings চাপুন, তারপর আবার ২ থেকে ৪ করুন।"

    private fun bn(n: Int) = n.toString().map { "০১২৩৪৫৬৭৮৯"[it - '0'] }.joinToString("")
    private var mainScroll: ScrollView? = null

    private var subPage = -1          // ব্লক ট্যাবের খোলা পেইজ (-1 = তালিকা)
    private var nextY: Int? = null
    private var listY = 0

    private fun openSub(i: Int) { listY = mainScroll?.scrollY ?: 0; subPage = i; nextY = 0; build() }
    private fun closeSub() { subPage = -1; nextY = listY; build() }
    private fun goHome() { tab = 0; subPage = -1; saveTab(); nextY = 0; build() }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (tab == 1 && subPage >= 0) closeSub() else if (tab != 0) goHome() else @Suppress("DEPRECATION") super.onBackPressed()
    }

    private fun build() {
        val c: Context = this
        val locked = Prefs.locked(c)
        val adminOn = dpm.isAdminActive(admin)
        val a11y = a11yOn()
        val battOk = (getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)
        val vpnUp = DnsVpnService.active
        val safe = Prefs.safePro(c) && vpnUp
        val wordOn = Prefs.wordGuard(c)
        val allOk = a11y && adminOn && battOk && vpnUp

        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val p = Ui.dp(c, 16); setPadding(p, Ui.dp(c, 24), p, p)
        }

        // লোগো, প্রোফাইল, নোটিফিকেশন ও স্ট্যাটাস শুধু সুরক্ষা ট্যাবে
        if (tab == 0) {
            // উপরের সারি: ভাষা (মাঝে), ডানে প্রোফাইল ও নোটিফিকেশন আইকন
            root.addView(LinearLayout(c).apply {
                gravity = android.view.Gravity.CENTER_VERTICAL
                addView(Ui.languageSelector(c) { build() }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(ProfilePhoto.view(c, 42).apply {
                    contentDescription = if (Prefs.language(c) == "en") "Profile" else "প্রোফাইল"
                    setOnClickListener { startActivity(Intent(c, ProfileActivity::class.java)) }
                })
                addView(android.widget.ImageView(c).apply {
                    setImageResource(R.drawable.ic_bell)
                    setColorFilter(Ui.NEON)
                    scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
                    val ip = Ui.dp(c, 10); setPadding(ip, ip, ip, ip)
                    contentDescription = Lang.t(c, "বার্তা ও নোটিশ")
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE)
                    }
                    layoutParams = LinearLayout.LayoutParams(Ui.dp(c, 42), Ui.dp(c, 42)).apply { marginStart = Ui.dp(c, 8) }
                    setOnClickListener { showNoticesDialog() }
                })
            })
            root.addView(Ui.heroLogo(c, 96))
            root.addView(Ui.dtext(c, "NafsGuard", 24f, true, Ui.NEON).apply {
                gravity = android.view.Gravity.CENTER
                setOnClickListener { if (++taps >= 5) { taps = 0; Diag.show = !Diag.show; build() } }
            })
            root.addView(Ui.statusPill(c, allOk, if (allOk) "আপনি সুরক্ষিত আছেন" else "সুরক্ষা সম্পূর্ণ হয়নি"))
            root.addView(Ui.progressBar(c, listOf(a11y, adminOn, battOk, vpnUp)))
            root.addView(Ui.dtext(c,
                "স্বাগতম, ${Prefs.name(c)}\n" + if (allOk) "নিরাপদ ও পরিচ্ছন্ন অনলাইন অভিজ্ঞতা উপভোগ করুন。" else "নিচের সুইচগুলো চালু করুন।",
                14f, false, Ui.TXT2).apply { gravity = android.view.Gravity.CENTER })


            // ফিচারগুলো ট্যাবে ভাগ করা
        }

        val tabNames = listOf("সুরক্ষা", "ব্লক", "হিসাব", "লক", "আরও", "ইবাদত")
        val tabIcons = listOf("shield", "block", "calc", "lock", "sparkle", "mosque")
        val pages = List(tabNames.size) { LinearLayout(c).apply { orientation = LinearLayout.VERTICAL } }
        // ৬টি ট্যাব দুই সারিতে: উপরে ৩টি, নিচে ৩টি
        fun tabBox(top: Int) = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            val tp = Ui.dp(c, 4); setPadding(tp, tp, tp, tp)
            background = GradientDrawable().apply {
                setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE); cornerRadius = Ui.dp(c, 18).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = Ui.dp(c, top) }
        }
        val tabBoxes = listOf(tabBox(16), tabBox(8))
        tabNames.forEachIndexed { i, n ->
            tabBoxes[i / 3].addView(Ui.tabItem(c, tabIcons[i], n, i == tab) {
                if (i == 2) startActivity(Intent(c, HisabActivity::class.java))
                else if (tab != i) { tab = i; saveTab(); nextY = 0; build() }
            })
        }
        if (tab == 0) tabBoxes.forEach { root.addView(it) }
        else root.addView(Ui.backBar(c) { goHome() })

        val setup = Ui.dcard(c)
        setup.addView(Ui.sectionHeader(c, "shield", "সুরক্ষা সেটআপ", "${bn(listOf(a11y, adminOn, battOk, safe, Prefs.vpnAlways(c)).count { it })} / ৫ চালু"))

        setup.addView(Ui.toggleRow(c, "shield", "গার্ড", "Reels, লিংক, স্ক্রিন ব্লার ও অন্যান্য সুরক্ষার ভিত্তি", a11y) {
            if (!a11y && BuildConfig.PLAY) Consent.accessibility(this) { openExternal(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } else if (!a11y) openExternal(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) else if (locked) toast("লক চালু থাকায় বন্ধ করা যাবে না")
            else openExternal(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        if (!a11y) setup.addView(Ui.note(c, GUARD_HOWTO))
        setup.addView(Ui.divider(c))

        // শব্দ ও সাইট ব্লক: গার্ড থেকে আলাদা সুইচ। গার্ড চালু করলে এটা নিজে থেকে চালু হয় না, ইউজার চাইলে অন করবে
        setup.addView(Ui.toggleRow(c, "block", "শব্দ ও সাইট ব্লক", "খারাপ শব্দ ও সাইট আটকায়", wordOn) {
            when {
                !wordOn -> { Prefs.setWordGuard(c, true); toast("শব্দ ও সাইট ব্লক চালু হলো" + (if (!a11yOn()) "। গার্ড চালু না থাকলে কাজ করবে না" else "")); build() }
                locked -> toast("লক চালু থাকায় শব্দ ও সাইট ব্লক বন্ধ করা যাবে না")
                else -> { Prefs.setWordGuard(c, false); toast("শব্দ ও সাইট ব্লক বন্ধ হলো"); build() }
            }
        })
        if (wordOn && !a11y) setup.addView(Ui.note(c, "এটা কাজ করতে ওপরের \"গার্ড\" চালু থাকতে হবে।", true))
        else if (!wordOn) setup.addView(Ui.note(c, "এটা শুরুতে বন্ধ থাকে। চাইলে সুইচ চালু করুন। চালু থাকলে ব্রাউজার ও অ্যাপে খারাপ শব্দ বা সাইট এলে পেছনে পাঠিয়ে দেবে।"))
        setup.addView(Ui.divider(c))

        setup.addView(Ui.toggleRow(c, "admin", "অ্যাডমিন অ্যাপ", "সহজে আনইন্সটল ঠেকায়", adminOn) {
            if (!adminOn) openExternal(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "আনইন্সটল ঠেকাতে NafsGuard-কে অ্যাডমিন হতে হবে।")
            }) else if (locked) toast("লক চালু থাকায় বন্ধ করা যাবে না")
            else { dpm.removeActiveAdmin(admin); toast("অ্যাডমিন বন্ধ হলো"); refreshLater() }
        })
        setup.addView(Ui.divider(c))

        setup.addView(Ui.toggleRow(c, "battery", "ব্যাটারি সেভার থেকে মুক্ত", "গার্ড যেন বন্ধ না হয়", battOk) {
            if (!battOk) openExternal(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                .setData(Uri.parse("package:$packageName"))) else toast("ব্যাটারি সেভার থেকে মুক্ত আছে")
        })
        setup.addView(Ui.divider(c))

        setup.addView(Ui.toggleRow(c, "search", "সেইফ সার্চ Pro", "অ্যাডাল্ট ওয়েবসাইট আটকায় + Google, YouTube, Bing, DuckDuckGo-তে সেইফ সার্চ", safe) {
            when {
                !safe -> {
                    pendingVpn = null; pendingLink = false
                    if (VpnService.prepare(c) == null) {
                        Prefs.setSafePro(c, true)
                        try { DnsVpnService.start(c) } catch (e: Exception) {}
                        build(); refreshLater()
                    } else enableSafe()
                }
                locked -> toast("লক চালু থাকায় সেইফ সার্চ Pro বন্ধ করা যাবে না")
                else -> { Prefs.setSafePro(c, false); if (!Prefs.needVpn(c)) DnsVpnService.stop(c); refreshLater() }
            }
        })
        if (!safe) setup.addView(Ui.note(c, "সুইচে চাপলে Android একবার VPN অনুমতি চাইবে, OK দিন। এটা শুধু নিরাপদ DNS-এর জন্য, আপনার ইন্টারনেট স্পিড বা ডেটা বদলায় না। চালু হওয়ার পর ব্রাউজার বা অ্যাপ একবার বন্ধ করে খুলুন।"))
        setup.addView(Ui.divider(c))

        val vpnAlwaysOn = Prefs.vpnAlways(c)
        setup.addView(Ui.toggleRow(c, "key", "VPN সবসময় চালু", "সেইফ সার্চ Pro কেউ বন্ধ করতে পারবে না", vpnAlwaysOn) {
            if (!vpnAlwaysOn) {
                if (!Prefs.safePro(c)) {
                    toast("আগে সেইফ সার্চ Pro চালু করুন")
                } else {
                    Prefs.setVpnAlways(c, true)
                    val ownerOk = Owner.setAlwaysOnVpn(c, true)
                    if (ownerOk) {
                        toast("VPN Always-on চালু হয়েছে")
                    } else {
                        try {
                            startActivity(android.content.Intent(android.provider.Settings.ACTION_VPN_SETTINGS))
                        } catch (e: Exception) {}
                        toast("NafsGuard-এর পাশে ⚙️ চেপে Always-on VPN চালু করুন")
                    }
                    refreshLater()
                }
            } else {
                if (Prefs.locked(c)) {
                    toast("লক চালু থাকায় বন্ধ করা যাবে না")
                } else {
                    Prefs.setVpnAlways(c, false)
                    Owner.setAlwaysOnVpn(c, false)
                    toast("VPN Always-on বন্ধ করা হয়েছে")
                    refreshLater()
                }
            }
        })
        if (!vpnAlwaysOn) setup.addView(Ui.note(c, "চালু করলে সেইফ সার্চ Pro VPN বন্ধ হয়ে গেলে নিজে থেকে আবার চালু হবে। সাধারণ ফোনে একবার Settings → VPN → NafsGuard → Always-on VPN অন করতে হবে।"))
        pages[0].addView(setup)

        val verName = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
        pages[0].addView(Ui.dtext(c, "অ্যাপ সংস্করণ: $verName (কোড ${Update.currentCode(c)})", 12f, false, Ui.TXT3).apply { gravity = android.view.Gravity.CENTER })

        val fbOn = Prefs.fbReel(c)
        val igOn = Prefs.igReel(c)
        val ytOn = Prefs.ytShorts(c)
        val rc = Ui.dcard(c)
        rc.addView(Ui.sectionHeader(c, "movie", "Reels ব্লক", "${bn(listOf(fbOn, igOn, ytOn).count { it })} / ৩ চালু"))
        rc.addView(Ui.toggleRow(c, "movie", "Facebook Reels ব্লক", "Reels খুললেই নিজে থেকে পেছনে যাবে", fbOn) {
            toggleReel(true, fbOn)
        })
        rc.addView(Ui.divider(c))
        rc.addView(Ui.toggleRow(c, "camera", "Instagram Reels ব্লক", "Reels খুললেই নিজে থেকে পেছনে যাবে", igOn) {
            toggleReel(false, igOn)
        })
        rc.addView(Ui.divider(c))
        rc.addView(Ui.toggleRow(c, "play", "YouTube Shorts ব্লক", "Shorts খুললেই নিজে থেকে পেছনে যাবে", ytOn) {
            toggleYt(ytOn)
        })
        if ((fbOn || igOn || ytOn) && !a11y) rc.addView(Ui.note(c, "Reels ব্লক কাজ করতে ওপরের \"গার্ড\" চালু থাকতে হবে।", true))
        rc.addView(Ui.note(c, if (fbOn || igOn || ytOn) "লক চালু থাকলে চালু করা সুইচ বন্ধ করা যাবে না।" else "সুইচ চালু করলে Facebook/Instagram-এ Reels আর YouTube-এ Shorts খুললেই NafsGuard পেছনে পাঠিয়ে দেবে।"))
        pages[1].addView(rc)

        val mOn = Prefs.media(c)
        val mc = Ui.dcard(c)
        mc.addView(Ui.sectionHeader(c, "image", "ছবি ও ভিডিও সার্চ"))
        mc.addView(Ui.toggleRow(c, "image", "ছবি ও ভিডিও সার্চ বন্ধ", "ব্রাউজারে ছবি/ভিডিও সার্চ করলে পেছনে যাবে", mOn) {
            toggleMedia(mOn)
        })
        if (mOn && !a11y) mc.addView(Ui.note(c, "এটা কাজ করতে ওপরের \"গার্ড\" চালু থাকতে হবে।", true))
        mc.addView(Ui.note(c, if (mOn) "লক চালু থাকলে চালু করা সুইচ বন্ধ করা যাবে না।" else "চালু করলে Chrome, Firefox ইত্যাদি ব্রাউজারে Google/Bing/DuckDuckGo এর Images ও Videos সার্চ খুলবে না।"))
        pages[1].addView(mc)

        val lOn = Prefs.linkBlock(c)
        val lc = Ui.dcard(c)
        lc.addView(Ui.sectionHeader(c, "link", "লিংক ব্লক"))
        lc.addView(Ui.toggleRow(c, "link", "Terabox / Telegram / WhatsApp / MEGA লিংক বন্ধ", "এই লিংকে ক্লিক, কপি বা খোলা যাবে না", lOn) {
            toggleLink(lOn)
        })
        if (lOn && !a11y) lc.addView(Ui.note(c, "ক্লিক ও কপি ব্লক কাজ করতে ওপরের \"গার্ড\" চালু থাকতে হবে।", true))
        lc.addView(Ui.note(c, if (lOn) "লক চালু থাকলে চালু করা সুইচ বন্ধ করা যাবে না।" else "চালু করলে এই সাইটগুলোর লিংক ব্রাউজারে খুলবে না, ক্লিক করলে ব্লক হবে, আর কপি বা পেস্ট করা যাবে না। এটা শুধু আপনার ফোনেই চালু হবে।"))
        pages[1].addView(lc)

        // নিজের ব্লক ডোমেইন
        val domOn = Prefs.domainOn(c)
        val domains = Prefs.domains(c).sorted()
        val dm = Ui.dcard(c)
        dm.addView(Ui.sectionHeader(c, "block", "নিজের ব্লক ডোমেইন", "${bn(domains.size)}টি"))
        dm.addView(Ui.toggleRow(c, "block", "ডোমেইন ব্লক", "যেকোনো ব্রাউজার ও অ্যাপে সাইট আটকায়", domOn) {
            when {
                !domOn -> withVpn { Prefs.setDomainOn(c, true) }
                locked -> toast("লক চালু থাকায় ডোমেইন ব্লক বন্ধ করা যাবে না")
                else -> { Prefs.setDomainOn(c, false); stopVpnIfUnused(); build() }
            }
        })
        val domInput = Ui.dedit(c, "যেমন: tiktok.com").apply {
            isSingleLine = true
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        dm.addView(domInput)
        dm.addView(Ui.iconButton(c, "add", "ডোমেইন ব্লক করুন") {
            val d = DomainBlock.normalize(domInput.text.toString())
            if (d == null) { toast("সঠিক ডোমেইন দিন, যেমন tiktok.com"); return@iconButton }
            withVpn { Prefs.addDomain(c, d); Prefs.setDomainOn(c, true) }
        })
        for ((idx, d) in domains.withIndex()) {
            if (idx > 0) dm.addView(Ui.divider(c))
            dm.addView(Ui.wordRow(c, Ui.tile(c, "block", 34), d, !locked) { Prefs.removeDomain(c, d); stopVpnIfUnused(); build() })
        }
        if (locked) dm.addView(Ui.note(c, "লক চালু থাকায় ডোমেইন মুছা যাবে না (যোগ করা যাবে)।"))
        pages[1].addView(Blacklist.card(this, locked) { build() })

        val bOn = Prefs.imgBlurFeature(c)
        val bc = mc
        bc.addView(Ui.divider(c))
        bc.addView(Ui.toggleRow(c, "image", "সব অ্যাপে পুরো স্ক্রিন ব্লার", "⏻ বাটনে চাপলে পুরো স্ক্রিন ঘোলা হবে", bOn) {
            Prefs.setImgBlurFeature(c, !bOn)
            toast(if (!bOn) "স্ক্রিন ব্লার বাটন চালু হলো" + (if (!a11yOn()) "। গার্ড চালু না থাকলে কাজ করবে না" else "") else "স্ক্রিন ব্লার বাটন বন্ধ হলো")
            build()
        })
        if (bOn && !a11y) bc.addView(Ui.note(c, "এটা কাজ করতে ওপরের \"গার্ড\" চালু থাকতে হবে।", true))
        bc.addView(Ui.note(c, "চালু করলে সব অ্যাপের স্ক্রিনে একটা ভাসমান ⏻ (পাওয়ার) বাটন আসবে, শুরুতে বন্ধ। প্রথমবার চাপলে গ্লাসি ব্লার চালু হবে এবং আড়াআড়ি ভলিউম ট্রে আসবে (ডানে ঘন, বামে হালকা)। এরপর চাপলে শুধু চালু/বন্ধ হবে। ঘনত্ব বদলাতে বাটন জোরে চেপে ধরুন। বাটন টেনে সরানো যাবে। Android 12+ ফোনে আসল ব্লার, পুরনো ফোনে ঘোলা কাঁচের পর্দা।"))

        val kc = Ui.dcard(c)
        kc.addView(Ui.sectionHeader(c, "refresh", "সবসময় চালু রাখুন"))
        kc.addView(Ui.note(c, "ফোন ব্যাকগ্রাউন্ডে অ্যাপ বন্ধ করে দিলে সুরক্ষা থেমে যায়। নিচের সেটিংগুলো একবার করে দিন।"))
        kc.addView(Ui.iconButton(c, "arrow_forward", "১. অটো-স্টার্ট / ব্যাকগ্রাউন্ড অনুমতি দিন", true) { openAutoStart() })
        kc.addView(Ui.note(c, "২. Recent apps এ NafsGuard এর কার্ড চেপে ধরে \"Lock\" বা পিন করুন, যাতে \"সব বন্ধ করুন\" চাপলে অ্যাপ বন্ধ না হয়।"))
        pages[0].addView(kc)

        val dc = Ui.dcard(c)
        dc.addView(Ui.sectionHeader(c, "build", "পাহারার স্ট্যাটাস (শুধু পরীক্ষার জন্য)"))
        val nowT = System.currentTimeMillis()
        fun ago(t: Long) = if (t == 0L) "কখনো না" else "${(nowT - t) / 1000} সেকেন্ড আগে"
        val lines = listOf(
            "সার্ভিস সর্বশেষ চলেছে: ${ago(Diag.loopAt)}",
            "শেষ দেখা অ্যাপ: ${if (Diag.pkg.isEmpty()) "-" else Diag.pkg} (পাহারা চলছে: ${if (Diag.watched) "হ্যাঁ" else "না"})",
            "পেজের লেখা: ${Diag.textNodes} অংশ, ${Diag.textChars} অক্ষর, খারাপ শব্দ ${Diag.textBad} টি (${ago(Diag.textAt)})",
            "স্ক্রিন-তথ্য না পাওয়া: ${Diag.rootNull} বার",
            "Reels পাহারা: ${if (Diag.reelPkg.isEmpty()) "-" else Diag.reelPkg}, সংকেত: ${Diag.reelHit} (${ago(Diag.reelAt)})",
            "সর্বশেষ ব্লক: ${Diag.lastBlock} (${ago(Diag.lastBlockAt)})",
            "ইনবক্স/চ্যাট: ${Diag.chatMode}",
            "স্ক্রিন ব্লার: ${Diag.imgInfo}",
            "পোস্ট লুকানো: ${if (Diag.hideNote.isEmpty()) "-" else Diag.hideNote}",
            "Lite ভিডিও: ${Diag.liteVideo} (${ago(Diag.liteVideoAt)})",
            "Lite লেখা: ${Diag.liteOcr} (${ago(Diag.liteOcrAt)}) ${Diag.liteErr}",
            "স্ক্রিনের ক্লাস: ${if (Diag.reelWin.isEmpty()) "-" else Diag.reelWin}",
            "স্ক্রিনের নমুনা: ${if (Diag.reelDump.isEmpty()) "-" else Diag.reelDump}"
        )
        for (l in lines) dc.addView(Ui.dtext(c, l, 12.5f, false, Ui.TXT2))
        dc.addView(Ui.dlink(c, "স্ট্যাটাস রিফ্রেশ") { build() })
        dc.addView(Ui.dlink(c, "এখনই ভার্সন চেক করুন") {
            Toast.makeText(c, "চেক হচ্ছে...", Toast.LENGTH_SHORT).show()
            UpdateCheck.forceNow(c) { msg ->
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    AlertDialog.Builder(c).setMessage(Lang.t(c, msg)).setPositiveButton(Lang.t(c, "ঠিক আছে"), null).show()
                    Update.showIfNeeded(this)
                }
            }
        })
        if (Diag.show) pages[0].addView(dc)

        val wc = Ui.dcard(c)
        wc.addView(Ui.sectionHeader(c, "edit", "নিজের ব্লক শব্দ", "${bn(Prefs.words(c).size)}টি"))
        if (!wordOn) wc.addView(Ui.note(c, "শব্দ কাজ করতে \"সুরক্ষা\" ট্যাবের \"শব্দ ও সাইট ব্লক\" সুইচ চালু করুন।", true))
        val input = Ui.dedit(c, "শব্দ লিখুন")
        wc.addView(input)
        wc.addView(Ui.iconButton(c, "add", "শব্দ যোগ করুন") {
            val w = input.text.toString().trim()
            if (w.length < 3) { toast("কমপক্ষে ৩ অক্ষর দিন (খুব ছোট শব্দ দিলে ভুলভাবে সাধারণ শব্দও ব্লক হয়ে যেতে পারে)"); return@iconButton }
            if (Guard.isCommonWord(w)) {
                toast("এটি খুবই সাধারণ একটি শব্দ, এটা যোগ করলে স্বাভাবিক লেখাও ব্লক হয়ে যাবে, তাই যোগ করা গেল না")
                return@iconButton
            }
            Prefs.addWord(c, w); build()
        })
        for ((idx, w) in Prefs.words(c).sorted().withIndex()) {
            if (idx > 0) wc.addView(Ui.divider(c))
            wc.addView(Ui.wordRow(c, Ui.tile(c, "block", 34), w, !locked) { Prefs.removeWord(c, w); build() })
        }
        if (locked) wc.addView(Ui.note(c, "লক চালু থাকায় শব্দ মুছা যাবে না (যোগ করা যাবে)।"))
        pages[1].addView(wc, 2)   // ক্রম: মিডিয়া, লিংক, শব্দ, ডোমেইন, ...
        pages[1].addView(dm, 3)
        pages[1].addView(ChatLock.card(this, locked, a11y) { build() }, 2)

        val pinCard = Pin.card(this) { build() }

        // নাম পরিবর্তন করে 'lc' এর পরিবর্তে 'mainLockCard' করা হয়েছে যাতে কনফ্লিক্ট না হয়
        val mainLockCard = Ui.dcard(c)
        mainLockCard.addView(Ui.sectionHeader(c, "lock", "মেইন লক"))
        mainLockCard.addView(Ui.toggleRow(c, "lock", "অ্যাপ ও আনইন্সটল লক", if (BuildConfig.PLAY) "গার্ড বন্ধ বা আনইনস্টল করতে গেলে সতর্ক পর্দা আসবে" else "মেয়াদ থাকা পর্যন্ত আনইন্সটল, গার্ড বন্ধ ও ফ্যাক্টরি রিসেট করা যাবে না", locked) {
            if (locked) ContactSheet.show(this, if (BuildConfig.PLAY) "মেয়াদ শেষে খুলবে; জরুরি প্রয়োজনে যোগাযোগ করুন" else "লক শুধু অ্যাডমিন খুলে দিতে পারবেন বা মেয়াদ শেষে খুলবে") else startLockFlow()
        })
        if (locked) {
            mainLockCard.addView(Countdown.view(c, Prefs.lockUntil(c), Prefs.lockStart(c)))
        } else {
            if (adminOn) mainLockCard.addView(Ui.dbutton(c, "অ্যাডমিন বন্ধ করুন (আনইন্সটলের জন্য)", true) {
                dpm.removeActiveAdmin(admin); Prefs.clearLock(c); build()
            })
        }
        pages[3].addView(mainLockCard)
        pages[3].addView(pinCard)

        // ঝলক ট্যাব: নামাজের সময়, কুরআন, পানি খাওয়ার রিমাইন্ডার
        pages[4].addView(Jholok.page(this) { build() })
        // ইবাদত ট্যাব: Practicing Muslim (দৈনিক ইসলামী জীবনযাপন ট্র্যাকার)
        pages[5].addView(PracticingMuslim.page(this))

        // ব্লক ট্যাব: তালিকায় শুধু সারি, চাপলে আলাদা পেইজ
        pages[1].addView(ScreenTime.card(this), 0)   // প্রথম সারি: স্ক্রিন টাইম
        val cards = (0 until pages[1].childCount).map { pages[1].getChildAt(it) as LinearLayout }
        val sub = if (tab == 1) cards.getOrNull(subPage) else null
        if (sub != null) {
            pages[1].removeView(sub)
            root.removeAllViews()
            root.addView(Ui.backBar(c) { closeSub() })
            root.addView(sub)
        } else {
            cards.forEachIndexed { i, card ->
                val head = card.getChildAt(0) as LinearLayout
                for (j in 1 until card.childCount) card.getChildAt(j).visibility = android.view.View.GONE
                head.addView(Ui.dtext(c, "›", 20f, true, Ui.TXT2), LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = Ui.dp(c, 10) })
                // সুরক্ষা পেইজের মতো রঙিন টাইল আইকন
                head.removeViewAt(0)
                head.addView(Ui.tile(c, head.tag as String), 0, LinearLayout.LayoutParams(Ui.dp(c, 42), Ui.dp(c, 42)))
                head.setPadding(0, 0, 0, 0)
                head.setOnClickListener { openSub(i) }
                card.setOnClickListener { openSub(i) }
            }
            root.addView(pages[tab])
        }

        // স্ক্রল অবস্থান ধরে রাখা: build() বারবার ডাকলেও পেজ উপরে চলে যাবে না
        val sv = mainScroll
        if (sv == null) {
            val ns = ScrollView(c).apply { background = Ui.bg(); addView(root) }
            mainScroll = ns
            setContentView(ns)
        } else {
            val y = nextY ?: sv.scrollY
            nextY = null
            sv.removeAllViews()
            sv.addView(root)
            sv.viewTreeObserver.addOnPreDrawListener(object : android.view.ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    sv.viewTreeObserver.removeOnPreDrawListener(this)
                    sv.scrollTo(0, y)
                    return true
                }
            })
            sv.post { sv.scrollTo(0, y) }
        }
    }

    // সেভ করা পুশ বার্তাগুলো (৭ দিনের মধ্যে) পুরো লেখাসহ দেখানো
    private fun showNoticesDialog() {
        if (isFinishing) return
        val c: Context = this
        val notices = Prefs.getNotices(c)
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val pd = Ui.dp(c, 18); setPadding(pd, pd, pd, pd)
            background = GradientDrawable().apply {
                setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE)
                cornerRadius = Ui.dp(c, 20).toFloat()
            }
        }
        box.addView(Ui.dtext(c, "বার্তা ও নোটিশ", 19f, true, Ui.NEON))
        box.addView(Ui.dtext(c, "বার্তা ৭ দিন পর নিজে থেকে মুছে যায়।", 12f, false, Ui.TXT2))

        val list = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        if (notices.isEmpty()) {
            list.addView(Ui.dtext(c, "এই মুহূর্তে কোনো বার্তা নেই।", 14f, false, Ui.TXT2))
        } else {
            for (n in notices) {
                val item = Ui.dcard(c)
                item.addView(Ui.dtext(c, n.title, 15f, true, Ui.NEON))
                item.addView(Ui.dtext(c, n.body, 14f).apply {
                    if (Push.findUrl(n.body) != null) linkifyBody(this) else setTextIsSelectable(true)
                })
                item.addView(Ui.dtext(c, fmtDate(n.timestamp), 11.5f, false, Ui.TXT3))
                list.addView(item)
            }
        }
        // তালিকা লম্বা হলে স্ক্রল করবে; বাটন সবসময় স্ক্রিনে থাকবে (উচ্চতা স্ক্রিনের ৬০%-এর বেশি হবে না)
        val maxH = (c.resources.displayMetrics.heightPixels * 0.6).toInt()
        val sv = object : ScrollView(c) {
            override fun onMeasure(w: Int, h: Int) =
                super.onMeasure(w, android.view.View.MeasureSpec.makeMeasureSpec(maxH, android.view.View.MeasureSpec.AT_MOST))
        }
        sv.addView(list)
        box.addView(sv)

        val dlg = Dialog(c)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.setContentView(box)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dlg.window?.setLayout((c.resources.displayMetrics.widthPixels * 0.92).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        box.addView(Ui.dbutton(c, "বন্ধ করুন", true) { dlg.dismiss() })
        dlg.show()
    }

    // বার্তার লেখায় লিংক থাকলে চাপলে ব্রাউজারে সাইট খুলবে
    private fun linkifyBody(tv: android.widget.TextView) {
        val str = tv.text.toString()
        val sp = android.text.SpannableString(str)
        for (m in Push.URL_RE.findAll(str)) {
            val raw = Push.trimUrl(m.value)
            val url = Push.withScheme(raw)
            if (!(url.startsWith("http://", true) || url.startsWith("https://", true))) continue
            sp.setSpan(object : android.text.style.ClickableSpan() {
                override fun onClick(widget: android.view.View) {
                    openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }, m.range.first, m.range.first + raw.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        tv.text = sp
        tv.movementMethod = android.text.method.LinkMovementMethod.getInstance()
        tv.setLinkTextColor(Ui.NEON)
    }

    private fun toggleReel(fb: Boolean, currentlyOn: Boolean) {
        val c = this
        val name = if (fb) "Facebook Reels" else "Instagram Reels"
        if (!currentlyOn) {
            if (fb) Prefs.setFbReel(c, true) else Prefs.setIgReel(c, true)
            toast("$name ব্লক চালু হয়েছে" + if (!a11yOn()) "। গার্ড চালু না থাকলে কাজ করবে না" else "")
            build(); return
        }
        if (Prefs.locked(this)) { toast("লক চালু থাকায় বন্ধ করা যাবে না"); return }
        if (fb) Prefs.setFbReel(c, false) else Prefs.setIgReel(c, false)
        toast("$name ব্লক বন্ধ হলো")
        build()
    }

    private fun toggleYt(currentlyOn: Boolean) {
        val c = this
        if (!currentlyOn) {
            Prefs.setYtShorts(c, true)
            toast("YouTube Shorts ব্লক চালু হয়েছে" + if (!a11yOn()) "। গার্ড চালু না থাকলে কাজ করবে না" else "")
            build(); return
        }
        if (Prefs.locked(this)) { toast("লক চালু থাকায় বন্ধ করা যাবে না"); return }
        Prefs.setYtShorts(c, false)
        toast("YouTube Shorts ব্লক বন্ধ হলো")
        build()
    }

    private fun toggleLink(currentlyOn: Boolean) {
        if (!currentlyOn) { enableLinkBlock(); return }
        if (Prefs.locked(this)) { toast("লক চালু থাকায় বন্ধ করা যাবে না"); return }
        Prefs.setLinkBlock(this, false)
        stopVpnIfUnused()
        toast("লিংক ব্লক বন্ধ হলো")
        build()
    }

    private fun toggleMedia(currentlyOn: Boolean) {
        val c = this
        if (!currentlyOn) {
            Prefs.setMedia(c, true)
            toast("ছবি ও ভিডিও সার্চ ব্লক চালু হয়েছে" + if (!a11yOn()) "। গার্ড চালু না থাকলে কাজ করবে না" else "")
            build(); return
        }
        if (Prefs.locked(this)) { toast("লক চালু থাকায় বন্ধ করা যাবে না"); return }
        Prefs.setMedia(c, false)
        toast("ছবি ও ভিডিও সার্চ ব্লক বন্ধ হলো")
        build()
    }

    private fun toast(s: String) = Toast.makeText(this, Lang.t(this, s), Toast.LENGTH_LONG).show()
}
