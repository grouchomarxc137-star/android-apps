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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.kavishdevar.librepods.data.Battery
import me.kavishdevar.librepods.data.BatteryComponent
import me.kavishdevar.librepods.data.BatteryStatus

@Composable
fun BatteryView(batteryList: List<Battery>, budsRes: Int, caseRes: Int) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surface)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF35A66F)))
            Text("Connected", color = scheme.onSurface.copy(alpha = .7f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(90.dp),
            horizontalArrangement = Arrangement.spacedBy(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(ImageBitmap.imageResource(budsRes), "Earbuds", Modifier.weight(1f).fillMaxHeight())
            Image(ImageBitmap.imageResource(caseRes), "Charging case", Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BatteryReading("Left", batteryList.find { it.component == BatteryComponent.LEFT }, Modifier.weight(1f))
            BatteryReading("Right", batteryList.find { it.component == BatteryComponent.RIGHT }, Modifier.weight(1f))
            BatteryReading("Case", batteryList.find { it.component == BatteryComponent.CASE }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BatteryReading(label: String, data: Battery?, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val known = data != null && data.status != BatteryStatus.DISCONNECTED && data.level in 0..100
    val level = if (known) data!!.level else 0
    val charging = data?.status == BatteryStatus.CHARGING || data?.status == BatteryStatus.OPTIMIZED_CHARGING
    val fill by animateFloatAsState(level / 100f, tween(350), label = "battery")
    val color = if (known && level < 20) Color(0xFFD96A58) else Color(0xFF35A66F)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = scheme.onSurface.copy(alpha = .65f), fontSize = 13.sp)
        Text(if (known) "$level%" else "—", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(10.dp)).background(scheme.surfaceDim)) {
            Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(color))
        }
        if (charging && known) Text("Charging", color = color, fontSize = 11.sp)
    }
}
