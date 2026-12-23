package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class TuxDeskRepository(context: Context) {
    private val dao = TuxDeskDatabase.getInstance(context).dao()
    private val prefs = context.getSharedPreferences("tuxdesk_prefs", Context.MODE_PRIVATE)

    val vncProfiles: Flow<List<VncProfileEntity>> = dao.observeVncProfiles()
    val snippets: Flow<List<CommandSnippetEntity>> = dao.observeSnippets()

    suspend fun ensureSeeded() {
        if (dao.countVncProfiles() == 0) {
            dao.insertVncProfile(
                VncProfileEntity(
                    name = "Termux XFCE4 (Local)",
                    host = "127.0.0.1",
                    port = 5901,
                    password = "",
                    preferredTrackpad = true,
                    notes = "Run start-xfce.sh inside Termux or PRoot-Distro (Debian/Ubuntu) to start TigerVNC on :1",
                )
            )
            dao.insertVncProfile(
                VncProfileEntity(
                    name = "Localhost Display :2",
                    host = "127.0.0.1",
                    port = 5902,
                    password = "",
                    preferredTrackpad = true,
                    notes = "Alternate VNC display port (5902)",
                )
            )
        }
        if (dao.countSnippets() == 0) {
            val defaults = listOf(
                CommandSnippetEntity(label = "SysInfo", command = "sh \$HOME/sysinfo.sh", category = "System"),
                CommandSnippetEntity(label = "List Home", command = "ls -la \$HOME", category = "Files"),
                CommandSnippetEntity(label = "Kernel", command = "uname -a", category = "System"),
                CommandSnippetEntity(label = "Disk", command = "df -h", category = "System"),
                CommandSnippetEntity(label = "Memory", command = "cat /proc/meminfo | head -n 8", category = "System"),
                CommandSnippetEntity(label = "Processes", command = "ps -A | head -n 25", category = "System"),
                CommandSnippetEntity(label = "IP / Net", command = "ip addr 2>/dev/null || ifconfig 2>/dev/null", category = "Network"),
                CommandSnippetEntity(label = "XFCE Script", command = "cat \$HOME/scripts/install-termux-xfce.sh", category = "XFCE"),
                CommandSnippetEntity(label = "Env Vars", command = "env | sort", category = "System"),
            )
            defaults.forEach { dao.insertSnippet(it) }
        }
    }

    suspend fun saveProfile(profile: VncProfileEntity): Long {
        return if (profile.id == 0L) {
            dao.insertVncProfile(profile)
        } else {
            dao.updateVncProfile(profile)
            profile.id
        }
    }

    suspend fun deleteProfile(profile: VncProfileEntity) {
        dao.deleteVncProfile(profile)
    }

    suspend fun markProfileConnected(id: Long) {
        dao.markProfileConnected(id, System.currentTimeMillis())
    }

    suspend fun addSnippet(label: String, command: String, category: String = "Custom") {
        dao.insertSnippet(CommandSnippetEntity(label = label, command = command, category = category))
    }

    suspend fun deleteSnippet(snippet: CommandSnippetEntity) {
        dao.deleteSnippet(snippet)
    }

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, true)
    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    }

    fun getTerminalFontSizeSp(): Float = prefs.getFloat(KEY_TERM_FONT_SIZE, 12.5f)
    fun setTerminalFontSizeSp(size: Float) {
        prefs.edit().putFloat(KEY_TERM_FONT_SIZE, size.coerceIn(9f, 20f)).apply()
    }

    fun isTrackpadDefault(): Boolean = prefs.getBoolean(KEY_TRACKPAD_DEFAULT, true)
    fun setTrackpadDefault(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TRACKPAD_DEFAULT, enabled).apply()
    }

    companion object {
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_TERM_FONT_SIZE = "term_font_size"
        private const val KEY_TRACKPAD_DEFAULT = "trackpad_default"
    }
}
