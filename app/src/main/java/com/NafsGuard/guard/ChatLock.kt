package com.NafsGuard.guard

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.LinearLayout
import android.widget.Toast
import java.text.Normalizer

/** চ্যাট ও গ্রুপ লক: বাছাই করা অ্যাপে নির্দিষ্ট নামের চ্যাট খুললে পেছনে পাঠায়। */
object ChatLock {
    private fun sp(c: Context) = c.getSharedPreferences("chatlock", 0)
    fun apps(c: Context): Set<String> = sp(c).getStringSet("apps", emptySet())!!.toSet()
    fun names(c: Context): Set<String> = sp(c).getStringSet("names", emptySet())!!.toSet()
    private fun put(c: Context, k: String, v: Set<String>) = sp(c).edit().putStringSet(k, v).apply()

    private val known = listOf("com.whatsapp", "com.whatsapp.w4b", "com.facebook.orca", "com.facebook.mlite",
        "com.facebook.katana", "com.facebook.lite", "com.instagram.android", "com.instagram.lite", "org.telegram.messenger",
        "org.telegram.messenger.web", "org.thunderdog.challegram", "com.imo.android.imoim", "com.viber.voip",
        "org.thoughtcrime.securesms", "com.snapchat.android", "com.discord", "jp.naver.line.android",
        "com.tencent.mm", "com.skype.raider", "com.google.android.apps.messaging", "com.zhiliaoapp.musically")

    // দেখতে ইংরেজির মতো অক্ষর (স্মল ক্যাপ, সিরিলিক, গ্রিক)
    private val alike = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢаеорсухіјѕԁοανι".zip("abcdefghijklmnopqrstuvwyzaeopcyxijsdoavi").toMap()

    /** যেকোনো স্টাইলের ফন্ট, ইমোজি, ফাঁকা ও সাজানো চিহ্ন বাদ দিয়ে সাধারণ রূপ */
    fun norm(s: String): String {
        val t = Normalizer.normalize(s, Normalizer.Form.NFKD)
        val out = StringBuilder()
        var i = 0
        while (i < t.length) {
            var cp = t.codePointAt(i)
            i += Character.charCount(cp)
            for (base in intArrayOf(0x1F150, 0x1F170, 0x1F1E6)) if (cp in base..base + 25) cp = 'a'.code + cp - base
            val mark = Character.getType(cp) == Character.NON_SPACING_MARK.toInt() && cp in 0x0980..0x09FF
            if (!Character.isLetterOrDigit(cp) && !mark) continue
            val low = Character.toLowerCase(cp)
            val m = if (low <= 0xFFFF) alike[low.toChar()] else null
            if (m != null) out.append(m) else out.appendCodePoint(low)
        }
        return out.toString()
    }

