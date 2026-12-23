package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LinuxEnvManager
import com.example.data.SystemTelemetry
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TuxAmber
import com.example.ui.theme.TuxCyan
import com.example.ui.theme.TuxGreen
import java.util.Locale

@Composable
fun SystemScreen(
    telemetry: SystemTelemetry,
    darkTheme: Boolean,
    fontSizeSp: Float,
    trackpadDefault: Boolean,
    onRefreshTelemetry: () -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onTrackpadDefaultChange: () -> Unit,
    onRunSysInfoInTerminal: () -> Unit,
) {
    val context = LocalContext.current
    val usedRamMb = (telemetry.ramTotalMb - telemetry.ramAvailableMb).coerceAtLeast(0)
    val ramProgress = if (telemetry.ramTotalMb > 0) usedRamMb.toFloat() / telemetry.ramTotalMb.toFloat() else 0f
    val usedStorageGb = (telemetry.storageTotalGb - telemetry.storageFreeGb).coerceAtLeast(0.0)
    val storageProgress = if (telemetry.storageTotalGb > 0) (usedStorageGb / telemetry.storageTotalGb).toFloat() else 0f

    fun copyScript(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, context.getString(R.string.script_copied), Toast.LENGTH_SHORT).show()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.system_title),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "Live Linux kernel metrics & Termux XFCE4 bridge",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onRefreshTelemetry) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Hardware Telemetry Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Host Kernel Telemetry", style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                label = if (telemetry.termuxInstalled) "TERMUX FOUND" else "NO TERMUX",
                                dotColor = if (telemetry.termuxInstalled) TuxGreen else TuxAmber,
                            )
                        }

                        TelemetryBar(
                            icon = Icons.Default.Memory,
                            label = "RAM Usage",
                            value = "$usedRamMb / ${telemetry.ramTotalMb} MB",
                            progress = ramProgress.coerceIn(0f, 1f),
                            color = TuxCyan,
                        )

                        TelemetryBar(
                            icon = Icons.Default.Storage,
                            label = "Data Storage",
                            value = String.format(Locale.ROOT, "%.1f / %.1f GB", usedStorageGb, telemetry.storageTotalGb),
                            progress = storageProgress.coerceIn(0f, 1f),
                            color = TuxGreen,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        KeyValRow("Kernel", telemetry.kernelVersion)
                        KeyValRow("Device", telemetry.deviceModel)
                        KeyValRow("ABI / Cores", "${telemetry.architecture} • ${telemetry.cpuCores} cores")
                        KeyValRow("Android", telemetry.androidRelease)
                        KeyValRow("Uptime", telemetry.uptimeFormatted)
                        KeyValRow(
                            "Battery",
                            if (telemetry.batteryPercent >= 0) "${telemetry.batteryPercent}%" + (if (telemetry.isCharging) " (charging)" else "") else "N/A",
                        )

                        if (telemetry.ipAddresses.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = TuxGreen, modifier = Modifier.size(16.dp))
                                Text(
                                    text = telemetry.ipAddresses.joinToString("  •  "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onRunSysInfoInTerminal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_sysinfo_button"),
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run sysinfo.sh in Terminal", fontSize = 12.sp)
                        }
                    }
                }
            }

            // XFCE4 Termux / PRoot-Distro Setup Scripts
            item {
                SectionHeader(title = "Full XFCE4 Setup (Termux + VNC)")
            }

            item {
                ScriptCard(
                    title = "1. Install XFCE4 + TigerVNC in Termux",
                    description = "Run inside Termux to install XFCE4 desktop, DBus, and TigerVNC server on display :1.",
                    script = LinuxEnvManager.TERMUX_INSTALL_SCRIPT,
                    onCopy = { copyScript("install-xfce", LinuxEnvManager.TERMUX_INSTALL_SCRIPT) },
                )
            }

            item {
                ScriptCard(
                    title = "2. Start XFCE4 VNC Server (:5901)",
                    description = "After setting a password with vncpasswd, start the desktop then connect in TuxDesk's VNC tab.",
                    script = LinuxEnvManager.TERMUX_START_XFCE_SCRIPT,
                    onCopy = { copyScript("start-xfce", LinuxEnvManager.TERMUX_START_XFCE_SCRIPT) },
                )
            }

            item {
                ScriptCard(
                    title = "3. Optional: Full Debian Bookworm XFCE4",
                    description = "Run inside Termux to install a complete Debian GNU/Linux rootfs with apt, XFCE4, and Firefox ESR.",
                    script = LinuxEnvManager.PROOT_DEBIAN_SCRIPT,
                    onCopy = { copyScript("proot-debian", LinuxEnvManager.PROOT_DEBIAN_SCRIPT) },
                )
            }

            // Settings
            item {
                SectionHeader(title = stringResource(R.string.settings_title))
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(stringResource(R.string.settings_dark_mode), style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(
                                checked = darkTheme,
                                onCheckedChange = onDarkThemeChange,
                                modifier = Modifier.testTag("settings_dark_mode_switch"),
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Default.Mouse, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(stringResource(R.string.settings_trackpad_mode), style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(
                                checked = trackpadDefault,
                                onCheckedChange = { onTrackpadDefaultChange() },
                                modifier = Modifier.testTag("settings_trackpad_switch"),
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column {
                            Text(
                                text = "${stringResource(R.string.settings_font_size)}: ${String.format(Locale.ROOT, "%.1f", fontSizeSp)} sp",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Slider(
                                value = fontSizeSp,
                                onValueChange = onFontSizeChange,
                                valueRange = 9f..20f,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TelemetryBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    progress: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium)
            }
            Text(value, style = MaterialTheme.typography.labelMedium, color = color)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
}

@Composable
private fun KeyValRow(key: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(key, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ScriptCard(
    title: String,
    description: String,
    script: String,
    onCopy: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0E14))
                    .border(0.5.dp, Color(0xFF243041), RoundedCornerShape(10.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp),
            ) {
                Text(
                    text = script.trimEnd(),
                    color = Color(0xFFBFE9FF),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
            }
            Button(
                onClick = onCopy,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.copy_script), fontSize = 12.sp)
            }
        }
    }
}
