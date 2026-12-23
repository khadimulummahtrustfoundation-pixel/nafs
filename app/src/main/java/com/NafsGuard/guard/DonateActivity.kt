package com.NafsGuard.guard

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

/** "দান করুন": আস-সুন্নাহ ফাউন্ডেশনের ওয়েবসাইট অ্যাপের ভেতরে */
class DonateActivity : Activity() {

    private val home = "https://assunnahfoundation.org/"
    private var web: WebView? = null

    private fun tr(bn: String, en: String) = if (Prefs.language(this) != "en") bn else en

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Trial.block(this)) return
        Ui.bars(this)
        if (!Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }

        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        val w = WebView(this)
        web = w
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView, p: Int) {
                bar.progress = p
                bar.visibility = if (p < 100) View.VISIBLE else View.GONE
            }
        }
        w.webViewClient = object : WebViewClient() {
            // ওয়েব পেজ অ্যাপের ভেতরেই; বিকাশ/ফোন/ইমেইলের মতো লিংক সংশ্লিষ্ট অ্যাপে
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val url = r.url.toString()
                if (url.startsWith("http://") || url.startsWith("https://")) return false
                try {
                    val i = if (url.startsWith("intent:")) Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                        else Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    i.addCategory(Intent.CATEGORY_BROWSABLE)
                    i.component = null
                    i.selector = null
                    Session.keep = true
                    startActivity(i)
                } catch (e: Exception) {
                    Session.keep = false
                    Toast.makeText(this@DonateActivity, tr("অ্যাপটি খোলা গেল না", "Could not open the app"), Toast.LENGTH_SHORT).show()
                }
                return true
            }

            override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) {
                if (r.isForMainFrame) Toast.makeText(this@DonateActivity,
                    tr("পেজ লোড হয়নি, ইন্টারনেট দেখে আবার খুলুন", "Page failed to load, check your internet"), Toast.LENGTH_LONG).show()
            }
        }

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = Ui.bg() }
        root.addView(TextView(this).apply {
            text = "←   " + tr("দান করুন", "Donate"); textSize = 19f
            setTextColor(Ui.NEON); typeface = Ui.tf(context, true)
            val p = Ui.dp(context, 14); setPadding(p, p, p, p)
            setOnClickListener { finish() }
        })
        root.addView(bar, LinearLayout.LayoutParams(-1, Ui.dp(this, 3)))
        root.addView(w, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        w.loadUrl(home)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        val w = web
        if (w != null && w.canGoBack()) w.goBack() else super.onBackPressed()
    }

    override fun onStart() { super.onStart(); Session.started++ }

    override fun onResume() {
        super.onResume()
        Session.keep = false
        if (Access.enforceExpiry(this) || !Prefs.loggedIn(this) || !Session.unlocked) finish()
    }

    override fun onStop() {
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }

    override fun onDestroy() { web?.destroy(); super.onDestroy() }
}
