package com.mumoney.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mumoney.app.data.AppearanceMode
import com.mumoney.app.ui.AppViewModel
import com.mumoney.app.ui.MuMoneyApp
import com.mumoney.app.ui.theme.MuMoneyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appViewModel: AppViewModel = viewModel()
            val state by appViewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.appearanceMode) {
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
                AppearanceMode.LIGHT -> false
                AppearanceMode.DARK -> true
            }
            MuMoneyTheme(darkTheme = darkTheme) {
                MuMoneyApp(viewModel = appViewModel)
            }
        }
    }
}
