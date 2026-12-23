package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.LinuxEnvManager
import com.example.data.LinuxFileEntry
import com.example.data.SystemTelemetry
import com.example.terminal.AnsiParser
import com.example.terminal.ShellSession
import com.example.terminal.TerminalLineKind
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TuxAmber
import com.example.ui.theme.TuxCyan
import com.example.ui.theme.TuxGreen
import com.example.ui.theme.TuxRed
import com.example.ui.theme.TuxTextPrimaryDark
import com.example.ui.theme.TuxTextSecondaryDark
import com.example.ui.theme.XfceTerminalBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun XfceTerminalApp(
    session: ShellSession,
    fontSizeSp: Float,
) {
    val state by session.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var historyCursor by remember { mutableIntStateOf(-1) }

    LaunchedEffect(state.lines.size) {
        if (state.lines.isNotEmpty()) {
            listState.animateScrollToItem(state.lines.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(XfceTerminalBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101620))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "tux@tuxdesk:${state.shortCwd}",
                color = TuxGreen,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(
                    onClick = { session.sendCtrlC() },
                    modifier = Modifier.testTag("xfce_term_ctrlc")
                ) {
                    Text("^C", color = TuxAmber, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                }
                TextButton(
                    onClick = { session.clearBuffer() },
                    modifier = Modifier.testTag("xfce_term_clear")
                ) {
                    Text("CLR", color = TuxCyan, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            items(state.lines, key = { it.id }) { line ->
                val defaultColor = when (line.kind) {
                    TerminalLineKind.Error -> TuxRed
                    TerminalLineKind.System -> TuxAmber
                    TerminalLineKind.Banner -> TuxTextSecondaryDark
                    else -> TuxTextPrimaryDark
                }
                val parsed = remember(line.text, defaultColor) {
                    AnsiParser.parse(line.text, defaultColor)
                }
                Text(
                    text = parsed,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (fontSizeSp - 1f).coerceAtLeast(10f).sp,
                    lineHeight = (fontSizeSp + 3f).sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        HorizontalDivider(color = Color(0xFF1E293B))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E141D))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$ ",
                color = TuxGreen,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
            BasicTextField(
                value = inputText,
                onValueChange = { inputText = it },
                singleLine = true,
                textStyle = TextStyle(
                    color = TuxTextPrimaryDark,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                ),
                cursorBrush = SolidColor(TuxCyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    val cmd = inputText
                    inputText = ""
                    historyCursor = -1
                    session.executeCommand(cmd)
                }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("xfce_term_input"),
                decorationBox = { inner ->
                    Box {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "type command (e.g. ls -la, sysinfo)",
                                color = TuxTextSecondaryDark.copy(alpha = 0.6f),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                            )
                        }
                        inner()
                    }
                }
            )
            IconButton(
                onClick = {
                    if (state.history.isNotEmpty()) {
                        val nextIdx = if (historyCursor == -1) state.history.lastIndex
                        else (historyCursor - 1).coerceAtLeast(0)
                        historyCursor = nextIdx
                        inputText = state.history[nextIdx]
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = "Previous command",
                    tint = TuxTextSecondaryDark,
                    modifier = Modifier.size(16.dp),
                )
            }
            TextButton(
                onClick = {
                    val cmd = inputText
                    inputText = ""
                    historyCursor = -1
                    session.executeCommand(cmd)
                },
                modifier = Modifier.testTag("xfce_term_run")
            ) {
                Text("RUN", color = TuxCyan, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun ThunarFileManagerApp(
    envManager: LinuxEnvManager,
    onOpenFile: (String) -> Unit,
    onRunScript: (String) -> Unit,
) {
    val context = LocalContext.current
    var currentPath by remember { mutableStateOf(envManager.homeDir.absolutePath) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var entries by remember { mutableStateOf<List<LinuxFileEntry>>(emptyList()) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newEntryName by remember { mutableStateOf("") }

    LaunchedEffect(currentPath, refreshTick) {
        entries = withContext(Dispatchers.IO) { envManager.listDirectory(currentPath) }
    }

    val bookmarks = listOf(
        "Home" to envManager.homeDir.absolutePath,
        "Desktop" to envManager.desktopDir.absolutePath,
        "Pictures" to envManager.picturesDir.absolutePath,
        "Scripts" to envManager.scriptsDir.absolutePath,
        "Docs" to envManager.documentsDir.absolutePath,
        "/proc" to "/proc",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF131A24))
    ) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1B2432))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    val parent = File(currentPath).parentFile
                    if (parent != null && parent.canRead()) {
                        currentPath = parent.absolutePath
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = TuxTextPrimaryDark,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = currentPath.replace(envManager.homeDir.absolutePath, "~"),
                color = TuxTextPrimaryDark,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showNewFileDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_new_file), tint = TuxCyan, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { showNewFolderDialog = true }) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = stringResource(R.string.cd_new_folder), tint = TuxCyan, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { refreshTick++ }) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.cd_refresh), tint = TuxTextSecondaryDark, modifier = Modifier.size(18.dp))
            }
        }

        // Bookmarks bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(Color(0xFF0F151E))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            bookmarks.forEach { (label, path) ->
                val active = currentPath == path
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) TuxCyan.copy(alpha = 0.22f) else Color(0xFF1A2230))
                        .border(0.5.dp, if (active) TuxCyan else Color(0xFF2B384B), RoundedCornerShape(6.dp))
                        .clickable { currentPath = path }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = label,
                        color = if (active) TuxCyan else TuxTextSecondaryDark,
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                    )
                }
            }
        }

        HorizontalDivider(color = Color(0xFF233044))

        if (entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Empty directory or unreadable path",
                    color = TuxTextSecondaryDark,
                    fontSize = 12.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(entries, key = { it.path }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (entry.isDirectory) {
                                    currentPath = entry.path
                                } else {
                                    onOpenFile(entry.path)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = when {
                                entry.isDirectory -> Icons.Default.Folder
                                entry.name.endsWith(".sh") -> Icons.Default.Terminal
                                else -> Icons.AutoMirrored.Filled.InsertDriveFile
                            },
                            contentDescription = null,
                            tint = when {
                                entry.isDirectory -> TuxCyan
                                entry.name.endsWith(".sh") -> TuxGreen
                                else -> TuxTextSecondaryDark
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                color = TuxTextPrimaryDark,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (entry.isDirectory) "Directory" else formatBytes(entry.sizeBytes),
                                color = TuxTextSecondaryDark,
                                fontSize = 10.sp,
                            )
                        }
                        if (!entry.isDirectory && entry.name.endsWith(".sh")) {
                            TextButton(onClick = { onRunScript("sh \"${entry.path}\"") }) {
                                Text("RUN", color = TuxGreen, fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily)
                            }
                        }
                        if (entry.canWrite && currentPath.startsWith(envManager.rootDir.absolutePath)) {
                            IconButton(
                                onClick = {
                                    envManager.deleteEntry(entry.path)
                                    refreshTick++
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete ${entry.name}",
                                    tint = TuxRed.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFF1E293B), thickness = 0.5.dp)
                }
            }
        }
    }

    if (showNewFileDialog || showNewFolderDialog) {
        val isFolder = showNewFolderDialog
        AlertDialog(
            onDismissRequest = {
                showNewFileDialog = false
                showNewFolderDialog = false
                newEntryName = ""
            },
            title = { Text(if (isFolder) "New Folder" else "New File") },
            text = {
                OutlinedTextField(
                    value = newEntryName,
                    onValueChange = { newEntryName = it },
                    label = { Text(if (isFolder) "Folder name" else "File name (e.g. hello.sh)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    val result = if (isFolder) {
                        envManager.createDirectory(currentPath, newEntryName)
                    } else {
                        envManager.createFile(currentPath, newEntryName)
                    }
                    result.onSuccess {
                        refreshTick++
                        if (!isFolder) onOpenFile(it.absolutePath)
                    }.onFailure {
                        Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show()
                    }
                    showNewFileDialog = false
                    showNewFolderDialog = false
                    newEntryName = ""
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showNewFileDialog = false
                    showNewFolderDialog = false
                    newEntryName = ""
                }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun MousepadEditorApp(
    envManager: LinuxEnvManager,
    filePath: String?,
) {
    val context = LocalContext.current
    val activePath = filePath ?: File(envManager.desktopDir, "WELCOME.txt").absolutePath
    var content by remember(activePath) { mutableStateOf("") }
    var statusMessage by remember(activePath) { mutableStateOf("Ready") }
    var isDirty by remember(activePath) { mutableStateOf(false) }

    LaunchedEffect(activePath) {
        val result = withContext(Dispatchers.IO) { envManager.readTextFile(activePath) }
        result.onSuccess {
            content = it
            statusMessage = "Loaded ${File(activePath).name}"
            isDirty = false
        }.onFailure {
            content = ""
            statusMessage = it.message ?: "Read failed"
        }
    }

    val lineCount = remember(content) { content.count { it == '\n' } + 1 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E141B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A2331))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Description, contentDescription = null, tint = TuxCyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = File(activePath).name + if (isDirty) " *" else "",
                color = TuxTextPrimaryDark,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = {
                    val res = envManager.writeTextFile(activePath, content)
                    if (res.isSuccess) {
                        isDirty = false
                        statusMessage = "Saved"
                        Toast.makeText(context, "Saved ${File(activePath).name}", Toast.LENGTH_SHORT).show()
                    } else {
                        statusMessage = res.exceptionOrNull()?.message ?: "Save error"
                    }
                },
                modifier = Modifier.testTag("mousepad_save_button"),
            ) {
                Icon(Icons.Default.Save, contentDescription = stringResource(R.string.cd_save_file), tint = TuxGreen, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.padding(end = 8.dp)) {
                for (ln in 1..lineCount.coerceAtMost(300)) {
                    Text(
                        text = ln.toString(),
                        color = TuxTextSecondaryDark.copy(alpha = 0.45f),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
            BasicTextField(
                value = content,
                onValueChange = {
                    content = it
                    isDirty = true
                },
                textStyle = TextStyle(
                    color = TuxTextPrimaryDark,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                ),
                cursorBrush = SolidColor(TuxCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("mousepad_editor_input"),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF151C26))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(statusMessage, color = TuxTextSecondaryDark, fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily)
            Text("Lines: $lineCount", color = TuxTextSecondaryDark, fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily)
        }
    }
}

@Composable
fun XfceTaskManagerApp(
    telemetry: SystemTelemetry,
    onRefresh: () -> Unit,
    onKillShell: () -> Unit,
) {
    val usedRamMb = (telemetry.ramTotalMb - telemetry.ramAvailableMb).coerceAtLeast(0)
    val ramRatio = if (telemetry.ramTotalMb > 0) usedRamMb.toFloat() / telemetry.ramTotalMb.toFloat() else 0f
    val usedStorageGb = (telemetry.storageTotalGb - telemetry.storageFreeGb).coerceAtLeast(0.0)
    val storageRatio = if (telemetry.storageTotalGb > 0) (usedStorageGb / telemetry.storageTotalGb).toFloat() else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111822))
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Live System Monitor",
                color = TuxTextPrimaryDark,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.cd_refresh), tint = TuxCyan, modifier = Modifier.size(18.dp))
            }
        }

        MetricBarCard(
            icon = Icons.Default.Memory,
            title = "Memory (RAM)",
            value = "$usedRamMb / ${telemetry.ramTotalMb} MB (${(ramRatio * 100).toInt()}%)",
            progress = ramRatio.coerceIn(0f, 1f),
            accent = TuxCyan,
        )

        MetricBarCard(
            icon = Icons.Default.Storage,
            title = "Internal Storage",
            value = String.format(Locale.ROOT, "%.1f / %.1f GB", usedStorageGb, telemetry.storageTotalGb),
            progress = storageRatio.coerceIn(0f, 1f),
            accent = TuxGreen,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF182230))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            InfoLine("Kernel", telemetry.kernelVersion)
            InfoLine("Arch / ABI", "${telemetry.architecture} • ${telemetry.cpuCores} cores")
            InfoLine("OS", telemetry.androidRelease)
            InfoLine("Uptime", telemetry.uptimeFormatted)
            InfoLine("Battery", if (telemetry.batteryPercent >= 0) "${telemetry.batteryPercent}%" else "N/A")
            InfoLine("Termux", if (telemetry.termuxInstalled) "Detected" else "Not installed")
        }

        if (telemetry.ipAddresses.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF182230))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = TuxGreen, modifier = Modifier.size(15.dp))
                    Text("Network Interfaces", color = TuxTextPrimaryDark, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                telemetry.ipAddresses.forEach { ip ->
                    Text(ip, color = TuxTextSecondaryDark, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                }
            }
        }

        Button(
            onClick = onKillShell,
            colors = ButtonDefaults.buttonColors(containerColor = TuxRed.copy(alpha = 0.2f), contentColor = TuxRed),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Send Ctrl+C (Reset Active Shell)", fontSize = 12.sp)
        }
    }
}

