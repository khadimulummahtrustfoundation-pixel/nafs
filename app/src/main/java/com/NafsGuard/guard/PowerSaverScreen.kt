package com.NafsGuard.guard

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Ultra / Super power saving চালু করার পেজ বা পপ-আপ চেনা (এই মোডে গার্ড বন্ধ হয়ে যেতে পারে)।
 * সাধারণ ব্যাটারি পেজ, সাধারণ Power saving, আর মোড "বন্ধ করা" আটকানো হয় না।
 */
object PowerSaverScreen {
    private val pkgParts = listOf(
        "settings", "securitycenter", "safecenter", "systemmanager", "phonemaster",
        "powerkeeper", "powersav", "battery", "emergencymode", "lool", "oppoguardelf"
    )
    private val classParts = listOf(
        "ultrapowersav", "superpowersav", "ultrabattery", "superbattery",
        "extremepowersav", "emergencymode"
    )
    private val titles = listOf(
        "ultra power sav", "super power sav", "ultra battery sav", "super battery sav",
        "extreme power sav", "extreme battery sav", "maximum power sav", "max power sav",
        "emergency mode",
        "আল্ট্রা পাওয়ার", "আল্ট্রা ব্যাটারি", "সুপার পাওয়ার সেভ", "জরুরি মোড"
    )
    private val onButtons = setOf("enable", "turn on", "activate", "start", "চালু করুন", "সক্রিয় করুন")
    private val offButtons = setOf("disable", "turn off", "deactivate", "exit", "বন্ধ করুন")

    fun isEnablePage(pkg: String, cls: String, root: AccessibilityNodeInfo): Boolean {
        val p = pkg.lowercase()
        if (pkgParts.none { p.contains(it) }) return false
        if (hasButton(root, offButtons)) return false
        val cl = cls.lowercase()
        if (classParts.any { cl.contains(it) }) return true
        // লেখা থাকলেই হবে না, সাথে চালু করার বাটনও থাকতে হবে
        if (titles.none { !root.findAccessibilityNodeInfosByText(it).isNullOrEmpty() }) return false
        return hasButton(root, onButtons)
    }

    private fun hasButton(root: AccessibilityNodeInfo, labels: Set<String>): Boolean =
        labels.any { w ->
            root.findAccessibilityNodeInfosByText(w).orEmpty().any {
                it.text?.toString()?.trim()?.lowercase() == w
            }
        }
}
