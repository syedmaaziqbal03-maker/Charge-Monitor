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

    val THEMES = arrayOf(
        "Teal & Blue"   to intArrayOf(Color.parseColor("#102A43"), Color.parseColor("#0B2E2A"), Color.parseColor("#14806B"), Color.parseColor("#2FD0B0")),
        "Purple Dream"  to intArrayOf(Color.parseColor("#1A0B2E"), Color.parseColor("#2A1240"), Color.parseColor("#6A3FBF"), Color.parseColor("#B07CFF")),
        "Sunset"        to intArrayOf(Color.parseColor("#2E0B12"), Color.parseColor("#40121F"), Color.parseColor("#C04B3E"), Color.parseColor("#FFA64D")),
        "Midnight Blue" to intArrayOf(Color.parseColor("#05070F"), Color.parseColor("#0B1430"), Color.parseColor("#1B4FA0"), Color.parseColor("#4FC3F7"))
    )

    // Speed index: 0 = Slow, 1 = Normal, 2 = Fast
    val SPEED_NAMES = arrayOf("Slow", "Normal", "Fast")
    val SPEED_DURATIONS_MS = longArrayOf(28000L, 16000L, 8000L)

    fun getIndex(ctx: Context): Int {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val i = p.getInt(KEY_THEME, 0)
        return if (i in THEMES.indices) i else 0
    }
    fun setIndex(ctx: Context, index: Int) {
        ctx.getSharedPreferences(PREFS, Context
