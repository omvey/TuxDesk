package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.CommandSnippetEntity
import com.example.data.DesktopMode
import com.example.data.LinuxEnvManager
import com.example.data.LinuxFileEntry
import com.example.data.PortProbeResult
import com.example.data.SystemTelemetry
import com.example.data.TuxDeskRepository
import com.example.data.VncProfileEntity
import com.example.terminal.ShellSession
import com.example.terminal.TerminalManager
import com.example.vnc.RfbClient
import com.example.vnc.VncConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TuxDeskViewModel(application: Application) : AndroidViewModel(application) {
    val envManager = LinuxEnvManager(application.applicationContext)
    private val repository = TuxDeskRepository(application.applicationContext)

    val terminalManager: TerminalManager
    val rfbClient = RfbClient(viewModelScope)

    private val _activeTab = MutableStateFlow(AppTab.Desktop)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _desktopMode = MutableStateFlow(DesktopMode.Hub)
    val desktopMode: StateFlow<DesktopMode> = _desktopMode.asStateFlow()

    private val _darkTheme = MutableStateFlow(repository.isDarkTheme())
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _terminalFontSizeSp = MutableStateFlow(repository.getTerminalFontSizeSp())
    val terminalFontSizeSp: StateFlow<Float> = _terminalFontSizeSp.asStateFlow()

    private val _trackpadMode = MutableStateFlow(repository.isTrackpadDefault())
    val trackpadMode: StateFlow<Boolean> = _trackpadMode.asStateFlow()

    private val _telemetry = MutableStateFlow(SystemTelemetry())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _probeResults = MutableStateFlow<Map<Long, PortProbeResult>>(emptyMap())
    val probeResults: StateFlow<Map<Long, PortProbeResult>> = _probeResults.asStateFlow()

    private val _activeProfile = MutableStateFlow<VncProfileEntity?>(null)
    val activeProfile: StateFlow<VncProfileEntity?> = _activeProfile.asStateFlow()

    private val _pendingEditorFile = MutableStateFlow<String?>(null)
    val pendingEditorFile: StateFlow<String?> = _pendingEditorFile.asStateFlow()

    val vncProfiles: StateFlow<List<VncProfileEntity>> = repository.vncProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val snippets: StateFlow<List<CommandSnippetEntity>> = repository.snippets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vncState: StateFlow<VncConnectionState> = rfbClient.state

    init {
        envManager.bootstrap()
        terminalManager = TerminalManager(envManager.homeDir, viewModelScope)

        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
        }

        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                _telemetry.value = envManager.readTelemetry()
                delay(3500)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        if (tab != AppTab.Desktop && _desktopMode.value != DesktopMode.Hub) {
            _desktopMode.value = DesktopMode.Hub
        }
    }

    fun launchLocalXfce() {
        _activeTab.value = AppTab.Desktop
        _desktopMode.value = DesktopMode.LocalXfce
    }

    fun exitDesktopToHub() {
        _desktopMode.value = DesktopMode.Hub
    }

    fun connectVnc(profile: VncProfileEntity) {
        _activeProfile.value = profile
        _trackpadMode.value = profile.preferredTrackpad
        rfbClient.connect(profile.host, profile.port, profile.password)
        _activeTab.value = AppTab.Desktop
        _desktopMode.value = DesktopMode.LiveVnc
        if (profile.id > 0L) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.markProfileConnected(profile.id)
            }
        }
    }

    fun disconnectVnc() {
        rfbClient.disconnect()
        if (_desktopMode.value == DesktopMode.LiveVnc) {
            _desktopMode.value = DesktopMode.Hub
        }
    }

    fun probeProfile(profile: VncProfileEntity) {
        viewModelScope.launch {
            val result = rfbClient.probePort(profile.host, profile.port)
            _probeResults.value = _probeResults.value + (profile.id to result)
        }
    }

    fun saveProfile(profile: VncProfileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProfile(profile)
        }
    }

    fun deleteProfile(profile: VncProfileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteProfile(profile)
        }
    }

    fun addSnippet(label: String, command: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addSnippet(label, command)
        }
    }

    fun deleteSnippet(snippet: CommandSnippetEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSnippet(snippet)
        }
    }

    fun runCommandInTerminal(command: String, switchToTerminalTab: Boolean = false) {
        val session = terminalManager.getActiveSession() ?: terminalManager.createSession()
        session.executeCommand(command)
        if (switchToTerminalTab) {
            _desktopMode.value = DesktopMode.Hub
            _activeTab.value = AppTab.Terminal
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        _darkTheme.value = enabled
        repository.setDarkTheme(enabled)
    }

    fun setTerminalFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(9f, 20f)
        _terminalFontSizeSp.value = clamped
        repository.setTerminalFontSizeSp(clamped)
    }

    fun toggleTrackpadMode() {
        val next = !_trackpadMode.value
        _trackpadMode.value = next
        repository.setTrackpadDefault(next)
    }

    fun refreshTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            _telemetry.value = envManager.readTelemetry()
        }
    }

    fun listFiles(path: String): List<LinuxFileEntry> = envManager.listDirectory(path)

    fun setPendingEditorFile(path: String?) {
        _pendingEditorFile.value = path
    }

    fun getActiveTerminalSession(): ShellSession {
        return terminalManager.getActiveSession() ?: terminalManager.createSession()
    }

    override fun onCleared() {
        super.onCleared()
        rfbClient.disconnect()
        terminalManager.closeAll()
    }
}
