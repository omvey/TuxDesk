package com.example.terminal

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class TerminalManager(
    private val homeDir: File,
    private val scope: CoroutineScope,
) {
    private var nextSessionId = 1
    private val _sessions = MutableStateFlow<List<ShellSession>>(emptyList())
    val sessions: StateFlow<List<ShellSession>> = _sessions.asStateFlow()

    private val _activeSessionId = MutableStateFlow(1)
    val activeSessionId: StateFlow<Int> = _activeSessionId.asStateFlow()

    init {
        createSession()
    }

    fun createSession(): ShellSession {
        val id = nextSessionId++
        val session = ShellSession(
            id = id,
            initialTitle = "tty$id",
            homeDir = homeDir,
            scope = scope,
        )
        _sessions.value = _sessions.value + session
        _activeSessionId.value = id
        return session
    }

    fun selectSession(id: Int) {
        if (_sessions.value.any { it.id == id }) {
            _activeSessionId.value = id
        }
    }

    fun closeSession(id: Int) {
        val current = _sessions.value
        if (current.size <= 1) {
            current.firstOrNull()?.clearBuffer()
            return
        }
        val target = current.find { it.id == id } ?: return
        target.close()
        val remaining = current.filterNot { it.id == id }
        _sessions.value = remaining
        if (_activeSessionId.value == id) {
            _activeSessionId.value = remaining.last().id
        }
    }

    fun getActiveSession(): ShellSession? {
        return _sessions.value.find { it.id == _activeSessionId.value } ?: _sessions.value.firstOrNull()
    }

    fun closeAll() {
        _sessions.value.forEach { it.close() }
        _sessions.value = emptyList()
    }
}
