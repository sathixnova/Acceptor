package com.example.acceptor

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView

@SuppressLint("StaticFieldLeak")
object OrderOverlay {
    private var currentView: View? = null
    private var windowManager: WindowManager? = null
    private val handler = Handler(Looper.getMainLooper())

    fun show(
        context: Context,
        fare: Int,
        extra: Int,
        orderType: String,
        totalKm: String,
        km1: String,
        pickup: String,
        km2: String,
        drop: String
    ) {
        dismiss()

        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val view: View = LayoutInflater.from(context)
            .inflate(R.layout.overlay_order, null)

        // Badge
        view.findViewById<TextView>(R.id.overlay_badge_text).text = orderType

        // Fare
        view.findViewById<TextView>(R.id.overlay_fare_main).text = "₹$fare"

        val extraView = view.findViewById<TextView>(R.id.overlay_fare_extra)
        if (extra > 0) {
            extraView.text = " + ₹$extra"
            extraView.visibility = View.VISIBLE
        } else {
            extraView.visibility = View.GONE
        }

        // Total distance
        view.findViewById<TextView>(R.id.overlay_total_km).text = totalKm

        // Pickup
        view.findViewById<TextView>(R.id.overlay_pickup_km).text = km1
        view.findViewById<TextView>(R.id.overlay_pickup).text = pickup

        // Drop
        view.findViewById<TextView>(R.id.overlay_drop_km).text = km2
        view.findViewById<TextView>(R.id.overlay_drop).text = drop

        // Done button — force remove the specific view
        view.findViewById<View>(R.id.overlay_done).setOnClickListener {
            Log.d("ACCEPTOR", "Done button tapped")
            handler.removeCallbacksAndMessages(null)
            try {
                if (view.parent != null) {
                    wm.removeView(view)
                }
            } catch (e: Exception) {
                Log.e("ACCEPTOR", "Error removing view", e)
            }
            currentView = null
            windowManager = null
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        // Center of screen
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        try {
            wm.addView(view, params)
            currentView = view
            // NO auto-hide — popup stays until user taps Done
        } catch (e: Exception) {
            Log.e("ACCEPTOR", "Error adding view", e)
        }
    }

    fun dismiss() {
        handler.removeCallbacksAndMessages(null)
        try {
            currentView?.let { v ->
                if (v.parent != null) {
                    windowManager?.removeView(v)
                }
            }
        } catch (e: Exception) {
            Log.e("ACCEPTOR", "dismiss() error", e)
        }
        currentView = null
        windowManager = null
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }
}