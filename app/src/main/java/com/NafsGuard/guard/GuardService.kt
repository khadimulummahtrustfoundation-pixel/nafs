package com.NafsGuard.guard

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.graphics.drawable.GradientDrawable
import android.net.VpnService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class GuardService : AccessibilityService() {
    private var last = 0L
    private var lastToast = 0L
    private var lastNag = 0L
    private var lastBlock = 0L
    private var overlay: View? = null
    private var lastWinPkg = ""
    private var lastWinClass = ""
    private val handler = Handler(Looper.getMainLooper())
    private var lastReelScan = 0L
    private var lastReelBlock = 0L
    private var lastReelToast = 0L
    private var reelStreak = 0
    private val fbPkgs = setOf("com.facebook.katana", "com.facebook.lite")
    private val igPkgs = setOf("com.instagram.android", "com.instagram.lite")
    private val reelWords = listOf("reel", "রিল", "রীল")
    private val reelExact = setOf("reels", "reel", "রিলস", "রিল", "রীলস", "রীল")
    private val igReelIds = listOf("clips")
    private val inboxIds = listOf("direct_inbox", "inbox_refreshable", "row_inbox", "inbox_container",
        "direct_thread", "thread_list", "message_list", "row_thread")
    private val listClasses = listOf("recyclerview", "listview", "scrollview")
    private var weakHits = 0
    private var lastWeakAt = 0L
    private var ocrPkg = ""
    private var viewerSeen = 0
    private var warnBusy = false
    private val numRegex = Regex("^[0-9]+([.,][0-9])?[KM]?$")
    private val notPlayerLines = listOf("what's on your mind", "search", "friend request", "people you may know",
        "notifications", "marketplace", "chats", "messages", "your story", "create story", "send message",
        "reply", "type a message", "active now", "add friend", "confirm", "delete",
        "add to story")
    private var liteGraceUntil = 0L
    private var awaitTouch = false
    private var awaitSince = 0L
    private var lastRulesTry = 0L
    private fun awaiting(now: Long) = awaitTouch && now - awaitSince < 6000
    private val poll = object : Runnable {
        override fun run() {
            try { pollOnce() } catch (e: Exception) {}
            handler.postDelayed(this, 600)
        }
    }
    private val urlBars = mapOf(
        "com.android.chrome" to listOf("com.android.chrome:id/url_bar"),
        "com.brave.browser" to listOf("com.brave.browser:id/url_bar"),
        "com.microsoft.emmx" to listOf("com.microsoft.emmx:id/url_bar"),
        "com.opera.browser" to listOf("com.opera.browser:id/url_field"),
        "com.sec.android.app.sbrowser" to listOf("com.sec.android.app.sbrowser:id/location_bar_edit_text"),
        "org.mozilla.firefox" to listOf("org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "org.mozilla.firefox:id/url_bar_title"),
        "com.duckduckgo.mobile.android" to listOf("com.duckduckgo.mobile.android:id/omnibarTextInput")
    )
    private fun shouldScan(pkg: String): Boolean {
        if (pkg == packageName || pkg == "android") return false
        val p = pkg.lowercase()
        return !(p.contains("systemui") || p.contains("launcher") ||
            p.contains("inputmethod") || p.contains("keyboard"))
    }
    private val imgBlur by lazy { ImageBlur(this) }
    private val blurLoop = object : Runnable {
        override fun run() {
            // পুরো স্ক্রিন ব্লার: বাটন, স্লাইডার ও পর্দা ঠিক রাখা
            try { imgBlur.poll() } catch (e: Throwable) {}
            handler.postDelayed(this, 500L)
        }
    }
    private val scanLoop = object : Runnable {
        override fun run() {
            try { scanOnce() } catch (e: Exception) {}
            try { Access.enforceExpiry(this@GuardService) } catch (e: Throwable) {}
            try { vpnWatch() } catch (e: Exception) {}
            try { keepAliveTick() } catch (e: Throwable) {}
            val fp = Diag.pkg
            val fast = (fp in fbPkgs || fp in igPkgs) && reelEnabled(fp)
            handler.postDelayed(this, if (fast) 500L else 1500L)
        }
    }
    private val mediaWords = setOf("images", "image", "videos", "video", "short videos", "ছবি", "ছবিগুলো", "ভিডিও", "ভিডিওগুলো")
    private val siblingWords = setOf("all", "news", "web", "shopping", "maps", "সব", "খবর", "সংবাদ", "ওয়েব")
    private var lastMediaScan = 0L
    private var lastMediaBlock = 0L
    private var mediaStreak = 0
    private fun isBrowser(pkg: String): Boolean {
        if (pkg in urlBars) return true
        val p = pkg.lowercase()
        return listOf("browser", "chrome", "firefox", "fenix", "opera", "brave", "vivaldi", "duckduckgo", "phoenix", "ucmobile")
            .any { p.contains(it) }
    }
    private fun isMediaUrl(u0: String): Boolean {
        val u = u0.lowercase()
        if (u.contains("google.")) {
            if (u.contains("tbm=isch") || u.contains("tbm=vid") || u.contains("udm=2") || u.contains("udm=7") ||
                u.contains("udm=39") || u.contains("/imghp") || u.contains("images.google") || u.contains("google.com/images") ||
                u.contains("/videohp")) return true
        }
        if (u.contains("bing.com") && (u.contains("/images") || u.contains("/videos"))) return true
        if (u.contains("duckduckgo.com") && (u.contains("iax=images") || u.contains("iax=videos") ||
                u.contains("ia=images") || u.contains("ia=videos"))) return true
        if (u.contains("images.search.yahoo") || u.contains("video.search.yahoo")) return true
        if (u.contains("yandex.") && (u.contains("/images") || u.contains("/video"))) return true
        if (u.contains("search.brave.com") && (u.contains("/images") || u.contains("/videos"))) return true
        if (u.contains("startpage.com") && (u.contains("cat=pics") || u.contains("cat=video"))) return true
        return false
    }
    private fun mediaTabSelected(root: AccessibilityNodeInfo): Boolean {
        var tabSel = false
        var sibling = false
        val cnt = intArrayOf(0)
        fun walk(n: AccessibilityNodeInfo?, d: Int) {
            if (n == null || cnt[0] > 2500 || d > 70 || (tabSel && sibling)) return
            cnt[0]++
            val a = n.contentDescription?.toString()?.lowercase()?.trim() ?: ""
            val b = n.text?.toString()?.lowercase()?.trim() ?: ""
            for (l0 in listOf(a, b)) {
                if (l0.isEmpty() || l0.length > 40) continue
                val l = l0.removeSuffix(", selected").removeSuffix(" selected").trim()
                if (l in siblingWords) sibling = true
                if (l in mediaWords && (isSelectedNode(n) || l0.contains("selected") || l0.contains("current"))) tabSel = true
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
        }
        walk(root, 0)
        return tabSel && sibling
    }
    private fun clickedMediaTab(src: AccessibilityNodeInfo?): Boolean {
        var n: AccessibilityNodeInfo? = src
        var i = 0
        while (n != null && i < 4) {
            val a = n.contentDescription?.toString()?.lowercase()?.trim() ?: ""
            val b = n.text?.toString()?.lowercase()?.trim() ?: ""
            if (a in mediaWords || b in mediaWords) return true
            n = n.parent; i++
        }
        return false
    }
    private var lastBrowserPkg = ""
    private fun blockMedia(now: Long) {
        if (now - lastMediaBlock < 1500) return
        lastMediaBlock = now
        Diag.lastBlock = "media-search"; Diag.lastBlockAt = now
        var ok = false
        if (lastBrowserPkg.isNotEmpty()) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/"))
                    .setPackage(lastBrowserPkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                ok = true
            } catch (e: Exception) {}
        }
        if (!ok) performGlobalAction(GLOBAL_ACTION_BACK)
        toast("🚫 NafsGuard: ছবি ও ভিডিও সার্চ বন্ধ আছে")
    }
    private fun checkMedia(root: AccessibilityNodeInfo, pkg: String): Boolean {
        if (!Prefs.media(this) || !isBrowser(pkg)) return false
        val now = System.currentTimeMillis()
        if (now - lastMediaScan < 600) return false
        lastMediaScan = now
        if (mediaTabSelected(root)) { blockMedia(now); return true }
        return false
    }
    // ---------- Terabox / Telegram / WhatsApp লিংক ব্লক ----------
    @Volatile private var linkOnScreen = false
    private var lastLinkBlock = 0L
    private var lastLinkToast = 0L
    private val clipListener = android.content.ClipboardManager.OnPrimaryClipChangedListener {
        try { if (Prefs.loggedIn(this) && Prefs.linkBlock(this)) LinkBlock.guardClipboard(this, false) } catch (e: Throwable) {}
    }
    private fun blockLink() {
        val now = System.currentTimeMillis()
        if (now - lastLinkBlock < 1500) return
        lastLinkBlock = now
        Diag.lastBlock = "blocked-link"; Diag.lastBlockAt = now
        LinkBlock.guardClipboard(this, false)
        var ok = false
        if (lastBrowserPkg.isNotEmpty()) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/"))
                    .setPackage(lastBrowserPkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                ok = true
            } catch (e: Exception) {}
        }
        if (!ok) performGlobalAction(GLOBAL_ACTION_BACK)
        toast("🚫 NafsGuard: এই লিংক ব্লক করা আছে")
    }
    private fun copyLabels(e: AccessibilityEvent): List<String> {
        val out = ArrayList<String>()
        e.text?.forEach { out.add(it.toString().lowercase().trim()) }
        e.contentDescription?.let { out.add(it.toString().lowercase().trim()) }
        val s = e.source
        if (s != null) {
            s.text?.let { out.add(it.toString().lowercase().trim()) }
            s.contentDescription?.let { out.add(it.toString().lowercase().trim()) }
        }
        return out
    }
    private fun onCopyTapped(e: AccessibilityEvent) {
        if (!Prefs.linkBlock(this)) return
        val labels = copyLabels(e)
        // "Copy link address", "Copy link", "লিংক কপি" ইত্যাদি = নিশ্চিতভাবে লিংক কপি
        val linkCopy = labels.any { l ->
            l.length < 40 && (l.contains("copy link") || l.contains("copy url") || l.contains("link address") ||
                l.contains("লিংক কপি") || l.contains("লিঙ্ক কপি") || l.contains("কপি লিংক") || l.contains("কপি লিঙ্ক"))
        }
        // সাধারণ "Copy": স্ক্রিনে ব্লক-লিংক থাকলে সন্দেহ করে মুছব
        val plainCopy = labels.any { l ->
            l.length <= 25 && (l.startsWith("copy") || l.contains("কপি"))
        }
        // linkOnScreen পুরোনো হতে পারে, তাই এই মুহূর্তে স্ক্রিন আবার পড়ে দেখি
        if (!linkCopy && !(plainCopy && (linkOnScreen || screenHasLink()))) return
        for (d in longArrayOf(100, 400, 900, 1800, 3000)) {
            handler.postDelayed({
                try {
                    if (LinkBlock.guardClipboard(this, true)) {
                        val n = System.currentTimeMillis()
                        if (n - lastLinkToast > 2500) { lastLinkToast = n; toast("🚫 NafsGuard: এই লিংক কপি করা যাবে না") }
                    }
                } catch (x: Throwable) {}
            }, d)
        }
    }
    // ---------- পোস্টে/চ্যাটে দেওয়া লিংকে ক্লিক করলে ব্লক ----------
    private var linkClickPkg = ""
    private val linkApps = setOf(
        "org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.plus",
        "org.thunderdog.challegram", "com.whatsapp", "com.whatsapp.w4b", "com.dubox.drive",
        "com.facebook.orca", "com.facebook.mlite"
    )
    @Volatile private var linkClickAt = 0L
    @Volatile private var linkClickDirect = false
    private var tapScrolled = false
    private val fbMsgPkgs = setOf("com.facebook.katana", "com.facebook.lite", "com.facebook.orca", "com.facebook.mlite")
    /** এই মুহূর্তে স্ক্রিনে (সরাসরি পড়ে) ব্লক-লিংক আছে কি না */
    private val socialPkgs get() = fbMsgPkgs + igPkgs
    private fun screenHasLink(strict: Boolean = false): Boolean {
        return try {
            val r = rootInActiveWindow ?: return false
            val sb = StringBuilder()
            collectText(r, sb, 0, intArrayOf(0))
            val t = sb.toString()
            LinkBlock.hasBlockedLink(t) || (strict && LinkBlock.externalNotAllowed(t))
        } catch (e: Throwable) { false }
    }
    /** ছোঁয়া শেষ হলে (ট্যাপ), চ্যাট/সোশ্যাল অ্যাপে ব্লক-লিংক দেখা গেলে পরের স্ক্রিন বদলকে সন্দেহ করি */
    private fun onTouchEnd(pkg: String) {
        if (tapScrolled || !Prefs.linkBlock(this)) return
        if (pkg !in linkApps && pkg !in fbMsgPkgs) return
        if (linkOnScreen || screenHasLink(pkg in socialPkgs)) {
            linkClickPkg = pkg; linkClickAt = System.currentTimeMillis(); linkClickDirect = false
        }
    }
    private fun nodeHasLink(n: AccessibilityNodeInfo?, depth: Int, cnt: IntArray, strict: Boolean = false): Boolean {
        if (n == null || depth > 2 || cnt[0] > 60) return false
        cnt[0]++
        val a = n.text?.toString() ?: ""
        val b = n.contentDescription?.toString() ?: ""
        if (LinkBlock.hasBlockedLink(a) || LinkBlock.hasBlockedLink(b)) return true
        if (strict && (LinkBlock.externalNotAllowed(a) || LinkBlock.externalNotAllowed(b))) return true
        for (i in 0 until n.childCount) if (nodeHasLink(n.getChild(i), depth + 1, cnt, strict)) return true
        return false
    }
    private fun clickedBlockedLink(e: AccessibilityEvent, pkg: String): Boolean {
        val strict = pkg in socialPkgs
        if (e.text?.any { LinkBlock.hasBlockedLink(it.toString()) || (strict && LinkBlock.externalNotAllowed(it.toString())) } == true) return true
        var n: AccessibilityNodeInfo? = e.source
        var up = 0
        while (n != null && up < 3) {
            if (nodeHasLink(n, 0, intArrayOf(0), strict)) return true
            n = n.parent; up++
        }
        return false
    }
    private fun onBlockedLinkClick(pkg: String) {
        val now = System.currentTimeMillis()
        linkClickPkg = pkg
        linkClickAt = now; linkClickDirect = true
        Diag.lastBlock = "link-click"; Diag.lastBlockAt = now
        LinkBlock.guardClipboard(this, false)
        if (now - lastLinkToast > 2500) { lastLinkToast = now; toast("🚫 NafsGuard: এই লিংক ব্লক করা আছে") }
        // ক্লিকের পর ব্রাউজার বা Telegram/WhatsApp/Terabox অ্যাপ খুলে গেলে সাথে সাথে হোমে ফেরত
        for (d in longArrayOf(300, 700, 1300, 2200)) {
            handler.postDelayed({
                try {
                    val p = rootInActiveWindow?.packageName?.toString()
                    if (p != null && p != linkClickPkg && p != packageName &&
                        (p in linkApps || isBrowser(p))) {
                        performGlobalAction(GLOBAL_ACTION_HOME)
                    }
                } catch (x: Throwable) {}
            }, d)
        }
    }
    private fun setFieldText(n: AccessibilityNodeInfo, text: String) {
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        val sel = Bundle()
        sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, text.length)
        sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, text.length)
        n.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel)
    }
    private var keepOn = false
    private fun keepAliveTick() {
        val want = Prefs.loggedIn(this)
        if (want && !keepOn) {
            try {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                if (Build.VERSION.SDK_INT >= 26) {
                    nm.createNotificationChannel(android.app.NotificationChannel(
                        "guard_keep", "NafsGuard সুরক্ষা", android.app.NotificationManager.IMPORTANCE_MIN))
                }
                val open = android.app.PendingIntent.getActivity(
                    this, 0, Intent(this, LoginActivity::class.java), android.app.PendingIntent.FLAG_IMMUTABLE)
                val b = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(this, "guard_keep")
                        else android.app.Notification.Builder(this)
                val n = b.setContentTitle("NafsGuard চালু আছে")
                    .setContentText("আপনার সুরক্ষা সক্রিয়")
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .setOngoing(true)
                    .setContentIntent(open)
                    .build()
                if (Build.VERSION.SDK_INT >= 34) {
                    startForeground(4021, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(4021, n)
                }
                keepOn = true
            } catch (e: Throwable) {}
        } else if (!want && keepOn) {
            try { stopForeground(Service.STOP_FOREGROUND_REMOVE) } catch (e: Throwable) {}
            keepOn = false
        }
    }
    private var lastVpnTry = 0L
    private var bankPaused = false
    // ব্যাংক অ্যাপ সামনে এলে VPN সাময়িক বন্ধ; অন্য কিছু সামনে এলে আবার চালু
    private fun bankCheck(pkg: String) {
        if (pkg == "android") return
        if (Finance.isFinance(pkg)) {
            if (!bankPaused) {
                bankPaused = true
                Finance.paused = true
                if (DnsVpnService.active) { try { DnsVpnService.stop(this) } catch (e: Exception) {} }
            }
            return
        }
        if (!bankPaused) return
        val p = pkg.lowercase()
        if (p.contains("systemui") || p.contains("inputmethod") || p.contains("keyboard")) return
        bankPaused = false
        Finance.paused = false
        if (Prefs.loggedIn(this) && Prefs.needVpn(this) && VpnService.prepare(this) == null) {
            try { DnsVpnService.start(this) } catch (e: Exception) {}
        }
    }
    private fun vpnWatch() {
        if (Finance.paused) return
        if (!Prefs.loggedIn(this) || !Prefs.needVpn(this) || DnsVpnService.active) return
        val now = System.currentTimeMillis()
        if (now - lastVpnTry < 5000) return
        lastVpnTry = now
        if (VpnService.prepare(this) == null) DnsVpnService.start(this)
    }
    private val sensitiveParts = listOf(
        "settings", "installer", "permissioncontroller", "launcher",
        "securitycenter", "safecenter", "phonemaster", "appmanager"
    )
    private val clickParts = listOf("settings", "installer", "securitycenter", "safecenter", "phonemaster", "appmanager")
    private val detailWords = listOf(
        "force stop", "uninstall", "deactivate", "clear data", "clear storage",
        "use nafsguard", "stop nafsguard", "forget vpn", "disconnect",
        "ফোর্স স্টপ", "আনইনস্টল", "আনইন্সটল", "ডিঅ্যাক্টিভেট", "ডেটা মুছুন", "স্টোরেজ মুছুন"
    )
    private val adminWords = listOf("device admin", "device administrator", "ডিভাইস অ্যাডমিন")
    private var lastBlkAt = 0L
    private var lastBlkToast = 0L
    private fun isBlacklisted(pkg: String): Boolean =
        pkg != packageName && Prefs.loggedIn(this) && Prefs.blacklist(this).contains(pkg)
    private var blkOverlay: View? = null
    private fun removeBlkOverlay() {
        val v = blkOverlay ?: return
        blkOverlay = null
        try { (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Exception) {}
    }
    private fun blockBlacklisted(pkg: String) {
        if (blkOverlay != null) return
        val now = System.currentTimeMillis()
        if (now - lastBlkAt < 700) return
        lastBlkAt = now
        val c: Context = this
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) { pkg }
        val card = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val p = Ui.dp(c, 24); setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = Ui.dp(c, 20).toFloat()
            }
        }
        card.addView(ImageView(c).apply {
            setImageResource(android.R.drawable.ic_lock_lock)
            setColorFilter(Color.parseColor("#C62828"))
            layoutParams = LinearLayout.LayoutParams(Ui.dp(c, 64), Ui.dp(c, 64))
        })
        card.addView(Ui.text(c, "অ্যাপটি ব্লক করা আছে", 22f, true, Color.parseColor("#C62828"))
            .apply { gravity = Gravity.CENTER })
        card.addView(Ui.text(c, "\"$label\" NafsGuard-এর ব্ল্যাকলিস্টে আছে, তাই এটি খোলা যাবে না।", 16f)
            .apply { gravity = Gravity.CENTER })
        card.addView(Ui.button(c, "ঠিক আছে") {
            removeBlkOverlay(); performGlobalAction(GLOBAL_ACTION_HOME)
        })
        val m = Ui.dp(c, 28)
        val root = FrameLayout(c).apply {
            isClickable = true
            setBackgroundColor(Color.parseColor("#E6101010"))
            addView(card, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
            ).apply { setMargins(m, 0, m, 0) })
        }
        val lp = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        try {
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(root, lp)
            blkOverlay = root
            handler.postDelayed({
                if (blkOverlay === root) { removeBlkOverlay(); performGlobalAction(GLOBAL_ACTION_HOME) }
            }, 3000)
        } catch (e: Exception) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            toast("🚫 NafsGuard: এই অ্যাপটি ব্লক করা আছে")
        }
    }
    private var lastSched = 0L
    private val blkLoop = object : Runnable {
        override fun run() {
            try {
                val now = System.currentTimeMillis()
                if (now - lastSched > 30 * 60_000L) { lastSched = now; Reminders.scheduleAll(this@GuardService) }
            } catch (e: Throwable) {}
            try {
                if (Prefs.loggedIn(this@GuardService) && Prefs.blacklist(this@GuardService).isNotEmpty()) {
                    val p = rootInActiveWindow?.packageName?.toString()
                    if (p != null && isBlacklisted(p)) blockBlacklisted(p)
                    else if (p != null && blkOverlay != null) removeBlkOverlay()
                }
            } catch (e: Throwable) {}
            handler.postDelayed(this, 700)
        }
    }
    override fun onServiceConnected() {
        AppLimit.watch(this)
        super.onServiceConnected()
        Guide.onServiceReady(this)
        if (Prefs.loggedIn(this) && Prefs.needVpn(this) && !DnsVpnService.active &&
            VpnService.prepare(this) == null) {
            try { DnsVpnService.start(this) } catch (e: Exception) {}
        }
        try {
            val cmg = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cmg.removePrimaryClipChangedListener(clipListener)
            cmg.addPrimaryClipChangedListener(clipListener)
        } catch (e: Throwable) {}
        handler.removeCallbacks(poll)
        handler.post(poll)
        handler.removeCallbacks(scanLoop)
        handler.postDelayed(scanLoop, 3000)
        handler.removeCallbacks(liteLoop)
        handler.postDelayed(liteLoop, 4000)
        handler.removeCallbacks(blurLoop)
        handler.postDelayed(blurLoop, 2500)
        handler.removeCallbacks(blkLoop)
        handler.postDelayed(blkLoop, 2000)
        try { keepAliveTick() } catch (e: Throwable) {}
    }
    override fun onUnbind(intent: Intent?): Boolean {
        try {
            (getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                .removePrimaryClipChangedListener(clipListener)
        } catch (e: Throwable) {}
        handler.removeCallbacksAndMessages(null)
        try { imgBlur.clear() } catch (e: Throwable) {}
        removeOverlay()
        removeBlkOverlay()
        return super.onUnbind(intent)
    }
    private fun adminActive(): Boolean {
        val cn = ComponentName(this, AdminReceiver::class.java)
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(cn)
    }
    private fun pollOnce() {
        if (!Prefs.loggedIn(this) || !Prefs.locked(this)) return
        val now = System.currentTimeMillis()
        if (!adminActive() && now - lastNag > 4000) {
            lastNag = now
            try {
                startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(this@GuardService, AdminReceiver::class.java))
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            } catch (e: Exception) {}
        }
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        if (deviceAdminGuard(root)) return
        if (factoryResetGuard(pkg, root)) return
        protect(pkg, root)
    }
    private fun has(root: AccessibilityNodeInfo, t: String): Boolean {
        val l = root.findAccessibilityNodeInfosByText(t)
        return l != null && l.isNotEmpty()
    }
    private fun block() {
        val now = System.currentTimeMillis()
        if (now - lastBlock < 1200) return
        lastBlock = now
        performGlobalAction(GLOBAL_ACTION_BACK)
        if (now - lastToast > 2500) {
            lastToast = now
            toast("🔒 লক চালু, NafsGuard-এর সেটিংস বদলানো যাবে না")
        }
    }
    // ---------- ফ্যাক্টরি রিসেট আটকানো (মেইন লক চালু থাকলে) ----------
    private val resetClassParts = listOf(
        "masterclear", "factoryreset", "resetdashboard", "resetoptions",
        "erasedata", "eraseall", "resetphone", "resetnetwork"
    )
    private val resetWords = listOf(
        "factory data reset", "factory reset", "erase all data", "erase everything",
        "reset phone", "reset options", "backup & reset", "backup and reset",
        "ফ্যাক্টরি ডেটা রিসেট", "ফ্যাক্টরি রিসেট", "সব ডেটা মুছ", "রিসেট বিকল্প", "ফোন রিসেট"
    )
    private val settingsLike = listOf("settings", "securitycenter", "safecenter", "phonemaster", "appmanager")
    private var lastResetBlock = 0L
    private fun isSettingsPkg(pkg: String): Boolean {
        val p = pkg.lowercase()
        return pkg != packageName && settingsLike.any { p.contains(it) }
    }
    private fun blockReset() {
        val now = System.currentTimeMillis()
        if (now - lastResetBlock < 700) return
        lastResetBlock = now
        Diag.lastBlock = "factory-reset"; Diag.lastBlockAt = now
        performGlobalAction(GLOBAL_ACTION_BACK)
        if (now - lastToast > 2500) {
            lastToast = now
            toast("🔒 লক চালু, ফ্যাক্টরি রিসেট করা যাবে না")
        }
    }
    private fun factoryResetGuard(pkg: String, root: AccessibilityNodeInfo): Boolean {
        if (!Prefs.locked(this) || !isSettingsPkg(pkg)) return false
        val hit = resetClassParts.any { lastWinClass.lowercase().contains(it) } ||
            resetWords.any { has(root, it) }
        if (!hit) return false
        blockReset()
        return true
    }

    private fun deviceAdminGuard(root: AccessibilityNodeInfo): Boolean {
        if (!Prefs.locked(this)) return false
        if (!lastWinPkg.lowercase().contains("settings")) return false
        if (!lastWinClass.lowercase().contains("deviceadmin")) return false
        if (root.packageName?.toString() != lastWinPkg) return false
        if (!has(root, "NafsGuard")) return false
        if (adminActive()) {
            block()
            return true
        }
        val btns = root.findAccessibilityNodeInfosByViewId("com.android.settings:id/action_button")
        if (btns != null && btns.isNotEmpty()) {
            btns[0].performAction(AccessibilityNodeInfo.ACTION_CLICK)
            return true
        }
        return false
    }
    private fun isUninstallScreen(root: AccessibilityNodeInfo): Boolean {
        if (lastWinClass.lowercase().contains("uninstall")) return true
        // নতুন ভার্সন বাকি থাকলে (সার্ভারের কোড > অ্যাপের কোড) লক চালু থাকলেও আপডেট ইনস্টল স্ক্রিন আটকাব না।
        // তখন লেখা দেখে নয়, শুধু স্ক্রিনের ক্লাসের নাম ("Uninstall...") দেখে আনইনস্টল চেনা হয়,
        // কারণ কিছু ফোনের আপডেট স্ক্রিনে "uninstall/delete" জাতীয় শব্দ থাকে।
        if (Update.needed(this)) return false
        return listOf("uninstall", "আনইনস্টল", "আনইন্সটল", "delete this app", "do you want to delete")
            .any { has(root, it) }
    }
    private fun protect(pkg: String, root: AccessibilityNodeInfo): Boolean {
        if (pkg == packageName || !Prefs.locked(this)) return false
        val p = pkg.lowercase()
        if (sensitiveParts.none { p.contains(it) }) return false
        if (!has(root, "NafsGuard")) return false
        val isInstaller = p.contains("installer")
        if (isInstaller && !isUninstallScreen(root)) return false
        if (!isInstaller) {
            val hit = detailWords.any { has(root, it) } ||
                (adminActive() && adminWords.any { has(root, it) })
            if (!hit) return false
        }
        if (p.contains("launcher") && !has(root, "uninstall") && !has(root, "আনইন্সটল") && !has(root, "আনইনস্টল")) return false
        Diag.lastBlock = "protect:" + pkg.substringAfterLast('.') + "/" + lastWinClass.substringAfterLast('.'); Diag.lastBlockAt = System.currentTimeMillis()
        block()
        return true
    }
    private fun clickedOurName(e: AccessibilityEvent): Boolean {
        val words = listOf("nafsguard")
        val joined = (e.text ?: emptyList<CharSequence>()).joinToString(" ") { cs -> cs.toString().lowercase() }
        if (words.any { joined.contains(it) }) return true
        val src = e.source ?: return false
        return has(src, "NafsGuard")
    }
    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        if (!Prefs.loggedIn(this)) return
        val pkg = e.packageName?.toString() ?: return
        try { LinkGuard.onEvent(this, e) } catch (x: Throwable) {}
        // NafsGuard ডিফল্ট ব্রাউজার হলে অন্য ব্রাউজার বন্ধ
        if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && Browsers.isOther(this, pkg) && Browsers.isDefault(this)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            toast("NafsGuard ব্রাউজার ব্যবহার করুন")
            return
        }
        if (e.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED && pkg != packageName) {
            try { if (isSearchClick(e.source)) searchGraceUntil = System.currentTimeMillis() + 10000 } catch (x: Throwable) {}
        }
        when (e.eventType) {
            AccessibilityEvent.TYPE_TOUCH_INTERACTION_START, AccessibilityEvent.TYPE_TOUCH_INTERACTION_END,
            AccessibilityEvent.TYPE_VIEW_SCROLLED, AccessibilityEvent.TYPE_VIEW_CLICKED ->
                if (System.currentTimeMillis() - awaitSince > 500) awaitTouch = false
        }
        if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            try { bankCheck(pkg) } catch (x: Throwable) {}
            val cls = e.className?.toString() ?: ""
            if (cls.isNotEmpty() && !cls.startsWith("android")) {
                lastWinPkg = pkg
                lastWinClass = cls
                if (Prefs.locked(this) && isSettingsPkg(pkg) && resetClassParts.any { cls.lowercase().contains(it) }) blockReset()
                val tl = System.currentTimeMillis()
                if (linkClickAt != 0L && tl - linkClickAt in 100..2500 && Prefs.linkBlock(this) && pkg != packageName) {
                    val cl0 = cls.lowercase()
                    if (pkg == linkClickPkg) {
                        val kw = listOf("invite", "join", "browser", "webview", "instantview", "customtab")
                        if (linkClickDirect || kw.any { cl0.contains(it) }) {
                            linkClickAt = 0L
                            Diag.lastBlock = "link-open-back"; Diag.lastBlockAt = tl
                            performGlobalAction(GLOBAL_ACTION_BACK)
                            toast("🚫 NafsGuard: এই লিংক ব্লক করা আছে")
                        }
                    } else if (pkg in linkApps || isBrowser(pkg)) {
                        linkClickAt = 0L
                        Diag.lastBlock = "link-open-home"; Diag.lastBlockAt = tl
                        performGlobalAction(GLOBAL_ACTION_HOME)
                        toast("🚫 NafsGuard: এই লিংক ব্লক করা আছে")
                    }
                }
                if (reelEnabled(pkg)) {
                    val tNow = System.currentTimeMillis()
                    Diag.reelWin = cls
                    val cl = cls.lowercase()
                    val skip = listOf("share", "direct", "message", "messag", "inbox", "chat", "thread",
                        "story", "stories", "compos", "create", "upload", "camera")
                    if (cl.contains("reel") && skip.none { cl.contains(it) } && !awaiting(tNow)) {
                        Diag.reelPkg = pkg; Diag.reelHit = "win:" + cls.substringAfterLast('.'); Diag.reelAt = tNow
                        Diag.lastBlock = pkg.substringAfterLast('.') + " " + Diag.reelHit; Diag.lastBlockAt = tNow
                        blockReels(tNow)
                    }
                }
            }
        }
        if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && isBlacklisted(pkg)) {
            blockBlacklisted(pkg); return
        }
        if (isBrowser(pkg) && pkg != packageName) {
            lastBrowserPkg = pkg
            if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) lastMediaScan = 0L
        }
        if (pkg == packageName) return
        when (e.eventType) {
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> { checkInput(e.source, pkg); return }
            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                if (pkg == "com.facebook.lite") {
                    val src = e.source
                    if (src != null) {
                        val r = Rect(); src.getBoundsInScreen(r)
                        val dmx = resources.displayMetrics
                        val cy = (r.top + r.bottom) / 2
                        val label = ((src.contentDescription?.toString() ?: "") + " " + (src.text?.toString() ?: "")).lowercase()
                        val wide = r.width() > dmx.widthPixels * 40 / 100
                        val reelTap = !wide && (label.contains("reel") || label.contains("রিল") || label.contains("video"))
                        if (cy < dmx.heightPixels * 20 / 100 && !reelTap) liteGraceUntil = System.currentTimeMillis() + 5000
                    }
                }
                if (Prefs.linkBlock(this) && clickedBlockedLink(e, pkg)) { onBlockedLinkClick(pkg); return }
                onCopyTapped(e)
                if (Prefs.media(this) && isBrowser(pkg) && clickedMediaTab(e.source)) {
                    handler.postDelayed({ blockMedia(System.currentTimeMillis()) }, 500)
                }
                val p = pkg.lowercase()
                val updateOk = p.contains("installer") && !lastWinClass.lowercase().contains("uninstall")
                if (Prefs.locked(this) && isSettingsPkg(pkg)) {
                    val ct = ((e.text ?: emptyList<CharSequence>()).joinToString(" ") + " " + (e.contentDescription ?: "")).lowercase()
                    if (resetWords.any { ct.contains(it) }) handler.postDelayed({ blockReset() }, 350)
                }
                if (Prefs.locked(this) && !updateOk && clickParts.any { p.contains(it) } && clickedOurName(e)) {
                    handler.postDelayed({ block() }, 450)
                }
                return
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                tapScrolled = true
                countReel(pkg)
                if (reelEnabled(pkg)) {
                    val r = rootInActiveWindow
                    if (r != null) checkReels(r, r.packageName?.toString() ?: pkg)
                }
                return
            }
            AccessibilityEvent.TYPE_TOUCH_INTERACTION_START -> { tapScrolled = false; return }
            AccessibilityEvent.TYPE_TOUCH_INTERACTION_END -> { onTouchEnd(pkg); return }
        }
        val root = rootInActiveWindow ?: return
        val rootPkg = root.packageName?.toString() ?: pkg
        if (deviceAdminGuard(root)) return
        if (protect(rootPkg, root)) return
        if (AppLimit.check(this, rootPkg)) return
        if (checkReelLimit(root, rootPkg)) return
        if (checkChatLock(root, rootPkg)) return
        if (checkMedia(root, rootPkg)) return
        if (checkShorts(root, rootPkg)) return
        if (checkReels(root, rootPkg)) return
        val now = System.currentTimeMillis()
        if (now - last < 300) return
        last = now
        urlBars[rootPkg]?.forEach { id ->
            root.findAccessibilityNodeInfosByViewId(id).forEach { n ->
                val t = n.text?.toString() ?: return@forEach
                if (Prefs.media(this) && isMediaUrl(t)) {
                    blockMedia(System.currentTimeMillis())
                    return
                }
                if (Prefs.linkBlock(this) && LinkBlock.hasBlockedLink(t)) {
                    blockLink()
                    return
                }
                if (Guard.isBad(this, t)) {
                    showWarning(rootPkg)
                    return
                }
            }
        }
    }
    // ---------- সার্চ আইকন/সার্চ স্ক্রিনে কোনো ব্লক/ব্যাক নয় ----------
    @Volatile private var searchGraceUntil = 0L
    private var searchScrAt = 0L
    private var searchScrVal = false
    private fun hasSearchWord(t: String) = t.length <= 40 && (t.contains("search") || t.contains("সার্চ") || t.contains("খুঁজ") || t.contains("অনুসন্ধান"))
    // ক্লিক হওয়া ভিউ (বা তার ওপরের ৪ ধাপের কোনোটা) সার্চ বাটন কি না
    private fun isSearchClick(src: AccessibilityNodeInfo?): Boolean {
        var n = src
        var i = 0
        while (n != null && i < 5) {
            val t = ((n.contentDescription?.toString() ?: "") + " " + (n.text?.toString() ?: "") + " " + (n.viewIdResourceName ?: "")).lowercase().trim()
            if (hasSearchWord(t)) return true
            n = n.parent; i++
        }
        return false
    }
    // স্ক্রিনে সার্চ বক্স (লেখার ঘর, নামে/হিন্টে search) থাকলে সেটা সার্চ স্ক্রিন
    private fun onSearchScreen(): Boolean {
        val now = System.currentTimeMillis()
        if (now < searchGraceUntil) return true
        if (now - searchScrAt < 500) return searchScrVal
        searchScrAt = now
        searchScrVal = false
        try {
            val root = rootInActiveWindow ?: return false
            val cnt = intArrayOf(0)
            fun walk(n: AccessibilityNodeInfo?, d: Int) {
                if (n == null || searchScrVal || cnt[0] > 500 || d > 35) return
                cnt[0]++
                if (n.isVisibleToUser && n.isEditable && !n.isPassword) {
                    var hint = ""
                    if (Build.VERSION.SDK_INT >= 26) hint = n.hintText?.toString() ?: ""
                    val t = (hint + " " + (n.contentDescription?.toString() ?: "") + " " + (n.viewIdResourceName ?: "") + " " + (n.text?.toString() ?: "")).lowercase()
                    if (t.contains("search") || t.contains("সার্চ") || t.contains("খুঁজ")) { searchScrVal = true; return }
                }
                for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
            }
            walk(root, 0)
        } catch (e: Throwable) {}
        return searchScrVal
    }
    // ---------- NafsGuard-এর নিজের সাপোর্ট চ্যাট (Messenger/Facebook-এ "Nafs Guard" পেজ) ----------
    // এই চ্যাটে বাজে শব্দ থাকলেও ব্লক হবে না, আর লেখার সময় বাজে শব্দ কাটাও হবে না
    private var nafsChatAt = 0L
    private var nafsChatVal = false
    private val nafsNames = listOf("nafs guard", "nafsguard", "নাফস গার্ড", "নাফসগার্ড", "নাফস গার্ড")
    private fun inNafsChat(pkg: String): Boolean {
        if (pkg !in fbMsgPkgs) return false
        val now = System.currentTimeMillis()
        if (now - nafsChatAt < 700) return nafsChatVal
        nafsChatAt = now
        nafsChatVal = false
        try {
            val root = rootInActiveWindow ?: return false
            val limit = resources.displayMetrics.heightPixels * 22 / 100
            val cnt = intArrayOf(0)
            val r = Rect()
            fun walk(n: AccessibilityNodeInfo?, d: Int) {
                if (n == null || nafsChatVal || cnt[0] > 400 || d > 30) return
                cnt[0]++
                if (n.isVisibleToUser && !n.isEditable) {
                    n.getBoundsInScreen(r)
                    if (r.top < limit) {
                        val t = ((n.text?.toString() ?: "") + " " + (n.contentDescription?.toString() ?: "")).lowercase()
                        if (t.length <= 60 && nafsNames.any { t.contains(it) }) { nafsChatVal = true; return }
                    }
                }
                for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
            }
            walk(root, 0)
        } catch (e: Throwable) {}
        return nafsChatVal
    }
    private fun checkInput(n: AccessibilityNodeInfo?, pkg: String) {
        n ?: return
        if (n.isPassword || !n.isEditable) return
        val t = n.text?.toString() ?: return
        if (Prefs.linkBlock(this) && LinkBlock.hasBlockedLink(t)) {
            setFieldText(n, LinkBlock.stripLinks(t))
            LinkBlock.guardClipboard(this, false)
            val tn = System.currentTimeMillis()
            if (tn - lastLinkToast > 2500) { lastLinkToast = tn; toast("🚫 NafsGuard: এই লিংক লেখা/পেস্ট করা যাবে না") }
            return
        }
        if (Prefs.badWord(this) && Guard.isBad(this, t) && !inNafsChat(pkg)) {
            var clean = Guard.removeBad(this, t)
            if (Guard.isBad(this, clean)) clean = ""
            val args = Bundle()
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, clean)
            n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            val sel = Bundle()
            sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, clean.length)
            sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, clean.length)
            n.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel)
            showWarning(pkg)
        }
    }
    // ---------- রিল স্ক্রল সীমা ----------
    private val tiktok = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
    private var lastSwipeAt = 0L
    private var limitScanAt = 0L
    private var badge: android.widget.TextView? = null

    private fun inReels(root: AccessibilityNodeInfo, pkg: String): Boolean = try {
        when {
            pkg in tiktok -> true
            pkg == ytPkg -> ytShortsHit(root) != null
            pkg in fbPkgs || pkg in igPkgs -> reelSignal(root, pkg) != null
            else -> false
        }
    } catch (e: Throwable) { false }

    private fun countReel(pkg: String) {
        if (ReelLimit.limit(this) == 0 || (pkg !in tiktok && pkg != ytPkg && pkg !in fbPkgs && pkg !in igPkgs)) return
        val now = System.currentTimeMillis()
        val newSwipe = now - lastSwipeAt > 700 // এক সোয়াইপে অনেক ইভেন্ট আসে
        lastSwipeAt = now
        if (!newSwipe) return
        val root = rootInActiveWindow ?: return
        if (!inReels(root, pkg)) return
        if (!ReelLimit.reached(this)) ReelLimit.add(this)
        showBadge("রিল ${ReelLimit.count(this)}/${ReelLimit.limit(this)}")
        checkReelLimit(root, pkg)
    }

    private fun checkReelLimit(root: AccessibilityNodeInfo, pkg: String): Boolean {
        if (!ReelLimit.reached(this)) return false
        val now = System.currentTimeMillis()
        if (now - limitScanAt < 900) return false
        if (!inReels(root, pkg)) return false
        limitScanAt = now
        performGlobalAction(if (pkg in tiktok) GLOBAL_ACTION_HOME else GLOBAL_ACTION_BACK)
        toast("NafsGuard: আজকের রিল সীমা শেষ")
        return true
    }

    private val hideBadge = Runnable {
        badge?.let { try { (getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).removeView(it) } catch (e: Exception) {} }
        badge = null
    }

    private fun showBadge(text: String) {
        try {
            val v = badge ?: android.widget.TextView(this).also {
                it.setTextColor(-1); it.textSize = 16f
                it.setBackgroundColor(0xCC0A5A3C.toInt()); it.setPadding(32, 16, 32, 16)
                val p = android.view.WindowManager.LayoutParams(-2, -2,
                    android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    android.graphics.PixelFormat.TRANSLUCENT)
                p.gravity = android.view.Gravity.TOP or android.view.Gravity.CENTER_HORIZONTAL
                p.y = 120
                (getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).addView(it, p)
                badge = it
            }
            v.text = text
            handler.removeCallbacks(hideBadge)
            handler.postDelayed(hideBadge, 2500)
        } catch (e: Exception) {}
    }

    // ---------- চ্যাট ও গ্রুপ লক ----------
    private var chatLockAt = 0L
    private fun checkChatLock(root: AccessibilityNodeInfo, pkg: String): Boolean {
        val names = ChatLock.names(this, pkg)
        if (names.isEmpty()) return false
        // ইনবক্স তালিকায় নাম থাকলেও ব্লক নয়; শুধু খোলা চ্যাটে
        val open = try { chatMode(root, pkg) == CHAT_OPEN } catch (e: Throwable) { false }
        if (!open || !ChatLock.titleMatches(this, root, names)) return false
        val now = System.currentTimeMillis()
        if (now - chatLockAt > 1000) {
            chatLockAt = now
            performGlobalAction(GLOBAL_ACTION_BACK)
            toast("NafsGuard: এই চ্যাট লক করা আছে")
        }
        return true
    }

    private fun reelEnabled(pkg: String): Boolean = when {
        pkg in fbPkgs -> Prefs.fbReel(this)
        pkg in igPkgs -> Prefs.igReel(this)
        else -> false
    }
    private fun isSelectedNode(n: AccessibilityNodeInfo): Boolean {
        if (n.isSelected || n.isChecked) return true
        try { if (n.collectionItemInfo?.isSelected == true) return true } catch (e: Exception) {}
        if (Build.VERSION.SDK_INT >= 30) {
            val sd = n.stateDescription?.toString()?.lowercase() ?: ""
            if (sd.contains("selected") || sd.contains("নির্বাচিত")) return true
        }
        return false
    }
    private fun reelSignal(root: AccessibilityNodeInfo, pkg: String): String? {
        val isIg = pkg in igPkgs
        val isLite = pkg == "com.facebook.lite"
        val dump = if (Diag.show) LinkedHashSet<String>() else null
        val dm = resources.displayMetrics
        val h = dm.heightPixels
        val topLimit = h * 18 / 100
        val bigH = h * 68 / 100
        val rect = Rect()
        var hit: String? = null
        var inbox = false
        val cnt = intArrayOf(0)
        fun walk(n: AccessibilityNodeInfo?, depth: Int, inList: Boolean) {
            if (n == null || cnt[0] > 3000 || depth > 70) return
            if (hit != null && dump == null && inbox) return
            cnt[0]++
            val id = n.viewIdResourceName ?: ""
            val visible = n.isVisibleToUser
            val cls = n.className?.toString()?.lowercase() ?: ""
            val nowInList = inList || listClasses.any { cls.contains(it) }
            val idl = id.lowercase()
            if (visible && inboxIds.any { idl.contains(it) }) inbox = true
            val labels = ArrayList<String>(3)
            n.contentDescription?.toString()?.lowercase()?.trim()?.let { if (it.isNotEmpty()) labels.add(it) }
            n.text?.toString()?.lowercase()?.trim()?.let { if (it.isNotEmpty()) labels.add(it) }
            if (Build.VERSION.SDK_INT >= 28) {
                n.paneTitle?.toString()?.lowercase()?.trim()?.let { if (it.isNotEmpty()) labels.add(it) }
            }
            val sel = isSelectedNode(n)
            val interesting = idl.contains("video") || idl.contains("reel") || idl.contains("clips")
            var bounds = false
            if (visible && (interesting || (dump != null))) { n.getBoundsInScreen(rect); bounds = true }
            if (isLite && visible && bounds && idl.endsWith("video_view") && h > 0) {
                Diag.liteVideo = (rect.top * 100 / h).toString() + "-" + (rect.bottom * 100 / h) + "% চওড়া " +
                    (rect.width() * 100 / dm.widthPixels) + "%"
                Diag.liteVideoAt = System.currentTimeMillis()
            }
            if (hit == null && visible) {
                if (isIg && sel && idl.endsWith("clips_tab")) hit = "tab:clips_tab"
                else if (interesting && bounds && rect.height() >= bigH && rect.height() > rect.width() &&
                    isIg && igReelIds.any { idl.contains(it) }) {
                    hit = "big:" + idl.substringAfter(":id/")
                }
                else for (l in labels) {
                    if (l.length > 40) continue
                    if (reelWords.none { l.startsWith(it) }) continue
                    val selected = sel || l.contains("selected") || l.contains("নির্বাচিত")
                    var tabLike = idl.contains("tab") || l.contains("tab") || l.contains("ট্যাব")
                    if (selected && !tabLike) {
                        if (!bounds) { n.getBoundsInScreen(rect); bounds = true }
                        tabLike = rect.height() in 1 until (h * 12 / 100) &&
                            (rect.top > h * 80 / 100 || rect.bottom < h * 20 / 100)
                    }
                    if (selected && tabLike) { hit = "sel:$l"; break }
                    if (!nowInList && l in reelExact) {
                        if (!bounds) { n.getBoundsInScreen(rect); bounds = true }
                        if (rect.height() > 0 && rect.top < topLimit) { hit = "top:$l"; break }
                    }
                }
            }
            if (dump != null && dump.size < 40 && visible) {
                val sid = id.substringAfter(":id/")
                var s2 = sid + (if (labels.isNotEmpty()) "[" + labels[0].take(18) + "]" else "") + (if (sel) "*" else "")
                if (interesting && bounds && h > 0) s2 += "@" + (rect.top * 100 / h) + "-" + (rect.bottom * 100 / h)
                if (s2.isNotEmpty()) dump.add(s2)
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), depth + 1, nowInList)
        }
        val quick = quickTab(root, isIg, h)
        if (quick != null) return quick
        walk(root, 0, false)
        if (dump != null) Diag.reelDump = dump.joinToString("  ")
        if (inbox) return null
        return hit
    }
    private fun quickTab(root: AccessibilityNodeInfo, isIg: Boolean, h: Int): String? {
        if (isIg) {
            val ids = root.findAccessibilityNodeInfosByViewId("com.instagram.android:id/clips_tab")
            if (ids != null) for (n in ids) if (n.isVisibleToUser && isSelectedNode(n)) return "tab:clips_tab"
        }
        val rect = Rect()
        for (q in listOf("reel", "রিল")) {
            val list = root.findAccessibilityNodeInfosByText(q) ?: continue
            var i = 0
            for (n in list) {
                if (i++ > 40) break
                if (!n.isVisibleToUser) continue
                val a = n.contentDescription?.toString()?.lowercase()?.trim() ?: ""
                val b = n.text?.toString()?.lowercase()?.trim() ?: ""
                val l = if (a.isNotEmpty()) a else b
                if (l.isEmpty() || l.length > 40 || reelWords.none { l.startsWith(it) }) continue
                val selected = isSelectedNode(n) || l.contains("selected") || l.contains("নির্বাচিত")
                if (!selected) continue
                val idl = n.viewIdResourceName?.lowercase() ?: ""
                var tabLike = idl.contains("tab") || l.contains("tab") || l.contains("ট্যাব")
                if (!tabLike) {
                    n.getBoundsInScreen(rect)
                    tabLike = rect.height() in 1 until (h * 12 / 100) &&
                        (rect.top > h * 80 / 100 || rect.bottom < h * 20 / 100)
                }
                if (tabLike) return "sel:$l"
            }
        }
        return null
    }
    private val actWords = listOf("like", "comment", "share", "save", "more", "send",
        "লাইক", "মন্তব্য", "কমেন্ট", "শেয়ার", "সেভ")
    private fun actionColumn(root: AccessibilityNodeInfo): Boolean {
        val dm = resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        val rect = Rect()
        val pts = ArrayList<IntArray>()
        for (q in actWords) {
            val list = root.findAccessibilityNodeInfosByText(q) ?: continue
            var i = 0
            for (n in list) {
                if (i++ > 25) break
                if (!n.isVisibleToUser) continue
                val a = n.contentDescription?.toString()?.lowercase()?.trim() ?: ""
                val b = n.text?.toString()?.lowercase()?.trim() ?: ""
                val l = if (a.isNotEmpty()) a else b
                if (l.isEmpty() || l.length > 40 || !l.startsWith(q)) continue
                n.getBoundsInScreen(rect)
                val cx = (rect.left + rect.right) / 2
                val cy = (rect.top + rect.bottom) / 2
                if (cx > w * 78 / 100 && cy > h * 30 / 100 && cy < h * 97 / 100 && rect.width() < w * 25 / 100) {
                    pts.add(intArrayOf(cx, cy))
                }
            }
        }
        if (pts.size < 3) return false
        pts.sortBy { it[1] }
        var distinct = 1
        var lastY = pts[0][1]
        var minX = pts[0][0]
        var maxX = pts[0][0]
        for (i in 1 until pts.size) {
            if (pts[i][1] - lastY >= h * 5 / 100) { distinct++; lastY = pts[i][1] }
            if (pts[i][0] < minX) minX = pts[i][0]
            if (pts[i][0] > maxX) maxX = pts[i][0]
        }
        return distinct >= 3 && (maxX - minX) <= w * 8 / 100
    }
    private fun storyOrInbox(root: AccessibilityNodeInfo, pkg: String): Boolean {
        if (pkg !in fbPkgs) return false
        val storyIds = listOf("story_viewer", "stories_viewer", "story_tray", "viewer_progress", "story_reaction", "stories_pager")
        val inboxIdsFb = listOf("inbox", "thread", "messenger", "message_list", "chat")
        val words = listOf("your story", "create story", "add to story", "pause story", "send message",
            "chats", "messages", "type a message", "active now", "your note", "share a note", "reacted",
            "আপনার স্টোরি", "মেসেজ", "চ্যাট")
        val cnt = intArrayOf(0)
        var hit = false
        fun walk(n: AccessibilityNodeInfo?, d: Int) {
            if (n == null || hit || cnt[0] > 1800 || d > 40) return
            cnt[0]++
            if (n.isVisibleToUser) {
                val id = n.viewIdResourceName?.lowercase() ?: ""
                if (storyIds.any { id.contains(it) } || inboxIdsFb.any { id.contains(it) }) { hit = true; return }
                val a = n.contentDescription?.toString()?.lowercase()?.trim() ?: ""
                val b = n.text?.toString()?.lowercase()?.trim() ?: ""
                if (words.any { w -> (a.isNotEmpty() && a.startsWith(w)) || (b.isNotEmpty() && b.startsWith(w)) }) {
                    hit = true; return
                }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
        }
        walk(root, 0)
        return hit
    }
    private fun ruleSignal(root: AccessibilityNodeInfo, pkg: String): String? {
        val r = Rules.forPkg(this, pkg) ?: return null
        for (id in r.skipIds) {
            val l = root.findAccessibilityNodeInfosByViewId("$pkg:id/$id")
            if (l != null && l.any { it.isVisibleToUser }) return "skip"
        }
        for (id in r.reelIds) {
            val l = root.findAccessibilityNodeInfosByViewId("$pkg:id/$id")
            if (l != null && l.any { it.isVisibleToUser }) return "id:$id"
        }
        for (d in r.reelDesc) {
            val l = root.findAccessibilityNodeInfosByText(d) ?: continue
            for (n in l) {
                if (!n.isVisibleToUser) continue
                val a = n.contentDescription?.toString()?.lowercase()?.trim() ?: ""
                val b = n.text?.toString()?.lowercase()?.trim() ?: ""
                if (a.startsWith(d) || b.startsWith(d)) return "desc:" + d.take(12)
            }
        }
        return null
    }
    private fun geomColumn(root: AccessibilityNodeInfo): Boolean {
        val dm = resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        val rect = Rect()
        val pts = ArrayList<IntArray>()
        val cnt = intArrayOf(0)
        fun walk(n: AccessibilityNodeInfo?, d: Int) {
            if (n == null || cnt[0] > 3500 || d > 70) return
            cnt[0]++
            if (n.isVisibleToUser && (n.isClickable || n.isFocusable || n.isLongClickable ||
                    n.contentDescription != null)) {
                n.getBoundsInScreen(rect)
                val bw = rect.width()
                val bh = rect.height()
                val cx = (rect.left + rect.right) / 2
                val cy = (rect.top + rect.bottom) / 2
                if (cx > w * 78 / 100 && cy > h * 30 / 100 && cy < h * 96 / 100 &&
                    bw >= w * 5 / 100 && bw <= w * 20 / 100 && bh >= w * 4 / 100 && bh <= w * 20 / 100) {
                    pts.add(intArrayOf(cx, cy))
                }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
        }
        walk(root, 0)
        if (pts.size < 4) return false
        pts.sortBy { it[1] }
        val col = ArrayList<IntArray>()
        for (p in pts) {
            if (col.isNotEmpty() && p[1] - col.last()[1] < h * 25 / 1000) continue
            col.add(p)
        }
        var start = 0
        while (start < col.size) {
            var end = start
            while (end + 1 < col.size) {
                val gap = col[end + 1][1] - col[end][1]
                val dx = Math.abs(col[end + 1][0] - col[start][0])
                if (gap in (h * 3 / 100)..(h * 13 / 100) && dx <= w * 8 / 100) end++ else break
            }
            val n = end - start + 1
            if (n >= 4 && n <= 8) {
                val gaps = ArrayList<Int>()
                for (i in start until end) gaps.add(col[i + 1][1] - col[i][1])
                val mn = gaps.minOrNull() ?: 1
                val mx = gaps.maxOrNull() ?: 1
                val span = col[end][1] - col[start][1]
                if (mx * 100 >= mn * 125 && span <= h * 50 / 100) return true
            }
            start = end + 1
        }
        return false
    }
    private val ytPkg = "com.google.android.youtube"
    private val ytShortsKeys = listOf("reel_player", "reel_recycler", "reel_watch", "shorts_player", "shorts_container", "shorts_pager")
    private var lastYtScan = 0L
    private var lastYtBlock = 0L
    private var ytStreak = 0

    private fun ytShortsHit(root: AccessibilityNodeInfo): String? {
        var count = 0
        var found: String? = null
        fun walk(n: AccessibilityNodeInfo?, depth: Int) {
            if (n == null || found != null || count > 700 || depth > 28) return
            count++
            val id = n.viewIdResourceName
            if (id != null && n.isVisibleToUser) {
                val l = id.substringAfter(":id/")
                if (ytShortsKeys.any { l.contains(it) }) { found = "id:$l"; return }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), depth + 1)
        }
        walk(root, 0)
        if (found != null) return found
        try {
            for (n in root.findAccessibilityNodeInfosByText("Shorts")) {
                var x: AccessibilityNodeInfo? = n
                var d = 0
                while (x != null && d < 3) {
                    if (x.isSelected && x.isVisibleToUser) return "tab:shorts"
                    x = x.parent; d++
                }
            }
        } catch (e: Exception) {}
        return null
    }

    private fun checkShorts(root: AccessibilityNodeInfo, pkg: String): Boolean {
        if (pkg != ytPkg || !Prefs.ytShorts(this)) return false
        val now = System.currentTimeMillis()
        if (now - lastYtScan < 300) return false
        lastYtScan = now
        val hit = ytShortsHit(root) ?: return false
        if (now - lastYtBlock < 900) return true
        ytStreak = if (now - lastYtBlock < 10000) ytStreak + 1 else 1
        lastYtBlock = now
        Diag.lastBlock = "youtube $hit"; Diag.lastBlockAt = now
        if (ytStreak >= 3) { ytStreak = 0; performGlobalAction(GLOBAL_ACTION_HOME) }
        else performGlobalAction(GLOBAL_ACTION_BACK)
        toast("🚫 NafsGuard: YouTube Shorts ব্লক করা আছে")
        return true
    }

    private fun blockReels(now: Long) {
        if (onSearchScreen()) { Diag.lastBlock = "reels-skip: search"; Diag.lastBlockAt = now; return }
        if (now - lastReelBlock < 900) return
        lastReelBlock = now
        awaitTouch = true; awaitSince = now
        reelStreak++
        if (reelStreak >= 3) {
            reelStreak = 0
            performGlobalAction(GLOBAL_ACTION_HOME)
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
        if (now - lastReelToast > 2500) {
            lastReelToast = now
            toast("🚫 NafsGuard: Reels ব্লক করা আছে")
        }
    }
    private fun checkReels(root: AccessibilityNodeInfo, pkg: String): Boolean {
        if ((pkg in fbPkgs || pkg in igPkgs) && onSearchScreen()) return false
        if (!reelEnabled(pkg)) return false
        val now = System.currentTimeMillis()
        if (now - lastReelScan < 150) return false
        lastReelScan = now
        if (awaiting(now)) return false
        if (now < liteGraceUntil) return false
        if (storyOrInbox(root, pkg)) return false
        val rs = ruleSignal(root, pkg)
        if (rs == "skip") return false
        val col = actionColumn(root) || (pkg in igPkgs && geomColumn(root))
        val hit: String? = rs ?: reelSignal(root, pkg) ?: (if (col) "col:viewer" else null)
        Diag.reelPkg = pkg; Diag.reelHit = hit ?: "-"; Diag.reelAt = now
        if (hit == null) {
            weakHits = 0
            if (now - lastReelBlock > 8000) reelStreak = 0
            return false
        }
        if (hit.startsWith("top:") || hit.startsWith("col:")) {
            if (now - lastWeakAt > 2500) weakHits = 0
            lastWeakAt = now
            weakHits++
            if (weakHits < 2) return false
        }
        Diag.lastBlock = pkg.substringAfterLast('.') + " " + hit; Diag.lastBlockAt = now
        blockReels(now)
        return true
    }
    private var shotBusy = false
    private var liteSeen = 0
    private var liteLastTop = -1
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val liteLoop = object : Runnable {
        override fun run() {
            try { liteTick() } catch (e: Exception) { Diag.liteErr = "e:" + (e.message ?: "").take(30) }
            handler.postDelayed(this, 800)
        }
    }
    private fun liteTick() {
        if (Build.VERSION.SDK_INT < 30 || shotBusy || warnBusy) return
        if (!Prefs.loggedIn(this)) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) return
        val pkg = rootInActiveWindow?.packageName?.toString()
        val on = pkg != null && ((pkg in fbPkgs && Prefs.fbReel(this)) ||
            (pkg == "com.instagram.lite" && Prefs.igReel(this)))
        if (!on) { liteSeen = 0; viewerSeen = 0; return }
        ocrPkg = pkg!!
        shotBusy = true
        takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
            override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                try {
                    val hb = r.hardwareBuffer
                    val hw = Bitmap.wrapHardwareBuffer(hb, r.colorSpace)
                    val bmp = hw?.copy(Bitmap.Config.ARGB_8888, false)
                    hb.close()
                    if (bmp == null) { shotBusy = false; Diag.liteErr = "bmp null"; return }
                    recognizer.process(InputImage.fromBitmap(bmp, 0))
                        .addOnSuccessListener { t ->
                            shotBusy = false
                            try { liteEvaluate(t, bmp.width, bmp.height); bmp.recycle() } catch (e: Exception) { try { bmp.recycle() } catch(ex: Exception){} }
                        }
                        .addOnFailureListener { e ->
                            shotBusy = false
                            Diag.liteErr = "ocr:" + (e.message ?: "").take(30)
                            try { bmp.recycle() } catch(ex: Exception){}
                        }
                } catch (e: Exception) {
                    shotBusy = false
                    Diag.liteErr = "shot:" + (e.message ?: "").take(30)
                }
            }
            override fun onFailure(code: Int) { shotBusy = false; Diag.liteErr = "shot-fail:$code" }
        })
    }
    private fun liteEvaluate(t: com.google.mlkit.vision.text.Text, w: Int, h: Int) {
        val now = System.currentTimeMillis()
        var found = false
        var foundTop = -1
        val topLines = ArrayList<String>()
        var moreEnd = false
        var follow = false
        var upNext = false
        var addComment = false
        var numRightCount = 0
        var notPlayer = false
        for (b in t.textBlocks) for (ln in b.lines) {
            val box = ln.boundingBox ?: continue
            val raw = ln.text.trim()
            val txt = raw.lowercase()
            if (notPlayerLines.any { txt.startsWith(it) }) notPlayer = true
            if (box.top < h * 25 / 100 && topLines.size < 8) topLines.add(txt.take(14))
            if (txt in reelExact && box.top < h * 14 / 100 && box.left < w / 2 && box.width() < w / 2) {
                found = true; foundTop = box.top
            }
            if (box.top > h * 55 / 100) {
                if (!txt.contains("see more") && (txt == "more" || txt.endsWith("... more") ||
                        txt.endsWith("… more") || txt.endsWith("...more"))) moreEnd = true
                if (txt.startsWith("follow") && box.left > w * 40 / 100) follow = true
                if (txt.startsWith("up next")) upNext = true
                if (txt.startsWith("add a comment")) addComment = true
            }
            if (box.left > w * 80 / 100 && box.top > h * 40 / 100 && raw.length <= 5 && numRegex.matches(raw)) numRightCount++
        }
        val viewer = !notPlayer && moreEnd &&
            ((numRightCount >= 2) || upNext || (addComment && numRightCount >= 1) || (follow && numRightCount >= 1))
        Diag.liteOcr = (if (viewer) "[VIEWER] " else "") + (if (topLines.isEmpty()) "-" else topLines.joinToString("|"))
        Diag.liteOcrAt = now

        var safeScreen = false
        for (b in t.textBlocks) for (ln in b.lines) {
            val box = ln.boundingBox ?: continue
            val txt = ln.text.trim().lowercase()
            if (box.top < h * 22 / 100 && (txt == "messages" || txt.startsWith("messages"))) safeScreen = true
            if (txt.startsWith("your note") || txt.startsWith("share a note") || txt.startsWith("reacted")) safeScreen = true
            if (txt.startsWith("send message") && box.top > h * 70 / 100) safeScreen = true
        }
        if (safeScreen || now < liteGraceUntil || awaiting(now)) { liteSeen = 0; viewerSeen = 0; return }

        if (viewer) {
            viewerSeen++
            if (viewerSeen >= 2) {
                viewerSeen = 0
                liteSeen = 0
                Diag.reelPkg = ocrPkg; Diag.reelHit = "ocr:viewer"; Diag.reelAt = now
                Diag.lastBlock = ocrPkg.substringAfterLast('.') + " ocr:viewer"; Diag.lastBlockAt = now
                blockReels(now)
                return
            }
        } else viewerSeen = 0
        if (!found) { liteSeen = 0; return }
        if (liteSeen > 0 && Math.abs(foundTop - liteLastTop) < h * 2 / 100) liteSeen++ else liteSeen = 1
        liteLastTop = foundTop
        if (liteSeen >= 2) {
            liteSeen = 0
            Diag.reelPkg = ocrPkg; Diag.reelHit = "ocr:reels"; Diag.reelAt = now
            Diag.lastBlock = ocrPkg.substringAfterLast('.') + " ocr:reels"; Diag.lastBlockAt = now
            blockReels(now)
        }
    }
    private fun scanOnce() {
        if (!Prefs.loggedIn(this) || overlay != null) return
        Diag.loopAt = System.currentTimeMillis()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) return
        val root = rootInActiveWindow
        if (root == null) { Diag.rootNull++; return }
        val pkg = root.packageName?.toString() ?: return
        try { bankCheck(pkg) } catch (x: Throwable) {}
        if (pkg != packageName) { Diag.pkg = pkg; Diag.watched = shouldScan(pkg) }
        if (pkg != packageName && Prefs.linkBlock(this)) {
            try { root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { checkInput(it, pkg) } } catch (e: Throwable) {}
        }
        if (checkReels(root, pkg)) return
        if (!shouldScan(pkg)) return
        scanPageText(root, pkg)
    }
    private fun collectText(n: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int, count: IntArray) {
        if (n == null || count[0] > 700 || depth > 40) return
        count[0]++
        if (n.isVisibleToUser && !n.isPassword && !n.isEditable) {
            n.text?.let { sb.append(it).append('\n') }
            n.contentDescription?.let { sb.append(it).append('\n') }
        }
        for (i in 0 until n.childCount) collectText(n.getChild(i), sb, depth + 1, count)
    }
    private fun scanPageText(root: AccessibilityNodeInfo, pkg: String) {
        val sb = StringBuilder()
        val cnt = intArrayOf(0)
        collectText(root, sb, 0, cnt)
        linkOnScreen = Prefs.linkBlock(this) && LinkBlock.hasBlockedLink(sb.toString())
        if (inNafsChat(pkg)) { Diag.chatMode = "NafsGuard চ্যাট (ছাড়)"; Diag.textBad = 0; Diag.textAt = System.currentTimeMillis(); return }
        // মেসেজিং অ্যাপ: ইনবক্সের তালিকায় কিছুই ধরা হবে না; চ্যাট খোলা থাকলে শুধু মেসেজের ফ্রেমে বাজে শব্দ এলে ব্যাক
        val cm = try { chatMode(root, pkg) } catch (e: Throwable) { CHAT_NONE }
        Diag.chatMode = when (cm) { CHAT_INBOX -> "ইনবক্স (স্ক্যান বন্ধ)"; CHAT_OPEN -> "চ্যাট খোলা"; else -> "-" }
        if (cm == CHAT_INBOX) { Diag.textBad = 0; Diag.textAt = System.currentTimeMillis(); return }
        if (cm == CHAT_OPEN) { scanChatFrame(root, pkg); return }
        val bad = Guard.badCount(this, sb.toString())
        Diag.textNodes = cnt[0]; Diag.textChars = sb.length; Diag.textBad = bad; Diag.textAt = System.currentTimeMillis()
        if (bad >= 2 && !((pkg in fbPkgs || pkg in igPkgs) && onSearchScreen())) showWarning(pkg)
    }
    // ---------- ইনবক্স বনাম খোলা চ্যাট ----------
    private val CHAT_NONE = 0
    private val CHAT_INBOX = 1
    private val CHAT_OPEN = 2
    private var lastChatBackAt = 0L
    // শুধু মেসেজিংয়ের অ্যাপ: এখানে কম্পোজার (নিচের লেখার বক্স) না থাকলে সেটা ইনবক্স/তালিকা
    private val chatApps = setOf(
        "com.facebook.orca", "com.facebook.mlite", "com.whatsapp", "com.whatsapp.w4b",
        "org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.plus", "org.thunderdog.challegram",
        "com.viber.voip", "com.imo.android.imoim", "org.thoughtcrime.securesms", "jp.naver.line.android",
        "com.snapchat.android", "com.skype.raider", "com.google.android.apps.messaging"
    )
    /**
     * CHAT_OPEN  : চ্যাট খোলা (নিচে মেসেজ লেখার বক্স আছে)
     * CHAT_INBOX : মেসেজিং অ্যাপের ইনবক্স/তালিকা, বা Instagram-এর DM ইনবক্স
     * CHAT_NONE  : সাধারণ স্ক্রিন (ফিড ইত্যাদি) — আগের মতোই স্ক্যান হবে
     */
    private fun chatMode(root: AccessibilityNodeInfo, pkg: String): Int {
        val dedicated = pkg in chatApps
        val mixed = pkg in igPkgs || pkg in fbPkgs
        if (!dedicated && !mixed) return CHAT_NONE
        val h = resources.displayMetrics.heightPixels
        var composer = false
        var inboxHint = false
        val cnt = intArrayOf(0)
        val r = Rect()
        fun walk(n: AccessibilityNodeInfo?, d: Int) {
            if (n == null || cnt[0] > 1500 || d > 40 || composer) return
            cnt[0]++
            if (n.isVisibleToUser) {
                val id = n.viewIdResourceName?.lowercase() ?: ""
                if (n.isEditable && !n.isPassword) {
                    n.getBoundsInScreen(r)
                    // কিবোর্ড খোলা থাকলেও বক্সটা স্ক্রিনের ৩০%-এর নিচে থাকে; ইনবক্সের সার্চ বক্স থাকে ওপরে
                    if (r.top > h * 30 / 100) {
                        var hint = ""
                        if (Build.VERSION.SDK_INT >= 26) hint = n.hintText?.toString() ?: ""
                        val sx = (id + " " + hint + " " + (n.text?.toString() ?: "") + " " +
                            (n.contentDescription?.toString() ?: "")).lowercase()
                        val isSearch = sx.contains("search") || sx.contains("খুঁজ") || sx.contains("সার্চ")
                        val isComment = sx.contains("comment") || sx.contains("মন্তব্য") || sx.contains("কমেন্ট")
                        val isMsg = sx.contains("message") || sx.contains("মেসেজ") || sx.contains("বার্তা") ||
                            sx.contains("composer") || sx.contains("entry") || sx.contains("chat")
                        if (!isSearch && !isComment && (dedicated || isMsg)) { composer = true; return }
                    }
                }
                if (mixed && pkg in igPkgs && inboxIds.any { id.contains(it) }) inboxHint = true
                if (mixed && pkg in fbPkgs) {
                    // Facebook/Lite: ওপরের বারের Messenger/Chats ট্যাব সিলেক্ট থাকলে সেটা ইনবক্স
                    n.getBoundsInScreen(r)
                    if (r.top < h * 30 / 100 && isSelectedNode(n)) {
                        val lb = ((n.contentDescription?.toString() ?: "") + " " + (n.text?.toString() ?: "")).lowercase().trim()
                        if (lb.length <= 40 && (lb.startsWith("messenger") || lb.startsWith("messages") || lb.startsWith("chats") ||
                                lb.startsWith("চ্যাট") || lb.startsWith("মেসেজ") || lb.startsWith("মেসেঞ্জার"))) inboxHint = true
                    }
                }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
        }
        walk(root, 0)
        return when {
            composer -> CHAT_OPEN
            dedicated -> CHAT_INBOX
            inboxHint -> CHAT_INBOX
            else -> CHAT_NONE
        }
    }
    // চ্যাটের ফ্রেমের (মেসেজের জায়গা) লেখা; ওপরের হেডার (নাম/ছবি) বাদ
    private fun collectChatFrame(n: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int, count: IntArray, top: Int) {
        if (n == null || count[0] > 900 || depth > 40) return
        count[0]++
        if (n.isVisibleToUser && !n.isPassword && !n.isEditable) {
            val r = Rect()
            n.getBoundsInScreen(r)
            if (r.top >= top) {
                n.text?.let { sb.append(it).append('\n') }
                n.contentDescription?.let { sb.append(it).append('\n') }
            }
        }
        for (i in 0 until n.childCount) collectChatFrame(n.getChild(i), sb, depth + 1, count, top)
    }
    private fun scanChatFrame(root: AccessibilityNodeInfo, pkg: String) {
        val h = resources.displayMetrics.heightPixels
        val sb = StringBuilder()
        collectChatFrame(root, sb, 0, intArrayOf(0), h * 12 / 100)
        val bad = Guard.badCount(this, sb.toString())
        Diag.textBad = bad; Diag.textChars = sb.length; Diag.textAt = System.currentTimeMillis()
        if (bad < 1) return
        val now = System.currentTimeMillis()
        if (onSearchScreen()) return
        if (now - lastChatBackAt < 1000) return
        lastChatBackAt = now
        Diag.lastBlock = pkg.substringAfterLast('.') + " chat-back"; Diag.lastBlockAt = now
        performGlobalAction(GLOBAL_ACTION_BACK)
        toast("🚫 NafsGuard: চ্যাটে নিষিদ্ধ শব্দ, ব্যাক করা হলো")
    }
    private var lastHideAt = 0L
    private fun isHideLabel(n: AccessibilityNodeInfo): Boolean {
        val t = ((n.contentDescription?.toString() ?: "") + " " + (n.text?.toString() ?: "")).trim().lowercase()
        if (t.isEmpty() || t.length > 24) return false
        return t.contains("hide") || t.contains("লুকান") || t.contains("লুকিয়ে") || t.contains("সরান") ||
            t.contains("close") || t.contains("dismiss") || t.contains("not interested") ||
            t == "x" || t == "✕" || t == "×" || t == "বন্ধ করুন"
    }
    private fun findHideButtons(n: AccessibilityNodeInfo?, out: MutableList<AccessibilityNodeInfo>, depth: Int, cnt: IntArray) {
        if (n == null || depth > 30 || cnt[0] > 600) return
        cnt[0]++
        if (n.isVisibleToUser && isHideLabel(n)) out.add(n)
        for (i in 0 until n.childCount) findHideButtons(n.getChild(i), out, depth + 1, cnt)
    }
    private fun findBadNodes(n: AccessibilityNodeInfo?, out: MutableList<AccessibilityNodeInfo>, depth: Int, cnt: IntArray) {
        if (n == null || depth > 40 || cnt[0] > 700) return
        cnt[0]++
        if (n.isVisibleToUser && !n.isPassword && !n.isEditable) {
            val t = (n.text?.toString() ?: "") + " " + (n.contentDescription?.toString() ?: "")
            if (t.isNotBlank() && Guard.isBad(this, t)) out.add(n)
        }
        for (i in 0 until n.childCount) findBadNodes(n.getChild(i), out, depth + 1, cnt)
    }
    private fun clickNode(n: AccessibilityNodeInfo): Boolean {
        var x: AccessibilityNodeInfo? = n
        var up = 0
        while (x != null && up < 5) {
            if (x.isClickable && x.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            x = x.parent
            up++
        }
        return false
    }
    // বাজে লেখাওয়ালা পোস্ট লুকানোর ৩ ধাপ (একটা না মিললে পরেরটা):
    //  ১) পোস্টের ❌ বাটন, যার নামে hide/লুকান/close ইত্যাদি আছে
    //  ২) নাম না থাকলে: পোস্টের হেডারের ডান পাশের ছোট ক্লিকযোগ্য বাটন (সবচেয়ে ডানেরটা = ❌ বা "...")
    //  ৩) "..." চাপা পড়ে মেনু খুললে মেনুর "Hide post / Hide ad / পোস্ট লুকান" আইটেমে চাপ (menuHideUntil দিয়ে)
    private var menuHideUntil = 0L
    private var lastHideToast = 0L
    private fun isMenuHideItem(n: AccessibilityNodeInfo): Boolean {
        val t = ((n.text?.toString() ?: "") + " " + (n.contentDescription?.toString() ?: "")).trim().lowercase()
        if (t.isEmpty() || t.length > 40) return false
        if (t.startsWith("hide all") || t.startsWith("hide posts from") || t.contains("সব")) return false
        return t.startsWith("hide post") || t.startsWith("hide ad") || t == "hide" || t.startsWith("hide this") ||
            t.startsWith("পোস্ট লুকান") || t.startsWith("বিজ্ঞাপন লুকান") || t.startsWith("লুকান") || t.startsWith("এই পোস্ট লুকান")
    }
    private fun findMenuHide(n: AccessibilityNodeInfo?, depth: Int, cnt: IntArray): AccessibilityNodeInfo? {
        if (n == null || depth > 40 || cnt[0] > 1500) return null
        cnt[0]++
        if (n.isVisibleToUser && isMenuHideItem(n)) return n
        for (i in 0 until n.childCount) {
            val f = findMenuHide(n.getChild(i), depth + 1, cnt)
            if (f != null) return f
        }
        return null
    }
    // "..." মেনু খোলা থাকলে তার "Hide post" আইটেম চাপে
    private fun clickMenuHide(root: AccessibilityNodeInfo): Boolean {
        val now = System.currentTimeMillis()
        if (menuHideUntil < now) return false
        val item = findMenuHide(root, 0, intArrayOf(0)) ?: return false
        if (clickNode(item)) {
            menuHideUntil = 0L
            Diag.lastBlock = "fb hide post (menu)"; Diag.lastBlockAt = now
            Diag.hideNote = ""
            return true
        }
        return false
    }
    private fun smallRightButtons(n: AccessibilityNodeInfo?, out: MutableList<AccessibilityNodeInfo>, depth: Int,
                                  cnt: IntArray, w: Int, h: Int, maxPx: Int) {
        if (n == null || depth > 30 || cnt[0] > 700) return
        cnt[0]++
        val cls0 = n.className?.toString() ?: ""
        if (n.isVisibleToUser && (n.isClickable || cls0.contains("ImageView") || cls0.contains("Button"))) {
            val r = Rect()
            n.getBoundsInScreen(r)
            if (r.width() in 1..maxPx && r.height() in 1..maxPx && r.left > w * 70 / 100 && r.top > h * 15 / 100) out.add(n)
        }
        for (i in 0 until n.childCount) smallRightButtons(n.getChild(i), out, depth + 1, cnt, w, h, maxPx)
    }
    private fun describeNode(n: AccessibilityNodeInfo): String {
        val r = Rect(); n.getBoundsInScreen(r)
        val nm = ((n.contentDescription?.toString() ?: "") + "|" + (n.text?.toString() ?: "")).trim('|', ' ')
        val cls = (n.className?.toString() ?: "?").substringAfterLast('.')
        return (if (nm.isEmpty()) cls else nm).take(18) + "@" + r.left + "," + r.top
    }
    private fun hideBadFbPost(root: AccessibilityNodeInfo): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastHideAt < 1500) return false
        val bads = ArrayList<AccessibilityNodeInfo>()
        findBadNodes(root, bads, 0, intArrayOf(0))
        if (bads.isEmpty()) return false
        val dm = resources.displayMetrics
        val sw = dm.widthPixels
        val sh = dm.heightPixels
        val maxPx = (72 * dm.density).toInt()
        val r = Rect()
        var note = ""
        for (bn in bads) {
            val br = Rect()
            bn.getBoundsInScreen(br)
            var anc: AccessibilityNodeInfo? = bn.parent
            var level = 0
            while (anc != null && level < 12) {
                // ধাপ ১: নাম-ওয়ালা hide বাটন
                val btns = ArrayList<AccessibilityNodeInfo>()
                findHideButtons(anc, btns, 0, intArrayOf(0))
                if (btns.isNotEmpty()) {
                    var best: AccessibilityNodeInfo? = null
                    var bestScore = Int.MAX_VALUE
                    for (b in btns) {
                        b.getBoundsInScreen(r)
                        val dy = br.centerY() - r.centerY()
                        val score = if (dy >= -120) Math.abs(dy) else 100000 + Math.abs(dy)
                        if (score < bestScore) { bestScore = score; best = b }
                    }
                    if (best != null) {
                        lastHideAt = now
                        if (clickNode(best)) {
                            Diag.lastBlock = "fb hide post"; Diag.lastBlockAt = now
                            Diag.hideNote = ""
                            return true
                        }
                        note = "নামওয়ালা বাটন পেয়েছি কিন্তু চাপ কাজ করেনি: " + describeNode(best)
                    }
                    break
                }
                // ধাপ ২: নাম নেই — হেডারের ডানের ছোট বাটন
                val cands = ArrayList<AccessibilityNodeInfo>()
                smallRightButtons(anc, cands, 0, intArrayOf(0), sw, sh, maxPx)
                if (cands.isNotEmpty()) {
                    var rowY = Int.MIN_VALUE
                    for (c in cands) {
                        c.getBoundsInScreen(r)
                        if (r.centerY() <= br.centerY() + 40 && r.centerY() > rowY) rowY = r.centerY()
                    }
                    if (rowY != Int.MIN_VALUE) {
                        var pick: AccessibilityNodeInfo? = null
                        var pickLeft = -1
                        var rowCount = 0
                        for (c in cands) {
                            c.getBoundsInScreen(r)
                            if (Math.abs(r.centerY() - rowY) <= 50) {
                                rowCount++
                                if (r.left > pickLeft) { pickLeft = r.left; pick = c }
                            }
                        }
                        // পোস্টের হেডারে "..." ও ❌ দুটো বাটন একই সারিতে থাকে। একটাই থাকলে (যেমন নিচের রিঅ্যাকশন আইকন) চাপা হবে না
                        if (rowCount < 2 && pick != null) {
                            // শুধু "..." আছে (❌ নেই): হেডারের "..." হলে চাপা হবে, তারপর মেনুর Hide post খোঁজা হবে।
                            // নিচের লাইক/রিঅ্যাকশন আইকন ভুলে ধরা এড়াতে: বাজে লেখার ওপরে ও কাছে থাকতে হবে, নামে react/like/comment/share থাকা চলবে না
                            pick!!.getBoundsInScreen(r)
                            val pnm = ((pick!!.contentDescription?.toString() ?: "") + " " + (pick!!.text?.toString() ?: "")).lowercase()
                            val okPos = r.centerY() <= br.top + 20 && br.top - r.centerY() <= 600
                            val badName = listOf("react", "like", "comment", "share", "লাইক", "কমেন্ট", "শেয়ার").any { pnm.contains(it) }
                            if (!okPos || badName) pick = null
                        }
                        if (pick != null) {
                            lastHideAt = now
                            val pd = describeNode(pick)
                            if (clickNode(pick)) {
                                // যদি এটা "..." হয়ে থাকে তবে মেনু খুলবে; ৫ সেকেন্ড মেনুর Hide আইটেম খোঁজা হবে
                                menuHideUntil = now + 5000
                                Diag.lastBlock = "fb hide: ডানের বাটন চাপা ($pd)"; Diag.lastBlockAt = now
                                Diag.hideNote = "নামহীন ডানের বাটন চাপা হয়েছে: $pd"
                                Diag.hideNoteAt = now
                                return true
                            }
                            note = "ডানের বাটন পেয়েছি কিন্তু চাপ কাজ করেনি: $pd"
                        }
                    }
                }
                anc = anc.parent
                level++
            }
        }
        if (note.isEmpty()) {
            try {
                val names = ArrayList<String>()
                var a: AccessibilityNodeInfo? = bads[0].parent
                var lv = 0
                while (a != null && lv < 8 && names.size < 8) {
                    fun grab(x: AccessibilityNodeInfo?, d: Int) {
                        if (x == null || d > 6 || names.size >= 8) return
                        if (x.isClickable) names.add(describeNode(x))
                        for (i in 0 until x.childCount) grab(x.getChild(i), d + 1)
                    }
                    grab(a, 0)
                    a = a.parent; lv++
                }
                note = "বাটন পাইনি; আশেপাশের ক্লিকযোগ্য: " + names.distinct().joinToString(" ; ")
            } catch (e: Throwable) {}
        }
        Diag.hideNote = note; Diag.hideNoteAt = now
        return false
    }
    private fun blurBitmap(src: Bitmap): Bitmap {
        val sw = maxOf(1, src.width / 28)
        val sh = maxOf(1, src.height / 28)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val tiny = Bitmap.createScaledBitmap(small, maxOf(1, sw / 2), maxOf(1, sh / 2), true)
        return Bitmap.createScaledBitmap(tiny, maxOf(1, src.width / 4), maxOf(1, src.height / 4), true)
    }
    private fun showWarning(pkg: String) {
        if (overlay != null || warnBusy) return
        if (Build.VERSION.SDK_INT >= 30) {
            warnBusy = true
            try {
                takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                        var blurred: Bitmap? = null
                        try {
                            val hb = r.hardwareBuffer
                            val hw = Bitmap.wrapHardwareBuffer(hb, r.colorSpace)
                            val bmp = hw?.copy(Bitmap.Config.ARGB_8888, false)
                            hb.close()
                            if (bmp != null) {
                                blurred = blurBitmap(bmp)
                                bmp.recycle()
                            }
                        } catch (e: Exception) {}
                        warnBusy = false
                        buildWarning(pkg, blurred)
                    }
                    override fun onFailure(code: Int) { warnBusy = false; buildWarning(pkg, null) }
                })
            } catch (e: Exception) {
                warnBusy = false
                buildWarning(pkg, null)
            }
        } else {
            buildWarning(pkg, null)
        }
    }
    private fun buildWarning(pkg: String, blurred: Bitmap?) {
        if (overlay != null) return
        val c: Context = this
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val card = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val p = Ui.dp(c, 24); setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = Ui.dp(c, 20).toFloat()
            }
        }
        card.addView(ImageView(c).apply {
            setImageResource(android.R.drawable.ic_dialog_alert)
            setColorFilter(Color.parseColor("#C62828"))
            layoutParams = LinearLayout.LayoutParams(Ui.dp(c, 72), Ui.dp(c, 72))
        })
        card.addView(Ui.text(c, "আল্লাহকে ভয় করুন।", 22f, true, Color.parseColor("#C62828"))
            .apply { gravity = Gravity.CENTER })
        card.addView(Ui.text(c, "আপাতত ফোনটা রেখে একটু পানি খান বা হাঁটাচলা করুন।", 16f)
            .apply { gravity = Gravity.CENTER })
        card.addView(Ui.button(c, "বন্ধ করুন") { dismissWarning(pkg) })
        val m = Ui.dp(c, 28)
        val root = FrameLayout(c).apply {
            isClickable = true
            if (blurred != null) {
                setBackgroundColor(Color.BLACK)
                addView(ImageView(c).apply {
                    scaleType = ImageView.ScaleType.FIT_XY
                    setImageBitmap(blurred)
                }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                addView(View(c).apply { setBackgroundColor(Color.parseColor("#59000000")) },
                    FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            } else {
                setBackgroundColor(Color.parseColor("#E6101010"))
            }
            addView(card, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
            ).apply { setMargins(m, 0, m, 0) })
        }
        val lp = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        try {
            wm.addView(root, lp)
            overlay = root
            playWarnAudio()
        } catch (e: Exception) {
            toast("🚫 নিষিদ্ধ শব্দ, আল্লাহকে ভয় করুন")
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }
    private var warnPlayer: MediaPlayer? = null
    // বাজে কিছু ধরা পড়লে ওয়ার্নিং স্ক্রিনের সাথে অডিও বাজবে; স্ক্রিন বন্ধ হলে অডিও থামবে
    private fun playWarnAudio() {
        stopWarnAudio()
        try {
            val mp = MediaPlayer.create(this, R.raw.warn_audio) ?: return
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setOnCompletionListener { stopWarnAudio() }
            mp.start()
            warnPlayer = mp
        } catch (e: Exception) {}
    }
    private fun stopWarnAudio() {
        val mp = warnPlayer ?: return
        warnPlayer = null
        try { if (mp.isPlaying) mp.stop() } catch (e: Exception) {}
        try { mp.release() } catch (e: Exception) {}
    }
    private fun removeOverlay() {
        stopWarnAudio()
        val v = overlay ?: return
        overlay = null
        try { (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Exception) {}
    }
    private fun canKill(pkg: String): Boolean {
        val p = pkg.lowercase()
        return pkg != packageName && pkg != "android" && !p.contains("launcher") &&
            !p.contains("systemui") && !p.contains("inputmethod") && !p.contains("settings")
    }
    private fun dismissWarning(pkg: String) {
        removeOverlay()
        performGlobalAction(GLOBAL_ACTION_HOME)
        if (!canKill(pkg)) return
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        for (delay in longArrayOf(700, 1500, 2500)) {
            handler.postDelayed({
                try { am.killBackgroundProcesses(pkg) } catch (e: Exception) {}
            }, delay)
        }
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    override fun onInterrupt() {}
}
