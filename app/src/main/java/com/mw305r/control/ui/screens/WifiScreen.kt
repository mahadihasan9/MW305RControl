package com.mw305r.control.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mw305r.control.tr
import com.mw305r.control.ui.AppViewModel
import com.mw305r.control.ui.UiState
import com.mw305r.control.ui.components.AppCard
import com.mw305r.control.ui.components.CardTitle
import com.mw305r.control.ui.components.DropdownSelector
import com.mw305r.control.ui.components.FormField
import com.mw305r.control.ui.components.PrimaryButton
import com.mw305r.control.ui.components.SwitchRow
import com.mw305r.control.ui.theme.TextMuted

@Composable
fun WifiScreen(vm: AppViewModel, state: UiState) {
    val wifi = state.wifi
    var ssid by remember(wifi) { mutableStateOf(wifi?.ssid.orEmpty()) }
    var pwd by remember(wifi) { mutableStateOf(wifi?.password.orEmpty()) }
    var enabled by remember(wifi) { mutableStateOf(wifi?.enabled ?: false) }
    var broadcast by remember(wifi) { mutableStateOf(wifi?.broadcast ?: true) }

    var channel by remember(wifi) { mutableStateOf(wifi?.channel ?: 0) }
    var mode by remember(wifi) { mutableStateOf(wifi?.mode ?: 5) }
    var width by remember(wifi) { mutableStateOf(wifi?.width ?: 2) }
    var power by remember(wifi) { mutableStateOf(wifi?.power ?: 1) }
    var isolation by remember(wifi) { mutableStateOf(wifi?.isolation ?: false) }

    val guest = state.guest
    var gEnabled by remember(guest) { mutableStateOf(guest?.enabled ?: false) }
    var gSsid by remember(guest) { mutableStateOf(guest?.ssid.orEmpty()) }
    var gPwd by remember(guest) { mutableStateOf(guest?.password.orEmpty()) }
    var gLan by remember(guest) { mutableStateOf(guest?.lanAccess ?: false) }
    var gUp by remember(guest) { mutableStateOf((guest?.upKbps ?: 0).toString()) }
    var gDown by remember(guest) { mutableStateOf((guest?.downKbps ?: 0).toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            AppCard {
                Column {
                    CardTitle(tr("Main Wi-Fi", "মূল Wi-Fi"))
                    SwitchRow(
                        tr("Wi-Fi enabled", "Wi-Fi চালু"),
                        tr("Turn the wireless network on or off", "তারবিহীন নেটওয়ার্ক চালু/বন্ধ"),
                        enabled,
                        { enabled = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("Network name (SSID)", "নেটওয়ার্কের নাম (SSID)"), ssid, { ssid = it })
                    Spacer(Modifier.height(10.dp))
                    FormField(
                        tr("Wi-Fi password", "Wi-Fi পাসওয়ার্ড"),
                        pwd, { pwd = it }, password = true,
                    )
                    Spacer(Modifier.height(6.dp))
                    SwitchRow(
                        tr("Broadcast SSID", "SSID ব্রডকাস্ট"),
                        tr("Hide the network name when off", "বন্ধ করলে নেটওয়ার্কের নাম লুকাবে"),
                        broadcast, { broadcast = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(tr("Save Wi-Fi", "Wi-Fi সেভ করুন")) {
                        vm.saveWifi(ssid.trim(), pwd, enabled, broadcast)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("Saving may disconnect clients briefly.", "সেভ করলে ক্লায়েন্ট সংযোগ বিচ্ছিন্ন হতে পারে।"),
                        fontSize = 11.sp, color = TextMuted,
                    )
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Radio settings", "রেডিও সেটিংস"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownSelector(
                            tr("Channel", "চ্যানেল"),
                            listOf(0 to tr("Auto", "অটো")) + (1..13).map { it to it.toString() },
                            channel, { channel = it },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    DropdownSelector(
                        tr("Mode", "মোড"),
                        listOf(
                            5 to "11bgn mixed", 3 to "11n only", 4 to "11bg mixed",
                            2 to "11g only", 1 to "11b only",
                        ),
                        mode, { mode = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    DropdownSelector(
                        tr("Channel width", "চ্যানেল প্রস্থ"),
                        listOf(2 to tr("Auto", "অটো"), 1 to "20 MHz"),
                        width, { width = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    DropdownSelector(
                        tr("Transmit power", "ট্রান্সমিট পাওয়ার"),
                        listOf(1 to tr("High", "হাই"), 2 to tr("Medium", "মিডিয়াম"), 3 to tr("Low", "লো")),
                        power, { power = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    SwitchRow(
                        tr("AP isolation", "AP আইসোলেশন"),
                        tr("Block communication between Wi-Fi clients", "Wi-Fi ক্লায়েন্টদের মধ্যে যোগাযোগ বন্ধ"),
                        isolation, { isolation = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(tr("Save radio settings", "রেডিও সেটিংস সেভ")) {
                        vm.saveRadio(channel, mode, width, power, isolation)
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Guest network", "গেস্ট নেটওয়ার্ক"))
                    SwitchRow(
                        tr("Guest network enabled", "গেস্ট নেটওয়ার্ক চালু"),
                        null, gEnabled, { gEnabled = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("Guest SSID", "গেস্ট SSID"), gSsid, { gSsid = it })
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("Guest password", "গেস্ট পাসওয়ার্ড"), gPwd, { gPwd = it }, password = true)
                    Spacer(Modifier.height(6.dp))
                    SwitchRow(
                        tr("Allow access to local network", "লোকাল নেটওয়ার্কে অ্যাক্সেস"),
                        null, gLan, { gLan = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            FormField(
                                tr("Up limit (KB/s)", "আপ লিমিট (KB/s)"),
                                gUp, { gUp = it.filter(Char::isDigit) },
                                keyboardType = KeyboardType.Number,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            FormField(
                                tr("Down limit (KB/s)", "ডাউন লিমিট (KB/s)"),
                                gDown, { gDown = it.filter(Char::isDigit) },
                                keyboardType = KeyboardType.Number,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr("0 means no limit.", "0 মানে কোনো লিমিট নেই।"),
                        fontSize = 11.sp, color = TextMuted,
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(tr("Save guest network", "গেস্ট নেটওয়ার্ক সেভ")) {
                        vm.saveGuest(
                            gEnabled, gSsid.trim(), gPwd, gLan,
                            gUp.toIntOrNull() ?: 0, gDown.toIntOrNull() ?: 0,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}
