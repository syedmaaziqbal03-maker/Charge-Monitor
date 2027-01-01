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

    const val KEY_APP_THEME = "app_theme_index"
    const val KEY_APP_GLASS = "app_liquid_glass"

    // New detailed glass controls for the app's own screen.
    const val KEY_ACCENT_INDEX = "accent_index"
    const val KEY_GLASS_STYLE = "glass_style"
    const val KEY_GLASS_INTENSITY = "glass_intensity"
    const val KEY_CORNER_ROUND = "glass_corner"
    const val KEY_BG_BLUR = "glass_blur"
    const val KEY_COLORED_GLASS = "glass_colored"
    const val KEY_ANIMATED_BG = "glass_animated_bg"
    const val KEY_EDGE_LIGHT = "glass_edge_light"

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

    val ACCENT_COLORS = intArrayOf(
        Color.parseColor("#8A5CF6"), Color.parseColor("#3FA9F5"), Color.parseColor("#3FD6B0"),
        Color.parseColor("#F5A623"), Color.parseColor("#2ECC71"), Color.parseColor("#F5A3A3"),
        Color.parseColor("#8FA3F5"), Color.parseColor("#C9C9C9")
    )
    val GLASS_STYLE_NAMES = arrayOf("Clear", "Frosted", "Crystal", "Bubble")
    val GLASS_STYLE_BASE_ALPHA = intArrayOf(25, 60, 45, 70)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getIndex(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_THEME, 0)
        return if (i in THEMES.indices) i else 0
    }
    fun setIndex(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_THEME, index).apply() }
    fun colors(ctx: Context): IntArray = THEMES[getIndex(ctx)].second
    fun accent(ctx: Context): Int = colors(ctx)[3]

    fun getSpeedIndex(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_SPEED, 1)
        return if (i in SPEED_NAMES.indices) i else 1
    }
    fun setSpeedIndex(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_SPEED, index).apply() }
    fun speedDuration(ctx: Context): Long = SPEED_DURATIONS_MS[getSpeedIndex(ctx)]

    fun getGlass(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_GLASS, true)
    fun setGlass(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_GLASS, on).apply() }

    fun getPosX(ctx: Context): Float = prefs(ctx).getFloat(KEY_POS_X, 0.5f)
    fun getPosY(ctx: Context): Float = prefs(ctx).getFloat(KEY_POS_Y, 0.5f)
    fun setPosition(ctx: Context, x: Float, y: Float) {
        prefs(ctx).edit().putFloat(KEY_POS_X, x.coerceIn(0f, 1f)).putFloat(KEY_POS_Y, y.coerceIn(0f, 1f)).apply()
    }

    fun getRotation(ctx: Context): Float = prefs(ctx).getFloat(KEY_ROTATION, 0f)
    fun setRotation(ctx: Context, degrees: Float) {
        var d = degrees % 360f
        if (d < 0) d += 360f
        prefs(ctx).edit().putFloat(KEY_ROTATION, d).apply()
    }

    fun getSizeIndex(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_SIZE, 1)
        return if (i in SIZE_NAMES.indices) i else 1
    }
    fun setSizeIndex(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_SIZE, index).apply() }
    fun sizeScale(ctx: Context): Float = SIZE_SCALES[getSizeIndex(ctx)]

    fun getAppThemeIndex(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_APP_THEME, 0)
        return if (i in THEMES.indices) i else 0
    }
    fun setAppThemeIndex(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_APP_THEME, index).apply() }
    fun appColors(ctx: Context): IntArray = THEMES[getAppThemeIndex(ctx)].second
    fun appAccent(ctx: Context): Int = appColors(ctx)[3]

    fun getAppGlass(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_APP_GLASS, false)
    fun setAppGlass(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_APP_GLASS, on).apply() }

    fun getAccentIndex(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_ACCENT_INDEX, 0)
        return if (i in ACCENT_COLORS.indices) i else 0
    }
    fun setAccentIndex(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_ACCENT_INDEX, index).apply() }
    fun accentColorPicked(ctx: Context): Int = ACCENT_COLORS[getAccentIndex(ctx)]

    fun getGlassStyle(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_GLASS_STYLE, 1)
        return if (i in GLASS_STYLE_NAMES.indices) i else 1
    }
    fun setGlassStyle(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_GLASS_STYLE, index).apply() }

    fun getGlassIntensity(ctx: Context): Int = prefs(ctx).getInt(KEY_GLASS_INTENSITY, 40)
    fun setGlassIntensity(ctx: Context, v: Int) { prefs(ctx).edit().putInt(KEY_GLASS_INTENSITY, v.coerceIn(0, 100)).apply() }

    fun getCornerRound(ctx: Context): Int = prefs(ctx).getInt(KEY_CORNER_ROUND, 70)
    fun setCornerRound(ctx: Context, v: Int) { prefs(ctx).edit().putInt(KEY_CORNER_ROUND, v.coerceIn(0, 100)).apply() }

    fun getBgBlur(ctx: Context): Int = prefs(ctx).getInt(KEY_BG_BLUR, 70)
    fun setBgBlur(ctx: Context, v: Int) { prefs(ctx).edit().putInt(KEY_BG_BLUR, v.coerceIn(0, 100)).apply() }

    fun getColoredGlass(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_COLORED_GLASS, true)
    fun setColoredGlass(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_COLORED_GLASS, on).apply() }

    fun getAnimatedBg(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_ANIMATED_BG, true)
    fun setAnimatedBg(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_ANIMATED_BG, on).apply() }

    fun getEdgeLight(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_EDGE_LIGHT, false)
    fun setEdgeLight(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_EDGE_LIGHT, on).apply() }

    fun resetGlassDefaults(ctx: Context) {
        setAccentIndex(ctx, 0)
        setGlassStyle(ctx, 1)
        setGlassIntensity(ctx, 40)
        setCornerRound(ctx, 70)
        setBgBlur(ctx, 70)
        setColoredGlass(ctx, true)
        setAnimatedBg(ctx, true)
        setEdgeLight(ctx, false)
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
