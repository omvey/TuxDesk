package com.example.terminal

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

enum class TerminalLineKind {
    Banner,
    Command,
    Output,
    Error,
    System,
}

data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: TerminalLineKind = TerminalLineKind.Output,
)

data class ShellSessionState(
    val sessionId: Int,
    val title: String,
    val currentDir: String,
    val homeDir: String,
    val lastExitCode: Int = 0,
    val isRunningCommand: Boolean = false,
    val isAlive: Boolean = true,
    val lines: List<TerminalLine> = emptyList(),
    val history: List<String> = emptyList(),
) {
    val shortCwd: String
        get() = when {
            currentDir == homeDir -> "~"
            currentDir.startsWith("$homeDir/") -> "~/" + currentDir.removePrefix("$homeDir/")
            else -> currentDir
        }
}

class ShellSession(
    val id: Int,
    initialTitle: String,
    private val homeDir: File,
    private val scope: CoroutineScope,
) {
    private val sentinel = "__TUX_END_${id}__"
    private var lineIdCounter = 0L
    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var readerJob: Job? = null

    private val _state = MutableStateFlow(
        ShellSessionState(
            sessionId = id,
            title = initialTitle,
            currentDir = homeDir.absolutePath,
            homeDir = homeDir.absolutePath,
            lines = emptyList(),
        )
    )
    val state: StateFlow<ShellSessionState> = _state.asStateFlow()

    init {
        appendBanner()
        startShellProcess(homeDir)
    }

    private fun appendBanner() {
        val kernel = System.getProperty("os.version") ?: "Linux"
        appendLines(
            listOf(
                TerminalLine(nextId(), "\u001B[1;36mTuxDesk Shell\u001B[0m • Real Android Linux /system/bin/sh", TerminalLineKind.Banner),
                TerminalLine(nextId(), "\u001B[90mKernel: Linux $kernel  |  Home: ${homeDir.absolutePath}\u001B[0m", TerminalLineKind.Banner),
                TerminalLine(nextId(), "\u001B[90mTry: \u001B[32msh sysinfo.sh\u001B[90m, \u001B[32mls -la\u001B[90m, \u001B[32muname -a\u001B[90m, \u001B[32mcat scripts/start-xfce.sh\u001B[0m", TerminalLineKind.Banner),
                TerminalLine(nextId(), "", TerminalLineKind.Output),
            )
        )
    }

    private fun startShellProcess(workingDir: File) {
        stopProcessOnly()
        try {
            val pb = ProcessBuilder("/system/bin/sh")
                .directory(if (workingDir.exists() && workingDir.isDirectory) workingDir else homeDir)
                .redirectErrorStream(true)

            val env = pb.environment()
            env["HOME"] = homeDir.absolutePath
            env["USER"] = "tux"
            env["HOSTNAME"] = "tuxdesk-android"
            env["TERM"] = "xterm-256color"
            env["LANG"] = "en_US.UTF-8"
            val existingPath = env["PATH"] ?: "/system/bin:/system/xbin:/vendor/bin"
            env["PATH"] = "${homeDir.absolutePath}/scripts:$existingPath"

            val proc = pb.start()
            process = proc
            writer = BufferedWriter(OutputStreamWriter(proc.outputStream))

            _state.update { it.copy(isAlive = true, isRunningCommand = false) }

            readerJob = scope.launch(Dispatchers.IO) {
                val reader = BufferedReader(InputStreamReader(proc.inputStream))
                try {
                    while (isActive) {
                        val rawLine = reader.readLine() ?: break
                        if (rawLine.startsWith(sentinel)) {
                            val parts = rawLine.removePrefix(sentinel).split(":", limit = 2)
                            val exitCode = parts.getOrNull(0)?.toIntOrNull() ?: 0
                            val newCwd = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: _state.value.currentDir
                            _state.update {
                                it.copy(
                                    currentDir = newCwd,
                                    lastExitCode = exitCode,
                                    isRunningCommand = false,
                                )
                            }
                        } else {
                            appendLines(listOf(TerminalLine(nextId(), rawLine, TerminalLineKind.Output)))
                        }
                    }
                } catch (_: Exception) {
                    // Process closed or interrupted
                } finally {
                    _state.update { it.copy(isRunningCommand = false, isAlive = false) }
                }
            }

            // Initialize friendly shell aliases silently
            sendRawSilent("alias ll='ls -la'; alias la='ls -a'; alias sysinfo='sh \$HOME/sysinfo.sh'")
        } catch (e: Exception) {
            appendLines(
                listOf(
                    TerminalLine(nextId(), "Failed to start /system/bin/sh: ${e.message}", TerminalLineKind.Error)
                )
            )
            _state.update { it.copy(isAlive = false, isRunningCommand = false) }
        }
    }

    private fun sendRawSilent(cmd: String) {
        try {
            writer?.write("$cmd\n")
            writer?.flush()
        } catch (_: Exception) {
        }
    }

    fun executeCommand(rawInput: String) {
        val trimmed = rawInput.trim()
        val current = _state.value

        if (trimmed == "clear" || trimmed == "cls") {
            clearBuffer()
            return
        }

        val promptPrefix = "\u001B[1;32mtux@tuxdesk\u001B[0m:\u001B[1;34m${current.shortCwd}\u001B[0m\$ $rawInput"
        appendLines(listOf(TerminalLine(nextId(), promptPrefix, TerminalLineKind.Command)))

        if (trimmed.isEmpty()) return

        if (trimmed == "exit") {
            appendLines(listOf(TerminalLine(nextId(), "[Shell reset in ${current.shortCwd}]", TerminalLineKind.System)))
            startShellProcess(File(current.currentDir))
            return
        }

        _state.update { state ->
            val updatedHistory = (state.history.filterNot { it == trimmed } + trimmed).takeLast(80)
            state.copy(history = updatedHistory, isRunningCommand = true)
        }

        scope.launch(Dispatchers.IO) {
            if (process?.isAlive != true || writer == null) {
                startShellProcess(File(_state.value.currentDir))
            }
            try {
                val w = writer ?: return@launch
                w.write("$rawInput\n")
                w.write("__ec=$?; echo \"${sentinel}\${__ec}:\$(pwd)\"\n")
                w.flush()
            } catch (e: Exception) {
                appendLines(listOf(TerminalLine(nextId(), "Write error: ${e.message}", TerminalLineKind.Error)))
                _state.update { it.copy(isRunningCommand = false) }
            }
        }
    }

    fun sendCtrlC() {
        val current = _state.value
        appendLines(listOf(TerminalLine(nextId(), "^C", TerminalLineKind.System)))
        scope.launch(Dispatchers.IO) {
            startShellProcess(File(current.currentDir))
        }
    }

    fun sendCtrlD() {
        appendLines(listOf(TerminalLine(nextId(), "^D [session restarted]", TerminalLineKind.System)))
        val cwd = _state.value.currentDir
        scope.launch(Dispatchers.IO) {
            startShellProcess(File(cwd))
        }
    }

    fun clearBuffer() {
        _state.update { it.copy(lines = emptyList()) }
    }

    fun completeInput(input: String): String {
        if (input.isBlank()) return input
        val parts = input.split(" ")
        val prefix = parts.last()
        val dir = File(_state.value.currentDir)
        val entries = dir.listFiles()?.map { if (it.isDirectory) "${it.name}/" else it.name } ?: return input
        val matches = entries.filter { it.startsWith(prefix) }.sorted()
        return when {
            matches.isEmpty() -> input
            matches.size == 1 -> {
                val replaced = parts.dropLast(1) + matches.first()
                replaced.joinToString(" ")
            }
            else -> {
                appendLines(listOf(TerminalLine(nextId(), matches.joinToString("  "), TerminalLineKind.System)))
                input
            }
        }
    }

    private fun appendLines(newLines: List<TerminalLine>) {
        _state.update { state ->
            val combined = state.lines + newLines
            val capped = if (combined.size > MAX_LINES) combined.takeLast(MAX_LINES) else combined
            state.copy(lines = capped)
        }
    }

    private fun nextId(): Long = ++lineIdCounter

    private fun stopProcessOnly() {
        readerJob?.cancel()
        readerJob = null
        runCatching { writer?.close() }
        writer = null
        runCatching { process?.destroy() }
        process = null
    }

    fun close() {
        stopProcessOnly()
    }

    companion object {
        private const val MAX_LINES = 600
    }
}
