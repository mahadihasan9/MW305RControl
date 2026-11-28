package com.mw305r.control.net

class RouterRepository(val client: RouterClient) {

    // ---------------------------------------------------------------- info
    fun info(): RouterInfo {
        val blocks = client.read(0, 23).associateBy { it.id }
        val dev = blocks[0]
        return parseLink(blocks[23]).copy(
            model = dev?.str("modelName") ?: "",
            vendor = dev?.str("facturer") ?: "",
            firmware = dev?.str("softVer")?.trim() ?: "",
            hardware = dev?.str("hardVer")?.trim() ?: "",
        )
    }

    private fun parseLink(link: Block?): RouterInfo = RouterInfo(
        wanIp = link?.str("ip") ?: "",
        gateway = link?.str("gateway") ?: "",
        dns = link?.allStrings("dns")?.filter { it.isNotBlank() } ?: emptyList(),
        online = link?.str("status") == "1",
        uptime = link?.str("upTime")?.toLongOrNull() ?: 0,
        rxRate = link?.str("inRates")?.toLongOrNull() ?: 0,
        txRate = link?.str("outRates")?.toLongOrNull() ?: 0,
        rxBytes = link?.str("inOctets")?.toLongOrNull() ?: 0,
        txBytes = link?.str("outOctets")?.toLongOrNull() ?: 0,
    )

    /** One request for the data that changes in real time. */
    fun liveSnapshot(): LiveSnapshot {
        val blocks = client.read(13, 23, 31).associateBy { it.id }
        val access = blocks[31]?.let { parseAccess(it) } ?: AccessInfo()
        return LiveSnapshot(
            link = parseLink(blocks[23]),
            devices = blocks[13]?.let { parseDevices(it, access) } ?: emptyList(),
            access = access,
        )
    }

    fun lan(): LanInfo {
        val b = client.read(4).firstOrNull() ?: return LanInfo()
        return LanInfo(b.str("ip"), b.str("mask"))
    }

    // ---------------------------------------------------------------- wifi
    fun wifi(): WifiInfo {
        val blocks = client.read(32, 33).associateBy { it.id }
        val basic = blocks[32]
        val main = blocks[33]
        return WifiInfo(
            enabled = main?.str("bEnable") == "1",
            ssid = main?.str("cSsid") ?: "",
            password = main?.str("cPskSecret") ?: "",
            broadcast = main?.str("bBcastSsid") == "1",
            security = main?.str("bSecurityEnable") == "1",
            channel = basic?.str("uChannel")?.toIntOrNull() ?: 0,
            mode = basic?.str("uBgnMode")?.toIntOrNull() ?: 0,
            width = basic?.str("uChannelWidth")?.toIntOrNull() ?: 0,
            power = basic?.str("uPower")?.toIntOrNull() ?: 1,
            isolation = basic?.str("bIsolationEnabled") == "1",
        )
    }

    fun setWifi(
        ssid: String? = null,
        password: String? = null,
        enabled: Boolean? = null,
        broadcast: Boolean? = null,
    ) {
        val main = mutableMapOf<String, Any?>()
        ssid?.let { main["cSsid"] = it }
        password?.takeIf { it.isNotBlank() }?.let {
            main["cPskSecret"] = it
            main["bSecurityEnable"] = 1
        }
        enabled?.let { main["bEnable"] = if (it) 1 else 0 }
        broadcast?.let { main["bBcastSsid"] = if (it) 1 else 0 }
        if (main.isNotEmpty()) client.write(33, main)
    }

    fun setRadio(channel: Int? = null, mode: Int? = null, width: Int? = null,
                power: Int? = null, isolation: Boolean? = null) {
        val f = mutableMapOf<String, Any?>()
        channel?.let { f["uChannel"] = it }
        mode?.let { f["uBgnMode"] = it }
        width?.let { f["uChannelWidth"] = it }
        power?.let { f["uPower"] = it }
        isolation?.let { f["bIsolationEnabled"] = if (it) 1 else 0 }
        if (f.isNotEmpty()) client.write(32, f)
    }

