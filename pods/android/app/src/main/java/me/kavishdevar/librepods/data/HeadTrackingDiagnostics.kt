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

package me.kavishdevar.librepods.data

data class HeadTrackingDiagnostics(
    val connected: Boolean = false,
    val active: Boolean = false,
    val protocol: String = "Not started",
    val requestSent: Boolean = false,
    val triedAlternate: Boolean = false,
    val triedStandard: Boolean = false,
    val packets: Int = 0,
    val usable: Int = 0,
    val short: Int = 0,
    val rejected: Int = 0,
    val changing: Int = 0,
    val lastLength: Int = 0,
    val horizontal: Int? = null,
    val vertical: Int? = null,
    val result: String = "Not tested",
    val phonePermission: Boolean = false
) {
    fun summary(): String = when {
        !connected -> "AirPods control connection unavailable"
        !requestSent -> "Motion start request not sent"
        usable > 0 && changing > 0 -> "Motion data is arriving"
        usable > 0 -> "Motion samples arriving; move your head"
        triedAlternate && triedStandard && packets == 0 -> "Neither command has received motion data yet"
        packets > 0 && usable == 0 -> "Received replies, but no usable motion samples"
        else -> "Waiting for motion data"
    }

    fun report(): String = """
        Lovi Pods motion diagnostic
        Control connection: ${if (connected) "Connected" else "Disconnected"}
        Stream: ${if (active) "Active" else "Stopped"}
        Request: $protocol (sent: $requestSent)
        Commands tried: alternate=$triedAlternate, standard=$triedStandard
        Packets: $packets, usable: $usable, short: $short, rejected: $rejected, changing: $changing
        Last length: $lastLength; horizontal: ${horizontal ?: "—"}; vertical: ${vertical ?: "—"}
        Gesture: $result
        Phone permission: $phonePermission
    """.trimIndent()
}
