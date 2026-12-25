package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.io.ByteArrayInputStream

/**
 * কুরআন ও হাদিস: অ্যাপের ভেতরের দুটো HTML পেজ (assets/reader), দুই ট্যাবে।
 * পেজগুলো ভার্চুয়াল https ঠিকানায় লোড হয়; অন্য কোনো পেজে যাওয়া আটকানো থাকে।
 */
class QuranActivity : Activity() {

    private val host = "appassets.androidplatform.net"
    private var files = listOf("quran.html", "hadith.html")
    private var duaOnly = false               // শুধু মাসনূন দুআ পেজ (ট্যাব ছাড়া)
    private val webs = arrayOfNulls<WebView>(2)
    private val tabs = arrayOfNulls<TextView>(2)
    private lateinit var holder: FrameLayout
    private var current = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Trial.block(this)) return
        Ui.bars(this)
        if (!Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        val c: Context = this
        val bn = Prefs.language(c) != "en"

        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(PAGE_BG) }
        val bar = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(Ui.dp(c, 16), Ui.dp(c, 10), Ui.dp(c, 16), Ui.dp(c, 6))
        }
        val names = if (bn) listOf("কুরআন", "হাদিস") else listOf("Quran", "Hadith")
        names.forEachIndexed { i, name ->
            val t = TextView(c).apply {
                text = name; textSize = 16f; typeface = Ui.tf(c, true); gravity = Gravity.CENTER
                setPadding(0, Ui.dp(c, 9), 0, Ui.dp(c, 9))
                setOnClickListener { show(i) }
            }
            tabs[i] = t
            bar.addView(t, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i == 1) leftMargin = Ui.dp(c, 8)
            })
        }
        duaOnly = intent.getBooleanExtra(EXTRA_DUA, false)
        if (duaOnly) { files = listOf("dua.html"); bar.visibility = View.GONE }
        root.addView(bar)
        holder = FrameLayout(c)
        root.addView(holder, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        show(if (duaOnly) 0 else savedInstanceState?.getInt("tab") ?: 0)
    }

    private fun show(i: Int) {
        if (i != current) stopAudio()
        current = i
        if (webs[i] == null) {
            val w = createWeb()
            webs[i] = w
            holder.addView(w, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            w.loadUrl("https://$host/reader/${files[i]}")
        }
        webs.forEachIndexed { n, w -> w?.visibility = if (n == i) View.VISIBLE else View.GONE }
        tabs.forEachIndexed { n, t ->
            val on = n == i
            t?.setTextColor(if (on) 0xFF04130C.toInt() else 0xFFE4EFE8.toInt())
            t?.background = GradientDrawable().apply {
                cornerRadius = Ui.dp(this@QuranActivity, 999).toFloat()
                setColor(if (on) 0xFF4FD69C.toInt() else 0xFF10201A.toInt())
                setStroke(Ui.dp(this@QuranActivity, 1), if (on) 0xFF4FD69C.toInt() else 0xFF1A2F25.toInt())
            }
        }
    }

    private fun createWeb() = WebView(this).apply {
        setBackgroundColor(PAGE_BG)
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true                  // প্রিয় আয়াত/হাদিস ও ফন্ট সাইজ মনে রাখতে
            mediaPlaybackRequiresUserGesture = false  // পুরো সূরা একটার পর একটা চলতে
            allowFileAccess = false
            allowContentAccess = false
        }
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (request.url.host != host) return null
                return try {
                    WebResourceResponse("text/html", "utf-8", assets.open(request.url.path!!.trimStart('/')))
                } catch (e: Exception) {
                    WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                request.url.host != host
        }
    }

    private fun stopAudio() {
        webs[0]?.evaluateJavascript("if(typeof player!=='undefined')stop()", null)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", current)
    }

    override fun onStart() {
        super.onStart()
        Session.started++
    }

    override fun onResume() {
        super.onResume()
        // হোমে গিয়ে ফিরলে সেশন শেষ হয়ে গেলে আগের মতো লগইন/পিনে ফেরত যাওয়া
        if (!Session.unlocked) finish() else if (!duaOnly) LastPage.set(this, "quran")
    }

    override fun onStop() {
        super.onStop()
        stopAudio()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val w = webs[current]
        if (w == null) { close(); return }
        // পেজের ভেতরে পেছনে যাওয়ার বাটন থাকলে আগে সেটা, না থাকলে স্ক্রিন বন্ধ
        w.evaluateJavascript("(function(){var b=document.getElementById('back');if(b&&!b.hidden){b.click();return true}return false})()") {
            if (it != "true") close()
        }
    }

    private fun close() {
        if (!duaOnly) LastPage.clear(this)
        finish()
    }

    override fun onDestroy() {
        webs.forEach { w ->
            if (w != null) {
                (w.parent as? ViewGroup)?.removeView(w)
                w.destroy()
            }
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_DUA = "dua"
        private val PAGE_BG = 0xFF050B08.toInt()
    }
}
