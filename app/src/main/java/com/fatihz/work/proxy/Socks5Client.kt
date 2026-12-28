package com.fatihz.work.proxy

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Implementasi protokol SOCKS5 (RFC 1928) + Username/Password Auth (RFC 1929).
 */
object Socks5Client {

    suspend fun testConnection(config: ProxyConfig, timeoutMs: Int = 7000): Result<Long> =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                openTunnel(config, "api.ipify.org", 80, timeoutMs).use { _ ->
                    val rtt = System.currentTimeMillis() - start
                    Result.success(rtt)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun openTunnel(config: ProxyConfig, targetHost: String, targetPort: Int, timeoutMs: Int = 8000): Socket {
        val socket = Socket()
        socket.soTimeout = timeoutMs
        socket.connect(InetSocketAddress(config.host, config.port), timeoutMs)

        val out: OutputStream = socket.getOutputStream()
        val input = DataInputStream(socket.getInputStream())

        val hasAuth = config.username.isNotBlank() || config.password.isNotBlank()
        if (hasAuth) {
            out.write(byteArrayOf(0x05, 0x02, 0x00, 0x02))
        } else {
            out.write(byteArrayOf(0x05, 0x01, 0x00))
        }
        out.flush()

        val ver = input.readUnsignedByte()
        val method = input.readUnsignedByte()
        if (ver != 0x05) throw IllegalStateException("Bukan server SOCKS5 (ver=$ver)")

        if (method == 0x02) {
            val userBytes = config.username.toByteArray(Charsets.UTF_8)
            val passBytes = config.password.toByteArray(Charsets.UTF_8)
            val authReq = ByteArray(3 + userBytes.size + passBytes.size)
            authReq[0] = 0x01
            authReq[1] = userBytes.size.toByte()
            System.arraycopy(userBytes, 0, authReq, 2, userBytes.size)
            authReq[2 + userBytes.size] = passBytes.size.toByte()
            System.arraycopy(passBytes, 0, authReq, 3 + userBytes.size, passBytes.size)
            out.write(authReq)
            out.flush()

            val authVer = input.readUnsignedByte()
            val authStatus = input.readUnsignedByte()
            if (authVer != 0x01 || authStatus != 0x00) {
                socket.close()
                throw IllegalStateException("Autentikasi SOCKS5 gagal (status=$authStatus)")
            }
        } else if (method != 0x00) {
            socket.close()
            throw IllegalStateException("Metode autentikasi SOCKS5 tidak didukung ($method)")
        }

        val hostBytes = targetHost.toByteArray(Charsets.UTF_8)
        val req = ByteArray(7 + hostBytes.size)
        req[0] = 0x05
        req[1] = 0x01 // CONNECT
        req[2] = 0x00 // RSV
        req[3] = 0x03 // DOMAINNAME
        req[4] = hostBytes.size.toByte()
        System.arraycopy(hostBytes, 0, req, 5, hostBytes.size)
        req[5 + hostBytes.size] = ((targetPort ushr 8) and 0xFF).toByte()
        req[6 + hostBytes.size] = (targetPort and 0xFF).toByte()
        out.write(req)
        out.flush()

        val repVer = input.readUnsignedByte()
        val repCode = input.readUnsignedByte()
        input.readUnsignedByte() // RSV
        val atyp = input.readUnsignedByte()
        if (repVer != 0x05 || repCode != 0x00) {
            socket.close()
            throw IllegalStateException("SOCKS5 CONNECT gagal (rep=$repCode)")
        }

        when (atyp) {
            0x01 -> input.skipBytes(4)
            0x03 -> input.skipBytes(input.readUnsignedByte())
            0x04 -> input.skipBytes(16)
        }
        input.skipBytes(2)
        return socket
    }
}
