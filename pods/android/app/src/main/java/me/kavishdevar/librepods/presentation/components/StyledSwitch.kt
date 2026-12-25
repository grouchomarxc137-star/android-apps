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

package me.kavishdevar.librepods.presentation.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Native Material switch interaction/semantics, in Lovi's neutral theme.
 * Compact glossy-white thumb, green active track, soft gray idle track.
 */
@Composable
fun StyledSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val dark = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    Switch(
        checked = checked,
        enabled = enabled,
        onCheckedChange = { value ->
            if (enabled && value != checked) {
                haptics.performHapticFeedback(if (value) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onCheckedChange(value)
            }
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color(0xFFF9FFFA),
            checkedTrackColor = if (dark) Color(0xFF30C773) else Color(0xFF2DBE67),
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = if (dark) Color(0xFFF1F1F4) else Color.White,
            uncheckedTrackColor = if (dark) Color(0xFF494B53) else Color(0xFFD8DAE1),
            uncheckedBorderColor = Color.Transparent,
            disabledCheckedThumbColor = Color(0xFFB7C7B9),
            disabledCheckedTrackColor = if (dark) Color(0xFF34463B) else Color(0xFFC9DFD0),
            disabledCheckedBorderColor = Color.Transparent,
            disabledUncheckedThumbColor = if (dark) Color(0xFF8C8D95) else Color(0xFFF5F5F7),
            disabledUncheckedTrackColor = if (dark) Color(0xFF34353C) else Color(0xFFE2E3E8),
            disabledUncheckedBorderColor = Color.Transparent
        )
    )
}

@Preview
@Composable
private fun StyledSwitchPreview() {
    Box(Modifier.size(80.dp, 56.dp), contentAlignment = Alignment.Center) {
        StyledSwitch(checked = true, onCheckedChange = {})
    }
}
