/*
    LibrePods - AirPods liberated from Apple’s ecosystem
    Copyright (C) 2025 LibrePods contributors

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/


package me.kavishdevar.librepods.presentation.overlays

import android.content.*
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.*
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.data.*
import me.kavishdevar.librepods.services.ServiceManager

internal fun Context.dp(n: Int) = (n * resources.displayMetrics.density + 0.5f).toInt()
internal fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = radius
}
internal fun Context.overlayText(value: String, size: Float, color: Int, medium: Boolean = false) =
    TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        includeFontPadding = false
        gravity = Gravity.CENTER
        typeface = Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }

@Suppress("DEPRECATION")
internal fun Intent.overlayBatteries(): List<Battery>? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        getParcelableArrayListExtra("data", Battery::class.java)
    else getParcelableArrayListExtra<Battery>("data")

@Suppress("UnspecifiedRegisterReceiverFlag")
internal fun Context.registerOverlayReceiver(receiver: BroadcastReceiver) {
    val filter = IntentFilter(AirPodsNotifications.BATTERY_DATA).apply {
        addAction(AirPodsNotifications.AIRPODS_DISCONNECTED)
        addAction(AirPodsNotifications.DISCONNECT_RECEIVERS)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    else registerReceiver(receiver, filter)
}

/** A single short-lived, non-modal window. No video surface or fullscreen flags. */
class PopupWindow(
    private val context: Context,
    private val onCloseCallback: () -> Unit = {}
) {
    private val handler = Handler(Looper.getMainLooper())
    private val manager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: LinearLayout? = null
    private var receiverRegistered = false
    private var closing = false
    private var finished = false
    private val cells = mutableMapOf<Int, TextView>()
    private val autoClose = Runnable { close() }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AirPodsNotifications.BATTERY_DATA) {
                intent.overlayBatteries()?.let(::update)
            } else close()
        }
    }

    val isVisible: Boolean get() = view?.parent != null

    fun open(name: String = "AirPods", batteryNotification: AirPodsNotifications.BatteryNotification) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { open(name, batteryNotification) }
            return
        }
        if (finished || view != null) return
        try {
            val foreground = context.getColor(R.color.popup_text)
            val secondary = if (foreground == Color.WHITE) 0xFFB4B5BD.toInt() else 0xFF64666E.toInt()
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(context.dp(16), context.dp(10), context.dp(16), context.dp(17))
                background = rounded(context.getColor(R.color.popup_background), context.dp(24).toFloat())
                elevation = context.dp(6).toFloat()
                alpha = 0f
                translationY = context.dp(24).toFloat()
                scaleX = 0.97f
                scaleY = 0.97f
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_OUTSIDE) { close(); true } else false
                }
            }
            view = root
            val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
            val title = context.overlayText(name, 19f, foreground, true).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL }
            header.addView(title, LinearLayout.LayoutParams(0, context.dp(44), 1f))
            val closeButton = ImageButton(context).apply {
                setImageResource(R.drawable.close)
                setColorFilter(secondary)
                contentDescription = "Close battery popup"
                background = rounded(context.getColor(R.color.lovi_control_bg), context.dp(18).toFloat())
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setOnClickListener { close() }
                setPadding(context.dp(10), context.dp(10), context.dp(10), context.dp(10))
            }
            header.addView(closeButton, LinearLayout.LayoutParams(context.dp(36), context.dp(36)))
            root.addView(header)
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            val model = ServiceManager.getService()?.airpodsInstance?.model
            val items = listOf(
                Triple(BatteryComponent.LEFT, "Left", model?.leftBudsRes ?: R.drawable.airpods_4_anc_left),
                Triple(BatteryComponent.RIGHT, "Right", model?.rightBudsRes ?: R.drawable.airpods_4_anc_right),
                Triple(BatteryComponent.CASE, "Case", model?.caseRes ?: R.drawable.airpods_4_anc_case)
            )
            for ((component, label, art) in items) {
                val column = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(context.dp(2), context.dp(3), context.dp(2), 0)
                }
                val icon = ImageView(context).apply {
                    setImageResource(art)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = label
                }
                column.addView(icon, LinearLayout.LayoutParams(context.dp(70), context.dp(64)))
                val percent = context.overlayText("—", 20f, foreground, true)
                cells[component] = percent
                column.addView(percent, LinearLayout.LayoutParams(-1, context.dp(28)))
                column.addView(context.overlayText(label, 12f, secondary), LinearLayout.LayoutParams(-1, context.dp(18)))
                row.addView(column, LinearLayout.LayoutParams(0, -2, 1f))
            }
            root.addView(row, LinearLayout.LayoutParams(-1, -2))
            updateBatteryStatus(batteryNotification)
            val width = minOf(context.dp(320), context.resources.displayMetrics.widthPixels - context.dp(28))
            val params = WindowManager.LayoutParams(width, -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = context.dp(12)
            }
            manager.addView(root, params)
            context.registerOverlayReceiver(receiver)
            receiverRegistered = true
            root.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                .setDuration(260).setInterpolator(DecelerateInterpolator()).start()
            handler.postDelayed(autoClose, 8500)
        } catch (e: Exception) {
            Log.w("PopupWindow", "Cannot show battery popup", e)
            finish()
        }
    }

    private fun update(batteries: List<Battery>) {
        cells.forEach { (component, text) ->
            val battery = batteries.firstOrNull { it.component == component && it.status != BatteryStatus.DISCONNECTED && it.level in 0..100 }
            text.text = battery?.let { "${it.level}%" } ?: "—"
        }
    }

    fun updateBatteryStatus(batteryNotification: AirPodsNotifications.BatteryNotification) {
        update(batteryNotification.getBattery())
    }

    fun close() {
        if (Looper.myLooper() != Looper.getMainLooper()) { handler.post { close() }; return }
        if (finished || closing) return
        closing = true
        handler.removeCallbacks(autoClose)
        val root = view
        if (root?.parent == null) { finish(); return }
        root.animate().cancel()
        root.animate().alpha(0f).translationY(context.dp(20).toFloat())
            .scaleX(0.98f).scaleY(0.98f).setDuration(180)
            .withEndAction { finish() }.start()
        handler.postDelayed({ finish() }, 350)
    }

    fun forceClose() {
        if (Looper.myLooper() == Looper.getMainLooper()) finish() else handler.post { finish() }
    }

    private fun finish() {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(receiver) }
            receiverRegistered = false
        }
        view?.let { root ->
            root.animate().cancel()
            if (root.parent != null) runCatching { manager.removeViewImmediate(root) }
        }
        view = null
        onCloseCallback()
    }
}
