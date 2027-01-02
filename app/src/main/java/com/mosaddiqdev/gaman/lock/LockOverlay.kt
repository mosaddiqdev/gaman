package com.mosaddiqdev.gaman.lock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.provider.Settings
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
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.core.Rules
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
        icon: Drawable? = null,
    ) {
        if (view != null || !Settings.canDrawOverlays(context)) return
        val root = build(appName, sessionName, passesLeft, motivation, onDismiss, onPass, icon)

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
        icon: Drawable? = null,
    ): View {
        val closed = text(28f, R.font.figtree_bold, TEXT).apply {
            text = context.getString(R.string.blocked_message, appName)
            gravity = Gravity.CENTER_HORIZONTAL
            letterSpacing = -0.02f
            // Even lines rather than one stranded word.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) breakStrategy = android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED
        }
        val appIcon = FrameLayout(context).apply {
            background = GradientDrawable().apply { setColor(TILE); cornerRadius = dp(22).toFloat() }
            if (icon != null) {
                addView(
                    android.widget.ImageView(context).apply { setImageDrawable(icon) },
                    FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER),
                )
            }
            addView(
                android.widget.ImageView(context).apply {
                    setImageResource(R.drawable.ph_lock_simple_fill)
                    setColorFilter(TEXT)
                    setPadding(dp(5), dp(5), dp(5), dp(5))
                    background = GradientDrawable().apply { setColor(BACKGROUND); shape = GradientDrawable.OVAL }
                },
                FrameLayout.LayoutParams(dp(28), dp(28), Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, -dp(6), -dp(6)) },
            )
            clipChildren = false
        }
        val time = text(96f, R.font.figtree_medium, TEXT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            fontFeatureSettings = "tnum"
            letterSpacing = -0.04f
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(48, 96, 2, android.util.TypedValue.COMPLEX_UNIT_SP)
        }
        val left = text(14f, R.font.figtree_regular, MUTED).apply {
            text = context.getString(R.string.left_of, sessionName)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val ticks = Ruler(context)
        val why = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable().apply { setColor(TRAY); cornerRadius = dp(24).toFloat() }
            addView(text(17f, R.font.figtree_medium, TEXT).apply { text = motivation; gravity = Gravity.CENTER_HORIZONTAL })
            visibility = if (motivation.isEmpty()) View.GONE else View.VISIBLE
        }
        val back = key(context.getString(R.string.back_to_studying), dim = false) {
            // Opened while the cover is still up, which Android needs to allow it.
            onDismiss()
            hide()
        }
        val pass = key(context.resources.getQuantityString(R.plurals.pass_button, passesLeft, passesLeft), dim = true) {
            onPass()
            hide()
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
            addView(space(), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(appIcon, LinearLayout.LayoutParams(dp(76), dp(76)).apply { gravity = Gravity.CENTER_HORIZONTAL })
            addView(closed, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(20) })
            addView(time, LinearLayout.LayoutParams(MATCH_PARENT, dp(112)).apply { topMargin = dp(16) })
            addView(left)
            addView(ticks, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)).apply { topMargin = dp(28) })
            addView(space(), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(why, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(back, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(24) })
            addView(pass, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) })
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
        countdown?.text = Rules.clock(remaining)
        ruler?.fraction = remaining.toFloat() / length
    }

    fun hide() {
        try {
            view?.let { windowManager.removeView(it) }
        } catch (e: IllegalArgumentException) {
            // The system had already taken it off.
        } finally {
            view = null
            countdown = null
            ruler = null
        }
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
        // At least 56 dp, and taller when large text needs it.
        minHeight = dp(56)
        minimumHeight = dp(56)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        setOnClickListener { onClick() }
    }

    private fun face(top: Int, bottom: Int = top) =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
            .apply { cornerRadius = dp(19).toFloat() }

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
                val tall = height * 0.42f
                val x = gap * (tick - 0.5f)
                canvas.drawLine(x, height - density, x, height - tall, paint)
            }
        }
    }

    private companion object {
        const val TICKS = 36
        const val BACKGROUND = 0xFF0F0F10.toInt()
        const val TEXT = 0xFFEFEEEB.toInt()
        const val TILE = 0xFF242427.toInt()
        const val TRAY = 0xFF19191B.toInt()
        const val MUTED = 0xFFA09F9B.toInt()
        const val UNLIT = 0xFF4A4A4F.toInt()
    }
}
