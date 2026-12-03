package com.serveasy.ops

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.serveasy.ops.catalogue.CatalogueBridge
import com.serveasy.ops.data.security.TokenStore
import com.serveasy.ops.ui.navigation.AppNavigation
import com.serveasy.ops.ui.navigation.Routes
import com.serveasy.ops.ui.theme.ServeEasyTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var tokenStore: TokenStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Theme state hoisted here so any screen can toggle it via callback
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by remember { mutableStateOf(systemDark) }

            // Keep Flutter module in sync whenever the theme changes
            LaunchedEffect(isDarkTheme) {
                CatalogueBridge.updateTheme(isDarkTheme)
            }

            ServeEasyTheme(darkTheme = isDarkTheme) {
                AppNavigation(
                    startDestination = if (tokenStore.hasToken()) Routes.DASHBOARD else Routes.LOGIN,
                    intent = intent,
                    onToggleTheme = { isDarkTheme = !isDarkTheme },
                )
            }
        }
    }
}
