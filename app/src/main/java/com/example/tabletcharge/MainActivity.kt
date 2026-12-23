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

    // Original battery capacity of this tablet in mAh.
    private val designMah: Double = 5100.0

    private val ticker = object : Runnable {
        override fun run() {
            try {
                refresh()
            } catch (e: Throwable) {
                showError(e)
                return
            }
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            buildUi()
        } catch (e: Throwable) {
            showError(e)
        }
    }

    override fun onResume() { super.onResume(); if (rows.isNotEmpty()) handler.post(ticker) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(ticker) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun showError(e: Throwable) {
        val tv = TextView(this)
        tv.text = "Error (please send a screenshot):\n\n" + android.util.Log.getStackTraceStr
