package com.example.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

/**
 * System-level floating activation bar and expandable dock displayed over other apps
 * using SYSTEM_ALERT_WINDOW (explicitly requested by user and opt-in from Settings/Shade).
 */
class OverlayDockService : Service() {

    private var windowManager: WindowManager? = null
    private var rootContainer: LinearLayout? = null
    private var expanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        if (!canDrawOverlays(this)) {
            stopSelf()
            return
        }
        isRunning = true
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        renderOverlayView()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        removeOverlayView()
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        val channelId = "jiskii_overlay_dock"
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "jiskii Floating Dock",
                NotificationManager.IMPORTANCE_LOW,
            )
            nm.createNotificationChannel(channel)
        }
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayDockService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notif: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("jiskii Activation Bar active")
            .setContentText("Tap or hover bottom bar over any app to open dock")
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1042, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1042, notif)
        }
    }

    private fun renderOverlayView() {
        removeOverlayView()
        val wm = windowManager ?: return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(10)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setOnHoverListener { _, event ->
                if (event.action == MotionEvent.ACTION_HOVER_ENTER && !expanded) {
                    expanded = true
                    renderOverlayView()
                }
                false
            }
        }

        if (!expanded) {
            container.setOnClickListener {
                expanded = true
                renderOverlayView()
            }
            val pill = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(6).toFloat()
                    setColor(Color.parseColor("#D900D2FF"))
                    setStroke(dp(1), Color.parseColor("#88FFFFFF"))
                }
                layoutParams = LinearLayout.LayoutParams(dp(128), dp(7)).apply {
                    setMargins(dp(24), dp(14), dp(24), dp(6))
                }
                isClickable = false
            }
            container.addView(pill)
        } else {
            container.setOnClickListener(null)
            container.isClickable = false
            container.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#E60B1322"))
                setStroke(dp(1), Color.parseColor("#6600D2FF"))
            }
            container.setPadding(dp(10), dp(6), dp(10), dp(6))

            container.addView(makeDockAction("Home") { launchJiskiiAction(EXTRA_OPEN_HOME) })
            container.addView(makeDockAction("Term") { launchJiskiiAction(EXTRA_OPEN_TERMINAL) })
            container.addView(makeDockAction("NetLab") { launchJiskiiAction(EXTRA_OPEN_NETLAB) })
            container.addView(makeDockAction("Split") { launchJiskiiAction(EXTRA_OPEN_SPLIT_PICKER) })

            // Up to 2 real installed phone app shortcuts
            val topApps = SystemBridge(this).queryInstalledLaunchableApps().take(2)
            topApps.forEach { entry ->
                val pkg = entry.packageName ?: return@forEach
                val iconView = ImageView(this).apply {
                    setImageDrawable(runCatching { packageManager.getApplicationIcon(pkg) }.getOrNull())
                    layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                        setMargins(dp(5), dp(2), dp(5), dp(2))
                    }
                    setOnClickListener {
                        runCatching {
                            val launch = packageManager.getLaunchIntentForPackage(pkg)?.apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            if (launch != null) startActivity(launch)
                        }
                        expanded = false
                        renderOverlayView()
                    }
                }
                container.addView(iconView)
            }

            container.addView(makeDockAction("Hide") {
                expanded = false
                renderOverlayView()
            })
        }

        rootContainer = container
        runCatching { wm.addView(container, params) }
    }

    private fun makeDockAction(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#2A00D2FF"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { setMargins(dp(3), dp(0), dp(3), dp(0)) }
            setOnClickListener { onClick() }
        }
    }

    private fun launchJiskiiAction(actionExtra: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_OVERLAY_CMD, actionExtra)
        }
        startActivity(intent)
        expanded = false
        renderOverlayView()
    }

    private fun removeOverlayView() {
        rootContainer?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        rootContainer = null
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    companion object {
        const val ACTION_STOP = "com.hunrutech.jiskii.OVERLAY_STOP"
        const val EXTRA_OVERLAY_CMD = "extra_overlay_cmd"
        const val EXTRA_OPEN_HOME = "home"
        const val EXTRA_OPEN_TERMINAL = "terminal"
        const val EXTRA_OPEN_NETLAB = "netlab"
        const val EXTRA_OPEN_SPLIT_PICKER = "split_picker"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

        fun start(context: Context): Boolean {
            if (!canDrawOverlays(context)) return false
            val intent = Intent(context, OverlayDockService::class.java)
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayDockService::class.java))
        }
    }
}
