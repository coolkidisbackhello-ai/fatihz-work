package com.fatihz.work.proxy

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object IpChecker {

    suspend fun fetchDirectPublicIp(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val conn = (URL("https://api.ipify.org").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
            }
            val ip = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText().trim() }
            conn.disconnect()
            Result.success(ip)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchIpViaSocks5(config: ProxyConfig): Result<String> = withContext(Dispatchers.IO) {
        try {
            Socks5Client.openTunnel(config, "api.ipify.org", 80, 8000).use { socket ->
                val req = "GET / HTTP/1.1\r\nHost: api.ipify.org\r\nConnection: close\r\n\r\n"
                socket.getOutputStream().write(req.toByteArray(Charsets.US_ASCII))
                socket.getOutputStream().flush()
                val raw = socket.getInputStream().bufferedReader().readText()
                val body = raw.substringAfter("\r\n\r\n").trim()
                if (body.isBlank()) Result.failure(IllegalStateException("Respons IP kosong"))
                else Result.success(body.lines().last().trim())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