    fun guest(): GuestInfo {
        val b = client.read(35).firstOrNull() ?: return GuestInfo()
        return GuestInfo(
            enabled = b.str("bEnable") == "1",
            ssid = b.str("cSsid"),
            password = b.str("cPskSecret"),
            security = b.str("bSecurityEnable") == "1",
            lanAccess = b.str("bLanAccess") == "1",
            upKbps = b.str("uMaxUploadSpeed").toIntOrNull() ?: 0,
            downKbps = b.str("uMaxDownloadSpeed").toIntOrNull() ?: 0,
        )
    }

    fun setGuest(
        enabled: Boolean? = null,
        ssid: String? = null,
        password: String? = null,
        lanAccess: Boolean? = null,
        upKbps: Int? = null,
        downKbps: Int? = null,
    ) {
        val f = mutableMapOf<String, Any?>()
        enabled?.let { f["bEnable"] = if (it) 1 else 0 }
        ssid?.let { f["cSsid"] = it }
        password?.takeIf { it.isNotBlank() }?.let {
            f["cPskSecret"] = it
            f["bSecurityEnable"] = 1
        }
        lanAccess?.let { f["bLanAccess"] = if (it) 1 else 0 }
        upKbps?.let { f["uMaxUploadSpeed"] = it }
        downKbps?.let { f["uMaxDownloadSpeed"] = it }
        if (f.isNotEmpty()) client.write(35, f)
    }

    // ---------------------------------------------------------------- dhcp
    fun dhcp(): DhcpInfo {
        val b = client.read(8).firstOrNull() ?: return DhcpInfo()
        val dns = b.allStrings("dns")
        return DhcpInfo(
            enabled = b.str("enable") == "1",
            start = b.str("poolStart"),
            end = b.str("poolEnd"),
            leaseMinutes = b.str("leaseTime").toIntOrNull() ?: 120,
            gateway = b.str("gateway"),
            dns1 = dns.getOrElse(0) { "" },
            dns2 = dns.getOrElse(1) { "" },
        )
    }

    fun setDhcp(
        enabled: Boolean? = null,
        start: String? = null,
        end: String? = null,
        leaseMinutes: Int? = null,
        dns1: String? = null,
        dns2: String? = null,
    ) {
        val f = mutableMapOf<String, Any?>()
        enabled?.let { f["enable"] = if (it) 1 else 0 }
        start?.let { f["poolStart"] = it }
        end?.let { f["poolEnd"] = it }
        leaseMinutes?.let { f["leaseTime"] = it }
        if (dns1 != null || dns2 != null) {
            f["dns"] = mapOf(
                0 to dns1.orEmpty().ifBlank { "0.0.0.0" },
                1 to dns2.orEmpty().ifBlank { "0.0.0.0" },
            )
        }
        if (f.isNotEmpty()) client.write(8, f)
    }

    // ------------------------------------------------------------- devices
    fun devices(): List<DeviceInfo> {
        val b = client.read(13).firstOrNull() ?: return emptyList()
        return parseDevices(b, accessControl())
    }

    private fun parseDevices(b: Block, ac: AccessInfo): List<DeviceInfo> {
        val blockedMacs = mutableSetOf<String>()
        if (ac.enabled && !ac.whitelist) {
            val byIndex = ac.hosts.associate { it.index to it.mac.uppercase() }
            ac.rules.filter { it.target == 0 && it.schedule == 0 }
                .forEach { r -> byIndex[r.hostIndex]?.let { blockedMacs.add(it) } }
        }
        val ips = b.arr("ip")
        val macs = b.arr("mac")
        val names = b.arr("name")
        val online = b.arr("online")
        val ups = b.arr("up")
        val downs = b.arr("down")
        val result = mutableListOf<DeviceInfo>()
        for (i in ips.keys.sorted()) {
            val mac = macs[i] ?: ""
            if (mac.isBlank() || mac == "00-00-00-00-00-00") continue
            result.add(
                DeviceInfo(
                    name = names[i]?.ifBlank { "-" } ?: "-",
                    ip = ips[i] ?: "",
                    mac = mac,
                    online = online[i] == "1",
                    blocked = blockedMacs.contains(mac.uppercase()),
                    upRate = ups[i]?.toLongOrNull() ?: 0,
                    downRate = downs[i]?.toLongOrNull() ?: 0,
                )
            )
        }
        return result.sortedWith(
            compareByDescending<DeviceInfo> { it.online }.thenBy { ipKey(it.ip) }
        )
    }

