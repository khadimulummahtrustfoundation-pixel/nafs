package com.NafsGuard.guard

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class Mosque(val id: Long, val name: String, val lat: Double, val lng: Double, var dist: Double = 0.0)

/** লাইভ দিকনির্দেশক তীর: ফোন যেদিকে মুখ করে আছে তার সাপেক্ষে মসজিদ কোনদিকে */
class ArrowView(c: Context) : View(c) {
    var angle = 0f
        set(v) { field = v; invalidate() }
    var on = false
        set(v) { field = v; invalidate() }

    private val dpf = c.resources.displayMetrics.density
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * dpf }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun onMeasure(w: Int, h: Int) {
        val s = min(MeasureSpec.getSize(w), (200 * dpf).toInt())
        setMeasuredDimension(s, s)
    }

    override fun onDraw(cv: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - 6f * dpf
        ring.color = if (on) Ui.NEON else Ui.CARD_STROKE
        fill.color = if (on) Ui.withAlpha(Ui.NEON, 30) else Ui.withAlpha(Color.WHITE, 8)
        cv.drawCircle(cx, cy, r, fill)
        cv.drawCircle(cx, cy, r, ring)

        cv.save()
        cv.rotate(angle, cx, cy)
        val p = Path().apply {
            moveTo(cx, cy - r * 0.74f)
            lineTo(cx + r * 0.32f, cy + r * 0.46f)
            lineTo(cx, cy + r * 0.24f)
            lineTo(cx - r * 0.32f, cy + r * 0.46f)
            close()
        }
        fill.color = if (on) Ui.NEON else Ui.TXT
        cv.drawPath(p, fill)
        cv.restore()
    }
}

/** কাছের মসজিদ খোঁজা (OpenStreetMap ডেটা) + লাইভ দিক/দূরত্ব + Maps এ রুট */
object MosqueFinder {

    private const val REQ_LOC = 4712

    private fun isBn(c: Context) = Prefs.language(c) != "en"
    private fun tr(c: Context, bn: String, en: String) = if (isBn(c)) bn else en
    private fun dg(c: Context, s: String) = PrayerCalc.digits(s, isBn(c))
    private fun f6(v: Double) = String.format(Locale.US, "%.6f", v)

    // ---- অবস্থা (পেজ খোলা থাকা পর্যন্ত মেমরিতে) ----
    private var act: Activity? = null
    private var lm: LocationManager? = null
    private var sm: SensorManager? = null
    private var locL: LocationListener? = null
    private var headL: SensorEventListener? = null

    private var loc: Location? = null
    private var heading = Float.NaN
    private var decl = 0f
    private var mosques: List<Mosque> = emptyList()
    private var fetching = false
    private var fetchErr = false
    private var fetchedAt: Location? = null
    private var selId = -1L
    private var picked = false
    private var lastRender = 0L

    // ---- লাইভ ভিউ ----
    private var body: LinearLayout? = null
    private var arrow: ArrowView? = null
    private var distTv: TextView? = null
    private var dirTv: TextView? = null
    private var rebuildCb: (() -> Unit)? = null

    // =====================================================================
    // অনুমতি / লোকেশন চালু আছে কিনা
    // =====================================================================
    private fun hasLoc(c: Context): Boolean =
        Build.VERSION.SDK_INT < 23 ||
            c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun locEnabled(c: Context): Boolean {
        val l = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return try {
            l.isProviderEnabled(LocationManager.GPS_PROVIDER) || l.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        } catch (e: Exception) { false }
    }

