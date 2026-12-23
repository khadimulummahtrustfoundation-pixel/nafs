package com.NafsGuard.guard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.view.accessibility.AccessibilityNodeInfo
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
        "com.facebook.katana", "com.facebook.lite", "com.instagram.android", "org.telegram.messenger",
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

    fun picking(c: Context) = System.currentTimeMillis() < sp(c).getLong("pickUntil", 0)
    fun watched(c: Context, pkg: String) =
        if (picking(c)) pkg in known || pkg in apps(c) else pkg in apps(c) && names(c).isNotEmpty()

    /** খোলা চ্যাটের শিরোনাম পড়ে NafsGuard-এ ফিরে আসে, নিশ্চিত করার জন্য */
    fun capture(c: Context, root: AccessibilityNodeInfo, pkg: String) {
        val h = c.resources.displayMetrics.heightPixels
        val skip = listOf("back", "go back", "navigate up", "online", "পিছনে")
        var open = false
        var best = ""
        var bestTop = Int.MAX_VALUE
        var count = 0
        val r = Rect()
        fun walk(n: AccessibilityNodeInfo?, d: Int) {
            if (n == null || count++ > 1500 || d > 40) return
            if (n.isVisibleToUser) {
                n.getBoundsInScreen(r)
                val desc = n.contentDescription?.toString()?.lowercase() ?: ""
                if (n.isEditable) {
                    if (r.top > h * 30 / 100) open = true
                } else if (r.top < h * 14 / 100) {
                    if (desc in skip && desc != "online") open = true
                    val t = n.text?.toString()?.trim() ?: ""
                    // ঘড়ি, ব্যাজ সংখ্যা ইত্যাদি বাদ
                    if (t.any { it.isLetter() } && t.lowercase() !in skip && r.top < bestTop) { best = t; bestTop = r.top }
                }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), d + 1)
        }
        walk(root, 0)
        if (!open || norm(best).length < 2) return
        sp(c).edit().putLong("pickUntil", 0).putString("pending", best).putString("pendingApp", pkg).apply()
        c.startActivity(Intent(c, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }

    private fun startPick(a: Activity) {
        val list = chatApps(a)
        AlertDialog.Builder(a).setTitle("কোন অ্যাপের চ্যাট লক করবেন?")
            .setItems(list.map { it.second }.toTypedArray()) { _, i ->
                val pkg = list[i].first
                val open = a.packageManager.getLaunchIntentForPackage(pkg) ?: return@setItems
                // অ্যাপটি known তালিকায় না থাকলেও যেন চেনা যায়
                put(a, "apps", apps(a) + pkg)
                sp(a).edit().putLong("pickUntil", System.currentTimeMillis() + 60000).apply()
                Toast.makeText(a, "যে চ্যাট বা গ্রুপ লক করবেন সেটায় ট্যাপ করুন", Toast.LENGTH_LONG).show()
                a.startActivity(open)
            }.show()
    }

    private fun confirmPending(a: Activity, refresh: () -> Unit) {
        val name = sp(a).getString("pending", null) ?: return
        val pkg = sp(a).getString("pendingApp", "")!!
        sp(a).edit().remove("pending").apply()
        val box = android.widget.EditText(a).apply { setText(name) }
        AlertDialog.Builder(a).setTitle("এই চ্যাট লক করবেন?").setView(box)
            .setPositiveButton("লক করুন") { _, _ ->
                val n = box.text.toString().trim()
                if (norm(n).length >= 2) { put(a, "apps", apps(a) + pkg); put(a, "names", names(a) + n); refresh() }
            }
            .setNegativeButton("বাতিল", null).show()
    }

    private fun chatApps(c: Context): List<Pair<String, String>> {
        val pm = c.packageManager
        val sms = pm.queryIntentActivities(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")), 0).map { it.activityInfo.packageName }
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(main, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { (p, l) -> p != c.packageName && (p in known || p in sms || listOf("chat", "messenger", "telegram", "whatsapp").any { "$p $l".lowercase().contains(it) }) }
            .distinctBy { it.first }.sortedBy { it.second.lowercase() }
    }

    private fun pick(a: Activity, locked: Boolean, refresh: () -> Unit) {
        val list = chatApps(a)
        val old = apps(a)
        val on = BooleanArray(list.size) { list[it].first in old }
        AlertDialog.Builder(a).setTitle("চ্যাট অ্যাপ বেছে নিন")
            .setMultiChoiceItems(list.map { it.second }.toTypedArray(), on) { _, i, v -> on[i] = v }
            .setPositiveButton("সেভ") { _, _ ->
                val new = list.filterIndexed { i, _ -> on[i] }.map { it.first }.toSet()
                put(a, "apps", if (locked) old + new else new)
                refresh()
            }
            .setNegativeButton("বাতিল", null).show()
    }

    fun card(a: Activity, locked: Boolean, a11y: Boolean, refresh: () -> Unit): LinearLayout {
        val card = Ui.dcard(a)
        val names = names(a).sorted()
        card.addView(Ui.sectionHeader(a, "lock", "চ্যাট ও গ্রুপ লক", "${Ui.bn(names.size)}টি"))
        if (!a11y) card.addView(Ui.note(a, "এটা কাজ করতে \"গার্ড\" চালু থাকতে হবে।", true))
        card.addView(Ui.iconButton(a, "apps", "চ্যাট অ্যাপ বেছে নিন (${Ui.bn(apps(a).size)}টি)", true) { pick(a, locked, refresh) })
        card.addView(Ui.iconButton(a, "add", "চ্যাটে ট্যাপ করে লক করুন") {
            if (a11y) startPick(a) else Toast.makeText(a, "আগে গার্ড চালু করুন", Toast.LENGTH_SHORT).show()
        })
        confirmPending(a, refresh)
        val input = Ui.dedit(a, "অথবা নাম লিখুন")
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