    /** Keeps the device list in a stable order between polls. */
    private fun ipKey(ip: String): Long =
        ip.split('.').fold(0L) { acc, part -> acc * 256 + (part.toLongOrNull() ?: 0) }

    // ------------------------------------------------------- access control
    fun accessControl(): AccessInfo {
        val b = client.read(31).firstOrNull() ?: return AccessInfo()
        return parseAccess(b)
    }

    private fun parseAccess(b: Block): AccessInfo {
        val hosts = mutableListOf<AccessHost>()
        for (i in b.arr("hMac").keys.sorted()) {
            val mac = b.arr("hMac")[i] ?: ""
            val name = b.arr("hName")[i] ?: ""
            if (mac == "00-00-00-00-00-00" && name.isBlank()) continue
            hosts.add(
                AccessHost(
                    index = i,
                    name = name,
                    mac = mac,
                    isIp = b.arr("hIsIp")[i] == "1",
                    ipStart = b.arr("hIpStart")[i] ?: "",
                    ipEnd = b.arr("hIpEnd")[i] ?: "",
                )
            )
        }
        val rules = mutableListOf<AccessRule>()
        for (i in b.arr("rName").keys.sorted()) {
            val name = b.arr("rName")[i] ?: ""
            if (name.isBlank()) continue
            rules.add(
                AccessRule(
                    index = i,
                    name = name,
                    hostIndex = b.arr("rHost")[i]?.toIntOrNull() ?: -1,
                    target = b.arr("rTarget")[i]?.toIntOrNull() ?: 0,
                    schedule = b.arr("rSchedule")[i]?.toIntOrNull() ?: 0,
                )
            )
        }
        return AccessInfo(
            enabled = b.str("bhavEnable") == "1",
            whitelist = b.str("bhavRule") == "1",
            hosts = hosts,
            rules = rules,
        )
    }

    fun setAccessEnabled(enabled: Boolean, whitelist: Boolean = false) {
        client.write(31, mapOf("bhavEnable" to if (enabled) 1 else 0,
            "bhavRule" to if (whitelist) 1 else 0))
    }

    fun blockDevice(mac: String, name: String) {
        val norm = mac.uppercase().replace(":", "-")
        var ac = accessControl()
        var host = ac.hosts.firstOrNull { it.mac.uppercase() == norm }
        if (host == null) {
            client.instr("advanced bm host -add name:${enc(name.ifBlank { norm })} " +
                "ip:0 ips:0.0.0.0 ipe:0.0.0.0 mac:$norm")
            ac = accessControl()
            host = ac.hosts.firstOrNull { it.mac.uppercase() == norm }
                ?: throw RouterException("Could not add host")
        }
        val hasRule = ac.rules.any { it.hostIndex == host.index && it.target == 0 && it.schedule == 0 }
        if (!hasRule) {
            client.instr("advanced bm rule -add name:${enc("block " + name.ifBlank { norm })} " +
                "host:${host.index} targ:0 sche:0")
        }
        client.write(31, mapOf("bhavEnable" to 1, "bhavRule" to 0))
    }

    fun unblockDevice(mac: String) {
        val norm = mac.uppercase().replace(":", "-")
        var ac = accessControl()
        val first = ac.hosts.firstOrNull { it.mac.uppercase() == norm } ?: return
        ac.rules.filter { it.hostIndex == first.index }
            .sortedByDescending { it.index }
            .forEach { client.instr("advanced bm rule -delete index:${it.index}") }
        ac = accessControl()
        val host = ac.hosts.firstOrNull { it.mac.uppercase() == norm }
        if (host != null) client.instr("advanced bm host -delete index:${host.index}")
        if (accessControl().rules.isEmpty()) client.write(31, mapOf("bhavEnable" to 0))
    }

