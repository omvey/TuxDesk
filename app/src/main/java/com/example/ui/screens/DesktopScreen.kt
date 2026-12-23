package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SystemTelemetry
import com.example.data.VncProfileEntity
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TuxAmber
import com.example.ui.theme.TuxCyan
import com.example.ui.theme.TuxGreen
import java.util.Locale

@Composable
fun DesktopHubScreen(
    telemetry: SystemTelemetry,
    vncProfiles: List<VncProfileEntity>,
    onLaunchLocalXfce: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenVncTab: () -> Unit,
    onConnectVnc: (VncProfileEntity) -> Unit,
    onOpenSystemTab: () -> Unit,
) {
    val usedRamMb = (telemetry.ramTotalMb - telemetry.ramAvailableMb).coerceAtLeast(0)
    val ramText = if (telemetry.ramTotalMb > 0) "${usedRamMb / 1024.0 > 0} " else ""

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Workstation Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            0.75.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            RoundedCornerShape(20.dp),
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_workstation_banner_1797992499501),
                        contentDescription = stringResource(R.string.cd_workstation_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEB0B0F14),
                                        Color(0xC00B0F14),
                                        Color(0x400B0F14),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                label = "SHELL READY",
                                dotColor = TuxGreen,
                            )
                            Text(
                                text = telemetry.architecture.ifBlank { "arm64" },
                                color = Color(0xFFB8C7D9),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.desktop_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFF0F6FC),
                            )
                            Text(
                                text = "Run local XFCE4 desktop, real /system/bin/sh terminal, or connect to Termux/Linux via RFB 3.8 VNC.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB0C0D2),
                                maxLines = 2,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onLaunchLocalXfce,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TuxCyan,
                                    contentColor = Color(0xFF001E2E),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("launch_xfce_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Launch XFCE4", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenVncTab,
                                modifier = Modifier.testTag("hero_vnc_button"),
                            ) {
                                Icon(Icons.Default.DesktopWindows, contentDescription = null, tint = Color(0xFFE6EDF3), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("VNC", color = Color(0xFFE6EDF3), fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Live Kernel & Hardware Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryTile(
                        icon = Icons.Default.Memory,
                        label = "RAM Free",
                        value = if (telemetry.ramTotalMb > 0) {
                            String.format(Locale.ROOT, "%.1f GB", telemetry.ramAvailableMb / 1024.0)
                        } else "—",
                        accent = TuxCyan,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryTile(
                        icon = Icons.Default.Storage,
                        label = "Disk Free",
                        value = if (telemetry.storageTotalGb > 0) {
                            String.format(Locale.ROOT, "%.1f GB", telemetry.storageFreeGb)
                        } else "—",
                        accent = TuxGreen,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryTile(
                        icon = Icons.Default.Computer,
                        label = "Termux",
                        value = if (telemetry.termuxInstalled) "Found" else "Setup",
                        accent = if (telemetry.termuxInstalled) TuxGreen else TuxAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Quick Actions
            item {
                SectionHeader(title = "Workstation Modules")
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionCard(
                        icon = Icons.Default.Terminal,
                        title = "Terminal",
                        subtitle = "Real /system/bin/sh\nMulti-tab ANSI",
                        accent = TuxGreen,
                        onClick = onOpenTerminal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_terminal_card"),
                    )
                    QuickActionCard(
                        icon = Icons.Default.Tune,
                        title = "XFCE Setup",
                        subtitle = "Termux & Debian\nPRoot scripts",
                        accent = TuxAmber,
                        onClick = onOpenSystemTab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_setup_card"),
                    )
                }
            }

            // Quick VNC Connections
            item {
                SectionHeader(
                    title = "VNC Desktop Targets",
                    subtitle = "RFB 3.8",
                )
            }

            if (vncProfiles.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("No saved VNC hosts yet", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Open the VNC tab to add localhost Termux XFCE (127.0.0.1:5901) or any remote Linux PC.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(vncProfiles.take(3), key = { it.id }) { profile ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .clickable { onConnectVnc(profile) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DesktopWindows,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${profile.host}:${profile.port}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Button(
                                onClick = { onConnectVnc(profile) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text("Connect", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun TelemetryTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
        )
    }
}
