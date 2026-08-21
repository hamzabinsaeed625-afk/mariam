package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainScreen
import com.example.ui.theme.PrivateChatTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PrivateChatApp

        setContent {
            var isDarkMode by remember {
                mutableStateOf(app.supabaseService.isDarkModeEnabled())
            }

            var isLoggedIn by remember {
                mutableStateOf(app.supabaseService.isLoggedIn())
            }

            PrivateChatTheme(darkTheme = isDarkMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (isLoggedIn) {
                        MainScreen(
                            repository = app.repository,
                            geminiRepository = app.geminiRepository,
                            supabaseService = app.supabaseService,
                            cryptoManager = app.cryptoManager,
                            voiceManager = app.voiceManager,
                            callManager = app.callManager,
                            notificationHelper = app.notificationHelper,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = { enabled ->
                                isDarkMode = enabled
                                app.supabaseService.setDarkMode(enabled)
                            },
                            onLogout = {
                                isLoggedIn = false
                            }
                        )

                    } else {
                        AuthScreen(
                            supabaseService = app.supabaseService,
                            onAuthSuccess = {
                                isLoggedIn = true
                            }
                        )
                    }
                }
            }
        }
    }
}
