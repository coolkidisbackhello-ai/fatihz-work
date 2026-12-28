package com.fatihz.work.proxy

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.proxyDataStore by preferencesDataStore(name = "fatihz_proxy_store")

class ProxyRepository(private val context: Context) {
    private val gson = Gson()
    private val keyList = stringPreferencesKey("proxy_list_json")
    private val keyActiveId = stringPreferencesKey("active_proxy_id")

    val proxies: Flow<List<ProxyConfig>> = context.proxyDataStore.data.map { prefs ->
        val json = prefs[keyList] ?: return@map emptyList()
        val type = object : TypeToken<List<ProxyConfig>>() {}.type
        runCatching { gson.fromJson<List<ProxyConfig>>(json, type) }.getOrDefault(emptyList())
    }

    val activeProxyId: Flow<String?> = context.proxyDataStore.data.map { it[keyActiveId] }

    suspend fun saveProxy(config: ProxyConfig) {
        context.proxyDataStore.edit { prefs ->
            val current = decode(prefs[keyList]).toMutableList()
            val idx = current.indexOfFirst { it.id == config.id }
            if (idx >= 0) current[idx] = config else current.add(config)
            prefs[keyList] = gson.toJson(current)
            prefs[keyActiveId] = config.id
        }
    }

    suspend fun deleteProxy(id: String) {
        context.proxyDataStore.edit { prefs ->
            val current = decode(prefs[keyList]).filterNot { it.id == id }
            prefs[keyList] = gson.toJson(current)
            if (prefs[keyActiveId] == id) {
                prefs[keyActiveId] = current.firstOrNull()?.id.orEmpty()
            }
        }
    }

    suspend fun setActiveProxy(id: String) {
        context.proxyDataStore.edit { it[keyActiveId] = id }
    }

    private fun decode(json: String?): List<ProxyConfig> {
        if (json.isNullOrBlank()) return emptyList()
        val type = object : TypeToken<List<ProxyConfig>>() {}.type
        return runCatching { gson.fromJson<List<ProxyConfig>>(json, type) }.getOrDefault(emptyList())
    }
}
