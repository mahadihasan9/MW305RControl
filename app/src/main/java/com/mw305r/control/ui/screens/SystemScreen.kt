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
import com.mw305r.control.LocalLang
import com.mw305r.control.net.LogEntry
import com.mw305r.control.tr
import com.mw305r.control.ui.AppViewModel
import com.mw305r.control.ui.UiState
import com.mw305r.control.ui.components.AppCard
import com.mw305r.control.ui.components.CardTitle
import com.mw305r.control.ui.components.ConfirmDialog
import com.mw305r.control.ui.components.DangerButton
import com.mw305r.control.ui.components.EmptyHint
import com.mw305r.control.ui.components.FormField
import com.mw305r.control.ui.components.InfoRow
import com.mw305r.control.ui.components.PrimaryButton
import com.mw305r.control.ui.components.SecondaryButton
import com.mw305r.control.ui.theme.Danger
import com.mw305r.control.ui.theme.Indigo
import com.mw305r.control.ui.theme.Ok
import com.mw305r.control.ui.theme.Surface2
import com.mw305r.control.ui.theme.Teal
import com.mw305r.control.ui.theme.TextMuted

@Composable
fun SystemScreen(
    vm: AppViewModel,
    state: UiState,
    onToggleLang: () -> Unit,
    onLogout: () -> Unit,
) {
    var oldPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var confirmReboot by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var pingTarget by remember { mutableStateOf("8.8.8.8") }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            AppCard {
                Column {
                    CardTitle(tr("Router information", "রাউটারের তথ্য"))
                    InfoRow(tr("Model", "মডেল"), state.info?.model.orEmpty())
                    InfoRow(tr("Vendor", "প্রস্তুতকারক"), state.info?.vendor.orEmpty())
                    InfoRow(tr("Firmware", "ফার্মওয়্যার"), state.info?.firmware.orEmpty())
                    InfoRow(tr("Hardware", "হার্ডওয়্যার"), state.info?.hardware.orEmpty())
                    InfoRow(tr("LAN IP", "LAN আইপি"), state.lan?.ip.orEmpty(), mono = true)
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Change admin password", "অ্যাডমিন পাসওয়ার্ড পরিবর্তন"))
                    FormField(tr("Current password", "বর্তমান পাসওয়ার্ড"), oldPwd, { oldPwd = it }, password = true)
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("New password", "নতুন পাসওয়ার্ড"), newPwd, { newPwd = it }, password = true)
                    Spacer(Modifier.height(10.dp))
                    FormField(tr("Confirm new password", "নতুন পাসওয়ার্ড নিশ্চিত"), confirmPwd,
                        { confirmPwd = it }, password = true)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("6–15 printable characters.", "৬–১৫টি অক্ষর/সংখ্যা ব্যবহার করুন।"),
                        fontSize = 11.sp, color = TextMuted,
                    )
                    if (confirmPwd.isNotEmpty() && newPwd != confirmPwd) {
                        Text(
                            tr("Passwords do not match.", "পাসওয়ার্ড মিলছে না।"),
                            fontSize = 11.sp, color = Danger,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        tr("Change password", "পাসওয়ার্ড পরিবর্তন করুন"),
                        enabled = oldPwd.length >= 6 && newPwd.length in 6..15 && newPwd == confirmPwd,
                    ) {
                        vm.changePassword(oldPwd, newPwd) {
                            oldPwd = ""; newPwd = ""; confirmPwd = ""
                        }
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Diagnostics", "ডায়াগনস্টিকস"))
                    FormField(
                        tr("Ping target", "পিং টার্গেট"),
                        pingTarget, { pingTarget = it },
                        placeholder = "8.8.8.8", keyboardType = KeyboardType.Uri,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            PrimaryButton(
                                tr("Ping", "পিং"),
                                enabled = pingTarget.isNotBlank() && !state.busy,
                            ) { vm.ping(pingTarget.trim()) }
                        }
                        Column(Modifier.weight(1f)) {
                            SecondaryButton(tr("Clear", "মুছুন")) { vm.clearPing() }
                        }
                    }
                    if (state.pingResult.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(Surface2, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                state.pingResult,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (state.pingResult.contains("timeout", true)) Danger else Teal,
                            )
                        }
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("System logs", "সিস্টেম লগ"),
                            fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${state.logs.size}",
                            fontSize = 11.sp, color = TextMuted,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            SecondaryButton(tr("Load logs", "লগ লোড")) { vm.loadLogs() }
                        }
                        Column(Modifier.weight(1f)) {
                            DangerButton(tr("Clear logs", "লগ মুছুন")) { confirmClear = true }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (state.logs.isEmpty()) {
                        EmptyHint(tr("No logs loaded. Tap “Load logs”.", "লগ লোড করা হয়নি। “লগ লোড” চাপুন।"))
                    } else {
                        state.logs.take(80).forEach { LogRow(it) }
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Language", "ভাষা"))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (LocalLang.current == "bn") "বাংলা" else "English",
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                tr("Default language is English.", "ডিফল্ট ভাষা ইংরেজি।"),
                                fontSize = 11.sp, color = TextMuted,
                            )
                        }
                        Box(Modifier.width(120.dp)) {
                            SecondaryButton(
                                if (LocalLang.current == "bn") "English" else "বাংলা",
                            ) { onToggleLang() }
                        }
                    }
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Session & device", "সেশন ও ডিভাইস"))
                    SecondaryButton(tr("Log out", "লগ আউট")) { confirmLogout = true }
                    Spacer(Modifier.height(10.dp))
                    DangerButton(tr("Reboot router", "রাউটার রিবুট")) { confirmReboot = true }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "MW305R Control · v1.0.0",
                        fontSize = 11.sp, color = TextMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Text(
                        tr("Native control panel for MERCUSYS / TP-Link MW305R", "MERCUSYS / TP-Link MW305R এর নেটিভ কন্ট্রোল প্যানেল"),
                        fontSize = 10.5.sp, color = TextMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    if (confirmReboot) {
        ConfirmDialog(
            title = tr("Reboot router?", "রাউটার রিবুট করবেন?"),
            message = tr("All devices will lose internet for about 30–60 seconds.",
                "সব ডিভাইসের ইন্টারনেট ৩০–৬০ সেকেন্ড বন্ধ থাকবে।"),
            confirmText = tr("Reboot", "রিবুট"),
            danger = true,
            onConfirm = { vm.reboot() },
            onDismiss = { confirmReboot = false },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = tr("Clear system logs?", "সিস্টেম লগ মুছবেন?"),
            message = tr("All stored log entries will be deleted.", "সব সংরক্ষিত লগ মুছে যাবে।"),
            confirmText = tr("Clear", "মুছুন"),
            danger = true,
            onConfirm = { vm.clearLogs() },
            onDismiss = { confirmClear = false },
        )
    }
    if (confirmLogout) {
        ConfirmDialog(
            title = tr("Log out?", "লগ আউট করবেন?"),
            message = tr("You will need the admin password to sign in again.",
                "আবার সাইন ইন করতে অ্যাডমিন পাসওয়ার্ড লাগবে।"),
            confirmText = tr("Log out", "লগ আউট"),
            onConfirm = onLogout,
            onDismiss = { confirmLogout = false },
        )
    }
}

@Composable
private fun LogRow(e: LogEntry) {
    val color = when (e.level) {
        "EXCEPTION", "ERROR" -> Danger
        "WARNING" -> com.mw305r.control.ui.theme.Warn
        "INFO" -> Ok
        else -> TextMuted
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(
            e.time,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = Indigo,
            modifier = Modifier.padding(end = 8.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(e.level, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = color)
            Text(
                e.message,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