    private fun openAppSettings(a: Activity) {
        Session.keep = true
        try {
            a.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.packageName}")))
        } catch (e: Exception) { Session.keep = false }
    }

    private fun openLocationSettings(a: Activity) {
        Session.keep = true
        try { a.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } catch (e: Exception) { Session.keep = false }
    }

    // =====================================================================
    // জীবনচক্র
    // =====================================================================
    fun start(a: Activity, m: SensorManager) {
        stopListeners()
        act = a
        sm = m
        if (!hasLoc(a) || !locEnabled(a)) return
        val l = a.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        lm = l

        // সর্বশেষ জানা অবস্থান দিয়ে দ্রুত শুরু
        var best: Location? = loc
        try {
            for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
                val k = l.getLastKnownLocation(p)
                if (k != null && (best == null || k.time > best.time)) best = k
            }
        } catch (e: SecurityException) { }
        if (best != null) onLoc(a, best)

        val ll = object : LocationListener {
            override fun onLocationChanged(location: Location) { onLoc(a, location) }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        locL = ll
        for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            try {
                if (l.isProviderEnabled(p)) l.requestLocationUpdates(p, 3000L, 5f, ll, Looper.getMainLooper())
            } catch (e: Exception) { }
        }
        startHeading(m)
    }

    private fun stopListeners() {
        try { locL?.let { lm?.removeUpdates(it) } } catch (e: Exception) { }
        headL?.let { sm?.unregisterListener(it) }
        locL = null; headL = null; lm = null; sm = null
    }

    fun stop() {
        stopListeners()
        act = null
        body = null; arrow = null; distTv = null; dirTv = null; rebuildCb = null
    }

    // =====================================================================
    // দিক (কম্পাস)
    // =====================================================================
    private fun startHeading(m: SensorManager) {
        val rot = FloatArray(9)
        val ori = FloatArray(3)
        var grav: FloatArray? = null
        var geo: FloatArray? = null

        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                var ready = false
                when (e.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> { SensorManager.getRotationMatrixFromVector(rot, e.values); ready = true }
                    Sensor.TYPE_ACCELEROMETER -> grav = e.values.clone()
                    Sensor.TYPE_MAGNETIC_FIELD -> geo = e.values.clone()
                }
                if (!ready) {
                    val g = grav
                    val mg = geo
                    if (g == null || mg == null) return
                    if (!SensorManager.getRotationMatrix(rot, null, g, mg)) return
                }
                SensorManager.getOrientation(rot, ori)
                val target = (Math.toDegrees(ori[0].toDouble()).toFloat() + decl + 360f) % 360f
                heading = if (heading.isNaN()) target else {
                    val diff = ((target - heading + 540f) % 360f) - 180f
                    (heading + diff * 0.18f + 360f) % 360f
                }
                updateLive()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        headL = l
        val rv = m.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rv != null) {
            m.registerListener(l, rv, SensorManager.SENSOR_DELAY_UI)
        } else {
            val acc = m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val mag = m.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            if (acc != null && mag != null) {
                m.registerListener(l, acc, SensorManager.SENSOR_DELAY_UI)
                m.registerListener(l, mag, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    // =====================================================================
    // অবস্থান পাওয়া গেলে
    // =====================================================================
    private fun onLoc(a: Activity, l: Location) {
        val firstFix = loc == null
        loc = l
        decl = try {
            GeomagneticField(l.latitude.toFloat(), l.longitude.toFloat(), 0f, System.currentTimeMillis()).declination
        } catch (e: Throwable) { 0f }

        for (m in mosques) m.dist = distTo(l, m.lat, m.lng)
        if (mosques.isNotEmpty()) mosques = mosques.sortedBy { it.dist }
        if (!picked && mosques.isNotEmpty()) selId = mosques[0].id

        val fa = fetchedAt
        if (fa == null || fa.distanceTo(l) > 500f) fetch(a, l)

        val now = System.currentTimeMillis()
        if (firstFix || now - lastRender > 8000) render() else updateLive()
    }

    private fun distTo(l: Location, lat: Double, lng: Double): Double {
        val r = FloatArray(1)
        Location.distanceBetween(l.latitude, l.longitude, lat, lng, r)
        return r[0].toDouble()
    }

    private fun bearingTo(l: Location, lat: Double, lng: Double): Float {
        val r = FloatArray(2)
        Location.distanceBetween(l.latitude, l.longitude, lat, lng, r)
        return (r[1] + 360f) % 360f
    }

    // =====================================================================
    // কাছের মসজিদ আনা (OpenStreetMap / Overpass)
    // =====================================================================
    private fun fetch(a: Activity, at: Location) {
        if (fetching) return
        fetching = true
        fetchErr = false
        fetchedAt = at
        val lat = at.latitude
        val lng = at.longitude
        val bn = isBn(a)
        val fallbackName = if (bn) "মসজিদ" else "Mosque"
        Thread {
            var res: List<Mosque>? = null
            try {
                for (radius in intArrayOf(1500, 5000)) {
                    val q = "[out:json][timeout:25];(" +
                        "node[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:$radius,${f6(lat)},${f6(lng)});" +
                        "way[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:$radius,${f6(lat)},${f6(lng)});" +
                        "way[\"building\"=\"mosque\"](around:$radius,${f6(lat)},${f6(lng)});" +
                        ");out center;"
                    val list = overpass(q, at, bn, fallbackName)
                    if (list != null) {
                        res = list
                        if (list.size >= 3) break
                    }
                }
            } catch (e: Exception) { }
            a.runOnUiThread {
                if (act !== a) return@runOnUiThread
                fetching = false
                if (res == null) {
                    fetchErr = true
                } else {
                    fetchErr = false
                    val cur = loc
                    val list = res!!
                    if (cur != null) for (m in list) m.dist = distTo(cur, m.lat, m.lng)
                    mosques = list.sortedBy { it.dist }
                    if (!picked && mosques.isNotEmpty()) selId = mosques[0].id
                }
                render()
            }
        }.start()
    }

    private fun overpass(q: String, at: Location, bn: Boolean, fallbackName: String): List<Mosque>? {
        val hosts = arrayOf("https://overpass-api.de/api/interpreter", "https://overpass.kumi.systems/api/interpreter")
        for (h in hosts) {
            try {
                val conn = URL(h + "?data=" + URLEncoder.encode(q, "UTF-8")).openConnection() as HttpURLConnection
                conn.connectTimeout = 12000
                conn.readTimeout = 25000
                conn.setRequestProperty("User-Agent", "NafsGuard/1.0 (Android)")
                if (conn.responseCode != 200) { conn.disconnect(); continue }
                val txt = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                return parse(txt, at, bn, fallbackName)
            } catch (e: Exception) { }
        }
        return null
    }

    private fun parse(txt: String, at: Location, bn: Boolean, fallbackName: String): List<Mosque> {
        val arr = JSONObject(txt).optJSONArray("elements") ?: return emptyList()
        val all = ArrayList<Mosque>()
        for (i in 0 until arr.length()) {
            val e = arr.optJSONObject(i) ?: continue
            val lat: Double
            val lng: Double
            if (e.has("lat") && e.has("lon")) {
                lat = e.getDouble("lat"); lng = e.getDouble("lon")
            } else {
                val ce = e.optJSONObject("center") ?: continue
                lat = ce.optDouble("lat", Double.NaN); lng = ce.optDouble("lon", Double.NaN)
                if (lat.isNaN() || lng.isNaN()) continue
            }
            val tags = e.optJSONObject("tags")
            var name = ""
            if (tags != null) {
                val order = if (bn) listOf("name:bn", "name", "name:en") else listOf("name:en", "name", "name:bn")
                for (k in order) { val v = tags.optString(k, ""); if (v.isNotBlank()) { name = v; break } }
            }
            if (name.isBlank()) name = fallbackName
            val id = e.optLong("id") * 2 + (if (e.optString("type") == "way") 1 else 0)
            all.add(Mosque(id, name, lat, lng, distTo(at, lat, lng)))
        }
        all.sortBy { it.dist }
        // একই মসজিদের নোড ও বিল্ডিং দুটোই থাকলে একটি রাখা
        val out = ArrayList<Mosque>()
        for (m in all) {
            var dup = false
            for (k in out) {
                val r = FloatArray(1)
                Location.distanceBetween(k.lat, k.lng, m.lat, m.lng, r)
                if (r[0] < 30f) { dup = true; break }
            }
            if (!dup) out.add(m)
            if (out.size >= 12) break
        }
        return out
    }

    // =====================================================================
    // নেভিগেশন (Maps অ্যাপে)
    // =====================================================================
    private fun navigate(a: Activity, m: Mosque, mode: String) {
        Session.keep = true
        val lat = f6(m.lat)
        val lng = f6(m.lng)
        try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lng&mode=$mode"))
            i.setPackage("com.google.android.apps.maps")
            a.startActivity(i)
            return
        } catch (e: Exception) { }
        try {
            a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(m.name)})")))
            return
        } catch (e: Exception) { }
        try {
            val tm = if (mode == "w") "walking" else "driving"
            a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&travelmode=$tm")))
            return
        } catch (e: Exception) { }
        Session.keep = false
    }

    // =====================================================================
    // পেজ
    // =====================================================================
    fun page(a: Activity, rebuild: () -> Unit): LinearLayout {
        act = a
        rebuildCb = rebuild
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val card = Ui.dcard(c)
        card.addView(Ui.sectionHeader(c, "mosque", tr(c, "মসজিদ ফাইন্ডার", "Mosque Finder")))
        val b = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        body = b
        card.addView(b)
        root.addView(card)
        render()
        return root
    }

    private fun target(): Mosque? {
        if (mosques.isEmpty()) return null
        for (m in mosques) if (m.id == selId) return m
        return mosques[0]
    }

    private fun fmtDist(c: Context, m: Double): String =
        if (m < 1000) dg(c, "${m.roundToInt()}") + tr(c, " মি", " m")
        else dg(c, String.format(Locale.US, "%.1f", m / 1000.0)) + tr(c, " কিমি", " km")

    private fun render() {
        val a = act ?: return
        val b = body ?: return
        lastRender = System.currentTimeMillis()
        val c: Context = a
        b.removeAllViews()
        arrow = null; distTv = null; dirTv = null

        fun lp(top: Int = 8) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = Ui.dp(c, top) }

        // ১) অনুমতি
        if (!hasLoc(c)) {
            b.addView(Ui.note(c, tr(c, "কাছের মসজিদ খুঁজতে আপনার লোকেশনের অনুমতি লাগবে।", "Location permission is needed to find nearby mosques."), true))
            b.addView(Ui.dbutton(c, tr(c, "অনুমতি দিন", "Allow")) {
                Session.keep = true
                try {
                    a.requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), REQ_LOC)
                } catch (e: Exception) { Session.keep = false }
            })
            b.addView(Ui.dbutton(c, tr(c, "অ্যাপ সেটিংস খুলুন", "Open app settings"), true) { openAppSettings(a) })
            return
        }
        // ২) লোকেশন বন্ধ
        if (!locEnabled(c)) {
            b.addView(Ui.note(c, tr(c, "ফোনের লোকেশন (GPS) বন্ধ আছে। কাছের মসজিদ দেখতে এটি চালু করুন।", "Your phone's location (GPS) is off. Turn it on to see nearby mosques."), true))
            b.addView(Ui.dbutton(c, tr(c, "লোকেশন চালু করুন", "Turn on location")) { openLocationSettings(a) })
            return
        }
        // ৩) অবস্থান খোঁজা
        val cur = loc
        if (cur == null) {
            b.addView(Ui.note(c, tr(c, "আপনার অবস্থান খোঁজা হচ্ছে… খোলা জায়গায় দ্রুত পাওয়া যায়।", "Finding your location… it is quicker in the open."), false))
            return
        }
        // ৪) মসজিদ খোঁজা
        if (mosques.isEmpty()) {
            if (fetching) {
                b.addView(Ui.note(c, tr(c, "কাছের মসজিদ খোঁজা হচ্ছে…", "Searching for nearby mosques…"), false))
            } else if (fetchErr) {
                b.addView(Ui.note(c, tr(c, "মসজিদের তথ্য আনা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।", "Couldn't load mosque data. Check your internet connection and try again."), true))
                b.addView(Ui.dbutton(c, tr(c, "আবার চেষ্টা করুন", "Try again")) { fetchedAt = null; fetch(a, cur); render() })
            } else {
                b.addView(Ui.note(c, tr(c, "৫ কিমির মধ্যে কোনো মসজিদ পাওয়া যায়নি। ম্যাপের ডেটা এলাকাভেদে অসম্পূর্ণ থাকতে পারে।", "No mosque found within 5 km. Map data may be incomplete in some areas."), false))
                b.addView(Ui.dbutton(c, tr(c, "আবার খুঁজুন", "Search again"), true) { fetchedAt = null; fetch(a, cur); render() })
            }
            return
        }

        // ৫) নির্বাচিত মসজিদ + লাইভ দিক
        val t = target() ?: return
        b.addView(TextView(c).apply {
            text = tr(c, if (picked) "নির্বাচিত মসজিদ" else "নিকটতম মসজিদ", if (picked) "Selected mosque" else "Nearest mosque")
            textSize = 12.5f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false)
        }, lp(4))
        b.addView(TextView(c).apply {
            text = t.name; textSize = 19f; setTextColor(Ui.TXT); typeface = Ui.tf(c, true)
        }, lp(2))

        val dv = TextView(c).apply { textSize = 15f; setTextColor(Ui.NEON); typeface = Ui.tf(c, true) }
        distTv = dv
        b.addView(dv, lp(2))

        val av = ArrowView(c)
        arrow = av
        b.addView(av, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = Ui.dp(c, 10); gravity = Gravity.CENTER_HORIZONTAL
        })

        val dr = TextView(c).apply { textSize = 15f; setTextColor(Ui.TXT); typeface = Ui.tf(c, true); gravity = Gravity.CENTER }
        dirTv = dr
        b.addView(dr, lp(6))

        val btns = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        btns.addView(Ui.dbutton(c, tr(c, "হেঁটে যান", "Walk")) { navigate(a, t, "w") }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = Ui.dp(c, 6); topMargin = Ui.dp(c, 10) }
        })
        btns.addView(Ui.dbutton(c, tr(c, "গাড়িতে যান", "Drive"), true) { navigate(a, t, "d") }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = Ui.dp(c, 6); topMargin = Ui.dp(c, 10) }
        })
        b.addView(btns)
        b.addView(Ui.note(c, tr(c,
            "তীর ও দূরত্ব সরলরেখার হিসাবে লাইভ বদলায়। ফোন সমান করে ধরুন। রাস্তা ধরে ধাপে ধাপে নির্দেশনার জন্য ‘হেঁটে যান’ বা ‘গাড়িতে যান’ চাপুন, Google Maps খুলবে।",
            "The arrow and distance update live in a straight line. Hold the phone flat. For turn-by-turn road directions, tap Walk or Drive to open Google Maps.")))

        // ৬) কাছের মসজিদের তালিকা
        b.addView(Ui.divider(c))
        b.addView(TextView(c).apply {
            text = tr(c, "কাছের মসজিদ", "Nearby mosques"); textSize = 14f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, true)
        }, lp(8))
        for (m in mosques) {
            val sel = m.id == t.id
            val row = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                val p = Ui.dp(c, 12); setPadding(p, Ui.dp(c, 10), p, Ui.dp(c, 10))
                background = GradientDrawable().apply {
                    cornerRadius = Ui.dp(c, 12).toFloat()
                    setColor(if (sel) Ui.withAlpha(Ui.NEON, 22) else Color.TRANSPARENT)
                    if (sel) setStroke(Ui.dp(c, 1), Ui.NEON)
                }
                setOnClickListener { picked = true; selId = m.id; render() }
            }
            row.addView(TextView(c).apply {
                text = m.name; textSize = 14.5f; setTextColor(Ui.TXT); typeface = Ui.tf(c, sel)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(c).apply {
                text = fmtDist(c, m.dist); textSize = 13.5f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false)
            })
            b.addView(row, lp(4))
        }
        if (picked) {
            b.addView(Ui.dbutton(c, tr(c, "নিকটতমটি দেখান", "Show nearest"), true) {
                picked = false; selId = mosques[0].id; render()
            }.apply { layoutParams = lp(10) })
        }
        updateLive()
    }

    /** তীর, দূরত্ব ও দিকের লেখা হালকাভাবে হালনাগাদ (পুরো পেজ আবার না এঁকে) */
    private fun updateLive() {
        val a = act ?: return
        val c: Context = a
        val t = target() ?: return
        val l = loc ?: return
        t.dist = distTo(l, t.lat, t.lng)
        val mins = max(1, (t.dist / 80.0).roundToInt())      // হাঁটার গতি ≈ ৪.৮ কিমি/ঘণ্টা
        distTv?.text = fmtDist(c, t.dist) + (if (t.dist >= 40) "  •  " + dg(c, "$mins") + tr(c, " মিনিট হাঁটা", " min walk") else "")

        val brg = bearingTo(l, t.lat, t.lng)
        val av = arrow
        val dr = dirTv
        if (t.dist < 30) {
            av?.on = true; av?.angle = 0f
            dr?.text = tr(c, "✓ আপনি মসজিদের কাছে পৌঁছে গেছেন", "✓ You have arrived near the mosque")
            dr?.setTextColor(Ui.NEON)
            return
        }
        if (heading.isNaN()) {
            // কম্পাস সেন্সর না থাকলে উত্তর-মুখী তীর
            av?.angle = brg; av?.on = false
            dr?.text = tr(c, "উত্তর থেকে ${dg(c, "${brg.roundToInt()}")}° দিকে", "${brg.roundToInt()}° from north")
            dr?.setTextColor(Ui.TXT)
            return
        }
        val ang = ((brg - heading + 540f) % 360f) - 180f
        av?.angle = ang
        val on = abs(ang) <= 15f
        av?.on = on
        if (on) {
            dr?.text = tr(c, "✓ সোজা সামনে এগোন", "✓ Go straight ahead")
            dr?.setTextColor(Ui.NEON)
        } else {
            val deg = dg(c, "${abs(ang).roundToInt()}°")
            dr?.text = when {
                abs(ang) > 150f -> tr(c, "পেছনে ঘুরুন", "Turn around")
                ang > 0 -> tr(c, "ডানে ঘুরুন $deg", "Turn right $deg")
                else -> tr(c, "বামে ঘুরুন $deg", "Turn left $deg")
            }
            dr?.setTextColor(Ui.TXT)
        }
    }
}
