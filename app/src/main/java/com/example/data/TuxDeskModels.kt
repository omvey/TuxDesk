package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vnc_profiles")
data class VncProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int = 5901,
    val password: String = "",
    val viewOnly: Boolean = false,
    val preferredTrackpad: Boolean = true,
    val notes: String = "",
    val lastConnectedMs: Long = 0L,
)

@Entity(tableName = "command_snippets")
data class CommandSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val command: String,
    val category: String = "General",
)

enum class AppTab {
    Desktop,
    Terminal,
    Vnc,
    System,
}

enum class DesktopMode {
    Hub,
    LocalXfce,
    LiveVnc,
}

data class SystemTelemetry(
    val kernelVersion: String = "",
    val architecture: String = "",
    val deviceModel: String = "",
    val androidRelease: String = "",
    val cpuCores: Int = 0,
    val ramTotalMb: Long = 0,
    val ramAvailableMb: Long = 0,
    val storageTotalGb: Double = 0.0,
    val storageFreeGb: Double = 0.0,
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val ipAddresses: List<String> = emptyList(),
    val uptimeFormatted: String = "",
    val termuxInstalled: Boolean = false,
    val homeDirPath: String = "",
)

data class LinuxFileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val canRead: Boolean,
    val canWrite: Boolean,
    val isHidden: Boolean,
)

data class PortProbeResult(
    val reachable: Boolean,
    val latencyMs: Long = -1,
    val banner: String = "",
    val message: String = "",
)
