package com.NafsGuard.guard

import android.app.Activity
import android.util.Base64
import android.widget.LinearLayout
import android.widget.Toast
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** ঐচ্ছিক অফলাইন পাসওয়ার্ড: অ্যাপে ঢোকার সময় প্রতিবার লাগে। শুধু ফোনে hash করে রাখা হয়, ইন্টারনেট লাগে না। */
object Pin {
    private const val ITER = 20000

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITER, 256)).encoded

    fun has(c: android.content.Context) = Prefs.pinHash(c).isNotEmpty()

    fun set(c: android.content.Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        Prefs.setPin(c, Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP), Base64.encodeToString(salt, Base64.NO_WRAP))
    }

    fun check(c: android.content.Context, pin: String): Boolean {
        if (!has(c)) return true
        return try {
            val salt = Base64.decode(Prefs.pinSalt(c), Base64.NO_WRAP)
            val want = Base64.decode(Prefs.pinHash(c), Base64.NO_WRAP)
            MessageDigest.isEqual(want, hash(pin, salt))
        } catch (e: Exception) { false }
    }

    fun clear(c: android.content.Context) = Prefs.clearPin(c)

    /** প্রিমিয়াম ডার্ক ডায়ালগ; validate ভুল হলে বার্তা ফেরত দেয় (ডায়ালগ খোলা থাকে), ঠিক হলে null */
    private fun ask(
        act: Activity, title: String, sub: String, hint: String, step: String? = null,
        icon: String = "key", ok: String = "ঠিক আছে",
        validate: (String) -> String? = { null }, onOk: (String) -> Unit
    ) = PremiumUi.passwordDialog(act, title, sub, hint, step, icon, ok, validate, onOk)

    private fun toast(a: Activity, s: String) = Toast.makeText(a, Lang.t(a, s), Toast.LENGTH_LONG).show()

    private const val MIN_ERR = "কমপক্ষে ৪ অক্ষর দিন"
    private const val SUB_NEW = "প্রতিবার অ্যাপে ঢুকতে এটি লাগবে। ইন্টারনেট ছাড়াই কাজ করে।"

    /** মূল পেজে যোগ করার কার্ড */
    fun card(act: Activity, refresh: () -> Unit): LinearLayout {
        val c = act
        val k = Ui.dcard(c)
        k.addView(Ui.sectionHeader(c, "key", "অফলাইন পাসওয়ার্ড (ঐচ্ছিক)"))
        if (!has(c)) {
            k.addView(Ui.note(c, "সেট করলে অ্যাপে ঢুকতে প্রতিবার এই পাসওয়ার্ড লাগবে। ইন্টারনেট ছাড়াই কাজ করে।"))
            k.addView(Ui.dbutton(c, "পাসওয়ার্ড সেট করুন") {
                ask(act, "নতুন পাসওয়ার্ড", SUB_NEW, "কমপক্ষে ৪ অক্ষর", "ধাপ ১ / ২",
                    validate = { if (it.length < 4) MIN_ERR else null }) { a ->
                    ask(act, "আবার লিখুন", "নিশ্চিত করতে একই পাসওয়ার্ড আবার লিখুন।", "পাসওয়ার্ড নিশ্চিত করুন", "ধাপ ২ / ২",
                        ok = "নিশ্চিত করুন",
                        validate = { if (it != a) "দুটি মিলছে না" else null }) {
                        set(c, a); toast(act, "পাসওয়ার্ড সেট হয়েছে"); refresh()
                    }
                }
            })
        } else {
            k.addView(Ui.note(c, "চালু আছে। ভুলে গেলে অ্যাডমিনকে জানান।"))
            k.addView(Ui.dbutton(c, "পাসওয়ার্ড বদলান", true) {
                ask(act, "বর্তমান পাসওয়ার্ড", "চালিয়ে যেতে আপনার এখনকার পাসওয়ার্ড দিন।", "বর্তমান পাসওয়ার্ড", "ধাপ ১ / ২",
                    icon = "lock", validate = { if (!check(c, it)) "বর্তমান পাসওয়ার্ড ভুল" else null }) {
                    ask(act, "নতুন পাসওয়ার্ড", SUB_NEW, "কমপক্ষে ৪ অক্ষর", "ধাপ ২ / ২",
                        validate = { if (it.length < 4) MIN_ERR else null }) { a ->
                        set(c, a); toast(act, "পাসওয়ার্ড বদলেছে"); refresh()
                    }
                }
            })
            k.addView(Ui.dbutton(c, "পাসওয়ার্ড বন্ধ করুন", true) {
                ask(act, "পাসওয়ার্ড বন্ধ করুন", "বন্ধ করতে আপনার বর্তমান পাসওয়ার্ড দিন।", "বর্তমান পাসওয়ার্ড",
                    icon = "lock", ok = "নিশ্চিত করুন",
                    validate = { if (!check(c, it)) "পাসওয়ার্ড ভুল" else null }) {
                    clear(c); toast(act, "পাসওয়ার্ড বন্ধ হয়েছে"); refresh()
                }
            })
        }
        return k
    }
}
