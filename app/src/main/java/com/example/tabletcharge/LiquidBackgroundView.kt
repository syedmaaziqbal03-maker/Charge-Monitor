package com.example.tabletcharge

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.sin

object ThemePrefs {
    const val PREFS = "charge_monitor_prefs"
    const val KEY_THEME = "theme_index"
    const val KEY_SPEED_PCT = "anim_speed_pct"
    const val KEY_GLASS = "liquid_glass"
    const val KEY_POS_X = "panel_pos_x"
    const val KEY_POS_Y = "panel_pos_y"
    const val KEY_ROTATION = "panel_rotation"
    const val KEY_SIZE = "panel_size"

    const val KEY_APP_THEME = "app_theme_index"
    const val KEY_APP_GLASS = "app_liquid_glass"

    const val KEY_ACCENT_INDEX = "accent_index"
    const val KEY_GLASS_STYLE = "glass_style"
    const val KEY_GLASS_INTENSITY = "glass_intensity"
    const val KEY_CORNER_ROUND = "glass_corner"
    const val KEY_BG_BLUR = "glass_blur"
    const val KEY_COLORED_GLASS = "glass_colored"
    const val KEY_ANIMATED_BG = "glass_animated_bg"
    const val KEY_EDGE_LIGHT = "glass_edge_light"
    const val KEY_DROP_EFFECT = "liquid_drop_effect"

    const val KEY_SAVER_INTENSITY = "saver_glass_intensity"
    const val KEY_SAVER_CORNER = "saver_glass_corner"
    const val KEY_SAVER_BLUR = "saver_glass_blur"
    const val KEY_SAVER_COLORED_GLASS = "saver_glass_colored"
    const val KEY_SAVER_SPIN_LIGHTS = "saver_spin_lights"

    const val KEY_GRADIENT_STYLE_APP = "gradient_style_app"
    const val KEY_GRADIENT_STYLE_SAVER = "gradient_style_saver"
    const val KEY_GRADIENT_ON_APP = "gradient_on_app"
    const val KEY_GRADIENT_ON_SAVER = "gradient_on_saver"

    val THEMES = arrayOf(
        "Galaxy"      to intArrayOf(Color.parseColor("#1A0B2E"), Color.parseColor("#2A1240"), Color.parseColor("#8A5CF6"), Color.parseColor("#B07CFF")),
        "Sky"         to intArrayOf(Color.parseColor("#05263A"), Color.parseColor("#0B3A55"), Color.parseColor("#3FA9F5"), Color.parseColor("#7FD3FF")),
        "Mint"        to intArrayOf(Color.parseColor("#05332A"), Color.parseColor("#0B4A3C"), Color.parseColor("#3FD6B0"), Color.parseColor("#8CFFD9")),
        "Amber"       to intArrayOf(Color.parseColor("#3A2206"), Color.parseColor("#55320B"), Color.parseColor("#F5A623"), Color.parseColor("#FFD27F")),
        "Emerald"     to intArrayOf(Color.parseColor("#04260F"), Color.parseColor("#0A3A1B"), Color.parseColor("#2ECC71"), Color.parseColor("#7CFFA9")),
        "Coral"       to intArrayOf(Color.parseColor("#3A0F14"), Color.parseColor("#551B23"), Color.parseColor("#F5A3A3"), Color.parseColor("#FFD2D2")),
        "Periwinkle"  to intArrayOf(Color.parseColor("#0E1440"), Color.parseColor("#1B2460"), Color.parseColor("#8FA3F5"), Color.parseColor("#C3CFFF")),
        "Silver"      to intArrayOf(Color.parseColor("#1C1C1C"), Color.parseColor("#2E2E2E"), Color.parseColor("#C9C9C9"), Color.parseColor("#EAEAEA"))
    )

