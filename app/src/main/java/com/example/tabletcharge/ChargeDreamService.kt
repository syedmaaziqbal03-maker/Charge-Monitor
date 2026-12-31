package com.example.tabletcharge

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.Gravity
import android.view.animation.LinearInterpolator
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
    private lateinit var container: FrameLayout
    private lateinit var timeView: TextView
    private lateinit var subView: TextView
    private val rows = LinkedHashMap<String, TextView>()
    private val designMah: Double = 5100.0

    private val colors = intArrayOf(
        Color.parseColor("#0B2E2A"), Color.parseColor("#102A43"),
        Color.parseColor("#2A1240"), Color.parseColor("#0B2E2A")
    )
    private var colorAnimator: ValueAnimator? = null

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
        startColorCycle()
    }

    override fun onDreamingStarted() { super.onDreamingStarted(); handler.post(ticker) }
    override fun onDreamingStopped() {
        super.onDreamingStopped()
        handler.removeCallbacks(ticker)
        colorAnimator?.cancel()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun startColorCycle() {
        colorAnimator = ValueAnimator.ofObject(ArgbEvaluator(), *colors.toTypedArray()).apply {
            duration = 24000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { container.setBackgroundColor(it.animatedValue as Int) }
            start()
        }
    }

    private fun buildUi() {
        container = FrameLayout(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(32), dp(32), dp(32))
        }
        root.addView(TextView(this).apply {
            text = "Charge monitor"; textSize = 20f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
        })
        timeView = TextView(this).apply {
            textSize = 52f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#2FD0B0")); gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, 0)
        }
        subView = TextView(this).apply {
            textSize = 16f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(28))
        }
        root.addView(timeView); root.addView(subView)

        listOf("Battery level", "Charging speed", "Temperature").forEach { label ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, dp(6))
            }
            line.addView(TextView(this).apply {
                text = "$label:  "; textSize = 16f; setTextColor(Color.LTGRAY)
            })
            val v = TextView(this).apply {
                textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            }
            line.addView(v); rows[label] = v; root.addView(line)
        }

        val frameParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.CENTER }
        container.addView(root, frameParams)
        setContentView(container)
        handler.post(ticker)
    }

    private fun refresh() {
        val i = registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) ?: return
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
        rows["Temperature"]?.text = if (tempRaw != Int.MIN_VALUE) String.format("%.1f °C", tempRaw / 10f) else na

        if (full) {
            timeView.text = "⚡ Full"; subView.text = ""
        } else if (!charging) {
            timeView.text = "Not charging"; subView.text = ""
        } else if (ma == null) {
            timeView.text = "Measuring..."
            subView.text = ""
        } else {
            val fastPct = max(0f, 80f - min(pct, 80f))
            val slowPct = 100f - max(pct, 80f)
            val slowFactor = if (pct >= 80f) 0.7 else 0.4
            val hours = (fastPct / 100.0 * designMah) / ma + (slowPct / 100.0 * designMah) / (ma * slowFactor)
            val m = max(1, (hours * 60).roundToInt())
            timeView.text = "⚡ " + (if (m >= 60) "" + (m / 60) + " h " + (m % 60) + " min" else "" + m + " min")
            val doneAt = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                .format(java.util.Date(System.currentTimeMillis() + m * 60000L))
            subView.text = "Full around " + doneAt
        }
    }
}
