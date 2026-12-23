package com.babako.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
            val context = LocalContext.current
            val vm: AdminViewModel = viewModel()
            val state by vm.state.collectAsStateWithLifecycle()
            val updateState by vm.updateState.collectAsStateWithLifecycle()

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
                                onRegisterFirst = vm::registerFirstAdmin,
                                onRetryStatus = vm::refreshAdminExists,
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
                                onUpdateUserStatus = vm::updateUserStatus,
                                onDeleteUser = vm::deleteUser,
                                onToggleProduct = vm::toggleProductVisibility,
                                onDeleteProduct = vm::deleteProduct,
                                onDeleteReview = vm::deleteReview,
                                onPublishAnnouncement = vm::publishAnnouncement,
                                onDeactivateAnnouncement = vm::deactivateAnnouncement,
                                onApproveSubscriptionRequest = vm::approveSubscriptionRequest,
                                onRejectSubscriptionRequest = vm::rejectSubscriptionRequest,
                                onAddAdmin = vm::addAdmin,
                                onClearFeedback = vm::clearFeedback,
                            )
                        }
                    }

                    updateState.availableUpdate?.let { update ->
                        AlertDialog(
                            onDismissRequest = { vm.dismissUpdateDialog() },
                            title = {
                                Text(
                                    text = "Mise à jour BABAKO Admin ${update.versionName}",
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(update.releaseNotes, style = MaterialTheme.typography.bodyMedium)
                                    if (updateState.isDownloading) {
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { updateState.progress },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Text(
                                            "Téléchargement : ${(updateState.progress * 100).toInt()} %",
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                    if (updateState.needsPermission) {
                                        Text(
                                            "Autorisez l'installation d'applications inconnues pour BABAKO Admin puis appuyez sur Installer.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    updateState.error?.let { err ->
                                        Text(
                                            err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = { vm.startAppUpdate(context) },
                                    enabled = !updateState.isDownloading,
                                ) {
                                    Text(
                                        when {
                                            updateState.isDownloading -> "Téléchargement..."
                                            updateState.needsPermission -> "Installer"
                                            else -> "Mettre à jour"
                                        }
                                    )
                                }
                            },
                            dismissButton = {
                                if (!updateState.isDownloading) {
                                    TextButton(onClick = { vm.dismissUpdateDialog() }) {
                                        Text("Plus tard")
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

