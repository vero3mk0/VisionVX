package com.visionvx.app.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.visionvx.app.MainActivity
import com.visionvx.app.R
import com.visionvx.app.VisionVxApp
import com.visionvx.app.crosshair.CrosshairRenderer
import com.visionvx.app.crosshair.CrosshairStyle
import com.visionvx.app.data.DeviceProfiler
import com.visionvx.app.data.GameWatch
import com.visionvx.app.data.VxStore
import com.visionvx.app.ui.Routes
import kotlin.math.abs

/**
 * Optional floating controls drawn over other apps. Requires the display-over-apps
 * permission. Shows a small button, side panels opened by a tap or an edge swipe, and an
 * optional centre crosshair guide. When auto-open is on, the button appears only while the
 * chosen game is in front. It never reads the game, aims, or sends input.
 */
class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var store: VxStore? = null
    private var bubble: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panel: View? = null
    private var panelOnLeft = false
    private var crosshair: View? = null
    private var leftEdge: View? = null
    private var rightEdge: View? = null

    // Game watch state
    private val handler = Handler(Looper.getMainLooper())
    private val watchRunnable = Runnable { watchTick() }
    private var watching = false
    private var autoStart = false
    private var inGame = false

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    /** Android expects startForeground() after every startForegroundService() call. */
    private fun ensureForeground() {
        val notification = NotificationCompat.Builder(this, VisionVxApp.CHANNEL_OVERLAY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.overlay_title))
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureForeground()
        if (intent?.action == ACTION_STOP) {
            stopWatch()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopWatch()
            stopSelf()
            return START_NOT_STICKY
        }
        // Re-read preferences and rebuild, so changes made in the app take effect at once.
        val current = VxStore(applicationContext)
        store = current
        autoStart = GameWatch.autoStart(this) && GameWatch.hasUsageAccess(this)
        if (autoStart) startWatch() else stopWatch()
        removeAllViews()
        refreshBubble(current)
        if (current.crosshairOverlay) showCrosshair(current)
        if (!autoStart && bubble == null && crosshair == null) stopSelf()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopWatch()
        removeAllViews()
        super.onDestroy()
    }

    // ---- Game watch ------------------------------------------------------

    private fun startWatch() {
        if (watching) return
        watching = true
        handler.post(watchRunnable)
    }

    private fun stopWatch() {
        handler.removeCallbacks(watchRunnable)
        watching = false
        inGame = false
    }

    private fun watchTick() {
        if (!watching) return
        val nowInGame = GameWatch.foregroundPackage(this) == GameWatch.PUBG_GLOBAL
        if (nowInGame != inGame) {
            inGame = nowInGame
            store?.let { refreshBubble(it) }
        }
        handler.postDelayed(watchRunnable, WATCH_INTERVAL_MS)
    }

    /** Shows the button and edges when they should be visible, and hides them otherwise. */
    private fun refreshBubble(prefs: VxStore) {
        val shouldShow = prefs.overlayEnabled && (!autoStart || inGame)
        if (!shouldShow) {
            removeBubble()
            return
        }
        if (bubble == null) {
            // Edges go first so the button stays on top of them.
            showEdges()
            showBubble(prefs)
        }
    }

    private fun removeAllViews() {
        removeBubble()
        crosshair?.let { runCatching { wm.removeView(it) } }
        crosshair = null
    }

    private fun removeBubble() {
        panel?.let { runCatching { wm.removeView(it) } }
        bubble?.let { runCatching { wm.removeView(it) } }
        leftEdge?.let { runCatching { wm.removeView(it) } }
        rightEdge?.let { runCatching { wm.removeView(it) } }
        panel = null
        bubble = null
        bubbleParams = null
        leftEdge = null
        rightEdge = null
    }

    // ---- Floating button -------------------------------------------------

    private fun showBubble(prefs: VxStore) {
        val size = dp(prefs.overlayButtonDp)
        val view = TextView(this).apply {
            text = "VX"
            gravity = Gravity.CENTER
            textSize = 12f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#39FF14"))
            alpha = prefs.overlayAlpha
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E60A0A0B"))
                setStroke(dp(2), Color.parseColor("#39FF14"))
            }
        }
        val screen = resources.displayMetrics
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = if (prefs.overlayOnLeft) dp(6) else screen.widthPixels - size - dp(6)
            y = (screen.heightPixels * prefs.overlayYFraction).toInt()
        }
        view.setOnTouchListener(BubbleTouchListener(params))
        wm.addView(view, params)
        bubble = view
        bubbleParams = params
    }

    /** Snaps the button to the nearest side after a drag, then remembers the position. */
    private fun snapBubble() {
        val view = bubble ?: return
        val params = bubbleParams ?: return
        val screen = resources.displayMetrics
        val size = view.width.takeIf { it > 0 } ?: dp(store?.overlayButtonDp ?: 44)
        val onLeft = params.x + size / 2 < screen.widthPixels / 2
        params.x = if (onLeft) dp(6) else screen.widthPixels - size - dp(6)
        params.y = params.y.coerceIn(0, screen.heightPixels - size)
        wm.updateViewLayout(view, params)

        val prefs = VxStore(applicationContext)
        prefs.setOverlayOnLeft(onLeft)
        prefs.setOverlayYFraction(params.y.toFloat() / screen.heightPixels)
    }

    private inner class BubbleTouchListener(
        private val params: WindowManager.LayoutParams,
    ) : View.OnTouchListener {
        private var downX = 0
        private var downY = 0
        private var touchX = 0f
        private var touchY = 0f
        private var moved = false
        private val slop = ViewConfiguration.get(this@OverlayService).scaledTouchSlop

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = params.x
                    downY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (abs(dx) > slop || abs(dy) > slop) moved = true
                    if (moved) {
                        params.x = (downX + dx).toInt()
                        params.y = (downY + dy).toInt()
                        wm.updateViewLayout(view, params)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) snapBubble() else togglePanel()
                }
            }
            return true
        }
    }

    // ---- Edge swipe ------------------------------------------------------

    /** Thin strips on both screen edges. A swipe inward from either edge opens that side's panel. */
    private fun showEdges() {
        leftEdge = addEdge(fromLeft = true)
        rightEdge = addEdge(fromLeft = false)
    }

    private fun addEdge(fromLeft: Boolean): View {
        val view = View(this)
        val params = WindowManager.LayoutParams(
            dp(EDGE_WIDTH_DP),
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or (if (fromLeft) Gravity.LEFT else Gravity.RIGHT)
        }
        view.setOnTouchListener(EdgeTouchListener(fromLeft))
        wm.addView(view, params)
        return view
    }

    private inner class EdgeTouchListener(
        private val fromLeft: Boolean,
    ) : View.OnTouchListener {
        private var startX = 0f
        private var triggered = false

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    triggered = false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!triggered) {
                        val inward = if (fromLeft) event.rawX - startX else startX - event.rawX
                        if (inward > dp(SWIPE_DISTANCE_DP)) {
                            triggered = true
                            if (panel == null) openPanel(fromLeft)
                        }
                    }
                }
            }
            return true
        }
    }

    // ---- Side panel ------------------------------------------------------

    private fun togglePanel() {
        if (panel != null) closePanel() else openPanel(VxStore(applicationContext).overlayOnLeft)
    }

    private fun openPanel(onLeft: Boolean) {
        val width = dp(PANEL_WIDTH_DP)
        val content = buildPanelContent()
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or (if (onLeft) Gravity.LEFT else Gravity.RIGHT)
        }
        // Start off-screen on the chosen side, then slide in.
        content.translationX = if (onLeft) -width.toFloat() else width.toFloat()
        wm.addView(content, params)
        content.animate().translationX(0f).setDuration(220).start()
        panel = content
        panelOnLeft = onLeft
    }

    private fun closePanel() {
        val view = panel ?: return
        panel = null
        val target = if (panelOnLeft) -dp(PANEL_WIDTH_DP).toFloat() else dp(PANEL_WIDTH_DP).toFloat()
        view.animate().translationX(target).setDuration(180).withEndAction {
            runCatching { wm.removeView(view) }
        }.start()
    }

    private fun buildPanelContent(): View {
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(40), dp(12), dp(12))
            setBackgroundColor(Color.parseColor("#F00A0A0B"))
        }
        column.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            setTextColor(Color.parseColor("#39FF14"))
            setTypeface(Typeface.DEFAULT_BOLD)
            textSize = 16f
        })
        column.addView(infoLine())
        val entries = listOf(
            R.string.overlay_panel_sensitivity to Routes.SENSITIVITY,
            R.string.overlay_panel_device to Routes.DEVICE,
            R.string.overlay_panel_perf to Routes.PERFORMANCE,
            R.string.overlay_panel_temp to Routes.PERFORMANCE,
            R.string.overlay_panel_crosshair to Routes.CROSSHAIR,
            R.string.overlay_panel_sound to Routes.SOUND,
        )
        entries.forEach { (labelRes, route) ->
            column.addView(panelButton(getString(labelRes), route))
        }
        column.addView(panelButton(getString(R.string.overlay_open_app), Routes.HOME))
        column.addView(panelButton(getString(R.string.cancel), null))
        return column
    }

    /** Battery, temperature, free memory and screen refresh rate. The game's own FPS cannot be read. */
    private fun infoLine(): TextView {
        val (percent, tempC) = DeviceProfiler.batteryReading(this)
        val memory = DeviceProfiler.memory(this)
        val refresh = (getSystemService(DISPLAY_SERVICE) as DisplayManager)
            .getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate
        val parts = listOfNotNull(
            percent?.let { "$it%" },
            tempC?.let { "%.1f°C".format(it) },
            memory?.let { "${it.availableMb} MB" },
            refresh?.let { "%.0f Hz".format(it) },
        )
        return TextView(this).apply {
            text = parts.joinToString("  ·  ").ifEmpty { getString(R.string.device_unavailable) }
            setTextColor(Color.parseColor("#9AA3AD"))
            textSize = 12f
            setPadding(0, dp(6), 0, dp(4))
        }
    }

    private fun panelButton(label: String, route: String?): TextView = TextView(this).apply {
        text = label
        setTextColor(Color.WHITE)
        textSize = 14f
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(10), dp(14), dp(10))
        background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(Color.parseColor("#16181B"))
            setStroke(dp(1), Color.parseColor("#661F8A0B"))
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(8) }
        setOnClickListener {
            closePanel()
            if (route != null) openApp(route)
        }
    }

    private fun openApp(route: String) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_ROUTE, route)
        )
    }

    // ---- Crosshair guide -------------------------------------------------

    private fun showCrosshair(prefs: VxStore) {
        val style = CrosshairStyle.fromKey(prefs.crosshairStyle)
        val color = prefs.crosshairColor
        val alpha = prefs.crosshairAlpha
        val sizePx = dp(prefs.crosshairSizeDp).toFloat()
        val view = object : View(this) {
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                CrosshairRenderer.draw(canvas, style, width / 2f, height / 2f, sizePx, color, alpha)
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        wm.addView(view, params)
        crosshair = view
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics
    ).toInt()

    companion object {
        private const val ACTION_START = "com.visionvx.app.overlay.START"
        private const val ACTION_STOP = "com.visionvx.app.overlay.STOP"
        private const val ACTION_REFRESH = "com.visionvx.app.overlay.REFRESH"
        private const val NOTIFICATION_ID = 701
        private const val PANEL_WIDTH_DP = 220
        private const val EDGE_WIDTH_DP = 18
        private const val SWIPE_DISTANCE_DP = 40
        private const val WATCH_INTERVAL_MS = 2000L

        fun canDraw(context: Context): Boolean = Settings.canDrawOverlays(context)

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, OverlayService::class.java).setAction(ACTION_START),
            )
        }

        fun stop(context: Context) {
            context.startService(Intent(context, OverlayService::class.java).setAction(ACTION_STOP))
        }

        /** Rebuilds the running overlay so new size, colour, or position settings apply. */
        fun refresh(context: Context) {
            context.startService(Intent(context, OverlayService::class.java).setAction(ACTION_REFRESH))
        }
    }
}
