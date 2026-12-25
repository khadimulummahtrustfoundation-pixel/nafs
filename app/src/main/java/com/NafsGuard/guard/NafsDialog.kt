package com.NafsGuard.guard

import android.content.Context
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** থিমের সাথে মিল রাখা সম্মতি পপআপ (সবসময় ইংরেজি) */
object NafsDialog {
    fun show(a: Context, icon: String, title: String, subtitle: String, points: List<Pair<String, String>>,
             footer: String, confirm: String, cancel: String, ok: () -> Unit) {
        fun dp(v: Int) = Ui.dp(a, v)
        fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(a).apply {
            text = s; textSize = size; setTextColor(color); typeface = Ui.tf(a, bold)
            setLineSpacing(0f, 1.12f)
        }
        fun lp(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) }

        val d = Dialog(a)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val body = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(4))
        }
        body.addView(Ui.tile(a, icon, 56, Ui.NEON), LinearLayout.LayoutParams(dp(56), dp(56)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        body.addView(text(title, 20f, Ui.TXT, true).apply { gravity = Gravity.CENTER }, lp(14))
        body.addView(text(subtitle, 13.5f, Ui.TXT2).apply { gravity = Gravity.CENTER }, lp(6))
        val list = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(2), dp(14), dp(14))
            background = GradientDrawable().apply { setColor(Ui.INSET); cornerRadius = dp(16).toFloat() }
        }
        for ((head, detail) in points) {
            list.addView(text(head, 14f, Ui.NEON, true), lp(12))
            list.addView(text(detail, 13f, Ui.TXT2), lp(2))
        }
        body.addView(list, lp(16))
        body.addView(text(footer, 12.5f, Ui.TXT, false).apply { gravity = Gravity.CENTER }, lp(14))

        val actions = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(4), dp(22), dp(12))
            addView(Ui.dbutton(a, confirm) { d.dismiss(); ok() })
            addView(text(cancel, 15f, Ui.TXT2, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(13), 0, dp(9))
                setOnClickListener { d.dismiss() }
            }, lp(2))
        }
        // বাটন সবসময় দেখা যাবে, শুধু লেখার অংশ স্ক্রল হবে
        d.setContentView(LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Ui.CARD); setStroke(dp(1), Ui.CARD_STROKE); cornerRadius = dp(24).toFloat()
            }
            addView(ScrollView(a).apply { addView(body) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(actions)
        })
        d.setCancelable(false)
        d.show()
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout((a.resources.displayMetrics.widthPixels * 0.9f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            setDimAmount(0.75f)
        }
    }
}
