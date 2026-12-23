package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PortProbeResult
import com.example.data.VncProfileEntity
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TuxAmber
import com.example.ui.theme.TuxCyan
import com.example.ui.theme.TuxGreen
import com.example.ui.theme.TuxRed
import com.example.ui.theme.TuxTextPrimaryDark
import com.example.ui.theme.TuxTextSecondaryDark
import com.example.vnc.RfbClient
import com.example.vnc.VncConnectionState
import com.example.vnc.VncKeysyms
import kotlin.math.roundToInt

@Composable
fun VncManagerScreen(
    profiles: List<VncProfileEntity>,
    probeResults: Map<Long, PortProbeResult>,
    vncState: VncConnectionState,
    onConnect: (VncProfileEntity) -> Unit,
    onProbe: (VncProfileEntity) -> Unit,
    onSaveProfile: (VncProfileEntity) -> Unit,
    onDeleteProfile: (VncProfileEntity) -> Unit,
    onLaunchLocalXfce: () -> Unit,
    onOpenSetupGuide: () -> Unit,
) {
    var editingProfile by remember { mutableStateOf<VncProfileEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.vnc_title),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "Real TCP RFB client for Termux XFCE4, PRoot, or Linux PC",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusPill(
                        label = when (vncState) {
                            is VncConnectionState.Connected -> "LIVE"
                            is VncConnectionState.Connecting -> "SYNC"
                            else -> "IDLE"
                        },
                        dotColor = when (vncState) {
                            is VncConnectionState.Connected -> TuxGreen
                            is VncConnectionState.Connecting -> TuxAmber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Need an instant desktop?",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Use Local XFCE4 without running an external VNC server, or view the Termux setup script.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = onOpenSetupGuide) {
                            Text("Guide", fontSize = 12.sp)
                        }
                        Button(
                            onClick = onLaunchLocalXfce,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text("Local", fontSize = 12.sp)
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Saved VNC Hosts")
            }

            items(profiles, key = { it.id }) { profile ->
                val probe = probeResults[profile.id]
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${profile.host}:${profile.port} • ${if (profile.password.isEmpty()) "No password" else "DES auth"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                editingProfile = profile
                                showDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_profile),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = { onDeleteProfile(profile) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_profile),
                                    tint = TuxRed.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        if (profile.notes.isNotBlank()) {
                            Text(
                                text = profile.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (probe != null) {
                            StatusPill(
                                label = probe.message,
                                dotColor = if (probe.reachable) TuxGreen else TuxAmber,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onProbe(profile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vnc_probe_${profile.id}"),
                            ) {
                                Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.vnc_probe), fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onConnect(profile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vnc_connect_${profile.id}"),
                            ) {
                                Text(stringResource(R.string.vnc_connect), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingProfile = null
                showDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("vnc_add_host_fab"),
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.vnc_add_host))
        }
    }

    if (showDialog) {
        VncProfileDialog(
            initial = editingProfile,
            onDismiss = { showDialog = false },
            onSave = {
                onSaveProfile(it)
                showDialog = false
            },
        )
    }
}

@Composable
private fun VncProfileDialog(
    initial: VncProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (VncProfileEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var host by remember { mutableStateOf(initial?.host ?: "127.0.0.1") }
    var portStr by remember { mutableStateOf((initial?.port ?: 5901).toString()) }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var trackpad by remember { mutableStateOf(initial?.preferredTrackpad ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add VNC Host" else "Edit VNC Host") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.vnc_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text(stringResource(R.string.vnc_host_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = portStr,
                    onValueChange = { portStr = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.vnc_port_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.vnc_password_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Trackpad pointer mode", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = trackpad, onCheckedChange = { trackpad = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val port = portStr.toIntOrNull()?.coerceIn(1, 65535) ?: 5901
                    onSave(
                        VncProfileEntity(
                            id = initial?.id ?: 0L,
                            name = name.ifBlank { "$host:$port" },
                            host = host.trim().ifBlank { "127.0.0.1" },
                            port = port,
                            password = password,
                            preferredTrackpad = trackpad,
                            notes = notes.trim(),
                            lastConnectedMs = initial?.lastConnectedMs ?: 0L,
                        )
                    )
                },
                modifier = Modifier.testTag("vnc_save_dialog_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun LiveVncViewerScreen(
    rfbClient: RfbClient,
    state: VncConnectionState,
    trackpadMode: Boolean,
    onToggleTrackpad: () -> Unit,
    onDisconnect: () -> Unit,
    onSwitchToLocalXfce: () -> Unit,
    onRetryConnect: () -> Unit,
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var cursorPos by remember { mutableStateOf(Offset(400f, 300f)) }
    var showKeyBar by remember { mutableStateOf(true) }
    var textInput by remember { mutableStateOf("") }
    var showTextSender by remember { mutableStateOf(false) }

    BackHandler {
        onDisconnect()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070A))
            .imePadding()
    ) {
        // Compact Top Overlay Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xE6101620))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onDisconnect,
                modifier = Modifier.testTag("vnc_live_exit_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = stringResource(R.string.cd_exit_fullscreen),
                    tint = TuxTextPrimaryDark,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (state) {
                        is VncConnectionState.Connected -> state.desktopName
                        is VncConnectionState.Connecting -> "Connecting ${state.host}:${state.port}"
                        is VncConnectionState.Error -> "Connection Failed"
                        else -> "Disconnected"
                    },
                    color = TuxTextPrimaryDark,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state is VncConnectionState.Connected) {
                    Text(
                        text = "${state.width}x${state.height} • ${state.bytesReceivedKb} KB • ${state.serverVersion}",
                        color = TuxGreen,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                    )
                }
            }
            IconButton(onClick = onToggleTrackpad) {
                Icon(
                    imageVector = if (trackpadMode) Icons.Default.Mouse else Icons.Default.TouchApp,
                    contentDescription = stringResource(R.string.cd_toggle_pointer_mode),
                    tint = TuxCyan,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(onClick = {
                zoom = 1f
                panOffset = Offset.Zero
                rfbClient.requestFullRefresh()
            }) {
                Icon(
                    imageVector = Icons.Default.CenterFocusWeak,
                    contentDescription = "Reset zoom & refresh",
                    tint = TuxTextSecondaryDark,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(onClick = { showKeyBar = !showKeyBar }) {
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = stringResource(R.string.cd_toggle_keyboard),
                    tint = if (showKeyBar) TuxCyan else TuxTextSecondaryDark,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // Main Framebuffer Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                is VncConnectionState.Connecting -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = TuxCyan)
                        Text(state.stage, color = TuxTextPrimaryDark, fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp)
                        Text("${state.host}:${state.port}", color = TuxTextSecondaryDark, fontSize = 11.sp)
                    }
                }
                is VncConnectionState.Error -> {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DesktopWindows,
                            contentDescription = null,
                            tint = TuxRed,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Could not connect to ${state.host}:${state.port}",
                            color = TuxTextPrimaryDark,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = state.message,
                            color = TuxTextSecondaryDark,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Make sure TigerVNC / XFCE4 is running inside Termux or PRoot-Distro (sh start-xfce.sh), or switch to Local XFCE4 mode right now.",
                            color = TuxTextSecondaryDark,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onRetryConnect) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retry", fontSize = 12.sp)
                            }
                            Button(onClick = onSwitchToLocalXfce) {
                                Text("Open Local XFCE4", fontSize = 12.sp)
                            }
                        }
                    }
                }
                is VncConnectionState.Connected -> {
                    val bmp = rfbClient.framebuffer
                    val frameTick = state.frameVersion
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(state.width, state.height) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                    if (zoom > 1.01f) {
                                        panOffset += pan
                                    } else {
                                        panOffset = Offset.Zero
                                    }
                                }
                            }
                            .pointerInput(trackpadMode, state.width, state.height) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        if (trackpadMode) {
                                            rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 1)
                                            rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 0)
                                        } else {
                                            val sx = (tapOffset.x / w) * state.width
                                            val sy = (tapOffset.y / h) * state.height
                                            cursorPos = Offset(sx, sy)
                                            rfbClient.sendPointer(sx.roundToInt(), sy.roundToInt(), 1)
                                            rfbClient.sendPointer(sx.roundToInt(), sy.roundToInt(), 0)
                                        }
                                    },
                                    onLongPress = {
                                        rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 4)
                                        rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 0)
                                    }
                                )
                            }
                            .pointerInput(trackpadMode, state.width, state.height) {
                                if (trackpadMode) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        cursorPos = Offset(
                                            (cursorPos.x + dragAmount.x * 1.4f).coerceIn(0f, state.width.toFloat()),
                                            (cursorPos.y + dragAmount.y * 1.4f).coerceIn(0f, state.height.toFloat()),
                                        )
                                        rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 0)
                                    }
                                }
                            }
                    ) {
                        // Touch frameTick so Compose recomposes on each incoming RFB update
                        if (frameTick >= 0L && bmp != null) {
                            val img = bmp.asImageBitmap()
                            val scaleX = size.width / bmp.width.toFloat()
                            val scaleY = size.height / bmp.height.toFloat()
                            val fitScale = minOf(scaleX, scaleY) * zoom
                            val drawW = (bmp.width * fitScale).roundToInt()
                            val drawH = (bmp.height * fitScale).roundToInt()
                            val left = ((size.width - drawW) / 2f + panOffset.x).roundToInt()
                            val top = ((size.height - drawH) / 2f + panOffset.y).roundToInt()

                            drawImage(
                                image = img,
                                dstOffset = IntOffset(left, top),
                                dstSize = IntSize(drawW, drawH),
                            )

                            if (trackpadMode) {
                                val cx = left + (cursorPos.x / bmp.width.toFloat()) * drawW
                                val cy = top + (cursorPos.y / bmp.height.toFloat()) * drawH
                                drawCircle(color = TuxCyan, radius = 7.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
                                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(cx, cy))
                            }
                        }
                    }
                }
                VncConnectionState.Disconnected -> {
                    Text("Disconnected", color = TuxTextSecondaryDark)
                }
            }
        }

        // Bottom VNC Control & Keyboard Bar
        AnimatedVisibility(visible = showKeyBar && state is VncConnectionState.Connected) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xF0101620))
                    .navigationBarsPadding()
            ) {
                if (showTextSender) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            placeholder = { Text("Type text to send...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = {
                            rfbClient.sendText(textInput)
                            textInput = ""
                        }) {
                            Text("Send", fontSize = 12.sp)
                        }
                        IconButton(onClick = { showTextSender = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close text input", tint = TuxTextSecondaryDark)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VncKeyBtn("L-CLK") {
                        rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 1)
                        rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 0)
                    }
                    VncKeyBtn("R-CLK") {
                        rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 4)
                        rfbClient.sendPointer(cursorPos.x.roundToInt(), cursorPos.y.roundToInt(), 0)
                    }
                    VncKeyBtn("ESC") { rfbClient.sendKeyTap(VncKeysyms.ESCAPE) }
                    VncKeyBtn("TAB") { rfbClient.sendKeyTap(VncKeysyms.TAB) }
                    VncKeyBtn("RET") { rfbClient.sendKeyTap(VncKeysyms.RETURN) }
                    VncKeyBtn("SUPER") { rfbClient.sendKeyTap(VncKeysyms.SUPER_L) }
                    VncKeyBtn("TXT") { showTextSender = !showTextSender }
                }
            }
        }
    }
}

@Composable
private fun VncKeyBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1D2838))
            .border(0.6.dp, Color(0xFF31445E), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = TuxTextPrimaryDark,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
        )
    }
}
