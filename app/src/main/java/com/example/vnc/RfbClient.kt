package com.example.vnc

import android.graphics.Bitmap
import android.os.SystemClock
import com.example.data.PortProbeResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket

sealed class VncConnectionState {
    data object Disconnected : VncConnectionState()
    data class Connecting(val host: String, val port: Int, val stage: String) : VncConnectionState()
    data class Connected(
        val host: String,
        val port: Int,
        val desktopName: String,
        val width: Int,
        val height: Int,
        val serverVersion: String,
        val frameVersion: Long = 0L,
        val bytesReceivedKb: Long = 0L,
    ) : VncConnectionState()
    data class Error(val host: String, val port: Int, val message: String) : VncConnectionState()
}

private sealed class RfbOutgoing {
    data class Pointer(val x: Int, val y: Int, val mask: Int) : RfbOutgoing()
    data class Key(val keysym: Int, val down: Boolean) : RfbOutgoing()
    data class CutText(val text: String) : RfbOutgoing()
    data class UpdateRequest(val incremental: Boolean, val w: Int, val h: Int) : RfbOutgoing()
}

class RfbClient(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow<VncConnectionState>(VncConnectionState.Disconnected)
    val state: StateFlow<VncConnectionState> = _state.asStateFlow()

    @Volatile
    var framebuffer: Bitmap? = null
        private set

    private var socket: Socket? = null
    private var readerJob: Job? = null
    private var writerJob: Job? = null
    private var outgoingChannel: Channel<RfbOutgoing>? = null

    private var pixelBuffer: IntArray = IntArray(0)
    private var fbWidth = 0
    private var fbHeight = 0
    private var totalBytesReceived = 0L
    private var frameCounter = 0L
    private val fbLock = Any()

    suspend fun probePort(host: String, port: Int): PortProbeResult = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        val start = SystemClock.elapsedRealtime()
        var s: Socket? = null
        try {
            s = Socket()
            s.soTimeout = 2500
            s.connect(InetSocketAddress(cleanHost, port), 2500)
            val latency = SystemClock.elapsedRealtime() - start
            val bannerBuf = ByteArray(12)
            val read = runCatching { s.getInputStream().read(bannerBuf) }.getOrDefault(-1)
            val banner = if (read > 0) String(bannerBuf, 0, read, Charsets.US_ASCII).trim() else ""
            val msg = if (banner.startsWith("RFB")) {
                "VNC server ready ($banner)"
            } else {
                "TCP port open (${latency}ms)"
            }
            PortProbeResult(reachable = true, latencyMs = latency, banner = banner, message = msg)
        } catch (e: Exception) {
            PortProbeResult(
                reachable = false,
                message = "No VNC server listening on $cleanHost:$port"
            )
        } finally {
            runCatching { s?.close() }
        }
    }

    fun connect(host: String, port: Int, password: String) {
        disconnect()
        val cleanHost = host.trim()
        _state.value = VncConnectionState.Connecting(cleanHost, port, "Opening TCP socket...")

        readerJob = scope.launch(Dispatchers.IO) {
            try {
                val sock = Socket()
                sock.tcpNoDelay = true
                sock.soTimeout = 15000
                sock.connect(InetSocketAddress(cleanHost, port), 6000)
                socket = sock

                val input = DataInputStream(BufferedInputStream(sock.getInputStream(), 65536))
                val output = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), 16384))

                // 1. ProtocolVersion handshake
                _state.value = VncConnectionState.Connecting(cleanHost, port, "Negotiating RFB protocol...")
                val versionBytes = ByteArray(12)
                input.readFully(versionBytes)
                val serverVerStr = String(versionBytes, Charsets.US_ASCII)
                if (!serverVerStr.startsWith("RFB ")) {
                    throw IllegalStateException("Host is not a VNC/RFB server: ${serverVerStr.trim()}")
                }
                val serverMinor = serverVerStr.substring(8, 11).toIntOrNull() ?: 3
                val useMinor = when {
                    serverMinor >= 8 -> 8
                    serverMinor >= 7 -> 7
                    else -> 3
                }
                val clientVer = String.format("RFB 003.%03d\n", useMinor)
                output.write(clientVer.toByteArray(Charsets.US_ASCII))
                output.flush()

                // 2. Security handshake
                _state.value = VncConnectionState.Connecting(cleanHost, port, "Authenticating...")
                val chosenSec = if (useMinor == 3) {
                    val sec = input.readInt()
                    if (sec == 0) {
                        val reasonLen = input.readInt().coerceIn(0, 512)
                        val reason = ByteArray(reasonLen).also { input.readFully(it) }
                        throw IllegalStateException(String(reason, Charsets.UTF_8))
                    }
                    sec
                } else {
                    val numTypes = input.readUnsignedByte()
                    if (numTypes == 0) {
                        val reasonLen = input.readInt().coerceIn(0, 512)
                        val reason = ByteArray(reasonLen).also { input.readFully(it) }
                        throw IllegalStateException(String(reason, Charsets.UTF_8))
                    }
                    val types = ByteArray(numTypes).also { input.readFully(it) }
                    val pick = when {
                        types.contains(1.toByte()) -> 1
                        types.contains(2.toByte()) -> 2
                        else -> throw IllegalStateException("Unsupported VNC auth type(s): ${types.joinToString()}")
                    }
                    output.writeByte(pick)
                    output.flush()
                    pick
                }

                when (chosenSec) {
                    1 -> {
                        if (useMinor >= 8) {
                            val secResult = input.readInt()
                            if (secResult != 0) throw IllegalStateException("Security handshake failed")
                        }
                    }
                    2 -> {
                        val challenge = ByteArray(16)
                        input.readFully(challenge)
                        val response = VncCrypto.encryptChallenge(password, challenge)
                        output.write(response)
                        output.flush()
                        val secResult = input.readInt()
                        if (secResult != 0) {
                            val reason = if (useMinor >= 8 && input.available() >= 4) {
                                val len = input.readInt().coerceIn(0, 512)
                                String(ByteArray(len).also { input.readFully(it) }, Charsets.UTF_8)
                            } else {
                                "Authentication failed (check VNC password)"
                            }
                            throw IllegalStateException(reason)
                        }
                    }
                    else -> throw IllegalStateException("Unsupported security type: $chosenSec")
                }

                // 3. ClientInit (shared = 1)
                output.writeByte(1)
                output.flush()

                // 4. ServerInit
                val initW = input.readUnsignedShort().coerceIn(1, 4096)
                val initH = input.readUnsignedShort().coerceIn(1, 4096)
                val pf = ByteArray(16)
                input.readFully(pf)
                val nameLen = input.readInt().coerceIn(0, 1024)
                val nameBytes = ByteArray(nameLen)
                input.readFully(nameBytes)
                val desktopName = String(nameBytes, Charsets.UTF_8).ifBlank { "Linux Desktop" }

                allocateFramebuffer(initW, initH)

                // 5. Request 32-bit TrueColor RGBX pixel format
                output.writeByte(0) // SetPixelFormat
                output.write(ByteArray(3)) // padding
                output.writeByte(32) // bits-per-pixel
                output.writeByte(24) // depth
                output.writeByte(0) // big-endian = false (little endian)
                output.writeByte(1) // true-colour = true
                output.writeShort(255) // red-max
                output.writeShort(255) // green-max
                output.writeShort(255) // blue-max
                output.writeByte(16) // red-shift
                output.writeByte(8) // green-shift
                output.writeByte(0) // blue-shift
                output.write(ByteArray(3)) // padding

                // 6. SetEncodings: CopyRect (1), Raw (0), DesktopSize (-223)
                output.writeByte(2)
                output.writeByte(0)
                output.writeShort(3)
                output.writeInt(1) // CopyRect
                output.writeInt(0) // Raw
                output.writeInt(-223) // DesktopSize pseudo-encoding
                output.flush()

                val channel = Channel<RfbOutgoing>(capacity = Channel.UNLIMITED)
                outgoingChannel = channel

                _state.value = VncConnectionState.Connected(
                    host = cleanHost,
                    port = port,
                    desktopName = desktopName,
                    width = fbWidth,
                    height = fbHeight,
                    serverVersion = serverVerStr.trim(),
                )

                // Start writer coroutine
                writerJob = scope.launch(Dispatchers.IO) {
                    for (msg in channel) {
                        when (msg) {
                            is RfbOutgoing.Pointer -> {
                                output.writeByte(5)
                                output.writeByte(msg.mask)
                                output.writeShort(msg.x.coerceIn(0, maxOf(0, fbWidth - 1)))
                                output.writeShort(msg.y.coerceIn(0, maxOf(0, fbHeight - 1)))
                            }
                            is RfbOutgoing.Key -> {
                                output.writeByte(4)
                                output.writeByte(if (msg.down) 1 else 0)
                                output.writeShort(0)
                                output.writeInt(msg.keysym)
                            }
                            is RfbOutgoing.CutText -> {
                                val bytes = msg.text.toByteArray(Charsets.ISO_8859_1)
                                output.writeByte(6)
                                output.write(ByteArray(3))
                                output.writeInt(bytes.size)
                                output.write(bytes)
                            }
                            is RfbOutgoing.UpdateRequest -> {
                                output.writeByte(3)
                                output.writeByte(if (msg.incremental) 1 else 0)
                                output.writeShort(0)
                                output.writeShort(0)
                                output.writeShort(msg.w)
                                output.writeShort(msg.h)
                            }
                        }
                        output.flush()
                    }
                }

                // Request initial full frame
                channel.trySend(RfbOutgoing.UpdateRequest(incremental = false, w = fbWidth, h = fbHeight))
                sock.soTimeout = 0

                // 7. Server-to-client message loop
                while (isActive && !sock.isClosed) {
                    val msgType = input.readUnsignedByte()
                    when (msgType) {
                        0 -> { // FramebufferUpdate
                            input.readUnsignedByte() // padding
                            val numRects = input.readUnsignedShort()
                            var modified = false
                            for (r in 0 until numRects) {
                                val rx = input.readUnsignedShort()
                                val ry = input.readUnsignedShort()
                                val rw = input.readUnsignedShort()
                                val rh = input.readUnsignedShort()
                                val enc = input.readInt()
                                when (enc) {
                                    0 -> { // Raw
                                        readRawRect(input, rx, ry, rw, rh)
                                        modified = true
                                    }
                                    1 -> { // CopyRect
                                        val srcX = input.readUnsignedShort()
                                        val srcY = input.readUnsignedShort()
                                        copyRect(srcX, srcY, rx, ry, rw, rh)
                                        modified = true
                                    }
                                    -223 -> { // DesktopSize pseudo-encoding
                                        allocateFramebuffer(rw.coerceIn(1, 4096), rh.coerceIn(1, 4096))
                                        modified = true
                                    }
                                    else -> {
                                        throw IllegalStateException("Unsupported encoding $enc from server")
                                    }
                                }
                            }
                            if (modified) {
                                syncBitmapAndNotify(cleanHost, port, desktopName, serverVerStr.trim())
                            }
                            delay(24)
                            channel.trySend(RfbOutgoing.UpdateRequest(incremental = true, w = fbWidth, h = fbHeight))
                        }
                        1 -> { // SetColourMapEntries (skip)
                            input.readUnsignedByte()
                            input.readUnsignedShort()
                            val n = input.readUnsignedShort()
                            input.skipBytes(n * 6)
                        }
                        2 -> { /* Bell */ }
                        3 -> { // ServerCutText (skip payload)
                            input.skipBytes(3)
                            val len = input.readInt().coerceIn(0, 1024 * 1024)
                            input.skipBytes(len)
                        }
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    _state.value = VncConnectionState.Error(
                        host = cleanHost,
                        port = port,
                        message = e.message ?: "Connection failed"
                    )
                }
            } finally {
                closeSocketOnly()
            }
        }
    }

    private fun allocateFramebuffer(w: Int, h: Int) {
        synchronized(fbLock) {
            fbWidth = w
            fbHeight = h
            pixelBuffer = IntArray(w * h)
            framebuffer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        }
    }

    private fun readRawRect(input: DataInputStream, rx: Int, ry: Int, rw: Int, rh: Int) {
        val rowBytes = ByteArray(rw * 4)
        synchronized(fbLock) {
            val w = fbWidth
            val h = fbHeight
            val buf = pixelBuffer
            for (row in 0 until rh) {
                input.readFully(rowBytes)
                totalBytesReceived += rowBytes.size
                val dy = ry + row
                if (dy < 0 || dy >= h) continue
                val rowStart = dy * w
                for (col in 0 until rw) {
                    val dx = rx + col
                    if (dx < 0 || dx >= w) continue
                    val off = col * 4
                    val b = rowBytes[off].toInt() and 0xFF
                    val g = rowBytes[off + 1].toInt() and 0xFF
                    val r = rowBytes[off + 2].toInt() and 0xFF
                    buf[rowStart + dx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
    }

    private fun copyRect(srcX: Int, srcY: Int, dstX: Int, dstY: Int, rw: Int, rh: Int) {
        synchronized(fbLock) {
            val w = fbWidth
            val h = fbHeight
            val buf = pixelBuffer
            val temp = IntArray(rw * rh)
            for (row in 0 until rh) {
                val sy = (srcY + row).coerceIn(0, h - 1)
                for (col in 0 until rw) {
                    val sx = (srcX + col).coerceIn(0, w - 1)
                    temp[row * rw + col] = buf[sy * w + sx]
                }
            }
            for (row in 0 until rh) {
                val dy = dstY + row
                if (dy < 0 || dy >= h) continue
                for (col in 0 until rw) {
                    val dx = dstX + col
                    if (dx < 0 || dx >= w) continue
                    buf[dy * w + dx] = temp[row * rw + col]
                }
            }
        }
    }

    private fun syncBitmapAndNotify(host: String, port: Int, desktopName: String, serverVer: String) {
        synchronized(fbLock) {
            framebuffer?.setPixels(pixelBuffer, 0, fbWidth, 0, 0, fbWidth, fbHeight)
            frameCounter++
        }
        _state.update {
            VncConnectionState.Connected(
                host = host,
                port = port,
                desktopName = desktopName,
                width = fbWidth,
                height = fbHeight,
                serverVersion = serverVer,
                frameVersion = frameCounter,
                bytesReceivedKb = totalBytesReceived / 1024L,
            )
        }
    }

    fun sendPointer(x: Int, y: Int, buttonMask: Int) {
        outgoingChannel?.trySend(RfbOutgoing.Pointer(x, y, buttonMask))
    }

    fun sendKey(keysym: Int, down: Boolean) {
        outgoingChannel?.trySend(RfbOutgoing.Key(keysym, down))
    }

    fun sendKeyTap(keysym: Int) {
        sendKey(keysym, true)
        sendKey(keysym, false)
    }

    fun sendText(text: String) {
        text.forEach { ch ->
            val ks = VncKeysyms.forChar(ch)
            sendKey(ks, true)
            sendKey(ks, false)
        }
    }

    fun sendClipboard(text: String) {
        outgoingChannel?.trySend(RfbOutgoing.CutText(text))
    }

    fun requestFullRefresh() {
        if (fbWidth > 0 && fbHeight > 0) {
            outgoingChannel?.trySend(RfbOutgoing.UpdateRequest(incremental = false, w = fbWidth, h = fbHeight))
        }
    }

    private fun closeSocketOnly() {
        outgoingChannel?.close()
        outgoingChannel = null
        writerJob?.cancel()
        writerJob = null
        runCatching { socket?.close() }
        socket = null
    }

    fun disconnect() {
        readerJob?.cancel()
        readerJob = null
        closeSocketOnly()
        totalBytesReceived = 0L
        _state.value = VncConnectionState.Disconnected
    }
}
