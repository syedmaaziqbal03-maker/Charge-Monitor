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
    const val KEY_SPEED = "anim_speed"
    const val KEY_GLASS = "liquid_glass"
    const val KEY_POS_X = "panel_pos_x"
    const val KEY_POS_Y = "panel_pos_y"
    const val KEY_ROTATION = "panel_rotation"
    const val KEY_SIZE = "panel_size"

    // Separate keys for the app's own screen (not the screen saver).
    const val KEY_APP_THEME = "app_theme_index"
    const val KEY_APP_GLASS = "app_liquid_glass"

    val THEMES = arrayOf(
        "Teal & Blue"   to intArrayOf(Color.parseColor("#102A43"), Color.parseColor("#0B2E2A"), Color.parseColor("#14806B"), Color.parseColor("#2FD0B0")),
        "Purple Dream"  to intArrayOf(Color.parseColor("#1A0B2E"), Color.parseColor("#2A1240"), Color.parseColor("#6A3FBF"), Color.parseColor("#B07CFF")),
        "Sunset"        to intArrayOf(Color.parseColor("#2E0B12"), Color.parseColor("#40121F"), Color.parseColor("#C04B3E"), Color.parseColor("#FFA64D")),
        "Midnight Blue" to intArrayOf(Color.parseColor("#05070F"), Color.parseColor("#0B1430"), Color.parseColor("#1B4FA0"), Color.parseColor("#4FC3F7"))
    )

    val SPEED_NAMES = arrayOf("Slow", "Normal", "Fast")
    val SPEED_DURATIONS_MS = longArrayOf(28000L, 16000L, 8000L)

    val SIZE_NAMES = arrayOf("Small", "Medium", "Large")
    val SIZE_SCALES = floatArrayOf(0.75f, 1.0f, 1.3f)

    // --- Screen saver theme ---
    fun getIndex(ctx: Context): Int {
        val i = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_THEME, 0)
        return if (i in THEMES.indices) i else 0
    }
    fun setIndex(ctx: Context, index: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_THEME, index).apply()
    }
    fun colors(ctx: Context): IntArray = THEMES[getIndex(ctx)].second
    fun accent(ctx: Context): Int = colors(ctx)[3]

    fun getSpeedIndex(ctx: Context): Int {
        val i = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SPEED, 1)
        return if (i in SPEED_NAMES.indices) i else 1
    }
    fun setSpeedIndex(ctx: Context, index: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_SPEED, index).apply()
    }
    fun speedDuration(ctx: Context): Long = SPEED_DURATIONS_MS[getSpeedIndex(ctx)]

    fun getGlass(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_GLASS, true)
    fun setGlass(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_GLASS, on).apply()
    }

    fun getPosX(ctx: Context): Float =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_POS_X, 0.5f)
    fun getPosY(ctx: Context): Float =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_POS_Y, 0.5f)
    fun setPosition(ctx: Context, x: Float, y: Float) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_POS_X, x.coerceIn(0f, 1f))
            .putFloat(KEY_POS_Y, y.coerceIn(0f, 1f))
            .apply()
    }

    fun getRotation(ctx: Context): Float =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_ROTATION, 0f)
    fun setRotation(ctx: Context, degrees: Float) {
        var d = degrees % 360f
        if (d < 0) d += 360f
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat(KEY_ROTATION, d).apply()
    }

    fun getSizeIndex(ctx: Context): Int {
        val i = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SIZE, 1)
        return if (i in SIZE_NAMES.indices) i else 1
    }
    fun setSizeIndex(ctx: Context, index: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_SIZE, index).apply()
    }
    fun sizeScale(ctx: Context): Float = SIZE_SCALES[getSizeIndex(ctx)]

    // --- App's own theme (separate from the screen saver) ---
    fun getAppThemeIndex(ctx: Context): Int {
        val i = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_APP_THEME, 0)
        return if (i in THEMES.indices) i else 0
    }
    fun setAppThemeIndex(ctx: Context, index: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_APP_THEME, index).apply()
    }
    fun appColors(ctx: Context): IntArray = THEMES[getAppThemeIndex(ctx)].second
    fun appAccent(ctx: Context): Int = appColors(ctx)[3]

    fun getAppGlass(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_APP_GLASS, false)
    fun setAppGlass(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_APP_GLASS, on).apply()
    }
}

// Soft moving blurred color blobs, for a "liquid glass" feel using plain Canvas drawing.
class LiquidBackgroundView(context: Context) : View(context) {

    private var palette: IntArray = ThemePrefs.colors(context)
    private var durationMs: Long = ThemePrefs.speedDuration(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 0f
    private var animator: ValueAnimator? = null

    fun setPalette(colors: IntArray) { palette = colors; invalidate() }
    fun setSpeedMs(ms: Long) { durationMs = ms; val wasRunning = animator?.isRunning == true; if (wasRunning) { stop(); start() } }

    fun start() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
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
