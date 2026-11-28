package com.mw305r.control.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mw305r.control.LocalLang
import com.mw305r.control.R
import com.mw305r.control.tr
import com.mw305r.control.ui.AppViewModel
import com.mw305r.control.ui.components.AppCard
import com.mw305r.control.ui.components.FormField
import com.mw305r.control.ui.components.PrimaryButton
import com.mw305r.control.ui.components.SwitchRow
import com.mw305r.control.ui.theme.Danger
import com.mw305r.control.ui.theme.Indigo
import com.mw305r.control.ui.theme.Navy
import com.mw305r.control.ui.theme.NavyDeep
import com.mw305r.control.ui.theme.Teal
import com.mw305r.control.ui.theme.TextMuted

@Composable
fun LoginScreen(
    vm: AppViewModel,
    state: com.mw305r.control.ui.UiState,
    onToggleLang: () -> Unit,
) {
    var host by rememberSaveable { mutableStateOf(vm.savedHost) }
    var password by remember { mutableStateOf(vm.savedPassword) }
    var remember by rememberSaveable { mutableStateOf(vm.savedPassword.isNotBlank()) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Navy, NavyDeep)))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onToggleLang) {
                    Text(
                        if (LocalLang.current == "bn") "English" else "বাংলা",
                        color = Teal,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                tr("Router Control", "রাউটার কন্ট্রোল"),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                tr("MW305R admin panel", "MW305R অ্যাডমিন প্যানেল"),
                fontSize = 13.sp,
                color = TextMuted,
            )
            Spacer(Modifier.height(26.dp))

            AppCard {
                Column {
                    Text(
                        tr("Sign in to your router", "রাউটারে সাইন ইন করুন"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(
                            "The admin password is the same one you use at 192.168.1.1",
                            "যে পাসওয়ার্ড দিয়ে 192.168.1.1 এ লগইন করেন, সেটাই ব্যবহার করুন",
                        ),
                        fontSize = 12.sp,
                        color = TextMuted,
                    )
                    Spacer(Modifier.height(16.dp))
                    FormField(
                        label = tr("Router address", "রাউটারের ঠিকানা"),
                        value = host,
                        onChange = { host = it },
                        placeholder = "192.168.1.1",
                        keyboardType = KeyboardType.Uri,
                    )
                    Spacer(Modifier.height(12.dp))
                    FormField(
                        label = tr("Admin password", "অ্যাডমিন পাসওয়ার্ড"),
                        value = password,
                        onChange = { password = it },
                        password = true,
                    )
                    Spacer(Modifier.height(10.dp))
                    SwitchRow(
                        title = tr("Remember password", "পাসওয়ার্ড মনে রাখুন"),
                        subtitle = tr("Stored privately on this device", "এই ডিভাইসে সংরক্ষিত থাকবে"),
                        checked = remember,
                        onChange = { remember = it },
                    )
                    Spacer(Modifier.height(14.dp))

                    if (state.error != null) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF2A1520), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(state.error, color = Danger, fontSize = 12.5.sp)
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    PrimaryButton(
                        text = if (state.connecting) tr("Connecting…", "সংযোগ হচ্ছে…")
                        else tr("Connect", "সংযোগ করুন"),
                        enabled = !state.connecting && password.isNotBlank(),
                        onClick = { vm.connect(host, password, remember) },
                    )
                    if (state.connecting) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = Teal, strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                            Text(
                                tr("Checking router model…", "রাউটার মডেল যাচাই হচ্ছে…"),
                                fontSize = 12.sp,
                                color = TextMuted,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                tr(
                    "Only MERCUSYS / TP-Link MW305R is supported.\nConnect your phone to the router's Wi-Fi first.",
                    "শুধু MERCUSYS / TP-Link MW305R সাপোর্ট করে।\nআগে ফোনটি রাউটারের Wi-Fi-তে সংযোগ করুন।",
                ),
                fontSize = 11.5.sp,
                color = TextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .background(Indigo.copy(alpha = 0.12f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    "MW305R · TDDP API",
                    fontSize = 10.5.sp,
                    color = Indigo,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
