package com.NafsGuard.guard

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** কম্পাসের ছবি: ডায়াল ঘোরে, কিবলার দিকে কাবার চিহ্ন থাকে */
class CompassView(c: Context, private val qibla: Float) : View(c) {

    var heading = 0f
        set(v) { field = v; invalidate() }

    private val dpf = c.resources.displayMetrics.density
    private fun d(v: Int) = v * dpf

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * dpf; color = Ui.CARD_STROKE }
    private val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f * dpf; color = Ui.TXT3 }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; textSize = 16f * dpf; color = Ui.TXT2; typeface = Typeface.DEFAULT_BOLD
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 3f * dpf; color = Ui.NEON; strokeCap = Paint.Cap.ROUND }
    private val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * dpf; color = Ui.AMBER }
    private val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.parseColor("#0A0F0D") }
    private val pointer = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Ui.TXT }

    /** ধনাত্মক = ডানে ঘুরতে হবে, ঋণাত্মক = বামে */
    fun delta(): Float = ((qibla - heading + 540f) % 360f) - 180f
    fun aligned(): Boolean = abs(delta()) <= 3f

    override fun onMeasure(w: Int, h: Int) {
        val s = MeasureSpec.getSize(w)
        setMeasuredDimension(s, s)
    }

    override fun onDraw(cv: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - d(16)
        val ok = aligned()
        ring.color = if (ok) Ui.NEON else Ui.CARD_STROKE
        fill.color = if (ok) Ui.withAlpha(Ui.NEON, 30) else Ui.withAlpha(Color.WHITE, 8)
        cv.drawCircle(cx, cy, r, fill)
        cv.drawCircle(cx, cy, r, ring)

        // ডায়াল: ফোন যেদিকে ঘোরে, উল্টো দিকে ঘোরে (উত্তর সবসময় ঠিক জায়গায় থাকে)
        cv.save()
        cv.rotate(-heading, cx, cy)

        for (i in 0 until 36) {
            val len = if (i % 3 == 0) d(12) else d(6)
            cv.drawLine(cx, cy - r + d(2), cx, cy - r + d(2) + len, tick)
            cv.rotate(10f, cx, cy)
        }
        val labels = arrayOf("N", "E", "S", "W")
        for (i in 0..3) {
            txt.color = if (i == 0) Ui.AMBER else Ui.TXT2
            cv.drawText(labels[i], cx, cy - r + d(40), txt)
            cv.rotate(90f, cx, cy)
        }

        // কিবলার দিক: কেন্দ্র থেকে রেখা + কাবার চিহ্ন
        cv.save()
        cv.rotate(qibla, cx, cy)
        cv.drawLine(cx, cy - d(6), cx, cy - r + d(34), line)
        val s = d(15)
        val my = cy - r
        cv.drawRect(cx - s, my - s, cx + s, my + s, black)
        cv.drawRect(cx - s, my - s, cx + s, my + s, gold)
        cv.drawLine(cx - s, my - s * 0.35f, cx + s, my - s * 0.35f, gold)
        cv.restore()

        cv.restore()

        // স্থির ত্রিভুজ: ফোন যেদিকে মুখ করে আছে
        val tri = Path().apply {
            moveTo(cx, cy - r + d(6))
            lineTo(cx - d(9), cy - r - d(12))
            lineTo(cx + d(9), cy - r - d(12))
            close()
        }
        pointer.color = if (ok) Ui.NEON else Ui.TXT
        cv.drawPath(tri, pointer)
        fill.color = if (ok) Ui.NEON else Ui.TXT2
        cv.drawCircle(cx, cy, d(5), fill)
    }
}

/** "আরও" ট্যাবের দুটি টুল: কিবলা ফাইন্ডার ও পদক্ষেপ গণনা */
object Tools {

    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262
    private const val REQ_ACT = 4711

    private fun isBn(c: Context) = Prefs.language(c) != "en"
    private fun tr(c: Context, bn: String, en: String) = if (isBn(c)) bn else en
    private fun dg(c: Context, s: String) = PrayerCalc.digits(s, isBn(c))
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("tools", Context.MODE_PRIVATE)

