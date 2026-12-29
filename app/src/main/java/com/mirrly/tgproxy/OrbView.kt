package com.mirrly.tgproxy

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.LinearInterpolator

/** 0 = off, 1 = connecting, 2 = connected */
class OrbView(context: Context) : View(context) {
    var state = 0
    private var glow = 0f
    private var t = 0f
    private val accent = Color.rgb(0, 200, 255)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val icon = runCatching {
        context.packageManager.getApplicationIcon("com.roblox.client")
    }.getOrNull()
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2400
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            t = it.animatedValue as Float
            glow += ((if (state == 2) 1f else 0f) - glow) * 0.06f
            invalidate()
        }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    private fun alpha(color: Int, a: Float) =
        Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    override fun onDraw(c: Canvas) {
        val x = width / 2f
        val y = height / 2f
        val r = minOf(width, height) * 0.24f
        val breathe = (Math.sin(t * 2 * Math.PI).toFloat() + 1) / 2

        // One soft glow, no moving shapes around the button
        val halo = r * 1.7f
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(x, y, halo, alpha(accent, (0.45f + 0.15f * breathe) * glow), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(x, y, halo, paint)
        paint.shader = null

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(20, 24, 36)
        c.drawCircle(x, y, r * 1.1f, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.05f
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = when (state) {
            2 -> accent
            1 -> alpha(accent, 0.3f + 0.7f * breathe)
            else -> Color.rgb(50, 56, 72)
        }
        c.drawCircle(x, y, r * 1.1f, paint)

        // Icon of the installed app: grey when off, full color when connected
        icon?.let {
            val half = (r * (0.62f + 0.03f * breathe * glow)).toInt()
            it.setBounds(x.toInt() - half, y.toInt() - half, x.toInt() + half, y.toInt() + half)
            it.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(glow) })
            it.alpha = (90 + 165 * glow).toInt()
            it.draw(c)
        }
    }
}
