package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainShell
import com.example.ui.theme.DebdasTheme
import com.example.ui.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as DebdasApp).container

        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.factory(appContainer.preferences)
            )
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()
            val settings by authViewModel.companySettings.collectAsStateWithLifecycle()
            val strings = stringsFor(settings.language)

            CompositionLocalProvider(LocalAppStrings provides strings) {
                DebdasTheme {
                    if (authState.isAuthenticated) {
                        MainShell(
                            container = appContainer,
                            onLogout = authViewModel::logout
                        )
                    } else {
                        LoginScreen(
                            state = authState,
                            companySettings = settings,
                            onDigit = authViewModel::onDigitEntered,
                            onBackspace = authViewModel::onBackspace,
                            onClear = authViewModel::onClear,
                            onRestartSetup = authViewModel::restartSetup,
                            onLanguageChange = authViewModel::setLanguage
                        )
                    }
                }
            }
        }
    }
}
