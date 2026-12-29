package com.mirrly.tgproxy

import android.app.Application
import android.content.Context

class MirrlyApplication : Application() {
    val prefsManager by lazy { Prefs(this) }
    override fun onCreate() { super.onCreate(); instance = this }
    companion object { lateinit var instance: MirrlyApplication }
}

class Prefs(context: Context) {
    private val p = context.getSharedPreferences("app", Context.MODE_PRIVATE)
    fun isVpnModeEnabled() = p.getBoolean("vpn", false)
    fun setVpnModeEnabled(on: Boolean) { p.edit().putBoolean("vpn", on).apply() }
}