    fun deleteAccessRule(ruleIndex: Int) {
        client.instr("advanced bm rule -delete index:$ruleIndex")
    }

    // ------------------------------------------------------ port forwarding
    fun portForwards(): List<PortForward> {
        val b = client.read(21).firstOrNull() ?: return emptyList()
        val ips = b.arr("vsLclIp")
        val result = mutableListOf<PortForward>()
        for (i in ips.keys.sorted()) {
            val ip = ips[i] ?: ""
            if (ip.isBlank() || ip == "0.0.0.0") continue
            result.add(
                PortForward(
                    index = i,
                    enabled = b.arr("vsEntryEnable")[i] == "1",
                    localIp = ip,
                    remoteIp = b.arr("vsRmtIp")[i] ?: "",
                    localPort = b.arr("vsLclPort")[i]?.toIntOrNull() ?: 0,
                    openStart = b.arr("vsOpenPortS")[i]?.toIntOrNull() ?: 0,
                    openEnd = b.arr("vsOpenPortE")[i]?.toIntOrNull() ?: 0,
                    protocol = b.arr("vsPtc")[i]?.toIntOrNull() ?: 0,
                )
            )
        }
        return result
    }

    fun addPortForward(localIp: String, port: Int, endPort: Int, protocol: Int, enabled: Boolean = true) {
        val p = if (endPort > 0) endPort else port
        client.instr("forward vs -add lip:$localIp lport:$port start:$port end:$p ptc:$protocol valid")
        if (!enabled) {
            val list = portForwards()
            list.lastOrNull()?.let {
                client.write(21, mapOf("vsEntryEnable" to mapOf(it.index to 0)))
            }
        }
    }

    fun deletePortForward(index: Int) {
        client.instr("forward vs -delete index:$index")
    }

    // --------------------------------------------------------------- dmz/upnp
    fun dmz(): DmzInfo {
        val b = client.read(18).firstOrNull() ?: return DmzInfo()
        return DmzInfo(b.str("dmzEnable") == "1", b.str("dmzClient"))
    }

    fun setDmz(enabled: Boolean, clientIp: String) {
        client.write(18, mapOf("dmzEnable" to if (enabled) 1 else 0, "dmzClient" to clientIp))
    }

    fun upnp(): UpnpInfo {
        val blocks = client.read(19, 20).associateBy { it.id }
        val cfg = blocks[19]
        val map = blocks[20]
        val list = mutableListOf<UpnpMapping>()
        if (map != null) {
            val count = map.str("num").toIntOrNull() ?: 0
            for (i in 0 until count) {
                val ext = map.arr("extPort")[i] ?: ""
                if (ext.isBlank() || ext == "0") continue
                list.add(
                    UpnpMapping(
                        extPort = ext,
                        intPort = map.arr("intPort")[i] ?: "",
                        protocol = map.arr("ptc")[i] ?: "",
                        client = map.arr("client")[i] ?: "",
                        desc = map.arr("desc")[i] ?: "",
                        enabled = map.arr("enabled")[i] == "1",
                    )
                )
            }
        }
        return UpnpInfo(cfg?.str("igdEnable") == "1", list)
    }

    fun setUpnp(enabled: Boolean) {
        client.write(19, mapOf("igdEnable" to if (enabled) 1 else 0))
    }

    // ---------------------------------------------------------- ip/mac bind
    fun bindings(): List<BindingInfo> {
        val b = client.read(12).firstOrNull() ?: return emptyList()
        val macs = b.arr("mac")
        val result = mutableListOf<BindingInfo>()
        for (i in macs.keys.sorted()) {
            val mac = macs[i] ?: ""
            val ip = b.arr("ip")[i] ?: ""
            if (mac.isBlank() || mac == "00-00-00-00-00-00") continue
            result.add(
                BindingInfo(
                    index = i,
                    name = b.arr("name")[i] ?: "",
                    mac = mac,
                    ip = ip,
                    bound = b.arr("bindEntry")[i] == "1",
                )
            )
        }
        return result
    }

    fun addBinding(ip: String, mac: String, name: String) {
        client.instr("main staMgt -add bind ip:$ip mac:${mac.uppercase().replace(":", "-")} " +
            "name:${enc(name)}")
    }

