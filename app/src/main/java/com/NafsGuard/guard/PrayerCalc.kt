package com.NafsGuard.guard

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

/**
 * নামাজের সময় হিসাব (সম্পূর্ণ অফলাইন, ইন্টারনেট লাগে না)।
 * সূর্যের অবস্থানের সূত্র: PrayTimes-ধাঁচের জ্যোতির্বিজ্ঞান হিসাব।
 * times[] এর ক্রম: 0 ফজর, 1 সূর্যোদয়, 2 যোহর, 3 আসর, 4 মাগরিব, 5 ইশা (স্থানীয় ঘণ্টা, ০–২৪; হিসাব না হলে NaN)
 */
object PrayerCalc {

    class Method(
        val id: String, val bn: String, val en: String,
        val fajr: Double, val isha: Double,
        val ishaMin: Double = 0.0,        // >0 হলে ইশা = মাগরিব + এত মিনিট
        val maghribAngle: Double = 0.0    // >0 হলে মাগরিব = এই ডিগ্রিতে (জাফরি)
    )

    val METHODS = listOf(
        Method("karachi", "ইসলামিক সায়েন্সেস বিশ্ববিদ্যালয়, করাচি (বাংলাদেশ, ভারত, পাকিস্তান)", "Univ. of Islamic Sciences, Karachi", 18.0, 18.0),
        Method("mwl", "মুসলিম ওয়ার্ল্ড লিগ", "Muslim World League", 18.0, 17.0),
        Method("isna", "ISNA (উত্তর আমেরিকা)", "ISNA (North America)", 15.0, 15.0),
        Method("egypt", "মিশরীয় জেনারেল অথরিটি", "Egyptian General Authority", 19.5, 17.5),
        Method("makkah", "উম্মুল কুরা, মক্কা", "Umm al-Qura, Makkah", 18.5, 0.0, 90.0),
        Method("kuwait", "কুয়েত", "Kuwait", 18.0, 17.5),
        Method("qatar", "কাতার", "Qatar", 18.0, 0.0, 90.0),
        Method("singapore", "সিঙ্গাপুর / মালয়েশিয়া / ইন্দোনেশিয়া", "Singapore / Malaysia / Indonesia", 20.0, 18.0),
        Method("turkey", "তুরস্ক (দিয়ানেত)", "Turkey (Diyanet)", 18.0, 17.0),
        Method("tehran", "তেহরান (শিয়া জাফরি)", "Tehran (Shia Jafari)", 17.7, 14.0, 0.0, 4.5)
    )

    fun method(id: String): Method = METHODS.firstOrNull { it.id == id } ?: METHODS[0]

    /** দেশ অনুযায়ী ডিফল্ট হিসাব-পদ্ধতি */
    fun defaultMethod(cc: String): String = when (cc) {
        "BD", "IN", "PK", "AF", "LK", "NP", "BT", "MV" -> "karachi"
        "SA", "AE", "YE", "OM" -> "makkah"
        "EG", "SD", "LY", "SY", "IQ", "LB", "JO", "PS", "DZ", "TN", "MA" -> "egypt"
        "KW", "BH" -> "kuwait"
        "QA" -> "qatar"
        "SG", "MY", "ID", "BN" -> "singapore"
        "TR" -> "turkey"
        "IR" -> "tehran"
        "US", "CA" -> "isna"
        else -> "mwl"
    }

    /** আসরের ছায়ার অনুপাত: ২ = হানাফি, ১ = শাফেয়ি/মালেকি/হাম্বলি */
    fun defaultAsr(cc: String): Int = when (cc) {
        "BD", "IN", "PK", "AF", "NP", "LK", "UZ", "TJ", "KG", "TM", "KZ" -> 2
        else -> 1
    }

    // ---------- গাণিতিক সহায়ক ----------
    private fun dtr(d: Double) = d * PI / 180.0
    private fun rtd(r: Double) = r * 180.0 / PI
    private fun sinD(d: Double) = sin(dtr(d))
    private fun cosD(d: Double) = cos(dtr(d))
    private fun tanD(d: Double) = tan(dtr(d))
    private fun arcSinD(x: Double) = rtd(asin(x))
    private fun arcCosD(x: Double) = rtd(acos(x))
    private fun arcTan2D(y: Double, x: Double) = rtd(atan2(y, x))
    private fun arcCotD(x: Double) = rtd(atan(1.0 / x))
    private fun fixAngle(a: Double) = (a - 360.0 * floor(a / 360.0))
    private fun fixHour(a: Double) = (a - 24.0 * floor(a / 24.0))

