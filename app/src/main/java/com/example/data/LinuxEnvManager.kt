package com.example.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale

class LinuxEnvManager(private val context: Context) {
    val rootDir: File = File(context.filesDir, "linux")
    val homeDir: File = File(rootDir, "home/tux")
    val desktopDir: File = File(homeDir, "Desktop")
    val documentsDir: File = File(homeDir, "Documents")
    val picturesDir: File = File(homeDir, "Pictures")
    val scriptsDir: File = File(homeDir, "scripts")
    val etcDir: File = File(rootDir, "etc")
    val tmpDir: File = File(rootDir, "tmp")

    fun bootstrap() {
        listOf(homeDir, desktopDir, documentsDir, picturesDir, scriptsDir, etcDir, tmpDir).forEach {
            if (!it.exists()) it.mkdirs()
        }

        writeIfMissing(
            File(homeDir, ".bashrc"),
            """
            # TuxDesk Shell Profile
            export USER=tux
            export HOSTNAME=tuxdesk-android
            export HOME="${homeDir.absolutePath}"
            export TERM=xterm-256color
            export LANG=en_US.UTF-8
            alias ll='ls -la'
            alias la='ls -a'
            alias cls='clear'
            alias sysinfo='sh ${homeDir.absolutePath}/sysinfo.sh'
            """.trimIndent() + "\n"
        )

        writeIfMissing(
            File(homeDir, "sysinfo.sh"),
            """
            #!/system/bin/sh
            echo "=== TuxDesk Linux Environment ==="
            echo "User     : tux@tuxdesk-android"
            echo "Home     : ${homeDir.absolutePath}"
            echo "Kernel   : $(uname -srmo 2>/dev/null || uname -a)"
            echo "Shell    : /system/bin/sh"
            echo "Memory   :"
            head -n 3 /proc/meminfo 2>/dev/null
            echo "Storage  :"
            df -h "${context.filesDir.absolutePath}" 2>/dev/null | tail -n 1
            """.trimIndent() + "\n",
            executable = true
        )

        writeIfMissing(
            File(scriptsDir, "install-termux-xfce.sh"),
            TERMUX_INSTALL_SCRIPT,
            executable = true
        )

        writeIfMissing(
            File(scriptsDir, "start-xfce.sh"),
            TERMUX_START_XFCE_SCRIPT,
            executable = true
        )

        writeIfMissing(
            File(scriptsDir, "stop-xfce.sh"),
            TERMUX_STOP_XFCE_SCRIPT,
            executable = true
        )

        writeIfMissing(
            File(desktopDir, "WELCOME.txt"),
            """
            Welcome to TuxDesk XFCE4 Workstation!

            1. Local XFCE4 Mode runs directly on Android's Linux kernel:
               - xfce4-terminal: real /system/bin/sh sessions
               - Thunar: browse & edit real files in ${homeDir.absolutePath}
               - Mousepad: real text & shell script editor
               - Task Manager: live /proc/meminfo, CPU, storage & network

            2. Live Full Linux XFCE4 via VNC (RFB 3.8):
               - Open Terminal or System -> XFCE4 Setup Guide
               - Run scripts/install-termux-xfce.sh inside Termux
               - Start TigerVNC with: sh start-xfce.sh
               - Connect TuxDesk VNC Viewer to 127.0.0.1:5901
            """.trimIndent() + "\n"
        )

        writeIfMissing(
            File(documentsDir, "notes.md"),
            """
            # Linux Quick Reference

            - `ls -la` : list all files with permissions
            - `sh sysinfo.sh` : inspect kernel, memory, storage
            - `cat /proc/meminfo` : raw Linux kernel memory info
            - `ps -A` : list visible running processes
            - `ip addr` : inspect network interfaces
            """.trimIndent() + "\n"
        )
    }

