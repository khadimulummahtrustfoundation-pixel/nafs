package com.NafsGuard.guard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Access.enforceExpiry(context)) return   // মেয়াদ শেষ থাকলে কিছুই চালু হবে না
        Watchdog.start(context)
        if (Prefs.loggedIn(context) && Prefs.needVpn(context) && VpnService.prepare(context) == null) {
            try { DnsVpnService.start(context) } catch (e: Exception) {}
        }
    }
}
