package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.Modifier
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.ui.AppNavigation
import com.example.ui.AppViewModel
import com.example.ui.AppViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.utils.PreferencesManager
import com.example.ui.screens.ActivationScreen

class MainActivity : ComponentActivity() {
    
    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { AppRepository(database.employeeDao(), database.payrollEventDao()) }
    private val preferencesManager by lazy { PreferencesManager(this) }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val viewModel: AppViewModel by viewModels { AppViewModelFactory(repository, preferencesManager, applicationContext) }
        
        setContent {
            val darkModePreference by viewModel.isDarkMode.collectAsState()
            val isDark = darkModePreference ?: false // Mode Clair par défaut
            
            val isActivated by viewModel.isActivated.collectAsState()
            val isTrialExpired by viewModel.isTrialExpiredFlow.collectAsState()
            
            var hasBypassedActivation by rememberSaveable { mutableStateOf(false) }
            val snackbarHostState = remember { SnackbarHostState() }

            MyApplicationTheme(darkTheme = isDark) {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    when {
                        isActivated -> {
                            AppNavigation(viewModel)
                        }
                        isTrialExpired -> {
                            ActivationScreen(
                                viewModel = viewModel,
                                onContinueTrial = {},
                                snackbarHostState = snackbarHostState
                            )
                        }
                        else -> {
                            if (hasBypassedActivation) {
                                AppNavigation(viewModel)
                            } else {
                                ActivationScreen(
                                    viewModel = viewModel,
                                    onContinueTrial = { hasBypassedActivation = true },
                                    snackbarHostState = snackbarHostState
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

