package com.mw305r.control.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mw305r.control.net.DeviceInfo
import com.mw305r.control.tr
import com.mw305r.control.ui.AppViewModel
import com.mw305r.control.ui.UiState
import com.mw305r.control.ui.components.AppCard
import com.mw305r.control.ui.components.ConfirmDialog
import com.mw305r.control.ui.components.EmptyHint
import com.mw305r.control.ui.components.SecondaryButton
import com.mw305r.control.ui.components.StatusPill
import com.mw305r.control.ui.components.Tag
import com.mw305r.control.ui.components.formatRate
import com.mw305r.control.ui.theme.Danger
import com.mw305r.control.ui.theme.Indigo
import com.mw305r.control.ui.theme.Ok
import com.mw305r.control.ui.theme.Teal
import com.mw305r.control.ui.theme.TextMuted

@Composable
fun DevicesScreen(
    vm: AppViewModel,
    state: UiState,
    onOpenSecurity: () -> Unit,
) {
    var pending by remember { mutableStateOf<DeviceInfo?>(null) }
    val devices = state.devices
    val offlineCount = devices.count { !it.online }
    val visible = if (state.hideOffline) devices.filter { it.online } else devices

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                tr("Connected devices", "সংযুক্ত ডিভাইস"),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${devices.count { it.online }} ${tr("online", "অনলাইন")} · " +
                                    "$offlineCount ${tr("offline", "অফলাইন")} · " +
                                    "${devices.count { it.blocked }} ${tr("blocked", "ব্লকড")}",
                                fontSize = 12.sp,
                                color = TextMuted,
                            )
                        }
                        TextButton(onClick = { vm.refreshDevices() }) {
                            Text(tr("Refresh", "রিফ্রেশ"), color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(
                            "↓ Download = internet → device   ·   ↑ Upload = device → internet",
                            "↓ ডাউনলোড = ইন্টারনেট → ডিভাইস   ·   ↑ আপলোড = ডিভাইস → ইন্টারনেট",
                        ),
                        fontSize = 10.5.sp,
                        color = TextMuted,
                    )
                    if (offlineCount > 0) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { vm.setHideOffline(!state.hideOffline) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        ) {
                            Text(
                                if (state.hideOffline)
                                    tr("Show all ($offlineCount offline hidden)", "সব দেখান ($offlineCount অফলাইন লুকানো)")
                                else
                                    tr("Clear $offlineCount offline device(s)", "$offlineCount অফলাইন ডিভাইস সরান"),
                                color = Teal,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(
                        text = tr("Access control rules", "অ্যাক্সেস কন্ট্রোল রুল"),
                        onClick = onOpenSecurity,
                    )
                }
            }
        }

        if (visible.isEmpty()) {
            item {
                AppCard {
                    Column {
                        EmptyHint(
                            if (devices.isEmpty()) tr("No devices found.", "কোনো ডিভাইস পাওয়া যায়নি।")
                            else tr("No devices are online right now.", "এই মুহূর্তে কোনো ডিভাইস অনলাইনে নেই।"),
                        )
                        if (devices.isNotEmpty()) {
                            TextButton(onClick = { vm.setHideOffline(false) }) {
                                Text(
                                    tr("Show all devices", "সব ডিভাইস দেখান"),
                                    color = Teal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(visible, key = { it.mac }) { d ->
                AppCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    d.name.ifBlank { tr("Unknown device", "অজানা ডিভাইস") },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    d.ip,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = FontFamily.Monospace,
                                )
                                Text(
                                    d.mac,
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                )
                                if (d.online) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SpeedChip(
                                            Icons.Filled.ArrowDownward,
                                            tr("Down", "ডাউন"),
                                            formatRate(d.downRate),
                                            Teal,
                                        )
                                        SpeedChip(
                                            Icons.Filled.ArrowUpward,
                                            tr("Up", "আপ"),
                                            formatRate(d.upRate),
                                            Indigo,
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (d.blocked) Tag(tr("blocked", "ব্লকড"), Danger)
                                else StatusPill(
                                    if (d.online) tr("online", "অনলাইন") else tr("offline", "অফলাইন"),
                                    d.online,
                                )
                                Spacer(Modifier.height(8.dp))
                                TextButton(
                                    onClick = { pending = d },
                                    modifier = Modifier
                                        .background(
                                            if (d.blocked) Ok.copy(alpha = 0.12f) else Danger.copy(alpha = 0.12f),
                                            RoundedCornerShape(50),
                                        ),
                                ) {
                                    Text(
                                        if (d.blocked) tr("Unblock", "আনব্লক") else tr("Block", "ব্লক"),
                                        color = if (d.blocked) Ok else Danger,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    pending?.let { d ->
        val blocking = !d.blocked
        ConfirmDialog(
            title = if (blocking) tr("Block this device?", "এই ডিভাইস ব্লক করবেন?")
            else tr("Unblock this device?", "এই ডিভাইস আনব্লক করবেন?"),
            message = if (blocking) {
                tr(
                    "${d.name} (${d.ip}) will lose internet access until you unblock it.",
                    "${d.name} (${d.ip}) আনব্লক না করা পর্যন্ত ইন্টারনেট পাবে না।",
                )
            } else {
                tr("${d.name} will get internet access again.", "${d.name} আবার ইন্টারনেট পাবে।")
            },
            confirmText = if (blocking) tr("Block", "ব্লক") else tr("Unblock", "আনব্লক"),
            danger = blocking,
            onConfirm = {
                if (blocking) vm.blockDevice(d.mac, d.name) else vm.unblockDevice(d.mac)
            },
            onDismiss = { pending = null },
        )
    }
}

/** Small labelled speed pill: arrow + Down/Up + value, so the direction is obvious. */
@Composable
private fun SpeedChip(icon: ImageVector, label: String, value: String, color: Color) {
    Row(
        Modifier
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(label, fontSize = 9.5.sp, color = TextMuted)
        Spacer(Modifier.width(3.dp))
        Text(
            value,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            fontFamily = FontFamily.Monospace,
        )
    }
}
