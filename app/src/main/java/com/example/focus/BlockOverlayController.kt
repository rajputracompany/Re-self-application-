package com.example.focus

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.example.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BlockOverlayController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: View? = null

    val isShowing: Boolean
        get() = overlayView != null

    fun show(blockedAppName: String, onGoHome: () -> Unit) {
        if (!Settings.canDrawOverlays(context)) return
        if (overlayView != null) {
            updateBlockedAppLabel(blockedAppName)
            return
        }

        val dotoTypeface = ResourcesCompat.getFont(context, R.font.doto)
        val monoTypeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        val interTypeface = ResourcesCompat.getFont(context, R.font.inter)

        val density = context.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(dp(32), dp(48), dp(32), dp(48))
            isClickable = true
            isFocusable = true
        }

        // Red dot + status badge row
        val statusRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(50).toFloat()
                setColor(Color.BLACK)
                setStroke(dp(1), Color.parseColor("#262626"))
            }
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }

        val redDot = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#D71921"))
            }
        }
        statusRow.addView(redDot, LinearLayout.LayoutParams(dp(8), dp(8)).apply {
            marginEnd = dp(10)
        })

        val statusLabel = TextView(context).apply {
            text = "FOCUS GUARD ACTIVE"
            typeface = monoTypeface
            setTextColor(Color.parseColor("#A0A0A0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            letterSpacing = 0.14f
        }
        statusRow.addView(statusLabel)
        root.addView(statusRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(40)
        })

        // Main dot-matrix heading
        val heading = TextView(context).apply {
            text = "STAY ON\nTRACK"
            typeface = dotoTypeface
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
            lineHeight = dp(52)
            letterSpacing = 0.08f
        }
        root.addView(heading, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(20)
        })

        // Calm explanation text
        val subtitle = TextView(context).apply {
            tag = "subtitle_app"
            text = "$blockedAppName is paused while Focus Mode is on."
            typeface = interTypeface
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#A0A0A0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        }
        root.addView(subtitle, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(48)
        })

        // Minimal pill button
        val homeButton = Button(context).apply {
            text = "GO BACK HOME"
            typeface = monoTypeface
            setTextColor(Color.BLACK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            letterSpacing = 0.12f
            isAllCaps = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(50).toFloat()
                setColor(Color.WHITE)
            }
            setPadding(dp(28), dp(16), dp(28), dp(16))
            minHeight = dp(52)
            setOnClickListener {
                dismiss()
                onGoHome()
            }
        }
        root.addView(homeButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        try {
            windowManager.addView(root, params)
            overlayView = root
        } catch (_: Exception) {
            overlayView = null
        }
    }

    private fun updateBlockedAppLabel(appName: String) {
        val subtitle = overlayView?.findViewWithTag<TextView>("subtitle_app")
        subtitle?.text = "$appName is paused while Focus Mode is on."
    }

    fun dismiss() {
        val view = overlayView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        } finally {
            overlayView = null
        }
    }
}
