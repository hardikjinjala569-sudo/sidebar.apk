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
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hardik.edgepanel.InstalledApps
import com.hardik.edgepanel.Notifications
import com.hardik.edgepanel.Prefs
import com.hardik.edgepanel.R
import com.hardik.edgepanel.SidebarSettingsActivity
import com.hardik.edgepanel.ui.AppRowAdapter
import kotlin.math.abs

/**
 * Draws the screen edge handle and the app panel that slides out of it.
 */
class SidebarService : Service() {

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private lateinit var windowManager: WindowManager
    private var handleView: View? = null
    private var panelView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var rowAdapter: AppRowAdapter? = null
    private var emptyView: TextView? = null
    private var panelOpen = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        if (handleView == null) addHandle()
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = Notifications.build(
            this,
            Notifications.ID_SIDEBAR,
            getString(R.string.notif_sidebar_title),
            getString(R.string.notif_sidebar_text)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                Notifications.ID_SIDEBAR,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(Notifications.ID_SIDEBAR, notification)
        }
    }

    private fun addHandle() {
        val side = Prefs.sidebarSide(this)
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_sidebar_handle, null)
        val params = WindowManager.LayoutParams(
            dp(20),
            dp(120),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or if (side == Prefs.SIDE_LEFT) Gravity.START else Gravity.END
        params.y = dp(300)

        var startRawY = 0f
        var startY = 0
        var dragged = false
        view.setOnTouchListener { touched, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startRawY = event.rawY
                    startY = params.y
                    dragged = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val delta = (event.rawY - startRawY).toInt()
                    if (abs(delta) > dp(8)) dragged = true
                    params.y = (startY + delta).coerceAtLeast(0)
                    runCatching { windowManager.updateViewLayout(touched, params) }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!dragged) togglePanel()
                    true
                }

                else -> false
            }
        }

        if (runCatching { windowManager.addView(view, params) }.isSuccess) {
            handleView = view
        }
    }

    private fun buildPanel() {
        val side = Prefs.sidebarSide(this)
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_sidebar, null)
        val width = minOf(dp(300), (resources.displayMetrics.widthPixels * 0.84f).toInt())
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or if (side == Prefs.SIDE_LEFT) Gravity.START else Gravity.END

        emptyView = view.findViewById(R.id.tvPanelEmpty)
        val list = view.findViewById<RecyclerView>(R.id.rvPanelApps)
        list.layoutManager = LinearLayoutManager(this)
        val adapter = AppRowAdapter { pkg ->
            InstalledApps.launch(this, pkg)
            closePanel()
        }
        list.adapter = adapter
        rowAdapter = adapter

        view.findViewById<View>(R.id.btnPanelClose).setOnClickListener { closePanel() }
        view.findViewById<View>(R.id.btnPanelEdit).setOnClickListener {
            closePanel()
            val intent = Intent(this, SidebarSettingsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { startActivity(intent) }
        }

        panelView = view
        panelParams = params
    }

    private fun refreshApps() {
        val chosen = Prefs.sidebarApps(this)
        val apps = InstalledApps.load(this).filter { it.pkg in chosen }
        rowAdapter?.submit(apps)
        emptyView?.visibility = if (apps.isEmpty()) View.VISIBLE else View.GONE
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
        handleView?.let { view ->
            if (view.parent != null) runCatching { windowManager.removeView(view) }
        }
        handleView = null
        panelView = null
        isRunning = false
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