    val ACCENT_COLORS = THEMES.map { it.second[2] }.toIntArray()
    val GLASS_STYLE_NAMES = arrayOf("Clear", "Frosted", "Crystal", "Bubble")
    val GLASS_STYLE_BASE_ALPHA = intArrayOf(25, 60, 45, 70)
    val SIZE_NAMES = arrayOf("Small", "Medium", "Large")
    val GRADIENT_STYLE_NAMES = arrayOf("Diagonal", "Vertical", "Horizontal", "Radial")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getIndex(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_THEME, 0)
        return if (i in THEMES.indices) i else 0
    }
    fun setIndex(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_THEME, index).apply() }
    fun colors(ctx: Context): IntArray = THEMES[getIndex(ctx)].second
    fun accent(ctx: Context): Int = colors(ctx)[2]

    fun getSpeedPct(ctx: Context): Int = prefs(ctx).getInt(KEY_SPEED_PCT, 45)
    fun setSpeedPct(ctx: Context, v: Int) { prefs(ctx).edit().putInt(KEY_SPEED_PCT, v.coerceIn(0, 100)).apply() }
    fun speedDuration(ctx: Context): Long {
        val pct = getSpeedPct(ctx)
        return (30000L - ((30000L - 6000L) * pct / 100L))
    }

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
        return if (i in 0..2) i else 1
    }
    fun setSizeIndex(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_SIZE, index).apply() }
    fun sizeScale(ctx: Context): Float = floatArrayOf(0.75f, 1.0f, 1.3f)[getSizeIndex(ctx)]

    fun getAppThemeIndex(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_APP_THEME, 0)
        return if (i in THEMES.indices) i else 0
    }
    fun setAppThemeIndex(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_APP_THEME, index).apply() }
    fun appColors(ctx: Context): IntArray = THEMES[getAppThemeIndex(ctx)].second
    fun appAccent(ctx: Context): Int = appColors(ctx)[2]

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

    fun getDropEffect(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_DROP_EFFECT, true)
    fun setDropEffect(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_DROP_EFFECT, on).apply() }

    fun getSaverIntensity(ctx: Context): Int = prefs(ctx).getInt(KEY_SAVER_INTENSITY, 40)
    fun setSaverIntensity(ctx: Context, v: Int) { prefs(ctx).edit().putInt(KEY_SAVER_INTENSITY, v.coerceIn(0, 100)).apply() }

    fun getSaverCorner(ctx: Context): Int = prefs(ctx).getInt(KEY_SAVER_CORNER, 70)
    fun setSaverCorner(ctx: Context, v: Int) { prefs(ctx).edit().putInt(KEY_SAVER_CORNER, v.coerceIn(0, 100)).apply() }

    fun getSaverBlur(ctx: Context): Int = prefs(ctx).getInt(KEY_SAVER_BLUR, 0)
    fun setSaverBlur(ctx: Context, v: Int) { prefs(ctx).edit().putInt(KEY_SAVER_BLUR, v.coerceIn(0, 100)).apply() }

    fun getSaverColoredGlass(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SAVER_COLORED_GLASS, true)
    fun setSaverColoredGlass(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_SAVER_COLORED_GLASS, on).apply() }

    fun getSaverSpinLights(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SAVER_SPIN_LIGHTS, false)
    fun setSaverSpinLights(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_SAVER_SPIN_LIGHTS, on).apply() }

    fun getGradientStyleApp(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_GRADIENT_STYLE_APP, 0)
        return if (i in GRADIENT_STYLE_NAMES.indices) i else 0
    }
    fun setGradientStyleApp(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_GRADIENT_STYLE_APP, index).apply() }

    fun getGradientStyleSaver(ctx: Context): Int {
        val i = prefs(ctx).getInt(KEY_GRADIENT_STYLE_SAVER, 0)
        return if (i in GRADIENT_STYLE_NAMES.indices) i else 0
    }
    fun setGradientStyleSaver(ctx: Context, index: Int) { prefs(ctx).edit().putInt(KEY_GRADIENT_STYLE_SAVER, index).apply() }

    fun getGradientOnApp(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_GRADIENT_ON_APP, true)
    fun setGradientOnApp(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_GRADIENT_ON_APP, on).apply() }

    fun getGradientOnSaver(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_GRADIENT_ON_SAVER, true)
    fun setGradientOnSaver(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(KEY_GRADIENT_ON_SAVER, on).apply() }

    fun resetGlassDefaults(ctx: Context) {
        setAccentIndex(ctx, 0); setGlassStyle(ctx, 1); setGlassIntensity(ctx, 40)
        setCornerRound(ctx, 70); setBgBlur(ctx, 70); setColoredGlass(ctx, true)
        setAnimatedBg(ctx, true); setEdgeLight(ctx, false)
    }
}

class LiquidBackgroundView(context: Context) : View(context) {
    private var palette: IntArray = ThemePrefs.colors(context)
    private var durationMs: Long = ThemePrefs.speedDuration(context)
    private var gradientStyle: Int = 0
    private var gradientOn: Boolean = true
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 0f
    private var animator: ValueAnimator? = null

