package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.navigation.PhonixNavGraph
import com.example.ui.theme.PhonixTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as PhonixApplication
        MainViewModel.Factory(
            appContext = applicationContext,
            preferencesRepository = app.userPreferencesRepository,
            defaultDialerManager = app.defaultDialerManager,
            phoneAccountRepository = app.phoneAccountRepository,
            telecomRepository = app.telecomRepository,
            contactsRepository = app.contactsRepository,
            callHistoryRepository = app.callHistoryRepository,
            callNotificationManager = app.callNotificationManager,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val isDialIntent = handleDialIntent(intent)
        if (!isDialIntent && com.example.telecom.CallController.hasLiveCall()) {
            startActivity(com.example.ui.call.CallActivity.createIntent(this))
        }

        setContent {
            val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val accountsState by viewModel.callingAccountsState.collectAsStateWithLifecycle()
            val telecomSnapshot by viewModel.telecomCallSnapshot.collectAsStateWithLifecycle()

            PhonixTheme(themeMode = preferences.themeMode) {
                PhonixNavGraph(
                    viewModel = viewModel,
                    preferences = preferences,
                    uiState = uiState,
                    accountsState = accountsState,
                    telecomSnapshot = telecomSnapshot,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val isDialIntent = handleDialIntent(intent)
        if (!isDialIntent && com.example.telecom.CallController.hasLiveCall()) {
            startActivity(com.example.ui.call.CallActivity.createIntent(this))
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemAndData()
    }

    private fun handleDialIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        val action = intent.action
        if (action == Intent.ACTION_DIAL || action == Intent.ACTION_VIEW) {
            val data = intent.data
            if (data != null && data.scheme.equals("tel", ignoreCase = true)) {
                viewModel.onExternalDialIntent(data.schemeSpecificPart)
            } else if (action == Intent.ACTION_DIAL) {
                viewModel.onExternalDialIntent(null)
            }
            return true
        }
        return false
    }
}
