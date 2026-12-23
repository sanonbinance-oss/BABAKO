package com.babako.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.babako.admin.ui.AdminLoginScreen
import com.babako.admin.ui.AdminMainScaffold
import com.babako.admin.ui.AdminViewModel
import com.babako.admin.ui.theme.BabakoAdminTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AdminViewModel = viewModel()
            val state by vm.state.collectAsStateWithLifecycle()

            BabakoAdminTheme(darkTheme = state.darkMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when {
                        state.isCheckingSession -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        !state.isLoggedIn -> {
                            AdminLoginScreen(
                                state = state,
                                onLogin = vm::login,
                                onInitSuperAdmin = vm::initSuperAdmin,
                                onClearError = vm::clearAuthError,
                                onToggleDarkMode = vm::toggleDarkMode,
                            )
                        }
                        else -> {
                            AdminMainScaffold(
                                state = state,
                                onRefresh = vm::refreshAll,
                                onLogout = vm::logout,
                                onToggleDarkMode = vm::toggleDarkMode,
                                onSelectPlan = vm::selectPlan,
                                onGenerateCode = vm::generateCode,
                                onDeleteCode = vm::deleteCode,
                                onUpdateSubscription = vm::updateUserSubscription,
                                onToggleProduct = vm::toggleProductVisibility,
                                onDeleteProduct = vm::deleteProduct,
                                onDeleteReview = vm::deleteReview,
                                onPublishAnnouncement = vm::publishAnnouncement,
                                onDeactivateAnnouncement = vm::deactivateAnnouncement,
                                onClearFeedback = vm::clearFeedback,
                            )
                        }
                    }
                }
            }
        }
    }
}
