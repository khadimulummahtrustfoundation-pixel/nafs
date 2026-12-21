package com.NafsGuard.guard

import android.app.*
import android.app.role.RoleManager
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*

/** ডিফল্ট ব্রাউজার সংক্রান্ত কাজ */
object Browsers {
    private fun web() = Intent(Intent.ACTION_VIEW, Uri.parse("http://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)

    fun isDefault(c: Context) =
        c.packageManager.resolveActivity(web(), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == c.packageName

    fun askDefault(a: Activity) {
        try {
            Session.keep = true
            if (Build.VERSION.SDK_INT >= 29)
                a.startActivityForResult(a.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_BROWSER), 777)
            else a.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        } catch (e: Exception) {}
    }

    private var list: Set<String> = emptySet()
    private var at = 0L
    fun isOther(c: Context, pkg: String): Boolean {
        if (System.currentTimeMillis() - at > 60000) {
            list = c.packageManager.queryIntentActivities(web(), PackageManager.MATCH_ALL)
                .map { it.activityInfo.packageName }.toSet() - c.packageName
            at = System.currentTimeMillis()
        }
        return pkg in list
    }
}

class SafeBrowserActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var bar: ProgressBar
    private val approved = HashSet<String>()
    private var dialog: Dialog? = null
    private val trusted = listOf("google.com", "youtube.com", "youtu.be", "facebook.com", "fb.com",
        "wikipedia.org", "quran.com", "gov.bd", "nafsguard.netlify.app")
    private val home = "https://www.google.com/?safe=active"

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun round(color: String, r: Int) = GradientDrawable().apply {
        setColor(Color.parseColor(color)); cornerRadius = dp(r).toFloat()
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun label(t: String, size: Float, color: String) = TextView(this).apply {
        text = t; textSize = size; setTextColor(Color.parseColor(color)); gravity = Gravity.CENTER
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        Ui.bars(this)
        address = EditText(this).apply {
            hint = "ঠিকানা বা সার্চ লিখুন"; isSingleLine = true; textSize = 15f
            setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#8AA497"))
            background = round("#173327", 22); setPadding(dp(16), dp(10), dp(16), dp(10))
            imeOptions = EditorInfo.IME_ACTION_GO; inputType = 0x11; setSelectAllOnFocus(true)
            setOnEditorActionListener { _, _, _ -> go(text.toString()); true }
        }
        bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        web = WebView(this)
        web.settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true
            builtInZoomControls = true; displayZoomControls = false
            useWideViewPort = true; loadWithOverviewMode = true
            allowFileAccess = false; allowContentAccess = false
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = !allowed(r.url)
            override fun onPageStarted(v: WebView, url: String, icon: android.graphics.Bitmap?) {
                if (!allowed(Uri.parse(url))) v.stopLoading()
                else if (!address.isFocused) address.setText(url)
            }
            // পেজের ভেতরের ব্লক করা ডোমেইন
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest) =
                if (blocked(r.url.host ?: "")) WebResourceResponse("text/plain", "utf-8", "".byteInputStream()) else null
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView, p: Int) {
                bar.progress = p; bar.alpha = if (p == 100) 0f else 1f
            }
        }
        web.setDownloadListener { url, agent, disposition, mime, _ -> askDownload(url, agent, disposition, mime) }

