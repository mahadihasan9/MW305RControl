package com.mw305r.control.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mw305r.control.net.BindingInfo
import com.mw305r.control.net.DeviceInfo
import com.mw305r.control.tr
import com.mw305r.control.ui.AppViewModel
import com.mw305r.control.ui.UiState
import com.mw305r.control.ui.components.AppCard
import com.mw305r.control.ui.components.CardTitle
import com.mw305r.control.ui.components.ConfirmDialog
import com.mw305r.control.ui.components.DropdownSelector
import com.mw305r.control.ui.components.EmptyHint
import com.mw305r.control.ui.components.FormField
import com.mw305r.control.ui.components.PrimaryButton
import com.mw305r.control.ui.components.SwitchRow
import com.mw305r.control.ui.components.Tag
import com.mw305r.control.ui.theme.Danger
import com.mw305r.control.ui.theme.Indigo
import com.mw305r.control.ui.theme.Ok
import com.mw305r.control.ui.theme.Surface2
import com.mw305r.control.ui.theme.Teal
import com.mw305r.control.ui.theme.TextMuted

@Composable
fun SecurityScreen(vm: AppViewModel, state: UiState) {
    val access = state.access
    var enabled by remember(access) { mutableStateOf(access?.enabled ?: false) }
    var whitelist by remember(access) { mutableStateOf(access?.whitelist ?: false) }
    var deleteRule by remember { mutableStateOf<Int?>(null) }

    var bindIp by remember { mutableStateOf("") }
    var bindMac by remember { mutableStateOf("") }
    var bindName by remember { mutableStateOf("") }
    var deleteBinding by remember { mutableStateOf<BindingInfo?>(null) }

    val parental = state.parental
    var parentalEnabled by remember(parental) { mutableStateOf(parental?.enabled ?: false) }
    var selectedMacs by remember(parental) {
        mutableStateOf(parental?.devices?.filter { it.blocked }?.map { it.mac.uppercase() }?.toSet() ?: emptySet())
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            AppCard {
                Column {
                    CardTitle(tr("Access control", "অ্যাক্সেস কন্ট্রোল"))
                    SwitchRow(
                        tr("Access control enabled", "অ্যাক্সেস কন্ট্রোল চালু"),
                        tr("Apply the rules below", "নিচের রুলগুলো প্রয়োগ হবে"),
                        enabled, { enabled = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    DropdownSelector(
                        tr("Mode", "মোড"),
                        listOf(
                            0 to tr("Blacklist (block listed)", "ব্ল্যাকলিস্ট (তালিকাভুক্ত ব্লক)"),
                            1 to tr("Whitelist (allow only listed)", "হোয়াইটলিস্ট (শুধু তালিকাভুক্ত)"),
                        ),
                        if (whitelist) 1 else 0, { whitelist = it == 1 },
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(tr("Apply access control", "অ্যাক্সেস কন্ট্রোল প্রয়োগ")) {
                        vm.setAccessEnabled(enabled, whitelist)
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Rules", "রুলসমূহ"))
                    if (access?.rules.isNullOrEmpty()) {
                        EmptyHint(tr("No rules. Block a device from the Devices tab.", "কোনো রুল নেই। ডিভাইস ট্যাব থেকে ব্লক করুন।"))
                    } else {
                        access?.rules?.forEach { r ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        tr(
                                            "host #${r.hostIndex} · ${if (r.target == 0) "block" else "allow"} · schedule ${r.schedule}",
                                            "হোস্ট #${r.hostIndex} · ${if (r.target == 0) "ব্লক" else "অনুমতি"} · সময়সূচি ${r.schedule}",
                                        ),
                                        fontSize = 11.sp, color = TextMuted,
                                    )
                                }
                                Tag(
                                    if (r.target == 0) tr("block", "ব্লক") else tr("allow", "অনুমতি"),
                                    if (r.target == 0) Danger else Ok,
                                )
                                Spacer(Modifier.width(6.dp))
                                TextButton(
                                    onClick = { deleteRule = r.index },
                                    modifier = Modifier.background(Danger.copy(alpha = 0.12f), RoundedCornerShape(50)),
                                ) {
                                    Text(tr("Delete", "মুছুন"), color = Danger, fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("IP & MAC binding", "আইপি ও MAC বাইন্ডিং"))
                    if (state.bindings.isEmpty()) {
                        EmptyHint(tr("No bindings yet.", "এখনো কোনো বাইন্ডিং নেই।"))
                    } else {
                        state.bindings.forEach { b ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        b.name.ifBlank { b.mac },
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "${b.ip} · ${b.mac}",
                                        fontSize = 11.sp, color = TextMuted,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                Tag(
                                    if (b.bound) tr("bound", "বাউন্ড") else tr("free", "ফ্রি"),
                                    if (b.bound) Teal else TextMuted,
                                )
                                Spacer(Modifier.width(6.dp))
                                TextButton(
                                    onClick = { deleteBinding = b },
                                    modifier = Modifier.background(Danger.copy(alpha = 0.12f), RoundedCornerShape(50)),
                                ) {
                                    Text(tr("Delete", "মুছুন"), color = Danger, fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxWidth().height(1.dp).background(Surface2)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(tr("Add binding", "বাইন্ডিং যোগ"), fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(Modifier.height(8.dp))
                    FormField(tr("IP address", "আইপি ঠিকানা"), bindIp, { bindIp = it },
                        placeholder = "192.168.1.50", keyboardType = KeyboardType.Uri)
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("MAC address", "MAC ঠিকানা"), bindMac, { bindMac = it },
                        placeholder = "AA-BB-CC-DD-EE-FF")
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("Name", "নাম"), bindName, { bindName = it },
                        placeholder = tr("optional", "ঐচ্ছিক"))
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        tr("Add binding", "বাইন্ডিং যোগ করুন"),
                        enabled = bindIp.isNotBlank() && bindMac.isNotBlank(),
                    ) {
                        vm.addBinding(bindIp.trim(), bindMac.trim(), bindName.trim())
                        bindIp = ""; bindMac = ""; bindName = ""
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Parental control", "প্যারেন্টাল কন্ট্রোল"))
                    SwitchRow(
                        tr("Parental control enabled", "প্যারেন্টাল কন্ট্রোল চালু"),
                        tr("Restrict selected devices all day", "নির্বাচিত ডিভাইস সারাদিন ব্লক থাকবে"),
                        parentalEnabled, { parentalEnabled = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    if (state.devices.isEmpty()) {
                        EmptyHint(tr("No devices found.", "কোনো ডিভাইস পাওয়া যায়নি।"))
                    } else {
                        state.devices.forEach { d -> DeviceCheckRow(d, selectedMacs.contains(d.mac.uppercase())) { on ->
                            selectedMacs = if (on) selectedMacs + d.mac.uppercase()
                            else selectedMacs - d.mac.uppercase()
                        } }
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(tr("Save parental control", "প্যারেন্টাল কন্ট্রোল সেভ")) {
                        vm.saveParental(parentalEnabled, selectedMacs.toList())
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    deleteRule?.let { idx ->
        ConfirmDialog(
            title = tr("Delete rule?", "রুল মুছবেন?"),
            message = tr("This access control rule will be removed.", "এই অ্যাক্সেস কন্ট্রোল রুলটি মুছে যাবে।"),
            confirmText = tr("Delete", "মুছুন"),
            danger = true,
            onConfirm = { vm.deleteRule(idx) },
            onDismiss = { deleteRule = null },
        )
    }

    deleteBinding?.let { b ->
        ConfirmDialog(
            title = tr("Delete binding?", "বাইন্ডিং মুছবেন?"),
            message = tr(
                "The binding for ${b.ip} will be removed.",
                "${b.ip} এর বাইন্ডিং মুছে যাবে।",
            ),
            confirmText = tr("Delete", "মুছুন"),
            danger = true,
            onConfirm = { vm.deleteBinding(b.mac) },
            onDismiss = { deleteBinding = null },
        )
    }
}

@Composable
private fun DeviceCheckRow(d: DeviceInfo, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(
                checkedColor = Teal,
                uncheckedColor = TextMuted,
                checkmarkColor = Color(0xFF06101F),
            ),
        )
        Column(Modifier.weight(1f)) {
            Text(d.name.ifBlank { tr("Unknown device", "অজানা ডিভাইস") },
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${d.ip} · ${d.mac}", fontSize = 10.5.sp, color = TextMuted,
                fontFamily = FontFamily.Monospace)
        }
        if (d.blocked) Tag(tr("blocked", "ব্লকড"), Indigo)
    }
}
