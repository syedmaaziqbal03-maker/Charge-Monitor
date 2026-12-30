package com.example.tabletcharge

import android.graphics.Color
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ChargeDreamService : DreamService() {

    private lateinit var bm: BatteryManager
    private val handler = Handler(Looper.getMainLooper())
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

    override fun onDreamingStarted() { super.onDreamingStarted(); handler.post(ticker) }
    override fun onDreamingStopped() { super.onDreamingStopped(); handler.removeCallbacks(ticker) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(32), dp(40), dp(32), dp(32))
            setBackgroundColor(Color.BLACK)
        }
        root.addView(TextView(this).apply {
            text = "Charge monitor"; textSize = 22f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        timeView = TextView(this).apply {
            textSize = 48f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#2FD0B0")); setPadding(0, dp(20), 0, 0)
        }
        subView = TextView(this).apply {
            textSize = 16f; setTextColor(Color.LTGRAY); setPadding(0, 0, 0, dp(20))
        }
        root.addView(timeView); root.addView(subView)

        listOf(
            "Battery level", "Charging", "Charging speed", "Temperature", "Voltage"
        ).forEach { label ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(10), 0, dp(10))
            }
            line.addView(TextView(this).apply {
                text = label; textSize = 16f; setTextColor(Color.LTGRAY)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            })
            val v = TextView(this).apply {
                textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.END
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            line.addView(v); rows[label] = v; root.addView(line)
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(root)
        })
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
        rows["Charging"]?.text = if (full) "Full" else if (charging) "Yes" else "No"
        rows["Charging speed"]?.text =
            if (!charging) "Not charging"
            else if (watts != null && ma != null) String.format("%.1f W (%d mA)", watts, ma.roundToInt())
            else na
        rows["Temperature"]?.text = if (tempRaw != Int.MIN_VALUE) String.format("%.1f °C", tempRaw / 10f) else na
        rows["Voltage"]?.text = if (mv > 0) String.format("%.2f V", mv / 1000f) else na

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
            val hours = (fastPct / 100.0 * designMah) / ma + (slowPct / 100.0 * designMah) / (ma * slowFactor)
            val m = max(1, (hours * 60).roundToInt())
            timeView.text = "⚡ " + (if (m >= 60) "" + (m / 60) + " h " + (m % 60) + " min" else "" + m + " min")
            val doneAt = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                .format(java.util.Date(System.currentTimeMillis() + m * 60000L))
            subView.text = "Full around " + doneAt
        }
    }
}
