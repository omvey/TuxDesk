package com.example.vnc

import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * Standard RFB / VNC DES challenge-response authentication (RFC 6143 §7.2.2).
 * VNC reverses the bit order of each byte of the 8-byte DES key before encrypting
 * the 16-byte server challenge using DES/ECB/NoPadding.
 */
object VncCrypto {
    fun encryptChallenge(password: String, challenge: ByteArray): ByteArray {
        val keyBytes = ByteArray(8)
        val raw = password.toByteArray(Charsets.ISO_8859_1)
        val len = minOf(raw.size, 8)
        for (i in 0 until len) {
            keyBytes[i] = reverseBits(raw[i])
        }
        val cipher = Cipher.getInstance("DES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "DES"))
        return cipher.doFinal(challenge, 0, 16)
    }

    private fun reverseBits(value: Byte): Byte {
        var b = value.toInt() and 0xFF
        var out = 0
        repeat(8) {
            out = (out shl 1) or (b and 1)
            b = b ushr 1
        }
        return out.toByte()
    }
}
