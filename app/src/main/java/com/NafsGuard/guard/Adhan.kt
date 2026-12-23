package com.NafsGuard.guard

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * নামাজের ওয়াক্ত হলে অ্যালার্মের মতো আজান বাজায় (ফোনের "অ্যালার্ম" ভলিউমে, তাই সাইলেন্ট/ভাইব্রেট মোডেও শোনা যায়)।
 * "বন্ধ করুন" চাপলে বা আজান শেষ হলে থামে।
 */
class AdhanService : Service() {
    companion object {
        private const val ACT_PLAY = "com.NafsGuard.guard.ADHAN_PLAY"
        private const val ACT_STOP = "com.NafsGuard.guard.ADHAN_STOP"
        private const val CH = "jholok_adhan_alarm_v1"   // শব্দহীন চ্যানেল: আজান বাজায় সার্ভিস নিজে
        private const val NID = 7300
        private const val MAX_MS = 8 * 60_000L

        @Volatile var playing = false
            private set
        /** ফুল-স্ক্রিন পেজ খোলা থাকলে, আজান থামলে সেটিও বন্ধ হয় */
        var onStopped: (() -> Unit)? = null
        /** এখন যে ওয়াক্তের আজান বাজছে */
        @Volatile var current = 0
            private set

        /** চালু করা না গেলে false (তখন সাধারণ নোটিফিকেশন দেখানো হয়) */
        fun start(c: Context, prayer: Int): Boolean = try {
            val i = Intent(c, AdhanService::class.java).setAction(ACT_PLAY).putExtra("idx", prayer)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
            true
        } catch (e: Throwable) { false }

        fun stop(c: Context) {
            try { c.stopService(Intent(c, AdhanService::class.java)) } catch (e: Throwable) {}
        }
    }

    private var player: MediaPlayer? = null
    private var wake: PowerManager.WakeLock? = null
    private var focus: AudioFocusRequest? = null
    private val handler = Handler(Looper.getMainLooper())
    private val focusListener = AudioManager.OnAudioFocusChangeListener {
        // ফোন কল বা অন্য অ্যালার্ম এলে আজান থেমে যাবে
        if (it == AudioManager.AUDIOFOCUS_LOSS || it == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stopSelf()
    }
    private val timeout = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != ACT_PLAY) { stopSelf(); return START_NOT_STICKY }
        val i = intent.getIntExtra("idx", 0).coerceIn(0, 4)
        current = i
        playing = true
        try {
            val n = notification(i)
            if (Build.VERSION.SDK_INT >= 29) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            else startForeground(NID, n)
            play(i)
        } catch (e: Throwable) {
            try { Reminders.showPrayer(this, i) } catch (x: Throwable) {}
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun notification(i: Int): Notification {
        val bn = Reminders.bn(this)
        if (Build.VERSION.SDK_INT >= 26)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
                NotificationChannel(CH, if (bn) "নামাজের আজান অ্যালার্ম" else "Prayer adhan alarm", NotificationManager.IMPORTANCE_HIGH)
                    .apply { setSound(null, null) })
        val screen = PendingIntent.getActivity(this, NID + 10 + i,
            Intent(this, AdhanActivity::class.java).putExtra("idx", i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, NID + 1, Intent(this, AdhanService::class.java).setAction(ACT_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CH)
        else Notification.Builder(this).setPriority(Notification.PRIORITY_MAX)
        b.setContentTitle(if (bn) "${Reminders.genBn(i)} ওয়াক্ত হয়েছে" else "Time for ${Reminders.nameEn(i)} prayer")
            .setContentText(if (bn) "আজান বাজছে" else "Adhan is playing")
            .setSmallIcon(R.drawable.ic_moon).setOngoing(true)
            .setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(screen).setFullScreenIntent(screen, true).setDeleteIntent(stop)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_check),
                if (bn) "আজান বন্ধ করুন" else "Stop adhan", stop).build())
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        return b.build()
    }

    private fun play(i: Int) {
        release()
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        // কল চলাকালে আজান বাজানো হবে না, শুধু নোটিফিকেশন
        if (am.mode != AudioManager.MODE_NORMAL) { Reminders.showPrayer(this, i, silent = true); stopSelf(); return }

        wake = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NafsGuard:adhan").apply { acquire(MAX_MS) }
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        maxAlarmVolume(am)
        if (Build.VERSION.SDK_INT >= 26) {
            focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs).setOnAudioFocusChangeListener(focusListener).build()
                .also { am.requestAudioFocus(it) }
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(focusListener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
        val res = if (i == 0) R.raw.adhan_fajr else R.raw.adhan_normal
        player = MediaPlayer().apply {
            setAudioAttributes(attrs)
            setDataSource(this@AdhanService, Uri.parse("android.resource://$packageName/$res"))
            setOnCompletionListener { Reminders.showPrayer(this@AdhanService, i, silent = true); stopSelf() }
            setOnErrorListener { _, _, _ -> Reminders.showPrayer(this@AdhanService, i); stopSelf(); true }
            prepare()
            start()
        }
        handler.postDelayed(timeout, MAX_MS)
    }

    // ফোন সাইলেন্ট/ভাইব্রেশনে থাকলেও অ্যালার্ম স্ট্রিম বাজে; ভলিউম কম থাকলে ফুল লাউড করা হয় এবং শেষে আগের মান ফেরানো হয়
    private var prevVol = -1
    private fun volPrefs() = getSharedPreferences("adhan_vol", Context.MODE_PRIVATE)

    private fun maxAlarmVolume(am: AudioManager) {
        try {
            val cur = am.getStreamVolume(AudioManager.STREAM_ALARM)
            // আগের বার সার্ভিস হঠাৎ বন্ধ হয়ে থাকলে সেই আসল ভলিউম মান ধরা হয়
            val stale = volPrefs().getInt("prev", -1)
            prevVol = if (stale >= 0) stale else cur
            volPrefs().edit().putInt("prev", prevVol).commit()
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        } catch (e: Throwable) {}
    }

    private fun restoreAlarmVolume(am: AudioManager) {
        if (prevVol < 0) return
        try { am.setStreamVolume(AudioManager.STREAM_ALARM, prevVol, 0) } catch (e: Throwable) {}
        try { volPrefs().edit().remove("prev").commit() } catch (e: Throwable) {}
        prevVol = -1
    }

    private fun release() {
        handler.removeCallbacks(timeout)
        try { player?.release() } catch (e: Throwable) {}
        player = null
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        restoreAlarmVolume(am)
        if (Build.VERSION.SDK_INT >= 26) focus?.let { am.abandonAudioFocusRequest(it) }
        else @Suppress("DEPRECATION") am.abandonAudioFocus(focusListener)
        focus = null
        try { wake?.let { if (it.isHeld) it.release() } } catch (e: Throwable) {}
        wake = null
    }

    override fun onDestroy() {
        release()
        playing = false
        onStopped?.invoke()
        super.onDestroy()
    }
}

