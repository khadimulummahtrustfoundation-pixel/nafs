package com.NafsGuard.guard

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** অ্যাপের সব "যোগাযোগ" বাটন থেকে এই কার্ড খোলে: Telegram অথবা Facebook */
object ContactSheet {
    private const val TG_APP = "tg://resolve?domain=rishadhossainmahib"
    private const val TG_WEB = "https://t.me/rishadhossainmahib"
    private const val FB = "https://www.facebook.com/profile.php?id=61595943711140"

    fun show(act: Activity, hint: String = "কোন মাধ্যমে যোগাযোগ করতে চান?") {
        if (act.isFinishing) return
        fun dp(v: Int) = Ui.dp(act, v)
        fun full(top: Int) = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(top) }
        fun line(t: String, size: Float, bold: Boolean, color: Int) =
            Ui.dtext(act, t, size, bold, color).apply { gravity = Gravity.CENTER }
        val dlg = Dialog(act)

        // আগে অ্যাপ (tg://), না থাকলে ব্রাউজার। লিংক ব্লক চালু থাকলেও Telegram অ্যাপ খুলবে
        fun open(vararg urls: String) {
            dlg.dismiss()
            for (u in urls) {
                try {
                    act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                    return
                } catch (e: Exception) {}
            }
            Toast.makeText(act, Lang.t(act, "খোলা গেল না"), Toast.LENGTH_SHORT).show()
        }

        fun option(icon: Int, name: String, sub: String, tint: String, onTap: () -> Unit) = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            val color = Color.parseColor(tint)
            background = RippleDrawable(
                ColorStateList.valueOf(Ui.withAlpha(color, 60)),
                GradientDrawable().apply {
                    setColor(Ui.withAlpha(color, 30))
                    setStroke(dp(1), Ui.withAlpha(color, 150))
                    cornerRadius = dp(20).toFloat()
                }, null)
            isClickable = true
            isFocusable = true
            setOnClickListener { onTap() }
            addView(ImageView(act).apply { setImageResource(icon) }, LinearLayout.LayoutParams(dp(48), dp(48)))
            addView(LinearLayout(act).apply {
                orientation = LinearLayout.VERTICAL
                addView(Ui.dtext(act, name, 17f, true))
                addView(Ui.dtext(act, sub, 12.5f, false, Ui.TXT2).apply {
                    layoutParams = full(0)
                })
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(14) })
            addView(ImageView(act).apply { setImageResource(R.drawable.ic_chevron); setColorFilter(color) },
                LinearLayout.LayoutParams(dp(24), dp(24)))
        }

        val options = listOf(
            option(R.drawable.ic_brand_telegram, "Telegram", "টেলিগ্রামে মেসেজ দিন", "#229ED9") { open(TG_APP, TG_WEB) },
            option(R.drawable.ic_brand_facebook, "Facebook", "ফেসবুকে মেসেজ দিন", "#1877F2") { open(FB) }
        )
        val box = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(12))
            background = GradientDrawable().apply {
                setColor(Ui.CARD); setStroke(dp(1), Ui.CARD_STROKE); cornerRadius = dp(28).toFloat()
            }
            addView(line("যোগাযোগ করুন", 21f, true, Ui.NEON))
            addView(line(hint, 13.5f, false, Ui.TXT2), full(2))
            options.forEachIndexed { i, o -> addView(o, full(if (i == 0) 18 else 12)) }
            addView(line("বন্ধ করুন", 15f, true, Ui.TXT2).apply {
                setPadding(0, dp(14), 0, dp(10))
                setOnClickListener { dlg.dismiss() }
            }, full(6))
        }

        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.setContentView(ScrollView(act).apply { addView(box) })
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dlg.window?.setLayout((act.resources.displayMetrics.widthPixels * 0.9).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dlg.show()

        // অপশনগুলো একটার পর একটা ভেসে ওঠে
        options.forEachIndexed { i, o ->
            o.alpha = 0f
            o.translationY = dp(20).toFloat()
            o.animate().alpha(1f).translationY(0f).setStartDelay(90L + i * 90L).setDuration(280).start()
        }
    }
}
