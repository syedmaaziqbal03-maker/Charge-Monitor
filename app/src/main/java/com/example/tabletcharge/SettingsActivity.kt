package com.example.tabletcharge

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class PositionPickerView(private val activity: SettingsActivity) : FrameLayout(activity) {
    private val dot = View(activity)
    private val aspect: Float
    init {
        val dm = activity.resources.displayMetrics
        aspect = dm.heightPixels.toFloat() / dm.widthPixels.toFloat()
        setBackgroundColor(Color.parseColor("#102A43"))
        val dotSize = (dm.density * 22).toInt()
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
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (width * aspect).toInt()
        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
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

        val useGlass = ThemePrefs.getAppGlass(this)
        val accent = if (useGlass) ThemePrefs.accentColorPicked(this) else Color.parseColor("#14806B")
        val mainText = if (useGlass) Color.WHITE else Color.BLACK
        val mutedText = if (useGlass) Color.LTGRAY else Color.DKGRAY

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(36), dp(20), dp(32))
        }
        root.addView(TextView(this).apply {
            text = "Settings"; textSize = 22f; setTypeface(null, Typeface.BOLD)
            setTextColor(mainText)
            setPadding(0, 0, 0, dp(24))
        })

        fun sectionTitle(text: String, topPad: Int = 28) {
            root.addView(TextView(this).apply {
                this.text = text; textSize = 16f; setTypeface(null, Typeface.BOLD)
                setTextColor(mainText)
                setPadding(0, dp(topPad), 0, dp(10))
            })
        }
        fun makeSwitch(label: String, getValue: () -> Boolean, setValue: (Boolean) -> Unit): LinearLayout {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(10), dp(4), dp(10))
            }
            row.addView(TextView(this).apply {
                text = label; textSize = 15f; setTextColor(mainText)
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
            box.addView(TextView(this).apply { text = label; textSize = 15f; setTextColor(mainText) })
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
        fun makeColorCircleRow(count: Int, getColor: (Int) -> Int, getSelected: () -> Int, onPick: (Int) -> Unit): LinearLayout {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            fun redraw() {
                row.removeAllViews()
                val current = getSelected()
                for (index in 0 until count) {
                    val size = dp(40)
                    val circle = android.widget.ImageView(this).apply {
                        val d = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(getColor(index))
                            if (index == current) setStroke(dp(3), Color.WHITE) else setStroke(dp(1), Color.LTGRAY)
                        }
                        background = d
                        val lp = LinearLayout.LayoutParams(size, size)
                        lp.marginEnd = dp(10)
                        layoutParams = lp
                        setOnClickListener { onPick(index); redraw() }
                    }
                    row.addView(circle)
                }
            }
            redraw()
            return row
        }
        fun makeTextRowPicker(names: Array<String>, getSelected: () -> Int, onPick: (Int) -> Unit): LinearLayout {
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            fun redraw() {
                list.removeAllViews()
                val current = getSelected()
                names.forEachIndexed { index, name ->
                    list.addView(TextView(this).apply {
                        text = (if (index == current) "\u2713  " else "    ") + name
                        textSize = 16f
                        setTextColor(if (index == current) accent else mutedText)
                        setTypeface(null, if (index == current) Typeface.BOLD else Typeface.NORMAL)
                        setPadding(dp(4), dp(12), dp(4), dp(12))
                        setOnClickListener { onPick(index); redraw() }
                    })
                }
            }
            redraw()
            return list
        }

        sectionTitle("App background theme", 0)
        root.addView(makeColorCircleRow(
            ThemePrefs.THEMES.size, { ThemePrefs.THEMES[it].second[2] },
            { ThemePrefs.getAppThemeIndex(this) }, { ThemePrefs.setAppThemeIndex(this, it); recreate() }
        ))

        sectionTitle("Gradient on  /  off")
        root.addView(makeSwitch("Gradient background (off = flat single color)",
            { ThemePrefs.getGradientOnApp(this) }, { ThemePrefs.setGradientOnApp(this, it); recreate() }))

        sectionTitle("Gradient style")
        root.addView(makeTextRowPicker(
            ThemePrefs.GRADIENT_STYLE_NAMES, { ThemePrefs.getGradientStyleApp(this) },
            { ThemePrefs.setGradientStyleApp(this, it); recreate() }
        ))

        sectionTitle("Liquid glass (app + Settings)")
        val masterRow = TextView(this)
        fun redrawMaster() {
            val on = ThemePrefs.getAppGlass(this)
            masterRow.text = if (on) "\u2713  On" else "     Off  (plain background)"
            masterRow.setTextColor(if (on) accent else mutedText)
            masterRow.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
        }
        masterRow.apply {
            textSize = 16f
            setPadding(dp(4), dp(14), dp(4), dp(14))
            setOnClickListener { ThemePrefs.setAppGlass(this@SettingsActivity, !ThemePrefs.getAppGlass(this@SettingsActivity)); recreate() }
        }
        redrawMaster()
        root.addView(masterRow)

        sectionTitle("Glass accent color")
        root.addView(makeColorCircleRow(
            ThemePrefs.ACCENT_COLORS.size, { ThemePrefs.ACCENT_COLORS[it] },
            { ThemePrefs.getAccentIndex(this) }, { ThemePrefs.setAccentIndex(this, it); recreate() }
        ))

        root.addView(makeSwitch("Glass accent color on  (off = plain white glass)",
            { ThemePrefs.getColoredGlass(this) }, { ThemePrefs.setColoredGlass(this, it); recreate() }))

        sectionTitle("Glass style")
        val styleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(styleRow)
        fun redrawStyles() {
            styleRow.removeAllViews()
            val current = ThemePrefs.getGlassStyle(this)
            ThemePrefs.GLASS_STYLE_NAMES.forEachIndexed { index, name ->
                val btn = TextView(this).apply {
                    text = name; textSize = 14f; gravity = Gravity.CENTER
                    setTextColor(if (index == current) Color.WHITE else mutedText)
                    setBackgroundColor(if (index == current) accent else Color.argb(40, 128, 128, 128))
                    setPadding(dp(10), dp(12), dp(10), dp(12))
                    val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    lp.marginEnd = if (index < ThemePrefs.GLASS_STYLE_NAMES.size - 1) dp(6) else 0
                    layoutParams = lp
                    setOnClickListener { ThemePrefs.setGlassStyle(this@SettingsActivity, index); redrawStyles() }
                }
                styleRow.addView(btn)
            }
        }
        redrawStyles()

        root.addView(makeSlider("Liquid glass intensity", { ThemePrefs.getGlassIntensity(this) }, { ThemePrefs.setGlassIntensity(this, it) }))
        root.addView(makeSlider("Corner roundness", { ThemePrefs.getCornerRound(this) }, { ThemePrefs.setCornerRound(this, it) }))
        root.addView(makeSlider("Background blur (Android 12+)", { ThemePrefs.getBgBlur(this) }, { ThemePrefs.setBgBlur(this, it) }))
        root.addView(makeSwitch("Animated liquid background", { ThemePrefs.getAnimatedBg(this) }, { ThemePrefs.setAnimatedBg(this, it) }))
        root.addView(makeSwitch("Edge lighting (glow ring using theme colors)", { ThemePrefs.getEdgeLight(this) }, { ThemePrefs.setEdgeLight(this, it); recreate() }))
        root.addView(makeSwitch("Liquid drop tap effect", { ThemePrefs.getDropEffect(this) }, { ThemePrefs.setDropEffect(this, it) }))

        root.addView(TextView(this).apply {
            text = "Reset glass to defaults"
            textSize = 15f; setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(accent)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.topMargin = dp(20)
            layoutParams = lp
            setOnClickListener { ThemePrefs.resetGlassDefaults(this@SettingsActivity); recreate() }
        })

        sectionTitle("Screen saver theme")
        root.addView(makeColorCircleRow(
            ThemePrefs.THEMES.size, { ThemePrefs.THEMES[it].second[2] },
            { ThemePrefs.getIndex(this) }, { ThemePrefs.setIndex(this, it) }
        ))

        sectionTitle("Screen saver gradient on  /  off")
        root.addView(makeSwitch("Gradient background (off = flat single color)",
            { ThemePrefs.getGradientOnSaver(this) }, { ThemePrefs.setGradientOnSaver(this, it) }))

        sectionTitle("Screen saver gradient style")
        root.addView(makeTextRowPicker(
            ThemePrefs.GRADIENT_STYLE_NAMES, { ThemePrefs.getGradientStyleSaver(this) },
            { ThemePrefs.setGradientStyleSaver(this, it) }
        ))

        sectionTitle("Animation speed")
        root.addView(makeSlider("Slow \u2190 \u2192 Fast", { ThemePrefs.getSpeedPct(this) }, { ThemePrefs.setSpeedPct(this, it) }))

        sectionTitle("Screen saver liquid glass effect")
        val glassRow = TextView(this)
        fun redrawGlass() {
            val on = ThemePrefs.getGlass(this)
            glassRow.text = if (on) "\u2713  On" else "     Off"
            glassRow.setTextColor(if (on) accent else mutedText)
            glassRow.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
        }
        glassRow.apply {
            textSize = 16f
            setPadding(dp(4), dp(14), dp(4), dp(14))
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener { ThemePrefs.setGlass(this@SettingsActivity, !ThemePrefs.getGlass(this@SettingsActivity)); redrawGlass() }
        }
        redrawGlass()
        root.addView(glassRow)

        root.addView(makeSwitch("Screen saver glass accent color on  (off = plain white glass)",
            { ThemePrefs.getSaverColoredGlass(this) }, { ThemePrefs.setSaverColoredGlass(this, it) }))
        root.addView(makeSwitch("Spinning gradient lights (rotating ring around the edges)",
            { ThemePrefs.getSaverSpinLights(this) }, { ThemePrefs.setSaverSpinLights(this, it) }))
        root.addView(makeSlider("Screen saver glass intensity", { ThemePrefs.getSaverIntensity(this) }, { ThemePrefs.setSaverIntensity(this, it) }))
        root.addView(makeSlider("Screen saver corner roundness", { ThemePrefs.getSaverCorner(this) }, { ThemePrefs.setSaverCorner(this, it) }))
        root.addView(makeSlider("Screen saver background blur (Android 12+)", { ThemePrefs.getSaverBlur(this) }, { ThemePrefs.setSaverBlur(this, it) }))

        sectionTitle("Panel size")
        root.addView(makeTextRowPicker(ThemePrefs.SIZE_NAMES, { ThemePrefs.getSizeIndex(this) }, { ThemePrefs.setSizeIndex(this, it) }))

        sectionTitle("Panel position (drag the dot)")
        val picker = PositionPickerView(this)
        root.addView(picker, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(260)))
        root.addView(TextView(this).apply {
            text = "This box matches your screen's real proportions, so the dot lands where the panel actually lands."
            textSize = 13f; setTextColor(mutedText)
            setPadding(0, dp(8), 0, 0)
        })

        sectionTitle("Rotate text")
        val rotationValue = TextView(this).apply {
            textSize = 16f; setTypeface(null, Typeface.BOLD)
            setTextColor(accent)
            setPadding(dp(4), dp(6), dp(4), dp(14))
        }
        fun redrawRotation() { rotationValue.text = "" + roundRotation(ThemePrefs.getRotation(this)) + "\u00b0" }
        redrawRotation()
        root.addView(rotationValue)

        val rotationButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun rotButton(label: String, delta: Float): TextView = TextView(this).apply {
            text = label; textSize = 16f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setBackgroundColor(accent)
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
        rotationButtons.addView(rotButton("-90\u00b0", -90f))
        rotationButtons.addView(rotButton("-15\u00b0", -15f))
        rotationButtons.addView(rotButton("+15\u00b0", 15f))
        rotationButtons.addView(rotButton("+90\u00b0", 90f))
        root.addView(rotationButtons)

        root.addView(TextView(this).apply {
            text = "Screen saver settings apply when Charge Monitor is set as your tablet's screen saver: " +
                "Settings \u2192 Display \u2192 Screen saver \u2192 While charging."
            textSize = 13f; setTextColor(mutedText)
            setPadding(0, dp(28), 0, 0)
        })

        if (useGlass) {
            val container = FrameLayout(this)
            val bg = LiquidBackgroundView(this).apply {
                setPalette(ThemePrefs.appColors(this@SettingsActivity))
                setGradientStyle(ThemePrefs.getGradientStyleApp(this@SettingsActivity))
                setGradientOn(ThemePrefs.getGradientOnApp(this@SettingsActivity))
            }
            container.addView(bg, FrameLayout.LayoutParams(-1, -1))
            bg.start()
            val intensity = ThemePrefs.getGlassIntensity(this)
            val style = ThemePrefs.getGlassStyle(this)
            val baseAlpha = ThemePrefs.GLASS_STYLE_BASE_ALPHA[style]
            val alpha = ((baseAlpha * intensity) / 40f).toInt().coerceIn(15, 200)
            root.background = GlassDrawable.make(accent, alpha, dp(20).toFloat(), null)
            val scroll = ScrollView(this).apply { addView(root) }
            container.addView(scroll, FrameLayout.LayoutParams(-1, -1))
            setContentView(container)
        } else {
            setContentView(ScrollView(this).apply { addView(root) })
        }
    }
}
