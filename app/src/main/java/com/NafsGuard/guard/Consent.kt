package com.NafsGuard.guard

import android.app.Activity

/** Play ভার্সন: Accessibility চালুর আগে পরিষ্কার সম্মতি */
object Consent {
    fun accessibility(a: Activity, ok: () -> Unit) = NafsDialog.show(a, "shield_check",
        "Accessibility Permission", "Nafs Guard needs Android's Accessibility Service to block harmful words and websites.",
        listOf(
            "What it reads" to "On-screen text and the app you have open. When needed, it also checks an image of the screen.",
            "What it does" to "Takes you back or to the home screen when harmful content is found.",
            "While Lock is on" to "Shows a warning screen if you try to turn off or uninstall the app.",
            "Your privacy" to "Screen text is checked on your phone."
        ),
        "By tapping “I Agree”, you consent to this use.", "I Agree", "Not Now", ok)
}
