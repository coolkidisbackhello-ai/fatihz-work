package com.fatihz.work.proxy

import java.util.UUID

data class ProxyConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Proxy Baru",
    val host: String = "",
    val port: Int = 1080,
    val username: String = "",
    val password: String = ""
)
