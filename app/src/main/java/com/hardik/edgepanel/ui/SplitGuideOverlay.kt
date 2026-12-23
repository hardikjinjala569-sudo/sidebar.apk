package com.hardik.edgepanel.ui

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import com.hardik.edgepanel.PermissionHelper
import com.hardik.edgepanel.R

/**
 * Shows the last steps of a split as an overlay window, because the activity that
 * started the split is already behind the first app and a dialog there is never seen.
 */
object SplitGuideOverlay {

    private const val AUTO_HIDE_MS = 15_000L

    private val handler = Handler(Looper.getMainLooper())
    private var view: View? = null
    private var windowManager: WindowManager? = null

    private val hide = Runnable { dismiss() }

    fun show(
        context: Context,
        title: String,
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        if (!PermissionHelper.hasOverlay(context)) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            return
        }
        dismiss()
        val manager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val root = LayoutInflater.from(context).inflate(R.layout.overlay_split_guide, null)
        val metrics = context.resources.displayMetrics
        val density = metrics.density
        val width = minOf((320 * density).toInt(), (metrics.widthPixels * 0.92f).toInt())
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        params.y = (72 * density).toInt()

        root.findViewById<TextView>(R.id.tvGuideTitle).text = title
        root.findViewById<TextView>(R.id.tvGuideMessage).text = message
        root.findViewById<View>(R.id.btnGuideClose).setOnClickListener { dismiss() }
        val action = root.findViewById<TextView>(R.id.btnGuideAction)
        if (actionLabel != null && onAction != null) {
            action.text = actionLabel
            action.visibility = View.VISIBLE
            action.setOnClickListener {
                runCatching { onAction() }
                dismiss()
            }
        } else {
            action.visibility = View.GONE
        }

        if (runCatching { manager.addView(root, params) }.isSuccess) {
            view = root
            windowManager = manager
            handler.removeCallbacks(hide)
            handler.postDelayed(hide, AUTO_HIDE_MS)
        }
    }

    fun dismiss() {
        handler.removeCallbacks(hide)
        val current = view ?: return
        if (current.parent != null) runCatching { windowManager?.removeView(current) }
        view = null
        windowManager = null
    }
}
