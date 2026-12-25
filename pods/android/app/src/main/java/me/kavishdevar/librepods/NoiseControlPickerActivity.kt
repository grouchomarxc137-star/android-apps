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

package me.kavishdevar.librepods

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import me.kavishdevar.librepods.bluetooth.AACPManager.Companion.ControlCommandIdentifiers
import me.kavishdevar.librepods.bluetooth.BluetoothConnectionManager
import me.kavishdevar.librepods.data.Capability
import me.kavishdevar.librepods.data.NoiseControlMode
import me.kavishdevar.librepods.presentation.components.StyledSwitch
import me.kavishdevar.librepods.presentation.theme.LibrePodsTheme
import me.kavishdevar.librepods.services.ServiceManager

/** Native Quick Settings long-press destination, guarded by BIND_QUICK_SETTINGS_TILE. */
class NoiseControlPickerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Translucent activity with a dim layer; no overlay permission or accessibility service.
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(0.20f)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        setContent {
            LibrePodsTheme { NoiseControlPicker(onDismiss = { finish() }) }
        }
    }
}

private data class PickerState(
    val connected: Boolean = false,
    val name: String = "AirPods",
    val mode: NoiseControlMode? = null,
    val offEnabled: Boolean = true,
    val adaptiveSupported: Boolean = true,
    val conversationSupported: Boolean = true,
    val conversation: Boolean? = null,
    val earDetection: Boolean = true
)

