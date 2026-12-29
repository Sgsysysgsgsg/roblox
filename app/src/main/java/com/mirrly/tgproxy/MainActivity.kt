package com.mirrly.tgproxy

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.*
import android.widget.*
import com.mirrly.tgproxy.service.masque.MasqueNativeEngine

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var orb: OrbView
    private val refresh = object : Runnable {
        override fun run() {
            val phase = org.json.JSONObject(MasqueNativeEngine.nativeGetStatusJson()).optString("phase")
            orb.state = when {
                phase == "connected" -> 2
                phase.startsWith("connecting") || phase == "reconnecting" -> 1
                else -> 0
            }
            status.text = when {
                packageManager.getLaunchIntentForPackage("com.roblox.client") == null -> "ثبّت روبلوكس الأول"
                WarpService.error != null -> "حصلت مشكلة: ${WarpService.error}"
                else -> listOf("اضغط للتشغيل", "بيتصل…", "متصل ✓ افتح روبلوكس")[orb.state]
            }
            // Diagnostics line: shows whether data really goes through the tunnel
            val j = org.json.JSONObject(MasqueNativeEngine.nativeGetStatusJson())
            status.append("\n\n$phase ${j.optString("transport")} ↑${j.optLong("txBytes")} ↓${j.optLong("rxBytes")}\n${j.optString("errorMessage")}")
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            textSize = 20f
            gravity = android.view.Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
        }
        orb = OrbView(this).apply {
            contentDescription = "تشغيل أو إيقاف"
            setOnClickListener {
                if (state == 0) {
                    val ask = VpnService.prepare(this@MainActivity)
                    if (ask != null) startActivityForResult(ask, 1) else startVpn()
                } else {
                    startService(Intent(this@MainActivity, WarpService::class.java).setAction("stop"))
                }
            }
        }
        window.decorView.setBackgroundColor(android.graphics.Color.rgb(8, 10, 18))
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 96)
            addView(orb, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(status, LinearLayout.LayoutParams(-1, -2))
        })
    }

    private fun startVpn() { startForegroundService(Intent(this, WarpService::class.java)) }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == 1 && resultCode == RESULT_OK) startVpn()
    }

    override fun onResume() { super.onResume(); handler.post(refresh) }
    override fun onPause() { handler.removeCallbacks(refresh); super.onPause() }
}
