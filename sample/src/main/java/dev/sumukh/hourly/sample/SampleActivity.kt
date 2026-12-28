package dev.sumukh.hourly.sample

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dev.sumukh.hourly.HourlyManager

/** Minimal host app for the hourly check-in library. */
class SampleActivity : Activity() {

    private lateinit var statusView: TextView
    private val manager by lazy { HourlyManager.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        statusView = TextView(this).apply { textSize = 16f }
        val startButton = Button(this).apply {
            text = "Start hourly check-in"
            setOnClickListener {
                manager.start()
                refresh()
            }
        }
        val stopButton = Button(this).apply {
            text = "Stop"
            setOnClickListener {
                manager.stop()
                refresh()
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            addView(statusView)
            addView(startButton)
            addView(stopButton)
        }
        setContentView(layout)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val health = manager.health()
        val reasons = manager.reasons()
        statusView.text = buildString {
            append("Health: ").append(health.name).append('\n')
            if (reasons.isNotEmpty()) {
                append("Reasons: ").append(reasons.joinToString("; ")).append('\n')
            }
            append("Foreground service running: ")
                .append(manager.isForegroundServiceRunning()).append('\n')
            append("Last check-in: ").append(manager.lastCheckinAt())
        }
    }
}
