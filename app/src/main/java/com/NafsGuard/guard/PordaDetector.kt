package com.NafsGuard.guard

import android.content.Context
import android.graphics.Bitmap
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfByte
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.dnn.Dnn
import org.opencv.dnn.Net
import org.opencv.imgproc.Imgproc

/**
 * Porda AI মডেল (YOLO, AGPL-3.0) দিয়ে ছবিতে নারী আছে কি না যাচাই। সব ফোনের ভেতরে চলে।
 * ক্লাস: 0 = পুরুষ, 1 = নারী। একটাই থ্রেড থেকে ডাকতে হবে।
 */
class PordaDetector(private val ctx: Context) {
    private var net: Net? = null

    private fun load(): Net {
        net?.let { return it }
        check(OpenCVLoader.initLocal()) { "OpenCV load failed" }
        fun asset(name: String) = MatOfByte(*ctx.assets.open("porda/$name").use { it.readBytes() })
        return Dnn.readNetFromDarknet(asset("pordav4x3.cfg"), asset("porda-19200-lr-0005-909.weights"))
            .also { net = it }
    }

    fun hasWoman(bmp: Bitmap): Boolean {
        val model = load()
        // লম্বা ছবির জন্য লম্বা ইনপুট, চওড়া ছবির জন্য চওড়া
        val netW = if (bmp.height > bmp.width) 320 else 544
        val netH = if (bmp.height > bmp.width) 544 else 320

        val rgba = Mat(); val rgb = Mat(); val small = Mat(); val padded = Mat()
        val outs = ArrayList<Mat>()
        var blob: Mat? = null
        try {
            Utils.bitmapToMat(bmp, rgba)
            Imgproc.cvtColor(rgba, rgb, Imgproc.COLOR_RGBA2RGB)
            // অনুপাত ঠিক রেখে ছোট করা, বাকি জায়গা কালো
            val s = minOf(netW.toDouble() / bmp.width, netH.toDouble() / bmp.height)
            val w = (bmp.width * s).toInt().coerceIn(1, netW)
            val h = (bmp.height * s).toInt().coerceIn(1, netH)
            Imgproc.resize(rgb, small, Size(w.toDouble(), h.toDouble()))
            Core.copyMakeBorder(small, padded, 0, netH - h, 0, netW - w, Core.BORDER_CONSTANT, Scalar(0.0, 0.0, 0.0))

            blob = Dnn.blobFromImage(padded, 1.0 / 255, Size(netW.toDouble(), netH.toDouble()), Scalar(0.0, 0.0, 0.0), false, false)
            model.setInput(blob)
            model.forward(outs, model.unconnectedOutLayersNames)

            // প্রতি সারি: x, y, w, h, objectness, পুরুষ, নারী
            for (m in outs) {
                val cols = m.cols()
                val data = FloatArray(m.rows() * cols)
                m.get(0, 0, data)
                for (i in 0 until m.rows()) if (data[i * cols + 6] >= FEMALE_THRESHOLD) return true
            }
            return false
        } finally {
            rgba.release(); rgb.release(); small.release(); padded.release(); blob?.release()
            outs.forEach { it.release() }
        }
    }

    companion object {
        /** কমালে বেশি ঢাকবে (ভুলও বাড়বে), বাড়ালে কম ঢাকবে */
        const val FEMALE_THRESHOLD = 0.35f
    }
}
