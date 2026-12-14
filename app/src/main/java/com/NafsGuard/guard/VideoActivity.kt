package com.NafsGuard.guard

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.URL
import kotlin.concurrent.thread

/** "আরও" ট্যাবের ভিডিও পেজ: ওপরে প্লেয়ার, নিচে তালিকা, ফুল স্ক্রিন */
class VideoActivity : Activity() {

    // নতুন ভিডিও যোগ করতে শুধু ID এখানে বসান
    private val ids = listOf("7WUKdCV8J34", "ACbK9USK1q0", "i62LnjW-JXE", "Ie2cXEb9NP4", "FOjOVOmxHVI", "GwFR8QgqIqM")

    private var current = 0
    private var full = false
    private lateinit var web: WebView
    private lateinit var top: View
    private lateinit var list: ScrollView
    private lateinit var fullBtn: TextView
    private lateinit var playerBox: LinearLayout
    private val rows = mutableListOf<View>()

    private fun tr(bn: String, en: String) = if (Prefs.language(this) != "en") bn else en
    private fun dp(v: Int) = Ui.dp(this, v)

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Trial.block(this)) return
        Ui.bars(this)
        if (!Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        current = savedInstanceState?.getInt("i") ?: 0

        web = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            // প্লেয়ারের ভেতরে থেকে অন্য পেজে যাওয়া যাবে না; লিংক বাইরের অ্যাপে খোলে
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                    if (!r.isForMainFrame) return false
                    if (r.hasGesture()) try { startActivity(Intent(Intent.ACTION_VIEW, r.url)) } catch (e: Exception) {}
                    return true
                }
            }
        }

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = Ui.bg() }
        top = label("←   " + tr("ভিডিও", "Videos"), 19f, Ui.NEON).apply { setOnClickListener { finish() } }
        root.addView(top)

        playerBox = LinearLayout(this).apply { gravity = Gravity.CENTER; setBackgroundColor(Color.BLACK) }
        playerBox.addView(web)
        root.addView(playerBox)

        // বোতামগুলো প্লেয়ারের বাইরে থাকে, ভিডিওর ওপর কিছু বসানো হয় না
        val bar = LinearLayout(this)
        fun button(s: String, onClick: () -> Unit) = label(s, 14f, Ui.NEON).apply {
            gravity = Gravity.CENTER; setOnClickListener { onClick() }
            bar.addView(this, LinearLayout.LayoutParams(0, -2, 1f))
        }
        button("⏮  " + tr("আগের", "Previous")) { play(current - 1) }
        fullBtn = button("⛶  " + tr("ফুল স্ক্রিন", "Full screen")) { setFull(!full) }
        button(tr("পরের", "Next") + "  ⏭") { play(current + 1) }
        root.addView(bar)

        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(12), dp(16)) }
        ids.forEachIndexed { i, id -> column.addView(row(i, id)) }
        list = ScrollView(this).apply { addView(column) }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        size()
        play(current)
    }

    private fun label(s: String, sizeSp: Float, color: Int) = TextView(this).apply {
        text = s; textSize = sizeSp; setTextColor(color); typeface = Ui.tf(context, true)
        setPadding(dp(12), dp(12), dp(12), dp(12))
    }

    private fun row(i: Int, id: String): View {
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8))
            setOnClickListener { play(i) }
        }
        val thumb = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        val title = label(tr("ভিডিও ", "Video ") + PrayerCalc.digits("${i + 1}", Prefs.language(this) != "en"), 14f, Ui.TXT).apply { maxLines = 3 }
        row.addView(thumb, LinearLayout.LayoutParams(dp(120), dp(68)))
        row.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        rows.add(row)
        // থাম্বনেইল ও আসল শিরোনাম ইন্টারনেট থেকে আনা
        thread {
            try {
                val bmp = URL("https://i.ytimg.com/vi/$id/mqdefault.jpg").openStream().use { BitmapFactory.decodeStream(it) }
                runOnUiThread { thumb.setImageBitmap(bmp) }
                val json = URL("https://www.youtube.com/oembed?format=json&url=https://youtu.be/$id").readText()
                val name = JSONObject(json).getString("title")
                runOnUiThread { title.text = name }
            } catch (e: Exception) {}
        }
        return row
    }

    private fun play(i: Int) {
        current = (i + ids.size) % ids.size
        rows.forEachIndexed { n, v -> v.setBackgroundColor(if (n == current) Ui.CARD_STROKE else Color.TRANSPARENT) }
        val base = "https://" + packageName.lowercase()
        val html = """<html><body style="margin:0;background:#000">
            <iframe width="100%" height="100%" frameborder="0" referrerpolicy="strict-origin-when-cross-origin"
            allow="autoplay; encrypted-media"
            src="https://www.youtube.com/embed/${ids[current]}?autoplay=1&playsinline=1&rel=0&fs=0"></iframe>
            </body></html>"""
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.loadDataWithBaseURL(base, html, "text/html", "utf-8", null)
    }

    /** পোর্ট্রেটে ১৬:৯, ফুল স্ক্রিনে বাকি পুরো জায়গা */
    private fun size() {
        playerBox.layoutParams = if (full) LinearLayout.LayoutParams(-1, 0, 1f)
            else LinearLayout.LayoutParams(-1, resources.displayMetrics.widthPixels * 9 / 16)
        web.layoutParams = LinearLayout.LayoutParams(-1, -1)
    }

    @Suppress("DEPRECATION")
    private fun setFull(on: Boolean) {
        full = on
        requestedOrientation = if (on) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        top.visibility = if (on) View.GONE else View.VISIBLE
        list.visibility = if (on) View.GONE else View.VISIBLE
        fullBtn.text = if (on) "✕  " + tr("ছোট করুন", "Exit") else "⛶  " + tr("ফুল স্ক্রিন", "Full screen")
        window.decorView.systemUiVisibility = if (on) View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY else 0
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        else { window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN); Ui.bars(this) }
        size()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::web.isInitialized) size()
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() { if (full) setFull(false) else super.onBackPressed() }

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); outState.putInt("i", current) }

    override fun onStart() { super.onStart(); Session.started++ }

    override fun onResume() {
        super.onResume()
        Session.keep = false
        if (Access.enforceExpiry(this) || !Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        if (::web.isInitialized) web.onResume()
    }

    override fun onPause() { if (::web.isInitialized) web.onPause(); super.onPause() }

    override fun onStop() {
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }

    override fun onDestroy() { if (::web.isInitialized) web.destroy(); super.onDestroy() }
}