    // ---- লাইভ রেফারেন্স (পেজ বন্ধ হলে stop() এ মুছে যায়) ----
    private var sm: SensorManager? = null
    private var stepL: SensorEventListener? = null
    private var qiblaL: SensorEventListener? = null

    private var stepNum: TextView? = null
    private var stepFill: View? = null
    private var stepRest: View? = null
    private var stepDist: TextView? = null
    private var stepCal: TextView? = null
    private var stepPct: TextView? = null
    private var lastRaw = -1L

    private var compass: CompassView? = null
    private var qStatus: TextView? = null
    private var qCalib: TextView? = null

    // =====================================================================
    // শুরু / বন্ধ
    // =====================================================================
    fun start(a: Activity, which: String) {
        unregister()
        val m = a.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sm = m
        if (which == MoreActivity.STEPS) {
            if (!hasActPerm(a)) return
            val s = m.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
            val l = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) { onStepEvent(a, e.values[0].toLong()) }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            stepL = l
            m.registerListener(l, s, SensorManager.SENSOR_DELAY_UI)
        } else if (which == MoreActivity.QIBLA) {
            startQibla(a, m)
        } else if (which == MoreActivity.MOSQUE) {
            MosqueFinder.start(a, m)
        }
    }

    private fun unregister() {
        val m = sm
        if (m != null) {
            stepL?.let { m.unregisterListener(it) }
            qiblaL?.let { m.unregisterListener(it) }
        }
        stepL = null; qiblaL = null; sm = null
    }

    fun stop() {
        unregister()
        MosqueFinder.stop()
        stepNum = null; stepFill = null; stepRest = null; stepDist = null; stepCal = null; stepPct = null
        compass = null; qStatus = null; qCalib = null
    }

    // =====================================================================
    // কিবলা ফাইন্ডার
    // =====================================================================
    private fun qiblaBearing(lat: Double, lng: Double): Double {
        val p1 = Math.toRadians(lat); val p2 = Math.toRadians(KAABA_LAT)
        val dl = Math.toRadians(KAABA_LNG - lng)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    private fun distanceKm(lat: Double, lng: Double): Double {
        val r = 6371.0
        val p1 = Math.toRadians(lat); val p2 = Math.toRadians(KAABA_LAT)
        val dp = p2 - p1; val dl = Math.toRadians(KAABA_LNG - lng)
        val h = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }

    fun qiblaPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val bn = isBn(c)
        val p = JPrefs.place(c)
        val bearing = qiblaBearing(p.lat, p.lng).toFloat()
        val km = distanceKm(p.lat, p.lng).roundToInt()
        val area = if (bn && p.bn != null) p.bn else p.en

        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val card = Ui.dcard(c)
        card.addView(Ui.sectionHeader(c, "compass", tr(c, "কিবলা ফাইন্ডার", "Qibla Finder")))

        val m = c.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val hasSensor = m.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null && m.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
        if (!hasSensor) {
            card.addView(Ui.note(c, tr(c, "এই ফোনে কম্পাস সেন্সর নেই, তাই লাইভ কম্পাস চালানো যাচ্ছে না।", "This phone has no compass sensor, so the live compass can't run."), true))
        }

        val cv = CompassView(c, bearing)
        compass = cv
        card.addView(cv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = Ui.dp(c, 8)
        })

        val st = TextView(c).apply {
            text = if (hasSensor) tr(c, "ফোন ঘুরিয়ে কাবার চিহ্ন উপরে আনুন", "Turn your phone until the Kaaba mark is at the top") else ""
            textSize = 15f; setTextColor(Ui.TXT); typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        }
        qStatus = st
        card.addView(st, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 6) })

        val calib = TextView(c).apply {
            textSize = 12.5f; setTextColor(Ui.AMBER); typeface = Ui.tf(c, false); gravity = Gravity.CENTER; visibility = View.GONE
            text = tr(c, "সেন্সরের নির্ভুলতা কম। ফোনটি বাতাসে ৮ (আট) আকারে ঘুরিয়ে ক্যালিব্রেট করুন।", "Low sensor accuracy. Move the phone in a figure-8 to calibrate.")
        }
        qCalib = calib
        card.addView(calib, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 4) })

        card.addView(Ui.divider(c))
        card.addView(infoRow(c, tr(c, "এলাকা", "Location"), area))
        card.addView(infoRow(c, tr(c, "কিবলার দিক (উত্তর থেকে)", "Qibla bearing (from north)"), dg(c, "${bearing.roundToInt()}°")))
        card.addView(infoRow(c, tr(c, "মক্কা থেকে দূরত্ব", "Distance to Makkah"), dg(c, "$km") + tr(c, " কিমি", " km")))
        card.addView(Ui.note(c, tr(c,
            "ফোন মাটির সমান্তরালে সমান করে ধরুন এবং চুম্বক বা ধাতব জিনিস থেকে দূরে রাখুন। এলাকা নামাজের সময়সূচি পেজে বদলানো যায়।",
            "Hold the phone flat and keep it away from magnets and metal. You can change the location from the Prayer Times page.")))
        root.addView(card)
        return root
    }

    private fun startQibla(a: Activity, m: SensorManager) {
        val cv = compass ?: return
        val p = JPrefs.place(a)
        val decl = try { GeomagneticField(p.lat.toFloat(), p.lng.toFloat(), 0f, System.currentTimeMillis()).declination } catch (e: Throwable) { 0f }

        val rot = FloatArray(9)
        val ori = FloatArray(3)
        var grav: FloatArray? = null
        var geo: FloatArray? = null
        var cur = Float.NaN
        val c: Context = a

        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                when (e.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> SensorManager.getRotationMatrixFromVector(rot, e.values)
                    Sensor.TYPE_ACCELEROMETER -> { grav = e.values.clone(); return update(rot, ori, grav, geo) }
                    Sensor.TYPE_MAGNETIC_FIELD -> { geo = e.values.clone(); return update(rot, ori, grav, geo) }
                    else -> return
                }
                applyHeading(rot, ori)
            }

            private fun update(r: FloatArray, o: FloatArray, g: FloatArray?, mg: FloatArray?) {
                if (g == null || mg == null) return
                if (!SensorManager.getRotationMatrix(r, null, g, mg)) return
                applyHeading(r, o)
            }

            private fun applyHeading(r: FloatArray, o: FloatArray) {
                SensorManager.getOrientation(r, o)
                val target = ((Math.toDegrees(o[0].toDouble()).toFloat() + decl) + 360f) % 360f
                cur = if (cur.isNaN()) target else {
                    val diff = ((target - cur + 540f) % 360f) - 180f
                    (cur + diff * 0.18f + 360f) % 360f
                }
                cv.heading = cur
                showQiblaStatus(c, cv)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor == null) return
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    qCalib?.visibility = if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) View.VISIBLE else View.GONE
                }
            }
        }
        qiblaL = l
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

    private fun showQiblaStatus(c: Context, cv: CompassView) {
        val t = qStatus ?: return
        val d = cv.delta()
        if (cv.aligned()) {
            t.text = tr(c, "✓ আপনি কিবলার দিকে মুখ করে আছেন", "✓ You are facing the Qibla")
            t.setTextColor(Ui.NEON)
        } else {
            val deg = dg(c, "${abs(d).roundToInt()}°")
            t.text = if (d > 0) tr(c, "ডানে ঘুরুন $deg", "Turn right $deg") else tr(c, "বামে ঘুরুন $deg", "Turn left $deg")
            t.setTextColor(Ui.TXT)
        }
    }

    // =====================================================================
    // পদক্ষেপ গণনা
    // =====================================================================
    private fun hasActPerm(c: Context): Boolean =
        Build.VERSION.SDK_INT < 29 || c.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    private fun dayKey(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun goal(c: Context): Int = sp(c).getInt("stepGoal", 10000)

    private fun todaySteps(c: Context): Int {
        val s = sp(c)
        return if (s.getString("stepDay", "") == dayKey()) s.getInt("stepToday", 0) else 0
    }

    private fun onStepEvent(c: Context, raw: Long) {
        lastRaw = raw
        val s = sp(c)
        val day = dayKey()
        val sameDay = s.getString("stepDay", "") == day
        var today = if (sameDay) s.getInt("stepToday", 0) else 0
        val last = s.getLong("stepLast", -1L)
        if (sameDay && last >= 0) {
            var d = raw - last
            if (d < 0) d = raw          // ফোন রিস্টার্ট হলে সেন্সর শূন্য থেকে শুরু হয়
            today += d.toInt()
        }
        s.edit().putString("stepDay", day).putInt("stepToday", today).putLong("stepLast", raw).apply()
        showSteps(c, today)
    }

    private fun setWeight(v: View?, w: Float) {
        if (v == null) return
        val lp = v.layoutParams as? LinearLayout.LayoutParams ?: return
        lp.weight = w.coerceAtLeast(0.0001f)
        v.layoutParams = lp
    }

    private fun showSteps(c: Context, steps: Int) {
        val goal = goal(c)
        val frac = (steps.toFloat() / goal).coerceIn(0f, 1f)
        stepNum?.text = dg(c, "$steps")
        setWeight(stepFill, frac)
        setWeight(stepRest, 1f - frac)
        val km = steps * 0.75 / 1000.0
        stepDist?.text = dg(c, String.format(Locale.US, "%.2f", km)) + tr(c, " কিমি", " km")
        stepCal?.text = dg(c, "${(steps * 0.04).roundToInt()}") + tr(c, " ক্যালরি", " kcal")
        stepPct?.text = dg(c, "${(steps * 100f / goal).roundToInt()}%")
    }

    /** আজকের গণনা ০ করে এখন থেকে নতুন করে গোনা শুরু */
    private fun resetSteps(c: Context) {
        val e = sp(c).edit().putString("stepDay", dayKey()).putInt("stepToday", 0)
        e.putLong("stepLast", if (lastRaw >= 0) lastRaw else -1L)   // -১ হলে পরের রিডিং থেকে বেসলাইন ধরা হবে
        e.apply()
        showSteps(c, 0)
    }

    private fun confirmReset(a: Activity) {
        AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setMessage(tr(a, "আজকের পদক্ষেপ ০ করে নতুন করে গোনা শুরু হবে। নিশ্চিত?", "Today's steps will be reset to 0 and counting will start again. Are you sure?"))
            .setPositiveButton(tr(a, "রিসেট করুন", "Reset")) { _, _ -> resetSteps(a) }
            .setNegativeButton(tr(a, "বাতিল", "Cancel"), null)
            .show()
    }

    private fun openAppSettings(a: Activity) {
        Session.keep = true
        try {
            a.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.packageName}")))
        } catch (e: Exception) { Session.keep = false }
    }

    fun stepsPage(a: Activity, rebuild: () -> Unit): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val card = Ui.dcard(c)
        card.addView(Ui.sectionHeader(c, "steps", tr(c, "পদক্ষেপ গণনা", "Step Counter")))
        root.addView(card)

        val m = c.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        if (m.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) {
            card.addView(Ui.note(c, tr(c, "এই ফোনে স্টেপ কাউন্টার সেন্সর নেই, তাই পদক্ষেপ গোনা যাবে না।", "This phone has no step counter sensor, so steps can't be counted."), true))
            return root
        }
        if (!hasActPerm(c)) {
            card.addView(Ui.note(c, tr(c, "পদক্ষেপ গুনতে ‘শারীরিক কার্যকলাপ’ (Physical activity) অনুমতি লাগবে।", "Step counting needs the 'Physical activity' permission."), true))
            card.addView(Ui.dbutton(c, tr(c, "অনুমতি দিন", "Allow")) {
                Session.keep = true
                try { a.requestPermissions(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION), REQ_ACT) } catch (e: Exception) { Session.keep = false }
            })
            card.addView(Ui.dbutton(c, tr(c, "অ্যাপ সেটিংস খুলুন", "Open app settings"), true) { openAppSettings(a) })
            return root
        }

        // বড় সংখ্যা
        card.addView(TextView(c).apply {
            text = tr(c, "আজকের পদক্ষেপ", "Steps today"); textSize = 13.5f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = Ui.dp(c, 8) })
        val num = TextView(c).apply { textSize = 54f; setTextColor(Ui.NEON); typeface = Ui.tf(c, true); gravity = Gravity.CENTER }
        stepNum = num
        card.addView(num, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // অগ্রগতি বার
        val fill = View(c).apply { background = GradientDrawable().apply { cornerRadius = Ui.dp(c, 6).toFloat(); setColor(Ui.NEON) } }
        val rest = View(c)
        stepFill = fill; stepRest = rest
        card.addView(LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply { cornerRadius = Ui.dp(c, 6).toFloat(); setColor(Color.parseColor("#1A4435")) }
            addView(fill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.0001f))
            addView(rest, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 10)).apply { topMargin = Ui.dp(c, 6); bottomMargin = Ui.dp(c, 10) })

        val dist = TextView(c); val cal = TextView(c); val pct = TextView(c)
        stepDist = dist; stepCal = cal; stepPct = pct
        val stats = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            Triple(dist, tr(c, "দূরত্ব", "Distance"), Ui.CYAN),
            Triple(cal, tr(c, "ক্যালরি", "Calories"), Ui.AMBER),
            Triple(pct, tr(c, "লক্ষ্য পূরণ", "Goal"), Ui.NEON)
        ).forEach { (tv, label, col) ->
            val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
            tv.apply { textSize = 16f; setTextColor(col); typeface = Ui.tf(c, true); gravity = Gravity.CENTER }
            box.addView(tv)
            box.addView(TextView(c).apply { text = label; textSize = 12f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false); gravity = Gravity.CENTER })
            stats.addView(box, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        card.addView(stats)
        showSteps(c, todaySteps(c))

        // দৈনিক লক্ষ্য
        card.addView(Ui.divider(c))
        card.addView(infoRow(c, tr(c, "দৈনিক লক্ষ্য", "Daily goal"), dg(c, "${goal(c)}") + tr(c, " পদক্ষেপ", " steps")))
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(Ui.dbutton(c, "− ১০০০", true) {
            sp(c).edit().putInt("stepGoal", (goal(c) - 1000).coerceAtLeast(1000)).apply(); rebuild()
        }.apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = Ui.dp(c, 6); topMargin = Ui.dp(c, 8) } })
        row.addView(Ui.dbutton(c, "+ ১০০০", true) {
            sp(c).edit().putInt("stepGoal", (goal(c) + 1000).coerceAtMost(50000)).apply(); rebuild()
        }.apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = Ui.dp(c, 6); topMargin = Ui.dp(c, 8) } })
        card.addView(row)
        card.addView(Ui.dbutton(c, tr(c, "পদক্ষেপ রিসেট", "Reset steps"), true) { confirmReset(a) })

        card.addView(Ui.note(c, tr(c,
            "ফোনের নিজস্ব স্টেপ সেন্সর ব্যবহার হয়, ব্যাটারি প্রায় খরচ হয় না। দিনের হিসাব অ্যাপ খুললে হালনাগাদ হয়। নতুন দিনে প্রথমবার অ্যাপ খুললে গোনা ০ থেকে শুরু হয়। দূরত্ব ও ক্যালরি আনুমানিক হিসাব।",
            "Uses your phone's own step sensor, so battery use is minimal. The daily count updates when you open the app. On a new day, counting starts from 0 at the first open. Distance and calories are estimates.")))
        return root
    }

    // =====================================================================
    private fun infoRow(c: Context, label: String, value: String) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 8))
        addView(TextView(c).apply { text = label; textSize = 13.5f; setTextColor(Ui.TXT2); typeface = Ui.tf(c, false) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(TextView(c).apply { text = value; textSize = 14.5f; setTextColor(Ui.TXT); typeface = Ui.tf(c, true); gravity = Gravity.END })
    }
}
