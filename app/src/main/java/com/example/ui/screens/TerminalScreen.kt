package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.example.data.CommandSnippetEntity
import com.example.terminal.AnsiParser
import com.example.terminal.TerminalLineKind
import com.example.terminal.TerminalManager
import com.example.ui.components.TermuxExtraKeysBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TuxAmber
import com.example.ui.theme.TuxCyan
import com.example.ui.theme.TuxGreen
import com.example.ui.theme.TuxRed
import com.example.ui.theme.TuxTextPrimaryDark
import com.example.ui.theme.TuxTextSecondaryDark
import com.example.ui.theme.XfceTerminalBg

@Composable
fun TerminalScreen(
    terminalManager: TerminalManager,
    snippets: List<CommandSnippetEntity>,
    fontSizeSp: Float,
) {
    val sessions by terminalManager.sessions.collectAsStateWithLifecycle()
    val activeSessionId by terminalManager.activeSessionId.collectAsStateWithLifecycle()
    val activeSession = sessions.find { it.id == activeSessionId } ?: sessions.firstOrNull()

    if (activeSession == null) return

    val sessionState by activeSession.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    var inputText by remember(activeSession.id) { mutableStateOf("") }
    var ctrlActive by remember { mutableStateOf(false) }
    var altActive by remember { mutableStateOf(false) }
    var historyCursor by remember(activeSession.id) { mutableIntStateOf(-1) }

    LaunchedEffect(sessionState.lines.size, activeSession.id) {
        if (sessionState.lines.isNotEmpty()) {
            listState.animateScrollToItem(sessionState.lines.lastIndex)
        }
    }

    fun submitCommand(raw: String) {
        val cmd = if (ctrlActive && raw.length == 1) {
            ctrlActive = false
            when (raw.lowercase()) {
                "c" -> {
                    activeSession.sendCtrlC()
                    return
                }
                "d" -> {
                    activeSession.sendCtrlD()
                    return
                }
                "l" -> {
                    activeSession.clearBuffer()
                    return
                }
                else -> raw
            }
        } else {
            ctrlActive = false
            altActive = false
            raw
        }
        historyCursor = -1
        inputText = ""
        activeSession.executeCommand(cmd)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(XfceTerminalBg)
            .imePadding()
    ) {
        // Multi-tab session header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101620))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                sessions.forEach { sess ->
                    val selected = sess.id == activeSession.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) Color(0xFF1E2D40) else Color(0xFF141C27))
                            .border(
                                0.75.dp,
                                if (selected) TuxCyan.copy(alpha = 0.7f) else Color(0xFF233044),
                                RoundedCornerShape(8.dp),
                            )
                            .clickable { terminalManager.selectSession(sess.id) }
                            .padding(start = 10.dp, end = if (sessions.size > 1) 4.dp else 10.dp, top = 6.dp, bottom = 6.dp)
                            .testTag("terminal_tab_${sess.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "tty${sess.id}",
                            color = if (selected) TuxCyan else TuxTextSecondaryDark,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                        )
                        if (sessions.size > 1) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close tty${sess.id}",
                                tint = TuxTextSecondaryDark,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { terminalManager.closeSession(sess.id) },
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = { terminalManager.createSession() },
                modifier = Modifier.testTag("terminal_new_tab_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.terminal_new_tab),
                    tint = TuxCyan,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = { activeSession.sendCtrlC() },
                modifier = Modifier.testTag("terminal_ctrl_c_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.StopCircle,
                    contentDescription = stringResource(R.string.terminal_ctrl_c),
                    tint = TuxAmber,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(
                onClick = { activeSession.clearBuffer() },
                modifier = Modifier.testTag("terminal_clear_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = stringResource(R.string.terminal_clear),
                    tint = TuxTextSecondaryDark,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // Quick snippets strip
        if (snippets.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D1219))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                snippets.forEach { snippet ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF172130))
                            .border(0.5.dp, Color(0xFF28374C), RoundedCornerShape(6.dp))
                            .clickable { activeSession.executeCommand(snippet.command) }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = snippet.label,
                            color = TuxGreen,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFF1C2736), thickness = 0.75.dp)

        // Terminal Scrollback Output
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            items(sessionState.lines, key = { it.id }) { line ->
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
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp + 4.5f).sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (sessionState.isRunningCommand) {
                item {
                    Text(
                        text = "[running... tap ^C to interrupt]",
                        color = TuxAmber,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        // Prompt Input Line
        HorizontalDivider(color = Color(0xFF1F2D40), thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E141C))
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${sessionState.shortCwd} $ ",
                color = if (sessionState.lastExitCode == 0) TuxGreen else TuxRed,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicTextField(
                value = inputText,
                onValueChange = { value ->
                    if (ctrlActive && value.length == 1) {
                        submitCommand(value)
                    } else {
                        inputText = value
                    }
                },
                singleLine = true,
                textStyle = TextStyle(
                    color = TuxTextPrimaryDark,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                ),
                cursorBrush = SolidColor(TuxCyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submitCommand(inputText) }),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .testTag("terminal_command_input"),
                decorationBox = { inner ->
                    Box {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "enter shell command",
                                color = TuxTextSecondaryDark.copy(alpha = 0.55f),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                            )
                        }
                        inner()
                    }
                },
            )
            IconButton(
                onClick = { submitCommand(inputText) },
                modifier = Modifier.testTag("terminal_send_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Run command",
                    tint = TuxCyan,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // Termux Extra Keys Bar
        TermuxExtraKeysBar(
            ctrlActive = ctrlActive,
            altActive = altActive,
            onEsc = {
                ctrlActive = false
                altActive = false
                inputText = ""
            },
            onTab = {
                inputText = activeSession.completeInput(inputText)
            },
            onToggleCtrl = { ctrlActive = !ctrlActive },
            onToggleAlt = { altActive = !altActive },
            onArrowUp = {
                if (sessionState.history.isNotEmpty()) {
                    val idx = if (historyCursor == -1) sessionState.history.lastIndex
                    else (historyCursor - 1).coerceAtLeast(0)
                    historyCursor = idx
                    inputText = sessionState.history[idx]
                }
            },
            onArrowDown = {
                if (historyCursor != -1) {
                    val idx = historyCursor + 1
                    if (idx >= sessionState.history.size) {
                        historyCursor = -1
                        inputText = ""
                    } else {
                        historyCursor = idx
                        inputText = sessionState.history[idx]
                    }
                }
            },
            onSymbol = { sym ->
                inputText += sym
            },
        )
    }
}
