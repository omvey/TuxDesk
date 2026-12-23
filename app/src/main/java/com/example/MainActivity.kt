package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.data.DesktopMode
import com.example.ui.screens.DesktopHubScreen
import com.example.ui.screens.LiveVncViewerScreen
import com.example.ui.screens.SystemScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.VncManagerScreen
import com.example.ui.screens.XfceDesktopWorkspace
import com.example.ui.theme.TuxDeskTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val vm: TuxDeskViewModel = viewModel()
            val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()
            val desktopMode by vm.desktopMode.collectAsStateWithLifecycle()

            SideEffect {
                val useDarkBars = darkTheme || desktopMode != DesktopMode.Hub
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkBars) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkBars) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                )
            }

            TuxDeskTheme(darkTheme = darkTheme) {
                TuxDeskApp(vm = vm)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navDestinations = listOf(
    NavDestination(AppTab.Desktop, R.string.nav_desktop, Icons.Filled.DesktopWindows, Icons.Outlined.DesktopWindows),
    NavDestination(AppTab.Terminal, R.string.nav_terminal, Icons.Filled.Terminal, Icons.Outlined.Terminal),
    NavDestination(AppTab.Vnc, R.string.nav_vnc, Icons.Filled.Tv, Icons.Outlined.Tv),
    NavDestination(AppTab.System, R.string.nav_system, Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
private fun TuxDeskApp(vm: TuxDeskViewModel) {
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val desktopMode by vm.desktopMode.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val vncProfiles by vm.vncProfiles.collectAsStateWithLifecycle()
    val probeResults by vm.probeResults.collectAsStateWithLifecycle()
    val snippets by vm.snippets.collectAsStateWithLifecycle()
    val vncState by vm.vncState.collectAsStateWithLifecycle()
    val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()
    val fontSizeSp by vm.terminalFontSizeSp.collectAsStateWithLifecycle()
    val trackpadMode by vm.trackpadMode.collectAsStateWithLifecycle()
    val activeProfile by vm.activeProfile.collectAsStateWithLifecycle()

    // Full-screen XFCE4 Desktop mode
    if (activeTab == AppTab.Desktop && desktopMode == DesktopMode.LocalXfce) {
        XfceDesktopWorkspace(
            envManager = vm.envManager,
            shellSession = vm.getActiveTerminalSession(),
            telemetry = telemetry,
            fontSizeSp = fontSizeSp,
            onFontSizeChange = vm::setTerminalFontSize,
            onExitDesktop = vm::exitDesktopToHub,
            onOpenVncTab = { vm.selectTab(AppTab.Vnc) },
        )
        return
    }

    // Full-screen Live RFB/VNC Viewer mode
    if (activeTab == AppTab.Desktop && desktopMode == DesktopMode.LiveVnc) {
        LiveVncViewerScreen(
            rfbClient = vm.rfbClient,
            state = vncState,
            trackpadMode = trackpadMode,
            onToggleTrackpad = vm::toggleTrackpadMode,
            onDisconnect = vm::disconnectVnc,
            onSwitchToLocalXfce = vm::launchLocalXfce,
            onRetryConnect = {
                activeProfile?.let { vm.connectVnc(it) }
            },
        )
        return
    }

    // Secondary tabs return to Desktop Hub on back press
    if (activeTab != AppTab.Desktop) {
        BackHandler {
            vm.selectTab(AppTab.Desktop)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 600.dp

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    navDestinations.forEach { dest ->
                        val selected = activeTab == dest.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { vm.selectTab(dest.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    TabContent(
                        activeTab = activeTab,
                        vm = vm,
                        telemetry = telemetry,
                        vncProfiles = vncProfiles,
                        probeResults = probeResults,
                        snippets = snippets,
                        vncState = vncState,
                        darkTheme = darkTheme,
                        fontSizeSp = fontSizeSp,
                        trackpadMode = trackpadMode,
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    TabContent(
                        activeTab = activeTab,
                        vm = vm,
                        telemetry = telemetry,
                        vncProfiles = vncProfiles,
                        probeResults = probeResults,
                        snippets = snippets,
                        vncState = vncState,
                        darkTheme = darkTheme,
                        fontSizeSp = fontSizeSp,
                        trackpadMode = trackpadMode,
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    activeTab: AppTab,
    vm: TuxDeskViewModel,
    telemetry: com.example.data.SystemTelemetry,
    vncProfiles: List<com.example.data.VncProfileEntity>,
    probeResults: Map<Long, com.example.data.PortProbeResult>,
    snippets: List<com.example.data.CommandSnippetEntity>,
    vncState: com.example.vnc.VncConnectionState,
    darkTheme: Boolean,
    fontSizeSp: Float,
    trackpadMode: Boolean,
) {
    when (activeTab) {
        AppTab.Desktop -> DesktopHubScreen(
            telemetry = telemetry,
            vncProfiles = vncProfiles,
            onLaunchLocalXfce = vm::launchLocalXfce,
            onOpenTerminal = { vm.selectTab(AppTab.Terminal) },
            onOpenVncTab = { vm.selectTab(AppTab.Vnc) },
            onConnectVnc = vm::connectVnc,
            onOpenSystemTab = { vm.selectTab(AppTab.System) },
        )
        AppTab.Terminal -> TerminalScreen(
            terminalManager = vm.terminalManager,
            snippets = snippets,
            fontSizeSp = fontSizeSp,
        )
        AppTab.Vnc -> VncManagerScreen(
            profiles = vncProfiles,
            probeResults = probeResults,
            vncState = vncState,
            onConnect = vm::connectVnc,
            onProbe = vm::probeProfile,
            onSaveProfile = vm::saveProfile,
            onDeleteProfile = vm::deleteProfile,
            onLaunchLocalXfce = vm::launchLocalXfce,
            onOpenSetupGuide = { vm.selectTab(AppTab.System) },
        )
        AppTab.System -> SystemScreen(
            telemetry = telemetry,
            darkTheme = darkTheme,
            fontSizeSp = fontSizeSp,
            trackpadDefault = trackpadMode,
            onRefreshTelemetry = vm::refreshTelemetry,
            onDarkThemeChange = vm::setDarkTheme,
            onFontSizeChange = vm::setTerminalFontSize,
            onTrackpadDefaultChange = vm::toggleTrackpadMode,
            onRunSysInfoInTerminal = {
                vm.runCommandInTerminal("sh \$HOME/sysinfo.sh", switchToTerminalTab = true)
            },
        )
    }
}
