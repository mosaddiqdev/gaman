package com.mosaddiqdev.studylock.lock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mosaddiqdev.studylock.R
import kotlin.math.ceil

/**
 * The lock screen drawn over other apps. Plain Android views, because a service
 * has no activity to host Compose. It fills the window, so rotation just works.
 */
class LockOverlay(private val context: Context) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var view: View? = null
    private var countdown: TextView? = null
    private var ruler: Ruler? = null
    val isShowing get() = view != null

    fun show(
        appName: String,
        sessionName: String,
        passesLeft: Int,
        motivation: String,
        onDismiss: () -> Unit,
        onPass: () -> Unit,
    ) {
        if (view != null || !Settings.canDrawOverlays(context)) return
        val root = build(appName, sessionName, passesLeft, motivation, onDismiss, onPass)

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
    }

    /** The screen itself, without putting it on top of anything. */
    internal fun build(
        appName: String,
        sessionName: String,
        passesLeft: Int,
        motivation: String,
        onDismiss: () -> Unit,
        onPass: () -> Unit,
    ): View {
        val closed = text(14f, R.font.figtree_regular, MUTED).apply {
            text = context.getString(R.string.blocked_message, appName)
        }
        val time = text(96f, R.font.figtree_medium, TEXT).apply {
            fontFeatureSettings = "tnum"
            letterSpacing = -0.04f
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(48, 96, 2, android.util.TypedValue.COMPLEX_UNIT_SP)
        }
        val left = text(16f, R.font.figtree_regular, MUTED).apply {
            text = context.getString(R.string.left_of, sessionName)
        }
        val ticks = Ruler(context)
        val why = text(17f, R.font.figtree_medium, TEXT).apply {
            text = motivation
            setPadding(0, dp(24), 0, 0)
            visibility = if (motivation.isEmpty()) View.GONE else View.VISIBLE
        }
        val back = key(context.getString(R.string.back_to_studying), dim = false) {
            hide()
            onDismiss()
        }
        val pass = key(context.resources.getQuantityString(R.plurals.pass_button, passesLeft, passesLeft), dim = true) {
            hide()
            onPass()
        }
        pass.visibility = if (passesLeft > 0) View.VISIBLE else View.GONE

        // Stops the screen stretching across tablets and phones held sideways.
        val column = object : LinearLayout(context) {
            override fun onMeasure(widthSpec: Int, heightSpec: Int) {
                val limit = dp(560)
                val width = if (MeasureSpec.getSize(widthSpec) > limit) {
                    MeasureSpec.makeMeasureSpec(limit, MeasureSpec.EXACTLY)
                } else {
                    widthSpec
                }
                super.onMeasure(width, heightSpec)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(56), dp(24), dp(32))
            addView(closed)
            addView(space(), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(time, LinearLayout.LayoutParams(MATCH_PARENT, dp(128)))
            addView(left)
            addView(ticks, LinearLayout.LayoutParams(MATCH_PARENT, dp(56)).apply { topMargin = dp(28) })
            addView(why)
            addView(space(), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(back, LinearLayout.LayoutParams(MATCH_PARENT, dp(56)).apply { topMargin = dp(24) })
            addView(pass, LinearLayout.LayoutParams(MATCH_PARENT, dp(56)).apply { topMargin = dp(12) })
        }
        // Scrolls when a small phone is sideways or the font is very large.
        val root = ScrollView(context).apply {
            isFillViewport = true
            setBackgroundColor(BACKGROUND)
            addView(column, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
        }

        countdown = time
        ruler = ticks
        return root
    }

    fun update(remaining: Long, length: Long) {
        countdown?.text = DateUtils.formatElapsedTime((remaining + 999) / 1000)
        ruler?.fraction = remaining.toFloat() / length
    }

    fun hide() {
        view?.let { windowManager.removeView(it) }
        view = null
        countdown = null
        ruler = null
    }

    private fun space() = View(context)

    private fun text(size: Float, font: Int, color: Int) = TextView(context).apply {
        textSize = size
        typeface = context.resources.getFont(font)
        setTextColor(color)
    }

    /** The same soft key as in the app: lit top edge and shaded bottom edge. */
    private fun key(label: String, dim: Boolean, onClick: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 17f
        typeface = context.resources.getFont(R.font.figtree_semibold)
        setTextColor(if (dim) TEXT else BACKGROUND)
        stateListAnimator = null
        background = LayerDrawable(
            arrayOf(
                face(if (dim) 0xFF2E2E31.toInt() else 0xFFFFFFFF.toInt()),
                face(if (dim) 0xFF151517.toInt() else 0xFFC9C8C4.toInt()),
                face(
                    if (dim) 0xFF242426.toInt() else 0xFFFBFAF8.toInt(),
                    if (dim) 0xFF1C1C1E.toInt() else 0xFFE2E1DD.toInt(),
                ),
            ),
        ).apply {
            setLayerInset(1, 0, dp(1), 0, 0)
            setLayerInset(2, 0, dp(1), 0, dp(2))
        }
        setOnClickListener { onClick() }
    }

    private fun face(top: Int, bottom: Int = top) =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
            .apply { cornerRadius = dp(18).toFloat() }

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()

    /** The time left as a row of marks that goes out from the right. */
    private class Ruler(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        private val density = context.resources.displayMetrics.density

        var fraction = 1f
            set(value) {
                field = value
                invalidate()
            }

        override fun onDraw(canvas: Canvas) {
            val lit = ceil(fraction * TICKS).toInt()
            val gap = width.toFloat() / TICKS
            paint.strokeWidth = 2 * density
            for (tick in 1..TICKS) {
                paint.color = if (tick <= lit) TEXT else UNLIT
                val tall = height * if (tick % 6 == 0) 0.7f else 0.42f
                val x = gap * (tick - 0.5f)
                canvas.drawLine(x, height - density, x, height - tall, paint)
            }
        }
    }

    private companion object {
        const val TICKS = 36
        const val BACKGROUND = 0xFF0F0F10.toInt()
        const val TEXT = 0xFFEFEEEB.toInt()
        const val MUTED = 0xFFA09F9B.toInt()
        const val UNLIT = 0xFF4A4A4F.toInt()
    }
}
