package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily

data class ExtraKeyItem(
    val label: String,
    val id: String,
    val isActive: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun TermuxExtraKeysBar(
    ctrlActive: Boolean,
    altActive: Boolean,
    onEsc: () -> Unit,
    onTab: () -> Unit,
    onToggleCtrl: () -> Unit,
    onToggleAlt: () -> Unit,
    onArrowUp: () -> Unit,
    onArrowDown: () -> Unit,
    onArrowLeft: () -> Unit = {},
    onArrowRight: () -> Unit = {},
    onSymbol: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keys = listOf(
        ExtraKeyItem("ESC", "esc", onClick = onEsc),
        ExtraKeyItem("TAB", "tab", onClick = onTab),
        ExtraKeyItem("CTRL", "ctrl", isActive = ctrlActive, onClick = onToggleCtrl),
        ExtraKeyItem("ALT", "alt", isActive = altActive, onClick = onToggleAlt),
        ExtraKeyItem("↑", "up", onClick = onArrowUp),
        ExtraKeyItem("↓", "down", onClick = onArrowDown),
        ExtraKeyItem("←", "left", onClick = onArrowLeft),
        ExtraKeyItem("→", "right", onClick = onArrowRight),
        ExtraKeyItem("/", "slash") { onSymbol("/") },
        ExtraKeyItem("-", "dash") { onSymbol("-") },
        ExtraKeyItem("|", "pipe") { onSymbol("|") },
        ExtraKeyItem("~", "tilde") { onSymbol("~") },
        ExtraKeyItem("$", "dollar") { onSymbol("$") },
        ExtraKeyItem("_", "underscore") { onSymbol("_") },
        ExtraKeyItem("&&", "and") { onSymbol(" && ") },
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        keys.forEach { key ->
            val bgColor = if (key.isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
            val fgColor = if (key.isActive) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(bgColor)
                    .border(
                        width = 0.5.dp,
                        color = if (key.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(6.dp),
                    )
                    .clickable(onClick = key.onClick)
                    .height(34.dp)
                    .padding(horizontal = 11.dp)
                    .testTag("extra_key_${key.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = key.label,
                    color = fgColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (key.isActive) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