        fun icon(t: String, onClick: () -> Unit) = label(t, 22f, "#2FE58A").apply { setOnClickListener { onClick() } }
        val top = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(4), dp(8), dp(4), dp(4))
            addView(icon("✕") { finish() })
            addView(address, LinearLayout.LayoutParams(0, -2, 1f))
            addView(icon("⟳") { web.reload() })
        }
        val bottom = LinearLayout(this).apply {
            listOf<Pair<String, () -> Unit>>(
                "‹" to { if (web.canGoBack()) web.goBack() },
                "›" to { if (web.canGoForward()) web.goForward() },
                "⌂" to { go(home) },
                "⬇" to { try { startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) } catch (e: Exception) {} },
                "🧹" to { web.clearCache(true); web.clearHistory(); toast("cache ও হিস্ট্রি মুছা হয়েছে") }
            ).forEach { (t, f) -> addView(icon(t, f), LinearLayout.LayoutParams(0, -2, 1f)) }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#0F231A"))
            fitsSystemWindows = true; isFocusableInTouchMode = true
            addView(top); addView(bar, -1, dp(3)); addView(web, LinearLayout.LayoutParams(-1, 0, 1f)); addView(bottom)
        })
        go(intent?.dataString ?: home)
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); i.dataString?.let { go(it) } }

    private fun go(input: String) {
        val t = input.trim()
        val url = when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            '.' in t && ' ' !in t -> "https://$t"
            else -> "https://www.google.com/search?safe=active&q=" + Uri.encode(t)
        }
        address.clearFocus()
        if (allowed(Uri.parse(url))) web.loadUrl(url)
    }

    private fun blocked(host: String): Boolean {
        val h = host.lowercase()
        return (Prefs.linkBlock(this) && LinkBlock.isBlockedHost(h)) ||
            (Prefs.domainOn(this) && DomainBlock.matches(h, Prefs.domains(this)))
    }

    private fun mediaSearch(u: String) = Prefs.media(this) && listOf("tbm=isch", "tbm=vid", "udm=2&", "udm=7&",
        "/imghp", "images.google", "bing.com/images", "bing.com/videos", "iax=images", "iax=videos")
        .any { "$u&".contains(it) }

    private fun allowed(u: Uri): Boolean {
        if (u.scheme != "http" && u.scheme != "https") return false
        val h = u.host?.lowercase()?.removePrefix("www.") ?: return false
        if (!Prefs.loggedIn(this)) return true   // মেয়াদ শেষ বা অ্যাক্সেস বন্ধ: সাধারণ ব্রাউজার
        if (blocked(h) || mediaSearch(u.toString())) { warn(h, null); return false }
        if (h in approved || trusted.any { h == it || h.endsWith(".$it") }) return true
        warn(h, u.toString()); return false
    }

    /** url == null হলে পুরো ব্লক; নাহলে সতর্কতা */
    private fun warn(host: String, url: String?) {
        if (dialog?.isShowing == true || isFinishing) return
        val d = Dialog(this)
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = round("#0F231A", 24)
            setPadding(dp(20), dp(20), dp(20), dp(16))
            addView(label("🛡️ Nafs Guard Security Alert", 18f, "#2FE58A"))
            addView(label(host, 13f, "#8AA497"))
            addView(label(if (url == null) "এই সাইটটি ব্লক করা আছে।" else
                "আপনি একটি নতুন লিংকে যাচ্ছেন। এটি ঝুঁকিপূর্ণ হতে পারে।", 15f, "#E4EFE8"))
            addView(label("ফিরে যান", 16f, "#04281C").apply {
                background = round("#2FE58A", 14); setOnClickListener { d.dismiss() }
            })
            if (url != null) addView(label("তবুও প্রবেশ করুন", 15f, "#E4EFE8").apply {
                setOnClickListener { d.dismiss(); approved.add(host); web.loadUrl(url) }
            })
        }
        d.setContentView(card)
        d.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog = d; d.show()
    }

    private fun askDownload(url: String, agent: String, disposition: String, mime: String?) {
        if (!url.startsWith("http")) { toast("এই ধরনের ফাইল ডাউনলোড করা যায় না"); return }
        val name = URLUtil.guessFileName(url, disposition, mime)
        if (listOf(".apk", ".apks", ".xapk", ".apkm").any { name.lowercase().endsWith(it) }) {
            toast("নিরাপত্তার জন্য অ্যাপ (APK) ডাউনলোড বন্ধ"); return
        }
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {
            requestPermissions(arrayOf("android.permission.WRITE_EXTERNAL_STORAGE"), 1)
            toast("অনুমতি দিয়ে আবার ডাউনলোড চাপুন"); return
        }
        AlertDialog.Builder(this).setTitle("ডাউনলোড করবেন?").setMessage(name)
            .setNegativeButton("না", null)
            .setPositiveButton("ডাউনলোড") { _, _ ->
                try {
                    val r = DownloadManager.Request(Uri.parse(url))
                        .setTitle(name).setMimeType(mime)
                        .addRequestHeader("User-Agent", agent)
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
                    CookieManager.getInstance().getCookie(url)?.let { r.addRequestHeader("Cookie", it) }
                    (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(r)
                    toast("ডাউনলোড শুরু হয়েছে")
                } catch (e: Exception) { toast("ডাউনলোড করা গেল না") }
            }.show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (web.canGoBack()) web.goBack() else finish() }

    override fun onStart() { super.onStart(); Session.started++ }
    override fun onResume() { super.onResume(); Session.keep = false }
    override fun onStop() {
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0) Session.unlocked = false
    }
    override fun onDestroy() { dialog?.dismiss(); web.destroy(); super.onDestroy() }
}
