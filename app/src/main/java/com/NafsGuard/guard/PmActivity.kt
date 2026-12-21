package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Practicing Muslim এর আলাদা পেজগুলো (দৈনিক কাজ, সালাত, সুন্নাহ, তাযকিয়াহ, তাওবাহ ইত্যাদি) */
class PmActivity : Activity() {

    companion object { const val EXTRA = "pm_page" }

    private var scroll: ScrollView? = null
    private var which = PracticingMuslim.TASKS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Trial.block(this)) return
        window.statusBarColor = PmUi.BG
        window.navigationBarColor = PmUi.BG
        which = intent?.getStringExtra(EXTRA) ?: PracticingMuslim.TASKS
        PracticingMuslim.closeDuas()
        if (!Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        // দুআ সংগ্রহ: আগের পেজের বদলে assets/dua.html
        if (which == PracticingMuslim.DUA) {
            Session.keep = true
            LastPage.clear(this)
            startActivity(android.content.Intent(this, QuranActivity::class.java).putExtra("page", "dua"))
            finish()
        }
    }

    override fun onStart() {
        super.onStart()
        Session.started++
    }

    override fun onResume() {
        super.onResume()
        if (isFinishing) return
        if (Access.enforceExpiry(this) || !Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        LastPage.set(this, "pm:$which")
        build()
        if (which == PracticingMuslim.TAWBAH) TawbahAudio.play(this)   // তাওবাহ পেজ খোলা থাকা পর্যন্ত নাশিদ বাজে
    }

    override fun onPause() {
        TawbahAudio.pause()
        super.onPause()
    }

    override fun onDestroy() {
        if (isFinishing) TawbahAudio.release()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        LastPage.clear(this)
        super.onBackPressed()
    }

    override fun onStop() {
        super.onStop()
        PracticingMuslim.closeDuas()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }

    private fun build() {
        val c: Context = this
        PmProgress.sync(c)
        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val p = Ui.dp(c, 14); setPadding(p, Ui.dp(c, 8), p, Ui.dp(c, 28))
        }
        val top = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(ImageView(c).apply {
            setImageResource(R.drawable.ic_arrow_forward); setColorFilter(PmUi.GREEN); rotation = 180f
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val ip = Ui.dp(c, 10); setPadding(ip, ip, ip, ip)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(PmUi.CARD); setStroke(Ui.dp(c, 1), PmUi.BORDER) }
            setOnClickListener { LastPage.clear(this@PmActivity); finish() }
        }, LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)))
        top.addView(TextView(c).apply {
            text = PracticingMuslim.title(c, which); textSize = 18.5f; setTextColor(PmUi.TXT); typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (which == PracticingMuslim.TAWBAH) {
            // সুর চালু/বন্ধ করার বোতাম
            top.addView(TawbahAudio.button(c, PmUi.GREEN, PmUi.TXT2, PmUi.CARD, PmUi.BORDER), LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)))
        } else top.addView(android.view.View(c), LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)))
        root.addView(top)

        root.addView(PracticingMuslim.subPage(this, which) { build() })

        val sv = scroll
        if (sv == null) {
            val ns = ScrollView(c).apply { setBackgroundColor(PmUi.BG); addView(root) }
            scroll = ns
            setContentView(ns)
        } else {
            val y = sv.scrollY
            sv.removeAllViews(); sv.addView(root)
            sv.post { sv.scrollTo(0, y) }
        }
    }
}