@Composable
private fun MetricBarCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    progress: Float,
    accent: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF182230))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                Text(title, color = TuxTextPrimaryDark, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Text(value, color = accent, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = accent,
            trackColor = Color(0xFF0E141D),
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = TuxTextSecondaryDark, fontSize = 11.sp)
        Text(value, color = TuxTextPrimaryDark, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
    }
}

@Composable
fun XfceSettingsApp(
    fontSizeSp: Float,
    onFontSizeChange: (Float) -> Unit,
    onOpenVncManager: () -> Unit,
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111822))
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("XFCE4 Display & VNC Bridge", color = TuxTextPrimaryDark, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF182230))
                .padding(10.dp)
        ) {
            Text(
                text = "Terminal Font Size: ${String.format(Locale.ROOT, "%.1f", fontSizeSp)} sp",
                color = TuxTextPrimaryDark,
                fontSize = 12.sp,
            )
            Slider(
                value = fontSizeSp,
                onValueChange = onFontSizeChange,
                valueRange = 9f..18f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF182230))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Real X11 / XFCE4 via Termux + VNC", color = TuxCyan, fontWeight = FontWeight.Medium, fontSize = 12.sp)
            Text(
                "TuxDesk includes a real RFB 3.8 VNC Viewer. Copy the setup script below into Termux to launch full Debian/Ubuntu/Termux XFCE4 on 127.0.0.1:5901.",
                color = TuxTextSecondaryDark,
                fontSize = 11.sp,
            )
            Button(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("xfce-setup", LinuxEnvManager.TERMUX_INSTALL_SCRIPT))
                    Toast.makeText(context, context.getString(R.string.script_copied), Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Termux XFCE4 Install Script", fontSize = 11.sp)
            }
            Button(
                onClick = onOpenVncManager,
                colors = ButtonDefaults.buttonColors(containerColor = TuxGreen.copy(alpha = 0.2f), contentColor = TuxGreen),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open VNC Viewer Connections", fontSize = 11.sp)
            }
            Button(
                onClick = {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage("com.termux")
                    if (launchIntent != null) {
                        context.startActivity(launchIntent)
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.termux_not_installed),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F2D40), contentColor = TuxTextPrimaryDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_termux_button"),
            ) {
                Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.open_termux), fontSize = 11.sp)
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
