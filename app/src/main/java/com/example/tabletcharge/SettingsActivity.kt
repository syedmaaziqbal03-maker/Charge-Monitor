package com.example.tabletcharge

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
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

    init {
        setBackgroundColor(Color.parseColor("#102A43"))
        val dotSize = (activity.resources.displayMetrics.density * 22).toInt()
        dot.setBackgroundColor(Color.parseColor("#2FD0B0"))
        addView(dot, LayoutParams(dotSize, dotSize))
        post { placeDot(ThemePrefs.getPosX(activity), ThemePrefs.getPosY(activity)) }

        setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                val fx = (event.x / width).coerceIn(0f, 1f)
                val fy = (event.y / height).coerceIn(0f, 1f)
                ThemePrefs.setPosition(activity, fx, fy)
                placeDot(fx, fy)
            }
            true
        }
    }

    private fun placeDot(fx: Float, fy: Float) {
        if (width == 0 || height == 0) return
        val dotSize = dot.layoutParams.width
        dot.x = (fx * width) - dotSize / 2f
        dot.y = (fy * height) - dotSize / 2f
    }
}

class SettingsActivity : Activity() {

    private fun roundRotation(value: Float): Int = Math.round(value)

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

        // --- App's own theme ---
        fun sectionTitleLocal(text: String, topPad: Int) {
            root.addView(TextView(this).apply {
                this.text = text; textSize = 16f; setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(topPad), 0, dp(10))
            })
        }
        fun makeOptionRowLocal(label: String, isSelected: Boolean, onClick: () -> Unit): TextView {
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

        sectionTitleLocal("App theme", 0)
        val appThemeList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(appThemeList)
        fun redrawAppThemes() {
            appThemeList.removeAllViews()
            val current = ThemePrefs.getAppThemeIndex(this)
            ThemePrefs.THEMES.forEachIndexed { index, pair ->
                appThemeList.addView(makeOptionRowLocal(pair.first, index == current) {
                    ThemePrefs.setAppThemeIndex(this, index); redrawAppThemes()
                })
            }
        }
        redrawAppThemes()

        sectionTitleLocal("App liquid glass background", 28)
        val appGlassRow = TextView(this)
        fun redrawAppGlass() {
            val on = ThemePrefs.getAppGlass(this)
            appGlassRow.text = if (on) "✓  On  (restart the app after changing this)" else "     Off  (plain white background)"
            appGlassRow.setTextColor(if (on) Color.parseColor("#14806B") else Color.DKGRAY)
            appGlassRow.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
        }
        appGlassRow.apply {
            textSize = 16f
            setPadding(dp(4), dp(14), dp(4), dp(14))
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener {
                ThemePrefs.setAppGlass(this@SettingsActivity, !ThemePrefs.getAppGlass(this@SettingsActivity))
                redrawAppGlass()
            }
        }
        redrawAppGlass()
        root.addView(appGlassRow)

        // --- Screen saver settings below ---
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

        sectionTitle("Screen saver theme")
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

        // --- Liquid glass toggle (screen saver) ---
        sectionTitle("Screen saver liquid glass effect")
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
                ThemePrefs.setGlass(this@SettingsActivity, !ThemePrefs.getGlass(this@SettingsActivity))
                redrawGlass()
            }
        }
        redrawGlass()
        root.addView(glassRow)

        // --- Size ---
        sectionTitle("Panel size")
        val sizeList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(sizeList)
        fun redrawSizes() {
            sizeList.removeAllViews()
            val current = ThemePrefs.getSizeIndex(this)
            ThemePrefs.SIZE_NAMES.forEachIndexed { index, name ->
                sizeList.addView(makeOptionRow(name, index == current) {
                    ThemePrefs.setSizeIndex(this, index); redrawSizes()
                })
            }
        }
        redrawSizes()

        // --- Custom position (drag anywhere) ---
        sectionTitle("Panel position (drag the dot)")
        val picker = PositionPickerView(this)
        root.addView(picker, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)))
        root.addView(TextView(this).apply {
            text = "Drag the dot anywhere on the box above to place the panel on the screen saver."
            textSize = 13f; setTextColor(Color.GRAY)
            setPadding(0, dp(8), 0, 0)
        })

        // --- Rotation ---
        sectionTitle("Rotate text")
        val rotationValue = TextView(this).apply {
            textSize = 16f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#14806B"))
            setPadding(dp(4), dp(6), dp(4), dp(14))
        }
        fun redrawRotation() {
            rotationValue.text = "" + roundRotation(ThemePrefs.getRotation(this)) + "°"
        }
        redrawRotation()
        root.addView(rotationValue)

        val rotationButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun rotButton(label: String, delta: Float): TextView = TextView(this).apply {
            text = label; textSize = 16f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#14806B"))
            setPadding(dp(18), dp(10), dp(18), dp(10))
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.marginEnd = dp(8)
            layoutParams = lp
            gravity = Gravity.CENTER
            setOnClickListener {
                ThemePrefs.setRotation(this@SettingsActivity, ThemePrefs.getRotation(this@SettingsActivity) + delta)
                redrawRotation()
            }
        }
        rotationButtons.addView(rotButton("-90°", -90f))
        rotationButtons.addView(rotButton("-15°", -15f))
        rotationButtons.addView(rotButton("+15°", 15f))
        rotationButtons.addView(rotButton("+90°", 90f))
        root.addView(rotationButtons)
        root.addView(TextView(this).apply {
            text = "Tap the buttons to rotate the whole text panel. 0° is upright."
            textSize = 13f; setTextColor(Color.GRAY)
            setPadding(0, dp(10), 0, 0)
        })

        root.addView(TextView(this).apply {
            text = "The screen saver settings above apply to Charge Monitor as a screen saver. " +
                "Turn it on in your tablet's Settings → Display → Screen saver → While charging."
            textSize = 13f; setTextColor(Color.GRAY)
            setPadding(0, dp(28), 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
