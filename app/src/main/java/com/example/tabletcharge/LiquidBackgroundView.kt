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

    // Position as a fraction of the screen, 0f..1f, where 0.5/0.5 is the exact center.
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

    // Rotation in degrees, 0..359, any value, stored as float.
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
        ctx.getSharedPreferences
