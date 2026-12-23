package com.example.terminal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

object AnsiParser {
    private val ansiRegex = Regex("""\u001B\[([0-9;]*)m""")

    private val standardColors = listOf(
        Color(0xFF21262D), // 0 black
        Color(0xFFF85149), // 1 red
        Color(0xFF3FB950), // 2 green
        Color(0xFFD29922), // 3 yellow
        Color(0xFF58A6FF), // 4 blue
        Color(0xFFBC8CFF), // 5 magenta
        Color(0xFF39C5CF), // 6 cyan
        Color(0xFFC9D1D9), // 7 white
    )

    private val brightColors = listOf(
        Color(0xFF6E7681), // 8 bright black
        Color(0xFFFF7B72), // 9 bright red
        Color(0xFF56D364), // 10 bright green
        Color(0xFFE3B341), // 11 bright yellow
        Color(0xFF79C0FF), // 12 bright blue
        Color(0xFFD2A8FF), // 13 bright magenta
        Color(0xFF56D4DD), // 14 bright cyan
        Color(0xFFF0F6FC), // 15 bright white
    )

    fun parse(input: String, defaultColor: Color = Color(0xFFE6EDF3)): AnnotatedString {
        // Strip non-SGR control sequences safely
        val cleaned = input.replace(Regex("""\u001B\[[0-9;?]*[A-HJKSTf]"""), "")
        if (!cleaned.contains('\u001B')) {
            return AnnotatedString(cleaned, SpanStyle(color = defaultColor))
        }

        return buildAnnotatedString {
            var lastIndex = 0
            var fg = defaultColor
            var bg: Color? = null
            var bold = false
            var italic = false
            var underline = false

            fun currentStyle(): SpanStyle = SpanStyle(
                color = fg,
                background = bg ?: Color.Transparent,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None,
            )

            ansiRegex.findAll(cleaned).forEach { match ->
                if (match.range.first > lastIndex) {
                    val segment = cleaned.substring(lastIndex, match.range.first)
                    pushStyle(currentStyle())
                    append(segment)
                    pop()
                }

                val paramsStr = match.groupValues[1]
                val params = if (paramsStr.isEmpty()) listOf(0)
                else paramsStr.split(';').mapNotNull { it.toIntOrNull() }

                var i = 0
                while (i < params.size) {
                    when (val code = params[i]) {
                        0 -> {
                            fg = defaultColor
                            bg = null
                            bold = false
                            italic = false
                            underline = false
                        }
                        1 -> bold = true
                        3 -> italic = true
                        4 -> underline = true
                        22 -> bold = false
                        23 -> italic = false
                        24 -> underline = false
                        39 -> fg = defaultColor
                        49 -> bg = null
                        in 30..37 -> fg = standardColors[code - 30]
                        in 90..97 -> fg = brightColors[code - 90]
                        in 40..47 -> bg = standardColors[code - 40]
                        in 100..107 -> bg = brightColors[code - 100]
                        38 -> {
                            if (i + 2 < params.size && params[i + 1] == 5) {
                                fg = color256(params[i + 2])
                                i += 2
                            } else if (i + 4 < params.size && params[i + 1] == 2) {
                                fg = Color(params[i + 2].coerceIn(0, 255), params[i + 3].coerceIn(0, 255), params[i + 4].coerceIn(0, 255))
                                i += 4
                            }
                        }
                        48 -> {
                            if (i + 2 < params.size && params[i + 1] == 5) {
                                bg = color256(params[i + 2])
                                i += 2
                            } else if (i + 4 < params.size && params[i + 1] == 2) {
                                bg = Color(params[i + 2].coerceIn(0, 255), params[i + 3].coerceIn(0, 255), params[i + 4].coerceIn(0, 255))
                                i += 4
                            }
                        }
                    }
                    i++
                }
                lastIndex = match.range.last + 1
            }

            if (lastIndex < cleaned.length) {
                pushStyle(currentStyle())
                append(cleaned.substring(lastIndex))
                pop()
            }
        }
    }

    private fun color256(index: Int): Color = when (index) {
        in 0..7 -> standardColors[index]
        in 8..15 -> brightColors[index - 8]
        in 16..231 -> {
            val n = index - 16
            val r = (n / 36) * 51
            val g = ((n % 36) / 6) * 51
            val b = (n % 6) * 51
            Color(r, g, b)
        }
        in 232..255 -> {
            val v = (index - 232) * 10 + 8
            Color(v, v, v)
        }
        else -> Color(0xFFE6EDF3)
    }
}