    fun deleteBinding(mac: String) {
        client.instr("main staMgt -delete bind mac:${mac.uppercase().replace(":", "-")}")
    }

    // ----------------------------------------------------------- logs / diag
    fun logs(): List<LogEntry> {
        val b = client.read(2).firstOrNull() ?: return emptyList()
        val count = b.str("num").toIntOrNull() ?: 0
        val levels = b.arr("level")
        val days = b.arr("days")
        val hours = b.arr("hours")
        val mins = b.arr("mins")
        val secs = b.arr("secs")
        val msgs = b.arr("msg")
        val list = mutableListOf<LogEntry>()
        for (i in 0 until count) {
            val time = "day ${days[i] ?: "0"}  %02d:%02d:%02d".format(
                hours[i]?.toIntOrNull() ?: 0,
                mins[i]?.toIntOrNull() ?: 0,
                secs[i]?.toIntOrNull() ?: 0,
            )
            val level = when (levels[i]?.toIntOrNull()) {
                0 -> "EXCEPTION"
                1 -> "ERROR"
                2 -> "WARNING"
                3 -> "INFO"
                else -> "DEBUG"
            }
            list.add(LogEntry(time, level, msgs[i] ?: ""))
        }
        return list.reversed()
    }

    fun clearLogs() {
        client.instr("systool syslog -clean")
    }

    fun ping(target: String, count: Int = 4): String {
        val id = client.instr(
            "systool ping code:0 target:$target size:56 metric:$count timeout:1000"
        ).trim()
        val sb = StringBuilder()
        repeat(30) {
            val res = client.instr("systool ping code:2 icmpId:$id")
            val cut = res.indexOf("\r\n")
            val done = if (cut < 0) res.trim() else res.substring(0, cut).trim()
            sb.setLength(0)
            if (cut >= 0) sb.append(res.substring(cut + 2))
            if (done == "1") {
                runCatching { client.instr("systool ping code:1 icmpId:$id") }
                return sb.toString()
            }
            Thread.sleep(500)
        }
        runCatching { client.instr("systool ping code:1 icmpId:$id") }
        return sb.toString().ifBlank { "No response" }
    }

    // ------------------------------------------------------------- parental
    fun parental(): ParentalInfo {
        val p = client.read(30).firstOrNull() ?: return ParentalInfo()
        val macs = p.arr("mac").values
            .filter { it.isNotBlank() && it != "00-00-00-00-00-00" }
            .map { it.uppercase() }
            .toSet()
        val all = devices()
        return ParentalInfo(
            enabled = p.str("enable") == "1",
            devices = all.map { it.copy(blocked = macs.contains(it.mac.uppercase())) },
        )
    }

    /**
     * Mirrors the stock page: devices are managed with `advanced pc` commands,
     * and enabling requires a schedule (all hours, every day) so the selected
     * devices are actually restricted.
     */
    fun setParental(enabled: Boolean, macs: List<String>) {
        val raw = client.read(30).firstOrNull()?.arr("mac").orEmpty()
        val current = raw.entries
            .filter { it.value.isNotBlank() && it.value != "00-00-00-00-00-00" }
            .associate { it.key to it.value.uppercase() }
        val desired = macs.map { it.uppercase() }.toSet()

        current.entries.sortedByDescending { it.key }
            .filter { it.value !in desired }
            .forEach { client.instr("advanced pc -delete index:${it.key}") }

        (desired - current.values.toSet()).forEach { mac ->
            client.instr("advanced pc -add mac:$mac")
        }

        if (enabled) {
            val schedule = runCatching { client.instr("advanced pc -get").trim() }.getOrDefault("")
            val empty = schedule.isBlank() || schedule.split("-").all { (it.toIntOrNull() ?: 0) == 0 }
            if (empty) {
                client.instr("advanced pc -set time:" + List(7) { 16777215 }.joinToString("-"))
            }
            client.instr("advanced pc -enable")
        } else {
            client.instr("advanced pc -disable")
        }
    }

    private fun enc(s: String) =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
