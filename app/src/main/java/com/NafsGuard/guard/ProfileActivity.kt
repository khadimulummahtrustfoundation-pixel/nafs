package com.NafsGuard.guard

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File

/** প্রোফাইল ছবি: অ্যাপের নিজস্ব ফোল্ডারে থাকে, কোথাও আপলোড হয় না */
object ProfilePhoto {
    private fun file(c: Context) = File(c.filesDir, "profile.jpg")
    fun has(c: Context) = file(c).exists()
    fun delete(c: Context) { file(c).delete() }

    /** গ্যালারির ছবি মাঝখান থেকে বর্গাকারে কেটে, সোজা করে, ছোট করে সেভ */
    fun save(c: Context, uri: Uri): Boolean = try {
        fun open() = c.contentResolver.openInputStream(uri)!!
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 600) sample *= 2
        val src = open().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }!!
        val turn = try {
            when (open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (e: Exception) { 0f }
        val side = minOf(src.width, src.height)
        val scale = minOf(1f, 600f / side)
        val m = Matrix().apply { postScale(scale, scale); postRotate(turn) }
        val out = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side, m, true)
        val tmp = File(c.filesDir, "profile.tmp")
        tmp.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        tmp.renameTo(file(c))
    } catch (e: Throwable) { false }

    /** গোল ছবি (ছবি না থাকলে মানুষের আইকন) */
    fun view(c: Context, size: Int) = ImageView(c).apply {
        val bmp = if (has(c)) BitmapFactory.decodeFile(file(c).path) else null
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL; setColor(Ui.CARD); setStroke(Ui.dp(c, if (size > 60) 3 else 1), Ui.NEON)
        }
        val pad = Ui.dp(c, if (bmp != null) (if (size > 60) 4 else 2) else size / 5)
        setPadding(pad, pad, pad, pad)
        if (bmp == null) setImageResource(R.drawable.ic_person) else {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
            val round = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
            Canvas(round).drawCircle(bmp.width / 2f, bmp.height / 2f, bmp.width / 2f, paint)
            setImageBitmap(round)
        }
        layoutParams = LinearLayout.LayoutParams(Ui.dp(c, size), Ui.dp(c, size))
    }
}

class ProfileActivity : Activity() {
    private val REQ_PHOTO = 41
    private var page = "home"
    private var sharing = false

