package me.kavishdevar.librepods.presentation.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun TroubleshootingScreen() {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 96.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Connection help", style = MaterialTheme.typography.headlineMedium)
        Text("Android SDK ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}")
        Text("Lovi Pods uses the native Bluetooth stack. On Samsung, Android 17 or newer is required for the supported root-free connection path.")
        Text("1. Pair the AirPods in Bluetooth settings.\n\n2. Close LibrePods if installed, so only one app controls the earbuds.\n\n3. Open the case and return to Lovi Pods.\n\n4. Allow Nearby devices and notifications. Allow display over other apps only if you want connection animations.\n\n5. If Samsung stops Lovi Pods in the background, set its battery usage to Unrestricted and add it to Never auto sleeping apps.")
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }) { Text("Bluetooth settings") }
        OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName))) }) { Text("App settings") }
        Text("No root, Xposed, ADB or system changes are used.", color = MaterialTheme.colorScheme.primary)
    }
}
