package com.mosaddiqdev.studylock.lock

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mosaddiqdev.studylock.R

/**
 * The lock screen drawn over other apps. Plain Android views, because a service
 * has no activity to host Compose. It fills the window, so rotation just works.
 */
class LockOverlay(private val context: Context) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var view: View? = null
    private var countdown: TextView? = null
    val isShowing get() = view != null

    fun show(appName: String, motivation: String, onDismiss: () -> Unit, onPass: (() -> Unit)?) {
        if (view != null || !Settings.canDrawOverlays(context)) return

        val time = text(72f, R.font.figtree_medium, TEXT).apply { fontFeatureSettings = "tnum" }
        val message = text(17f, R.font.figtree_regular, MUTED).apply {
            text = context.getString(R.string.blocked_message, appName)
            setPadding(0, dp(12), 0, dp(40))
        }
        val button = Button(context).apply {
            text = context.getString(R.string.back_to_studying)
            isAllCaps = false
            textSize = 17f
            typeface = context.resources.getFont(R.font.figtree_semibold)
            setTextColor(BACKGROUND)
            stateListAnimator = null
            minHeight = dp(56)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFD6D6DA.toInt()),
            ).apply { cornerRadius = dp(16).toFloat() }
            setOnClickListener {
                hide()
                onDismiss()
            }
        }
        val why = text(16f, R.font.figtree_medium, TEXT).apply {
            text = motivation
            setPadding(0, 0, 0, dp(32))
            visibility = if (motivation.isEmpty()) View.GONE else View.VISIBLE
        }
        val pass = text(16f, R.font.figtree_semibold, MUTED).apply {
            text = context.getString(R.string.emergency_pass)
            minHeight = dp(56)
            visibility = if (onPass == null) View.GONE else View.VISIBLE
            isFocusable = true
            setOnClickListener {
                hide()
                onPass?.invoke()
            }
        }
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(48), dp(32), dp(48))
            addView(time)
            addView(message)
            addView(why)
            addView(button, LinearLayout.LayoutParams(dp(280), LinearLayout.LayoutParams.WRAP_CONTENT))
            addView(pass)
        }
        // Scrolls when a small phone is sideways or the font is very large.
        val root = ScrollView(context).apply {
            isFillViewport = true
            setBackgroundColor(BACKGROUND)
            addView(column)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.fitInsetsTypes = 0
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        windowManager.addView(root, params)
        view = root
        countdown = time
    }

    fun update(remaining: Long) {
        countdown?.text = DateUtils.formatElapsedTime((remaining + 999) / 1000)
    }

    fun hide() {
        view?.let { windowManager.removeView(it) }
        view = null
        countdown = null
    }

    private fun text(size: Float, font: Int, color: Int) = TextView(context).apply {
        textSize = size
        typeface = context.resources.getFont(font)
        gravity = Gravity.CENTER
        setTextColor(color)
    }

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()

    private companion object {
        const val BACKGROUND = 0xFF0F0F10.toInt()
        const val TEXT = 0xFFEFEEEB.toInt()
        const val MUTED = 0xFFA09F9B.toInt()
    }
}
