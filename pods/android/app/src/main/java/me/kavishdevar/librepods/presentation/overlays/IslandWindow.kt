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

import android.annotation.SuppressLint
import android.content.*
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.*
import android.util.Log
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.*
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.data.*
import me.kavishdevar.librepods.services.ServiceManager

enum class IslandType { CONNECTED, TAKING_OVER, MOVED_TO_REMOTE, MOVED_TO_OTHER_DEVICE }

class IslandWindow(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val manager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var root: LinearLayout? = null
    private var percent: TextView? = null
    private var receiverRegistered = false
    private var closing = false
    private var finished = false
    private var downY = 0f
    private val autoClose = Runnable { close() }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AirPodsNotifications.BATTERY_DATA) {
                intent.overlayBatteries()?.let { updateBattery(it, null) }
            } else close()
        }
    }
    val isVisible: Boolean get() = root?.parent != null

    private fun updateBattery(batteries: List<Battery>, fallback: Int?) {
        val level = batteries.filter {
            it.component in listOf(BatteryComponent.LEFT, BatteryComponent.RIGHT) &&
                it.status != BatteryStatus.DISCONNECTED && it.level in 0..100
        }.minOfOrNull { it.level } ?: fallback
        percent?.text = level?.let { "${it}%" } ?: "—"
        percent?.setTextColor(if (level != null && level <= 15) 0xFFFFAA8A.toInt() else 0xFF86E7AA.toInt())
    }

    @SuppressLint("ClickableViewAccessibility")
    fun show(name: String, batteryPercentage: Int, context: Context,
             type: IslandType = IslandType.CONNECTED, reversed: Boolean = false,
             otherDeviceName: String? = null) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { show(name, batteryPercentage, context, type, reversed, otherDeviceName) }
            return
        }
        if (finished || root != null) return
        try {
            val pill = LinearLayout(this.context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(context.dp(10), context.dp(5), context.dp(10), context.dp(5))
                background = rounded(0xFF15161A.toInt(), context.dp(26).toFloat())
                alpha = 0f
                translationY = -context.dp(10).toFloat()
                scaleX = 0.94f
                scaleY = 0.94f
            }
            root = pill
            val buds = ImageView(this.context).apply {
                setImageResource(ServiceManager.getService()?.airpodsInstance?.model?.budsRes ?: R.drawable.airpods_4_anc_buds)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = "AirPods"
            }
            pill.addView(buds, LinearLayout.LayoutParams(context.dp(32), context.dp(34)))
            val labels = LinearLayout(this.context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(context.dp(8), 0, context.dp(5), 0)
            }
            labels.addView(context.overlayText(name, 14f, Color.WHITE, true).apply { gravity = Gravity.START })
            val status = when (type) {
                IslandType.CONNECTED -> "Connected"
                IslandType.TAKING_OVER -> "Connecting…"
                IslandType.MOVED_TO_REMOTE -> "Moved to remote"
                IslandType.MOVED_TO_OTHER_DEVICE -> otherDeviceName?.let { "Moved to $it" } ?: "Moved to another device"
            }
            labels.addView(context.overlayText(status, 11f, 0xFFADB0B9.toInt()).apply { gravity = Gravity.START })
            pill.addView(labels, LinearLayout.LayoutParams(0, -1, 1f))
            if (type == IslandType.MOVED_TO_OTHER_DEVICE && !reversed) {
                val undo = ImageButton(this.context).apply {
                    setImageResource(R.drawable.ic_undo)
                    setColorFilter(Color.WHITE)
                    contentDescription = "Undo transfer"
                    background = rounded(0xFF34363D.toInt(), context.dp(18).toFloat())
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setOnClickListener {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ServiceManager.getService()?.takeOver("reverse")
                        close()
                    }
                }
                pill.addView(undo, LinearLayout.LayoutParams(context.dp(36), context.dp(36)))
            } else {
                val number = context.overlayText("—", 13f, 0xFF86E7AA.toInt(), true).apply {
                    background = rounded(0xFF26392D.toInt(), context.dp(13).toFloat())
                }
                percent = number
                pill.addView(number, LinearLayout.LayoutParams(context.dp(49), context.dp(28)))
                updateBattery(ServiceManager.getService()?.getBattery() ?: emptyList(), batteryPercentage.takeIf { it in 1..100 })
            }
            pill.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        handler.removeCallbacks(autoClose)
                        pill.animate().cancel()
                        downY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        pill.translationY = ((event.rawY - downY) * 0.35f).coerceIn(-context.dp(12).toFloat(), context.dp(14).toFloat())
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        val delta = event.rawY - downY
                        when {
                            delta < -context.dp(24) -> close()
                            delta > context.dp(24) -> {
                                close()
                                ServiceManager.getService()?.startMainActivity()
                            }
                            else -> settle(pill)
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> { settle(pill); true }
                    else -> false
                }
            }
            val width = minOf(context.dp(228), context.resources.displayMetrics.widthPixels - context.dp(24))
            val params = WindowManager.LayoutParams(width, context.dp(52),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = context.dp(6)
            }
            manager.addView(pill, params)
            ServiceManager.getService()?.islandOpen = true
            this.context.registerOverlayReceiver(receiver)
            receiverRegistered = true
            pill.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                .setDuration(230).setInterpolator(DecelerateInterpolator()).start()
            handler.postDelayed(autoClose, 4200)
        } catch (e: Exception) {
            Log.w("IslandWindow", "Cannot show connection pill", e)
            finish()
        }
    }

    private fun settle(pill: View) {
        pill.animate().translationY(0f).scaleX(1f).scaleY(1f).alpha(1f).setDuration(160).start()
        handler.removeCallbacks(autoClose)
        handler.postDelayed(autoClose, 4200)
    }

    fun close() {
        if (Looper.myLooper() != Looper.getMainLooper()) { handler.post { close() }; return }
        if (finished || closing) return
        closing = true
        handler.removeCallbacks(autoClose)
        val pill = root
        if (pill?.parent == null) { finish(); return }
        pill.animate().cancel()
        pill.animate().alpha(0f).translationY(-context.dp(9).toFloat())
            .scaleX(0.95f).scaleY(0.95f).setDuration(170)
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
        root?.let { pill ->
            pill.animate().cancel()
            if (pill.parent != null) runCatching { manager.removeViewImmediate(pill) }
        }
        root = null
        ServiceManager.getService()?.let {
            if (it.islandWindow === this) {
                it.islandOpen = false
                it.islandWindow = null
            }
        }
    }
}