@Composable
private fun NoiseControlPicker(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", 0) }
    var state by remember { mutableStateOf(PickerState()) }
    var message by remember { mutableStateOf<String?>(null) }
    var revealed by remember { mutableStateOf(false) }
    fun snapshot(): PickerState {
        val service = ServiceManager.getService()
        val capabilities = service?.airpodsInstance?.model?.capabilities
        val connected = service != null && BluetoothConnectionManager.aacpSocket?.isConnected == true
        val conversationValue = service?.aacpManager?.getControlCommandStatus(
            ControlCommandIdentifiers.CONVERSATION_DETECT_CONFIG
        )?.value?.firstOrNull()?.toInt()
        return PickerState(
            connected = connected,
            name = prefs.getString("name", "AirPods") ?: "AirPods",
            mode = if (connected) NoiseControlMode.entries.getOrNull((service?.getANC() ?: 0) - 1) else null,
            offEnabled = prefs.getBoolean("off_listening_mode", true),
            adaptiveSupported = capabilities == null || Capability.ADAPTIVE_AUDIO in capabilities,
            conversationSupported = capabilities == null || Capability.CONVERSATION_AWARENESS in capabilities,
            conversation = when (conversationValue) { 1 -> true; 2 -> false; else -> null },
            earDetection = prefs.getBoolean("automatic_ear_detection", true)
        )
    }
    LaunchedEffect(Unit) {
        state = snapshot()
        revealed = true
        while (true) {
            delay(300)
            state = snapshot()
        }
    }
    val dark = isSystemInDarkTheme()
    val surface = if (dark) Color(0xF522242B) else Color(0xF8FBFBFD)
    val fg = if (dark) Color(0xFFF5F5F7) else Color(0xFF1C1D22)
    val secondary = if (dark) Color(0xFFB8BAC4) else Color(0xFF696D78)
    val accent = if (dark) Color(0xFF8CB8FF) else Color(0xFF2868CA)
    val shape = RoundedCornerShape(28.dp)
    val modeInfo = listOf(
        Triple(NoiseControlMode.OFF, "Off", R.drawable.airpods),
        Triple(NoiseControlMode.TRANSPARENCY, "Transparency", R.drawable.transparency),
        Triple(NoiseControlMode.ADAPTIVE, "Adaptive", R.drawable.adaptive),
        Triple(NoiseControlMode.NOISE_CANCELLATION, "Noise Cancellation", R.drawable.noise_cancellation)
    )

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().clickable(onClickLabel = "Dismiss noise control", onClick = onDismiss))
        Box(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(visible = revealed, enter = fadeIn(tween(190)) +
                slideInVertically(tween(240)) { it / 7 }) {
                Surface(
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().border(
                        1.dp, if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.9f), shape
                    ),
                    shape = shape,
                    color = surface,
                    shadowElevation = 12.dp
                ) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(
                                Brush.linearGradient(listOf(accent.copy(alpha = 0.20f), accent.copy(alpha = 0.07f)))
                            ), contentAlignment = Alignment.Center) {
                                Icon(painterResource(R.drawable.airpods), null, tint = accent, modifier = Modifier.size(25.dp))
                            }
                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                Text("Noise Control", fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = fg)
                                Text(if (state.connected) "${state.name} · Connected" else "AirPods disconnected",
                                    fontSize = 12.sp, color = secondary, maxLines = 1)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(painterResource(R.drawable.close), contentDescription = "Close", tint = secondary,
                                    modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        for ((mode, label, icon) in modeInfo) {
                            val supported = (mode != NoiseControlMode.OFF || state.offEnabled) &&
                                (mode != NoiseControlMode.ADAPTIVE || state.adaptiveSupported)
                            val enabled = state.connected && supported
                            val selected = state.mode == mode && state.connected
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                                    .background(if (selected) accent.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable(enabled = enabled, role = Role.RadioButton, onClickLabel = "Select $label") {
                                        val service = ServiceManager.getService()
                                        if (service != null && BluetoothConnectionManager.aacpSocket?.isConnected == true &&
                                            service.aacpManager.sendControlCommand(ControlCommandIdentifiers.LISTENING_MODE.value, mode.ordinal + 1)) {
                                            onDismiss()
                                        } else message = "Could not send mode. Reconnect your AirPods."
                                    }.padding(horizontal = 12.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(painterResource(icon), null, tint = if (selected) accent else secondary.copy(alpha = if (enabled) 1f else .45f),
                                    modifier = Modifier.size(23.dp))
                                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                                    Text(label, color = fg.copy(alpha = if (enabled) 1f else .48f), fontSize = 15.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                    if (!supported) Text(if (mode == NoiseControlMode.OFF) "Disabled in AirPods settings" else "Not supported",
                                        color = secondary, fontSize = 11.sp)
                                }
                                if (selected) Text("✓", color = accent, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = secondary.copy(alpha = .16f))
                        if (state.conversationSupported) {
                            Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Conversation Awareness", color = fg, fontSize = 14.sp)
                                    if (state.conversation == null && state.connected)
                                        Text("State not reported", color = secondary, fontSize = 11.sp)
                                }
                                StyledSwitch(checked = state.conversation == true, enabled = state.connected,
                                    onCheckedChange = { enabled ->
                                        val service = ServiceManager.getService()
                                        if (service != null && BluetoothConnectionManager.aacpSocket?.isConnected == true &&
                                            service.aacpManager.sendControlCommand(ControlCommandIdentifiers.CONVERSATION_DETECT_CONFIG.value, enabled)) {
                                            state = snapshot()
                                        } else message = "Could not update Conversation Awareness."
                                    })
                            }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Ear Detection", color = fg, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            StyledSwitch(checked = state.earDetection, enabled = state.connected,
                                onCheckedChange = { enabled ->
                                    val service = ServiceManager.getService()
                                    if (service != null && BluetoothConnectionManager.aacpSocket?.isConnected == true &&
                                        service.aacpManager.sendControlCommand(ControlCommandIdentifiers.EAR_DETECTION_CONFIG.value, enabled)) {
                                        service.setEarDetection(enabled)
                                        state = snapshot()
                                    } else message = "Could not update Ear Detection."
                                })
                        }
                        message?.let { Text(it, color = if (dark) Color(0xFFFFB4AB) else Color(0xFFB3261E), fontSize = 12.sp) }
                        if (!state.connected) Text("Connect your AirPods to change listening modes.", color = secondary, fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}
