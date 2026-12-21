package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** "আরও" ট্যাবের মেনু থেকে খোলা আলাদা পেজ: নামাজের সময়সূচি / পানি খাওয়ার রিমাইন্ডার */
class MoreActivity : Activity() {

    companion object {
        const val EXTRA = "page"
        const val PRAYER = "prayer"
        const val WATER = "water"
        const val QIBLA = "qibla"
        const val STEPS = "steps"
        const val MOSQUE = "mosque"
        const val NAMES = "names"
        const val CALENDAR = "calendar"
    }

    private val ticker = Handler(Looper.getMainLooper())
    private val tickRun = object : Runnable {
        override fun run() {
            if (isFinishing) return
            Jholok.tick()
            ticker.postDelayed(this, 1000)
        }
    }

    private var scroll: ScrollView? = null
    private var which = PRAYER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Trial.block(this)) return
        Ui.bars(this)
        which = intent?.getStringExtra(EXTRA) ?: PRAYER
        if (!Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
    }

    override fun onStart() {
        super.onStart()
        Session.started++
    }

    override fun onResume() {
        super.onResume()
        Session.keep = false
        if (Access.enforceExpiry(this) || !Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        LastPage.set(this, "more:$which")
        build()
        ticker.removeCallbacksAndMessages(null)
        if (which == PRAYER) ticker.postDelayed(tickRun, 1000)   // লাইভ কাউন্টডাউন
        if (which == QIBLA || which == STEPS || which == MOSQUE) Tools.start(this, which)
        if (which == NAMES) NamesAudio.play(this)   // নাম পেজ খোলা থাকা পর্যন্ত নাশিদ বাজে
    }

    override fun onPause() {
        ticker.removeCallbacksAndMessages(null)
        Tools.stop()
        NamesAudio.pause()
        super.onPause()
    }

    override fun onDestroy() {
        ticker.removeCallbacksAndMessages(null)
        Jholok.clearLive()
        if (isFinishing) NamesAudio.release()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        LastPage.clear(this)
        super.onBackPressed()
    }

    override fun onStop() {
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }

    private fun build() {
        val c: Context = this
        val bn = Prefs.language(c) != "en"
        val title = when (which) {
            WATER -> if (bn) "পানি খাওয়ার রিমাইন্ডার" else "Water Reminder"
            QIBLA -> if (bn) "কিবলা ফাইন্ডার" else "Qibla Finder"
            STEPS -> if (bn) "পদক্ষেপ গণনা" else "Step Counter"
            MOSQUE -> if (bn) "মসজিদ ফাইন্ডার" else "Mosque Finder"
            NAMES -> if (bn) "আল্লাহর ৯৯ নাম" else "99 Names of Allah"
            CALENDAR -> if (bn) "ইসলামিক ক্যালেন্ডার" else "Islamic Calendar"
            else -> if (bn) "নামাজের সময়সূচি" else "Prayer Times"
        }

        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val p = Ui.dp(c, 14); setPadding(p, Ui.dp(c, 8), p, Ui.dp(c, 24))
        }
        val top = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(ImageView(c).apply {
            setImageResource(R.drawable.ic_arrow_forward); setColorFilter(Ui.NEON); rotation = 180f
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val ip = Ui.dp(c, 10); setPadding(ip, ip, ip, ip)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Ui.CARD); setStroke(Ui.dp(c, 1), Ui.CARD_STROKE) }
            setOnClickListener { LastPage.clear(this@MoreActivity); finish() }
        }, LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)))
        top.addView(TextView(c).apply {
            text = title; textSize = 19f; setTextColor(Ui.NEON); typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (which == NAMES) {
            // সুর চালু/বন্ধ করার বোতাম
            top.addView(NamesAudio.button(c, Ui.NEON, Ui.TXT2, Ui.CARD, Ui.CARD_STROKE), LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)))
        } else top.addView(android.view.View(c), LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)))
        root.addView(top)

        root.addView(when (which) {
            WATER -> Jholok.waterPage(this) { build() }
            QIBLA -> Tools.qiblaPage(this) { build() }
            STEPS -> Tools.stepsPage(this) { build() }
            MOSQUE -> MosqueFinder.page(this) { build() }
            NAMES -> Names.page(this)
            CALENDAR -> CalendarPage.page(this) { build() }
            else -> Jholok.prayerPage(this) { build() }
        })

        val sv = scroll
        if (sv == null) {
            val ns = ScrollView(c).apply { background = Ui.bg(); addView(root) }
            scroll = ns
            setContentView(ns)
        } else {
            val y = sv.scrollY
            sv.removeAllViews(); sv.addView(root)
            sv.post { sv.scrollTo(0, y) }
        }
    }
}