    fun setPalette(colors: IntArray) { palette = colors; invalidate() }
    fun setGradientStyle(style: Int) { gradientStyle = style; invalidate() }
    fun setGradientOn(on: Boolean) { gradientOn = on; invalidate() }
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
        if (!gradientOn) {
            paint.shader = null
            paint.color = palette[0]
            canvas.drawRect(0f, 0f, w, h, paint)
        } else {
            paint.shader = when (gradientStyle) {
                1 -> LinearGradient(0f, 0f, 0f, h, palette[0], palette[1], Shader.TileMode.CLAMP)
                2 -> LinearGradient(0f, 0f, w, 0f, palette[0], palette[1], Shader.TileMode.CLAMP)
                3 -> RadialGradient(w / 2f, h / 2f, biggerOf(w, h) / 1.3f, palette[0], palette[1], Shader.TileMode.CLAMP)
                else -> LinearGradient(0f, 0f, w, h, palette[0], palette[1], Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, w, h, paint)
        }
        val angle = t * 2f * Math.PI.toFloat()
        drawBlob(canvas, w * (0.5f + 0.28f * sin(angle.toDouble()).toFloat()), h * 0.3f, w * 0.55f, palette[2])
        drawBlob(canvas, w * (0.5f + 0.3f * sin((angle + 2f).toDouble()).toFloat()), h * 0.7f, w * 0.5f, palette[3])
        drawBlob(canvas, w * (0.5f + 0.25f * sin((angle + 4f).toDouble()).toFloat()), h * 0.5f, w * 0.35f, palette[2])
    }

    private fun biggerOf(a: Float, b: Float) = if (a > b) a else b

    private fun drawBlob(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val c = Color.argb(80, Color.red(color), Color.green(color), Color.blue(color))
        paint.shader = RadialGradient(cx, cy, radius, c, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, paint)
    }
}

// A rotating glow ring using the theme's own colors, drawn near the screen's edge.
class SpinningEdgeLightView(context: Context) : View(context) {
    private var colors: IntArray = intArrayOf(Color.MAGENTA, Color.CYAN, Color.YELLOW, Color.MAGENTA)
    private var angle = 0f
    private var animator: ValueAnimator? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    fun setColors(c: IntArray) { colors = c; invalidate() }

    fun start() {
        animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 6000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { angle = it.animatedValue as Float; invalidate() }
            start()
        }
    }
    fun stop() { animator?.cancel() }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val strokeWidth = height.coerceAtMost(width) * 0.025f
        paint.strokeWidth = strokeWidth
        paint.maskFilter = android.graphics.BlurMaskFilter(strokeWidth * 0.6f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        val sweep = SweepGradient(w / 2f, h / 2f, colors, null)
        paint.shader = sweep
        canvas.save()
        canvas.rotate(angle, w / 2f, h / 2f)
        val inset = strokeWidth / 2f
        canvas.drawRect(RectF(inset, inset, w - inset, h - inset), paint)
        canvas.restore()
    }
}

// A static, softly blurred glow ring for the app screen's own edge lighting (no animation,
// just a glow using the theme colors around the screen edge).
class StaticEdgeGlowView(context: Context) : View(context) {
    private var colors: IntArray = intArrayOf(Color.MAGENTA, Color.CYAN)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    fun setColors(c: IntArray) { colors = c; invalidate() }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val strokeWidth = height.coerceAtMost(width) * 0.02f
        paint.strokeWidth = strokeWidth
        paint.maskFilter = android.graphics.BlurMaskFilter(strokeWidth * 0.8f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        paint.shader = SweepGradient(w / 2f, h / 2f, colors + colors[0], null)
        val inset = strokeWidth / 2f
        canvas.drawRect(RectF(inset, inset, w - inset, h - inset), paint)
    }
}

object GlassDrawable {
    fun make(tintColor: Int, alpha: Int, cornerPx: Float, edgeColor: Int?): android.graphics.drawable.Drawable {
        val base = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.argb(alpha, Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor)))
            cornerRadius = cornerPx
            if (edgeColor != null) setStroke(3, edgeColor) else setStroke(1, Color.argb(90, 255, 255, 255))
        }
        val highlight = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.argb(90, 255, 255, 255), Color.argb(0, 255, 255, 255), Color.argb(40, 0, 0, 0))
        ).apply { cornerRadius = cornerPx }
        return android.graphics.drawable.LayerDrawable(arrayOf(base, highlight))
    }
}

// "Liquid drop" tap feedback: a quick zoom-in-then-settle, like a drop magnifying the spot it lands on.
object DropEffect {
    fun apply(view: View) {
        view.animate().cancel()
        view.scaleX = 1f; view.scaleY = 1f
        view.animate().scaleX(1.12f).scaleY(1.12f).setDuration(90).withEndAction {
            view.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
        }.start()
    }
}
