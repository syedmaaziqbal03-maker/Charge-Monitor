package com.example.tabletcharge

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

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
        root.addView(TextView(this).apply {
            text = "Screen saver theme"; textSize = 16f; setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, dp(10))
        })

        val listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listContainer)

        fun redraw() {
            listContainer.removeAllViews()
            val current = ThemePrefs.getIndex(this)
            ThemePrefs.THEMES.forEachIndexed { index, pair ->
                val row = TextView(this).apply {
                    text = (if (index == current) "✓  " else "    ") + pair.first
                    textSize = 16f
                    setTextColor(if (index == current) Color.parseColor("#14806B") else Color.DKGRAY)
                    setTypeface(null, if (index == current) Typeface.BOLD else Typeface.NORMAL)
                    setPadding(dp(4), dp(14), dp(4), dp(14))
                    gravity = Gravity.CENTER_VERTICAL
                    setOnClickListener {
                        ThemePrefs.setIndex(this@SettingsActivity, index)
                        redraw()
                    }
                }
                listContainer.addView(row)
            }
        }
        redraw()

        root.addView(TextView(this).apply {
            text = "This picks the colors used by the Charge Monitor screen saver. " +
                "Turn it on in your tablet's Settings → Display → Screen saver."
            textSize = 13f; setTextColor(Color.GRAY)
            setPadding(0, dp(24), 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
