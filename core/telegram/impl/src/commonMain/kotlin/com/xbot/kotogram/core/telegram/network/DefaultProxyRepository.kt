package com.xbot.kotogram.core.telegram.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.core.telegram.network.ProxyServerStatus.Available
import com.xbot.kotogram.core.telegram.network.ProxyServerStatus.Checking
import com.xbot.kotogram.core.telegram.network.ProxyServerStatus.NotAvailable
import io.xbot.tdlib.api.PingProxy
import io.xbot.tdlib.api.Proxy
import io.xbot.tdlib.api.ProxyTypeWeb
import io.xbot.tdlib.api.TdJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.seconds

internal class DefaultProxyRepository(
    appScope: CoroutineScope,
    private val preferences: DataStore<Preferences>,
    private val appClient: AppClient,
    override val areProxiesSupported: Boolean,
    private val webProxyCarrierHost: WebProxyCarrierHost?,
) : ProxyRepository {
    val current: StateFlow<ProxySettings?> = preferences.data
        .map { decode(it[PROXY_SETTINGS]) }
        .stateIn(appScope, SharingStarted.Eagerly, null)

    override val proxySettings: Flow<ProxySettings> = current.filterNotNull()

    override suspend fun areWebProxiesSupported(): Boolean =
        areProxiesSupported && webProxyCarrierHost?.isSupported() == true

    override suspend fun updateProxySettings(transform: (ProxySettings) -> ProxySettings) {
        preferences.edit {
            it[PROXY_SETTINGS] =
                TdJson.encodeToString(ProxySettings.serializer(), transform(decode(it[PROXY_SETTINGS])))
        }
    }

    // Adapted from TelegramCore's ProxyServersStatuses: one ping a server, and none for a web proxy.
    override fun serverStatuses(servers: Flow<List<Proxy>>): Flow<Map<Proxy, ProxyServerStatus>> = channelFlow {
        val mutex = Mutex()
        val statuses = LinkedHashMap<Proxy, ProxyServerStatus>()
        val pings = HashMap<Proxy, Job>()
        servers.collect { list ->
            val pinged = list.filterTo(LinkedHashSet()) { it.type !is ProxyTypeWeb }
            mutex.withLock {
                (pings.keys - pinged).forEach { proxy ->
                    pings.remove(proxy)?.cancel()
                    statuses.remove(proxy)
                }
                (pinged - pings.keys).forEach { proxy ->
                    statuses[proxy] = Checking
                    pings[proxy] = launch {
                        val status = ping(proxy)
                        mutex.withLock {
                            statuses[proxy] = status
                            send(statuses.toMap())
                        }
                    }
                }
                send(statuses.toMap())
            }
        }
    }

    private suspend fun ping(proxy: Proxy): ProxyServerStatus = if (areProxiesSupported) {
        appClient.send(PingProxy(proxy)).fold({ NotAvailable }, { Available(it.seconds.seconds) })
    } else {
        NotAvailable
    }

    private fun decode(json: String?): ProxySettings = json?.let {
        try {
            TdJson.decodeFromString(ProxySettings.serializer(), it)
        } catch (e: IllegalArgumentException) {
            Logger.e(e) { "The stored proxy settings can't be read; they start over" }
            null
        }
    } ?: ProxySettings()

    private companion object {
        val PROXY_SETTINGS = stringPreferencesKey("proxy_settings")
    }
}