    private fun writeIfMissing(file: File, content: String, executable: Boolean = false) {
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            file.writeText(content)
            if (executable) {
                file.setExecutable(true, false)
            }
        }
    }

    fun listDirectory(path: String): List<LinuxFileEntry> {
        val dir = File(path)
        val children = dir.listFiles() ?: return emptyList()
        return children
            .map { file ->
                LinuxFileEntry(
                    name = file.name,
                    path = file.absolutePath,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isFile) file.length() else 0L,
                    lastModifiedMs = file.lastModified(),
                    canRead = file.canRead(),
                    canWrite = file.canWrite(),
                    isHidden = file.name.startsWith("."),
                )
            }
            .sortedWith(compareByDescending<LinuxFileEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    fun readTextFile(path: String): Result<String> = runCatching {
        val file = File(path)
        require(file.exists() && file.isFile) { "File not found: $path" }
        require(file.length() <= 512 * 1024) { "File too large to edit (>512 KB)" }
        file.readText()
    }

    fun writeTextFile(path: String, content: String): Result<Unit> = runCatching {
        val file = File(path)
        file.parentFile?.mkdirs()
        file.writeText(content)
    }

    fun createFile(parentPath: String, name: String): Result<File> = runCatching {
        val safeName = name.trim().replace('/', '_')
        require(safeName.isNotEmpty()) { "Name cannot be empty" }
        val file = File(parentPath, safeName)
        if (!file.exists()) {
            file.createNewFile()
        }
        file
    }

    fun createDirectory(parentPath: String, name: String): Result<File> = runCatching {
        val safeName = name.trim().replace('/', '_')
        require(safeName.isNotEmpty()) { "Folder name cannot be empty" }
        val dir = File(parentPath, safeName)
        check(dir.mkdirs() || dir.exists()) { "Could not create folder" }
        dir
    }

    fun deleteEntry(path: String): Result<Unit> = runCatching {
        val target = File(path)
        if (target.isDirectory) target.deleteRecursively() else target.delete()
    }

    fun readTelemetry(): SystemTelemetry {
        val memInfo = readMemInfo()
        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
        val freeBytes = statFs.availableBlocksLong * statFs.blockSizeLong

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val ips = mutableListOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        addr.hostAddress?.let { ips.add("${iface.name}: $it") }
                    }
                }
            }
        }

        val uptimeSec = SystemClock.elapsedRealtime() / 1000L
        val days = uptimeSec / 86400
        val hours = (uptimeSec % 86400) / 3600
        val mins = (uptimeSec % 3600) / 60
        val uptimeStr = buildString {
            if (days > 0) append("${days}d ")
            append(String.format(Locale.ROOT, "%02dh %02dm", hours, mins))
        }

        val termuxInstalled = runCatching {
            context.packageManager.getPackageInfo("com.termux", 0)
            true
        }.getOrElse {
            File("/data/data/com.termux").exists()
        }

        val kernel = System.getProperty("os.version") ?: "Linux"
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"

        return SystemTelemetry(
            kernelVersion = "Linux $kernel",
            architecture = abi,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidRelease = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            cpuCores = Runtime.getRuntime().availableProcessors(),
            ramTotalMb = memInfo.first / 1024L,
            ramAvailableMb = memInfo.second / 1024L,
            storageTotalGb = totalBytes / (1024.0 * 1024.0 * 1024.0),
            storageFreeGb = freeBytes / (1024.0 * 1024.0 * 1024.0),
            batteryPercent = batteryPct,
            isCharging = isCharging,
            ipAddresses = ips,
            uptimeFormatted = uptimeStr,
            termuxInstalled = termuxInstalled,
            homeDirPath = homeDir.absolutePath,
        )
    }

    private fun readMemInfo(): Pair<Long, Long> {
        var totalKb = 0L
        var availableKb = 0L
        runCatching {
            File("/proc/meminfo").useLines { lines ->
                lines.forEach { line ->
                    when {
                        line.startsWith("MemTotal:") -> {
                            totalKb = line.filter { it.isDigit() }.toLongOrNull() ?: 0L
                        }
                        line.startsWith("MemAvailable:") -> {
                            availableKb = line.filter { it.isDigit() }.toLongOrNull() ?: 0L
                        }
                    }
                }
            }
        }
        return totalKb to availableKb
    }

    companion object {
        val TERMUX_INSTALL_SCRIPT = """
            #!/data/data/com.termux/files/usr/bin/bash
            # Run this inside Termux to install full XFCE4 + TigerVNC
            pkg update -y && pkg upgrade -y
            pkg install -y x11-repo
            pkg install -y xfce4 xfce4-terminal tigervnc dbus proot-distro

            # Configure VNC startup for XFCE4
            mkdir -p ~/.vnc
            cat > ~/.vnc/xstartup << 'EOF'
            #!/data/data/com.termux/files/usr/bin/bash
            unset SESSION_MANAGER
            unset DBUS_SESSION_BUS_ADDRESS
            dbus-launch --exit-with-session startxfce4 &
            EOF
            chmod +x ~/.vnc/xstartup

            # Set password once with: vncpasswd
            echo "Done! Run 'vncpasswd' then 'sh start-xfce.sh'"
            echo "Then connect TuxDesk VNC Viewer to 127.0.0.1:5901"
        """.trimIndent() + "\n"

        val TERMUX_START_XFCE_SCRIPT = """
            #!/data/data/com.termux/files/usr/bin/bash
            export DISPLAY=:1
            vncserver -kill :1 2>/dev/null
            vncserver :1 -geometry 1280x720 -depth 24 -localhost yes
            echo "XFCE4 VNC server listening on 127.0.0.1:5901"
        """.trimIndent() + "\n"

        val TERMUX_STOP_XFCE_SCRIPT = """
            #!/data/data/com.termux/files/usr/bin/bash
            vncserver -kill :1
            echo "XFCE4 VNC display :1 stopped."
        """.trimIndent() + "\n"

        val PROOT_DEBIAN_SCRIPT = """
            # Optional: Full Debian Bookworm XFCE4 via proot-distro in Termux
            pkg install -y proot-distro
            proot-distro install debian
            proot-distro login debian -- bash -c "
              apt update && apt install -y xfce4 xfce4-goodies tigervnc-standalone-server dbus-x11 firefox-esr
              mkdir -p ~/.vnc
              echo '#!/bin/sh\nunset SESSION_MANAGER\nexec startxfce4' > ~/.vnc/xstartup
              chmod +x ~/.vnc/xstartup
              vncserver :1 -geometry 1280x720 -depth 24 -localhost no
            "
        """.trimIndent()
    }
}
