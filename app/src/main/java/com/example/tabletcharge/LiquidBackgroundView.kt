package com.example.tabletcharge

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.sin

object ThemePrefs {
    const val PREFS = "charge_monitor_prefs"
    const val KEY_THEME = "theme_index"
    val THEMES = arrayOf(
        "Teal & Blue"   to intArrayOf(Color.parseColor("#102A43"), Color.parseColor("#0B2E2A"), Color.parseColor("#14806B"), Color.parseColor("#2FD0B0")),
        "Purple Dream"  to intArrayOf(Color.parseColor("#1A0B2E"), Color.parseColor("#2A1240"), Color.parseColor("#6A3FBF"), Color.parseColor("#B07CFF")),
        "Sunset"        to intArrayOf(Color.parseColor("#2E0B12"), Color.parseColor("#40121F"), Color.parseColor("#C04B3E"), Color.parseColor("#FFA64D")),
        "Midnight Blue" to intArrayOf(Color.parseColor("#05070F"), Color.parseColor("#0B1430"), Color.parseColor("#1B4FA0"), Color.parseColor("#4FC3F7"))
    )

    fun getIndex(ctx: Context): Int {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val i = p.getInt(KEY_THEME, 0)
        return if (i in THEMES.indices) i else 0
    }

    fun setIndex(ctx: Context, index: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_THEME, index).apply()
    }

    fun colors(ctx: Context): IntArray = THEMES[getIndex(ctx)].second
    fun accent(ctx: Context): Int = colors(ctx)[3]
}

// Soft moving blurred color blobs, for a "liquid glass" feel using plain Canvas drawing.
class LiquidBackgroundView(context: Context) : View(context) {

    private var palette: IntArray = ThemePrefs.colors(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 0f
    private var animator: ValueAnimator? = null

    fun setPalette(colors: IntArray) { palette = colors; invalidate() }

    fun start() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 16000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { t = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    fun stop() { animator?.cancel() }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        canvas.drawColor(palette[0])
        val angle = t * 2f * Math.PI.toFloat()

        drawBlob(canvas, w * (0.5f + 0.28f * sin(angle.toDouble()).toFloat()), h * 0.3f, w * 0.55f, palette[1])
        drawBlob(canvas, w * (0.5f + 0.3f * sin((angle + 2f).toDouble()).toFloat()), h * 0.7f, w * 0.5f, palette[2])
        drawBlob(canvas, w * (0.5f + 0.25f * sin((angle + 4f).toDouble()).toFloat()), h * 0.5f, w * 0.35f, palette[3])
    }

    private fun drawBlob(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val c = Color.argb(70, Color.red(color), Color.green(color), Color.blue(color))
        paint.shader = RadialGradient(cx, cy, radius, c, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, paint)
    }
}
