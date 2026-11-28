package com.mw305r.control.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mw305r.control.net.PortForward
import com.mw305r.control.tr
import com.mw305r.control.ui.AppViewModel
import com.mw305r.control.ui.UiState
import com.mw305r.control.ui.components.AppCard
import com.mw305r.control.ui.components.CardTitle
import com.mw305r.control.ui.components.ConfirmDialog
import com.mw305r.control.ui.components.DangerButton
import com.mw305r.control.ui.components.DropdownSelector
import com.mw305r.control.ui.components.EmptyHint
import com.mw305r.control.ui.components.FormField
import com.mw305r.control.ui.components.InfoRow
import com.mw305r.control.ui.components.PrimaryButton
import com.mw305r.control.ui.components.SwitchRow
import com.mw305r.control.ui.components.Tag
import com.mw305r.control.ui.theme.Danger
import com.mw305r.control.ui.theme.Ok
import com.mw305r.control.ui.theme.Surface2
import com.mw305r.control.ui.theme.Teal
import com.mw305r.control.ui.theme.TextMuted

@Composable
fun NetworkScreen(vm: AppViewModel, state: UiState) {
    val dhcp = state.dhcp
    var dhcpEnabled by remember(dhcp) { mutableStateOf(dhcp?.enabled ?: false) }
    var start by remember(dhcp) { mutableStateOf(dhcp?.start.orEmpty()) }
    var end by remember(dhcp) { mutableStateOf(dhcp?.end.orEmpty()) }
    var lease by remember(dhcp) { mutableStateOf((dhcp?.leaseMinutes ?: 120).toString()) }
    var dns1 by remember(dhcp) { mutableStateOf(dhcp?.dns1.orEmpty()) }
    var dns2 by remember(dhcp) { mutableStateOf(dhcp?.dns2.orEmpty()) }

    val dmz = state.dmz
    var dmzEnabled by remember(dmz) { mutableStateOf(dmz?.enabled ?: false) }
    var dmzClient by remember(dmz) { mutableStateOf(dmz?.client?.takeIf { it != "0.0.0.0" }.orEmpty()) }

    var pfIp by remember { mutableStateOf("") }
    var pfPort by remember { mutableStateOf("") }
    var pfEnd by remember { mutableStateOf("") }
    var pfProtocol by remember { mutableStateOf(0) }
    var deleteTarget by remember { mutableStateOf<PortForward?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            AppCard {
                Column {
                    CardTitle(tr("WAN & LAN", "WAN ও LAN"))
                    InfoRow(tr("WAN IP", "WAN আইপি"), state.info?.wanIp.orEmpty(), mono = true)
                    InfoRow(tr("Gateway", "গেটওয়ে"), state.info?.gateway.orEmpty(), mono = true)
                    state.info?.dns?.forEachIndexed { i, d ->
                        InfoRow("DNS ${i + 1}", d, mono = true)
                    }
                    InfoRow(tr("LAN IP", "LAN আইপি"), state.lan?.ip.orEmpty(), mono = true)
                    InfoRow(tr("Subnet mask", "সাবনেট মাস্ক"), state.lan?.mask.orEmpty(), mono = true)
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("DHCP server", "DHCP সার্ভার"))
                    SwitchRow(
                        tr("DHCP enabled", "DHCP চালু"),
                        tr("Automatically assign IP addresses", "স্বয়ংক্রিয়ভাবে আইপি অ্যাসাইন"),
                        dhcpEnabled, { dhcpEnabled = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            FormField(tr("Start IP", "শুরুর আইপি"), start, { start = it },
                                keyboardType = KeyboardType.Uri)
                        }
                        Column(Modifier.weight(1f)) {
                            FormField(tr("End IP", "শেষ আইপি"), end, { end = it },
                                keyboardType = KeyboardType.Uri)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("Lease time (minutes)", "লিজ সময় (মিনিট)"), lease,
                        { lease = it.filter(Char::isDigit) }, keyboardType = KeyboardType.Number)
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("Primary DNS", "প্রাইমারি DNS"), dns1, { dns1 = it },
                        keyboardType = KeyboardType.Uri)
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("Secondary DNS", "সেকেন্ডারি DNS"), dns2, { dns2 = it },
                        keyboardType = KeyboardType.Uri)
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(tr("Save DHCP", "DHCP সেভ করুন")) {
                        vm.saveDhcp(
                            dhcpEnabled, start.trim(), end.trim(),
                            lease.toIntOrNull() ?: 120, dns1.trim(), dns2.trim(),
                        )
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Port forwarding", "পোর্ট ফরওয়ার্ডিং"))
                    if (state.forwards.isEmpty()) {
                        EmptyHint(tr("No forwarding rules yet.", "এখনো কোনো ফরওয়ার্ডিং রুল নেই।"))
                    } else {
                        state.forwards.forEach { f ->
                            ForwardRow(f) { deleteTarget = f }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Surface2))
                    Spacer(Modifier.height(12.dp))
                    Text(tr("Add a rule", "নতুন রুল"), fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(Modifier.height(8.dp))
                    FormField(tr("Local IP", "লোকাল আইপি"), pfIp, { pfIp = it },
                        placeholder = "192.168.1.100", keyboardType = KeyboardType.Uri)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            FormField(tr("Port", "পোর্ট"), pfPort,
                                { pfPort = it.filter(Char::isDigit) },
                                keyboardType = KeyboardType.Number)
                        }
                        Column(Modifier.weight(1f)) {
                            FormField(tr("End port", "শেষ পোর্ট"), pfEnd,
                                { pfEnd = it.filter(Char::isDigit) },
                                placeholder = tr("optional", "ঐচ্ছিক"),
                                keyboardType = KeyboardType.Number)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    DropdownSelector(
                        tr("Protocol", "প্রোটোকল"),
                        listOf(0 to "ALL", 1 to "TCP", 2 to "UDP"),
                        pfProtocol, { pfProtocol = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        tr("Add forwarding rule", "ফরওয়ার্ডিং রুল যোগ করুন"),
                        enabled = pfIp.isNotBlank() && (pfPort.toIntOrNull() ?: 0) > 0,
                    ) {
                        val port = pfPort.toIntOrNull() ?: 0
                        vm.addForward(pfIp.trim(), port, pfEnd.toIntOrNull() ?: 0, pfProtocol)
                        pfIp = ""; pfPort = ""; pfEnd = ""
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("DMZ", "DMZ"))
                    SwitchRow(
                        tr("DMZ enabled", "DMZ চালু"),
                        tr("Expose one device to the internet", "একটি ডিভাইস ইন্টারনেটে উন্মুক্ত করুন"),
                        dmzEnabled, { dmzEnabled = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("DMZ host IP", "DMZ হোস্ট আইপি"), dmzClient, { dmzClient = it },
                        placeholder = "192.168.1.100", keyboardType = KeyboardType.Uri)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("DMZ is less safe than port forwarding.", "DMZ পোর্ট ফরওয়ার্ডিংয়ের চেয়ে কম নিরাপদ।"),
                        fontSize = 11.sp, color = Danger,
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        tr("Save DMZ", "DMZ সেভ করুন"),
                        enabled = !dmzEnabled || dmzClient.isNotBlank(),
                    ) {
                        vm.saveDmz(dmzEnabled, dmzClient.trim().ifBlank { "0.0.0.0" })
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("UPnP", "UPnP"))
                    SwitchRow(
                        tr("UPnP enabled", "UPnP চালু"),
                        tr("Allow apps to open ports automatically", "অ্যাপগুলোকে স্বয়ংক্রিয়ভাবে পোর্ট খুলতে দিন"),
                        state.upnp?.enabled == true,
                        { vm.setUpnp(it) },
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("Active mappings", "সক্রিয় ম্যাপিং"),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (state.upnp?.mappings.isNullOrEmpty()) {
                        EmptyHint(tr("No active UPnP mappings.", "কোনো সক্রিয় UPnP ম্যাপিং নেই।"))
                    } else {
                        state.upnp?.mappings?.forEach { m ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${m.extPort} → ${m.client}:${m.intPort}",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (m.desc.isNotBlank()) {
                                    Text(
                                        m.desc,
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                    )
                                }
                                Tag(
                                    upnpProto(m.protocol),
                                    if (m.enabled) Teal else TextMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    deleteTarget?.let { f ->
        ConfirmDialog(
            title = tr("Delete forwarding rule?", "ফরওয়ার্ডিং রুল মুছবেন?"),
            message = tr(
                "${f.localIp}:${f.localPort} will no longer be reachable from the internet.",
                "${f.localIp}:${f.localPort} আর ইন্টারনেট থেকে অ্যাক্সেস করা যাবে না।",
            ),
            confirmText = tr("Delete", "মুছুন"),
            danger = true,
            onConfirm = { vm.deleteForward(f.index) },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun ForwardRow(f: PortForward, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "→ ${f.localIp}:${f.localPort}",
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                tr(
                    "open ${if (f.openStart == f.openEnd) "${f.openStart}" else "${f.openStart}-${f.openEnd}"} · ${protocolName(f.protocol)}",
                    "ওপেন ${if (f.openStart == f.openEnd) "${f.openStart}" else "${f.openStart}-${f.openEnd}"} · ${protocolName(f.protocol)}",
                ),
                fontSize = 11.sp, color = TextMuted,
            )
        }
        if (!f.enabled) Tag(tr("off", "বন্ধ"), Danger)
        Spacer(Modifier.width(6.dp))
        TextButton(
            onClick = onDelete,
            modifier = Modifier.background(Danger.copy(alpha = 0.12f), RoundedCornerShape(50)),
        ) {
            Text(tr("Delete", "মুছুন"), color = Danger, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun protocolName(p: Int) = when (p) {
    1 -> "TCP"
    2 -> "UDP"
    else -> "ALL"
}

private fun upnpProto(p: String) = when (p) {
    "6" -> "TCP"
    "17" -> "UDP"
    else -> p.ifBlank { "-" }
}
