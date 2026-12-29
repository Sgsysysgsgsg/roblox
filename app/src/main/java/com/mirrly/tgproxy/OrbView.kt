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

        // Soft halo
        val halo = r * (1.7f + 0.2f * breathe)
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(x, y, halo, alpha(accent, 0.6f * glow), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(x, y, halo, paint)
        paint.shader = null

        // Expanding waves
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.025f
        for (i in 0..2) {
            val p = (t + i / 3f) % 1f
            paint.color = alpha(accent, (1 - p) * 0.7f * glow)
            c.drawCircle(x, y, r * (1.1f + p), paint)
        }

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(20, 24, 36)
        c.drawCircle(x, y, r * 1.1f, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.05f
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = if (state == 2) accent else Color.rgb(50, 56, 72)
        c.drawCircle(x, y, r * 1.1f, paint)
        if (state == 1) {
            paint.color = accent
            val box = RectF(x - r * 1.1f, y - r * 1.1f, x + r * 1.1f, y + r * 1.1f)
            c.drawArc(box, t * 720f, 90f, false, paint)
            c.drawArc(box, t * 720f + 180f, 90f, false, paint)
        }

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
