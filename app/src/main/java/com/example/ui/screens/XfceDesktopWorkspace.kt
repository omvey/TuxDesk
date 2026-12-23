package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.LinuxEnvManager
import com.example.data.SystemTelemetry
import com.example.terminal.ShellSession
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TuxCyan
import com.example.ui.theme.TuxGreen
import com.example.ui.theme.TuxRed
import com.example.ui.theme.TuxTextPrimaryDark
import com.example.ui.theme.TuxTextSecondaryDark
import com.example.ui.theme.XfceDockBg
import com.example.ui.theme.XfcePanelBg
import com.example.ui.theme.XfceTitleBarActive
import com.example.ui.theme.XfceTitleBarInactive
import com.example.ui.theme.XfceWindowBg
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class XfceAppType(
    val title: String,
    val shortTitle: String,
    val icon: ImageVector,
    val accent: Color,
) {
    Terminal("xfce4-terminal", "Term", Icons.Default.Terminal, TuxGreen),
    Browser("Web Browser", "Web", Icons.Default.Language, Color(0xFF38BDF8)),
    Thunar("Thunar File Manager", "Files", Icons.Default.Folder, TuxCyan),
    Mousepad("Mousepad Editor", "Edit", Icons.Default.Description, Color(0xFFF0883E)),
    Calculator("Calculator", "Calc", Icons.Default.Calculate, Color(0xFFFBBF24)),
    ImageViewer("Image Viewer", "Photos", Icons.Default.Image, Color(0xFFEC4899)),
    TaskManager("Task Manager", "Tasks", Icons.Default.Memory, Color(0xFFA371F7)),
    Settings("Settings & VNC", "Setup", Icons.Default.Settings, Color(0xFF58A6FF)),
}

data class XfceWindowState(
    val id: String,
    val type: XfceAppType,
    val workspace: Int,
    val offsetX: Float,
    val offsetY: Float,
    val widthDp: Float,
    val heightDp: Float,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zOrder: Int = 1,
    val filePath: String? = null,
)

