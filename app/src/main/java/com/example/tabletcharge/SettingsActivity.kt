package com.example.tabletcharge

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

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
        fun makeSwitch(label: String, getValue: () -> Boolean, setValue: (Boolean) -> Unit): LinearLayout {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(10), dp(4), dp(10))
            }
            row.addView(TextView(this).apply {
                text = label; textSize = 15f
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            })
            row.addView(Switch(this).apply {
                isChecked = getValue()
                setOnCheckedChangeListener { _: CompoundButton, checked: Boolean -> setValue(checked) }
            })
            return row
        }
        fun makeSlider(label: String, getValue: () -> Int, setValue: (Int) -> Unit): LinearLayout {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(8), 0, dp(4))
            }
            box.addView(TextView(this).apply { text = label; textSize = 15f })
            box.addView(SeekBar(this).apply {
                max = 100
                progress = getValue()
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) { if (fromUser) setValue(p) }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            })
            return box
        }

        // --- App theme (background) ---
        sectionTitle("App background theme", 0)
        val appThemeList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(appThemeList)
        fun redrawAppThemes() {
            appThemeList.removeAllViews()
            val current = ThemePrefs.getAppThemeIndex(this)
            ThemePrefs.THEMES.forEachIndexed { index, pair ->
                appThemeList.addView(makeOptionRow(pair.first, index == current) {
                    ThemePrefs.setAppThemeIndex(this, index); redrawAppThemes()
                })
            }
        }
        redrawAppThemes()

        // --- Liquid glass master toggle ---
        sectionTitle("Liquid glass on main screen")
        val masterRow = TextView(this)
        fun redrawMaster() {
            val on = ThemePrefs.getAppGlass(this)
            masterRow.text = if (on) "✓  On  (restart the app after changing this)" else "     Off  (plain white background)"
            masterRow.setTextColor(if (on) Color.parseColor("#14806B") else Color.DKGRAY)
            masterRow.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
        }
        masterRow.apply {
            textSize = 16f
            setPadding(dp(4), dp(14), dp(4), dp(14))
            setOnClickListener {
                ThemePrefs.setAppGlass(this@SettingsActivity, !ThemePrefs.getAppGlass(this@SettingsActivity))
                redrawMaster()
            }
        }
        redrawMaster()
        root.addView(masterRow)

        // --- Accent color swatches ---
        sectionTitle("Glass accent color")
        val swatchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(swatchRow)
        fun redrawSwatches() {
            swatchRow.removeAllViews()
            val current = ThemePrefs.getAccentIndex(this)
            ThemePrefs.ACCENT_COLORS.forEachIndexed { index, color ->
                val size = dp(40)
                val circle = android.widget.ImageView(this).apply {
                    val d = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(color)
                        if (index == current) setStroke(dp(3), Color.WHITE) else setStroke(dp(1), Color.LTGRAY)
                    }
                    background = d
                    val lp = LinearLayout.LayoutParams(size, size)
                    lp.marginEnd = dp(10)
                    layoutParams = lp
                    setOnClickListener {
                        ThemePrefs.setAccentIndex(this@SettingsActivity, index)
                        redrawSwatches()
                    }
                }
                swatchRow.addView(circle)
            }
        }
        redrawSwatches()

        // --- Glass style ---
        sectionTitle("Glass style")
        val styleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(styleRow)
        fun redrawStyles() {
            styleRow.removeAllViews()
            val current = ThemePrefs.getGlassStyle(this)
            ThemePrefs.GLASS_STYLE_NAMES.forEachIndexed { index, name ->
                val btn = TextView(this).apply {
                    text = name; textSize = 14f; gravity = Gravity.CENTER
                    setTextColor(if (index == current) Color.WHITE else Color.DKGRAY)
                    setBackgroundColor(if (index == current) Color.parseColor("#14806B") else Color.parseColor("#EEEEEE"))
                    setPadding(dp(10), dp(12), dp(10), dp(12))
                    val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    lp.marginEnd = if (index < ThemePrefs.GLASS_STYLE_NAMES.size - 1) dp(6) else 0
                    layoutParams = lp
                    setOnClickListener {
                        ThemePrefs.setGlassStyle(this@SettingsActivity, index); redrawStyles()
                    }
                }
                styleRow.addView(btn)
            }
        }
        redrawStyles()

        // --- Sliders ---
        root.addView(makeSlider("Liquid glass intensity",
            { ThemePrefs.getGlassIntensity(this) }, { ThemePrefs.setGlassIntensity(this, it) }))
        root.addView(makeSlider("Corner roundness",
            { ThemePrefs.getCornerRound(this) }, { ThemePrefs.setCornerRound(this, it) }))
        root.addView(makeSlider("Background blur (Android 12+)",
            { ThemePrefs.getBgBlur(this) }, { ThemePrefs.setBgBlur(this, it) }))

        // --- Toggles ---
        root.addView(makeSwitch("Coloured glass (tint with accent)",
            { ThemePrefs.getColoredGlass(this) }, { ThemePrefs.setColoredGlass(this, it) }))
        root.addView(makeSwitch("Animated liquid background",
            { ThemePrefs.getAnimatedBg(this) }, { ThemePrefs.setAnimatedBg(this, it) }))
        root.addView(makeSwitch("Edge lighting (glow around panel)",
            { ThemePrefs.getEdgeLight(this) }, { ThemePrefs.setEdgeLight(this, it) }))

        root.addView(TextView(this).apply {
            text = "Reset glass to defaults"
            textSize = 15f; setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#14806B"))
            setPadding(dp(14), dp(14), dp(14), dp(14))
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.topMargin = dp(20)
            layoutParams = lp
            setOnClickListener {
                ThemePrefs.resetGlassDefaults(this@SettingsActivity)
                redrawSwatches(); redrawStyles()
            }
        })

        // --- Screen saver settings (unchanged) ---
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

        sectionTitle("Panel position (drag the dot)")
        val picker = PositionPickerView(this)
        root.addView(picker, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)))
        root.addView(TextView(this).apply {
            text = "Drag the dot anywhere on the box above to place the panel on the screen saver."
            textSize = 13f; setTextColor(Color.GRAY)
            setPadding(0, dp(8), 0, 0)
        })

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
            text = "The screen saver settings above apply when Charge Monitor is set as your tablet's screen saver. " +
                "Turn it on in your tablet's Settings → Display → Screen saver → While charging."
            textSize = 13f; setTextColor(Color.GRAY)
            setPadding(0, dp(28), 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
