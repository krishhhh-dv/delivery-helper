package com.routealert.helper

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView

class OverlayBannerService : Service() {

    private var windowManager: WindowManager? = null
    private var bannerView: View? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val autoDismissRunnable = Runnable { removeBanner() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "RouteAlert"
        val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: ""
        val colorHex = intent?.getStringExtra(EXTRA_COLOR) ?: "#1B8A5A"

        showBanner(title, subtitle, colorHex)
        return START_NOT_STICKY
    }

    private fun showBanner(title: String, subtitle: String, colorHex: String) {
        removeBanner()

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_banner, null)

        val root = view.findViewById<View>(R.id.bannerRoot)
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 28f
            setColor(
                try {
                    Color.parseColor(colorHex)
                } catch (_: Exception) {
                    Color.parseColor("#1B8A5A")
                }
            )
        }
        root.background = bg

        view.findViewById<TextView>(R.id.tvBannerTitle).text = title
        view.findViewById<TextView>(R.id.tvBannerSubtitle).text = subtitle
        view.findViewById<TextView>(R.id.btnBannerClose).setOnClickListener {
            removeBanner()
            stopSelf()
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 110
        }

        try {
            windowManager?.addView(view, params)
            bannerView = view
            mainHandler.removeCallbacks(autoDismissRunnable)
            mainHandler.postDelayed({
                removeBanner()
                stopSelf()
            }, AUTO_DISMISS_MS)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun removeBanner() {
        mainHandler.removeCallbacks(autoDismissRunnable)
        bannerView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
            bannerView = null
        }
    }

    override fun onDestroy() {
        removeBanner()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"
        private const val EXTRA_COLOR = "extra_color"
        private const val AUTO_DISMISS_MS = 6000L

        fun show(context: Context, title: String, subtitle: String, colorHex: String) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, OverlayBannerService::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_COLOR, colorHex)
            }
            context.startService(intent)
        }
    }
}
