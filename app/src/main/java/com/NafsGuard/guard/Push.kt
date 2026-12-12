package com.NafsGuard.guard

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging

/** FCM সংক্রান্ত সহায়ক: token আনা, topic-এ যোগ, ইউজারকে নোটিফিকেশন দেখানো */
object Push {
    const val TOPIC_ALL = "all"

    /** FCM token আনে; Firebase সেট না থাকলে বা Google Play Services না থাকলে "" দিয়ে callback */
    fun fetchToken(cb: (String) -> Unit) {
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { t ->
                cb(if (t.isSuccessful) (t.result ?: "") else "")
            }
        } catch (e: Throwable) { cb("") }
    }

    fun subscribeAll() {
        try { FirebaseMessaging.getInstance().subscribeToTopic(TOPIC_ALL) } catch (e: Throwable) {}
    }

    fun unsubscribeAll() {
        try { FirebaseMessaging.getInstance().unsubscribeFromTopic(TOPIC_ALL) } catch (e: Throwable) {}
    }

    /** নতুন token শীটে পাঠানো (রেজিস্টার্ড হলে) */
    fun sendToken(c: Context, token: String) {
        if (!Prefs.registered(c) || token.isEmpty()) return
        val phone = Prefs.phone(c)
        Thread { try { Api.registerToken(phone, token) } catch (e: Exception) {} }.start()
    }

    /** Android 13+ এ নোটিফিকেশন পাঠানোর অনুমতি চায় (দেওয়া থাকলে কিছু করে না) */
    fun askPermission(a: Activity) {
        try {
            if (Build.VERSION.SDK_INT >= 33 && !a.isFinishing &&
                a.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                a.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 91)
            }
        } catch (e: Throwable) {}
    }

    private var nid = 5000

    /** লেখার ভেতরের লিংক (http://, https://, www.) খোঁজার নিয়ম */
    val URL_RE = Regex("(?:https?://|www\\.)[^\\s<>\"']+", RegexOption.IGNORE_CASE)

    /** লিংকের শেষে লেগে থাকা দাঁড়ি-কমা-ব্র্যাকেট ইত্যাদি কেটে ফেলা */
    fun trimUrl(raw: String): String = raw.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '>', '\'', '"', '\u0964')

    /** www.example.com হলে সামনে https:// বসানো */
    fun withScheme(u: String): String = if (u.startsWith("www.", true)) "https://$u" else u

    /** এই লেখাগুলোর মধ্যে প্রথম http/https লিংক; না থাকলে null */
    fun findUrl(vararg texts: String): String? {
        for (t in texts) {
            val m = URL_RE.find(t) ?: continue
            val u = withScheme(trimUrl(m.value))
            if (u.startsWith("http://", true) || u.startsWith("https://", true)) return u
        }
        return null
    }

    /** url: আলাদাভাবে পাঠানো লিংক (data["url"]); বার্তার লেখায় লিংক থাকলে সেটাও ধরা হয় */
    fun notify(c: Context, title: String, body: String, url: String? = null) {
        var text = body
        val extra = url?.trim().orEmpty().let { if (it.isEmpty()) null else withScheme(trimUrl(it)) }
            ?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
        if (extra != null && !text.contains(extra)) text = if (text.isBlank()) extra else text + "\n" + extra
        val link = findUrl(title, text)
        // নোটিফিকেশনে চাপলে বার্তা হারিয়ে যায়, তাই পুরো লেখা ইনবক্সে সেভ রাখা হয় (লিংকসহ)
        try { Prefs.saveNotice(c, title, text, Prefs.now(c)) } catch (e: Throwable) {}
        try {
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(NotificationChannel("nafs_push", "NafsGuard বার্তা", NotificationManager.IMPORTANCE_HIGH))
            }
            val id = nid++
            val inbox = PendingIntent.getActivity(c, id * 2, Intent(c, LoginActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "nafs_push") else Notification.Builder(c)
            b.setContentTitle(title).setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_bell)
                .setAutoCancel(true)
            if (link != null) {
                // লিংক থাকলে নোটিফিকেশনে চাপলেই সরাসরি ব্রাউজারে সাইট খুলবে; পাশে "বার্তা দেখুন" বাটন
                val open = PendingIntent.getActivity(c, id * 2 + 1,
                    Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                b.setContentIntent(open)
                b.addAction(Notification.Action.Builder(
                    Icon.createWithResource(c, R.drawable.ic_bell), "বার্তা দেখুন", inbox).build())
            } else {
                b.setContentIntent(inbox)
            }
            nm.notify(id, b.build())
        } catch (e: Throwable) {}
    }
}
