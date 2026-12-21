package com.NafsGuard.guard

import android.animation.ObjectAnimator
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** প্রিমিয়াম লুকের ডার্ক-গ্রিন কম্পোনেন্ট: পাসওয়ার্ড ফিল্ড, গ্র্যাডিয়েন্ট বাটন, গ্লাস কার্ড ও পাসওয়ার্ড ডায়ালগ */
object PremiumUi {
    private val NEON_HI = Color.parseColor("#4DF0A0")
    private val NEON_LO = Color.parseColor("#1DBF74")
    private val ON_NEON = Color.parseColor("#03281B")
    private val CARD_HI = Color.parseColor("#103528")
    private val CARD_LO = Color.parseColor("#08211A")
    private val EDGE = Color.parseColor("#1F5A47")

    private fun dp(c: Context, v: Int) = Ui.dp(c, v)
    private fun dpf(c: Context, v: Float) = Ui.dp(c, v)

    /** হালকা আলো-ছায়ার গ্লাস কার্ড */
    fun glassCard(c: Context, radius: Int = 26): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(CARD_HI, CARD_LO)).apply {
            cornerRadius = dp(c, radius).toFloat()
            setStroke(dpf(c, 1f), EDGE)
        }
        elevation = dp(c, 10).toFloat()
    }

    /** ওপরে বসানোর ছোট ক্যাপসুল (আইকন + লেখা) */
    fun pill(c: Context, iconKey: String, label: String, color: Int = Ui.NEON): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(c, 11), dp(c, 6), dp(c, 14), dp(c, 6))
        background = GradientDrawable().apply {
            cornerRadius = dp(c, 99).toFloat()
            setColor(Ui.withAlpha(color, 28)); setStroke(dpf(c, 1f), Ui.withAlpha(color, 80))
        }
        addView(Ui.iconView(c, iconKey, 15, color))
        addView(TextView(c).apply {
            text = Lang.t(c, label); textSize = 12.5f; setTextColor(color); typeface = Ui.tf(c, true)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(c, 6) })
    }

    /** গ্র্যাডিয়েন্ট নিয়ন বাটন (চাপলে রিপল), আইকন ঐচ্ছিক */
    fun gradientButton(c: Context, label: String, iconKey: String? = null, onClick: () -> Unit): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        val shape = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(NEON_HI, NEON_LO))
            .apply { cornerRadius = dp(c, 16).toFloat() }
        val mask = GradientDrawable().apply { cornerRadius = dp(c, 16).toFloat(); setColor(Color.WHITE) }
        background = RippleDrawable(ColorStateList.valueOf(0x33000000), shape, mask)
        minimumHeight = dp(c, 54)
        setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12))
        isClickable = true; isFocusable = true
        addView(TextView(c).apply {
            text = Lang.t(c, label); textSize = 16.5f; setTextColor(ON_NEON); typeface = Ui.tf(c, true)
        })
        if (iconKey != null) addView(Ui.iconView(c, iconKey, 20, ON_NEON),
            LinearLayout.LayoutParams(dp(c, 20), dp(c, 20)).apply { marginStart = dp(c, 9) })
        setOnClickListener { onClick() }
    }

    /** শুধু বর্ডারওয়ালা শান্ত বাটন */
    fun ghostButton(c: Context, label: String, onClick: () -> Unit): TextView = TextView(c).apply {
        text = Lang.t(c, label); textSize = 15.5f; typeface = Ui.tf(c, true)
        setTextColor(Color.parseColor("#BFE3D0")); gravity = Gravity.CENTER
        val shape = GradientDrawable().apply {
            cornerRadius = dp(c, 14).toFloat(); setColor(Color.parseColor("#0A2A20")); setStroke(dpf(c, 1f), EDGE)
        }
        val mask = GradientDrawable().apply { cornerRadius = dp(c, 14).toFloat(); setColor(Color.WHITE) }
        background = RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), shape, mask)
        minimumHeight = dp(c, 50)
        setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12))
        isClickable = true; isFocusable = true
        setOnClickListener { onClick() }
    }

    class Field(val box: LinearLayout, val edit: EditText, private val c: Context) {
        private var shown = false
        fun focusStyle(on: Boolean, error: Boolean = false) {
            val col = when { error -> Ui.RED; on -> Ui.NEON; else -> Ui.CARD_STROKE }
            box.background = GradientDrawable().apply {
                cornerRadius = Ui.dp(c, 15).toFloat()
                setColor(Ui.INSET); setStroke(Ui.dp(c, if (on || error) 1.8f else 1.3f), col)
            }
        }
        fun clear() { edit.setText("") }
        val text: String get() = edit.text.toString()
    }

    /** বাঁয়ে তালার আইকন, ডানে চোখ (দেখান/লুকান) — ফোকাসে সবুজ বর্ডার */
    fun passwordField(c: Context, hint: String, leadKey: String = "lock", onDone: (() -> Unit)? = null): Field {
        val et = EditText(c)
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(c, 56)
            setPadding(dp(c, 14), 0, dp(c, 6), 0)
        }
        val f = Field(box, et, c)
        f.focusStyle(false)

        box.addView(Ui.iconView(c, leadKey, 20, Ui.TXT3), LinearLayout.LayoutParams(dp(c, 20), dp(c, 20)))

        et.apply {
            this.hint = Lang.t(c, hint); setHintTextColor(Color.parseColor("#5F8A76"))
            setTextColor(Ui.TXT); typeface = Ui.tf(c, false); textSize = 16.5f
            background = null
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_DONE
            setPadding(dp(c, 12), dp(c, 14), dp(c, 8), dp(c, 14))
            setHighlightColor(Ui.withAlpha(Ui.NEON, 70))
            setOnFocusChangeListener { _, has -> f.focusStyle(has) }
            if (onDone != null) setOnEditorActionListener { _, id, _ ->
                if (id == EditorInfo.IME_ACTION_DONE) { onDone(); true } else false
            }
        }
        box.addView(et, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val eye = ImageView(c).apply {
            setImageResource(R.drawable.ic_eye); setColorFilter(Ui.TXT2)
            setPadding(dp(c, 10), dp(c, 10), dp(c, 10), dp(c, 10))
            isClickable = true; isFocusable = true
            contentDescription = "Show / hide password"
        }
        var shown = false
        eye.setOnClickListener {
            shown = !shown
            val keep = et.selectionEnd
            et.inputType = InputType.TYPE_CLASS_TEXT or
                (if (shown) InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD else InputType.TYPE_TEXT_VARIATION_PASSWORD)
            et.typeface = Ui.tf(c, false)
            if (keep >= 0) et.setSelection(keep)
            eye.setImageResource(if (shown) R.drawable.ic_eye_off else R.drawable.ic_eye)
            eye.setColorFilter(if (shown) Ui.NEON else Ui.TXT2)
        }
        box.addView(eye, LinearLayout.LayoutParams(dp(c, 42), dp(c, 42)))
        box.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        return f
    }

    /** ভুল হলে ফিল্ড কেঁপে ওঠে */
    fun shake(v: View) {
        ObjectAnimator.ofFloat(v, "translationX", 0f, -18f, 18f, -13f, 13f, -7f, 7f, 0f).setDuration(380).start()
    }

    /** ইনলাইন এরর লাইন (লুকানো অবস্থায় জায়গা নেয় না) */
    fun errorLine(c: Context): TextView = TextView(c).apply {
        textSize = 13f; setTextColor(Ui.RED); typeface = Ui.tf(c, true)
        visibility = View.GONE
        setPadding(dp(c, 4), dp(c, 8), dp(c, 4), 0)
    }

    fun showError(c: Context, line: TextView, f: Field, msg: String) {
        line.text = Lang.t(c, msg); line.visibility = View.VISIBLE
        f.focusStyle(f.edit.hasFocus(), true)
        shake(f.box)
    }

    fun clearError(line: TextView, f: Field) {
        if (line.visibility != View.GONE) { line.visibility = View.GONE; f.focusStyle(f.edit.hasFocus()) }
    }

    /**
     * প্রিমিয়াম পাসওয়ার্ড ডায়ালগ।
     * validate: ভুল হলে এরর বার্তা ফেরত দেয় (ডায়ালগ খোলা থাকে), ঠিক হলে null।
     */
    fun passwordDialog(
        act: Activity, title: String, subtitle: String, hint: String,
        step: String? = null, iconKey: String = "key", confirmLabel: String = "ঠিক আছে",
        validate: (String) -> String? = { null }, onOk: (String) -> Unit
    ) {
        val c: Context = act
        val d = Dialog(act)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val card = glassCard(c, 28).apply { setPadding(dp(c, 22), dp(c, 24), dp(c, 22), dp(c, 20)) }

        card.addView(Ui.tile(c, iconKey, 58, Ui.NEON).apply {
            layoutParams = LinearLayout.LayoutParams(dp(c, 58), dp(c, 58)).apply { gravity = Gravity.CENTER_HORIZONTAL }
        })
        if (step != null) card.addView(pill(c, "sparkle", step, Ui.AMBER).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(c, 14) }
        })
        card.addView(TextView(c).apply {
            text = Lang.t(c, title); textSize = 21f; setTextColor(Ui.TXT); typeface = Ui.tf(c, true)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(c, if (step != null) 10 else 16) })
        card.addView(TextView(c).apply {
            text = Lang.t(c, subtitle); textSize = 13.5f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false)
            gravity = Gravity.CENTER; setLineSpacing(0f, 1.15f)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(c, 6) })

        val err = errorLine(c)
        lateinit var field: Field
        fun submit() {
            val v = field.text
            val e = validate(v)
            if (e != null) { showError(c, err, field, e); return }
            d.dismiss(); onOk(v)
        }
        field = passwordField(c, hint, "lock") { submit() }
        field.edit.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { clearError(err, field) }
            override fun beforeTextChanged(s: CharSequence?, st: Int, n: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, n: Int) {}
        })
        card.addView(field.box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(c, 20) })
        card.addView(err)

        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(ghostButton(c, "বাতিল") { d.dismiss() },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(gradientButton(c, confirmLabel) { submit() },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.35f).apply { marginStart = dp(c, 10) })
        card.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(c, 20) })

        // কার্ডের ছায়া কেটে না যাওয়ার জন্য বাইরে একটু ফাঁকা জায়গা
        val wrap = FrameLayout(c).apply {
            setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6))
            addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        d.setContentView(wrap)
        d.setCanceledOnTouchOutside(false)
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.78f)
            val w = (c.resources.displayMetrics.widthPixels * 0.92f).toInt()
            setLayout(minOf(w, dp(c, 420)), WindowManager.LayoutParams.WRAP_CONTENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        wrap.alpha = 0f; wrap.scaleX = .94f; wrap.scaleY = .94f
        d.show()
        wrap.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(190).start()
        field.edit.requestFocus()
    }
}
