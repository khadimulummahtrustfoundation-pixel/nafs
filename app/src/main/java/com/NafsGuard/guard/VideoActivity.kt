package com.NafsGuard.guard

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.URL
import kotlin.concurrent.thread

/** "আরও" ট্যাবের ভিডিও পেজ: ওপরে প্লেয়ার, নিচে তালিকা, ফুল স্ক্রিন */
class VideoActivity : Activity() {

    // ট্যাবের নাম ও তার ভিডিও। নতুন ভিডিও যোগ করতে সংশ্লিষ্ট ট্যাবের তালিকায় YouTube ID বসান
    // (লিংক https://youtu.be/ABC123 হলে ID হলো ABC123)
    private val tabs: List<Pair<String, List<String>>> = listOf(
        "সতর্কতা" to listOf(
            "GwFR8QgqIqM",
            "FOjOVOmxHVI",
            "HOY8FcgN_q0",
            "DgUEPPoYAF0",
            "nQDX7ntYyME",
            "AyWvmiRCoFE",
            "Y9gY0etBFKQ",
            "_RM9RG8bAuA",
            "sXgoFRUngW8",
            "wGda5bc7nHM",
            "iom6tIOgeP0",
            "JB76v-S2ooE",
            "YLeVnTDh12E",
            "4iYGFvkf-Vg",
            "i1qGanTy3Fc",
            "9JAszDdq6Yo",
            "J6dPYH1JGTg",
            "cTNPmbggZF8",
            "qtuRYVeyJdY",
            "_6KVyAmU_UY",
            "kxgBjlteBeE",
            "eJ_cS6RleZg",
            "C9KOVmo1R94",
            "h3ZXOVJcmyY",
            "PqKm7VfyF_0",
            "uoOr3QWw_40",
            "MU7PJNPz4mk",
            "uYytYG0ODxs",
            "N-7juOvb_9g",
            "4wR3Em3X_lE",
            "6Vplsth-wY8",
            "fHqMjWNirns",
            "MDAZf5hL5SY",
            "mz1N2mvB6P0",
            "nzhnbtFbq6Y",
            "PgkMnNQ0ryk",
            "fW4Fcqtr8Xw",
            "Y9Y17TmAZ_c",
            "TUu2xNpyqgk",
            "3ZA2SHjLUK8",
            "0jqfmstGjEM",
            "o50MtwH1J98",
            "kHbt1bTwi48",
            "y-Jv2nkuaKY",
            "pqMJ96kn9Os",
            "HyFFSZd7f4w",
            "eAEONUNTAGs",
            "0VdW4O_Cpqw",
            "EsyWDxNG9As",
            "XlJLb2J_kBg",
            "K5hAaU7-Foo",
        ),
        "ফিরে আসুন" to listOf(
            "7WUKdCV8J34",
            "Ie2cXEb9NP4",
            "_Uc9tEqfwfc",
            "e7VgCAvXG-g",
            "YSVJi-anTdM",
            "EFzViUFljOc",
            "9nZDe5qz8jU",
            "zOkJgAr0ZmE",
            "6l1yEN8qdHc",
            "pjMKDAmmXY0",
            "cReNNZzdrcs",
            "YQFSvPSgVGI",
            "hhJG_HOjvbM",
            "uyIuYnr9-As",
            "qrXezHoXjns",
            "XQRSZnNvlIY",
            "teIEN4to73I",
            "inA_NQiaUvU",
            "U3g4TfZXJ-k",
            "gD0XU5iGHfc",
            "GEMzni_gI7s",
            "u6eG0JlvS4Q",
            "tsooTEE9m40",
            "aUYJnEPziHw",
            "NKjPyr7Wfno",
            "8OyzzN0TmCI",
            "fz6eMPiwfAo",
            "mlO-TdvToWQ",
            "L3isH-ejdtk",
            "NF3srJyFw94",
            "I5U_AfZ2e1M",
            "rFcUDuHBsTk",
            "cvTGij9d6ms",
            "DzlWrdozOvE",
            "m7ltKpJq3wA",
            "C-fJEpQkmC0",
            "bajzMExu3x8",
            "vZ27XZwOrEI",
            "VQbj0nOzFPs",
            "65Bfv9Rz74U",
        ),
        "জীবন ও মৃত্যু" to listOf(
            "7xIzh2v7K9s",
            "rhpgOXHIcLM",
            "OYoh2bENN4w",
            "DqEaPB_iK7s",
            "KOOKoRDvudQ",
            "fSNq2bAqZM0",
            "f18m1DbwLA4",
            "xnsIsn7o7IQ",
            "4xjIeGU95Fc",
            "ALjcMM4co8w",
            "yaoLO--pg-E",
            "YrRADfYSDQQ",
            "LlkPYoxF5j0",
            "d1Vdkw26vx8",
            "_23f35LDnKk",
            "O_O7R372rGo",
            "jc8ymxKlo_Y",
            "inUc09rKeWw",
            "AFSrmOKgokk",
            "Bneq57ZAmqc",
            "PG2hvRWi12w",
            "gpIx2Xl2KnE",
        ),
        "কুরআন শিখি -১" to listOf(
            "8jGalaSh3oI",
            "B18InEOVnfw",
            "guNUt-04GDw",
            "CpuhGbWz23M",
            "vmyZrNB7YKw",
            "awOFRe_MCyc",
            "UPh2wjcvcPw",
            "AbaSw_GYqLg",
            "7Cpgiu443Uc",
            "suh_4ANJvSQ",
            "vw8qTNeiwlg",
            "YEXjb1Np1Dc",
            "XbHlJdjR87Y",
            "-bojmRpmXIU",
            "BBG53rPc23o",
            "94lnypZfrT8",
            "YX9DNk5jEGE",
            "SXpjtq_s6ac",
            "zJ5ygFveodI",
            "DNb0FSXwd-s",
            "rplEOCiSTp4",
            "TYDajP8Tw6E",
            "-rZ_Lthj-Kk",
            "CK3kuI5QL5o",
            "3j4RBfgSziY",
            "xDfuDcq4JzU",
            "LaWvUOUMY2k",
            "WjsiOxb-rzY",
            "-qjskjJl4Jw",
            "9CoWcyqgJuQ",
            "8eUj3DzKekY",
            "kP_elsVeY_Y",
            "y3L2zJ7Z6co",
            "E1btubCl4l8",
            "gh9BioIgsX4",
            "tRKKwDSPOVM",
            "gn65cOKl4pQ",
            "FpLIAPrJB1o",
            "2YZ3NqC1Bxo",
            "XPcjTgXU0kc",
            "VhTMNuGA0w4",
        ),
        "কুরআন শিখি-২" to listOf(
            "QjlHTj_rOrw",
            "L63dX8F5suI",
            "Qlw6THkBea8",
            "Hs1AIoO-VS4",
            "vJX6zetn4Jo",
            "YqtExr71lSg",
            "Z29mtBz-OEE",
            "LBXHyNTC9iA",
            "A9tNVS29UkU",
            "Ycgnj03YioI",
            "5c4ZwctkkPQ",
            "Ca3gFg0NZGY",
            "LgJpECikcow",
            "CRoON0ox7u4",
            "YFUKU6Lw8BA",
            "NVtbQUM-1tc",
            "N05bxUGzC80",
            "CrFzfy9sc_o",
            "koOCUJsCwT4",
            "dNr3mJ7wAtg",
            "U13bJN7DYqE",
            "DbmLZDx4Ago",
            "THHM7TcL3D8",
            "NmqkZxgiQr4",
            "VtwUfoxZ_t4",
            "LjBs8_s7sPc",
            "TV2DqllL_08",
        ),
        "বোনদের জন্য" to listOf(
            "qoVuvMknc84",
            "6alULjfsLfc",
            "g3OsAVRjLxg",
            "GN9fvPbqX8Q",
            "XvsBcGyyEuM",
            "158wzGL5Bu0",
            "2gNy0-METSc",
            "zYBC_IWJkqU",
            "oUNWILU19MM",
            "_PN3p-bNT2Q",
            "XgmlFo0X9t4",
            "Y3gKUsDs2MU",
            "wu5XfO9RMys",
            "6Hv-XfdJLEQ",
            "wAnxzWtv0m4",
            "f63hwhRK2_8",
            "kdTR-V31CiA",
            "R6jw9vvzVgc",
            "6YJUIBSfWg4",
            "NQ9OpYacqBA",
            "a3jbU_KV-js",
            "0BXmEGTJh7k",
            "p54TyYaCpQ8",
            "ur5wp0QbtcA",
            "a07kx6rkD24",
            "KL9veDJhwps",
            "jin1S7Z3yFs",
            "CzbRdFncht0",
            "ZbBVyLesR3k",
            "pzOEMaMLML1w",
            "iwKA5b-RKjs",
            "TTJvw6I0nR8",
            "vegGWuBYvHE",
            "5YSkPy2CIWY",
            "mbichJVKkdU",
            "_7dRqV_Tlps",
            "jnDssPXmueA",
            "ylUlDkW4ocg",
            "OrQKK77Jw0Q",
            "4HCNOWmvn74",
            "cCsola4bnjs",
            "-C578bB0kcg",
            "V0WRdYMjc3I",
        ),
    )
    private var tab = 0
    private val vp by lazy { getSharedPreferences("nafs_videos", Context.MODE_PRIVATE) }
    private fun watched(id: String) = vp.getStringSet("done", emptySet())!!.contains(id)
    private fun setWatched(id: String, on: Boolean) {
        val set = HashSet(vp.getStringSet("done", emptySet())!!)
        if (on) set.add(id) else set.remove(id)
        vp.edit().putStringSet("done", set).apply()
    }
    private lateinit var progText: TextView
    private lateinit var progFill: View
    private lateinit var progRest: View
    private lateinit var progBox: LinearLayout
    private val ids get() = tabs[tab].second