@Composable
fun XfceDesktopWorkspace(
    envManager: LinuxEnvManager,
    shellSession: ShellSession,
    telemetry: SystemTelemetry,
    fontSizeSp: Float,
    onFontSizeChange: (Float) -> Unit,
    onExitDesktop: () -> Unit,
    onOpenVncTab: () -> Unit,
) {
    var activeWorkspace by remember { mutableIntStateOf(1) }
    var menuExpanded by remember { mutableStateOf(false) }
    var zCounter by remember { mutableIntStateOf(10) }
    var currentTime by remember { mutableStateOf("--:--") }

    val windows = remember {
        mutableStateListOf(
            XfceWindowState(
                id = "win_term",
                type = XfceAppType.Terminal,
                workspace = 1,
                offsetX = 16f,
                offsetY = 24f,
                widthDp = 340f,
                heightDp = 300f,
                isMaximized = false,
                zOrder = 2,
            )
        )
    }

    BackHandler {
        if (menuExpanded) {
            menuExpanded = false
        } else {
            onExitDesktop()
        }
    }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.ROOT)
        while (true) {
            currentTime = fmt.format(Date())
            delay(15_000)
        }
    }

    fun openApp(type: XfceAppType, filePath: String? = null) {
        menuExpanded = false
        val existingIdx = windows.indexOfFirst { it.type == type }
        val nextZ = ++zCounter
        if (existingIdx >= 0) {
            val existing = windows[existingIdx]
            windows[existingIdx] = existing.copy(
                workspace = activeWorkspace,
                isMinimized = false,
                zOrder = nextZ,
                filePath = filePath ?: existing.filePath,
            )
        } else {
            val offsetShift = (windows.size % 4) * 20f
            windows.add(
                XfceWindowState(
                    id = "win_${type.name}_${System.currentTimeMillis()}",
                    type = type,
                    workspace = activeWorkspace,
                    offsetX = 16f + offsetShift,
                    offsetY = 24f + offsetShift,
                    widthDp = 340f,
                    heightDp = 340f,
                    zOrder = nextZ,
                    filePath = filePath,
                )
            )
        }
    }

    fun bringToFront(id: String) {
        val idx = windows.indexOfFirst { it.id == id }
        if (idx >= 0) {
            windows[idx] = windows[idx].copy(zOrder = ++zCounter, isMinimized = false)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Wallpaper
        Image(
            painter = painterResource(id = R.drawable.img_xfce_wallpaper_1797992498563),
            contentDescription = stringResource(R.string.cd_xfce_wallpaper),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.22f))
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // XFCE Top Panel
            Surface(
                color = XfcePanelBg,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Applications button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (menuExpanded) TuxCyan.copy(alpha = 0.28f) else Color.Transparent)
                            .clickable { menuExpanded = !menuExpanded }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("xfce_applications_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = stringResource(R.string.cd_app_menu),
                            tint = TuxCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Apps",
                            color = TuxTextPrimaryDark,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    // Workspace Switcher 1..4
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (ws in 1..3) {
                            val selected = activeWorkspace == ws
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (selected) TuxCyan else Color(0xFF1F2B3B))
                                    .clickable { activeWorkspace = ws },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ws.toString(),
                                    color = if (selected) Color(0xFF001E2E) else TuxTextSecondaryDark,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Honest status badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(TuxGreen.copy(alpha = 0.16f))
                            .border(0.5.dp, TuxGreen.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "LOCAL SH",
                            color = TuxGreen,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    // Battery & Clock
                    if (telemetry.batteryPercent >= 0) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                            contentDescription = null,
                            tint = TuxTextSecondaryDark,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            color = TuxTextSecondaryDark,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                        )
                        Spacer(Modifier.width(6.dp))
                    }

                    Text(
                        text = currentTime,
                        color = TuxTextPrimaryDark,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                    )

                    IconButton(
                        onClick = onExitDesktop,
                        modifier = Modifier.testTag("xfce_exit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.cd_exit_fullscreen),
                            tint = TuxTextSecondaryDark,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Desktop Area
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val areaWidthPx = constraints.maxWidth.toFloat()
                val areaHeightPx = constraints.maxHeight.toFloat()
                val areaWidthDp = maxWidth
                val areaHeightDp = maxHeight
                val density = LocalDensity.current

                // Desktop Icons Grid (2 neat columns)
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DesktopIcon(
                            label = "Terminal",
                            icon = Icons.Default.Terminal,
                            tint = TuxGreen,
                            onClick = { openApp(XfceAppType.Terminal) },
                        )
                        DesktopIcon(
                            label = "Thunar",
                            icon = Icons.Default.Folder,
                            tint = TuxCyan,
                            onClick = { openApp(XfceAppType.Thunar) },
                        )
                        DesktopIcon(
                            label = "Mousepad",
                            icon = Icons.Default.Description,
                            tint = Color(0xFFF0883E),
                            onClick = { openApp(XfceAppType.Mousepad, File(envManager.desktopDir, "WELCOME.txt").absolutePath) },
                        )
                        DesktopIcon(
                            label = "Task Mgr",
                            icon = Icons.Default.Memory,
                            tint = Color(0xFFA371F7),
                            onClick = { openApp(XfceAppType.TaskManager) },
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DesktopIcon(
                            label = "Browser",
                            icon = Icons.Default.Language,
                            tint = Color(0xFF38BDF8),
                            onClick = { openApp(XfceAppType.Browser) },
                        )
                        DesktopIcon(
                            label = "Calculator",
                            icon = Icons.Default.Calculate,
                            tint = Color(0xFFFBBF24),
                            onClick = { openApp(XfceAppType.Calculator) },
                        )
                        DesktopIcon(
                            label = "Photos",
                            icon = Icons.Default.Image,
                            tint = Color(0xFFEC4899),
                            onClick = { openApp(XfceAppType.ImageViewer) },
                        )
                        DesktopIcon(
                            label = "VNC Setup",
                            icon = Icons.Default.DesktopWindows,
                            tint = Color(0xFF58A6FF),
                            onClick = { openApp(XfceAppType.Settings) },
                        )
                    }
                }

                // Visible windows on active workspace sorted by zOrder
                val visibleWindows = windows
                    .filter { it.workspace == activeWorkspace && !it.isMinimized }
                    .sortedBy { it.zOrder }
                val topZ = visibleWindows.maxOfOrNull { it.zOrder } ?: 0

                visibleWindows.forEach { win ->
                    val isActive = win.zOrder == topZ
                    val winW = if (win.isMaximized) areaWidthDp - 8.dp else win.widthDp.dp.coerceAtMost(areaWidthDp - 12.dp)
                    val winH = if (win.isMaximized) areaHeightDp - 8.dp else win.heightDp.dp.coerceAtMost(areaHeightDp - 16.dp)

                    val winModifier = if (win.isMaximized) {
                        Modifier
                            .padding(4.dp)
                            .width(winW)
                            .height(winH)
                            .zIndex(win.zOrder.toFloat())
                    } else {
                        val maxX = with(density) { (areaWidthPx - winW.toPx()).coerceAtLeast(0f) }
                        val maxY = with(density) { (areaHeightPx - winH.toPx()).coerceAtLeast(0f) }
                        Modifier
                            .offset {
                                IntOffset(
                                    win.offsetX.coerceIn(0f, maxX).roundToInt(),
                                    win.offsetY.coerceIn(0f, maxY).roundToInt(),
                                )
                            }
                            .width(winW)
                            .height(winH)
                            .zIndex(win.zOrder.toFloat())
                    }

                    Column(
                        modifier = winModifier
                            .shadow(if (isActive) 14.dp else 6.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(XfceWindowBg)
                            .border(
                                width = if (isActive) 1.dp else 0.6.dp,
                                color = if (isActive) TuxCyan.copy(alpha = 0.65f) else Color(0xFF2D3C50),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { bringToFront(win.id) }
                    ) {
                        // XFCE Title Bar (Draggable)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .background(if (isActive) XfceTitleBarActive else XfceTitleBarInactive)
                                .pointerInput(win.id, win.isMaximized) {
                                    if (!win.isMaximized) {
                                        detectDragGestures(
                                            onDragStart = { bringToFront(win.id) }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val idx = windows.indexOfFirst { it.id == win.id }
                                            if (idx >= 0) {
                                                val cur = windows[idx]
                                                windows[idx] = cur.copy(
                                                    offsetX = (cur.offsetX + dragAmount.x).coerceAtLeast(0f),
                                                    offsetY = (cur.offsetY + dragAmount.y).coerceAtLeast(0f),
                                                )
                                            }
                                        }
                                    }
                                }
                                .padding(start = 10.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = win.type.icon,
                                contentDescription = null,
                                tint = win.type.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = win.type.title,
                                color = TuxTextPrimaryDark,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            // Window control buttons (with accessible minimum touch area)
                            IconButton(
                                onClick = {
                                    val idx = windows.indexOfFirst { it.id == win.id }
                                    if (idx >= 0) windows[idx] = windows[idx].copy(isMinimized = true)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Minimize,
                                    contentDescription = stringResource(R.string.cd_minimize_window),
                                    tint = TuxTextSecondaryDark,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    val idx = windows.indexOfFirst { it.id == win.id }
                                    if (idx >= 0) {
                                        val cur = windows[idx]
                                        windows[idx] = cur.copy(isMaximized = !cur.isMaximized, zOrder = ++zCounter)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CropSquare,
                                    contentDescription = stringResource(R.string.cd_maximize_window),
                                    tint = TuxTextSecondaryDark,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            IconButton(
                                onClick = { windows.removeAll { it.id == win.id } }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cd_close_window),
                                    tint = TuxRed.copy(alpha = 0.9f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = Color(0xFF283548), thickness = 0.5.dp)

                        // Window content
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (win.type) {
                                XfceAppType.Terminal -> XfceTerminalApp(
                                    session = shellSession,
                                    fontSizeSp = fontSizeSp,
                                )
                                XfceAppType.Browser -> XfceBrowserApp()
                                XfceAppType.Thunar -> ThunarFileManagerApp(
                                    envManager = envManager,
                                    onOpenFile = { path ->
                                        val lower = path.lowercase(Locale.ROOT)
                                        val isImage = lower.endsWith(".png") || lower.endsWith(".jpg") ||
                                            lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".bmp")
                                        if (isImage) {
                                            openApp(XfceAppType.ImageViewer, path)
                                        } else {
                                            openApp(XfceAppType.Mousepad, path)
                                        }
                                    },
                                    onRunScript = { cmd ->
                                        shellSession.executeCommand(cmd)
                                        openApp(XfceAppType.Terminal)
                                    },
                                )
                                XfceAppType.Mousepad -> MousepadEditorApp(
                                    envManager = envManager,
                                    filePath = win.filePath,
                                )
                                XfceAppType.Calculator -> XfceCalculatorApp()
                                XfceAppType.ImageViewer -> XfceImageViewerApp(
                                    initialFilePath = win.filePath,
                                )
                                XfceAppType.TaskManager -> XfceTaskManagerApp(
                                    telemetry = telemetry,
                                    onRefresh = {},
                                    onKillShell = { shellSession.sendCtrlC() },
                                )
                                XfceAppType.Settings -> XfceSettingsApp(
                                    fontSizeSp = fontSizeSp,
                                    onFontSizeChange = onFontSizeChange,
                                    onOpenVncManager = onOpenVncTab,
                                )
                            }
                        }
                    }
                }

                // Applications Whisker Menu
                androidx.compose.animation.AnimatedVisibility(
                    visible = menuExpanded,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .zIndex(999f),
                ) {
                    Surface(
                        color = Color(0xF5111824),
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 10.dp,
                        modifier = Modifier
                            .width(230.dp)
                            .border(0.8.dp, TuxCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "XFCE4 Applications",
                                color = TuxCyan,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                            HorizontalDivider(color = Color(0xFF233044))
                            Spacer(Modifier.height(4.dp))
                            XfceAppType.entries.forEach { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { openApp(app) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(app.icon, contentDescription = null, tint = app.accent, modifier = Modifier.size(18.dp))
                                    Text(app.title, color = TuxTextPrimaryDark, fontSize = 12.sp)
                                }
                            }
                            HorizontalDivider(color = Color(0xFF233044), modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        menuExpanded = false
                                        onOpenVncTab()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Default.DesktopWindows, contentDescription = null, tint = TuxGreen, modifier = Modifier.size(18.dp))
                                Text("Connect Live VNC...", color = TuxGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            // Bottom Floating XFCE Dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(XfceDockBg)
                        .border(0.75.dp, Color(0xFF2D3C50), RoundedCornerShape(18.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    XfceAppType.entries.forEach { app ->
                        val isOpen = windows.any { it.type == app }
                        val isMinimized = windows.any { it.type == app && it.isMinimized }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { openApp(app) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("xfce_dock_${app.name.lowercase(Locale.ROOT)}"),
                        ) {
                            Icon(
                                imageVector = app.icon,
                                contentDescription = app.title,
                                tint = app.accent,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(width = if (isOpen && !isMinimized) 12.dp else 4.dp, height = 3.dp)
                                    .clip(CircleShape)
                                    .background(if (isOpen) app.accent else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopIcon(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xB30F172A))
                .border(0.6.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = TuxTextPrimaryDark,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
