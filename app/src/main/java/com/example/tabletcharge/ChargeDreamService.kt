package com.example.tabletcharge

import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ChargeDreamService : DreamService() {

    private lateinit var bm: BatteryManager
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var liquid: LiquidBackgroundView
    private var spinLights: SpinningEdgeLightView? = null
    private lateinit var timeView: TextView
    private lateinit var subView: TextView
    private val rows = LinkedHashMap<String, TextView>()
    private val designMah: Double = 5100.0

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 2000)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        bm = getSystemService(BATTERY_SERVICE) as BatteryManager
        buildUi()
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        handler.post(ticker)
        liquid.start()
        spinLights?.start()
    }

    override fun onDreamingStopped() {
        super.onDreamingStopped()
        handler.removeCallbacks(ticker)
        liquid.stop()
        spinLights?.stop()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val container = FrameLayout(this)
        liquid = LiquidBackgroundView(this).apply {
            setPalette(ThemePrefs.colors(this@ChargeDreamService))
            setSpeedMs(ThemePrefs.speedDuration(this@ChargeDreamService))
            setGradientStyle(ThemePrefs.getGradientStyleSaver(this@ChargeDreamService))
            setGradientOn(ThemePrefs.getGradientOnSaver(this@ChargeDreamService))
        }
        container.addView(liquid, FrameLayout.LayoutParams(-1, -1))

        if (Build.VERSION.SDK_INT >= 31) {
            val blurPx = (ThemePrefs.getSaverBlur(this) / 100f) * dp(20)
            if (blurPx > 0.5f) liquid.setRenderEffect(RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP))
        }

        val accent = ThemePrefs.accent(this)
        val tintColor = if (ThemePrefs.getSaverColoredGlass(this)) accent else Color.WHITE
        val useGlass = ThemePrefs.getGlass(this)
        val scale = ThemePrefs.sizeScale(this)
        val rotation = ThemePrefs.getRotation(this)
        val intensity = ThemePrefs.getSaverIntensity(this)
        val cornerPx = dp(8) + ((ThemePrefs.getSaverCorner(this) / 100f) * dp(28))
        val alpha = ((60 * intensity) / 40f).roundToInt().coerceIn(15, 200)

        if (ThemePrefs.getSaverSpinLights(this)) {
            val palette = ThemePrefs.colors(this)
            val ring = SpinningEdgeLightView(this).apply {
                setColors(intArrayOf(palette[2], palette[3], palette[2]))
            }
            spinLights = ring
            container.addView(ring, FrameLayout.LayoutParams(-1, -1))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding((dp(32) * scale).toInt(), (dp(32) * scale).toInt(), (dp(32) * scale).toInt(), (dp(32) * scale).toInt())
            if (useGlass) background = GlassDrawable.make(tintColor, alpha, cornerPx, null)
        }
        root.addView(TextView(this).apply {
            text = "Charge monitor"; textSize = 20f * scale; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
        })
        timeView = TextView(this).apply {
            textSize = 52f * scale; setTypeface(null, Typeface.BOLD)
            setTextColor(accent); gravity = Gravity.CENTER
            setPadding(0, (dp(20) * scale).toInt(), 0, 0)
            setShadowLayer(dp(16).toFloat(), 0f, 0f, Color.argb(170, Color.red(accent), Color.green(accent), Color.blue(accent)))
        }
        subView = TextView(this).apply {
            textSize = 16f * scale; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER
            setPadding(0, 0, 0, (dp(28) * scale).toInt())
        }
        root.addView(timeView); root.addView(subView)

        listOf("Battery level", "Charging speed", "Temperature").forEach { label ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, (dp(6) * scale).toInt(), 0, (dp(6) * scale).toInt())
            }
            line.addView(TextView(this).apply {
                text = "$label:  "; textSize = 16f * scale; setTextColor(Color.LTGRAY)
            })
            val v = TextView(this).apply {
                textSize = 16f * scale; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            }
            line.addView(v); rows[label] = v; root.addView(line)
        }

        container.addView(root, FrameLayout.LayoutParams(-2, -2))

        container.post {
            val px = ThemePrefs.getPosX(this)
            val py = ThemePrefs.getPosY(this)
            val parentW = container.width
            val parentH = container.height
            val childW = root.width
            val childH = root.height
            root.x = (px * parentW - childW / 2f).coerceIn(0f, (parentW - childW).coerceAtLeast(0).toFloat())
            root.y = (py * parentH - childH / 2f).coerceIn(0f, (parentH - childH).coerceAtLeast(0).toFloat())
            root.pivotX = childW / 2f
            root.pivotY = childH / 2f
            root.rotation = rotation
        }

        setContentView(container)
        handler.post(ticker)
    }

    private fun refresh() {
        val i = registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) ?: return
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale2 = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val pct = if (level >= 0) level * 100f / scale2
                  else bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).toFloat()
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val full = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100f
        val charging = plugged && !full
        val tempRaw = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val mv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)

        val raw = try { bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) } catch (e: Throwable) { Long.MIN_VALUE }
        val ma: Double? = if (raw == Long.MIN_VALUE || raw == 0L) null
            else if (abs(raw) < 10_000) abs(raw).toDouble() else abs(raw) / 1000.0
        val watts: Double? = if (ma != null && mv > 0) ma * mv / 1_000_000.0 else null

        val na = "Not available"
        rows["Battery level"]?.text = "" + pct.roundToInt() + "%"
        rows["Charging speed"]?.text =
            if (!charging) "Not charging"
            else if (watts != null && ma != null) String.format("%.1f W", watts)
            else na
        rows["Temperature"]?.text = if (tempRaw != Int.MIN_VALUE) String.format("%.1f \u00b0C", tempRaw / 10f) else na

        if (full) {
            timeView.text = "\u26a1 Full"; subView.text = ""
        } else if (!charging) {
            timeView.text = "Not charging"; subView.text = ""
        } else if (ma == null) {
            timeView.text = "Measuring..."; subView.text = ""
        } else {
            val fastPct = max(0f, 80f - min(pct, 80f))
            val slowPct = 100f - max(pct, 80f)
            val slowFactor = if (pct >= 80f) 0.7 else 0.4
            val hours = (fastPct / 100.0 * designMah) / ma + (slowPct / 100.0 * designMah) / (ma * slowFactor)
            val m = max(1, (hours * 60).roundToInt())
            timeView.text = "\u26a1 " + (if (m >= 60) "" + (m / 60) + " h " + (m % 60) + " min" else "" + m + " min")
            val doneAt = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                .format(java.util.Date(System.currentTimeMillis() + m * 60000L))
            subView.text = "Full around " + doneAt
        }
    }
}
