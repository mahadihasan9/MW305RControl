package com.mw305r.control.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mw305r.control.tr
import com.mw305r.control.ui.AppViewModel
import com.mw305r.control.ui.UiState
import com.mw305r.control.ui.components.AppCard
import com.mw305r.control.ui.components.CardTitle
import com.mw305r.control.ui.components.ConfirmDialog
import com.mw305r.control.ui.components.DangerButton
import com.mw305r.control.ui.components.InfoRow
import com.mw305r.control.ui.components.SecondaryButton
import com.mw305r.control.ui.components.StatusPill
import com.mw305r.control.ui.components.formatBytes
import com.mw305r.control.ui.components.formatRate
import com.mw305r.control.ui.components.formatUptime
import com.mw305r.control.ui.theme.Indigo
import com.mw305r.control.ui.theme.Line
import com.mw305r.control.ui.theme.Surface2
import com.mw305r.control.ui.theme.Teal
import com.mw305r.control.ui.theme.TextMuted

@Composable
fun DashboardScreen(
    vm: AppViewModel,
    state: UiState,
    onOpenSecurity: () -> Unit,
) {
    val info = state.info
    var confirmReboot by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                info?.model?.ifBlank { "MW305R" } ?: "MW305R",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                "${info?.vendor.orEmpty()} · ${tr("firmware", "ফার্মওয়্যার")} ${info?.firmware.orEmpty()}",
                                fontSize = 11.5.sp,
                                color = TextMuted,
                            )
                        }
                        StatusPill(
                            if (info?.online == true) tr("Online", "অনলাইন") else tr("Offline", "অফলাইন"),
                            info?.online == true,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    InfoRow(tr("WAN IP", "WAN আইপি"), info?.wanIp.orEmpty(), mono = true)
                    InfoRow(tr("Uptime", "আপটাইম"), formatUptime(info?.uptime ?: 0))
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    Modifier.weight(1f),
                    Icons.Filled.ArrowDownward,
                    tr("Download", "ডাউনলোড"),
                    formatRate(info?.rxRate ?: 0),
                    formatBytes(info?.rxBytes ?: 0) + " " + tr("total", "মোট"),
                    Teal,
                )
                StatCard(
                    Modifier.weight(1f),
                    Icons.Filled.ArrowUpward,
                    tr("Upload", "আপলোড"),
                    formatRate(info?.txRate ?: 0),
                    formatBytes(info?.txBytes ?: 0) + " " + tr("total", "মোট"),
                    Indigo,
                )
            }
        }

        item {
            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("Live traffic", "লাইভ ট্রাফিক"),
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            color = TextMuted, modifier = Modifier.weight(1f),
                        )
                        LegendDot(tr("↓ Down", "↓ ডাউন"), Teal)
                        Spacer(Modifier.width(10.dp))
                        LegendDot(tr("↑ Up", "↑ আপ"), Indigo)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (state.speedHistory.size < 2) {
                        Text(
                            tr("Collecting live data…", "লাইভ ডেটা সংগ্রহ হচ্ছে…"),
                            fontSize = 11.5.sp, color = TextMuted,
                            modifier = Modifier.padding(vertical = 22.dp),
                        )
                    } else {
                        SpeedGraph(state.speedHistory)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    Modifier.weight(1f),
                    Icons.Filled.Devices,
                    tr("Devices", "ডিভাইস"),
                    state.devices.count { it.online }.toString(),
                    tr("online now", "এখন অনলাইন"),
                    Teal,
                )
                StatCard(
                    Modifier.weight(1f),
                    Icons.Filled.Block,
                    tr("Blocked", "ব্লকড"),
                    state.devices.count { it.blocked }.toString(),
                    tr("by access control", "অ্যাক্সেস কন্ট্রোল"),
                    Color(0xFFFB7185),
                )
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Connection", "সংযোগ"))
                    InfoRow(tr("Gateway", "গেটওয়ে"), info?.gateway.orEmpty(), mono = true)
                    info?.dns?.forEachIndexed { i, dns ->
                        InfoRow("DNS ${i + 1}", dns, mono = true)
                    }
                    InfoRow(
                        tr("LAN", "ল্যান"),
                        "${state.lan?.ip.orEmpty()} / ${state.lan?.mask.orEmpty()}",
                        mono = true,
                    )
                }
            }
        }

        item {
            AppCard {
                Column {
                    CardTitle(tr("Quick actions", "দ্রুত কাজ"))
                    SecondaryButton(
                        text = tr("Access control & security", "অ্যাক্সেস কন্ট্রোল ও সিকিউরিটি"),
                        onClick = onOpenSecurity,
                    )
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        text = tr("Refresh all data", "সব ডেটা রিফ্রেশ"),
                        onClick = { vm.refreshAll() },
                    )
                    Spacer(Modifier.height(10.dp))
                    DangerButton(
                        text = tr("Reboot router", "রাউটার রিবুট"),
                        onClick = { confirmReboot = true },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    if (confirmReboot) {
        ConfirmDialog(
            title = tr("Reboot router?", "রাউটার রিবুট করবেন?"),
            message = tr(
                "All devices will lose internet for about 30–60 seconds.",
                "সব ডিভাইসের ইন্টারনেট ৩০–৬০ সেকেন্ড বন্ধ থাকবে।",
            ),
            confirmText = tr("Reboot", "রিবুট"),
            danger = true,
            onConfirm = { vm.reboot() },
            onDismiss = { confirmReboot = false },
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.5.sp, color = TextMuted)
    }
}

@Composable
private fun SpeedGraph(history: List<Pair<Long, Long>>) {
    val down = history.map { it.first }
    val up = history.map { it.second }
    val max = maxOf(down.maxOrNull() ?: 0L, up.maxOrNull() ?: 0L, 1L)
    Canvas(Modifier.fillMaxWidth().height(72.dp)) {
        val w = size.width
        val h = size.height
        for (i in 0..3) {
            val y = h * i / 3f
            drawLine(Line.copy(alpha = 0.55f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        fun plot(values: List<Long>, color: Color) {
            if (values.size < 2) return
            val path = Path()
            values.forEachIndexed { i, v ->
                val x = w * i / (values.size - 1)
                val y = h - (v.toFloat() / max.toFloat()) * (h - 6f) - 3f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path, color,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
        plot(down, Teal)
        plot(up, Indigo)
    }
}

@Composable
private fun StatCard(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    accent: Color,
) {
    Column(
        modifier
            .background(Surface2, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(label.uppercase(), fontSize = 10.5.sp, color = TextMuted, letterSpacing = 0.6.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent)
        Text(sub, fontSize = 10.5.sp, color = TextMuted)
    }
}
