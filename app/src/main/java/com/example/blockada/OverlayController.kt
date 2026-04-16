package com.example.blockada

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

class OverlayController(
    private val context: Context,
    private val sessionManager: SessionManager
) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null
    private var currentPackageName: String? = null
    private var ticker: Runnable? = null

    fun showInterrupt(rule: AppRule, message: String) {
        if (!Settings.canDrawOverlays(appContext)) return
        hide()
        currentPackageName = rule.packageName

        val root = baseRoot()
        val animation = EntropyView(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(240.dp, 240.dp)
        }
        val title = title("kurz warten.")
        val subtitle = body(message)
        val countdown = body("")
        val options = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, 18.dp, 0, 0)
        }

        root.addView(animation)
        root.addView(title)
        root.addView(subtitle)
        root.addView(countdown)
        root.addView(options)
        attach(root)

        val startedAt = System.currentTimeMillis()
        val optionSpecs = listOf(
            SessionOption(minutes = 1, extraDelaySeconds = 0),
            SessionOption(minutes = 3, extraDelaySeconds = 5),
            SessionOption(minutes = 5, extraDelaySeconds = 15),
            SessionOption(minutes = 10, extraDelaySeconds = 30)
        )
        val buttons = optionSpecs.associateWith { option ->
            Button(appContext).apply {
                text = "${option.minutes} min noch gesperrt"
                isEnabled = false
                setAllCaps(false)
                setOnClickListener {
                    startAllowedSession(rule, option.minutes)
                }
                options.addView(this, LinearLayout.LayoutParams(260.dp, 52.dp).apply {
                    topMargin = 8.dp
                })
            }
        }

        ticker = object : Runnable {
            override fun run() {
                val elapsedSeconds = ((System.currentTimeMillis() - startedAt) / 1000L).toInt()
                val progress = (elapsedSeconds / rule.waitSeconds.toFloat()).coerceIn(0f, 1f)
                animation.progress = progress
                val remaining = (rule.waitSeconds - elapsedSeconds).coerceAtLeast(0)
                countdown.text = if (remaining > 0) "$remaining Sekunden Abstand." else "Waehle bewusst."

                optionSpecs.forEach { option ->
                    val unlockAt = rule.waitSeconds + option.extraDelaySeconds
                    val button = buttons.getValue(option)
                    if (elapsedSeconds >= unlockAt) {
                        button.isEnabled = true
                        button.text = "${option.minutes} min starten"
                    } else {
                        button.isEnabled = false
                        button.text = "${option.minutes} min in ${unlockAt - elapsedSeconds}s"
                    }
                }

                handler.postDelayed(this, 250L)
            }
        }.also { handler.post(it) }
    }

    fun showBlock(rule: AppRule, reason: String, canOverride: Boolean) {
        if (!Settings.canDrawOverlays(appContext)) return
        hide()
        currentPackageName = rule.packageName

        val root = baseRoot()
        root.addView(title("ne, jetzt nicht."))
        root.addView(body(reason))
        if (canOverride) {
            val override = Button(appContext).apply {
                text = "60 Sekunden warten"
                isEnabled = false
                setAllCaps(false)
            }
            root.addView(override, LinearLayout.LayoutParams(260.dp, 52.dp).apply { topMargin = 28.dp })
            val startedAt = System.currentTimeMillis()
            ticker = object : Runnable {
                override fun run() {
                    val remaining = 60 - ((System.currentTimeMillis() - startedAt) / 1000L).toInt()
                    if (remaining <= 0) {
                        override.text = "5 Minuten bewusst oeffnen"
                        override.isEnabled = true
                        override.setOnClickListener {
                            startAllowedSession(rule, OVERRIDE_SESSION_MINUTES)
                        }
                    } else {
                        override.text = "$remaining Sekunden warten"
                        handler.postDelayed(this, 500L)
                    }
                }
            }.also { handler.post(it) }
        }
        attach(root)
    }

    fun hide() {
        ticker?.let { handler.removeCallbacks(it) }
        ticker = null
        currentPackageName = null
        overlayView?.let {
            runCatching { windowManager.removeView(it) }
        }
        overlayView = null
    }

    fun isShowingFor(packageName: String): Boolean {
        return overlayView != null && currentPackageName == packageName
    }

    private fun startAllowedSession(rule: AppRule, minutes: Int) {
        sessionManager.startSession(rule.packageName, minutes)
        hide()
        handler.postDelayed(
            { BlockadaRuntime.reevaluateIfStillForeground(appContext, rule.packageName) },
            minutes * MILLIS_PER_MINUTE + SESSION_END_GRACE_MILLIS
        )
    }

    private fun attach(view: View) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        )
        windowManager.addView(view, params)
        overlayView = view
    }

    private fun baseRoot(): LinearLayout {
        return LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36.dp, 36.dp, 36.dp, 36.dp)
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xF5111111.toInt(), 0xF51D1D1D.toInt())
            )
            isClickable = true
            isFocusable = true
        }
    }

    private fun title(text: String) = TextView(appContext).apply {
        this.text = text
        textSize = 34f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
    }

    private fun body(text: String) = TextView(appContext).apply {
        this.text = text
        textSize = 17f
        setTextColor(0xFFE0E0E0.toInt())
        gravity = Gravity.CENTER
        setPadding(0, 14.dp, 0, 0)
    }

    private val Int.dp: Int
        get() = (this * appContext.resources.displayMetrics.density).roundToInt()

    private data class SessionOption(
        val minutes: Int,
        val extraDelaySeconds: Int
    )

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
        const val SESSION_END_GRACE_MILLIS = 350L
        const val OVERRIDE_SESSION_MINUTES = 5
    }
}
