package com.example.lemon.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/**
 * The black "take a break" screen, drawn as a system overlay ON TOP of the blocked app
 * itself (Instagram, YouTube, …) — not as a Lemon screen.
 */
class FreezeOverlay(private val context: Context) {

    class Content(
        val emoji: String,
        val title: String,
        val message: String,
        val countdownLabel: String,
        val unlockAtMs: Long,
        val holdSeconds: Int
    )

    companion object {
        private const val TAG = "LemonFreeze"
        const val REASON_LIMIT = "LIMIT_REACHED"
        const val REASON_WIND_DOWN = "WIND_DOWN"
        const val REASON_COOLING_OFF = "COOLING_OFF"
    }

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())

    // Touched only on the main thread
    private var rootView: View? = null
    private var ticker: Runnable? = null

    private var shownKey: String? = null

    /** The package the overlay is currently covering, or null when hidden. */
    @Volatile
    var shownFor: String? = null
        private set

    /** Idempotent: calling it again for the same package + reason does nothing. */
    fun show(
        packageName: String,
        reason: String,
        content: Content,
        onGoHome: () -> Unit,
        onFailure: () -> Unit
    ) {
        synchronized(this) {
            if (shownFor == packageName && shownKey == reason) return
            shownFor = packageName
            shownKey = reason
        }
        main.post { render(content, onGoHome, onFailure) }
    }

    fun hide() {
        synchronized(this) {
            if (shownFor == null) return
            shownFor = null
            shownKey = null
        }
        main.post { remove() }
    }

    // ── main-thread internals ────────────────────────────────────────────────

    private fun render(content: Content, onGoHome: () -> Unit, onFailure: () -> Unit) {
        remove()
        try {
            val view = buildView(content, onGoHome)
            windowManager.addView(view, layoutParams())
            rootView = view
        } catch (e: Exception) {
            Log.e(TAG, "Could not draw freeze overlay", e)
            synchronized(this) {
                shownFor = null
                shownKey = null
            }
            onFailure()
        }
    }

    private fun remove() {
        ticker?.let { main.removeCallbacks(it) }
        ticker = null
        rootView?.let {
            try {
                windowManager.removeViewImmediate(it)
            } catch (e: Exception) {
                Log.w(TAG, "Overlay already gone", e)
            }
        }
        rootView = null
    }

    private fun layoutParams(): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun buildView(content: Content, onGoHome: () -> Unit): View {
        val ctx: Context = context
        val density = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        fun pill(color: Int, radiusDp: Int) = GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp * density
        }

        val emoji = TextView(ctx).apply {
            text = content.emoji
            textSize = 64f
            gravity = Gravity.CENTER
        }
        val title = TextView(ctx).apply {
            text = content.title
            textSize = 26f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val message = TextView(ctx).apply {
            text = content.message
            textSize = 15f
            setTextColor(0xB8FFFFFF.toInt())
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
        }
        val countdownLabel = TextView(ctx).apply {
            text = content.countdownLabel
            textSize = 12f
            setTextColor(0x80FFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val countdown = TextView(ctx).apply {
            textSize = 30f
            setTextColor(0xFF66BB6A.toInt())
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = pill(0x14FFFFFF, 18)
            addView(countdownLabel)
            addView(countdown)
        }
        val button = Button(ctx).apply {
            isAllCaps = false
            textSize = 15f
            setTextColor(Color.WHITE)
            minimumHeight = dp(54)
            setOnClickListener { onGoHome() }
        }

        val column = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(32), dp(32), dp(32), dp(32))
        }
        fun add(v: View, topDp: Int, matchWidth: Boolean) {
            column.addView(
                v,
                LinearLayout.LayoutParams(
                    if (matchWidth) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(topDp) }
            )
        }
        add(emoji, 0, false)
        add(title, 20, false)
        add(message, 14, false)
        add(card, 28, true)
        add(button, 28, true)

        val root = FrameLayout(ctx).apply {
            setBackgroundColor(0xFF0D0D0D.toInt())
            isClickable = true                      // swallow every touch so the app below can't be used
            addView(
                column,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
        }

        var holdLeft = content.holdSeconds.coerceAtLeast(0)
        val tick = object : Runnable {
            override fun run() {
                val diff = (content.unlockAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
                countdown.text = String.format(
                    Locale.US, "%02d:%02d:%02d",
                    diff / 3_600_000, (diff % 3_600_000) / 60_000, (diff % 60_000) / 1_000
                )
                if (holdLeft > 0) {
                    button.text = "Take a breath… ${holdLeft}s"
                    button.isEnabled = false
                    button.background = pill(0x1FFFFFFF, 14)
                    holdLeft--
                } else {
                    button.text = "Go Home 🏠"
                    button.isEnabled = true
                    button.background = pill(0xFF43A047.toInt(), 14)
                }
                main.postDelayed(this, 1000L)
            }
        }
        ticker = tick
        main.post(tick)
        return root
    }
}
