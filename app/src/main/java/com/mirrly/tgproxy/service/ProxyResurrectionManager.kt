package com.mirrly.tgproxy.service

import android.content.Context

/** Auto-restart is not part of this app. */
object ProxyResurrectionManager {
    fun cancelIfNoActiveServices(context: Context) {}
    fun cancelImmediateResurrection(context: Context) {}
    fun isExternalSystemVpnActive(context: Context, isOurVpnRunning: Boolean) = false
    fun hasSafeVpnPermission(context: Context) = true
    fun shouldBlockVpnStart(isAlreadyActive: Boolean, hasVpnPermission: Boolean,
        hasExternalVpn: Boolean, userConfirmedReplace: Boolean) = false
}
