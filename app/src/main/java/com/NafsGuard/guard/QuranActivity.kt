package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

/**
 * কুরআন ও হাদিস পাঠ: assets/quran.html অ্যাপের ভেতরেই খোলে।
 * সুরক্ষার জন্য অন্য কোনো পেজে যাওয়া আটকানো থাকে।
 */
class QuranActivity : Activity() {

    private val page by lazy { if (intent?.getStringExtra("page") == "dua") "dua.html" else "quran.html" }
    private val home by lazy { "https://appassets.androidplatform.net/$page" }
    private lateinit var web: WebView
    private lateinit var bar: ProgressBar

    private fun online(): Boolean = try {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        cm.activeNetworkInfo?.isConnected == true
    } catch (e: Throwable) { true }

    private fun allowed(host: String?) = host == "appassets.androidplatform.net"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Trial.block(this)) return
        Ui.bars(this)
        if (!Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        val c: Context = this
        val bn = Prefs.language(c) != "en"

        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; background = Ui.bg() }

        // উপরের বার: ফিরুন | কুরআন | রিফ্রেশ
        val top = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(Ui.dp(c, 8), Ui.dp(c, 8), Ui.dp(c, 8), Ui.dp(c, 8))
        }
        fun circle(icon: String, rotate: Float, onClick: () -> Unit) = ImageView(c).apply {
            setImageResource(if (icon == "back") R.drawable.ic_arrow_forward else R.drawable.ic_refresh)
            setColorFilter(Ui.NEON); rotation = rotate
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val ip = Ui.dp(c, 10); setPadding(ip, ip, ip, ip)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE) }
            setOnClickListener { onClick() }
        }
        top.addView(circle("back", 180f) { LastPage.clear(this@QuranActivity); finish() }, LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)))
        top.addView(TextView(c).apply {
            text = if (bn) "কুরআন ও হাদিস পাঠ" else "Quran & Hadith"; textSize = 19f; setTextColor(Ui.NEON); typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(circle("refresh", 0f) { web.loadUrl(home) }, LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)))
        // পেজের নিজের হেডারই থাকবে, তাই অ্যাপের আলাদা উপরের বার দেখানো হয় না

        bar = ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = android.content.res.ColorStateList.valueOf(Ui.NEON)
            visibility = android.view.View.GONE
        }
        root.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 3)))

        web = WebView(c).apply {
            setBackgroundColor(Ui.BG_TOP)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true                       // সাইটের নিজের সেটিংস (ফন্ট, অনুবাদ ইত্যাদি) মনে রাখতে
                mediaPlaybackRequiresUserGesture = false       // তিলাওয়াত একটার পর একটা চলতে
                cacheMode = if (online()) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
                allowFileAccess = false
                allowContentAccess = false
            }
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): android.webkit.WebResourceResponse? {
                    if (!allowed(request.url.host) || request.url.path != "/$page") return null
                    return android.webkit.WebResourceResponse("text/html", "utf-8", assets.open(page))
                }

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (allowed(request.url.host)) return false
                    Toast.makeText(c, if (bn) "এখানে শুধু কুরআনের সাইট খোলা যায়" else "Only the Quran site can be opened here", Toast.LENGTH_SHORT).show()
                    return true
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (!request.isForMainFrame) return
                    val msg = if (bn) "ইন্টারনেট সংযোগ নেই। সংযোগ চালু করে ওপরের রিফ্রেশ বাটন চাপুন।" else "No internet connection. Turn it on and tap refresh above."
                    view.loadDataWithBaseURL(null,
                        "<html><body style='background:#04150F;color:#9DBBAA;font-family:sans-serif;text-align:center;padding:48px 24px;font-size:17px'>$msg</body></html>",
                        "text/html", "utf-8", null)
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    bar.progress = newProgress
                    bar.visibility = if (newProgress in 1..99) android.view.View.VISIBLE else android.view.View.GONE
                }
            }
        }
        root.addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        web.loadUrl(home)
    }

    override fun onStart() {
        super.onStart()
        Session.started++
    }

    override fun onResume() {
        super.onResume()
        // হোমে গিয়ে ফিরলে সেশন শেষ হয়ে গেলে আগের মতো লগইন/পিনে ফেরত যাওয়া
        if (!Session.unlocked) finish() else if (page == "quran.html") LastPage.set(this, "quran")
    }

    override fun onStop() {
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else { LastPage.clear(this); super.onBackPressed() }
    }

    override fun onDestroy() {
        if (::web.isInitialized) {
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }
}
