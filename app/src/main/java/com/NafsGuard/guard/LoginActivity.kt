package com.NafsGuard.guard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * এখন আর লগইন নেই। এটি অ্যাপের প্রবেশদ্বার (launcher):
 *  - রেজিস্ট্রেশন হয়নি  → রেজিস্ট্রেশন পেজ
 *  - রেজিস্টার্ড, অনুমোদন আসেনি → Pending পেজ (অনুমোদন না আসা পর্যন্ত প্রতিবার এটাই দেখায়)
 *  - অনুমোদিত → মূল ফিচার পেজ (ঐচ্ছিক অফলাইন পাসওয়ার্ড সেট থাকলে আগে সেটি চায়)
 */
class LoginActivity : Activity() {
    private val h = Handler(Looper.getMainLooper())
    private var askedNotif = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.bars(this)
    }

    override fun onResume() {
        super.onResume()
        UpdateCheck.ensure(this)                // রেজিস্টার্ড হলে ভার্সন চেক (ডুপ্লিকেট হয় না)
        UpdateCheck.checkOnOpen(this)           // অ্যাপ খুললেও চেক (৬ ঘণ্টার মধ্যে আবার নেটওয়ার্কে যায় না)
        Update.onFound = Runnable { runOnUiThread { Update.showIfNeeded(this) } }
        route()
        Update.showIfNeeded(this)
    }

    override fun onPause() {
        pend?.stop(); pend = null
        h.removeCallbacksAndMessages(null)
        Update.onFound = null
        super.onPause()
    }

    private fun route() {
        val c: Context = this
        Access.enforceExpiry(c)          // মেয়াদ শেষ হলে এখানেই বন্ধ হয়ে Pending পেজে যাবে
        when {
            Prefs.loggedIn(c) -> approved()
            Prefs.registered(c) -> pending()
            else -> {
                startActivity(Intent(c, RegisterActivity::class.java)); finish()
            }
        }
    }

    private fun goMain() {
        Prefs.setSignedOut(this, false)
        Session.unlocked = true
        startActivity(Intent(this, MainActivity::class.java)); finish()
    }

    // ---------- অনুমোদিত ----------
    private fun approved() {
        val c: Context = this
        Push.subscribeAll()
        val out = Prefs.signedOut(c)
        if (Session.unlocked || (!Pin.has(c) && !out)) { goMain(); return }
        if (Pin.has(c)) pinScreen() else signedOutScreen()
    }

    private fun signedOutScreen() {
        val c: Context = this
        val en = Prefs.language(c) == "en"
        val root = baseRoot()
        root.addView(Ui.dtext(c, if (en) "You have logged out. Protection is still on." else "আপনি লগআউট করেছেন। সুরক্ষা চালু আছে।", 15f)
            .apply { gravity = Gravity.CENTER })
        root.addView(Ui.iconButton(c, "arrow_forward", if (en) "Log in again" else "আবার প্রবেশ করুন") { goMain() })
        setContentView(ScrollView(c).apply { background = Ui.bg(); isFillViewport = true; addView(root) })
    }

    private fun pinScreen() {
        val c: Context = this
        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = Ui.bg()
            val p = Ui.dp(c, 24); setPadding(p, Ui.dp(c, 44), p, Ui.dp(c, 28))
        }
        val cardW = minOf(resources.displayMetrics.widthPixels - Ui.dp(c, 48), Ui.dp(c, 420))
        fun lpW(top: Int) = LinearLayout.LayoutParams(cardW, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = Ui.dp(c, top) }

        // ওপরে: লোগো + নাম + সুরক্ষার ব্যাজ
        root.addView(Ui.heroLogo(c, 104, 64))
        root.addView(Ui.dtext(c, "NafsGuard", 31f, true, Ui.NEON).apply {
            gravity = Gravity.CENTER; letterSpacing = 0.02f
        })
        root.addView(PremiumUi.pill(c, "shield_check", "সুরক্ষিত প্রবেশ").apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = Ui.dp(c, 12) }
        })

        // মাঝে: গ্লাস কার্ড (শিরোনাম, পাসওয়ার্ড ফিল্ড, বাটন)
        val card = PremiumUi.glassCard(c).apply { setPadding(Ui.dp(c, 20), Ui.dp(c, 22), Ui.dp(c, 20), Ui.dp(c, 20)) }
        card.addView(TextView(c).apply {
            text = Lang.t(c, "পাসওয়ার্ড দিন"); textSize = 21f; setTextColor(Ui.TXT); typeface = Ui.tf(c, true)
            gravity = Gravity.CENTER
        })
        card.addView(TextView(c).apply {
            text = Lang.t(c, "চালিয়ে যেতে আপনার অফলাইন পাসওয়ার্ড লিখুন"); textSize = 13.5f
            setTextColor(Ui.TXT2); typeface = Ui.tf(c, false); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = Ui.dp(c, 5) })

        val err = PremiumUi.errorLine(c)
        lateinit var field: PremiumUi.Field
        fun submit() {
            if (Pin.check(c, field.text)) goMain()
            else { field.clear(); PremiumUi.showError(c, err, field, "পাসওয়ার্ড ভুল") }   // আগে মুছে, তারপর এরর (মুছলে এরর লুকায়)
        }
        field = PremiumUi.passwordField(c, "অফলাইন পাসওয়ার্ড") { submit() }
        field.edit.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { PremiumUi.clearError(err, field) }
            override fun beforeTextChanged(s: CharSequence?, st: Int, n: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, n: Int) {}
        })
        card.addView(field.box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = Ui.dp(c, 20) })
        card.addView(err)
        card.addView(PremiumUi.gradientButton(c, "প্রবেশ করুন", "arrow_forward") { submit() },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = Ui.dp(c, 18) })
        root.addView(card, lpW(26))

        // নিচে: ভুলে গেলে সহায়তা
        root.addView(Ui.note(c, "ভুলে গেলে অ্যাডমিনের সাথে যোগাযোগ করুন।"), lpW(14))
        root.addView(telegram(c))

        // একদম নিচে: গোপনীয়তার ছোট লেখা
        root.addView(LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            addView(Ui.iconView(c, "lock", 13, Ui.TXT3), LinearLayout.LayoutParams(Ui.dp(c, 13), Ui.dp(c, 13)))
            addView(TextView(c).apply {
                text = Lang.t(c, "শুধু এই ফোনে সংরক্ষিত · ইন্টারনেট লাগে না"); textSize = 12f
                setTextColor(Ui.TXT3); typeface = Ui.tf(c, false)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { marginStart = Ui.dp(c, 6) })
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = Ui.dp(c, 26) })

        setContentView(ScrollView(c).apply { background = Ui.bg(); isFillViewport = true; addView(root) })

        // ধীরে ভেসে ওঠার অ্যানিমেশন
        card.alpha = 0f; card.translationY = Ui.dp(c, 18).toFloat()
        card.animate().alpha(1f).translationY(0f).setDuration(420).setStartDelay(80).start()
    }

    // ---------- Pending ----------
    private var pend: PendingView? = null

    // স্ক্রিনে আঁটানোর জন্য মাপের ধাপ (১ = পুরো মাপ; ছোট ফোনে ধাপে ধাপে ছোট হয়)
    private val PK = floatArrayOf(1f, .92f, .84f, .76f, .68f, .6f)

    private fun sysBar(name: String): Int {
        val id = resources.getIdentifier(name, "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else 0
    }

    private fun newPending(k: Float): PendingView {
        val c: Context = this
        val expired = Prefs.expired(c)
        val exp = if (expired) java.text.SimpleDateFormat("d MMMM yyyy, h:mm a", java.util.Locale("bn", "BD"))
            .format(java.util.Date(Prefs.expiryAt(c))) else ""
        return PendingUi.build(this, k, expired, Prefs.name(c), Prefs.phone(c), exp) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/rishadhossainmahib"))) } catch (e: Exception) {}
        }
    }

    /** স্ক্রিনের উচ্চতায় আঁটে এমন সবচেয়ে বড় মাপের ধাপ বেছে নেয় (আনুমানিক; পরে আসল লেআউটে আবার যাচাই হয়) */
    private fun pickIdx(): Int {
        val dm = resources.displayMetrics
        val avail = dm.heightPixels - sysBar("status_bar_height")
        for (i in PK.indices) {
            val r = newPending(PK[i]).root
            r.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(dm.widthPixels, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED))
            if (r.measuredHeight <= avail) return i
        }
        return PK.size - 1
    }

    private fun renderPending(idx: Int) {
        val c: Context = this
        pend?.stop()
        val pv = newPending(PK[idx])
        pend = pv
        val sv = ScrollView(c).apply { background = Ui.bg(); isFillViewport = true; clipChildren = false; addView(pv.frame) }
        setContentView(sv)
        pv.start()

        // আসল স্ক্রিনে কনটেন্ট এখনো বেশি লম্বা হলে এক ধাপ ছোট করে আবার সাজায় (সবচেয়ে ছোট ধাপে স্ক্রল থেকে যায়)
        if (idx < PK.size - 1) {
            sv.viewTreeObserver.addOnGlobalLayoutListener(object : android.view.ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    if (sv.height == 0) return
                    sv.viewTreeObserver.removeOnGlobalLayoutListener(this)
                    if (!isFinishing && pv.root.height > sv.height) renderPending(idx + 1)
                }
            })
        }
    }

    private fun pending() {
        val c: Context = this
        if (!askedNotif) { askedNotif = true; Push.askPermission(this) }   // অনুমোদনের খবর পেতে নোটিফিকেশনের অনুমতি
        renderPending(pickIdx())
        // Push দিয়ে অনুমোদন এলে নিজে থেকেই এগিয়ে যাবে
        val tick = object : Runnable {
            override fun run() {
                if (isFinishing) return
                if (Prefs.loggedIn(c)) { route(); return }
                h.postDelayed(this, 1500)
            }
        }
        h.postDelayed(tick, 1500)
    }

    private fun baseRoot(): LinearLayout {
        val c: Context = this
        return LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = Ui.bg()
            val p = Ui.dp(c, 28); setPadding(p, p, p, p)
            addView(Ui.heroLogo(c, 110))
            addView(Ui.dtext(c, "NafsGuard", 30f, true, Ui.NEON).apply { gravity = Gravity.CENTER })
        }
    }

    private fun telegram(c: Context) = Button(c).apply {
        text = Lang.t(c, "অ্যাডমিনের সাথে যোগাযোগ →")
        isAllCaps = false; textSize = 14.5f; typeface = Ui.tf(c, true)
        setTextColor(Ui.NEON)
        background = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x332FE58A),
            GradientDrawable().apply {
                setColor(Ui.withAlpha(Ui.NEON, 14))
                setStroke(Ui.dp(c, 1.2f), Ui.withAlpha(Ui.NEON, 140))
                cornerRadius = Ui.dp(c, 50).toFloat()
            },
            GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = Ui.dp(c, 50).toFloat() })
        stateListAnimator = null
        minHeight = Ui.dp(c, 46)
        setPadding(Ui.dp(c, 26), 0, Ui.dp(c, 26), 0)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = Ui.dp(c, 14) }
        setOnClickListener {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/rishadhossainmahib"))) } catch (e: Exception) {}
        }
    }
}