    private fun julian(y0: Int, m0: Int, d: Int): Double {
        var y = y0; var m = m0
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> { // (declination, equation of time)
        val dd = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * dd)
        val q = fixAngle(280.459 + 0.98564736 * dd)
        val l = fixAngle(q + 1.915 * sinD(g) + 0.020 * sinD(2 * g))
        val e = 23.439 - 0.00000036 * dd
        val ra = arcTan2D(cosD(e) * sinD(l), cosD(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = arcSinD(sinD(e) * sinD(l))
        return decl to eqt
    }

    /**
     * y/m/d তারিখের সময়সূচি। lat/lng ডিগ্রিতে, tzHours = ওই এলাকার UTC অফসেট (ঘণ্টা)।
     */
    fun compute(y: Int, m: Int, d: Int, lat: Double, lng: Double, tzHours: Double, meth: Method, asrFactor: Int): DoubleArray {
        val jd = julian(y, m, d) - lng / (15.0 * 24.0)

        fun midDay(t: Double) = fixHour(12.0 - sunPosition(jd + t).second)
        fun angleTime(angle: Double, t: Double, ccw: Boolean): Double {
            val decl = sunPosition(jd + t).first
            val noon = midDay(t)
            val v = (-sinD(angle) - sinD(decl) * sinD(lat)) / (cosD(decl) * cosD(lat))
            val tt = 1.0 / 15.0 * arcCosD(v)   // v ∈ [-1,1] না হলে NaN (মেরু অঞ্চল)
            return noon + if (ccw) -tt else tt
        }
        fun asrTime(factor: Int, t: Double): Double {
            val decl = sunPosition(jd + t).first
            val angle = -arcCotD(factor + tanD(abs(lat - decl)))
            return angleTime(angle, t, false)
        }

        // দুইবার হিসাব: প্রথমবার আনুমানিক সময় ধরে, দ্বিতীয়বার সেই ফল ধরে (নির্ভুলতার জন্য)
        val rs = 0.833
        var g = doubleArrayOf(5.0, 6.0, 12.0, 15.0, 18.0, 19.0)   // ফজর, সূর্যোদয়, যোহর, আসর, সূর্যাস্ত, ইশা
        var r = g
        for (iter in 0 until 2) {
            val ssN = angleTime(rs, g[4] / 24.0, false)
            val mgN = if (meth.maghribAngle > 0) angleTime(meth.maghribAngle, g[4] / 24.0, false) else ssN
            r = doubleArrayOf(
                angleTime(meth.fajr, g[0] / 24.0, true),
                angleTime(rs, g[1] / 24.0, true),
                midDay(g[2] / 24.0),
                asrTime(asrFactor, g[3] / 24.0),
                mgN,
                if (meth.ishaMin > 0) mgN + meth.ishaMin / 60.0 else angleTime(meth.isha, g[5] / 24.0, false)
            )
            // পরের ধাপের অনুমানে NaN এড়াতে পুরোনো মান রাখা
            g = DoubleArray(6) { if (r[it].isNaN()) g[it] else r[it] }
        }

        val shift = tzHours - lng / 15.0
        val t = DoubleArray(6) { r[it] + shift }

        // উচ্চ অক্ষাংশে ফজর/ইশা না হলে রাতের অংশ দিয়ে হিসাব (angle-based)
        val night = fixHour(t[1] - t[4] + 24.0).let { if (t[1].isNaN() || t[4].isNaN()) Double.NaN else it }
        if (!night.isNaN()) {
            val pf = meth.fajr / 60.0
            val pi = (if (meth.ishaMin > 0) 18.0 else meth.isha) / 60.0
            if (t[0].isNaN() || fixHour(t[1] - t[0] + 24.0) > pf * night) t[0] = t[1] - pf * night
            if (meth.ishaMin <= 0 && (t[5].isNaN() || fixHour(t[5] - t[4] + 24.0) > pi * night)) t[5] = t[4] + pi * night
        }
        return DoubleArray(6) { if (t[it].isNaN()) Double.NaN else fixHour(t[it] + 0.5 / 60.0) } // নিকটতম মিনিটে
    }

    /** y/m/d (ওই এলাকার স্থানীয় তারিখ) → UTC epoch millis এ ছয়টি সময়ের তালিকা */
    fun computeEpoch(y: Int, m: Int, d: Int, lat: Double, lng: Double, tz: TimeZone, meth: Method, asrFactor: Int): LongArray {
        val local = Calendar.getInstance(tz).apply { clear(); set(y, m - 1, d, 12, 0, 0) }
        val tzh = tz.getOffset(local.timeInMillis) / 3600000.0
        val h = compute(y, m, d, lat, lng, tzh, meth, asrFactor)
        val utcMid = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m - 1, d, 0, 0, 0) }.timeInMillis
        return LongArray(6) { if (h[it].isNaN()) -1L else utcMid + ((h[it] - tzh) * 3600000.0).roundToLong() }
    }

    // ---------- ফরম্যাট ----------
    private val BN_DIGITS = "০১২৩৪৫৬৭৮৯"
    fun digits(s: String, bn: Boolean) =
        if (!bn) s else s.map { if (it in '0'..'9') BN_DIGITS[it - '0'] else it }.joinToString("")

    /** ঘণ্টা (দশমিক) → "৫:১৬" (১২ ঘণ্টা, AM/PM ছাড়া) */
    fun hm12(h: Double, bn: Boolean): String {
        if (h.isNaN()) return "--:--"
        val tot = ((h * 60.0).roundToInt() % 1440 + 1440) % 1440
        var hh = tot / 60 % 12; if (hh == 0) hh = 12
        val mm = tot % 60
        return digits("$hh:${mm.toString().padStart(2, '0')}", bn)
    }

    fun ampm(h: Double) = if ((((h * 60.0).roundToInt() % 1440 + 1440) % 1440) / 60 < 12) "AM" else "PM"
}
