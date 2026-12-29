package com.mirrly.tgproxy

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.net.Uri
import android.os.*
import android.view.Gravity
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import com.mirrly.tgproxy.service.masque.MasqueNativeEngine
import com.mirrly.tgproxy.service.masque.MasqueVpnService

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var orb: OrbView

    private val refresh = object : Runnable {
        override fun run() {
            val json = runCatching {
                org.json.JSONObject(MasqueNativeEngine.nativeGetStatusJson())
            }.getOrNull()
            val phase = json?.optString("phase").orEmpty()

            orb.state = when {
                phase == "connected" -> 2
                phase.startsWith("connecting") || phase == "reconnecting" -> 1
                else -> 0
            }

            status.text = when {
                packageManager.getLaunchIntentForPackage("com.roblox.client") == null -> "ثبّت روبلوكس الأول"
                else -> listOf("اضغط للتشغيل", "بيتصل…", "متصل ✓ افتح روبلوكس")[orb.state]
            }

            // Keep detailed diagnostics in Android logs, not in the clean main UI.
            json?.let { android.util.Log.d("PortalPlay", it.toString()) }
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        status = TextView(this).apply {
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        orb = OrbView(this).apply {
            contentDescription = "تشغيل أو إيقاف"
            setOnClickListener {
                if (state == 0) {
                    val ask = VpnService.prepare(this@MainActivity)
                    if (ask != null) startActivityForResult(ask, 1) else startVpn()
                } else {
                    MasqueVpnService.stop(this@MainActivity)
                }
            }
        }

        val credit = TextView(this).apply {
            text = "Developed by  THE RELAXING EGY  ↗"
            textSize = 13f
            setTextColor(Color.rgb(0, 200, 255))
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            isClickable = true
            isFocusable = true
            contentDescription = "Open THE RELAXING EGY Discord profile"
            setPadding(12, 24, 12, 8)
            setOnClickListener {
                val profile = Uri.parse("https://discord.com/users/715789571404857385")
                startActivity(Intent(Intent.ACTION_VIEW, profile))
            }
        }

        window.decorView.setBackgroundColor(Color.rgb(8, 10, 18))
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 72, 48, 32)
            addView(orb, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(status, LinearLayout.LayoutParams(-1, -2))
            addView(credit, LinearLayout.LayoutParams(-1, -2))
        })
    }

    private fun startVpn() {
        MasqueVpnService.start(this, userConfirmedReplace = true)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1 && resultCode == RESULT_OK) startVpn()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(refresh)
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }
}