    private fun s(bn: String, en: String) = if (Prefs.language(this) == "en") en else bn
    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.bars(this)
    }

    override fun onStart() { super.onStart(); Session.started++ }

    override fun onResume() {
        super.onResume()
        Session.keep = false
        if (Access.enforceExpiry(this) || !Prefs.loggedIn(this) || !Session.unlocked) { finish(); return }
        build()
    }

    override fun onStop() {
        super.onStop()
        Session.started = maxOf(0, Session.started - 1)
        if (!Session.keep && Session.started == 0 && !isFinishing && !isChangingConfigurations) Session.unlocked = false
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (page != "home") go("home") else finish()
    }

    private fun go(p: String) { page = p; build() }

    private fun external(i: Intent) {
        Session.keep = true
        try { startActivityForResult(i, if (i.action == Intent.ACTION_GET_CONTENT) REQ_PHOTO else 0) }
        catch (e: Exception) { Session.keep = false; toast(s("খোলা গেল না", "Could not open")) }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode != REQ_PHOTO || resultCode != RESULT_OK || uri == null) return
        if (!ProfilePhoto.save(this, uri)) toast(s("ছবিটি নেওয়া গেল না", "Could not use that photo"))
    }

    private fun pickPhoto() {
        val pick = { external(Intent(Intent.ACTION_GET_CONTENT).setType("image/*")) }
        if (!ProfilePhoto.has(this)) { pick(); return }
        AlertDialog.Builder(this).setItems(arrayOf(s("নতুন ছবি দিন", "Choose new photo"), s("ছবি মুছুন", "Remove photo"))) { _, i ->
            if (i == 0) pick() else { ProfilePhoto.delete(this); build() }
        }.show()
    }

    private fun support() = external(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/rishadhossainmahib")))

    // ফোনে ইনস্টল থাকা অ্যাপের APK-টাই cache-এ কপি করে শেয়ার (ইন্টারনেট লাগে না)
    private fun shareApk() {
        if (BuildConfig.PLAY) {
            external(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "https://play.google.com/store/apps/details?id=$packageName"), "Nafs Guard"))
            return
        }
        if (sharing) return
        // ভাগ করা (split) APK হলে শুধু মূল ফাইল পাঠালে অন্য ফোনে ইনস্টল হবে না
        if (!applicationInfo.splitSourceDirs.isNullOrEmpty()) {
            toast(s("এই ইনস্টল থেকে APK শেয়ার করা যাচ্ছে না", "The APK cannot be shared from this install")); return
        }
        sharing = true
        toast(s("APK তৈরি হচ্ছে…", "Preparing APK…"))
        Thread {
            val apk = try {
                val dir = File(cacheDir, "share").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val version = packageManager.getPackageInfo(packageName, 0).versionName
                val tmp = File(dir, "apk.tmp")
                File(applicationInfo.sourceDir).copyTo(tmp, overwrite = true)
                File(dir, "NafsGuard-$version.apk").takeIf { tmp.renameTo(it) }
            } catch (e: Exception) { null }
            runOnUiThread {
                sharing = false
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (apk == null) { toast(s("APK তৈরি করা গেল না। ফোনে জায়গা আছে কিনা দেখুন।", "Could not prepare the APK. Check free storage.")); return@runOnUiThread }
                val uri = FileProvider.getUriForFile(this, "$packageName.share", apk)
                val send = Intent(Intent.ACTION_SEND)
                    .setType("application/vnd.android.package-archive")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                send.clipData = ClipData.newRawUri(apk.name, uri)
                external(Intent.createChooser(send, s("শেয়ার Nafs Guard APK", "Share Nafs Guard APK"))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            }
        }.start()
    }

    private fun date(t: Long): String {
        if (t <= 0L) return "-"
        val f = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale(s("bn", "en"), "BD"))
        f.timeZone = java.util.TimeZone.getTimeZone("Asia/Dhaka")
        return f.format(java.util.Date(t))
    }

    private fun daysLeft(): String {
        val d = maxOf(0L, (Prefs.expiryAt(this) - Prefs.now(this) + 86_399_999L) / 86_400_000L).toInt()
        return s("${Ui.bn(d)} দিন", "$d days")
    }

    private fun icon(res: Int, size: Int, tint: Int = Ui.NEON) = ImageView(this).apply {
        setImageResource(res); setColorFilter(tint)
        layoutParams = LinearLayout.LayoutParams(Ui.dp(context, size), Ui.dp(context, size))
    }

    private fun label(t: String, size: Float, bold: Boolean = false, color: Int = Ui.TXT) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color); typeface = Ui.tf(context, bold)
    }

    // কার্ডের একটি সারি: আইকন, শিরোনাম (ও ছোট লেখা), ডানে তীর
    private fun row(res: Int, title: String, sub: String? = null, tint: Int = Ui.NEON, onClick: () -> Unit) = LinearLayout(this).apply {
        val c = context
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, Ui.dp(c, 13), 0, Ui.dp(c, 13))
        addView(icon(res, 26, tint))
        addView(LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            addView(label(title, 15.5f, true))
            if (sub != null) addView(label(sub, 12.5f, false, Ui.TXT2))
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = Ui.dp(c, 16) })
        addView(icon(R.drawable.ic_chevron, 18, Ui.TXT2))
        setOnClickListener { onClick() }
    }

    private fun card(vararg rows: View) = Ui.dcard(this).apply {
        setPadding(paddingLeft, Ui.dp(context, 3), paddingRight, Ui.dp(context, 3))
        rows.forEachIndexed { i, v -> if (i > 0) addView(Ui.divider(context)); addView(v) }
    }

    private fun info(title: String, value: String) = Ui.dcard(this).apply {
        addView(label(title, 12.5f, false, Ui.TXT2)); addView(label(value, 16f, true))
    }

    private fun build() {
        val c: Context = this
        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val p = Ui.dp(c, 16); setPadding(p, p, p, p)
        }
        root.addView(LinearLayout(c).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(icon(R.drawable.ic_arrow_forward, 26, Ui.TXT).apply { rotation = 180f; setOnClickListener { onBackPressed() } })
            addView(label(when (page) {
                "account" -> s("অ্যাকাউন্টের তথ্য", "Account Information")
                "sub" -> s("সাবস্ক্রিপশন", "Subscription Details")
                "privacy" -> s("প্রাইভেসি পলিসি", "Privacy Policy")
                "terms" -> s("শর্তাবলি", "Terms & Conditions")
                "settings" -> s("সেটিংস", "Settings")
                else -> s("প্রোফাইল", "Profile")
            }, 20f, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = Ui.dp(c, 16) })
            if (page == "home") addView(icon(R.drawable.ic_pf_gear, 26, Ui.TXT).apply { setOnClickListener { go("settings") } })
        })
        when (page) {
            "account" -> account(root)
            "sub" -> subscription(root)
            "privacy" -> root.addView(Ui.note(c, s(PRIVACY_BN, PRIVACY_EN)))
            "terms" -> root.addView(Ui.note(c, s(TERMS_BN, TERMS_EN)))
            "settings" -> root.addView(Pin.card(this) { build() })
            else -> home(root)
        }
        setContentView(ScrollView(c).apply { background = Ui.bg(); addView(root) })
    }

    private fun home(root: LinearLayout) {
        val c: Context = this
        root.addView(FrameLayout(c).apply {
            addView(ProfilePhoto.view(c, 120), FrameLayout.LayoutParams(Ui.dp(c, 120), Ui.dp(c, 120)))
            addView(Ui.tile(c, "camera", 36, Ui.NEON).apply { elevation = 4f },
                FrameLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36), Gravity.BOTTOM or Gravity.END))
            setOnClickListener { pickPhoto() }
        }, LinearLayout.LayoutParams(Ui.dp(c, 120), Ui.dp(c, 120)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = Ui.dp(c, 16) })
        root.addView(label(Prefs.name(c), 22f, true).apply {
            gravity = Gravity.CENTER
            val badge = getDrawable(R.drawable.ic_verified)!!.apply { setBounds(0, 0, Ui.dp(c, 22), Ui.dp(c, 22)) }
            setCompoundDrawablesRelative(null, null, badge, null)
            compoundDrawablePadding = Ui.dp(c, 6)
            setPadding(0, Ui.dp(c, 10), 0, 0)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { gravity = Gravity.CENTER_HORIZONTAL })
        root.addView(LinearLayout(c).apply {
            gravity = Gravity.CENTER
            addView(icon(R.drawable.ic_phone, 16, Ui.TXT2))
            addView(label(Prefs.phone(c), 15f, false, Ui.TXT2).apply { setPadding(Ui.dp(c, 6), 0, 0, 0) })
        })

        val trial = Prefs.isTrial(c)
        val plan = row(if (trial) R.drawable.ic_free_badge else R.drawable.ic_dc_crown,
            if (trial) s("ফ্রী ট্রায়াল", "Free Trial") else s("প্রিমিয়াম মেম্বার", "Premium Member"),
            s("মেয়াদ: ", "Active until: ") + date(Prefs.expiryAt(c)) + " • " + daysLeft() + s(" বাকি", " left"), Ui.AMBER) { go("sub") }
        if (trial) (plan.getChildAt(0) as ImageView).apply {
            clearColorFilter()   // ব্যাজের নিজের সবুজ-সাদা রং থাকবে
            layoutParams = LinearLayout.LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40))
        }
        root.addView(card(plan))
        root.addView(card(
            row(R.drawable.ic_person, s("অ্যাকাউন্টের তথ্য", "Account Information")) { go("account") },
            row(R.drawable.ic_pf_calendar, s("সাবস্ক্রিপশনের বিবরণ", "Subscription Details")) { go("sub") },
            row(R.drawable.ic_pf_globe, s("ভাষা", "Language Settings"), s("বাংলা", "English")) {
                AlertDialog.Builder(this).setItems(arrayOf("বাংলা", "English")) { _, i ->
                    Prefs.setLanguage(this, if (i == 1) "en" else "bn"); build()
                }.show()
            }))
        root.addView(card(
            row(R.drawable.ic_pf_share, s("শেয়ার Nafs Guard APK", "Share Nafs Guard APK"),
                s("অ্যাপের ফাইল অন্যকে পাঠান", "Send the app file to others")) { shareApk() }))
        root.addView(card(
            row(R.drawable.ic_shield_check, s("প্রাইভেসি পলিসি", "Privacy Policy")) { go("privacy") },
            row(R.drawable.ic_pf_doc, s("শর্তাবলি", "Terms & Conditions")) { go("terms") },
            row(R.drawable.ic_pf_headset, s("সাপোর্টে যোগাযোগ", "Contact Support")) { support() }))
        root.addView(Ui.iconButton(c, "arrow_forward", s("লগআউট", "Logout"), true) { confirmLogout() }.apply {
            (getChildAt(0) as ImageView).setImageResource(R.drawable.ic_pf_logout)
        })
    }

    private fun account(root: LinearLayout) {
        val c: Context = this
        fun field(title: String, value: String, hint: String) = Ui.dedit(c, hint).also {
            root.addView(label(title, 12.5f, false, Ui.TXT2).apply { setPadding(0, Ui.dp(c, 14), 0, 0) })
            it.setText(value); it.isSingleLine = true; root.addView(it)
        }
        val name = field(s("নাম", "Name"), Prefs.name(c), s("আপনার নাম", "Your name"))
        val email = field(s("ইমেইল (ঐচ্ছিক)", "Email (optional)"), Prefs.email(c), "name@example.com")
        val address = field(s("ঠিকানা (ঐচ্ছিক)", "Address (optional)"), Prefs.address(c), s("আপনার ঠিকানা", "Your address"))
        root.addView(info(s("ফোন নম্বর (বদলানো যাবে না)", "Phone number (cannot be changed)"), Prefs.phone(c)))
        root.addView(Ui.dbutton(c, s("সেভ করুন", "Save")) {
            val n = name.text.toString().trim()
            if (n.isEmpty()) { toast(s("নাম লিখুন", "Enter your name")); return@dbutton }
            Prefs.setName(c, n)
            Prefs.setExtra(c, email.text.toString().trim(), address.text.toString().trim())
            toast(s("সেভ হয়েছে", "Saved")); go("home")
        })
        root.addView(Ui.note(c, s("এখানে করা পরিবর্তন শুধু আপনার ফোনে জমা হয়।", "Changes made here are stored only on your phone.")))
    }

    private fun subscription(root: LinearLayout) {
        val c: Context = this
        root.addView(info(s("অবস্থা", "Status"), if (Prefs.isTrial(c)) s("ফ্রী ট্রায়াল", "Free Trial") else s("সক্রিয়", "Active")))
        root.addView(info(s("মেয়াদ শেষ", "Expires on"), date(Prefs.expiryAt(c))))
        root.addView(info(s("বাকি আছে", "Time left"), daysLeft()))
        root.addView(info(s("মেইন লক", "Main lock"), if (Prefs.locked(c)) s("চালু", "On") else s("বন্ধ", "Off")))
        root.addView(Ui.dbutton(c, s("নবায়নের জন্য যোগাযোগ", "Contact to renew")) { support() })
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle(s("লগআউট করবেন?", "Log out?"))
            .setMessage(s("অ্যাপের পর্দা থেকে বের হবেন। সুরক্ষা ও লক আগের মতোই চালু থাকবে।", "You will leave the app screen. Protection and lock stay on."))
            .setPositiveButton(s("লগআউট", "Logout")) { _, _ ->
                Prefs.setSignedOut(this, true)
                LastPage.clear(this)
                Session.unlocked = false
                startActivity(Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            }
            .setNegativeButton(s("বাতিল", "Cancel"), null).show()
    }

    // খসড়া লেখা: প্রকাশের আগে অ্যাপের মালিক যাচাই করবেন
    private val PRIVACY_BN = "• প্রোফাইল ছবি, ইমেইল ও ঠিকানা শুধু আপনার ফোনে থাকে।\n\n• রেজিস্ট্রেশনের সময় নাম, ফোন নম্বর, নোটিফিকেশন টোকেন ও সময় আমাদের সার্ভারে জমা হয়।\n\n• খারাপ শব্দ ধরতে স্ক্রিনের লেখা ফোনেই পরীক্ষা করা হয়।\n\n• সেইফ সার্চ চালু থাকলে DNS অনুরোধ বাইরের DNS সেবায় যায়।\n\n• মসজিদ খুঁজলে আপনার অবস্থান মানচিত্র সেবায় পাঠানো হয়।\n\n• নোটিফিকেশন ও আপডেটের জন্য Google Firebase ব্যবহার হয়।"
    private val PRIVACY_EN = "• Your profile photo, email and address stay only on your phone.\n\n• At registration, your name, phone number, notification token and time are saved on our server.\n\n• Screen text is checked for blocked words on the phone itself.\n\n• When Safe Search is on, DNS requests go to outside DNS services.\n\n• Mosque search sends your location to a map service.\n\n• Google Firebase is used for notifications and updates."
    private val TERMS_BN = "• অ্যাপটি ক্ষতিকর কনটেন্ট থেকে বাঁচতে সাহায্য করে, তবে শতভাগ নিশ্চয়তা দেয় না।\n\n• মেইন লক চালু করলে মেয়াদ শেষ বা অ্যাডমিন খুলে না দেওয়া পর্যন্ত আনইনস্টল করা যায় না।\n\n• মেয়াদ শেষ হলে সুরক্ষা বন্ধ হয়ে যায়।\n\n• নিজের ফোনে, অথবা ব্যবহারকারীর সম্মতি বা অভিভাবকের দায়িত্বে ব্যবহার করুন।"
    private val TERMS_EN = "• The app helps you avoid harmful content but cannot guarantee it blocks everything.\n\n• With Main Lock on, the app cannot be uninstalled until the period ends or an admin unlocks it.\n\n• Protection stops when your membership expires.\n\n• Use it on your own phone, with the user's consent, or as their guardian."
}