    /** চ্যাট খোলা (লেখার বক্স বা ব্যাক বাটন আছে) এবং ওপরের শিরোনামে লক করা নাম আছে কিনা */
    fun matches(c: Context, root: AccessibilityNodeInfo): Boolean {
        val keys = names(c).map { norm(it) }.filter { it.length >= 2 }
        val h = c.resources.displayMetrics.heightPixels
        var open = false
        var hit = false
        var count = 0
        val r = Rect()
        fun walk(n: AccessibilityNodeInfo?, d: Int) {
            if (n == null || count++ > 1500 || d > 40 || (open && hit)) return
            if (n.isVisibleToUser) {
                n.getBoundsInScreen(r)
                if (n.isEditable) {
                    if (r.top > h * 30 / 100) open = true
                } else if (r.top < h * 14 / 100) {
                    val desc = n.contentDescription?.toString() ?: ""
                    val d0 = desc.lowercase()
                    if (d0 == "back" || d0 == "go back" || d0 == "navigate up" || d0 == "পিছনে") open = true
                    val title = norm("${n.text ?: ""} $desc")
                    if (keys.any { title.contains(it) }) hit = true
                }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
        }
        walk(root, 0)
        return open && hit
    }

    fun watched(c: Context, pkg: String) = pkg in apps(c) && names(c).isNotEmpty()

    // কিছু অ্যাপ নিজের নাম শুধু "Lite" দেয়, তাই পুরো নাম বসানো
    private val fullNames = mapOf("com.facebook.lite" to "Facebook Lite", "com.instagram.lite" to "Instagram Lite",
        "com.facebook.mlite" to "Messenger Lite")

    private fun chatApps(c: Context): List<Pair<String, String>> {
        val pm = c.packageManager
        val sms = pm.queryIntentActivities(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")), 0).map { it.activityInfo.packageName }
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(main, 0)
            .map { it.activityInfo.packageName to (fullNames[it.activityInfo.packageName] ?: it.loadLabel(pm).toString()) }
            .filter { (p, l) -> p != c.packageName && (p in known || p in sms || listOf("chat", "messenger", "telegram", "whatsapp").any { "$p $l".lowercase().contains(it) }) }
            .distinctBy { it.first }.sortedBy { it.second.lowercase() }
    }

    /** ডার্ক গ্রিন থিমের অ্যাপ বাছাই পপ-আপ: প্রতিটি অ্যাপের আসল লোগোসহ */
    private fun pick(a: Activity, locked: Boolean, refresh: () -> Unit) {
        val list = chatApps(a)
        val old = apps(a)
        val chosen = old.toMutableSet()
        val dialog = Dialog(a)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        fun shape(fill: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
            setColor(fill); cornerRadius = Ui.dp(a, radius).toFloat()
            if (stroke != null) setStroke(Ui.dp(a, 1.5f), stroke)
        }
        fun size(w: Int, h: Int) = LinearLayout.LayoutParams(Ui.dp(a, w), Ui.dp(a, h))

        val rows = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        list.forEach { (pkg, label) ->
            val mark = ImageView(a).apply { setImageResource(R.drawable.ic_check) }
            val row = LinearLayout(a).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10))
            }
            fun paint() {
                val on = pkg in chosen
                row.background = shape(if (on) Ui.withAlpha(Ui.NEON, 34) else Ui.CARD, 16, if (on) Ui.NEON else Ui.CARD_STROKE)
                mark.background = shape(if (on) Ui.NEON else Color.TRANSPARENT, 99, if (on) Ui.NEON else Ui.TXT2)
                mark.setColorFilter(if (on) Color.parseColor("#04281C") else Color.TRANSPARENT)
                mark.setPadding(Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4))
            }
            row.addView(ImageView(a).apply {
                try { setImageDrawable(a.packageManager.getApplicationIcon(pkg)) } catch (e: Exception) { setImageResource(R.drawable.ic_apps) }
            }, size(40, 40))
            row.addView(Ui.dtext(a, label, 16.5f, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = Ui.dp(a, 14) })
            row.addView(mark, size(26, 26))
            row.setOnClickListener {
                if (pkg !in chosen) chosen.add(pkg)
                else if (locked && pkg in old) Toast.makeText(a, "মেইন লক চালু থাকায় সরানো যাবে না", Toast.LENGTH_SHORT).show()
                else chosen.remove(pkg)
                paint()
            }
            paint()
            rows.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { bottomMargin = Ui.dp(a, 8) })
        }

        val box = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 16))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Ui.BG_TOP, Ui.BG_BOTTOM)).apply {
                cornerRadius = Ui.dp(a, 26).toFloat(); setStroke(Ui.dp(a, 1.5f), Ui.NEON)
            }
        }
        box.addView(Ui.logo(a, 58))
        box.addView(Ui.dtext(a, "চ্যাট অ্যাপ বেছে নিন", 20f, true, Ui.NEON).apply { gravity = Gravity.CENTER })
        box.addView(ScrollView(a).apply { addView(rows); isVerticalScrollBarEnabled = false },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { topMargin = Ui.dp(a, 14) })

        val buttons = LinearLayout(a)
        fun half(start: Int) = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = Ui.dp(a, start) }
        buttons.addView(Ui.dbutton(a, "বাতিল", true) { dialog.dismiss() }, half(0))
        buttons.addView(Ui.dbutton(a, "সেভ") {
            // লিস্টে নেই (আনইনস্টল করা) অ্যাপ লক চালু থাকলে রয়ে যাবে
            put(a, "apps", if (locked) old + chosen else chosen.filter { p -> list.any { it.first == p } }.toSet())
            dialog.dismiss()
            refresh()
        }, half(10))
        box.addView(buttons)

        dialog.setContentView(box)
        dialog.show()
        val m = a.resources.displayMetrics
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        // অ্যাপ বেশি হলে পপ-আপ স্ক্রিনের ৮৫% জুড়ে থাকবে, তালিকা স্ক্রল হবে
        dialog.window?.setLayout((m.widthPixels * 0.92f).toInt(),
            if (list.size > 5) (m.heightPixels * 0.85f).toInt() else ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    fun card(a: Activity, locked: Boolean, a11y: Boolean, refresh: () -> Unit): LinearLayout {
        val card = Ui.dcard(a)
        val names = names(a).sorted()
        card.addView(Ui.sectionHeader(a, "lock", "চ্যাট ও গ্রুপ লক", "${Ui.bn(names.size)}টি"))
        if (!a11y) card.addView(Ui.note(a, "এটা কাজ করতে \"গার্ড\" চালু থাকতে হবে।", true))
        card.addView(Ui.iconButton(a, "apps", "চ্যাট অ্যাপ বেছে নিন (${Ui.bn(apps(a).size)}টি)", true) { pick(a, locked, refresh) })
        val input = Ui.dedit(a, "চ্যাট বা গ্রুপের নাম লিখুন")
        card.addView(input)
        card.addView(Ui.iconButton(a, "add", "নাম লক করুন") {
            val n = input.text.toString().trim()
            when {
                norm(n).length < 2 -> Toast.makeText(a, "কমপক্ষে ২ অক্ষরের নাম দিন", Toast.LENGTH_SHORT).show()
                apps(a).isEmpty() -> Toast.makeText(a, "আগে চ্যাট অ্যাপ বেছে নিন", Toast.LENGTH_SHORT).show()
                else -> { put(a, "names", names(a) + n); refresh() }
            }
        })
        names.forEachIndexed { i, n ->
            if (i > 0) card.addView(Ui.divider(a))
            card.addView(Ui.wordRow(a, Ui.tile(a, "lock", 34), n, !locked) { put(a, "names", names(a) - n); refresh() })
        }
        if (locked) card.addView(Ui.note(a, "মেইন লক চালু থাকায় নাম বা অ্যাপ সরানো যাবে না।"))
        return card
    }
}
