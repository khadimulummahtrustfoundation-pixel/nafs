package com.NafsGuard.guard

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.widget.ImageView

/** পেজ খোলা থাকা পর্যন্ত লুপে বাজা ব্যাকগ্রাউন্ড নাশিদ; চালু/বন্ধ করার অপশন আছে (প্রতিটি পেজের নিজস্ব সেটিং) */
class PageAudio(private val key: String, private val res: Int) {
    private var mp: MediaPlayer? = null

    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("nafs_audio", Context.MODE_PRIVATE)

    /** ডিফল্ট: চালু */
    fun enabled(c: Context) = sp(c).getBoolean(key, true)

    fun setEnabled(c: Context, on: Boolean) {
        sp(c).edit().putBoolean(key, on).apply()
        if (on) play(c) else pause()
    }

    /** পেজ খুললে/ফিরে এলে: অপশন চালু থাকলে বাজায় */
    fun play(c: Context) {
        if (!enabled(c)) return
        try {
            val p = mp ?: MediaPlayer.create(c.applicationContext, res)?.apply { isLooping = true }?.also { mp = it }
            if (p != null && !p.isPlaying) p.start()
        } catch (e: Exception) { release() }
    }

    /** পেজ থেকে বের হলে/ব্যাকগ্রাউন্ডে গেলে থামে (জায়গা মনে থাকে) */
    fun pause() {
        try { mp?.let { if (it.isPlaying) it.pause() } } catch (e: Exception) {}
    }

    fun release() {
        try { mp?.release() } catch (e: Exception) {}
        mp = null
    }

    /** ওপরের বারের স্পিকার বোতাম: সবুজ = চালু, কাটা ধূসর = বন্ধ */
    fun button(c: Context, accent: Int, off: Int, card: Int, stroke: Int) = ImageView(c).apply {
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        val ip = Ui.dp(c, 11); setPadding(ip, ip, ip, ip)
        fun paint() {
            val on = enabled(c)
            setImageResource(if (on) R.drawable.ic_volume_on else R.drawable.ic_volume_off)
            setColorFilter(if (on) accent else off)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (on) Ui.withAlpha(accent, 40) else card); setStroke(Ui.dp(c, 1), stroke)
            }
        }
        paint()
        setOnClickListener { setEnabled(c, !enabled(c)); paint() }
    }
}

/** আল্লাহর ৯৯ নাম পেজের নাশিদ */
val NamesAudio = PageAudio("names_nasheed", R.raw.names_nasheed)

/** নৈশ তাওবাহ পেজের নাশিদ */
val TawbahAudio = PageAudio("tawbah_nasheed", R.raw.tawbah_nasheed)
