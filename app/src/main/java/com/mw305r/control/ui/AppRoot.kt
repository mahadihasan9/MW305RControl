package com.mw305r.control.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.mw305r.control.LocalLang
import com.mw305r.control.tr
import com.mw305r.control.ui.screens.DashboardScreen
import com.mw305r.control.ui.screens.DevicesScreen
import com.mw305r.control.ui.screens.LoginScreen
import com.mw305r.control.ui.screens.NetworkScreen
import com.mw305r.control.ui.screens.SecurityScreen
import com.mw305r.control.ui.screens.SystemScreen
import com.mw305r.control.ui.screens.WifiScreen
import com.mw305r.control.ui.theme.Indigo
import com.mw305r.control.ui.theme.Line
import com.mw305r.control.ui.theme.Navy
import com.mw305r.control.ui.theme.Surface1
import com.mw305r.control.ui.theme.Teal
import com.mw305r.control.ui.theme.TextMuted
import kotlinx.coroutines.awaitCancellation

private enum class Tab(val icon: ImageVector, val en: String, val bn: String) {
    Home(Icons.Filled.Home, "Home", "হোম"),
    Devices(Icons.Filled.Devices, "Devices", "ডিভাইস"),
    Wifi(Icons.Filled.Wifi, "Wi-Fi", "Wi-Fi"),
    Network(Icons.Filled.Router, "Network", "নেটওয়ার্ক"),
    System(Icons.Filled.Settings, "System", "সিস্টেম"),
}

@Composable
fun AppRoot(vm: AppViewModel, onToggleLang: () -> Unit) {
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.toast) {
        val msg = state.toast ?: return@LaunchedEffect
        snackbar.showSnackbar(msg)
        vm.consumeToast()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, state.connected) {
        if (!state.connected) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            vm.startLiveUpdates()
            try {
                awaitCancellation()
            } finally {
                vm.stopLiveUpdates()
            }
        }
    }

    if (!state.connected) {
        LoginScreen(vm = vm, state = state, onToggleLang = onToggleLang)
        return
    }

    var tab by rememberSaveable { mutableStateOf(Tab.Home.name) }
    var showSecurity by rememberSaveable { mutableStateOf(false) }
    val current = Tab.entries.firstOrNull { it.name == tab } ?: Tab.Home

    BackHandler(enabled = showSecurity) { showSecurity = false }

    Scaffold(
        containerColor = Navy,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Navy)
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (showSecurity) tr("Security", "সিকিউরিটি") else tr(current.en, current.bn),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            state.info?.model?.ifBlank { "MW305R" } ?: "MW305R",
                            fontSize = 11.sp,
                            color = TextMuted,
                        )
                    }
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(if (state.reachable) Teal else TextMuted, CircleShape)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (state.reachable) "LIVE" else "OFF",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (state.reachable) Teal else TextMuted,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onToggleLang) {
                        Text(
                            if (LocalLang.current == "bn") "EN" else "বাং",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Teal,
                        )
                    }
                    IconButton(onClick = { showSecurity = true }) {
                        Icon(Icons.Filled.Security, contentDescription = "Security", tint = TextMuted)
                    }
                    IconButton(onClick = { vm.logout() }) {
                        Icon(Icons.Filled.Lock, contentDescription = "Log out", tint = TextMuted)
                    }
                }
                if (state.busy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = Teal,
                        trackColor = Color.Transparent,
                    )
                } else {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(Line.copy(alpha = 0.5f)))
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Surface1, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    val selected = !showSecurity && t == current
                    NavigationBarItem(
                        selected = selected,
                        onClick = { showSecurity = false; tab = t.name },
                        icon = { Icon(t.icon, contentDescription = t.en, modifier = Modifier.size(22.dp)) },
                        label = { Text(tr(t.en, t.bn), fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Teal,
                            selectedTextColor = Teal,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                            indicatorColor = Teal.copy(alpha = 0.14f),
                        ),
                    )
                }
            }
        },
    ) { inner ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(top = 10.dp)
                .imePadding()
        ) {
            if (showSecurity) {
                SecurityScreen(vm, state)
            } else {
                when (current) {
                    Tab.Home -> DashboardScreen(vm, state, onOpenSecurity = { showSecurity = true })
                    Tab.Devices -> DevicesScreen(vm, state, onOpenSecurity = { showSecurity = true })
                    Tab.Wifi -> WifiScreen(vm, state)
                    Tab.Network -> NetworkScreen(vm, state)
                    Tab.System -> SystemScreen(vm, state, onToggleLang, onLogout = { vm.logout() })
                }
            }
        }
    }
}
