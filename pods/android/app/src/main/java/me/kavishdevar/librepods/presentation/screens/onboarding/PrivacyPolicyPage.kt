package me.kavishdevar.librepods.presentation.screens.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyPolicyPage(onForward: () -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Private by design", style = MaterialTheme.typography.headlineSmall)
        Text("Lovi Pods processes AirPods Bluetooth data on this phone. Device identifiers, settings and battery data are kept locally for connection management. The app does not need an account or subscription. Software update checks and downloads connect only to the public GitHub release channel; Bluetooth data is not uploaded.")
        Text("Nearby devices access is required. Notifications keep you informed; overlay permission enables connection animations. Phone permissions are optional for supported call gestures. Lovi Pods has no root or system modification functionality.")
        Text("Based on LibrePods, copyright its contributors, GPL-3.0-or-later. Lovi Pods is an independent fork, not affiliated with Apple, Samsung or the LibrePods developers.")
        Button(onClick = onForward, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
    }
}