    private var current = 0
    private var full = false
    private lateinit var web: WebView
    private lateinit var top: View
    private lateinit var list: ScrollView
    private lateinit var column: LinearLayout
    private lateinit var tabBar: LinearLayout
    private lateinit var tabScroll: HorizontalScrollView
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
        tab = (savedInstanceState?.getInt("t") ?: 0).coerceIn(0, tabs.size - 1)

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

        // ট্যাব: বোতামের নিচে, অনুভূমিকভাবে স্ক্রল হয়
        tabBar = LinearLayout(this).apply { setPadding(dp(12), dp(4), dp(12), dp(8)) }
        tabScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(tabBar) }
        root.addView(tabScroll)

        progBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(2), dp(16), dp(8)) }
        progText = TextView(this).apply { textSize = 13f; setTextColor(Ui.TXT2); typeface = Ui.tf(context, true) }
        val track = LinearLayout(this).apply {
            background = GradientDrawable().apply { cornerRadius = dp(99).toFloat(); setColor(Color.parseColor("#1D2724")) }
        }
        progFill = View(this).apply { background = GradientDrawable().apply { cornerRadius = dp(99).toFloat(); setColor(Color.parseColor("#1ECB97")) } }
        progRest = View(this)
        track.addView(progFill, LinearLayout.LayoutParams(0, dp(8), 0f))
        track.addView(progRest, LinearLayout.LayoutParams(0, dp(8), 100f))
        progBox.addView(progText)
        progBox.addView(track, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        root.addView(progBox)

        column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(12), dp(16)) }
        list = ScrollView(this).apply { addView(column) }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        size()
        buildTabs()
        buildList()
        play(current)
    }

    private fun buildTabs() {
        tabBar.removeAllViews()
        tabs.forEachIndexed { i, t ->
            val on = i == tab
            val chip = TextView(this).apply {
                text = t.first; textSize = 15f; typeface = Ui.tf(context, true); gravity = Gravity.CENTER
                setTextColor(if (on) Color.parseColor("#06251A") else Ui.TXT)
                setPadding(dp(18), dp(10), dp(18), dp(10))
                background = GradientDrawable().apply {
                    cornerRadius = dp(99).toFloat()
                    if (on) setColor(Color.parseColor("#1ECB97"))
                    else { setColor(Color.parseColor("#141A18")); setStroke(dp(1), Color.parseColor("#2A3431")) }
                }
                setOnClickListener { if (tab != i) { tab = i; current = 0; buildTabs(); buildList(); play(0) } }
            }
            tabBar.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8) })
        }
        tabBar.post { tabBar.getChildAt(tab)?.let { tabScroll.smoothScrollTo(maxOf(0, it.left - dp(24)), 0) } }
    }

    private fun updateProgress() {
        val total = ids.size
        progBox.visibility = if (total == 0) View.GONE else View.VISIBLE
        if (total == 0) return
        val done = ids.count { watched(it) }
        val pct = done * 100 / total
        val bn = Prefs.language(this) != "en"
        progText.text = PrayerCalc.digits("$done/$total", bn) + tr(" ভিডিও দেখা সম্পন্ন  •  ", " videos completed  •  ") + PrayerCalc.digits("$pct", bn) + "%"
        (progFill.layoutParams as LinearLayout.LayoutParams).weight = pct.toFloat()
        (progRest.layoutParams as LinearLayout.LayoutParams).weight = (100 - pct).toFloat()
        progFill.requestLayout(); progRest.requestLayout()
    }

    private fun buildList() {
        column.removeAllViews(); rows.clear()
        updateProgress()
        if (ids.isEmpty()) {
            column.addView(label(tr("এই বিভাগে শীঘ্রই ভিডিও যোগ হবে", "Videos will be added here soon"), 14f, Ui.TXT2).apply { gravity = Gravity.CENTER })
        } else ids.forEachIndexed { i, id -> column.addView(row(i, id)) }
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
        val done = TextView(this).apply {
            textSize = 12f; typeface = Ui.tf(context, true); gravity = Gravity.CENTER
            setPadding(dp(10), dp(7), dp(10), dp(7))
            fun paint() {
                val on = watched(id)
                text = if (on) "✓ " + tr("দেখা সম্পন্ন", "Completed") else tr("দেখা সম্পন্ন?", "Mark done")
                setTextColor(if (on) Color.parseColor("#06251A") else Ui.TXT)
                background = GradientDrawable().apply {
                    cornerRadius = dp(99).toFloat()
                    if (on) setColor(Color.parseColor("#1ECB97")) else { setColor(Color.parseColor("#141A18")); setStroke(dp(1), Color.parseColor("#2A3431")) }
                }
            }
            paint()
            setOnClickListener { setWatched(id, !watched(id)); paint(); updateProgress() }
        }
        row.addView(done, LinearLayout.LayoutParams(-2, -2))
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
        if (ids.isEmpty()) { current = 0; web.loadDataWithBaseURL(null, "<html><body style=\"background:#000\"></body></html>", "text/html", "utf-8", null); return }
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
        tabScroll.visibility = if (on) View.GONE else View.VISIBLE
        if (on) progBox.visibility = View.GONE else updateProgress()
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

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); outState.putInt("i", current); outState.putInt("t", tab) }

    override fun onStart() { super.onStart(); Session.started++ }

    companion object { @Volatile var playing = false }

    override fun onResume() {
        playing = true
        super.onResume()
        Session.keep = false
        if (Access.enforceExpiry(this) || !Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        if (::web.isInitialized) web.onResume()
    }

    override fun onPause() { playing = false; if (::web.isInitialized) web.onPause(); super.onPause() }

    override fun onStop() {
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }

    override fun onDestroy() { if (::web.isInitialized) web.destroy(); super.onDestroy() }
}
