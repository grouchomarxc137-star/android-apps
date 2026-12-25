package me.kavishdevar.librepods.presentation.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.kavishdevar.librepods.BuildConfig
import me.kavishdevar.librepods.data.updates.LoviUpdateManager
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
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Installed version", style = MaterialTheme.typography.labelMedium)
            Text("Lovi Pods ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
        }

        Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        state.progress?.let { percent ->
            LinearProgressIndicator(
                progress = { percent.coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth()
            )
            Text("$percent%", style = MaterialTheme.typography.bodySmall)
        }

        // Render reactive actions directly, not through the custom StyledList registration scope.
        // This keeps the button visible as soon as the StateFlow reports a release.
        if (state.release != null) {
            Button(
                onClick = { LoviUpdateManager.downloadAndInstall(context) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (state.ready) "Install verified update" else "Download & install")
            }
        }
        OutlinedButton(
            onClick = { LoviUpdateManager.check(context) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Check for updates")
        }
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Check automatically", modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = auto,
                onCheckedChange = {
                    auto = it
                    prefs.edit().putBoolean("lovi_auto_update_check", it).apply()
                }
            )
        }
        Text("Automatic checks run when you open Lovi Pods, at most once per day. Updates are verified before Android asks you to confirm installation.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .7f))
        Spacer(Modifier.height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp))
    }
}

/**
 * A single foreground prompt, shared by automatic checks and manual checks.
 * Dismissing it never prevents a later installation from Software update.
 */
@Composable
fun LoviUpdatePrompt() {
    val context = LocalContext.current
    val state by LoviUpdateManager.state.collectAsState()
    var dismissedCode by rememberSaveable { mutableStateOf(-1L) }
    val release = state.release ?: return
    if (release.code == dismissedCode || state.ready) return

    AlertDialog(
        onDismissRequest = { dismissedCode = release.code },
        title = { Text("Lovi Pods update available") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Version ${release.name}")
                Text(state.message, style = MaterialTheme.typography.bodyMedium)
                state.progress?.let { percent ->
                    LinearProgressIndicator(
                        progress = { percent.coerceIn(0, 100) / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("$percent%", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !state.busy,
                onClick = { LoviUpdateManager.downloadAndInstall(context) }
            ) {
                Text(if (state.busy) "Downloading…" else "Download & install")
            }
        },
        dismissButton = {
            TextButton(onClick = { dismissedCode = release.code }) {
                Text(if (state.busy) "Hide" else "Later")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}
