package com.example.tabletcharge

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

// A small rectangle representing the screen. Drag the dot to set the panel's position.
class PositionPickerView(private val activity: SettingsActivity) : FrameLayout(activity) {
    private val dot = android.view.View(activity)
    private var boxW = 0
    private var boxH = 0

    init {
        setBackgroundColor(Color.parseColor("#102A43"))
        val dotSize = (activity.resources.displayMetrics.density * 22).toInt()
        dot.setBackgroundColor(Color.parseColor("#2FD0B0"))
        addView(dot, LayoutParams(dotSize, dotSize))
        post { placeDotFromPrefs() }

        setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                boxW = width; boxH = height
                val fx = (event.x / boxW).coerceIn(0f, 1f)
                val fy = (event.y / boxH).coerceIn(0f, 1f)
                ThemePrefs.setPosition(activity, fx, fy)
                placeDot(fx, fy)
            }
            true
        }
    }

    private fun placeDotFromPrefs() {
        placeDot(ThemePrefs.getPosX(activity), ThemePrefs.getPosY(activity))
    }

    private fun placeDot(fx: Float, fy: Float) {
        if (width == 0 || height == 0) return
        val dotSize = dot.layoutParams.width
        dot.x = (fx * width) - dotSize / 2f
        dot.y = (fy * height) - dotSize / 2f
    }
}

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = { v: Int -> (v * resources.displayMetrics.density).toInt() }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(36), dp(20), dp(32))
        }
        root.addView(TextView(this).apply {
            text = "Settings"; textSize = 22f; setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, dp(24))
        })

        fun sectionTitle(text: String, topPad: Int = 28) {
            root.addView(TextView(this).apply {
                this.text = text; textSize = 16f; setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(topPad), 0, dp(10))
            })
        }

        fun makeOptionRow(label: String, isSelected: Boolean, onClick: () -> Unit): TextView {
            return TextView(this).apply {
                text = (if (isSelected) "✓  " else "    ") + label
                textSize = 16f
                setTextColor(if (isSelected) Color.parseColor("#14806B") else Color.DKGRAY)
                setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                setPadding(dp(4), dp(14), dp(4), dp(14))
                gravity = Gravity.CENTER_VERTICAL
                setOnClickListener { onClick() }
            }
        }

        // --- Theme ---
        sectionTitle("Screen saver theme", 0)
        val themeList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(themeList)
        fun redrawThemes() {
            themeList.removeAllViews()
            val current = ThemePrefs.getIndex(this)
            ThemePrefs.THEMES.forEachIndexed { index, pair ->
                themeList.addView(makeOptionRow(pair.first, index == current) {
                    ThemePrefs.setIndex(this, index); redrawThemes()
                })
            }
        }
        redrawThemes()

        // --- Animation speed ---
        sectionTitle("Animation speed")
        val speedList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(speedList)
        fun redrawSpeeds() {
            speedList.removeAllViews()
            val current = ThemePrefs.getSpeedIndex(this)
            ThemePrefs.SPEED_NAMES.forEachIndexed { index, name ->
                speedList.addView(makeOptionRow(name, index == current) {
                    ThemePrefs.setSpeedIndex(this, index); redrawSpeeds()
                })
            }
        }
        redrawSpeeds()

        // --- Liquid glass toggle ---
        sectionTitle("Liquid glass effect")
        val glassRow = TextView(this)
        fun redrawGlass() {
            val on = ThemePrefs.getGlass(this)
            glassRow.text = if (on) "✓  On  (frosted panel behind text)" else "     Off  (plain background)"
            glassRow.setTextColor(if (on) Color.parseColor("#14806B") else Color.DKGRAY)
            glassRow.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
        }
        glassRow.apply {
            textSize = 16f
            setPadding(dp(4), dp(14), dp(4), dp(14))
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener {
                    private fun Float.roundToIntLocal(): Int = Math.round(this)
}
