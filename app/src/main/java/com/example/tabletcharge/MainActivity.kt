
package com.example.tabletcharge

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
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

    private var designMah: Double? = null

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        bm = getSystemService(Context.BATTERY_SERVICE)
                as BatteryManager

        designMah = readDesignCapacity()

        buildUi()
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun buildUi() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(36), dp(20), dp(32))
        }

        root.addView(TextView(this).apply {
            text = "Charge Monitor"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
        })

        timeView = TextView(this).apply {
            textSize = 42f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.rgb(20, 128, 107))
            setPadding(0, dp(20), 0, 0)
        }

        subView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.GRAY)
            setPadding(0, 0, 0, dp(20))
        }

        root.addView(timeView)
        root.addView(subView)

        val labels = listOf(
            "Tablet",
            "Battery level",
            "Charging",
            "Charging speed",
            "Temperature",
            "Voltage",
            "Capacity now",
            "Original capacity",
            "Battery health",
            "Health status",
            "Charge cycles"
        )

        labels.forEach { label ->

            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(10), 0, dp(10))
            }

            line.addView(TextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(Color.GRAY)

                layoutParams = LinearLayout.LayoutParams(
                    0, -2, 1f
                )
            })

            val value = TextView(this).apply {
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.END

                layoutParams = LinearLayout.LayoutParams(
                    0, -2, 1.3f
                )
            }

            line.addView(value)
            rows[label] = value
            root.addView(line)
        }

        root.addView(TextView(this).apply {
            text = "Battery information depends on the sensors " +
                    "provided by your tablet. Some values may " +
                    "not be available."
            textSize = 12f
            setTextColor(Color.GRAY)
            setPadding(0, dp(20), 0, 0)
        })

        setContentView(
            ScrollView(this).apply {
                addView(root)
            }
        )
    }

    private fun refresh() {

        val intent: Intent =
            registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            ) ?: return

        val level = intent.getIntExtra(
            BatteryManager.EXTRA_LEVEL, -1
        )

        val scale = intent.getIntExtra(
            BatteryManager.EXTRA_SCALE, 100
        ).coerceAtLeast(1)

        val pct = if (level >= 0) {
            level * 100f / scale
        } else {
            val fallback = bm.getIntProperty(
                BatteryManager.BATTERY_PROPERTY_CAPACITY
            )

            if (fallback in 0..100) fallback.toFloat()
            else 0f
        }

        val status = intent.getIntExtra(
            BatteryManager.EXTRA_STATUS, -1
        )

        val plugged = intent.getIntExtra(
            BatteryManager.EXTRA_PLUGGED, 0
        ) != 0

        val full =
            status == BatteryManager.BATTERY_STATUS_FULL ||
            pct >= 100f

        val charging =
            plugged &&
            status == BatteryManager.BATTERY_STATUS_CHARGING

        val tempRaw = intent.getIntExtra(
            BatteryManager.EXTRA_TEMPERATURE,
            Int.MIN_VALUE
        )

        val mv = intent.getIntExtra(
            BatteryManager.EXTRA_VOLTAGE, 0
        )

        val healthCode = intent.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN
        )

        val raw = bm.getLongProperty(
            BatteryManager.BATTERY_PROPERTY_CURRENT_NOW
        )

        val ma: Double? =
            if (raw == Long.MIN_VALUE || raw == 0L) {
                null
            } else {
                abs(raw).toDouble() / 1000.0
            }

        val watts =
            if (ma != null && mv > 0) {
                ma * mv / 1000000.0
            } else {
                null
            }

        val counterUah = bm.getIntProperty(
            BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER
        )

        val capNow =
            if (counterUah > 0 && pct >= 20f) {
                counterUah / 1000.0 / (pct / 100.0)
            } else {
                null
            }

        val capacityForTime = capNow ?: designMah

        var healthPct: Int? = null

        if (capNow != null && designMah != null) {
            healthPct = min(
                100.0,
                capNow / designMah!! * 100.0
            ).roundToInt()
        }

        val cycles =
            if (Build.VERSION.SDK_INT >= 34) {
                intent.getIntExtra(
                    BatteryManager.EXTRA_CYCLE_COUNT, -1
                ).takeIf { it >= 0 }
            } else {
                null
            }

        val na = "Not available"

        rows["Tablet"]!!.text =
            "${Build.MANUFACTURER} ${Build.MODEL}"

        rows["Battery level"]!!.text =
            "${pct.roundToInt()}%"

        rows["Charging"]!!.text = when {
            full -> "Full"
            charging -> "Yes"
            else -> "No"
        }

        rows["Charging speed"]!!.text =
            if (watts != null && ma != null) {
                "%.1f W (%d mA)".format(
                    watts, ma.roundToInt()
                )
            } else {
                na
            }

        rows["Temperature"]!!.text =
            if (tempRaw != Int.MIN_VALUE) {
                "%.1f °C".format(tempRaw / 10f)
            } else {
                na
            }

        rows["Voltage"]!!.text =
            if (mv > 0) {
                "%.2f V".format(mv / 1000f)
            } else {
                na
            }

        rows["Capacity now"]!!.text =
            capNow?.let {
                "${it.roundToInt()} mAh"
            } ?: na

        rows["Original capacity"]!!.text =
            designMah?.let {
                "${it.roundToInt()} mAh"
            } ?: na

        rows["Battery health"]!!.text =
            healthPct?.let {
                "$it% (estimate)"
            } ?: na

        rows["Health status"]!!.text = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheated"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE ->
                "Over voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Too cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE ->
                "Failure"
            else -> "Unknown"
        }

        rows["Charge cycles"]!!.text =
            cycles?.toString() ?: na

        if (full) {
            timeView.text = "Fully charged"
            subView.text = ""

            return
        }

        if (!charging) {
            timeView.text = "Not charging"
            subView.text =
                "Connect a charger to estimate charging time."

            return
        }

        var minutes: Int? = null

        if (Build.VERSION.SDK_INT >= 28) {
            val systemEstimate =
                bm.computeChargeTimeRemaining()

            if (systemEstimate > 0) {
                minutes = max(
                    1,
                    (systemEstimate / 60000.0).roundToInt()
                )
            }
        }

        // Fallback estimate using battery capacity
        // and measured charging current.

        if (
            minutes == null &&
            ma != null &&
            ma >= 50 &&
            capacityForTime != null &&
            pct in 0f..100f
        ) {

            val fastPct =
                max(0f, min(pct, 80f).let { 80f - it })

            val slowPct =
                100f - max(pct, 80f)

            val slowFactor =
                if (pct >= 80f) 0.7 else 0.4

            val hours =
                (fastPct / 100.0 * capacityForTime) / ma +
                (slowPct / 100.0 * capacityForTime) /
                (ma * slowFactor)

            minutes = max(
                1,
                (hours * 60).roundToInt()
            )
        }

        if (minutes != null) {

            val h = minutes / 60
            val m = minutes % 60

            timeView.text =
                if (h > 0) {
                    "$h h $m min"
                } else {
                    "$m min"
                }

            val doneAt =
                java.text.DateFormat
                    .getTimeInstance(
                        java.text.DateFormat.SHORT
                    )
                    .format(
                        java.util.Date(
                            System.currentTimeMillis() +
                            minutes * 60_000L
                        )
                    )

            subView.text = "Full around $doneAt"

        } else {

            timeView.text = "Measuring…"

            subView.text =
                "Your tablet isn't reporting enough " +
                "battery data for an estimate."
        }
    }

    private fun readDesignCapacity(): Double? {

        return try {
            val clazz = Class.forName(
                "com.android.internal.os.PowerProfile"
            )

            val constructor =
                clazz.getConstructor(Context::class.java)

            val profile = constructor.newInstance(this)

            val method =
                clazz.getMethod("getBatteryCapacity")

            (method.invoke(profile) as Double)
                .takeIf { it > 0 }

        } catch (e: Exception) {
            null
        }
    }
}
