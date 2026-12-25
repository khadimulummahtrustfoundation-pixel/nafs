package com.NafsGuard.guard

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.webkit.*
import android.widget.LinearLayout
import android.widget.Toast

/** অফলাইন হিসাবপাতা (assets/hisab)। ডেটা WebView-এর localStorage-এ থাকে। */
class HisabActivity : Activity() {
    private lateinit var web: WebView
    private var picker: ValueCallback<Array<Uri>>? = null
    private var pending: ByteArray? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        Ui.bars(this)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.blockNetworkLoads = true
            addJavascriptInterface(Bridge(), "Android")
            webViewClient = WebViewClient()
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                    picker?.onReceiveValue(null)
                    picker = cb
                    val image = p.acceptTypes.any { it.startsWith("image") }
                    val i = Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType(if (image) "image/*" else "*/*")
                    return try { startActivityForResult(i, 1); true } catch (e: Exception) { picker = null; false }
                }
            }
            loadUrl("file:///android_asset/hisab/index.html")
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            background = Ui.bg()
            val p = Ui.dp(context, 16)
            addView(Ui.backBar(context) { finish() }.apply { setPadding(p, p / 2, p, p / 2) })
            addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        })
    }

    inner class Bridge {
        @JavascriptInterface
        fun save(data: String, name: String, mime: String) = runOnUiThread {
            pending = Base64.decode(data, Base64.DEFAULT)
            val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(mime.ifEmpty { "application/octet-stream" }).putExtra(Intent.EXTRA_TITLE, name)
            try { startActivityForResult(i, 2) } catch (e: Exception) {
                Toast.makeText(this@HisabActivity, "ফাইল সেভ করা গেল না", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, result: Int, data: Intent?) {
        val uri = if (result == RESULT_OK) data?.data else null
        if (req == 1) { picker?.onReceiveValue(uri?.let { arrayOf(it) }); picker = null }
        if (req == 2 && uri != null) {
            val ok = try { contentResolver.openOutputStream(uri)?.use { it.write(pending!!) } != null } catch (e: Exception) { false }
            Toast.makeText(this, if (ok) "সেভ হয়েছে" else "সেভ করা গেল না", Toast.LENGTH_SHORT).show()
        }
    }
}
