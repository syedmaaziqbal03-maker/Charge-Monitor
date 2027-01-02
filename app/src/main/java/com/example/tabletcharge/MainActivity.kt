package com.example.tabletcharge

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var bm: BatteryManager
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var timeView: TextView
    private lateinit var subView: TextView
    private val rows = LinkedHashMap<String, TextView>()
    private var liquid: LiquidBackgroundView? = null

    private val designMah: Double = 5100.0

    private val ticker = object : Runnable {
        override fun run() {
            try { refresh() } catch (e: Throwable) { showError(e); return }
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager } catch (e: Throwable) { showError(e) }
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(ticker)
        liquid?.stop()
        try {
            rows.clear()
            buildUi()
            handler.post(ticker)
        } catch (e: Throwable) { showError(e) }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
        liquid?.stop()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun showError(e: Throwable) {
        val trace = android.util.Log.getStackTraceString(e)
        val tv = TextView(this)
        tv.text = "Error (please send a screenshot):\n\n" + trace
        tv.textSize = 12f
        tv.setPadding(dp(16), dp(32), dp(16), dp(16))
        val sv = ScrollView(this)
        sv.addView(tv)
        setContentView(sv)
    }

    private fun buildUi() {
        val useAppGlass = ThemePrefs.getAppGlass(this)
        val accentGlass = if (useAppGlass) ThemePrefs.accentColorPicked(this) else Color.parseColor("#14806B")
        val textColorMain = if (useAppGlass) Color.WHITE else Color.BLACK
        val textColorMuted = if (useAppGlass) Color.LTGRAY else Color.GRAY
        val dropOn = ThemePrefs.getDropEffect(this)

        val style = ThemePrefs.getGlassStyle(this)
        val intensity = ThemePrefs.getGlassIntensity(this)
        val baseAlpha = ThemePrefs.GLASS_STYLE_BASE_ALPHA[style]
        val tileAlpha = ((baseAlpha * intensity) / 40f).roundToInt().coerceIn(15, 200)
        val tintColor = if (ThemePrefs.getColoredGlass(this)) accentGlass else Color.WHITE
        val cornerDp = dp(8) + ((ThemePrefs.getCornerRound(this) / 100f) * dp(24))
        val edgeOn = ThemePrefs.getEdgeLight(this)

        val outer = FrameLayout(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(36), dp(20), dp(32))
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(TextView(this).apply {
            text = "Charge monitor"; textSize = 22f; setTypeface(null, Typeface.BOLD)
            setTextColor(textColorMain)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        headerRow.addView(TextView(this).apply {
            text = "\u2699 Settings"; textSize = 13f
            setTextColor(accentGlass)
            setOnClickListener {
                if (dropOn) DropEffect.apply(this)
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
            }
        })
        root.addView(headerRow)

        val headerTile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.topMargin = dp(16); lp.bottomMargin = dp(10)
            layoutParams = lp
            if (useAppGlass) background = GlassDrawable.make(tintColor, tileAlpha, cornerDp, null)
            if (dropOn) setOnClickListener { DropEffect.apply(this) }
        }
        timeView = TextView(this).apply {
            textSize = 42f; setTypeface(null, Typeface.BOLD)
            setTextColor(accentGlass)
            setShadowLayer(dp(14).toFloat(), 0f, 0f, Color.argb(160, Color.red(accentGlass), Color.green(accentGlass), Color.blue(accentGlass)))
        }
        subView = TextView(this).apply {
            textSize = 15f; setTextColor(textColorMuted); setPadding(0, dp(6), 0, 0)
        }
        headerTile.addView(timeView); headerTile.addView(subView)
        root.addView(headerTile)

        listOf(
            "Tablet", "Battery level", "Charging", "Charging speed", "Temperature",
            "Voltage", "Capacity now", "Original capacity", "Battery health",
            "Health status", "Charge cycles"
        ).forEach { label ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val lp = LinearLayout.LayoutParams(-2, -2)
                lp.bottomMargin = dp(14)
                layoutParams = lp
                if (dropOn) setOnClickListener { DropEffect.apply(this) }
            }
            line.addView(TextView(this).apply {
                text = label; textSize = 14f; setTextColor(textColorMuted)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                if (useAppGlass) background = GlassDrawable.make(tintColor, tileAlpha, cornerDp * 0.5f, null)
            })
            val v = TextView(this).apply {
                textSize = 14f; setTypeface(null, Typeface.BOLD)
                setTextColor(textColorMain)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                val lp = LinearLayout.LayoutParams(-2, -2)
                lp.marginStart = dp(18)
                layoutParams = lp
                if (useAppGlass) background = GlassDrawable.make(tintColor, tileAlpha, cornerDp * 0.5f, null)
            }
            line.addView(v); rows[label] = v; root.addView(line)
        }

        root.addView(TextView(this).apply {
            text = "Values come from sensors your tablet reports and may be inaccurate. " +
                "For exact battery health, use your tablet maker's own diagnostics app."
            textSize = 12f; setTextColor(textColorMuted); setPadding(0, dp(20), 0, 0)
        })

        if (useAppGlass) {
            val bgView = LiquidBackgroundView(this).apply {
                setPalette(ThemePrefs.appColors(this@MainActivity))
                setGradientStyle(ThemePrefs.getGradientStyleApp(this@MainActivity))
                setGradientOn(ThemePrefs.getGradientOnApp(this@MainActivity))
            }
            if (ThemePrefs.getAnimatedBg(this)) {
                liquid = bgView
                outer.addView(bgView, FrameLayout.LayoutParams(-1, -1))
                if (Build.VERSION.SDK_INT >= 31) {
                    val blurPx = (ThemePrefs.getBgBlur(this) / 100f) * dp(20)
                    if (blurPx > 0.5f) bgView.setRenderEffect(RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP))
                }
            } else {
                outer.setBackgroundColor(ThemePrefs.appColors(this)[0])
            }
            if (edgeOn) {
                val glow = StaticEdgeGlowView(this).apply {
                    setColors(ThemePrefs.appColors(this@MainActivity).sliceArray(2..3))
                }
                outer.addView(glow, FrameLayout.LayoutParams(-1, -1))
            }
            val scroll = ScrollView(this).apply { addView(root) }
            outer.addView(scroll, FrameLayout.LayoutParams(-1, -1))
            setContentView(outer)
        } else {
            setContentView(ScrollView(this).apply { addView(root) })
        }
    }

    private fun refresh() {
        val i: Intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val pct = if (level >= 0) level * 100f / scale
                  else bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).toFloat()
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val full = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100f
        val charging = plugged && !full
        val tempRaw = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val mv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val healthCode = i.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)

        val raw = try { bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) } catch (e: Throwable) { Long.MIN_VALUE }
        val ma: Double? = if (raw == Long.MIN_VALUE || raw == 0L) null
            else if (abs(raw) < 10_000) abs(raw).toDouble() else abs(raw) / 1000.0
        val watts: Double? = if (ma != null && mv > 0) ma * mv / 1_000_000.0 else null

        // Capacity now: charge counter divided by charge level (needs level above ~20%).
        val counterUah = try { bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) } catch (e: Throwable) { 0 }
        val capNow: Double? = if (counterUah > 0 && pct >= 20f) counterUah / 1000.0 / (pct / 100.0) else null

        var healthPct: Int? = null
        if (Build.VERSION.SDK_INT >= 34) {
            try {
                val soh = bm.getIntProperty(10)
                if (soh in 1..100) healthPct = soh
            } catch (e: Throwable) { }
        }
        if (healthPct == null && capNow != null) {
            healthPct = min(100.0, capNow / designMah * 100.0).roundToInt()
        }
        var cycles: Int? = null
        if (Build.VERSION.SDK_INT >= 34) {
            val c = i.getIntExtra("android.os.extra.CYCLE_COUNT", -1)
            if (c > 0) cycles = c
        }

        val capacityForTime = designMah
        val na = "Not available"
        rows["Tablet"]?.text = Build.MANUFACTURER + " " + Build.MODEL
        rows["Battery level"]?.text = "" + pct.roundToInt() + "%"
        rows["Charging"]?.text = if (full) "Full" else if (charging) "Yes" else "No"
        rows["Charging speed"]?.text =
            if (!charging) "Not charging"
            else if (watts != null && ma != null) String.format("%.1f W (%d mA)", watts, ma.roundToInt())
            else na
        rows["Temperature"]?.text = if (tempRaw != Int.MIN_VALUE) String.format("%.1f \u00b0C", tempRaw / 10f) else na
        rows["Voltage"]?.text = if (mv > 0) String.format("%.2f V", mv / 1000f) else na
        rows["Capacity now"]?.text = if (capNow != null) "" + capNow.roundToInt() + " mAh (may be inaccurate)" else "Needs level above 20%"
        rows["Original capacity"]?.text = "" + designMah.roundToInt() + " mAh"
        rows["Battery health"]?.text = if (healthPct != null) "" + healthPct + "% (may be inaccurate)" else na
        rows["Health status"]?.text = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheated"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Too cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }
        rows["Charge cycles"]?.text = if (cycles != null) cycles.toString() else na

        if (full) {
            timeView.text = "Fully charged"; subView.text = ""
        } else if (!charging) {
            timeView.text = "Not charging"; subView.text = "Plug in a charger to see the time to full."
        } else if (ma == null) {
            timeView.text = "Measuring..."
            subView.text = "This tablet does not report enough data to estimate the time."
        } else {
            val fastPct = max(0f, 80f - min(pct, 80f))
            val slowPct = 100f - max(pct, 80f)
            val slowFactor = if (pct >= 80f) 0.7 else 0.4
            val hours = (fastPct / 100.0 * capacityForTime) / ma + (slowPct / 100.0 * capacityForTime) / (ma * slowFactor)
            val m = max(1, (hours * 60).roundToInt())
            timeView.text = "\u26a1 " + (if (m >= 60) "" + (m / 60) + " h " + (m % 60) + " min" else "" + m + " min")
            val doneAt = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                .format(java.util.Date(System.currentTimeMillis() + m * 60000L))
            subView.text = "Full around " + doneAt
        }
    }
}
