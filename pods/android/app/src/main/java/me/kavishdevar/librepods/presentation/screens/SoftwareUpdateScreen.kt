package me.kavishdevar.librepods.presentation.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.kavishdevar.librepods.BuildConfig
import me.kavishdevar.librepods.data.updates.LoviUpdateManager
import me.kavishdevar.librepods.presentation.components.*
import me.kavishdevar.librepods.presentation.theme.DesignSystem
import me.kavishdevar.librepods.presentation.theme.LocalDesignSystem

@Composable
fun SoftwareUpdateScreen() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val state by LoviUpdateManager.state.collectAsState()
    var auto by remember { mutableStateOf(prefs.getBoolean("lovi_auto_update_check", true)) }
    val material = LocalDesignSystem.current == DesignSystem.Material
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(if (material) 4.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 52.dp))
        StyledList(title = "Installed version") {
            StyledListItem(name = "Lovi Pods", description = BuildConfig.VERSION_NAME)
        }
        Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        state.progress?.let { Text("$it%", style = MaterialTheme.typography.bodySmall) }
        StyledList {
            StyledListItem(name = "Check for updates", enabled = !state.busy,
                onClick = { LoviUpdateManager.check(context) })
            if (state.release != null) {
                StyledListItem(name = if (state.ready) "Install verified update" else "Download & install",
                    enabled = !state.busy, onClick = { LoviUpdateManager.downloadAndInstall(context) })
            }
            StyledToggle(label = "Check automatically", checked = auto,
                onCheckedChange = { auto = it; prefs.edit().putBoolean("lovi_auto_update_check", it).apply() })
        }
        Text("Automatic checks run when you open Lovi Pods, at most once per day. Updates are downloaded from the public Lovi release channel and checked against the installed signing certificate. Android may ask you to confirm installation.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .7f))
        Spacer(Modifier.height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp))
    }
}
