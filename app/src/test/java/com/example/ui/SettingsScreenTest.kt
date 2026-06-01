package com.example.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.material3.SnackbarHostState
import com.example.ui.screens.SettingsScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.room.Room
import com.example.data.AppDatabase

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSettingsScreen() {
        composeTestRule.setContent {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
            val viewModel = AppViewModel()
            val snackbarHostState = SnackbarHostState()
            SettingsScreen(viewModel, snackbarHostState)
        }
    }
}
