package com.mirrly.tgproxy

import android.app.*
import android.content.Intent
import android.net.*
import android.os.*
import com.mirrly.tgproxy.service.masque.*
import java.io.File
import kotlin.concurrent.thread

class WarpService : VpnService(), MasqueServiceCallback {
    companion object { @Volatile var error: String? = null }

    private var tun: ParcelFileDescriptor? = null
    private var monitor: MasquePhysicalNetworkMonitor? = null
    @Volatile private var stopped = false
    private val identity by lazy { File(filesDir, "identity.json") }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") { shutdown(); return START_NOT_STICKY }
        if (monitor != null) return START_NOT_STICKY
        stopped = false
        error = null
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("vpn", "VPN", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "vpn")
            .setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("Portal Play").build())
        monitor = MasquePhysicalNetworkMonitor(getSystemService(ConnectivityManager::class.java)) {
            MasqueNativeEngine.nativeNotifyNetworkChanged(it)
        }.also { it.start() }
        thread { connect() }
        return START_NOT_STICKY
    }

    private fun connect() {
        try {
            Thread.sleep(300)
            var json = if (identity.exists()) identity.readText() else null
            var info = json?.let { MasqueNativeEngine.inspectIdentity(it) }
            if (info?.ok != true) {
                info = MasqueNativeEngine.registerFree("Android")
                json = info.identityJson ?: throw IllegalStateException(info.error ?: "registration failed")
                identity.writeText(json)
            }
            synchronized(this) {
                if (stopped) return
                val b = Builder().setSession("Portal Play").setMtu(1280)
                    .addAddress(info.ipv4 ?: "172.16.0.2", 32)
                    .addAddress(info.ipv6 ?: "2606:4700:110:8000::2", 128)
                    .addDnsServer("192.0.2.3")
                    .addDnsServer("2001:db8:1111::3")
                    .addRoute("0.0.0.0", 0)
                    .addRoute("::", 0)
                    .addAllowedApplication("com.roblox.client")
                if (Build.VERSION.SDK_INT >= 33) {
                    monitor?.currentUnderlyingNetwork()?.let { b.setUnderlyingNetworks(arrayOf(it)) }
                }
                tun = b.establish() ?: throw IllegalStateException("VPN permission missing")
                val code = MasqueNativeEngine.nativeStartSession(json!!, config(), tun!!.fd, this)
                check(code == MasqueNativeEngine.START_OK) { "start failed: $code" }
            }
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
            shutdown()
        }
    }

    private fun config() = org.json.JSONObject()
        .put("transport", "auto").put("congestionControl", "bbr3")
        .put("tlsFingerprint", "chrome155").put("mtu", 1280)
        .put("dnsMode", "full_custom").put("dnsPreset", "auto")
        .put("gamesDnsPreset", "nullsproxy")
        .put("enabledDnsCategories", org.json.JSONArray(listOf("ai", "games", "music", "social", "work_dev")))
        .toString()

    @Synchronized
    private fun shutdown() {
        stopped = true
        MasqueNativeEngine.nativeStopSession()
        tun?.close(); tun = null
        monitor?.stop(); monitor = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() { shutdown() }
    override fun onDestroy() { if (!stopped) shutdown(); super.onDestroy() }

    override fun protectAndBindSocket(fd: Int, expectedGeneration: Long, requireVpnProtection: Boolean): Int {
        val m = monitor ?: return MasqueNativeEngine.BIND_REJECTED
        return MasqueSocketBinder.bind(
            descriptor = fd, expectedGeneration = expectedGeneration,
            requireVpnProtection = requireVpnProtection,
            destroyed = { stopped }, monitor = m, protect = { protect(it) })
    }
    override fun getUnderlyingFamilyMask() = monitor?.familyMask() ?: 0
    override fun getUnderlyingNetworkGeneration() = monitor?.currentGeneration() ?: 0L
    override fun resolveUnderlyingHost(host: String): Array<String> = monitor?.resolveHost(host) ?: emptyArray()
    override fun onIdentityRefreshed(portableJsonBytes: ByteArray): Boolean =
        runCatching { identity.writeBytes(portableJsonBytes) }.isSuccess
}
