package com.hardik.edgepanel.services

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hardik.edgepanel.AppInfo
import com.hardik.edgepanel.InstalledApps
import com.hardik.edgepanel.Notifications
import com.hardik.edgepanel.Prefs
import com.hardik.edgepanel.R
import com.hardik.edgepanel.ui.AppIconAdapter
import kotlin.math.abs

/**
 * Draggable bubble that opens a small, resizable window of app shortcuts on top of other apps.
 */
class FloatingService : Service() {

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var panelView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var iconAdapter: AppIconAdapter? = null
    private var panelOpen = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        if (bubbleView == null) addBubble()
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = Notifications.build(
            this,
            Notifications.ID_FLOATING,
            getString(R.string.notif_floating_title),
            getString(R.string.notif_floating_text)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                Notifications.ID_FLOATING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(Notifications.ID_FLOATING, notification)
        }
    }

    private fun addBubble() {
        val size = dp(58)
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_floating_bubble, null)
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        val metrics = resources.displayMetrics
        params.x = Prefs.floatingX(this, metrics.widthPixels - dp(80))
            .coerceIn(0, (metrics.widthPixels - size).coerceAtLeast(0))
        params.y = Prefs.floatingY(this, dp(400))
            .coerceIn(0, (metrics.heightPixels - size).coerceAtLeast(0))

        var startRawX = 0f
        var startRawY = 0f
        var startX = 0
        var startY = 0
        var dragged = false
        view.setOnTouchListener { touched, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startRawX = event.rawX
                    startRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragged = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - startRawX).toInt()
                    val dy = (event.rawY - startRawY).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) dragged = true
                    params.x = startX + dx
                    params.y = startY + dy
                    runCatching { windowManager.updateViewLayout(touched, params) }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    params.x = params.x.coerceIn(0, (metrics.widthPixels - size).coerceAtLeast(0))
                    params.y = params.y.coerceIn(0, (metrics.heightPixels - size).coerceAtLeast(0))
                    Prefs.setFloatingPosition(this, params.x, params.y)
                    if (!dragged) togglePanel()
                    true
                }

                else -> false
            }
        }

        val added = runCatching { windowManager.addView(view, params) }
        if (added.isSuccess) {
            bubbleView = view
        } else {
            android.widget.Toast.makeText(this, R.string.toast_overlay_needed, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun buildPanel() {
        val scale = Prefs.floatingScale(this) / 100f
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_floating_panel, null)
        val params = WindowManager.LayoutParams(
            (dp(260) * scale).toInt(),
            (dp(340) * scale).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = Prefs.floatingX(this, dp(40)).coerceAtLeast(0)
        params.y = (Prefs.floatingY(this, dp(400)) + dp(72)).coerceAtLeast(0)

        val grid = view.findViewById<RecyclerView>(R.id.rvFloatApps)
        grid.layoutManager = GridLayoutManager(this, 3)
        val adapter = AppIconAdapter { pkg -> InstalledApps.launch(this, pkg) }
        grid.adapter = adapter
        iconAdapter = adapter

        view.findViewById<View>(R.id.btnFloatClose).setOnClickListener { closePanel() }

        val title = view.findViewById<View>(R.id.tvFloatTitle)
        var dragStartX = 0f
        var dragStartY = 0f
        var originX = 0
        var originY = 0
        title.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartX = event.rawX
                    dragStartY = event.rawY
                    originX = params.x
                    originY = params.y
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.x = originX + (event.rawX - dragStartX).toInt()
                    params.y = originY + (event.rawY - dragStartY).toInt()
                    runCatching { windowManager.updateViewLayout(view, params) }
                    true
                }

                else -> false
            }
        }

        val resize = view.findViewById<View>(R.id.vResize)
        var resizeStartX = 0f
        var resizeStartY = 0f
        var startWidth = 0
        var startHeight = 0
        resize.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    resizeStartX = event.rawX
                    resizeStartY = event.rawY
                    startWidth = params.width
                    startHeight = params.height
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.width = (startWidth + (event.rawX - resizeStartX).toInt())
                        .coerceAtLeast(dp(160))
                    params.height = (startHeight + (event.rawY - resizeStartY).toInt())
                        .coerceAtLeast(dp(200))
                    runCatching { windowManager.updateViewLayout(view, params) }
                    true
                }

                else -> false
            }
        }

        panelView = view
        panelParams = params
    }

    /**
     * Apps for the panel. Chosen apps win; with nothing chosen the sidebar apps are
     * used, and with neither the first apps on the phone, so the panel is never empty.
     */
    private fun panelApps(): List<AppInfo> {
        val all = InstalledApps.load(this)
        val chosen = Prefs.floatingApps(this)
        if (chosen.isNotEmpty()) {
            val picked = all.filter { it.pkg in chosen }
            if (picked.isNotEmpty()) return picked
        }
        val sidebar = Prefs.sidebarApps(this)
        if (sidebar.isNotEmpty()) {
            val picked = all.filter { it.pkg in sidebar }
            if (picked.isNotEmpty()) return picked
        }
        return all.take(12)
    }

    private fun refreshApps() {
        iconAdapter?.submit(panelApps())
    }

    private fun openPanel() {
        if (panelView == null) buildPanel()
        val view = panelView ?: return
        val params = panelParams ?: return
        refreshApps()
        if (view.parent == null) {
            if (!runCatching { windowManager.addView(view, params) }.isSuccess) return
        }
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(140).start()
        panelOpen = true
    }

    private fun closePanel() {
        val view = panelView ?: return
        if (view.parent != null) runCatching { windowManager.removeView(view) }
        panelOpen = false
    }

    private fun togglePanel() {
        if (panelOpen) closePanel() else openPanel()
    }

    override fun onDestroy() {
        closePanel()
        bubbleView?.let { view ->
            if (view.parent != null) runCatching { windowManager.removeView(view) }
        }
        bubbleView = null
        panelView = null
        isRunning = false
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
