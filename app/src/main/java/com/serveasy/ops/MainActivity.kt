package com.serveasy.ops

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
            ServeEasyTheme {
                AppNavigation(
                    startDestination = if (tokenStore.hasToken()) Routes.DASHBOARD else Routes.LOGIN,
                    intent = intent
                )
            }
        }
    }
}
