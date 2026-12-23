package com.babako.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.babako.admin.ui.AdminLoginScreen
import com.babako.admin.ui.AdminMainScaffold
import com.babako.admin.ui.AdminViewModel
import com.babako.admin.ui.theme.BabakoAdminTheme
import java.util.Locale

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
                    Box(modifier = Modifier.fillMaxSize()) {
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

                        // Discreet Play Store-style non-blocking OTA update banner
                        val showBanner = updateState.availableUpdate != null && !updateState.isBannerDismissed
                        AnimatedVisibility(
                            visible = showBanner,
                            enter = fadeIn() + slideInVertically { it },
                            exit = fadeOut() + slideOutVertically { it },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(
                                    start = 12.dp,
                                    end = 12.dp,
                                    bottom = if (state.isLoggedIn) 88.dp else 12.dp,
                                ),
                        ) {
                            updateState.availableUpdate?.let { update ->
                                val isError = !updateState.error.isNullOrBlank()
                                val pct = (updateState.progress * 100).toInt().coerceIn(0, 100)
                                val sizeLabel = remember(update.sizeBytes) {
                                    if (update.sizeBytes > 0L) {
                                        val mb = update.sizeBytes.toDouble() / (1024.0 * 1024.0)
                                        String.format(Locale.FRANCE, "%.1f Mo", mb)
                                    } else {
                                        "Mise à jour légère"
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 6.dp,
                                    shadowElevation = 8.dp,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_ota_update_banner"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SystemUpdate,
                                                    contentDescription = null,
                                                    tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .padding(8.dp)
                                                        .size(22.dp),
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (updateState.isDownloading) {
                                                        "Admin ${update.versionName}…"
                                                    } else {
                                                        "BABAKO Admin ${update.versionName} disponible"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = when {
                                                        isError -> updateState.error.orEmpty()
                                                        updateState.isDownloading -> if (pct > 0) "Téléchargement en arrière-plan : $pct %" else "Téléchargement en arrière-plan…"
                                                        updateState.needsPermission -> "Autorisez l'installation puis touchez Installer"
                                                        else -> "$sizeLabel • Sans interruption"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (!updateState.isDownloading) {
                                                Button(
                                                    onClick = { vm.startAppUpdate(context) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("admin_ota_update_action_button"),
                                                ) {
                                                    Text(
                                                        text = when {
                                                            updateState.needsPermission -> "Installer"
                                                            isError -> "Réessayer"
                                                            else -> "Mettre à jour"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { vm.dismissUpdateDialog() },
                                                modifier = Modifier.testTag("admin_ota_update_dismiss_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Masquer la bannière",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        if (updateState.isDownloading) {
                                            LinearProgressIndicator(
                                                progress = { updateState.progress.coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(999.dp)),
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