/** লক স্ক্রিনের ওপরে ভেসে ওঠা আজানের পেজ */
class AdhanActivity : Activity() {
    private val closer: () -> Unit = { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val i = if (AdhanService.playing) AdhanService.current else intent.getIntExtra("idx", 0).coerceIn(0, 4)
        val bn = Reminders.bn(this)
        fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
        fun label(t: String, size: Float, color: String) = TextView(this).apply {
            text = t; textSize = size; gravity = Gravity.CENTER
            setTextColor(Color.parseColor(color)); setPadding(0, dp(8), 0, dp(8))
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B2A20"))
            setPadding(dp(28), dp(28), dp(28), dp(28))
            addView(label("اللّٰهُ أَكْبَرُ", 36f, "#E9C46A"))
            addView(label(if (bn) Reminders.nameBn(i) else Reminders.nameEn(i), 40f, "#FFFFFF"))
            addView(label(if (bn) "নামাজের ওয়াক্ত হয়েছে" else "It is time to pray", 18f, "#B7D3C6"))
            addView(Button(context).apply {
                text = if (bn) "আজান বন্ধ করুন" else "Stop adhan"
                textSize = 17f; isAllCaps = false; setTextColor(Color.parseColor("#0B2A20"))
                background = GradientDrawable().apply { cornerRadius = dp(28).toFloat(); setColor(Color.parseColor("#E9C46A")) }
                setOnClickListener { AdhanService.stop(this@AdhanActivity); finish() }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(48) })
        })
    }

    // পেজটি আগে থেকে খোলা থাকলে নতুন ওয়াক্তের নাম দিয়ে আবার আঁকা হয়
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }

    override fun onResume() {
        super.onResume()
        AdhanService.onStopped = closer
        if (!AdhanService.playing) finish()
    }

    override fun onDestroy() {
        if (AdhanService.onStopped === closer) AdhanService.onStopped = null
        super.onDestroy()
    }

    /** ভলিউম বাটন চাপলেও আজান থামে (সাধারণ অ্যালার্মের মতো) */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            AdhanService.stop(this); finish(); return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
