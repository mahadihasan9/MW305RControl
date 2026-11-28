package com.mw305r.control.net

data class RouterInfo(
    val model: String = "",
    val vendor: String = "",
    val firmware: String = "",
    val hardware: String = "",
    val wanIp: String = "",
    val gateway: String = "",
    val dns: List<String> = emptyList(),
    val online: Boolean = false,
    val uptime: Long = 0,
    val rxRate: Long = 0,
    val txRate: Long = 0,
    val rxBytes: Long = 0,
    val txBytes: Long = 0,
)

data class WifiInfo(
    val enabled: Boolean = false,
    val ssid: String = "",
    val password: String = "",
    val broadcast: Boolean = true,
    val security: Boolean = true,
    val channel: Int = 0,
    val mode: Int = 0,
    val width: Int = 0,
    val power: Int = 1,
    val isolation: Boolean = false,
)

data class GuestInfo(
    val enabled: Boolean = false,
    val ssid: String = "",
    val password: String = "",
    val security: Boolean = false,
    val lanAccess: Boolean = false,
    val upKbps: Int = 0,
    val downKbps: Int = 0,
)

data class DhcpInfo(
    val enabled: Boolean = false,
    val start: String = "",
    val end: String = "",
    val leaseMinutes: Int = 120,
    val gateway: String = "",
    val dns1: String = "",
    val dns2: String = "",
)

data class LanInfo(val ip: String = "", val mask: String = "")

data class DeviceInfo(
    val name: String = "",
    val ip: String = "",
    val mac: String = "",
    val online: Boolean = false,
    val blocked: Boolean = false,
    val upRate: Long = 0,
    val downRate: Long = 0,
)

data class AccessHost(
    val index: Int = 0,
    val name: String = "",
    val mac: String = "",
    val isIp: Boolean = false,
    val ipStart: String = "",
    val ipEnd: String = "",
)

data class AccessRule(
    val index: Int = 0,
    val name: String = "",
    val hostIndex: Int = -1,
    val target: Int = 0,
    val schedule: Int = 0,
)

data class AccessInfo(
    val enabled: Boolean = false,
    val whitelist: Boolean = false,
    val hosts: List<AccessHost> = emptyList(),
    val rules: List<AccessRule> = emptyList(),
)

data class PortForward(
    val index: Int = 0,
    val enabled: Boolean = false,
    val localIp: String = "",
    val remoteIp: String = "",
    val localPort: Int = 0,
    val openStart: Int = 0,
    val openEnd: Int = 0,
    val protocol: Int = 0,
)

data class DmzInfo(val enabled: Boolean = false, val client: String = "0.0.0.0")

data class UpnpMapping(
    val extPort: String = "",
    val intPort: String = "",
    val protocol: String = "",
    val client: String = "",
    val desc: String = "",
    val enabled: Boolean = false,
)

data class UpnpInfo(val enabled: Boolean = false, val mappings: List<UpnpMapping> = emptyList())

data class BindingInfo(
    val index: Int = 0,
    val name: String = "",
    val mac: String = "",
    val ip: String = "",
    val bound: Boolean = false,
)

data class LogEntry(
    val time: String = "",
    val level: String = "",
    val message: String = "",
)

data class ParentalInfo(
    val enabled: Boolean = false,
    val devices: List<DeviceInfo> = emptyList(),
)

/** One lightweight poll of the changing blocks (link status, devices, access control). */
data class LiveSnapshot(
    val link: RouterInfo = RouterInfo(),
    val devices: List<DeviceInfo> = emptyList(),
    val access: AccessInfo = AccessInfo(),
)
