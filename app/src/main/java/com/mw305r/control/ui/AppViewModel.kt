package com.mw305r.control.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mw305r.control.net.AccessInfo
import com.mw305r.control.net.BindingInfo
import com.mw305r.control.net.DeviceInfo
import com.mw305r.control.net.DhcpInfo
import com.mw305r.control.net.DmzInfo
import com.mw305r.control.net.GuestInfo
import com.mw305r.control.net.LanInfo
import com.mw305r.control.net.LogEntry
import com.mw305r.control.net.ParentalInfo
import com.mw305r.control.net.PortForward
import com.mw305r.control.net.RouterClient
import com.mw305r.control.net.RouterInfo
import com.mw305r.control.net.RouterRepository
import com.mw305r.control.net.UpnpInfo
import com.mw305r.control.net.WifiInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val busy: Boolean = false,
    /** True while the router answers live polls. */
    val reachable: Boolean = false,
    val error: String? = null,
    val modelMismatch: Boolean = false,
    val info: RouterInfo? = null,
    val lan: LanInfo? = null,
    val wifi: WifiInfo? = null,
    val guest: GuestInfo? = null,
    val dhcp: DhcpInfo? = null,
    val devices: List<DeviceInfo> = emptyList(),
    val access: AccessInfo? = null,
    val forwards: List<PortForward> = emptyList(),
    val dmz: DmzInfo? = null,
    val upnp: UpnpInfo? = null,
    val bindings: List<BindingInfo> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val parental: ParentalInfo? = null,
    val pingResult: String = "",
    val toast: String? = null,
    /** Hide devices the router has not seen for a while (they stay in the router's list). */
    val hideOffline: Boolean = false,
    /** (download, upload) bytes/s samples for the live chart, oldest first. */
    val speedHistory: List<Pair<Long, Long>> = emptyList(),
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("mw305r", 0)
    private var client: RouterClient? = null
    private var repo: RouterRepository? = null
    private var liveJob: Job? = null

    private val _state = MutableStateFlow(
        UiState(hideOffline = prefs.getBoolean("hideOffline", false))
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    val savedHost: String get() = prefs.getString("host", "192.168.1.1") ?: "192.168.1.1"
    val savedPassword: String get() = prefs.getString("password", "") ?: ""

    private sealed interface ConnectResult {
        data class Ok(val info: RouterInfo) : ConnectResult
        data class WrongModel(val model: String) : ConnectResult
    }

    fun connect(host: String, password: String, remember: Boolean) {
        if (_state.value.connecting) return
        _state.update { it.copy(connecting = true, error = null, modelMismatch = false) }
        val cleanHost = host.trim()
            .removePrefix("http://").removePrefix("https://")
            .trimEnd('/')
            .ifBlank { "192.168.1.1" }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val c = RouterClient(cleanHost, password)
                    c.login()
                    val r = RouterRepository(c)
                    val info = r.info()
                    if (!info.model.contains("MW305R", ignoreCase = true)) {
                        c.logout()
                        ConnectResult.WrongModel(info.model)
                    } else {
                        prefs.edit().putString("host", cleanHost).apply()
                        if (remember) prefs.edit().putString("password", password).apply()
                        else prefs.edit().remove("password").apply()
                        client = c
                        repo = r
                        ConnectResult.Ok(info)
                    }
                }
            }
            result.onSuccess { res ->
                when (res) {
                    is ConnectResult.Ok -> {
                        _state.update { it.copy(connected = true, connecting = false) }
                        refreshAll()
                        startLiveUpdates()
                    }
                    is ConnectResult.WrongModel -> _state.update {
                        it.copy(
                            connecting = false,
                            error = "This router is not a MW305R (found: ${res.model.ifBlank { "unknown" }}).",
                            modelMismatch = true,
                        )
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(connecting = false, error = e.message ?: "Connection failed") }
            }
        }
    }

    fun refreshAll() {
        val r = repo ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val info = r.info()
                    val lan = r.lan()
                    val wifi = r.wifi()
                    val guest = r.guest()
                    val dhcp = r.dhcp()
                    val devices = r.devices()
                    val access = r.accessControl()
                    val forwards = r.portForwards()
                    val dmz = r.dmz()
                    val upnp = r.upnp()
                    val bindings = r.bindings()
                    val parental = r.parental()
                    listOf(info, lan, wifi, guest, dhcp, devices, access, forwards, dmz, upnp, bindings, parental)
                }
            }
            res.onSuccess { list ->
                @Suppress("UNCHECKED_CAST")
                _state.update {
                    it.copy(
                        busy = false,
                        info = list[0] as RouterInfo,
                        lan = list[1] as LanInfo,
                        wifi = list[2] as WifiInfo,
                        guest = list[3] as GuestInfo,
                        dhcp = list[4] as DhcpInfo,
                        devices = list[5] as List<DeviceInfo>,
                        access = list[6] as AccessInfo,
                        forwards = list[7] as List<PortForward>,
                        dmz = list[8] as DmzInfo,
                        upnp = list[9] as UpnpInfo,
                        bindings = list[10] as List<BindingInfo>,
                        parental = list[11] as ParentalInfo,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(busy = false, toast = e.message ?: "Refresh failed") }
            }
        }
    }

    fun refreshDevices() {
        val r = repo ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { r.devices() to r.accessControl() } }
            res.onSuccess { (devices, access) ->
                _state.update { it.copy(devices = devices, access = access) }
            }
        }
    }

    /** Hides (or shows again) devices the router lists but no longer sees online. */
    fun setHideOffline(hide: Boolean) {
        prefs.edit().putBoolean("hideOffline", hide).apply()
        _state.update { it.copy(hideOffline = hide) }
    }

    // --------------------------------------------------------- live updates
    /** Polls link speed, uptime and the client list every 1.5 s (one request). */
    fun startLiveUpdates() {
        if (liveJob?.isActive == true) return
        if (repo == null) return
        liveJob = viewModelScope.launch {
            while (isActive) {
                val r = repo ?: break
                val st = _state.value
                if (st.busy || st.connecting) {
                    delay(700)
                    continue
                }
                val res = withContext(Dispatchers.IO) { runCatching { r.liveSnapshot() } }
                res.onSuccess { s ->
                    _state.update { cur ->
                        val base = cur.info ?: RouterInfo()
                        cur.copy(
                            reachable = true,
                            info = base.copy(
                                wanIp = s.link.wanIp,
                                gateway = s.link.gateway,
                                dns = s.link.dns,
                                online = s.link.online,
                                uptime = s.link.uptime,
                                rxRate = s.link.rxRate,
                                txRate = s.link.txRate,
                                rxBytes = s.link.rxBytes,
                                txBytes = s.link.txBytes,
                            ),
                            devices = s.devices,
                            access = s.access,
                            speedHistory = (cur.speedHistory + (s.link.rxRate to s.link.txRate))
                                .takeLast(40),
                        )
                    }
                }.onFailure {
                    _state.update { cur -> if (cur.reachable) cur.copy(reachable = false) else cur }
                }
                delay(1500)
            }
        }
    }

    fun stopLiveUpdates() {
        liveJob?.cancel()
        liveJob = null
    }

    fun saveWifi(ssid: String, password: String, enabled: Boolean, broadcast: Boolean) =
        action("WiFi saved") { it.setWifi(ssid, password, enabled, broadcast) }

    fun saveRadio(channel: Int, mode: Int, width: Int, power: Int, isolation: Boolean) =
        action("Wireless settings saved") { it.setRadio(channel, mode, width, power, isolation) }

    fun saveGuest(enabled: Boolean, ssid: String, password: String, lanAccess: Boolean,
                  upKbps: Int, downKbps: Int) =
        action("Guest network saved") { it.setGuest(enabled, ssid, password, lanAccess, upKbps, downKbps) }

    fun saveDhcp(enabled: Boolean, start: String, end: String, lease: Int, dns1: String, dns2: String) =
        action("DHCP saved") { it.setDhcp(enabled, start, end, lease, dns1, dns2) }

    fun blockDevice(mac: String, name: String) = action("Device blocked") { it.blockDevice(mac, name) }

    fun unblockDevice(mac: String) = action("Device unblocked") { it.unblockDevice(mac) }

    fun deleteRule(index: Int) = action("Rule deleted") { it.deleteAccessRule(index) }

    fun setAccessEnabled(enabled: Boolean, whitelist: Boolean) =
        action(if (enabled) "Access control on" else "Access control off") {
            it.setAccessEnabled(enabled, whitelist)
        }

    fun addForward(ip: String, port: Int, endPort: Int, protocol: Int) =
        action("Port forwarding added") { it.addPortForward(ip, port, endPort, protocol) }

    fun deleteForward(index: Int) = action("Port forwarding removed") { it.deletePortForward(index) }

    fun saveDmz(enabled: Boolean, ip: String) = action("DMZ saved") { it.setDmz(enabled, ip) }

    fun setUpnp(enabled: Boolean) = action(if (enabled) "UPnP enabled" else "UPnP disabled") { it.setUpnp(enabled) }

    fun addBinding(ip: String, mac: String, name: String) =
        action("Binding added") { it.addBinding(ip, mac, name) }

    fun deleteBinding(mac: String) = action("Binding removed") { it.deleteBinding(mac) }

    fun changePassword(old: String, new: String, onSuccess: () -> Unit = {}) =
        action("Admin password changed", onSuccess) {
            it.client.changePassword(old, new)
            if (prefs.contains("password")) prefs.edit().putString("password", new).apply()
        }

    fun reboot() {
        val r = repo ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val res = withContext(Dispatchers.IO) { runCatching { r.client.reboot() } }
            _state.update {
                if (res.isSuccess) it.copy(
                    busy = false,
                    reachable = false,
                    info = it.info?.copy(online = false, rxRate = 0, txRate = 0),
                    devices = emptyList(),
                    toast = "Router rebooting… reconnect in about a minute",
                ) else it.copy(
                    busy = false,
                    toast = res.exceptionOrNull()?.message ?: "Reboot failed",
                )
            }
        }
    }

    fun clearLogs() = action("Logs cleared") { it.clearLogs() }

    fun loadLogs() {
        val r = repo ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { r.logs() } }
            res.onSuccess { logs -> _state.update { it.copy(logs = logs) } }
                .onFailure { e -> _state.update { it.copy(toast = e.message) } }
        }
    }

    fun ping(target: String) {
        val r = repo ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, pingResult = "Running…") }
            val res = withContext(Dispatchers.IO) { runCatching { r.ping(target) } }
            res.onSuccess { out -> _state.update { it.copy(busy = false, pingResult = out) } }
                .onFailure { e -> _state.update { it.copy(busy = false, pingResult = e.message ?: "Failed") } }
        }
    }

    fun saveParental(enabled: Boolean, macs: List<String>) =
        action("Parental control saved") { it.setParental(enabled, macs) }

    fun clearPing() = _state.update { it.copy(pingResult = "") }

    fun logout() {
        stopLiveUpdates()
        val c = client
        client = null
        repo = null
        _state.value = UiState()
        if (c != null) viewModelScope.launch(Dispatchers.IO) { runCatching { c.logout() } }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }

    fun clearError() = _state.update { it.copy(error = null, modelMismatch = false) }

    private fun action(
        successMessage: String,
        onSuccess: (() -> Unit)? = null,
        block: (RouterRepository) -> Unit,
    ) {
        val r = repo ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val res = withContext(Dispatchers.IO) { runCatching { block(r) } }
            res.onSuccess {
                _state.update { it.copy(busy = false, toast = successMessage) }
                onSuccess?.invoke()
                refreshAll()
            }.onFailure { e ->
                _state.update { it.copy(busy = false, toast = e.message ?: "Failed") }
            }
        }
    }
}
