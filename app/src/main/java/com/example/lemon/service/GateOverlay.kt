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
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

/**
 * The "why are you opening this?" screen, drawn as an overlay ON TOP of the app being
 * opened (Instagram, Snapchat, any monitored app) — not as a Lemon screen.
 * The user must wait out the timer and pick an intention before continuing.
 */
class GateOverlay(private val context: Context) {

    class Content(
        val appName: String,
        val emoji: String,
        val remainingSeconds: Int?,
        val durationSeconds: Int
    )

    companion object {
        private const val TAG = "LemonGate"
        private val OPTIONS = listOf(
            "Reply to a message" to "💬",
            "Search specific tutorial/info" to "🔍",
            "Quick check" to "⚡",
            "Just scrolling" to "😶"
        )
    }

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())

    // Touched only on the main thread
    private var rootView: View? = null
    private var ticker: Runnable? = null

    /** The package the gate is currently covering, or null when hidden. */
    @Volatile
    var shownFor: String? = null
        private set

    fun show(
        packageName: String,
        content: Content,
        onProceed: (String) -> Unit,
        onCancel: () -> Unit,
        onFailure: () -> Unit
    ) {
        synchronized(this) {
            if (shownFor == packageName) return
            shownFor = packageName
        }
        main.post { render(content, onProceed, onCancel, onFailure) }
    }

    fun hide() {
        synchronized(this) {
            if (shownFor == null) return
            shownFor = null
        }
        main.post { remove() }
    }

    // ── main-thread internals ────────────────────────────────────────────────

    private fun render(
        content: Content,
        onProceed: (String) -> Unit,
        onCancel: () -> Unit,
        onFailure: () -> Unit
    ) {
        remove()
        try {
            val view = buildView(content, onProceed, onCancel)
            windowManager.addView(view, layoutParams())
            rootView = view
        } catch (e: Exception) {
            Log.e(TAG, "Could not draw gate overlay", e)
            synchronized(this) { shownFor = null }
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

    private fun layoutParams(): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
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

    private fun buildView(content: Content, onProceed: (String) -> Unit, onCancel: () -> Unit): View {
        val ctx = context
        val density = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        fun rounded(color: Int, radiusDp: Int) = GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp * density
        }

        var secondsLeft = content.durationSeconds.coerceAtLeast(1)
        var selected: String? = null
        var refresh: () -> Unit = {}

        val title = TextView(ctx).apply {
            text = "Pause & Reflect ✋"
            textSize = 26f
            setTextColor(0xFF66BB6A.toInt())
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val opening = TextView(ctx).apply {
            text = "Opening ${content.emoji} ${content.appName}"
            textSize = 16f
            setTextColor(0xA6FFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val remaining = TextView(ctx).apply {
            val left = content.remainingSeconds
            text = if (left != null) String.format(Locale.US, "%d:%02d left today", left / 60, left % 60) else ""
            textSize = 13f
            setTextColor(0xFFFFB74D.toInt())
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            visibility = if (left != null) View.VISIBLE else View.GONE
        }
        val timer = TextView(ctx).apply {
            textSize = 34f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x3366BB6A)
            }
        }
        val hint = TextView(ctx).apply {
            textSize = 13f
            setTextColor(0x80FFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val question = TextView(ctx).apply {
            text = "Why are you opening ${content.appName}?"
            textSize = 15f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val optionViews = OPTIONS.map { (label, emoji) ->
            val view = TextView(ctx).apply {
                text = "$emoji  $label"
                textSize = 15f
                setTextColor(Color.WHITE)
                setPadding(dp(18), dp(14), dp(18), dp(14))
                isClickable = true
                setOnClickListener {
                    selected = label
                    refresh()
                }
            }
            view to label
        }
        val proceedButton = Button(ctx).apply {
            isAllCaps = false
            textSize = 15f
            minimumHeight = dp(52)
            setOnClickListener { selected?.let(onProceed) }
        }
        val cancelButton = Button(ctx).apply {
            text = "Cancel / Go Home"
            isAllCaps = false
            textSize = 15f
            minimumHeight = dp(52)
            setTextColor(0xFFFF6B6B.toInt())
            background = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                setStroke(dp(1), 0x55FF6B6B)
                cornerRadius = 14 * density
            }
            setOnClickListener { onCancel() }
        }

        refresh = {
            timer.text = if (secondsLeft > 0) "${secondsLeft}s" else "✓"
            hint.text = if (secondsLeft > 0) "Take a breath…" else "Now pick your intention"
            optionViews.forEach { (view, label) ->
                val isSelected = selected == label
                view.background = rounded(if (isSelected) 0xFF43A047.toInt() else 0x1FFFFFFF, 14)
                view.typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            val ready = secondsLeft == 0 && selected != null
            proceedButton.isEnabled = ready
            proceedButton.text = when {
                secondsLeft > 0 -> "Wait ${secondsLeft}s…"
                selected == null -> "Pick an intention first"
                else -> "Continue to ${content.appName} →"
            }
            proceedButton.setTextColor(if (ready) Color.WHITE else 0x80FFFFFF.toInt())
            proceedButton.background = rounded(if (ready) 0xFF43A047.toInt() else 0x1FFFFFFF, 14)
        }

        val column = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(40), dp(24), dp(24))
        }
        fun add(v: View, topDp: Int) {
            column.addView(
                v,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(topDp) }
            )
        }
        add(title, 0)
        add(opening, 6)
        add(remaining, 2)
        column.addView(
            timer,
            LinearLayout.LayoutParams(dp(100), dp(100)).apply { topMargin = dp(22) }
        )
        add(hint, 8)
        add(question, 20)
        optionViews.forEach { (view, _) -> add(view, 10) }
        add(proceedButton, 24)
        add(cancelButton, 10)

        val root = ScrollView(ctx).apply {
            setBackgroundColor(0xFF0D0D0D.toInt())
            isFillViewport = true
            isClickable = true                      // swallow touches so the app below can't be used
            addView(
                column,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }

        refresh()
        val tick = object : Runnable {
            override fun run() {
                if (secondsLeft > 0) secondsLeft--
                refresh()
                if (secondsLeft > 0) main.postDelayed(this, 1000L)
            }
        }
        ticker = tick
        main.postDelayed(tick, 1000L)
        return root
    }
}
