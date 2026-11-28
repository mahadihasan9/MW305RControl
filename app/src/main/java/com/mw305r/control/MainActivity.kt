package com.mw305r.control

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mw305r.control.ui.AppRoot
import com.mw305r.control.ui.AppViewModel
import com.mw305r.control.ui.theme.MW305RTheme

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            var lang by remember { mutableStateOf(LocaleHelper.lang(this)) }
            CompositionLocalProvider(LocalLang provides lang) {
                MW305RTheme {
                    val vm: AppViewModel = viewModel()
                    AppRoot(vm) {
                        val next = if (lang == "bn") "en" else "bn"
                        LocaleHelper.setLang(this, next)
                        lang = next
                    }
                }
            }
        }
    }
}
