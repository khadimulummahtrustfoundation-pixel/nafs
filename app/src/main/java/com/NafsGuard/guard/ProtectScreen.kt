package com.NafsGuard.guard

import android.content.Context
import android.view.accessibility.AccessibilityNodeInfo

/**
 * NafsGuard বন্ধ বা আনইনস্টল করা যায় এমন পেজ চেনা, ফোনের ভাষার ওপর নির্ভর না করে।
 * শুধু NafsGuard-এর নিজের পেজ ধরে; অন্য অ্যাপ বা অন্য Accessibility সার্ভিসের সেটিংস খোলা থাকে।
 */
object ProtectScreen {
    // অ্যাপ-ইনফো পেজের Uninstall / Force stop বাটনগুলোর id
    private val appButtons = listOf(
        "com.android.settings:id/button1", "com.android.settings:id/button2",
        "com.android.settings:id/button3", "com.android.settings:id/button4",
        "com.android.settings:id/left_button", "com.android.settings:id/right_button"
    )
    private val appInfoClasses = listOf("installedappdetails", "appinfodashboard")

    fun isOurControlPage(c: Context, pkg: String, cls: String, root: AccessibilityNodeInfo): Boolean {
        val p = pkg.lowercase()
        if (!p.contains("settings") && !p.contains("securitycenter") && !p.contains("safecenter") &&
            !p.contains("appmanager") && !p.contains("phonemaster")) return false
        val cl = cls.lowercase()
        // ব্যাটারি অনুমতির পপ-আপ আটকানো যাবে না
        if (cl.contains("batteryoptimization")) return false

        // ১. Accessibility সার্ভিসের পেজে আমাদের বর্ণনা লেখা থাকে (সব ব্র্যান্ডে, সব ভাষার ফোনে একই)
        val desc = c.getString(R.string.a11y_desc).take(40)
        if (has(root, desc)) return true

        if (!has(root, c.getString(R.string.app_name))) return false
        // ২. অ্যাপ-ইনফো পেজ: ক্লাসের নাম বা বাটনের id দেখে
        if (appInfoClasses.any { cl.contains(it) }) return true
        return appButtons.any { !root.findAccessibilityNodeInfosByViewId(it).isNullOrEmpty() }
    }

    private fun has(root: AccessibilityNodeInfo, t: String): Boolean =
        !root.findAccessibilityNodeInfosByText(t).isNullOrEmpty()
}
